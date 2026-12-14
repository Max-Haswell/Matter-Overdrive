package matteroverdrive.data.quest.logic;

import com.google.gson.JsonObject;
import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.QuestItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;

import java.util.List;
import java.util.Random;

/**
 * CE-compatible collect objective adapted to legacy inventory, pickup-event,
 * NBT, and boolean quest APIs. Existing constructor and saved-tag semantics are
 * retained for contracts created by the 1.2 base.
 */
public class QuestLogicCollectItem extends QuestLogicRandomItem {
    int dimensionID;
    boolean inSpecificDimension;
    boolean destroyOnCollect;
    int xpPerItem;
    int minItemCount;
    int maxItemCount;
    private boolean includeTargetStackAmount;

    /** Allows CE-style reflective construction before loadFromJson. */
    public QuestLogicCollectItem() {
    }

    public QuestLogicCollectItem(QuestItem questItem, int minItemCount, int maxItemCount, int xpPerItem) {
        init(new QuestItem[]{questItem}, minItemCount, maxItemCount, xpPerItem);
    }

    public QuestLogicCollectItem(ItemStack itemStack, int minItemCount, int maxItemCount, int xpPerItem) {
        init(new QuestItem[]{QuestItem.fromItemStack(itemStack)}, minItemCount, maxItemCount, xpPerItem);
    }

    public QuestLogicCollectItem(Item item, int minItemCount, int maxItemCount, int xpPerItem) {
        init(new QuestItem[]{item == null ? null : QuestItem.fromItemStack(new ItemStack(item))},
                minItemCount, maxItemCount, xpPerItem);
    }

    public QuestLogicCollectItem(ItemStack[] itemStacks, int minItemCount, int maxItemCount, int xpPerItem) {
        QuestItem[] questItems = new QuestItem[itemStacks == null ? 0 : itemStacks.length];
        for (int i = 0; i < questItems.length; i++) {
            questItems[i] = QuestItem.fromItemStack(itemStacks[i]);
        }
        init(questItems, minItemCount, maxItemCount, xpPerItem);
    }

    public QuestLogicCollectItem(Item[] targetItems, int minItemCount, int maxItemCount, int xpPerItem) {
        QuestItem[] questItems = new QuestItem[targetItems == null ? 0 : targetItems.length];
        for (int i = 0; i < questItems.length; i++) {
            questItems[i] = targetItems[i] == null ? null
                    : QuestItem.fromItemStack(new ItemStack(targetItems[i]));
        }
        init(questItems, minItemCount, maxItemCount, xpPerItem);
    }

    public QuestLogicCollectItem(QuestItem[] questItems, int minItemCount, int maxItemCount, int xpPerItem) {
        init(questItems, minItemCount, maxItemCount, xpPerItem);
    }

    protected void init(QuestItem[] questItems, int minItemCount, int maxItemCount, int xpPerItem) {
        super.init(questItems);
        this.minItemCount = minItemCount;
        this.maxItemCount = maxItemCount;
        this.xpPerItem = xpPerItem;
        // Keep the legacy base's count offset for existing Java constructor calls.
        this.includeTargetStackAmount = true;
    }

    @Override
    public void loadFromJson(JsonObject object) {
        super.loadFromJson(object);
        if (object != null && object.has("dimension")) {
            dimensionID = intValue(object, "dimension", 0);
            inSpecificDimension = true;
        } else {
            dimensionID = 0;
            inSpecificDimension = false;
        }
        destroyOnCollect = booleanValue(object, "destroy_pickup", false);
        xpPerItem = intValue(object, "xp", 0);
        minItemCount = intValue(object, "item_count_min", 0);
        maxItemCount = intValue(object, "item_count_max", 0);
        // CE JSON count bounds are already the full required item total.
        includeTargetStackAmount = false;
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return String.format(info, "", getMaxItemCount(questStack), getItemName(questStack));
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return getItemCount(entityPlayer, questStack) >= getMaxItemCount(questStack);
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        return String.format(objective, "", getItemCount(entityPlayer, questStack),
                getMaxItemCount(questStack), getItemName(questStack));
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        initTag(questStack);
        initItemType(random, questStack);
        getTag(questStack).setInteger("MaxItemCount", random(random, minItemCount, maxItemCount));
    }

