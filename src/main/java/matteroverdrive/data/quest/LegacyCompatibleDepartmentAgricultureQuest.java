package matteroverdrive.data.quest;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.quest.IQuestLogic;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.logic.QuestLogicCollectItem;
import matteroverdrive.data.quest.rewards.ItemStackReward;
import matteroverdrive.entity.player.MOExtendedProperties;
import matteroverdrive.util.MOStringHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;

import java.util.List;
import java.util.Random;

/**
 * Sequential CE mining objectives while keeping active 1.7.10 collect-item
 * contracts on their original progress, objective, XP, and reward semantics.
 */
public class LegacyCompatibleDepartmentAgricultureQuest extends GenericMultiQuest {
    private final QuestLogicCollectItem legacyLogic;
    private final GenericQuest legacyQuest;

    public LegacyCompatibleDepartmentAgricultureQuest(IQuestLogic[] ceLogics, String title, int xpReward) {
        super(ceLogics, title, xpReward);
        legacyLogic = new QuestLogicCollectItem(new Item[]{Items.wheat, Items.carrot, Items.potato}, 31, 63, 3);
        legacyQuest = new GenericQuest(legacyLogic, title, xpReward);
        legacyQuest.addQuestRewards(new ItemStackReward(Items.emerald, 4),
                new ItemStackReward(Items.diamond_hoe));
    }

    private boolean isLegacyContract(QuestStack questStack) {
        NBTTagCompound data = questStack.getTagCompound();
        return data != null && data.hasKey("ItemType") && data.hasKey("MaxItemCount") && !data.hasKey("0");
    }

    private String legacyText(String key, EntityPlayer entityPlayer) {
        String text = MOStringHelper.translateToLocal("quest." + title + ".legacy." + key);
        return legacyQuest.replaceVariables(text, entityPlayer);
    }

    @Override
    public boolean canBeAccepted(QuestStack questStack, EntityPlayer entityPlayer) {
        return isLegacyContract(questStack)
                ? legacyQuest.canBeAccepted(questStack, entityPlayer)
                : super.canBeAccepted(questStack, entityPlayer);
    }

    @Override
    public String getInfo(QuestStack questStack, EntityPlayer entityPlayer) {
        return isLegacyContract(questStack)
                ? legacyLogic.modifyInfo(questStack, legacyText("info", entityPlayer))
                : super.getInfo(questStack, entityPlayer);
    }

    @Override
    public String getObjective(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return isLegacyContract(questStack)
                ? legacyLogic.modifyObjective(questStack, entityPlayer,
                        legacyText("objective." + objectiveIndex, entityPlayer), objectiveIndex)
                : super.getObjective(questStack, entityPlayer, objectiveIndex);
    }

    @Override
    public int getObjectivesCount(QuestStack questStack, EntityPlayer entityPlayer) {
        return isLegacyContract(questStack) ? 1 : super.getObjectivesCount(questStack, entityPlayer);
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return isLegacyContract(questStack)
                ? objectiveIndex == 0 && legacyLogic.isObjectiveCompleted(questStack, entityPlayer, 0)
                : super.isObjectiveCompleted(questStack, entityPlayer, objectiveIndex);
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        if (!isLegacyContract(questStack)) {
            super.initQuestStack(random, questStack);
        }
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        return isLegacyContract(questStack)
                ? legacyLogic.onEvent(questStack, event, entityPlayer)
                : super.onEvent(questStack, event, entityPlayer);
    }

    @Override
    public void onCompleted(QuestStack questStack, EntityPlayer entityPlayer) {
        if (isLegacyContract(questStack)) {
            legacyLogic.onCompleted(questStack, entityPlayer);
        } else {
            super.onCompleted(questStack, entityPlayer);
        }
    }

    @Override
    public int getXpReward(QuestStack questStack, EntityPlayer entityPlayer) {
        return isLegacyContract(questStack)
                ? legacyQuest.getXpReward(questStack, entityPlayer)
                : super.getXpReward(questStack, entityPlayer);
    }

    @Override
    public void addToRewards(QuestStack questStack, EntityPlayer entityPlayer, List<IQuestReward> rewards) {
        if (isLegacyContract(questStack)) {
            legacyQuest.addToRewards(questStack, entityPlayer, rewards);
        } else {
            super.addToRewards(questStack, entityPlayer, rewards);
        }
    }

    @Override
    public void setCompleted(QuestStack questStack, EntityPlayer entityPlayer) {
        if (isLegacyContract(questStack)) {
            legacyQuest.setCompleted(questStack, entityPlayer);
        } else {
            super.setCompleted(questStack, entityPlayer);
        }
    }
}
