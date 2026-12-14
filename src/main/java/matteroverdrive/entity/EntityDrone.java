package matteroverdrive.entity;

import java.util.UUID;

import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityOwnable;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

/**
 * Small owner-bound companion drone. The 1.7.10 port uses the legacy flying
 * entity physics and watcher API instead of the 1.12 path-navigation classes.
 */
public class EntityDrone extends EntityFlying implements IEntityOwnable {
    private static final int OWNER_WATCHER_ID = 20;
    private static final int FOLLOWING_WATCHER_ID = 21;
    private static final int OWNER_UUID_WATCHER_ID = 22;
    private static final double FOLLOW_START_DISTANCE_SQ = 25.0D;
    private static final double FOLLOW_STOP_DISTANCE_SQ = 9.0D;
    private static final double TELEPORT_DISTANCE_SQ = 256.0D;

    private boolean movingToOwner;

    public EntityDrone(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(OWNER_WATCHER_ID, "");
        dataWatcher.addObject(FOLLOWING_WATCHER_ID, Byte.valueOf((byte) 1));
        dataWatcher.addObject(OWNER_UUID_WATCHER_ID, "");
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(12.0D);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (!hasOwner()) {
            if (!worldObj.isRemote) {
                setOwner(player);
                dataWatcher.updateObject(FOLLOWING_WATCHER_ID, Byte.valueOf((byte) 1));
                player.addChatMessage(new ChatComponentTranslation("entity.drone.claimed"));
            }
            return true;
        }

        if (!isOwner(player)) {
            return false;
        }

        if (!worldObj.isRemote) {
            boolean following = !isFollowing();
            dataWatcher.updateObject(FOLLOWING_WATCHER_ID, Byte.valueOf(following ? (byte) 1 : (byte) 0));
            movingToOwner = false;
            player.addChatMessage(new ChatComponentTranslation(
                    following ? "entity.drone.following" : "entity.drone.parked"));
        }
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();

        if (worldObj.isRemote) {
            if (ticksExisted % 2 == 0) {
                int particleCount = Math.min(6,
                        (int) (Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ) * 30.0D));
                Vec3 look = getLook(1.0F);
                for (int i = 0; i < particleCount; i++) {
                    worldObj.spawnParticle("magicCrit",
                            posX - look.xCoord * 0.25D,
                            posY + getEyeHeight() + 0.2D - look.yCoord * 0.2D,
                            posZ - look.zCoord * 0.2D,
                            -motionX * 2.0D, -motionY * 2.0D, -motionZ * 2.0D);
                }
            }
            return;
        }

        if (!isFollowing()) {
            movingToOwner = false;
            dampMotion(0.7D);
            return;
        }

        EntityPlayer owner = getOwner();
        if (owner == null || !owner.isEntityAlive()) {
            movingToOwner = false;
            dampMotion(0.8D);
            return;
        }

        double ownerDistanceSq = getDistanceSqToEntity(owner);
        if (ownerDistanceSq > TELEPORT_DISTANCE_SQ && teleportNear(owner)) {
            movingToOwner = false;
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

        if (!movingToOwner && ownerDistanceSq < FOLLOW_START_DISTANCE_SQ) {
            dampMotion(0.65D);
            return;
        }
        if (movingToOwner && ownerDistanceSq <= FOLLOW_STOP_DISTANCE_SQ) {
            movingToOwner = false;
            dampMotion(0.65D);
            return;
        }

        if (distanceSq <= 1.0E-6D) {
            movingToOwner = false;
            dampMotion(0.65D);
            return;
        }

        movingToOwner = true;
        double distance = Math.sqrt(distanceSq);
        double speed = Math.min(0.2D, Math.max(0.06D, distance * 0.025D));
        motionX = dx / distance * speed;
        motionY = dy / distance * speed;
        motionZ = dz / distance * speed;
        rotationYaw = (float) (Math.atan2(dx, dz) * 180.0D / Math.PI);
    }

