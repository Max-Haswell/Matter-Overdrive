package matteroverdrive.data.biostats;

import com.google.common.collect.Multimap;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.events.bionicStats.MOEventBionicStat;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.handler.KeyHandler;
import matteroverdrive.network.packet.client.PacketSpawnParticle;
import matteroverdrive.proxy.ClientProxy;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerFlyableFallEvent;

import java.util.EnumSet;
import java.util.List;

public class BioticStatShockwave extends AbstractBioticStat {
    public static final int DELAY = 20 * 12;
    private static final int ENERGY = 512;

    public BioticStatShockwave(String name, int xp) {
        super(name, xp);
        setShowOnHud(true);
        setShowOnWheel(true);
    }

    @Override
    public String getDetails(int level) {
        String keyName = "Unknown";
        try {
            keyName = GameSettings.getKeyDisplayString(
                    ClientProxy.keyHandler.getBinding(KeyHandler.ABILITY_USE_KEY).getKeyCode());
        } catch (Exception ignored) {
        }
        return String.format(super.getDetails(level),
                EnumChatFormatting.YELLOW + "10" + EnumChatFormatting.GRAY,
                EnumChatFormatting.AQUA + keyName + EnumChatFormatting.GRAY);
    }

    @Override
    public void onAndroidUpdate(AndroidPlayer android, int level) {
        if (android.getActiveStat() != null && android.getActiveStat().equals(this)
                && !android.getPlayer().onGround && android.getPlayer().motionY < 0
                && android.getPlayer().isSneaking()) {
            Vec3 motion = Vec3.createVectorHelper(android.getPlayer().motionX, android.getPlayer().motionY,
                    android.getPlayer().motionZ).subtract(Vec3.createVectorHelper(0, 1, 0)).normalize();
            android.getPlayer().addVelocity(motion.xCoord * 0.2, motion.yCoord * 0.2, motion.zCoord * 0.2);
        }
    }

    @Override
    public void onActionKeyPress(AndroidPlayer androidPlayer, int level, boolean server) {
        if (this.equals(androidPlayer.getActiveStat()) && server) {
            createShockwave(androidPlayer, androidPlayer.getPlayer(), 5);
        }
    }

    @Override
    public void onKeyPress(AndroidPlayer androidPlayer, int level, int keycode, boolean down) {
    }

    @Override
    public void onLivingEvent(AndroidPlayer androidPlayer, int level, LivingEvent event) {
        if ((event instanceof LivingFallEvent || event instanceof PlayerFlyableFallEvent)
                && event.entityLiving.isSneaking() && this.equals(androidPlayer.getActiveStat())) {
            if (event instanceof LivingFallEvent) {
                createShockwave(androidPlayer, event.entityLiving, ((LivingFallEvent) event).distance);
            } else {
                createShockwave(androidPlayer, event.entityLiving, ((PlayerFlyableFallEvent) event).distance);
            }
        }
    }

