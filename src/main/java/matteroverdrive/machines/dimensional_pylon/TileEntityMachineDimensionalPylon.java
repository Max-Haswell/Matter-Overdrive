package matteroverdrive.machines.dimensional_pylon;

import cofh.api.energy.IEnergyStorage;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.api.multiblock.MultiblockFormEvent;
import matteroverdrive.client.render.RenderParticlesHandler;
import matteroverdrive.data.MachineEnergyStorage;
import matteroverdrive.data.MachineMatterStorage;
import matteroverdrive.fx.LightningCircle;
import matteroverdrive.machines.MachineNBTCategory;
import matteroverdrive.proxy.ClientProxy;
import matteroverdrive.tile.MOTileEntityMachineMatter;
import matteroverdrive.world.DimensionalRifts;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import java.util.EnumSet;

/**
 * 1.7.10 machine tile for the CE Dimensional Pylon.
 *
 * One controller and eleven dummy members form the fixed 2 x 3 x 2 structure.
 * Energy and matter are owned by the controller; dummy members forward their
 * storage access to it and do not persist duplicate copies in chunk NBT.
 */
public class TileEntityMachineDimensionalPylon extends MOTileEntityMachineMatter {
    public static int MAX_CHARGE = 2048;
    public static final int MATTER_CAPACITY = 2048;
    public static final int MATTER_TRANSFER = 128;
    public static final int ENERGY_CAPACITY = 1000000;
    public static final int ENERGY_TRANSFER = 2048;

    private static final int STRUCTURE_WIDTH = 2;
    private static final int STRUCTURE_HEIGHT = 3;
    private static final DimensionalRifts DIMENSIONAL_RIFTS = new DimensionalRifts(1.0D);
    private static final String LINKED_TAG = "PylonLinked";
    private static final String MAIN_X_TAG = "PylonMainX";
    private static final String MAIN_Y_TAG = "PylonMainY";
    private static final String MAIN_Z_TAG = "PylonMainZ";
    private static final String CHARGE_TAG = "PylonCharge";

    private final ComponentPowerGeneration powerGeneration;
    private boolean linked;
    private boolean readingStorageNBT;
    private int mainX;
    private int mainY;
    private int mainZ;
    private int charge;

    public TileEntityMachineDimensionalPylon() {
        super(4);
        setPylonStorage();
        playerSlotsHotbar = true;
        powerGeneration = new ComponentPowerGeneration(this);
        addComponent(powerGeneration);
    }

    private void setPylonStorage() {
        matterStorage = new MachineMatterStorage(this, MATTER_CAPACITY, MATTER_TRANSFER, MATTER_TRANSFER);
        energyStorage = new MachineEnergyStorage(this, ENERGY_CAPACITY, ENERGY_TRANSFER, ENERGY_TRANSFER);
    }

    @Override
    public void updateEntity() {
        if (worldObj != null) {
            synchronizeWithController();
        }
        super.updateEntity();
        if (worldObj != null && worldObj.isRemote && isControllerIdentity()) {
            spawnPylonLightningCircle();
        }
    }

    /** Client-only CE-style additive lightning corona, adapted to the 1.7.10 particle API. */
    @SideOnly(Side.CLIENT)
    private void spawnPylonLightningCircle() {
        if (!isActive() || (worldObj.getWorldTime() & 1L) != 0L || ClientProxy.renderHandler == null) {
            return;
        }

        float dimensionalValue = getDimensionalValue();
        if (dimensionalValue <= 0.0F || worldObj.rand.nextInt(10) >= dimensionalValue) {
            return;
        }

        RenderParticlesHandler particles = ClientProxy.renderHandler.getRenderParticlesHandler();
        if (particles == null) {
            return;
        }

        float chargeFraction = Math.max(0.0F, Math.min(1.0F, getCharge() / (float) MAX_CHARGE));
        float red = (191.0F * 0.5F + (230.0F - 191.0F * 0.5F) * chargeFraction) / 255.0F;
        float green = (228.0F * 0.5F + (80.0F - 228.0F * 0.5F) * chargeFraction) / 255.0F;
        float blue = (230.0F * 0.5F + (20.0F - 230.0F * 0.5F) * chargeFraction) / 255.0F;

        double y = yCoord + 0.5D + worldObj.rand.nextDouble() * 2.0D;
        double dirX = Math.max(-1.0D, Math.min(1.0D, worldObj.rand.nextGaussian())) * 0.1D;
        double dirZ = Math.max(-1.0D, Math.min(1.0D, worldObj.rand.nextGaussian())) * 0.1D;
        LightningCircle lightning = new LightningCircle(worldObj, xCoord - dirX, y, zCoord - dirZ,
                0.03F, 1.0F, 0.3F, 0.2F);
        lightning.setColor(red, green, blue);
        particles.addEffect(lightning, RenderParticlesHandler.Blending.LinesAdditive);
    }

