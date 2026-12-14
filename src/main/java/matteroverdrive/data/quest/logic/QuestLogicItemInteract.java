package matteroverdrive.data.quest.logic;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.QuestItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.List;
import java.util.Random;

/** Legacy 1.7.10 adapter for CE's item-use quest objective. */
public class QuestLogicItemInteract extends AbstractQuestLogicRandomItem {
    private boolean consumeItem;

    public QuestLogicItemInteract() {
    }

    public QuestLogicItemInteract(QuestItem item, boolean consumeItem) {
        this(new QuestItem[]{item}, consumeItem, false, false);
    }

    public QuestLogicItemInteract(QuestItem[] items, boolean consumeItem, boolean randomItem, boolean anyItem) {
        this.items = items == null ? new QuestItem[0] : items.clone();
        this.consumeItem = consumeItem;
        this.randomItem = randomItem;
        this.anyItem = anyItem;
    }

    @Override
    public void loadFromJson(com.google.gson.JsonObject object) {
        super.loadFromJson(object);
        if (object != null && object.has("consume") && !object.get("consume").isJsonNull()) {
            try {
                consumeItem = object.get("consume").getAsBoolean();
            } catch (RuntimeException ignored) {
                consumeItem = false;
            }
        }
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return replaceItemName(questStack, info);
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        return replaceItemName(questStack, objective);
    }

    private String replaceItemName(QuestStack questStack, String text) {
        if (text == null) {
            return null;
        }
        return text.replace("$itemName", getItemName(questStack));
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return hasTag(questStack) && (getTag(questStack).getBoolean("used")
                || getTag(questStack).getBoolean("Completed"));
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        if (!anyItem) {
            initItemType(random, questStack);
        }
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (!(event instanceof PlayerInteractEvent) || entityPlayer == null || entityPlayer.worldObj == null
                || entityPlayer.worldObj.isRemote || isObjectiveCompleted(questStack, entityPlayer, 0)) {
            return false;
        }

        PlayerInteractEvent interactEvent = (PlayerInteractEvent) event;
        // In Forge 1.7.10 block and item use share one event; RIGHT_CLICK_AIR is
        // the legacy equivalent of CE's RightClickItem event.
        if (interactEvent.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR) {
            return false;
        }

        ItemStack heldItem = entityPlayer.getCurrentEquippedItem();
        if (heldItem == null || !matches(questStack, heldItem)) {
            return false;
        }

        if (consumeItem) {
            heldItem.stackSize--;
            if (heldItem.stackSize <= 0) {
                entityPlayer.inventory.setInventorySlotContents(entityPlayer.inventory.currentItem, null);
            }
            entityPlayer.inventory.markDirty();
        }

        initTag(questStack);
        getTag(questStack).setBoolean("used", true);
        if (autoComplete) {
            questStack.markComplited(entityPlayer, false);
        }
        return true;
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
