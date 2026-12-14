package matteroverdrive.data.quest.logic;

import com.google.gson.JsonObject;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.QuestItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.Random;

/**
 * CE-compatible craft objective adapted to the legacy Forge event and boolean
 * quest API. Public constructors and NBT keys remain compatible with base 1.2.
 */
public class QuestLogicCraft extends QuestLogicRandomItem {
    int minCraftCount;
    int maxCraftCount;
    int xpPerCraft;
    private boolean includeTargetStackAmount;

    /** Allows CE-style reflective construction before loadFromJson. */
    public QuestLogicCraft() {
    }

    public QuestLogicCraft(ItemStack itemStack) {
        this(itemStack, 0, 0, 0);
    }

    public QuestLogicCraft(ItemStack itemStack, int minCraftCount, int maxCraftCount) {
        this(itemStack, minCraftCount, maxCraftCount, 0);
    }

    public QuestLogicCraft(ItemStack itemStack, int minCraftCount, int maxCraftCount, int xpPerCraft) {
        init(new QuestItem[]{QuestItem.fromItemStack(itemStack)}, minCraftCount, maxCraftCount, xpPerCraft);
    }

    public QuestLogicCraft(ItemStack[] itemStacks, int minCraftCount, int maxCraftCount, int xpPerCraft) {
        QuestItem[] questItems = new QuestItem[itemStacks == null ? 0 : itemStacks.length];
        for (int i = 0; i < questItems.length; i++) {
            questItems[i] = QuestItem.fromItemStack(itemStacks[i]);
        }
        init(questItems, minCraftCount, maxCraftCount, xpPerCraft);
    }

    public QuestLogicCraft(QuestItem questItem, int minCraftCount, int maxCraftCount, int xpPerCraft) {
        init(new QuestItem[]{questItem}, minCraftCount, maxCraftCount, xpPerCraft);
    }

    public QuestLogicCraft(QuestItem[] questItems, int minCraftCount, int maxCraftCount, int xpPerCraft) {
        init(questItems, minCraftCount, maxCraftCount, xpPerCraft);
    }

    protected void init(QuestItem[] questItems, int minCraftCount, int maxCraftCount, int xpPerCraft) {
        init(questItems);
        this.minCraftCount = minCraftCount;
        this.maxCraftCount = maxCraftCount;
        this.xpPerCraft = xpPerCraft;
        // Preserve base 1.2's target stack-size offset for existing Java callers.
        this.includeTargetStackAmount = true;
    }

    @Override
    public void loadFromJson(JsonObject object) {
        super.loadFromJson(object);
        minCraftCount = intValue(object, "craft_count_min", 0);
        maxCraftCount = intValue(object, "craft_count_max", 0);
        xpPerCraft = intValue(object, "xp", 0);
        // CE JSON treats craft_count_min/max as the complete craft goal.
        includeTargetStackAmount = false;
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        info = info.replace("$craftMaxAmount", Integer.toString(getMaxCraftCount(questStack)));
        return info.replace("$craftItem", getItemName(questStack));
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return getCraftCount(questStack) >= getMaxCraftCount(questStack);
    }

    public int getCraftCount(QuestStack questStack) {
        return hasTag(questStack) ? getTag(questStack).getInteger("CraftCount") : 0;
    }

    public void setCraftCount(QuestStack questStack, int count) {
        initTag(questStack);
        getTag(questStack).setInteger("CraftCount", count);
    }

    public int getMaxCraftCount(QuestStack questStack) {
        if (!hasTag(questStack)) {
            return 0;
        }
        ItemStack target = includeTargetStackAmount && !anyItem ? getItem(questStack) : null;
        int targetAmount = target == null ? 0 : target.stackSize;
        return targetAmount + getTag(questStack).getInteger("MaxCraftCount");
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        objective = objective.replace("$craftAmount", Integer.toString(getCraftCount(questStack)));
        objective = objective.replace("$craftMaxAmount", Integer.toString(getMaxCraftCount(questStack)));
        return objective.replace("$craftItem", getItemName(questStack));
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        initTag(questStack);
        initItemType(random, questStack);
        getTag(questStack).setInteger("MaxCraftCount", random(random, minCraftCount, maxCraftCount));
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (event instanceof PlayerEvent.ItemCraftedEvent) {
            ItemStack crafted = ((PlayerEvent.ItemCraftedEvent) event).crafting;
            if (matches(questStack, crafted) && getCraftCount(questStack) < getMaxCraftCount(questStack)) {
                setCraftCount(questStack, getCraftCount(questStack) + 1);
                if (isObjectiveCompleted(questStack, entityPlayer, 0) && autoComplete) {
                    questStack.markComplited(entityPlayer, false);
                }
                return true;
            }
        }
        return false;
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

    @Override
    public int modifyXP(QuestStack questStack, EntityPlayer entityPlayer, int originalXp) {
        return originalXp + xpPerCraft * getMaxCraftCount(questStack);
    }

    private static int intValue(JsonObject object, String key, int defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsInt() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
    }
}
