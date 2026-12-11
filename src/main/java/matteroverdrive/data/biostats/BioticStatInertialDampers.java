package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.entity.player.AndroidPlayer;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import java.text.DecimalFormat;

/** Reduces fall damage at the cost of android energy. */
public class BioticStatInertialDampers extends AbstractBioticStat {
    public BioticStatInertialDampers(String name, int xp) {
        super(name, xp);
        setMaxLevel(2);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
    }

    @Override
    public String getDetails(int level) {
        int boundedLevel = Math.max(0, Math.min(level, maxLevel()));
        String reduction = EnumChatFormatting.GREEN.toString()
                + DecimalFormat.getPercentInstance().format(boundedLevel * 0.5f)
                + EnumChatFormatting.GRAY;
        return String.format(super.getDetails(level), reduction);
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
    }

    @Override
    public void onKeyPress(AndroidPlayer androidPlayer, int level, int keycode, boolean down) {
    }

    @Override
    public void onLivingEvent(AndroidPlayer androidPlayer, int level, LivingEvent event) {
        if (event instanceof LivingFallEvent) {
            LivingFallEvent fallEvent = (LivingFallEvent) event;
            float originalFallDistance = fallEvent.distance;
            fallEvent.distance *= Math.max(0, 1 - level * 0.5f);
            if (!androidPlayer.getPlayer().worldObj.isRemote && originalFallDistance > 4) {
                androidPlayer.extractEnergyScaled((int) (originalFallDistance * level * 0.5f));
            }
        }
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

    @Override
    public boolean showOnHud(AndroidPlayer android, int level) {
        return isEnabled(android, level) && android.getPlayer().fallDistance > 0;
    }
}
