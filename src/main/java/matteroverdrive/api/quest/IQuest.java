package matteroverdrive.api.quest;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.events.MOEventDialogInteract;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;

import java.util.List;
import java.util.Random;

/**
 * Legacy quest contract with the additive name accessor used by Community Edition.
 * The default keeps already-compiled third-party implementations binary compatible.
 */
public interface IQuest {
    /**
     * Returns a fallback identifier for implementations which predate the named API.
     * Quest subclasses override this with their established title/identifier.
     */
    default String getName() {
        return getClass().getSimpleName();
    }

    String getTitle(QuestStack questStack);

    boolean canBeAccepted(QuestStack questStack, EntityPlayer entityPlayer);

    String getTitle(QuestStack questStack, EntityPlayer entityPlayer);

    boolean areQuestStacksEqual(QuestStack questStackOne, QuestStack questStackTwo);

    String getInfo(QuestStack questStack, EntityPlayer entityPlayer);

    String getObjective(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex);

    int getObjectivesCount(QuestStack questStack, EntityPlayer entityPlayer);

    boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex);

    void initQuestStack(Random random, QuestStack questStack);

    void initQuestStack(Random random, QuestStack questStack, EntityPlayer entityPlayer);

    /**
     * Handles legacy Forge 1.7.10 events. Keep the boolean return contract used by
     * the old quest synchronizer; CE's QuestState return type is not binary-compatible.
     */
    boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer);

    void onCompleted(QuestStack questStack, EntityPlayer entityPlayer);

    int getXpReward(QuestStack questStack, EntityPlayer entityPlayer);

    void addToRewards(QuestStack questStack, EntityPlayer entityPlayer, List<IQuestReward> rewards);

    void setCompleted(QuestStack questStack, EntityPlayer entityPlayer);
}
