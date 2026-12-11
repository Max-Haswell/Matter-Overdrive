package matteroverdrive.data.biostats;

import cofh.api.energy.IEnergyContainerItem;
import com.google.common.collect.Multimap;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.util.MOEnergyHelper;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.EnumSet;

/** Transfers a small amount of battery energy to charged items in the hotbar. */
public class BioticStatWirelessCharger extends AbstractBioticStat {
    public static final int CHARGE_SPEED = 32;
    private static final String EFFECT_WIRELESS_CHARGING = "MO_WirelessChargingActive";

    public BioticStatWirelessCharger(String name, int xp) {
        super(name, xp);
        setShowOnHud(true);
        setShowOnWheel(true);
    }

    @Override
    public String getDetails(int level) {
        String speed = EnumChatFormatting.YELLOW.toString() + CHARGE_SPEED + MOEnergyHelper.ENERGY_UNIT + "/t"
                + EnumChatFormatting.GRAY;
        return String.format(super.getDetails(level), speed);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        if (android.getPlayer().worldObj.isRemote || !isActive(android, level)) {
            return;
        }

        int remaining = CHARGE_SPEED;
        ItemStack heldItem = android.getPlayer().getCurrentEquippedItem();
        for (int slot = 0; slot < 9 && remaining > 0; slot++) {
            ItemStack stack = android.getPlayer().inventory.getStackInSlot(slot);
            if (stack == null || stack == heldItem || !(stack.getItem() instanceof IEnergyContainerItem)) {
                continue;
            }

            IEnergyContainerItem energyItem = (IEnergyContainerItem) stack.getItem();
            int available = android.extractEnergy(remaining, true);
            if (available <= 0) {
                break;
            }
            int accepted = energyItem.receiveEnergy(stack, available, true);
            if (accepted <= 0) {
                continue;
            }

            int extracted = android.extractEnergy(accepted, false);
            int inserted = energyItem.receiveEnergy(stack, extracted, false);
            if (inserted < extracted) {
                android.receiveEnergy(extracted - inserted, false);
            }
            if (inserted > 0) {
                remaining -= inserted;
                android.getPlayer().inventory.markDirty();
            }
        }
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
        if (server && this.equals(androidPlayer.getActiveStat())) {
            androidPlayer.getEffects().setBoolean(EFFECT_WIRELESS_CHARGING,
                    !androidPlayer.getEffects().getBoolean(EFFECT_WIRELESS_CHARGING));
            androidPlayer.sync(EnumSet.of(AndroidPlayer.DataType.EFFECTS));
        }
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
    public boolean isEnabled(AndroidPlayer androidPlayer, int level) {
        return super.isEnabled(androidPlayer, level) && androidPlayer.hasEnoughEnergyScaled(CHARGE_SPEED);
    }

    @Override
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return androidPlayer.getEffects().getBoolean(EFFECT_WIRELESS_CHARGING);
    }

    @Override
    public boolean showOnHud(AndroidPlayer android, int level) {
        return isActive(android, level);
    }

    @Override
    public int getDelay(AndroidPlayer androidPlayer, int level) {
        return 0;
    }
}
