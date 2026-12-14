package matteroverdrive.machines.dimensional_pylon;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.data.Inventory;
import matteroverdrive.machines.IMachineComponent;
import matteroverdrive.machines.MachineNBTCategory;
import matteroverdrive.network.packet.client.PacketSpawnParticle;
import matteroverdrive.init.MatterOverdriveBlocks;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.relauncher.Side;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;

/** Server-side generation, charge decay, and lightning behavior for a formed pylon. */
public class ComponentPowerGeneration implements IMachineComponent<TileEntityMachineDimensionalPylon> {
    public static int CHARGE_DECREASE_ON_HIT = 16;
    public static int CHARGE_INCREASE_RATE = 64;
    public static int CHARGE_ENERGY_INCREASE = 128;
    public static int CHARGE_MATTER_INCREASE = 5;
    public static int MAX_POWER_GEN_PER_TICK = 256;

    private static final String ENERGY_RATE_TAG = "PylonEnergyGenPerTick";
    private static final String MATTER_RATE_TAG = "PylonMatterDrainPerTick";

    private final TileEntityMachineDimensionalPylon machine;
    private final Random random = new Random();
    private int energyGenPerTick;
    private int matterDrainPerSec;

    public ComponentPowerGeneration(TileEntityMachineDimensionalPylon machine) {
        this.machine = machine;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories) {
        if (categories.contains(MachineNBTCategory.DATA)) {
            energyGenPerTick = Math.max(0, nbt.getInteger(ENERGY_RATE_TAG));
            matterDrainPerSec = Math.max(0, nbt.getInteger(MATTER_RATE_TAG));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories, boolean toDisk) {
        if (categories.contains(MachineNBTCategory.DATA)) {
            nbt.setInteger(ENERGY_RATE_TAG, energyGenPerTick);
            nbt.setInteger(MATTER_RATE_TAG, matterDrainPerSec);
        }
    }

    @Override
    public void registerSlots(Inventory inventory) {
        // The pylon component has no component-owned inventory slots.
    }

    @Override
    public void update(TileEntityMachineDimensionalPylon machine) {
        World world = machine.getWorldObj();
        if (world == null || world.isRemote) {
            return;
        }

        if (!machine.isMainStructureBlock()) {
            updateRates(0, 0);
            return;
        }

        manageCharge(world);
        float dimensionalValue = machine.getDimensionalValue();
        int charge = machine.getCharge();
        float chargePercent = (float) charge / (float) TileEntityMachineDimensionalPylon.MAX_CHARGE;
        updateRates(
                (int) (dimensionalValue * MAX_POWER_GEN_PER_TICK)
                        + (int) (CHARGE_ENERGY_INCREASE * chargePercent),
                MathHelper.ceiling_double_int(dimensionalValue * 20.0D)
                        + (int) (CHARGE_MATTER_INCREASE * chargePercent));

        if (machine.isActive()) {
            manageServerLightning(world, dimensionalValue);
        }
        managePowerGeneration();
    }

    boolean setRates(int energyRate, int matterRate) {
        energyRate = Math.max(0, energyRate);
        matterRate = Math.max(0, matterRate);
        if (energyGenPerTick == energyRate && matterDrainPerSec == matterRate) {
            return false;
        }
        energyGenPerTick = energyRate;
        matterDrainPerSec = matterRate;
        return true;
    }

    private void updateRates(int energyRate, int matterRate) {
        machine.setGenerationRates(energyRate, matterRate);
    }

    private void managePowerGeneration() {
        int matterStored = machine.getMatterStorage().getMatterStored();
        int energyStored = machine.getEnergyStorage().getEnergyStored();
        int energyCapacity = machine.getEnergyStorage().getMaxEnergyStored();
        if (matterStored >= matterDrainPerSec && energyStored < energyCapacity) {
            machine.modifyGeneratedEnergy(energyGenPerTick);
            if (matterDrainPerSec > 0) {
                machine.getMatterStorage().modifyMatterStored(-matterDrainPerSec);
            }
        }
    }

    private void manageCharge(World world) {
        if (machine.getCharge() > 0 && world.getWorldTime() % 40L == 0L) {
            int charge = machine.getCharge();
            machine.setChargeFromDecay(charge - 1 - Math.round(charge * 0.005F));
        }
    }

    private void manageServerLightning(World world, float dimensionalValue) {
        if (world.getWorldTime() % 10L == 0L
                && random.nextFloat() < 0.2F * dimensionalValue) {
            AxisAlignedBB bounds = AxisAlignedBB.getBoundingBox(
                    machine.xCoord, machine.yCoord, machine.zCoord,
                    machine.xCoord, machine.yCoord, machine.zCoord).expand(4.0D, 4.0D, 4.0D);
            List entities = world.getEntitiesWithinAABB(EntityLivingBase.class, bounds);
            for (Object object : entities) {
                if (!(object instanceof EntityLivingBase)) {
                    continue;
                }
                EntityLivingBase entity = (EntityLivingBase) object;
                if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.disableDamage) {
                    continue;
                }

                double startX = machine.xCoord + random.nextGaussian() * 0.2D;
                double startY = machine.yCoord + random.nextDouble() * 2.0D;
                double startZ = machine.zCoord + random.nextGaussian() * 0.2D;
                double targetX = entity.posX;
                double targetY = entity.posY + entity.getEyeHeight();
                double targetZ = entity.posZ;
                spawnLightningBeam(startX, startY, startZ, targetX, targetY, targetZ);
                playElectricArcSound(world, targetX, targetY, targetZ);
                boolean protectedByArmor = true;
                for (int armorSlot = 1; armorSlot <= 4; armorSlot++) {
                    if (!isIronArmor(entity.getEquipmentInSlot(armorSlot))) {
                        protectedByArmor = false;
                        break;
                    }
                }
                if (!protectedByArmor) {
                    entity.attackEntityFrom(new DamageSource("pylon_lightning"), dimensionalValue * 2.0F);
                }

                if (entity instanceof EntityCreeper) {
                    ((EntityCreeper) entity).setCreeperState(1);
                } else if (entity instanceof EntityPig) {
                    entity.onStruckByLightning(null);
                }
            }
        }

        int targetX = machine.getMainX() + (int) (random.nextGaussian() * 7.0D);
        int targetY = machine.getMainY() + (int) (random.nextGaussian() * 6.0D);
        int targetZ = machine.getMainZ() + (int) (random.nextGaussian() * 7.0D);
        if (!world.blockExists(targetX, targetY, targetZ)) {
            return;
        }

        if (world.getBlock(targetX, targetY, targetZ) != MatterOverdriveBlocks.pylon) {
            // The CE behavior also arcs to nearby iron-material blocks; it is a
            // visual/sound effect only and does not alter block or machine state.
            if (world.getBlock(targetX, targetY, targetZ).getMaterial() == Material.iron) {
                double startX = machine.getMainX() + 0.5D + random.nextGaussian() * 0.2D;
                double startY = machine.getMainY() + random.nextDouble() * 2.0D;
                double startZ = machine.getMainZ() + 0.5D + random.nextGaussian() * 0.2D;
                double endX = targetX + 0.5D;
                double endY = targetY + 0.5D;
                double endZ = targetZ + 0.5D;
                spawnLightningBeam(startX, startY, startZ, endX, endY, endZ);
                playElectricArcSound(world, endX, endY, endZ);
            }
            return;
        }

        Object tile = world.getTileEntity(targetX, targetY, targetZ);
        if (!(tile instanceof TileEntityMachineDimensionalPylon)) {
            return;
        }
        TileEntityMachineDimensionalPylon other = (TileEntityMachineDimensionalPylon) tile;
        if (!other.isPartOfStructure()
                || (other.getMainX() == machine.getMainX()
                && other.getMainY() == machine.getMainY()
                && other.getMainZ() == machine.getMainZ())) {
            return;
        }

        float otherDimensionalValue = other.getDimensionalValue();
        if (random.nextFloat() < dimensionalValue + otherDimensionalValue) {
            double startX = machine.getMainX() + 0.5D + random.nextGaussian() * 0.2D;
            double startY = machine.getMainY() + random.nextDouble() * 2.0D;
            double startZ = machine.getMainZ() + 0.5D + random.nextGaussian() * 0.2D;
            double endX = other.getMainX() + 0.5D;
            double endY = other.getMainY() + 1.0D;
            double endZ = other.getMainZ() + 0.5D;
            spawnLightningBeam(startX, startY, startZ, endX, endY, endZ);
            playElectricArcSound(world, endX, endY, endZ);
            machine.removeCharge(MathHelper.ceiling_double_int(CHARGE_DECREASE_ON_HIT * dimensionalValue));
            other.addCharge(MathHelper.ceiling_double_int(CHARGE_INCREASE_RATE * dimensionalValue));
        }
    }

