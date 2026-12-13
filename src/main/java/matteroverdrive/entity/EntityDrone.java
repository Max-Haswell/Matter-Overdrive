package matteroverdrive.entity;

import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Small owner-bound companion drone. The 1.7.10 port uses the legacy flying
 * entity physics and watcher API instead of the 1.12 path-navigation classes.
 */
public class EntityDrone extends EntityFlying {
    private static final int OWNER_WATCHER_ID = 20;
    private static final int FOLLOWING_WATCHER_ID = 21;
    private static final double FOLLOW_DISTANCE_SQ = 2.25D;
    private static final double TELEPORT_DISTANCE_SQ = 256.0D;

    public EntityDrone(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(OWNER_WATCHER_ID, "");
        dataWatcher.addObject(FOLLOWING_WATCHER_ID, Byte.valueOf((byte) 1));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(12.0D);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        String ownerName = getOwnerName();
        if (ownerName.length() == 0) {
            if (!worldObj.isRemote) {
                dataWatcher.updateObject(OWNER_WATCHER_ID, player.getCommandSenderName());
                dataWatcher.updateObject(FOLLOWING_WATCHER_ID, Byte.valueOf((byte) 1));
                player.addChatMessage(new ChatComponentTranslation("entity.drone.claimed"));
            }
            return true;
        }

        if (!ownerName.equals(player.getCommandSenderName())) {
            return false;
        }

        if (!worldObj.isRemote) {
            boolean following = !isFollowing();
            dataWatcher.updateObject(FOLLOWING_WATCHER_ID, Byte.valueOf(following ? (byte) 1 : (byte) 0));
            player.addChatMessage(new ChatComponentTranslation(
                    following ? "entity.drone.following" : "entity.drone.parked"));
        }
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (worldObj.isRemote) {
            if (ticksExisted % 4 == 0 && isFollowing()) {
                worldObj.spawnParticle("reddust", posX, posY + height * 0.5D, posZ,
                        0.35D, 0.82D, 1.0D);
            }
            return;
        }

        if (!isFollowing()) {
            dampMotion(0.7D);
            return;
        }

        EntityPlayer owner = getOwner();
        if (owner == null || !owner.isEntityAlive()) {
            dampMotion(0.8D);
            return;
        }

        if (getDistanceSqToEntity(owner) > TELEPORT_DISTANCE_SQ && teleportNear(owner)) {
            return;
        }

        double yaw = Math.toRadians(owner.rotationYaw);
        double targetX = owner.posX + Math.sin(yaw) * 1.25D;
        double targetY = owner.posY + owner.height * 0.7D;
        double targetZ = owner.posZ - Math.cos(yaw) * 1.25D;
        double dx = targetX - posX;
        double dy = targetY - posY;
        double dz = targetZ - posZ;
        double distanceSq = dx * dx + dy * dy + dz * dz;

        if (distanceSq <= FOLLOW_DISTANCE_SQ) {
            dampMotion(0.65D);
            return;
        }

        double distance = Math.sqrt(distanceSq);
        double speed = Math.min(0.2D, Math.max(0.06D, distance * 0.025D));
        motionX = dx / distance * speed;
        motionY = dy / distance * speed;
        motionZ = dz / distance * speed;
        rotationYaw = (float) (Math.atan2(dx, dz) * 180.0D / Math.PI);
    }

    @Override
    public void fall(float distance, float damageMultiplier) {
        // The drone is a flying entity and never takes fall damage.
    }

    @Override
    public boolean isOnLadder() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setString("DroneOwner", getOwnerName());
        tag.setBoolean("DroneFollowing", isFollowing());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("DroneOwner")) {
            dataWatcher.updateObject(OWNER_WATCHER_ID, tag.getString("DroneOwner"));
        }
        if (tag.hasKey("DroneFollowing")) {
            dataWatcher.updateObject(FOLLOWING_WATCHER_ID,
                    Byte.valueOf(tag.getBoolean("DroneFollowing") ? (byte) 1 : (byte) 0));
        }
    }

    public String getOwnerName() {
        return dataWatcher.getWatchableObjectString(OWNER_WATCHER_ID);
    }

    public EntityPlayer getOwner() {
        String ownerName = getOwnerName();
        return ownerName.length() == 0 ? null : worldObj.getPlayerEntityByName(ownerName);
    }

    public boolean isFollowing() {
        return dataWatcher.getWatchableObjectByte(FOLLOWING_WATCHER_ID) != 0;
    }

    private void dampMotion(double damping) {
        motionX *= damping;
        motionY *= damping;
        motionZ *= damping;
    }

    private boolean teleportNear(EntityPlayer owner) {
        int centerX = MathHelper.floor_double(owner.posX);
        int centerY = MathHelper.floor_double(owner.posY + owner.height + 1.0D);
        int centerZ = MathHelper.floor_double(owner.posZ);

        for (int radius = 1; radius <= 2; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.abs(dx) != radius && Math.abs(dz) != radius) {
                        continue;
                    }
                    int x = centerX + dx;
                    int z = centerZ + dz;
                    if (worldObj.isAirBlock(x, centerY, z) && worldObj.isAirBlock(x, centerY + 1, z)) {
                        setLocationAndAngles(x + 0.5D, centerY, z + 0.5D, rotationYaw, rotationPitch);
                        motionX = 0.0D;
                        motionY = 0.0D;
                        motionZ = 0.0D;
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
