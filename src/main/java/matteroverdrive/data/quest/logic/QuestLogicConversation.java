package matteroverdrive.data.quest.logic;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.dialog.IDialogMessage;
import matteroverdrive.api.events.MOEventDialogConstruct;
import matteroverdrive.api.events.MOEventDialogInteract;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.dialog.DialogMessage;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.StatCollector;

import java.util.List;
import java.util.Random;

/**
 * Adapts CE conversation objectives and conditional options to the legacy
 * numeric dialog registry and Forge 1.7.10 event API.
 */
public class QuestLogicConversation extends AbstractQuestLogic {
    private static final String TALKED_TAG = "talked";

    private Class<? extends EntityLiving> npcType;
    private IDialogMessage targetMessage;
    private IDialogMessage[] givenOptions;

    public QuestLogicConversation() {
    }

    public QuestLogicConversation(Class<? extends EntityLiving> npcType, IDialogMessage targetMessage) {
        this.npcType = npcType;
        this.targetMessage = targetMessage;
    }

    public QuestLogicConversation setTargetMessage(IDialogMessage targetMessage) {
        this.targetMessage = targetMessage;
        return this;
    }

    public QuestLogicConversation setGivenOptions(IDialogMessage... givenOptions) {
        this.givenOptions = givenOptions == null ? null : givenOptions.clone();
        return this;
    }

    public QuestLogicConversation setNpcType(Class<? extends EntityLiving> npcType) {
        this.npcType = npcType;
        return this;
    }

    @Override
    public void loadFromJson(com.google.gson.JsonObject object) {
        super.loadFromJson(object);
        // Named CE messages are resolved by the dialog assembler. The legacy
        // registry is numeric, so this adapter is configured with its message
        // instance by the owning quest/dialog initialization code instead.
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return replaceTarget(info);
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        return replaceTarget(objective);
    }

    private String replaceTarget(String text) {
        if (text == null || npcType == null) {
            return text;
        }
        String entityName = getEntityClassName(npcType, "Unknown Target");
        String translationKey = "entity." + entityName + ".name";
        String localizedName = StatCollector.canTranslate(translationKey)
                ? StatCollector.translateToLocal(translationKey) : entityName;
        return text.replace("$target", localizedName);
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return hasTag(questStack) && (getTag(questStack).getBoolean(TALKED_TAG)
                || getTag(questStack).getBoolean("Completed"));
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (event instanceof MOEventDialogConstruct.Post) {
            addGivenOptions(questStack, (MOEventDialogConstruct.Post) event, entityPlayer);
            return false;
        }

        if (!(event instanceof MOEventDialogInteract) || entityPlayer == null || entityPlayer.worldObj == null
                || entityPlayer.worldObj.isRemote || targetMessage == null || npcType == null
                || isObjectiveCompleted(questStack, entityPlayer, 0)) {
            return false;
        }

        // PacketConversationInteract resolves the legacy registry entry on the
        // server; DialogMessage then posts this event for the selected option.
        MOEventDialogInteract dialogEvent = (MOEventDialogInteract) event;
        if (dialogEvent.npc == null || dialogEvent.npc.getEntity() == null
                || !npcType.isInstance(dialogEvent.npc.getEntity())
                || dialogEvent.dialogMessage != targetMessage) {
            return false;
        }

        initTag(questStack);
        getTag(questStack).setBoolean(TALKED_TAG, true);
        if (autoComplete) {
            questStack.markComplited(entityPlayer, false);
        }
        return true;
    }

    private void addGivenOptions(QuestStack questStack, MOEventDialogConstruct.Post event,
                                EntityPlayer entityPlayer) {
        if (givenOptions == null || givenOptions.length == 0 || entityPlayer == null || npcType == null
                || event.entityPlayer != entityPlayer || event.npc == null || event.npc.getEntity() == null
                || !npcType.isInstance(event.npc.getEntity())
                || isObjectiveCompleted(questStack, entityPlayer, 0)
                || !(event.mainMessage instanceof DialogMessage)) {
            return;
        }

        DialogMessage mainMessage = (DialogMessage) event.mainMessage;
        for (IDialogMessage option : givenOptions) {
            if (option != null) {
                mainMessage.addOption(option);
            }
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
