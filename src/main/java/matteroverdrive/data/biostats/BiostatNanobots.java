package matteroverdrive.data.biostats;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import matteroverdrive.data.MOAttributeModifier;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.handler.ConfigurationHandler;
import matteroverdrive.util.IConfigSubscriber;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.UUID;

public class BiostatNanobots extends AbstractBioticStat implements IConfigSubscriber {
    public static final float REGEN_AMOUNT_PER_TICK = 0.05f;
    public static int ENERGY_PER_REGEN = 32;
    public final UUID modifierID = UUID.fromString("4548003d-1566-49aa-9378-8be2f9a064ab");

    public BiostatNanobots(String name, int xp) {
        super(name, xp);
        setShowOnHud(true);
        setMaxLevel(4);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        if (android.getPlayer().worldObj.getWorldTime() % 20 == 0) {
            if (android.getPlayer().getHealth() > 0 && !android.getPlayer().isDead
                    && android.getPlayer().getHealth() < android.getPlayer().getMaxHealth()
                    && android.hasEnoughEnergyScaled(ENERGY_PER_REGEN * 20)) {
                android.getPlayer().heal(REGEN_AMOUNT_PER_TICK * 20);
                android.extractEnergyScaled(ENERGY_PER_REGEN * 20);
            }
        }
    }

    @Override
    public String getDetails(int level) {
        return String.format(super.getDetails(level),
                EnumChatFormatting.GREEN.toString() + (REGEN_AMOUNT_PER_TICK * 20) + EnumChatFormatting.GRAY,
                EnumChatFormatting.YELLOW.toString() + (ENERGY_PER_REGEN * 20) + " RF" + EnumChatFormatting.GRAY,
                EnumChatFormatting.GREEN.toString() + getHealthBoost(level) + EnumChatFormatting.GRAY);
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
    @SuppressWarnings("unchecked")
    public Multimap attributes(AndroidPlayer androidPlayer, int level) {
        Multimap multimap = HashMultimap.create();
        multimap.put(SharedMonsterAttributes.maxHealth.getAttributeUnlocalizedName(),
                new MOAttributeModifier(modifierID, "Android Health", getHealthBoost(level), 0).setSaved(false));
        return multimap;
    }

    @Override
    public boolean isEnabled(AndroidPlayer android, int level) {
        return super.isEnabled(android, level) && android.getEnergyStored() > 0;
    }

    @Override
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return isEnabled(androidPlayer, level)
                && androidPlayer.getPlayer().getHealth() < androidPlayer.getPlayer().getMaxHealth();
    }

    public int getHealthBoost(int level) {
        return level * 5;
    }

    @Override
    public int getDelay(AndroidPlayer androidPlayer, int level) {
        return 0;
    }

    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        ENERGY_PER_REGEN = config.getInt("heal_energy_per_regen", ConfigurationHandler.CATEGORY_ABILITIES, 32,
                "The energy cost of each heal by the Nanobots ability");
    }
}
