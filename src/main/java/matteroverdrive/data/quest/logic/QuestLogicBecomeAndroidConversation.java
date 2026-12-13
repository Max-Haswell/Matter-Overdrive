package matteroverdrive.data.quest.logic;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.events.MOEventDialogInteract;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.entity.EntityVillagerMadScientist;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;

/**
 * Completes the existing "talk to the Mad Scientist" objective after the
 * player has collected the android parts. The original quest logic already
 * exposes a talkToComplete switch, but did not consume dialog interaction events.
 */
public class QuestLogicBecomeAndroidConversation extends QuestLogicBecomeAndroid {
    private static final String TALKED_TO_GIVER_TAG = "TalkedToGiver";

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        if (objectiveIndex == 1 && talkToComplete) {
            NBTTagCompound tagCompound = questStack.getTagCompound();
            return tagCompound != null && tagCompound.getBoolean(TALKED_TO_GIVER_TAG);
        }
        return super.isObjectiveCompleted(questStack, entityPlayer, objectiveIndex);
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (!talkToComplete || !(event instanceof MOEventDialogInteract)) {
            return false;
        }

        MOEventDialogInteract dialogEvent = (MOEventDialogInteract) event;
        if (dialogEvent.npc == null || dialogEvent.npc.getEntity() == null
                || !(dialogEvent.npc.getEntity() instanceof EntityVillagerMadScientist)
                || !super.isObjectiveCompleted(questStack, entityPlayer, 0)) {
            return false;
        }

        initTag(questStack);
        getTag(questStack).setBoolean(TALKED_TO_GIVER_TAG, true);
        return true;
    }
}
