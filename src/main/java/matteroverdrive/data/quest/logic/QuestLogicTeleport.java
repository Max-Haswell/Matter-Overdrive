package matteroverdrive.data.quest.logic;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.events.MOEventTransport;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.BlockPos;
import matteroverdrive.data.quest.LegacyQuestPosition;
import net.minecraft.entity.player.EntityPlayer;

import java.util.List;
import java.util.Random;

/**
 * Legacy Forge 1.7.10 transport objective with CE quest-position NBT support.
 */
public class QuestLogicTeleport extends AbstractQuestLogic {
    BlockPos pos;
    int minDistance;
    int maxDistance;

    public QuestLogicTeleport() {
        this(null);
    }

    public QuestLogicTeleport(BlockPos pos) {
        this(pos, 0, 0);
    }

    public QuestLogicTeleport(BlockPos pos, int minDistance, int maxDistance) {
        this.pos = pos;
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return info;
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return hasTeleported(questStack);
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        return objective;
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (!(event instanceof MOEventTransport)) {
            return false;
        }

        MOEventTransport transportEvent = (MOEventTransport) event;
        if (transportEvent.destination == null) {
            return false;
        }

        // Keep the old constructor's fixed target authoritative. CE-generated
        // follow-up contracts instead carry their target in "pos" NBT.
        BlockPos target = pos != null ? pos : LegacyQuestPosition.getPosition(questStack);
        // Legacy constructors use 0/0 to mean that no distance window is configured.
        if (target != null && maxDistance > minDistance) {
            int distance = transportEvent.destination.getDistance(target.x, target.y, target.z);
            if (distance >= maxDistance || distance <= minDistance) {
                return false;
            }
        }

        setTeleported(questStack);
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

    public void setTeleported(QuestStack questStack) {
        initTag(questStack);
        getTag(questStack).setBoolean("Teleported", true);
    }

    public boolean hasTeleported(QuestStack questStack) {
        return hasTag(questStack) && getTag(questStack).getBoolean("Teleported");
    }
}
