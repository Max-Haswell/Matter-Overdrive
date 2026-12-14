package matteroverdrive.data.quest.rewards;

import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import net.minecraft.entity.player.EntityPlayer;

/** Plays a namespaced legacy sound at the rewarded player's location on the server. */
public final class SoundReward implements IQuestReward {
    private final String soundName;
    private final float volume;
    private final float pitch;

    public SoundReward(String soundName) {
        this(soundName, 1.0F, 1.0F);
    }

    public SoundReward(String soundName, float volume, float pitch) {
        this.soundName = soundName;
        this.volume = volume;
        this.pitch = pitch;
    }

    @Override
    public void giveReward(QuestStack questStack, EntityPlayer entityPlayer) {
        if (entityPlayer == null || entityPlayer.worldObj == null || entityPlayer.worldObj.isRemote
                || soundName == null || soundName.trim().isEmpty()) {
            return;
        }
        entityPlayer.worldObj.playSoundAtEntity(entityPlayer, soundName, volume, pitch);
    }
}
