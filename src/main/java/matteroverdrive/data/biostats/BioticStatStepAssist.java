package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.entity.player.AndroidPlayer;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.entity.living.LivingEvent;

/** Lets an enabled android step up a full block without jumping. */
public class BioticStatStepAssist extends AbstractBioticStat {
    private static final float ANDROID_STEP_HEIGHT = 1.0f;
    private static final float DEFAULT_STEP_HEIGHT = 0.5f;

    public BioticStatStepAssist(String name, int xp) {
        super(name, xp);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        if (android.getEnergyStored() > 0 && android.getPlayer().stepHeight < ANDROID_STEP_HEIGHT) {
            android.getPlayer().stepHeight = ANDROID_STEP_HEIGHT;
        }
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
    }

    @Override
    public void onKeyPress(AndroidPlayer androidPlayer, int level, int keycode, boolean down) {
    }

    @Override
    public void onLivingEvent(AndroidPlayer androidPlayer, int level, LivingEvent event) {
    }

    @Override
    public void changeAndroidStats(AndroidPlayer androidPlayer, int level, boolean enabled) {
        if (!enabled && androidPlayer.getPlayer().stepHeight == ANDROID_STEP_HEIGHT) {
            androidPlayer.getPlayer().stepHeight = DEFAULT_STEP_HEIGHT;
        }
    }

    @Override
    public Multimap<String, AttributeModifier> attributes(AndroidPlayer androidPlayer, int level) {
        return null;
    }

    @Override
    public boolean isEnabled(AndroidPlayer android, int level) {
        return super.isEnabled(android, level) && android.getEnergyStored() > 0;
    }

    @Override
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return false;
    }

    @Override
    public int getDelay(AndroidPlayer androidPlayer, int level) {
        return 0;
    }
}