    public int getItemCount(EntityPlayer entityPlayer, QuestStack questStack) {
        if (destroyOnCollect) {
            return hasTag(questStack) ? getTag(questStack).getInteger("ItemCount") : 0;
        }
        if (entityPlayer == null || entityPlayer.inventory == null) {
            return 0;
        }
        int itemCount = 0;
        for (int i = 0; i < entityPlayer.inventory.getSizeInventory(); i++) {
            ItemStack stack = entityPlayer.inventory.getStackInSlot(i);
            if (stack != null && matches(questStack, stack)) {
                itemCount += stack.stackSize;
            }
        }
        return itemCount;
    }

    public void setItemCount(QuestStack questStack, int count) {
        if (destroyOnCollect) {
            initTag(questStack);
            getTag(questStack).setInteger("ItemCount", count);
        }
    }

    public int getMaxItemCount(QuestStack questStack) {
        if (!hasTag(questStack)) {
            return 0;
        }
        ItemStack target = includeTargetStackAmount && !anyItem ? getItem(questStack) : null;
        int targetAmount = target == null ? 0 : target.stackSize;
        return targetAmount + getTag(questStack).getInteger("MaxItemCount");
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (!destroyOnCollect || !(event instanceof EntityItemPickupEvent)
                || entityPlayer == null || entityPlayer.worldObj == null
                || ((EntityItemPickupEvent) event).item == null) {
            return false;
        }
        if (inSpecificDimension && entityPlayer.worldObj.provider.dimensionId != dimensionID) {
            return false;
        }
        ItemStack pickedUp = ((EntityItemPickupEvent) event).item.getEntityItem();
        if (pickedUp == null || !matches(questStack, pickedUp)) {
            return false;
        }

        int currentItemCount = getItemCount(entityPlayer, questStack);
        if (currentItemCount >= getMaxItemCount(questStack)) {
            return false;
        }
        setItemCount(questStack, currentItemCount + 1);
        if (isObjectiveCompleted(questStack, entityPlayer, 0) && autoComplete) {
            questStack.markComplited(entityPlayer, false);
        }
        return true;
    }

    @Override
    public void onTaken(QuestStack questStack, EntityPlayer entityPlayer) {
    }

    @Override
    public void onCompleted(QuestStack questStack, EntityPlayer entityPlayer) {
        if (destroyOnCollect || entityPlayer == null || entityPlayer.inventory == null) {
            return;
        }
        int remaining = getMaxItemCount(questStack);
        for (int i = 0; i < entityPlayer.inventory.getSizeInventory() && remaining > 0; i++) {
            ItemStack stack = entityPlayer.inventory.getStackInSlot(i);
            if (stack != null && matches(questStack, stack)) {
                int taken = Math.min(remaining, stack.stackSize);
                entityPlayer.inventory.decrStackSize(i, taken);
                remaining -= taken;
            }
        }
    }

    @Override
    public void modifyRewards(QuestStack questStack, EntityPlayer entityPlayer, List<IQuestReward> rewards) {
    }

    @Override
    public int modifyXP(QuestStack questStack, EntityPlayer entityPlayer, int originalXp) {
        return originalXp + getMaxItemCount(questStack) * xpPerItem;
    }

    public QuestLogicCollectItem setDestroyOnCollect(boolean destroyOnCollect) {
        this.destroyOnCollect = destroyOnCollect;
        return this;
    }

    public QuestLogicCollectItem setDimensionID(int dimensionID) {
        this.inSpecificDimension = true;
        this.dimensionID = dimensionID;
        return this;
    }

    private static int intValue(JsonObject object, String key, int defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsInt() : defaultValue;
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
}
