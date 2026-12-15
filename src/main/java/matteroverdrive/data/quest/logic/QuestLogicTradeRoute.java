package matteroverdrive.data.quest.logic;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.Reference;
import matteroverdrive.api.events.MOEventDialogInteract;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.BlockPos;
import matteroverdrive.data.quest.LegacyQuestPosition;
import matteroverdrive.data.quest.rewards.SoundReward;
import matteroverdrive.entity.EntityVillagerMadScientist;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.init.MatterOverdriveTradeRouteDialogs;
import matteroverdrive.tile.TileEntityTritaniumCrate;
import matteroverdrive.util.MOStringHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import java.util.List;
import java.util.Random;

/**
 * Legacy 1.7.10 event adapter for the CE cargo-ship Trade Route quest.
 * The CE block/item/dialog events are represented by the Forge player-interaction
 * event and Matter Overdrive's existing dialog-interaction event in this branch.
 */
public class QuestLogicTradeRoute extends AbstractQuestLogic {
    public static final int OPEN_CAPTAIN_CHEST = 0;
    public static final int READ_AGREEMENT = 1;
    public static final int TALK_TO_SCIENTIST = 2;

    public static final String AGREEMENT_NAME = "Trade Route Agreement";
    public static final String AGREEMENT_COPY_NAME = "Trade Route Agreement Copy";

    private static final String POSITION_TAG = "Pos";
    private static final String DIMENSION_TAG = "PosDimension";
    private static final String COMPLETED_TAG = "Completed";
    private static final SoundReward CAPTAIN_CHEST_SOUND =
            new SoundReward(Reference.MOD_ID + ":shield_power_up");

    private final int objective;
    private final String itemName;
    private final boolean consumeItem;

    public QuestLogicTradeRoute(int objective) {
        this(objective, AGREEMENT_NAME, true);
    }

    public QuestLogicTradeRoute(int objective, String itemName, boolean consumeItem) {
        this.objective = objective;
        this.itemName = itemName;
        this.consumeItem = consumeItem;
    }

    /** Stores a legacy 1.7.10 position payload on the quest stack before its contract is created. */
    public static void setBlockPosition(QuestStack questStack, int x, int y, int z, int dimensionId) {
        if (questStack == null) {
            return;
        }
        NBTTagCompound tagCompound = questStack.getTagCompound();
        if (tagCompound == null) {
            tagCompound = new NBTTagCompound();
            questStack.setTagCompound(tagCompound);
        }
        tagCompound.setIntArray(POSITION_TAG, new int[]{x, y, z});
        tagCompound.setInteger(DIMENSION_TAG, dimensionId);
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return replaceQuestText(info);
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objectiveText, int objectiveIndex) {
        return replaceQuestText(objectiveText);
    }

    private String replaceQuestText(String text) {
        if (text == null) {
            return null;
        }
        text = text.replace("$itemName", itemName);
        text = text.replace("$target", MOStringHelper.translateToLocal("entity.mad_scientist.name"));
        return text;
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return hasTag(questStack) && getTag(questStack).getBoolean(COMPLETED_TAG);
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (entityPlayer == null || entityPlayer.worldObj.isRemote
                || isObjectiveCompleted(questStack, entityPlayer, 0)) {
            return false;
        }

        if (objective == OPEN_CAPTAIN_CHEST && event instanceof PlayerInteractEvent) {
            return onCaptainChestInteract(questStack, (PlayerInteractEvent) event, entityPlayer);
        }
        if (objective == READ_AGREEMENT && event instanceof PlayerInteractEvent) {
            return onAgreementUse(questStack, (PlayerInteractEvent) event, entityPlayer);
        }
        if (objective == TALK_TO_SCIENTIST && event instanceof MOEventDialogInteract) {
            MOEventDialogInteract dialogEvent = (MOEventDialogInteract) event;
            if (MatterOverdriveTradeRouteDialogs.tradeRouteQuestEnd != null
                    && dialogEvent.dialogMessage == MatterOverdriveTradeRouteDialogs.tradeRouteQuestEnd
                    && dialogEvent.npc != null && dialogEvent.npc.getEntity() instanceof EntityVillagerMadScientist) {
                return completeObjective(questStack, entityPlayer);
            }
        }
        return false;
    }

    private boolean onCaptainChestInteract(QuestStack questStack, PlayerInteractEvent event, EntityPlayer entityPlayer) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            return false;
        }

        NBTTagCompound questData = questStack.getTagCompound();
        BlockPos position = LegacyQuestPosition.getPosition(questStack);
        if (questData == null || position == null
                || event.x != position.x || event.y != position.y || event.z != position.z) {
            return false;
        }
        if (questData.hasKey(DIMENSION_TAG)
                && entityPlayer.worldObj.provider.dimensionId != questData.getInteger(DIMENSION_TAG)) {
            return false;
        }

        TileEntity tileEntity = entityPlayer.worldObj.getTileEntity(event.x, event.y, event.z);
        if (tileEntity instanceof TileEntityTritaniumCrate && completeObjective(questStack, entityPlayer)) {
            CAPTAIN_CHEST_SOUND.giveReward(questStack, entityPlayer);
            return true;
        }
        return false;
    }

    private boolean onAgreementUse(QuestStack questStack, PlayerInteractEvent event, EntityPlayer entityPlayer) {
        // 1.7.10 uses one PlayerInteractEvent type for both block and item use.
        // Requiring RIGHT_CLICK_AIR prevents opening the chest and reading its
        // agreement in the same event while the multi-quest advances objectives.
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR) {
            return false;
        }

        ItemStack heldItem = entityPlayer.getCurrentEquippedItem();
        if (heldItem == null || heldItem.getItem() != MatterOverdriveItems.isolinear_circuit
                || !heldItem.hasDisplayName()
                || !itemName.equals(heldItem.getDisplayName())) {
            return false;
        }

        if (consumeItem) {
            heldItem.stackSize--;
            if (heldItem.stackSize <= 0) {
                entityPlayer.inventory.setInventorySlotContents(entityPlayer.inventory.currentItem, null);
            }
            entityPlayer.inventory.markDirty();
        }
        return completeObjective(questStack, entityPlayer);
    }

    private boolean completeObjective(QuestStack questStack, EntityPlayer entityPlayer) {
        initTag(questStack);
        getTag(questStack).setBoolean(COMPLETED_TAG, true);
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
