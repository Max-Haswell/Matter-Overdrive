package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.util.MOEnergyHelper;
import matteroverdrive.util.MOStringHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.EnumSet;
import java.util.List;

/** Pulls nearby dropped items and experience toward the android. */
public class BioticStatItemMagnet extends AbstractBioticStat {
    public static final double ITEM_SPEED = 0.1D;
    public static final int ENERGY_PULL_PER_ITEM = 8;
    private static final String EFFECT_ITEM_MAGNET = "MO_ItemMagnetActive";

    public BioticStatItemMagnet(String name, int xp) {
        super(name, xp);
        setShowOnHud(true);
        setShowOnWheel(true);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        EntityPlayer player = android.getPlayer();
        if (!player.worldObj.isRemote && isActive(android, level) && !player.isDead) {
            AxisAlignedBB bounds = player.boundingBox.expand(10.0D, 5.0D, 10.0D);
            List<?> entities = player.worldObj.getEntitiesWithinAABBExcludingEntity(player, bounds);
            for (Object object : entities) {
                if (android.getEnergyStored() <= ENERGY_PULL_PER_ITEM) {
                    break;
                }
                if (!(object instanceof Entity)) {
                    continue;
                }

                Entity entity = (Entity) object;
                if (entity instanceof EntityItem) {
                    if (((EntityItem) entity).delayBeforeCanPickup <= 0) {
                        pullEntity(android, player, entity);
                    }
                } else if (entity instanceof EntityXPOrb
                        && ((EntityXPOrb) entity).delayBeforeCanPickup <= 0 && player.xpCooldown == 0) {
                    pullEntity(android, player, entity);
                }
            }
        }
    }

    private void pullEntity(AndroidPlayer android, EntityPlayer player, Entity entity) {
        double x = player.posX - entity.posX;
        double y = player.posY + player.getEyeHeight() - entity.posY;
        double z = player.posZ - entity.posZ;
        double length = Math.sqrt(x * x + y * y + z * z);
        if (length < 1.0E-6) {
            return;
        }

        entity.addVelocity(x / length * ITEM_SPEED, y / length * ITEM_SPEED, z / length * ITEM_SPEED);
        android.extractEnergyScaled(ENERGY_PULL_PER_ITEM);
    }

    @Override
    public String getDetails(int level) {
        String energyCost = net.minecraft.util.EnumChatFormatting.YELLOW
                + (ENERGY_PULL_PER_ITEM + MOEnergyHelper.ENERGY_UNIT)
                + net.minecraft.util.EnumChatFormatting.GRAY;
        return String.format(MOStringHelper.translateToLocal(
                "biotic_stat." + getUnlocalizedName() + ".details"), energyCost);
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
        if (server && this.equals(androidPlayer.getActiveStat())) {
            androidPlayer.getEffects().setBoolean(EFFECT_ITEM_MAGNET,
                    !androidPlayer.getEffects().getBoolean(EFFECT_ITEM_MAGNET));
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
    public boolean isEnabled(AndroidPlayer android, int level) {
        return super.isEnabled(android, level) && android.getEnergyStored() > ENERGY_PULL_PER_ITEM;
    }

    @Override
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return androidPlayer.getEffects().getBoolean(EFFECT_ITEM_MAGNET);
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
