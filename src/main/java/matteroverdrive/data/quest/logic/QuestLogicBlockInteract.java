package matteroverdrive.data.quest.logic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.Reference;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.rewards.SoundReward;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Legacy 1.7.10 adapter for CE's block-interaction quest objective. */
public class QuestLogicBlockInteract extends AbstractQuestLogic {
    private static final String POSITION_TAG = "Pos";
    private static final String DIMENSION_TAG = "PosDimension";
    private static final String COMPLETED_TAG = "interacted";

    private Block targetBlock;
    private boolean targetBlockRequired;
    private int targetMetadata = -1;
    private Class<? extends TileEntity> targetTileEntity;
    private String inventoryNameRegex;
    private boolean requireInventory;
    private boolean destroyBlock;
    private IQuestReward[] interactionRewards = new IQuestReward[0];

    public QuestLogicBlockInteract() {
    }

    public QuestLogicBlockInteract(String inventoryNameRegex, boolean requireInventory, boolean destroyBlock) {
        this(inventoryNameRegex, requireInventory, destroyBlock, new IQuestReward[0]);
    }

    public QuestLogicBlockInteract(String inventoryNameRegex, boolean requireInventory, boolean destroyBlock,
                                   IQuestReward... interactionRewards) {
        this(null, -1, null, inventoryNameRegex, requireInventory, destroyBlock, interactionRewards);
    }

    public QuestLogicBlockInteract(Block targetBlock, int targetMetadata, String inventoryNameRegex,
                                   boolean requireInventory, boolean destroyBlock,
                                   IQuestReward... interactionRewards) {
        this(targetBlock, targetMetadata, null, inventoryNameRegex, requireInventory, destroyBlock,
                interactionRewards);
    }

    public QuestLogicBlockInteract(Block targetBlock, Class<? extends TileEntity> targetTileEntity,
                                   String inventoryNameRegex, boolean requireInventory, boolean destroyBlock,
                                   IQuestReward... interactionRewards) {
        this(targetBlock, -1, targetTileEntity, inventoryNameRegex, requireInventory, destroyBlock,
                interactionRewards);
    }

    private QuestLogicBlockInteract(Block targetBlock, int targetMetadata,
                                    Class<? extends TileEntity> targetTileEntity, String inventoryNameRegex,
                                    boolean requireInventory, boolean destroyBlock,
                                    IQuestReward... interactionRewards) {
        this.targetBlock = targetBlock;
        this.targetBlockRequired = targetBlock != null;
        this.targetMetadata = targetMetadata;
        this.targetTileEntity = targetTileEntity;
        this.inventoryNameRegex = inventoryNameRegex;
        this.requireInventory = requireInventory;
        this.destroyBlock = destroyBlock;
        this.interactionRewards = interactionRewards == null ? new IQuestReward[0] : interactionRewards.clone();
    }