    private void spawnLightningBeam(double startX, double startY, double startZ,
                                    double endX, double endY, double endZ) {
        if (MatterOverdrive.packetPipeline != null) {
            MatterOverdrive.packetPipeline.sendToAllAround(
                    new PacketSpawnParticle("pylon_lightning", startX, startY, startZ, endX, endY, endZ),
                    machine, 64.0D);
        }
    }

    private void playElectricArcSound(World world, double x, double y, double z) {
        if (machine.getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0D) {
            return;
        }
        world.playSoundEffect(x, y, z, Reference.MOD_ID + ":pylon_arc", 0.8F,
                0.8F + random.nextFloat() * 0.4F);
    }

    private boolean isIronArmor(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemArmor)) {
            return false;
        }
        String materialName = ((ItemArmor) stack.getItem()).getArmorMaterial().name();
        return materialName.matches("(?i)(iron|chain|chainmail|tritanium)");
    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return false;
    }

    @Override
    public boolean isActive() {
        return false;
    }

    @Override
    public void onActiveChange(TileEntityMachineDimensionalPylon machine) {
        // No component-local active state.
    }

    @Override
    public void onAwake(TileEntityMachineDimensionalPylon machine, Side side) {
        // The machine resolves its multiblock link.
    }

    @Override
    public void onPlaced(World world, EntityLivingBase entityLiving, TileEntityMachineDimensionalPylon machine) {
        // No placement-dependent component state.
    }

    public int getEnergyGenPerTick() {
        return energyGenPerTick;
    }

    public int getMatterDrainPerSec() {
        return matterDrainPerSec;
    }
}