    private void createShockwave(AndroidPlayer androidPlayer, EntityLivingBase entityPlayer, float distance) {
        if (getLastShockwaveTime(androidPlayer) < androidPlayer.getPlayer().worldObj.getTotalWorldTime()) {
            if (!MinecraftForge.EVENT_BUS.post(new MOEventBionicStat(this,
                    androidPlayer.getUnlockedLevel(this), androidPlayer))) {
                if (!entityPlayer.worldObj.isRemote) {
                    float range = MathHelper.clamp_float(distance, 5, 10);
                    float power = MathHelper.clamp_float(distance, 1, 3) * 0.8f;
                    int energyRequired = (int) (range * ENERGY);
                    if (androidPlayer.hasEnoughEnergyScaled(energyRequired)) {
                        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
                                entityPlayer.posX - range, entityPlayer.posY - range, entityPlayer.posZ - range,
                                entityPlayer.posX + range, entityPlayer.posY + range, entityPlayer.posZ + range);
                        List<EntityLivingBase> entities = entityPlayer.worldObj
                                .getEntitiesWithinAABB(EntityLivingBase.class, area);
                        for (EntityLivingBase entityLivingBase : entities) {
                            if (entityLivingBase == entityPlayer) {
                                continue;
                            }
                            MinecraftServer server = MinecraftServer.getServer();
                            if (entityLivingBase instanceof EntityPlayer && server != null && !server.isPVPEnabled()) {
                                continue;
                            }

                            Vec3 direction = Vec3.createVectorHelper(
                                    entityLivingBase.posX - entityPlayer.posX,
                                    entityLivingBase.posY - entityPlayer.posY,
                                    entityLivingBase.posZ - entityPlayer.posZ);
                            double localDistance = direction.lengthVector();
                            double distanceMultiply = range / Math.max(1, localDistance);
                            direction = direction.normalize();
                            entityLivingBase.addVelocity(direction.xCoord * power * distanceMultiply,
                                    power * 0.2f, direction.zCoord * power * distanceMultiply);
                            entityLivingBase.velocityChanged = true;
                            entityLivingBase.attackEntityFrom(new ShockwaveDamage("android_shockwave", entityPlayer),
                                    power * 3);
                        }

                        setLastShockwaveTime(androidPlayer,
                                androidPlayer.getPlayer().worldObj.getTotalWorldTime() + DELAY);
                        androidPlayer.sync(EnumSet.of(AndroidPlayer.DataType.EFFECTS));
                        entityPlayer.worldObj.playSoundAtEntity(entityPlayer,
                                Reference.MOD_ID + ":" + "shockwave", 1,
                                0.9f + entityPlayer.getRNG().nextFloat() * 0.1f);
                        for (int i = 0; i < 20; ++i) {
                            double d0 = entityPlayer.getRNG().nextGaussian() * 0.02D;
                            double d1 = entityPlayer.getRNG().nextGaussian() * 0.02D;
                            double d2 = entityPlayer.getRNG().nextGaussian() * 0.02D;
                            double d3 = 10.0D;
                            entityPlayer.worldObj.spawnParticle("explode",
                                    entityPlayer.posX + entityPlayer.getRNG().nextFloat() * entityPlayer.width * 2.0F
                                            - entityPlayer.width - d0 * d3,
                                    entityPlayer.posY + entityPlayer.getRNG().nextFloat() * entityPlayer.height
                                            - d1 * d3,
                                    entityPlayer.posZ + entityPlayer.getRNG().nextFloat() * entityPlayer.width * 2.0F
                                            - entityPlayer.width - d2 * d3,
                                    d0, d1, d2);
                        }
                        androidPlayer.extractEnergyScaled(energyRequired);
                        MatterOverdrive.packetPipeline.sendToAllAround(
                                new PacketSpawnParticle("shockwave", androidPlayer.getPlayer().posX,
                                        androidPlayer.getPlayer().posY
                                                + androidPlayer.getPlayer().getEyeHeight() / 2,
                                        androidPlayer.getPlayer().posZ, 1,
                                        0, 10),
                                androidPlayer.getPlayer(), 10);
                    }
                }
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
    public boolean isActive(AndroidPlayer androidPlayer, int level) {
        return false;
    }

    @Override
    public boolean showOnHud(AndroidPlayer android, int level) {
        return this.equals(android.getActiveStat()) || getDelay(android, level) > 0;
    }

    @Override
    public boolean isEnabled(AndroidPlayer android, int level) {
        return super.isEnabled(android, level) && getDelay(android, level) <= 0
                && android.hasEnoughEnergyScaled(5 * ENERGY);
    }

    @Override
    public int getDelay(AndroidPlayer androidPlayer, int level) {
        long shockwaveTime = getLastShockwaveTime(androidPlayer)
                - androidPlayer.getPlayer().worldObj.getTotalWorldTime();
        return shockwaveTime > 0 ? (int) shockwaveTime : 0;
    }

    public class ShockwaveDamage extends DamageSource {
        EntityLivingBase source;

        public ShockwaveDamage(String damageType, EntityLivingBase source) {
            super(damageType);
            this.source = source;
            setExplosion();
            setDamageBypassesArmor();
        }

        @Override
        public Entity getEntity() {
            return source;
        }
    }

    public long getLastShockwaveTime(AndroidPlayer androidPlayer) {
        return androidPlayer.getEffects().getLong("SHOCK_LAST_USE");
    }

    public void setLastShockwaveTime(AndroidPlayer androidPlayer, long time) {
        androidPlayer.getEffects().setLong("SHOCK_LAST_USE", time);
    }
}
