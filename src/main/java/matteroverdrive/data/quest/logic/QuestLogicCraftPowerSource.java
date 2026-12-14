package matteroverdrive.data.quest.logic;

import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.QuestItem;

import java.util.Random;

/**
 * CE-compatible energy-source crafting objective with a stable legacy fallback.
 * New contracts prefer the CE Solar Panel when neither optional power mod is
 * available, while saved contracts that recorded the old battery at ItemType 2
 * continue to resolve to that same item.
 */
public class QuestLogicCraftPowerSource extends QuestLogicCraft {
    private static final int SOLAR_PANEL_ITEM_TYPE = 3;

    public QuestLogicCraftPowerSource(QuestItem[] items, int minCraftCount, int maxCraftCount, int xpPerCraft) {
        super(items, minCraftCount, maxCraftCount, xpPerCraft);
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        super.initQuestStack(random, questStack);
        if (!isAvailable(0) && !isAvailable(1) && isAvailable(SOLAR_PANEL_ITEM_TYPE)) {
            setItemType(questStack, SOLAR_PANEL_ITEM_TYPE);
        }
    }

    private boolean isAvailable(int itemType) {
        return items != null && itemType >= 0 && itemType < items.length
                && items[itemType] != null && items[itemType].canItemExist();
    }

}
