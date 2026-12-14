package matteroverdrive.data.quest.rewards;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import cpw.mods.fml.common.registry.EntityRegistry;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.QuestNbtParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reusable legacy implementation of CE's registered-entity quest reward. */
public class EntityReward implements IQuestReward {
    private static final String POSITION_TAG = "Pos";
    private static final String DIMENSION_TAG = "PosDimension";

    private String entityId;
    private Class<? extends Entity> entityClass;
    private int count = 1;
    private boolean positionFromQuestTag;
    private double offsetX;
    private double offsetY;
    private double offsetZ;
    private NBTTagCompound entityData;

    public EntityReward() {
    }

    public EntityReward(Class<? extends Entity> entityClass, int count) {
        this(entityClass, count, false, 0.0D, 0.0D, 0.0D, null);
    }

    public EntityReward(Class<? extends Entity> entityClass, int count, boolean positionFromQuestTag,
                        double offsetX, double offsetY, double offsetZ) {
        this(entityClass, count, positionFromQuestTag, offsetX, offsetY, offsetZ, null);
    }

    public EntityReward(Class<? extends Entity> entityClass, int count, boolean positionFromQuestTag,
                        double offsetX, double offsetY, double offsetZ, NBTTagCompound entityData) {
        this.entityClass = entityClass;
        this.count = count;
        this.positionFromQuestTag = positionFromQuestTag;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.entityData = entityData == null ? null : (NBTTagCompound) entityData.copy();
    }

    public EntityReward(String entityId, int count) {
        this.entityId = entityId;
        this.count = count;
    }

    /** Loads the CE entity reward fields without depending on the 1.12 API. */
    public void loadFromJson(JsonObject object) {
        if (object == null) {
            return;
        }
        entityId = stringValue(object, "id", entityId);
        String position = stringValue(object, "position", "");
        positionFromQuestTag = "nbt".equalsIgnoreCase(position);
        count = intValue(object, "count", count);
        entityData = QuestNbtParser.readCompound(object.get("nbt"));

        JsonArray offset = object.has("offset") && object.get("offset").isJsonArray()
                ? object.getAsJsonArray("offset") : null;
        if (offset != null && offset.size() >= 3) {
            offsetX = doubleValue(offset.get(0), offsetX);
            offsetY = doubleValue(offset.get(1), offsetY);
            offsetZ = doubleValue(offset.get(2), offsetZ);
        }
    }

    @Override
    public void giveReward(QuestStack questStack, EntityPlayer entityPlayer) {
        if (entityPlayer == null || entityPlayer.worldObj == null || entityPlayer.worldObj.isRemote || count <= 0) {
            return;
        }

        Class<? extends Entity> resolvedEntityClass = resolveEntityClass();
        if (resolvedEntityClass == null
                || EntityRegistry.instance().lookupModSpawn(resolvedEntityClass, true) == null) {
            return;
        }

        World spawnWorld = entityPlayer.worldObj;
        double x = entityPlayer.posX + offsetX;
        double y = entityPlayer.posY + offsetY;
        double z = entityPlayer.posZ + offsetZ;
        NBTTagCompound questData = questStack == null ? null : questStack.getTagCompound();
        int[] questPosition = positionFromQuestTag ? getQuestPosition(questData) : null;
        if (questPosition != null) {
            int targetDimension = questData.hasKey(DIMENSION_TAG)
                    ? questData.getInteger(DIMENSION_TAG) : entityPlayer.worldObj.provider.dimensionId;
            if (targetDimension == entityPlayer.worldObj.provider.dimensionId) {
                x = questPosition[0] + offsetX;
                y = questPosition[1] + offsetY;
                z = questPosition[2] + offsetZ;
            } else {
                WorldServer targetWorld = DimensionManager.getWorld(targetDimension);
                if (targetWorld != null) {
                    spawnWorld = targetWorld;
                    x = questPosition[0] + offsetX;
                    y = questPosition[1] + offsetY;
                    z = questPosition[2] + offsetZ;
                }
            }
        }

        try {
            Constructor<? extends Entity> constructor = resolvedEntityClass.getConstructor(World.class);
            for (int i = 0; i < count; i++) {
                Entity entity = constructor.newInstance(spawnWorld);
                if (entityData != null) {
                    entity.readFromNBT((NBTTagCompound) entityData.copy());
                }
                // Set the reward position last so a serialized entity Pos cannot
                // unexpectedly move the spawned entity away from its quest target.
                entity.setPosition(x, y, z);
                spawnWorld.spawnEntityInWorld(entity);
            }
        } catch (ReflectiveOperationException ignored) {
            // A bad entity constructor or NBT payload should not block quest completion.
        }
    }

    private Class<? extends Entity> resolveEntityClass() {
        if (entityClass != null) {
            return entityClass;
        }
        if (entityId == null || entityId.trim().isEmpty()) {
            return null;
        }

        List<String> candidates = new ArrayList<String>();
        addCandidate(candidates, entityId);
        int colon = entityId.lastIndexOf(':');
        if (colon >= 0) {
            addCandidate(candidates, entityId.substring(colon + 1));
        }
        int dot = entityId.lastIndexOf('.');
        if (dot >= 0) {
            addCandidate(candidates, entityId.substring(dot + 1));
        }

        Map<?, ?> names = EntityList.stringToClassMapping;
        for (String candidate : candidates) {
            Object value = names.get(candidate);
            Class<? extends Entity> result = entityClass(value);
            if (result != null) {
                entityClass = result;
                return result;
            }
        }
        for (Map.Entry<?, ?> entry : names.entrySet()) {
            if (entry.getKey() != null && candidates.contains(entry.getKey().toString())) {
                Class<? extends Entity> result = entityClass(entry.getValue());
                if (result != null) {
                    entityClass = result;
                    return result;
                }
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static Class<? extends Entity> entityClass(Object value) {
        if (value instanceof Class && Entity.class.isAssignableFrom((Class<?>) value)) {
            return (Class<? extends Entity>) value;
        }
        return null;
    }

    private static void addCandidate(List<String> candidates, String value) {
        if (value != null && !value.isEmpty() && !candidates.contains(value)) {
            candidates.add(value);
        }
    }

    private static int[] getQuestPosition(NBTTagCompound tag) {
        if (tag == null) {
            return null;
        }
        if (tag.hasKey(POSITION_TAG)) {
            int[] position = tag.getIntArray(POSITION_TAG);
            if (position.length >= 3) {
                return position;
            }
        }
        if (tag.hasKey("pos")) {
            long packed = tag.getLong("pos");
            int x = (int) (packed >> 38);
            int y = (int) (packed << 52 >> 52);
            int z = (int) (packed << 26 >> 38);
            return new int[]{x, y, z};
        }
        return null;
    }

    private static String stringValue(JsonObject object, String key, String fallback) {
        try {
            return object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static int intValue(JsonObject object, String key, int fallback) {
        try {
            return object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsInt() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static double doubleValue(com.google.gson.JsonElement element, double fallback) {
        try {
            return element != null && !element.isJsonNull() ? element.getAsDouble() : fallback;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
        this.entityClass = null;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public boolean isPositionFromQuestTag() {
        return positionFromQuestTag;
    }

    public void setPositionFromQuestTag(boolean positionFromQuestTag) {
        this.positionFromQuestTag = positionFromQuestTag;
    }

    public NBTTagCompound getEntityData() {
        return entityData == null ? null : (NBTTagCompound) entityData.copy();
    }

    public void setEntityData(NBTTagCompound entityData) {
        this.entityData = entityData == null ? null : (NBTTagCompound) entityData.copy();
    }
}
