package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.init.MatterOverdriveBioticStats;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/** Automatically engages the existing plasma shield when a ranged attack arrives. */
public class BioticStatAutoShield extends AbstractBioticStat {
    public BioticStatAutoShield(String name, int xp) {
        super(name, xp);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
    }

    @Override
    public void onKeyPress(AndroidPlayer androidPlayer, int level, int keycode, boolean down) {
    }

    @Override
    public void onLivingEvent(AndroidPlayer androidPlayer, int level, LivingEvent event) {
        DamageSource source;
        if (event instanceof LivingAttackEvent) {
            source = ((LivingAttackEvent) event).source;
        } else if (event instanceof LivingHurtEvent) {
            source = ((LivingHurtEvent) event).source;
        } else {
            return;
        }

        BioticStatShield shield = MatterOverdriveBioticStats.shield;
        if (shield.getShieldState(androidPlayer) || !shield.isDamageValid(source)
                || !event.isCancelable() || !shield.canActivate(androidPlayer)) {
            return;
        }

        event.setCanceled(true);
        if (event instanceof LivingHurtEvent) {
            ((LivingHurtEvent) event).ammount = 0.0F;
        }
        shield.setShield(androidPlayer, true);
    }

    @Override
    public void changeAndroidStats(AndroidPlayer androidPlayer, int level, boolean enabled) {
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
