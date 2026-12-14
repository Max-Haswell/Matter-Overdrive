package matteroverdrive.tile;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.api.machines.IUpgradeHandler;
import matteroverdrive.blocks.BlockSpacetimeAccelerator;
import matteroverdrive.client.render.RenderParticlesHandler;
import matteroverdrive.fx.ShockwaveParticle;
import matteroverdrive.machines.MachineNBTCategory;
import matteroverdrive.machines.UpgradeHandlerMinimum;
import matteroverdrive.proxy.ClientProxy;
import matteroverdrive.util.TimeTracker;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.EnumSet;

/**
 * Legacy-API adaptation of the CE Spacetime Accelerator.
 *
 * It advances scheduled random block ticks in a small horizontal area. Unlike
 * the 1.12 candidate, it deliberately does not call arbitrary tile-entity
 * update methods a second time; doing so in 1.7.10 can duplicate inventories,
 * energy transfers, and other per-tick machine effects.
 */
public class TileEntityMachineSpacetimeAccelerator extends MOTileEntityMachineMatter {
    public static int MATTER_STORAGE = 1024;
    public static int ENERGY_CAPACITY = 512000;
    public static int ENERGY_TRANSFER = 512000;

    private static final int BASE_INTERVAL_TICKS = 40;
    private static final int BASE_RADIUS = 2;
    private static final int BASE_ENERGY_USAGE = 64;
    private static final double BASE_MATTER_USAGE = 0.2D;
    private static final int MIN_WAVE_INTERVAL_TICKS = 20;
    private static final String MATTER_USAGE_FRACTION_TAG = "MatterUsageFraction";
    private static final IUpgradeHandler UPGRADE_HANDLER = new UpgradeHandlerMinimum(0.05D)
            .addUpgradeMinimum(UpgradeTypes.Speed, 0.2D);
    private static final EnumSet<UpgradeTypes> UPGRADE_TYPES = EnumSet.of(
            UpgradeTypes.PowerStorage,
            UpgradeTypes.PowerUsage,
            UpgradeTypes.PowerTransfer,
            UpgradeTypes.MatterStorage,
            UpgradeTypes.MatterTransfer,
            UpgradeTypes.Range,
            UpgradeTypes.Speed,
            UpgradeTypes.MatterUsage);

    private final TimeTracker timeTracker = new TimeTracker();
    private double matterUsageFraction;

    public TileEntityMachineSpacetimeAccelerator() {
        super(4);
        matterStorage.setCapacity(MATTER_STORAGE);
        matterStorage.setMaxReceive(MATTER_STORAGE);
        matterStorage.setMaxExtract(0);
        energyStorage.setCapacity(ENERGY_CAPACITY);
        energyStorage.setMaxReceive(ENERGY_TRANSFER);
        energyStorage.setMaxExtract(0);
        playerSlotsMain = true;
        playerSlotsHotbar = true;
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (worldObj.isRemote) {
            BlockSpacetimeAccelerator block = getBlockType(BlockSpacetimeAccelerator.class);
            if (isActive() && block != null && block.showWave
                    && timeTracker.hasDelayPassed(worldObj, Math.max(getSpeed(), MIN_WAVE_INTERVAL_TICKS))) {
                spawnWaveParticle();
            }
            return;
        }

        if (isActive()) {
            modifyEnergyStored(-getEnergyUsage());
            if (timeTracker.hasDelayPassed(worldObj, getSpeed())) {
                accelerateRandomTicks();
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private void spawnWaveParticle() {
        if (ClientProxy.renderHandler == null) {
            return;
        }

        RenderParticlesHandler particles = ClientProxy.renderHandler.getRenderParticlesHandler();
        if (particles == null) {
            return;
        }

        ShockwaveParticle particle = new ShockwaveParticle(worldObj, xCoord + 0.5D, yCoord + 0.2D,
                zCoord + 0.5D, getRadius());
        particle.setRBGColorF(0.2F, 0.306F, 0.471F);
        particles.addEffect(particle, RenderParticlesHandler.Blending.Additive2Sided);
    }

    private void accelerateRandomTicks() {
        matterUsageFraction += getMatterUsage();
        int wholeMatter = (int) Math.floor(matterUsageFraction);
        if (wholeMatter > 0) {
            matterStorage.modifyMatterStored(-wholeMatter);
            matterUsageFraction -= wholeMatter;
        }

        int radius = getRadius();
        for (int xOffset = -radius; xOffset < radius; xOffset++) {
            for (int zOffset = -radius; zOffset < radius; zOffset++) {
                int x = xCoord + xOffset;
                int y = yCoord;
                int z = zCoord + zOffset;
                if (!worldObj.blockExists(x, y, z)) {
                    continue;
                }

                Block block = worldObj.getBlock(x, y, z);
                if (block != null && block.getTickRandomly()) {
                    block.updateTick(worldObj, x, y, z, random);
                }
            }
        }
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories) {
        super.readCustomNBT(nbt, categories);
        if (categories.contains(MachineNBTCategory.DATA) && nbt.hasKey(MATTER_USAGE_FRACTION_TAG)) {
            matterUsageFraction = Math.max(0.0D, Math.min(0.999999D, nbt.getDouble(MATTER_USAGE_FRACTION_TAG)));
        }
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories, boolean toDisk) {
        super.writeCustomNBT(nbt, categories, toDisk);
        if (categories.contains(MachineNBTCategory.DATA) && toDisk) {
            nbt.setDouble(MATTER_USAGE_FRACTION_TAG, matterUsageFraction);
        }
    }

    public int getEnergyUsage() {
        return Math.max(1, (int) (BASE_ENERGY_USAGE * getUpgradeMultiply(UpgradeTypes.PowerUsage)));
    }

    public double getMatterUsage() {
        return BASE_MATTER_USAGE * getUpgradeMultiply(UpgradeTypes.MatterUsage);
    }

    public int getSpeed() {
        return Math.max(1, (int) (BASE_INTERVAL_TICKS * getUpgradeMultiply(UpgradeTypes.Speed)));
    }

    public int getRadius() {
        return Math.max(1, Math.min(6, (int) (BASE_RADIUS * getUpgradeMultiply(UpgradeTypes.Range))));
    }

    @Override
    public String getSound() {
        return null;
    }

    @Override
    public boolean hasSound() {
        return false;
    }

    @Override
    public boolean getServerActive() {
        return getRedstoneActive()
                && matterStorage.getMatterStored() >= 1
                && energyStorage.getEnergyStored() >= getEnergyUsage();
    }

    @Override
    public float soundVolume() {
        return 0.0F;
    }

    @Override
    protected void onAwake(Side side) {
        // No client-only state is required for the legacy renderer.
    }

    @Override
    protected void onActiveChange() {
        // The base machine synchronizes the active indicator for the generic GUI.
    }

    @Override
    public void onAdded(World world, int x, int y, int z) {
        // The accelerator has no placement-dependent state.
    }

    @Override
    public void onPlaced(World world, EntityLivingBase entityLiving) {
        // The accelerator has no owner-specific placement behavior.
    }

    @Override
    public void onDestroyed() {
        // Matter and energy are persisted in the normal machine drop data.
    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return UPGRADE_TYPES.contains(type);
    }

    @Override
    public IUpgradeHandler getUpgradeHandler() {
        return UPGRADE_HANDLER;
    }
}