    @Override
    public String getSound() {
        return "pylon";
    }

    @Override
    public boolean hasSound() {
        return true;
    }

    @Override
    public boolean getServerActive() {
        return isMainStructureBlock();
    }

    @Override
    public float soundVolume() {
        // Match the CE pylon ambience: a formed pylon gets louder in stronger rifts.
        return 0.3F * getDimensionalValue();
    }

    @Override
    protected void onActiveChange() {
        // The generic legacy machine GUI reads the synchronized active state.
    }

    @Override
    protected void onAwake(Side side) {
        synchronizeWithController();
    }

    @Override
    public void onAdded(World world, int x, int y, int z) {
        // No placement-dependent state.
    }

    @Override
    public void onPlaced(World world, EntityLivingBase placer) {
        // No owner-specific placement behavior in the CE pylon.
    }

    @Override
    public void onDestroyed() {
        invalidateStructure();
    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return type == UpgradeTypes.Muffler;
    }

    @Override
    public boolean isActive() {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                return controller.isActive();
            }
        }
        return super.isActive();
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories) {
        boolean hasData = categories.contains(MachineNBTCategory.DATA);
        boolean incomingChild = hasData && isChildTag(nbt);
        boolean wasChild = isStructureChild();
        boolean isolateStorage = hasData && (incomingChild || wasChild);
        boolean wasReadingStorageNBT = readingStorageNBT;
        if (isolateStorage) {
            // A dummy must read its packet into private temporary stores first.
            // Otherwise a packet that unlinks it can overwrite the controller's
            // shared storage before this TileEntity reattaches or becomes standalone.
            setPylonStorage();
            readingStorageNBT = true;
        }

        try {
            super.readCustomNBT(nbt, categories);
        } finally {
            readingStorageNBT = wasReadingStorageNBT;
        }

        if (categories.contains(MachineNBTCategory.DATA)) {
            linked = nbt.getBoolean(LINKED_TAG);
            if (linked) {
                mainX = nbt.getInteger(MAIN_X_TAG);
                mainY = nbt.getInteger(MAIN_Y_TAG);
                mainZ = nbt.getInteger(MAIN_Z_TAG);
            } else {
                mainX = 0;
                mainY = 0;
                mainZ = 0;
            }
            charge = Math.max(0, Math.min(MAX_CHARGE, nbt.getInteger(CHARGE_TAG)));

            if (incomingChild) {
                synchronizeWithController();
            }
        }
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories, boolean toDisk) {
        super.writeCustomNBT(nbt, categories, toDisk);
        if (categories.contains(MachineNBTCategory.DATA)) {
            nbt.setBoolean(LINKED_TAG, linked);
            if (linked) {
                nbt.setInteger(MAIN_X_TAG, mainX);
                nbt.setInteger(MAIN_Y_TAG, mainY);
                nbt.setInteger(MAIN_Z_TAG, mainZ);
            } else {
                nbt.removeTag(MAIN_X_TAG);
                nbt.removeTag(MAIN_Y_TAG);
                nbt.removeTag(MAIN_Z_TAG);
            }
            nbt.setInteger(CHARGE_TAG, charge);

            if (isStructureChild()) {
                // Only the controller owns these stores. Persisting the shared
                // values in all eleven dummies would duplicate them on chunk load.
                nbt.removeTag("Energy");
                nbt.removeTag("Matter");
            }
        }
    }

    private boolean isChildTag(NBTTagCompound nbt) {
        return nbt.getBoolean(LINKED_TAG)
                && (nbt.getInteger(MAIN_X_TAG) != xCoord
                || nbt.getInteger(MAIN_Y_TAG) != yCoord
                || nbt.getInteger(MAIN_Z_TAG) != zCoord);
    }

    private boolean isStructureChild() {
        return linked && (mainX != xCoord || mainY != yCoord || mainZ != zCoord);
    }

    private boolean isLinkedTo(int x, int y, int z) {
        return linked && mainX == x && mainY == y && mainZ == z;
    }

    private boolean isControllerIdentity() {
        return linked && mainX == xCoord && mainY == yCoord && mainZ == zCoord
                && worldObj != null
                && worldObj.getBlock(xCoord, yCoord, zCoord) == matteroverdrive.init.MatterOverdriveBlocks.pylon
                && worldObj.getBlockMetadata(xCoord, yCoord, zCoord) == matteroverdrive.blocks.BlockPylon.TYPE_MAIN;
    }

    public boolean isPartOfStructure() {
        return linked;
    }

    public boolean isMainStructureBlock() {
        if (!isControllerIdentity() || worldObj == null || worldObj.isRemote) {
            return false;
        }

        for (int xOffset = -1; xOffset < STRUCTURE_WIDTH - 1; xOffset++) {
            for (int yOffset = 0; yOffset < STRUCTURE_HEIGHT; yOffset++) {
                for (int zOffset = -1; zOffset < STRUCTURE_WIDTH - 1; zOffset++) {
                    int partX = mainX + xOffset;
                    int partY = mainY + yOffset;
                    int partZ = mainZ + zOffset;
                    if (partX == mainX && partY == mainY && partZ == mainZ) {
                        continue;
                    }
                    if (!worldObj.blockExists(partX, partY, partZ)
                            || worldObj.getBlock(partX, partY, partZ) != matteroverdrive.init.MatterOverdriveBlocks.pylon
                            || worldObj.getBlockMetadata(partX, partY, partZ) != matteroverdrive.blocks.BlockPylon.TYPE_DUMMY) {
                        return false;
                    }
                    TileEntity tile = worldObj.getTileEntity(partX, partY, partZ);
                    if (!(tile instanceof TileEntityMachineDimensionalPylon)
                            || !((TileEntityMachineDimensionalPylon) tile).isLinkedTo(mainX, mainY, mainZ)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private void synchronizeWithController() {
        if (!linked || !isStructureChild() || worldObj == null || !worldObj.blockExists(mainX, mainY, mainZ)) {
            return;
        }

        TileEntityMachineDimensionalPylon controller = getController();
        if (controller == null) {
            // The link may be restored before this chunk's controller TileEntity
            // has been instantiated. Keep it until the controller becomes available.
            if (worldObj.isRemote
                    || (worldObj.getBlock(mainX, mainY, mainZ) == matteroverdrive.init.MatterOverdriveBlocks.pylon
                    && worldObj.getBlockMetadata(mainX, mainY, mainZ) == matteroverdrive.blocks.BlockPylon.TYPE_MAIN)) {
                return;
            }
            detachFromMain(false);
            return;
        }
        if (!controller.isControllerIdentity()) {
            // Client metadata and TileEntity packets can arrive in either order;
            // only the server is allowed to dismantle or relink the structure.
            if (worldObj.isRemote) {
                return;
            }
            detachFromMain(false);
            if (worldObj.getBlock(xCoord, yCoord, zCoord) == matteroverdrive.init.MatterOverdriveBlocks.pylon) {
                worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord,
                        matteroverdrive.blocks.BlockPylon.TYPE_NORMAL, 3);
            }
            return;
        }

        matterStorage = controller.matterStorage;
        energyStorage = controller.energyStorage;
    }

    public TileEntityMachineDimensionalPylon getController() {
        if (!linked || worldObj == null || !worldObj.blockExists(mainX, mainY, mainZ)) {
            return null;
        }
        TileEntity tile = worldObj.getTileEntity(mainX, mainY, mainZ);
        return tile instanceof TileEntityMachineDimensionalPylon
                ? (TileEntityMachineDimensionalPylon) tile : null;
    }

    public int getMainX() {
        return mainX;
    }

    public int getMainY() {
        return mainY;
    }

    public int getMainZ() {
        return mainZ;
    }

    public float getDimensionalValue() {
        if (worldObj == null) {
            return 0.0F;
        }
        int x = linked ? mainX : xCoord;
        int y = linked ? mainY : yCoord;
        int z = linked ? mainZ : zCoord;
        return DIMENSIONAL_RIFTS.getValueAt(worldObj, x, y, z);
    }

    public void addCharge(int amount) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                controller.addCharge(amount);
            }
            return;
        }
        if (amount <= 0) {
            return;
        }
        int newCharge = Math.min(MAX_CHARGE, charge + amount);
        if (newCharge != charge) {
            charge = newCharge;
            markChargeChanged();
        }
    }

    public int removeCharge(int amount) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this ? controller.removeCharge(amount) : 0;
        }
        int removed = Math.min(Math.max(0, charge), Math.max(0, amount));
        if (removed != 0) {
            charge -= removed;
            markChargeChanged();
        }
        return removed;
    }

    public int getCharge() {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this ? controller.getCharge() : 0;
        }
        return charge;
    }

    private void markChargeChanged() {
        forceSync();
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    int modifyGeneratedEnergy(int amount) {
        int modified = energyStorage.modifyEnergyStored(amount);
        if (modified != 0) {
            UpdateClientPower();
            forceSync();
            markDirty();
        }
        return modified;
    }

    void setChargeFromDecay(int value) {
        int newCharge = Math.max(0, Math.min(MAX_CHARGE, value));
        if (charge != newCharge) {
            charge = newCharge;
            markChargeChanged();
        }
    }

    void setGenerationRates(int energyPerTick, int matterPerTick) {
        if (powerGeneration.setRates(energyPerTick, matterPerTick)) {
            forceSync();
            markDirty();
        }
    }

    public int getEnergyGenPerTick() {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this ? controller.getEnergyGenPerTick() : 0;
        }
        return powerGeneration.getEnergyGenPerTick();
    }

    public int getMatterDrainPerSec() {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this ? controller.getMatterDrainPerSec() : 0;
        }
        return powerGeneration.getMatterDrainPerSec();
    }

    public boolean tryFormStructure(World world, int clickedX, int clickedY, int clickedZ) {
        if (world.isRemote || linked || world.getBlock(clickedX, clickedY, clickedZ)
                != matteroverdrive.init.MatterOverdriveBlocks.pylon) {
            return false;
        }

        // The CE structure is 2 x 3 x 2, with the controller at local (1, 0, 1).
        for (int minX = clickedX - 1; minX <= clickedX; minX++) {
            for (int minY = clickedY - 2; minY <= clickedY; minY++) {
                for (int minZ = clickedZ - 1; minZ <= clickedZ; minZ++) {
                    if (canFormAt(world, minX, minY, minZ)) {
                        return formAt(world, minX, minY, minZ);
                    }
                }
            }
        }
        return false;
    }

    private boolean canFormAt(World world, int minX, int minY, int minZ) {
        for (int xOffset = 0; xOffset < STRUCTURE_WIDTH; xOffset++) {
            for (int yOffset = 0; yOffset < STRUCTURE_HEIGHT; yOffset++) {
                for (int zOffset = 0; zOffset < STRUCTURE_WIDTH; zOffset++) {
                    int x = minX + xOffset;
                    int y = minY + yOffset;
                    int z = minZ + zOffset;
                    if (!world.blockExists(x, y, z)
                            || world.getBlock(x, y, z) != matteroverdrive.init.MatterOverdriveBlocks.pylon
                            || world.getBlockMetadata(x, y, z) != matteroverdrive.blocks.BlockPylon.TYPE_NORMAL) {
                        return false;
                    }
                    TileEntity tile = world.getTileEntity(x, y, z);
                    if (!(tile instanceof TileEntityMachineDimensionalPylon)
                            || ((TileEntityMachineDimensionalPylon) tile).isPartOfStructure()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean formAt(World world, int minX, int minY, int minZ) {
        int controllerX = minX + 1;
        int controllerY = minY;
        int controllerZ = minZ + 1;
        if (MinecraftForge.EVENT_BUS.post(new MultiblockFormEvent(world,
                controllerX, controllerY, controllerZ,
                world.getBlock(controllerX, controllerY, controllerZ),
                world.getBlockMetadata(controllerX, controllerY, controllerZ),
                MultiblockFormEvent.Multiblock.PYLON))) {
            return false;
        }

        TileEntityMachineDimensionalPylon controller = (TileEntityMachineDimensionalPylon)
                world.getTileEntity(controllerX, controllerY, controllerZ);
        controller.linkToMain(controllerX, controllerY, controllerZ);
        world.setBlockMetadataWithNotify(controllerX, controllerY, controllerZ,
                matteroverdrive.blocks.BlockPylon.TYPE_MAIN, 3);

        for (int xOffset = 0; xOffset < STRUCTURE_WIDTH; xOffset++) {
            for (int yOffset = 0; yOffset < STRUCTURE_HEIGHT; yOffset++) {
                for (int zOffset = 0; zOffset < STRUCTURE_WIDTH; zOffset++) {
                    int x = minX + xOffset;
                    int y = minY + yOffset;
                    int z = minZ + zOffset;
                    if (x == controllerX && y == controllerY && z == controllerZ) {
                        continue;
                    }
                    TileEntityMachineDimensionalPylon child = (TileEntityMachineDimensionalPylon)
                            world.getTileEntity(x, y, z);
                    child.linkToMain(controllerX, controllerY, controllerZ);
                    world.setBlockMetadataWithNotify(x, y, z,
                            matteroverdrive.blocks.BlockPylon.TYPE_DUMMY, 3);
                }
            }
        }

        controller.forceSync();
        controller.markDirty();
        world.markBlockForUpdate(controllerX, controllerY, controllerZ);
        return true;
    }

    private void linkToMain(int x, int y, int z) {
        linked = true;
        mainX = x;
        mainY = y;
        mainZ = z;
        forceSync();
        markDirty();
    }

    private void invalidateStructure() {
        if (!linked || worldObj == null || worldObj.isRemote) {
            return;
        }

        int controllerX = mainX;
        int controllerY = mainY;
        int controllerZ = mainZ;
        for (int xOffset = -1; xOffset < STRUCTURE_WIDTH - 1; xOffset++) {
            for (int yOffset = 0; yOffset < STRUCTURE_HEIGHT; yOffset++) {
                for (int zOffset = -1; zOffset < STRUCTURE_WIDTH - 1; zOffset++) {
                    int x = controllerX + xOffset;
                    int y = controllerY + yOffset;
                    int z = controllerZ + zOffset;
                    if (!worldObj.blockExists(x, y, z)) {
                        continue;
                    }
                    TileEntity tile = worldObj.getTileEntity(x, y, z);
                    if (tile instanceof TileEntityMachineDimensionalPylon) {
                        TileEntityMachineDimensionalPylon part = (TileEntityMachineDimensionalPylon) tile;
                        if (part.isLinkedTo(controllerX, controllerY, controllerZ)) {
                            boolean isController = x == controllerX && y == controllerY && z == controllerZ;
                            part.detachFromMain(isController);
                        }
                    }
                    if (worldObj.getBlock(x, y, z) == matteroverdrive.init.MatterOverdriveBlocks.pylon
                            && worldObj.getBlockMetadata(x, y, z) != matteroverdrive.blocks.BlockPylon.TYPE_NORMAL) {
                        worldObj.setBlockMetadataWithNotify(x, y, z,
                                matteroverdrive.blocks.BlockPylon.TYPE_NORMAL, 3);
                    }
                }
            }
        }

        // The block being broken may already have been removed from the world,
        // so explicitly clear this tile's stale link as well.
        detachFromMain(xCoord == controllerX && yCoord == controllerY && zCoord == controllerZ);
    }

    private void detachFromMain(boolean wasController) {
        linked = false;
        mainX = 0;
        mainY = 0;
        mainZ = 0;
        if (!wasController) {
            charge = 0;
            setPylonStorage();
        }
        if (powerGeneration != null) {
            powerGeneration.setRates(0, 0);
        }
        forceSync();
        markDirty();
    }

    @Override
    public IEnergyStorage getEnergyStorage() {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                return controller.getEnergyStorage();
            }
        }
        return super.getEnergyStorage();
    }

    @Override
    public int getEnergyStored(net.minecraftforge.common.util.ForgeDirection from) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                return controller.getEnergyStored(from);
            }
        }
        return super.getEnergyStored(from);
    }

    @Override
    public int getMaxEnergyStored(net.minecraftforge.common.util.ForgeDirection from) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                return controller.getMaxEnergyStored(from);
            }
        }
        return super.getMaxEnergyStored(from);
    }

    @Override
    public void setEnergyStored(int stored) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                controller.setEnergyStored(stored);
                return;
            }
        }
        super.setEnergyStored(stored);
    }

    @Override
    public MachineMatterStorage getMatterStorage() {
        if (!readingStorageNBT && isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            if (controller != null && controller != this) {
                return controller.getMatterStorage();
            }
        }
        return super.getMatterStorage();
    }

    @Override
    public int receiveEnergy(net.minecraftforge.common.util.ForgeDirection from, int maxReceive, boolean simulate) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.receiveEnergy(from, maxReceive, simulate) : 0;
        }
        return super.receiveEnergy(from, maxReceive, simulate);
    }

    @Override
    public int extractEnergy(net.minecraftforge.common.util.ForgeDirection from, int maxExtract, boolean simulate) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.extractEnergy(from, maxExtract, simulate) : 0;
        }
        return super.extractEnergy(from, maxExtract, simulate);
    }

    @Override
    public int receiveMatter(net.minecraftforge.common.util.ForgeDirection side, int amount, boolean simulate) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.receiveMatter(side, amount, simulate) : 0;
        }
        return super.receiveMatter(side, amount, simulate);
    }

    @Override
    public int extractMatter(net.minecraftforge.common.util.ForgeDirection side, int amount, boolean simulate) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.extractMatter(side, amount, simulate) : 0;
        }
        return super.extractMatter(side, amount, simulate);
    }

    @Override
    public int fill(net.minecraftforge.common.util.ForgeDirection from,
                    net.minecraftforge.fluids.FluidStack resource, boolean doFill) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.fill(from, resource, doFill) : 0;
        }
        return super.fill(from, resource, doFill);
    }

    @Override
    public net.minecraftforge.fluids.FluidStack drain(net.minecraftforge.common.util.ForgeDirection from,
                                                       net.minecraftforge.fluids.FluidStack resource,
                                                       boolean doDrain) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.drain(from, resource, doDrain) : null;
        }
        return super.drain(from, resource, doDrain);
    }

    @Override
    public net.minecraftforge.fluids.FluidStack drain(net.minecraftforge.common.util.ForgeDirection from,
                                                       int maxDrain, boolean doDrain) {
        if (isStructureChild()) {
            TileEntityMachineDimensionalPylon controller = getController();
            return controller != null && controller != this
                    ? controller.drain(from, maxDrain, doDrain) : null;
        }
        return super.drain(from, maxDrain, doDrain);
    }
}
