package matteroverdrive.api.quest;

import net.minecraft.entity.player.EntityPlayer;

public interface IQuestReward {
    void giveReward(QuestStack questStack, EntityPlayer entityPlayer);

    /**
     * Whether this reward should be disclosed in quest previews and active quest
     * pages. This is a default method so existing third-party reward
     * implementations remain binary-compatible and visible by default.
     */
    default boolean isVisible(QuestStack questStack) {
        return true;
    }
}
