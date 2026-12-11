package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.entity.player.AndroidPlayer;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.entity.living.LivingEvent;

/** Converts the android's stored energy into food, matching the CE ability's unlock gate. */
public class BioticStatZeroCalories extends AbstractBioticStat {
    private static final int ENERGY_PER_FOOD_POINT = AndroidPlayer.ENERGY_FOOD_MULTIPLY;

    public BioticStatZeroCalories(String name, int xp) {
        super(name, xp);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        if (android.getPlayer().getFoodStats().needFood() && isEnabled(android, level)) {
            int foodNeeded = 20 - android.getPlayer().getFoodStats().getFoodLevel();
            int extractedEnergy = android.extractEnergyRaw(foodNeeded * ENERGY_PER_FOOD_POINT, false);
            android.getPlayer().getFoodStats().addStats(extractedEnergy / ENERGY_PER_FOOD_POINT, 0);
        }
    }

    @Override
    public boolean isEnabled(AndroidPlayer android, int level) {
        return super.isEnabled(android, level) && android.getEnergyStored() > ENERGY_PER_FOOD_POINT;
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
    }

    @Override
    public Multimap<String, AttributeModifier> attributes(AndroidPlayer androidPlayer, int level) {
        return null;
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