    @Override
    public void fall(float distance) {
        // The legacy flying entity never takes fall damage.
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() {
        return true;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public float getEyeHeight() {
        return height * 0.5F;
    }

    @Override
    public boolean isOnLadder() {
        return false;
    }

    @Override
    public Team getTeam() {
        EntityPlayer owner = getOwner();
        return owner == null ? super.getTeam() : owner.getTeam();
    }

    @Override
    public boolean isOnSameTeam(EntityLivingBase other) {
        EntityPlayer owner = getOwner();
        if (other == owner) {
            return true;
        }
        return owner == null ? super.isOnSameTeam(other) : owner.isOnSameTeam(other);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        UUID ownerId = getOwnerUniqueId();
        tag.setString("OwnerUUID", ownerId == null ? "" : ownerId.toString());
        // Keep the pre-UUID key readable by worlds and tools built for this port.
        tag.setString("DroneOwner", getOwnerName());
        tag.setBoolean("DroneFollowing", isFollowing());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);

        String ownerName = tag.hasKey("DroneOwner", 8) ? tag.getString("DroneOwner") : "";
        if (ownerName.length() == 0 && tag.hasKey("Owner", 8)) {
            ownerName = tag.getString("Owner");
        }
        String ownerId = tag.hasKey("OwnerUUID", 8) ? tag.getString("OwnerUUID") : "";
        if (ownerId.length() == 0 && looksLikeUuid(ownerName)) {
            ownerId = ownerName;
            ownerName = "";
        }

        dataWatcher.updateObject(OWNER_WATCHER_ID, ownerName);
        dataWatcher.updateObject(OWNER_UUID_WATCHER_ID, looksLikeUuid(ownerId) ? ownerId : "");
        if (tag.hasKey("DroneFollowing")) {
            dataWatcher.updateObject(FOLLOWING_WATCHER_ID,
                    Byte.valueOf(tag.getBoolean("DroneFollowing") ? (byte) 1 : (byte) 0));
        }
        movingToOwner = false;
    }

    public String getOwnerName() {
        return dataWatcher.getWatchableObjectString(OWNER_WATCHER_ID);
    }

    public UUID getOwnerId() {
        return getOwnerUniqueId();
    }

    @Override
    public String func_152113_b() {
        UUID ownerId = getOwnerId();
        return ownerId == null ? "" : ownerId.toString();
    }

    public void setOwnerId(UUID ownerId) {
        if (ownerId == null) {
            dataWatcher.updateObject(OWNER_WATCHER_ID, "");
            dataWatcher.updateObject(OWNER_UUID_WATCHER_ID, "");
        } else {
            dataWatcher.updateObject(OWNER_UUID_WATCHER_ID, ownerId.toString());
        }
    }

    @Override
    public EntityPlayer getOwner() {
        UUID ownerId = getOwnerId();
        if (ownerId != null) {
            for (Object entity : worldObj.playerEntities) {
                if (entity instanceof EntityPlayer) {
                    EntityPlayer player = (EntityPlayer) entity;
                    if (ownerId.equals(player.getUniqueID())) {
                        if (!worldObj.isRemote && !player.getCommandSenderName().equals(getOwnerName())) {
                            dataWatcher.updateObject(OWNER_WATCHER_ID, player.getCommandSenderName());
                        }
                        return player;
                    }
                }
            }
            return null;
        }

        String ownerName = getOwnerName();
        if (ownerName.length() == 0) {
            return null;
        }

        EntityPlayer player = worldObj.getPlayerEntityByName(ownerName);
        if (player != null && !worldObj.isRemote) {
            // Migrate old name-only saves once the owner is online. Subsequent
            // name changes will no longer orphan the drone.
            setOwner(player);
        }
        return player;
    }

    private void setOwner(EntityPlayer player) {
        dataWatcher.updateObject(OWNER_WATCHER_ID, player.getCommandSenderName());
        setOwnerId(player.getUniqueID());
    }

    public boolean isOwner(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer)) {
            return false;
        }
        EntityPlayer player = (EntityPlayer) entity;
        UUID ownerId = getOwnerId();
        return ownerId != null
                ? ownerId.equals(player.getUniqueID())
                : getOwnerName().equals(player.getCommandSenderName());
    }

    private boolean hasOwner() {
        return getOwnerUniqueId() != null || getOwnerName().length() != 0;
    }

    private UUID getOwnerUniqueId() {
        String ownerId = dataWatcher.getWatchableObjectString(OWNER_UUID_WATCHER_ID);
        if (!looksLikeUuid(ownerId)) {
            return null;
        }
        try {
            return UUID.fromString(ownerId);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static boolean looksLikeUuid(String value) {
        if (value == null || value.length() != 36) {
            return false;
        }
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException ignored) {
            return false;
        }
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
        int centerY = MathHelper.floor_double(owner.posY + owner.height);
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