    /** Stores both the CE packed position key and the established legacy route keys. */
    public static void setBlockPosition(QuestStack questStack, int x, int y, int z, int dimensionId) {
        if (questStack == null) {
            return;
        }
        NBTTagCompound tag = questStack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            questStack.setTagCompound(tag);
        }
        tag.setIntArray(POSITION_TAG, new int[]{x, y, z});
        tag.setInteger(DIMENSION_TAG, dimensionId);
        tag.setLong("pos", packPosition(x, y, z));
    }

    /** Parses the CE interaction flags and, when present, a 1.7 registry block id. */
    @Override
    public void loadFromJson(JsonObject object) {
        super.loadFromJson(object);
        if (object == null) {
            return;
        }

        inventoryNameRegex = stringValue(object, "regex", null);
        requireInventory = booleanValue(object, "intractable",
                booleanValue(object, "interactable", false));
        destroyBlock = booleanValue(object, "destroy", false);

        JsonObject blockObject = object.has("block") && object.get("block").isJsonObject()
                ? object.getAsJsonObject("block") : object;
        if (blockObject.has("id") && !blockObject.get("id").isJsonNull()) {
            targetBlockRequired = true;
            try {
                targetBlock = (Block) Block.blockRegistry.getObject(
                        normalizeRegistryName(blockObject.get("id").getAsString()));
            } catch (RuntimeException ignored) {
                targetBlock = null;
            }
            targetMetadata = intValue(blockObject, "meta", -1);
        }

        if (object.has("rewards") && object.get("rewards").isJsonArray()) {
            interactionRewards = parseInteractionRewards(object.getAsJsonArray("rewards"));
        }
    }

    @Override
    public boolean canAccept(QuestStack questStack, EntityPlayer entityPlayer) {
        return !targetBlockRequired || targetBlock != null;
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return info;
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return hasTag(questStack) && (getTag(questStack).getBoolean(COMPLETED_TAG)
                || getTag(questStack).getBoolean("Completed"));
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        if (objective == null || entityPlayer == null) {
            return objective;
        }
        int[] position = getTargetPosition(questStack);
        if (position != null) {
            double dx = entityPlayer.posX - (position[0] + 0.5D);
            double dy = entityPlayer.posY - (position[1] + 0.5D);
            double dz = entityPlayer.posZ - (position[2] + 0.5D);
            objective = objective.replace("$distance",
                    Integer.toString((int) Math.sqrt(dx * dx + dy * dy + dz * dz)));
        }
        return objective;
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (!(event instanceof PlayerInteractEvent) || entityPlayer == null || entityPlayer.worldObj == null
                || entityPlayer.worldObj.isRemote || isObjectiveCompleted(questStack, entityPlayer, 0)) {
            return false;
        }

        PlayerInteractEvent interactEvent = (PlayerInteractEvent) event;
        if (targetBlockRequired && targetBlock == null) {
            return false;
        }
        if (interactEvent.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK
                || !matchesTargetPosition(questStack, entityPlayer, interactEvent.x, interactEvent.y,
                interactEvent.z)) {
            return false;
        }

        Block clickedBlock = entityPlayer.worldObj.getBlock(interactEvent.x, interactEvent.y, interactEvent.z);
        int metadata = entityPlayer.worldObj.getBlockMetadata(interactEvent.x, interactEvent.y, interactEvent.z);
        if (targetBlock != null && (clickedBlock != targetBlock
                || (targetMetadata >= 0 && metadata != targetMetadata))) {
            return false;
        }

        TileEntity tileEntity = entityPlayer.worldObj.getTileEntity(interactEvent.x, interactEvent.y, interactEvent.z);
        if (targetTileEntity != null && !targetTileEntity.isInstance(tileEntity)) {
            return false;
        }
        if ((requireInventory || inventoryNameRegex != null) && !(tileEntity instanceof IInventory)) {
            return false;
        }
        if (inventoryNameRegex != null) {
            IInventory inventory = (IInventory) tileEntity;
            if (!inventory.hasCustomInventoryName() || !inventory.getInventoryName().matches(inventoryNameRegex)) {
                return false;
            }
        }

        initTag(questStack);
        getTag(questStack).setBoolean(COMPLETED_TAG, true);
        if (destroyBlock && getTargetPosition(questStack) != null) {
            entityPlayer.worldObj.setBlockToAir(interactEvent.x, interactEvent.y, interactEvent.z);
        }
        if (autoComplete) {
            questStack.markComplited(entityPlayer, false);
        }
        for (IQuestReward reward : interactionRewards) {
            if (reward != null) {
                reward.giveReward(questStack, entityPlayer);
            }
        }
        return true;
    }

    private boolean matchesTargetPosition(QuestStack questStack, EntityPlayer player, int x, int y, int z) {
        int[] position = getTargetPosition(questStack);
        if (position == null) {
            return true;
        }
        NBTTagCompound tag = questStack.getTagCompound();
        return position[0] == x && position[1] == y && position[2] == z
                && (!tag.hasKey(DIMENSION_TAG)
                || tag.getInteger(DIMENSION_TAG) == player.worldObj.provider.dimensionId);
    }

    private int[] getTargetPosition(QuestStack questStack) {
        NBTTagCompound tag = questStack == null ? null : questStack.getTagCompound();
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
            return unpackPosition(tag.getLong("pos"));
        }
        return null;
    }

    private static long packPosition(int x, int y, int z) {
        return ((long) x & 0x3FFFFFFL) << 38
                | ((long) z & 0x3FFFFFFL) << 12
                | ((long) y & 0xFFFL);
    }

    private static int[] unpackPosition(long position) {
        int x = (int) (position >> 38);
        int y = (int) (position << 52 >> 52);
        int z = (int) (position << 26 >> 38);
        return new int[]{x, y, z};
    }

    private static IQuestReward[] parseInteractionRewards(JsonArray rewardArray) {
        List<IQuestReward> parsedRewards = new ArrayList<IQuestReward>();
        for (JsonElement element : rewardArray) {
            if (element == null || !element.isJsonObject()) {
                continue;
            }
            JsonObject object = element.getAsJsonObject();
            if (!"sound".equalsIgnoreCase(stringValue(object, "type", ""))) {
                continue;
            }
            String soundName = stringValue(object, "name", null);
            if (soundName == null || soundName.trim().isEmpty()) {
                continue;
            }
            soundName = normalizeRegistryName(soundName);
            parsedRewards.add(new SoundReward(soundName, floatValue(object, "volume", 1.0F),
                    floatValue(object, "pitch", 1.0F)));
        }
        return parsedRewards.toArray(new IQuestReward[parsedRewards.size()]);
    }

    private static String normalizeRegistryName(String name) {
        if (name != null && name.startsWith("matteroverdrive:")) {
            return Reference.MOD_ID + name.substring("matteroverdrive".length());
        }
        return name;
    }

    private static String stringValue(JsonObject object, String key, String defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsString() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
    }

    private static boolean booleanValue(JsonObject object, String key, boolean defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsBoolean() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
    }

    private static int intValue(JsonObject object, String key, int defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsInt() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
    }

    private static float floatValue(JsonObject object, String key, float defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsFloat() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
    }

    @Override
    public void onTaken(QuestStack questStack, EntityPlayer entityPlayer) {
    }

    @Override
    public void onCompleted(QuestStack questStack, EntityPlayer entityPlayer) {
    }

    @Override
    public void modifyRewards(QuestStack questStack, EntityPlayer entityPlayer, List<IQuestReward> rewards) {
    }
}
