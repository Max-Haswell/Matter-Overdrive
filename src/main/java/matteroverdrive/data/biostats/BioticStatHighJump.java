package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.api.events.bionicStats.MOEventBionicStat;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.handler.ConfigurationHandler;
import matteroverdrive.util.IConfigSubscriber;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;

import java.util.EnumSet;

public class BioticStatHighJump extends AbstractBioticStat implements IConfigSubscriber {
    private static final String EFFECT_KEY_HIGH_JUMP = "CEHighJumpActive";
    public static int ENERGY_PER_JUMP = 1024;

    public BioticStatHighJump(String name, int xp) {
        super(name, xp);
        setMaxLevel(2);
        setShowOnHud(true);
        setShowOnWheel(true);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
    }

    @Override
    public String getDetails(int level) {
        return String.format(super.getDetails(level),
                EnumChatFormatting.YELLOW.toString() + (ENERGY_PER_JUMP * level) + " RF" + EnumChatFormatting.GRAY);
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
        if (server && this.equals(androidPlayer.getActiveStat())) {
            boolean active = androidPlayer.getEffects().getBoolean(EFFECT_KEY_HIGH_JUMP);
            androidPlayer.getEffects().setBoolean(EFFECT_KEY_HIGH_JUMP, !active);
            androidPlayer.sync(EnumSet.of(AndroidPlayer.DataType.EFFECTS));
        }
    }

    @Override
    public void onKeyPress(AndroidPlayer androidPlayer, int level, int keycode, boolean down) {
    }

    @Override
    public void onLivingEvent(AndroidPlayer androidPlayer, int level, LivingEvent event) {
        if (event instanceof LivingEvent.LivingJumpEvent && isActive(androidPlayer, level)
                && !event.entityLiving.isSneaking()) {
            if (!MinecraftForge.EVENT_BUS.post(new MOEventBionicStat(this, level, androidPlayer))) {
                if (!event.entity.worldObj.isRemote) {
                    androidPlayer.extractEnergyScaled(ENERGY_PER_JUMP * level);
                }

                Vec3 motion = Vec3.createVectorHelper(event.entityLiving.motionX, event.entityLiving.motionY,
                        event.entityLiving.motionZ).normalize().addVector(0, 1, 0).normalize();
                event.entityLiving.addVelocity(motion.xCoord * 0.25 * level, motion.yCoord * 0.25 * level,
                        motion.zCoord * 0.25 * level);
            }
        }
    }

    @Override
    public void changeAndroidStats(AndroidPlayer androidPlayer, int level, boolean enabled) {
    }

    @Override
    public Multimap attributes(AndroidPlayer androidPlayer, int level) {
        return null;
    }

    @Override
    public boolean isEnabled(AndroidPlayer android, int level) {
        return super.isEnabled(android, level)
                && android.hasEnoughEnergyScaled(ENERGY_PER_JUMP * level)
                && android.getPlayer().onGround;
    }

    @Override
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return androidPlayer.getEffects().getBoolean(EFFECT_KEY_HIGH_JUMP);
    }

    @Override
    public boolean showOnHud(AndroidPlayer android, int level) {
        return isActive(android, level);
    }

    @Override
    public int getDelay(AndroidPlayer androidPlayer, int level) {
        return 0;
    }

    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        ENERGY_PER_JUMP = config.getInt("high_jump_energy", ConfigurationHandler.CATEGORY_ABILITIES, 1024,
                "The energy cost of each High Jump");
    }
}
