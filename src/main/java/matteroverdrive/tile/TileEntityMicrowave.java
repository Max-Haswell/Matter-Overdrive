package matteroverdrive.tile;

import cpw.mods.fml.relauncher.Side;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.data.Inventory;
import matteroverdrive.data.inventory.RemoveOnlySlot;
import matteroverdrive.data.inventory.Slot;
import matteroverdrive.machines.MachineNBTCategory;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import java.util.EnumSet;

/**
 * Legacy 1.7.10 implementation of the CE microwave. It only uses recipes that
 * are already present in Minecraft's furnace recipe table; this class adds no
 * Matter Overdrive-specific food recipes or secondary effects.
 */
public class TileEntityMicrowave extends MOTileEntityMachineEnergy {
    private static final EnumSet<UpgradeTypes> UPGRADE_TYPES = EnumSet.of(
            UpgradeTypes.PowerUsage,
            UpgradeTypes.Speed,
            UpgradeTypes.PowerStorage,
            UpgradeTypes.PowerTransfer,
            UpgradeTypes.Muffler);

    public static final int ENERGY_CAPACITY = 512000;
    public static final int ENERGY_TRANSFER = 512000;

    public int INPUT_SLOT_ID;
    public int OUTPUT_SLOT_ID;

    private int cookTime;

    public TileEntityMicrowave() {
        super(4);
        energyStorage.setCapacity(ENERGY_CAPACITY);
        energyStorage.setMaxExtract(ENERGY_TRANSFER);
        energyStorage.setMaxReceive(ENERGY_TRANSFER);
        playerSlotsHotbar = true;
        playerSlotsMain = true;
    }

    @Override
    protected void RegisterSlots(Inventory inventory) {
        INPUT_SLOT_ID = inventory.AddSlot(new FoodInputSlot(true).setSendToClient(true));
        OUTPUT_SLOT_ID = inventory.AddSlot(new RemoveOnlySlot(false).setSendToClient(true));
        super.RegisterSlots(inventory);
    }

    @Override
    public String getSound() {
        return "machine";
    }

    @Override
    public boolean hasSound() {
        return true;
    }

    @Override
    public float soundVolume() {
        return 1.0F;
    }

    @Override
    public boolean getServerActive() {
        return isCooking() && energyStorage.getEnergyStored() >= getEnergyDrainPerTick();
    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return UPGRADE_TYPES.contains(type);
    }

    @Override
    protected void onAwake(Side side) {
        // No one-time setup is required by the legacy tile-entity API.
    }

    @Override
    protected void onActiveChange() {
        // The legacy base synchronizes the active indicator automatically.
    }

    @Override
    public void onAdded(World world, int x, int y, int z) {
        // The microwave has no placement-dependent state.
    }

    @Override
    public void onPlaced(World world, EntityLivingBase entityLiving) {
        // The microwave has no owner-specific placement behavior.
    }

    @Override
    public void onDestroyed() {
        // Inventory and energy are persisted by the legacy machine base.
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories, boolean toDisk) {
        super.writeCustomNBT(nbt, categories, toDisk);
        if (categories.contains(MachineNBTCategory.DATA)) {
            nbt.setInteger("cookTime", cookTime);
        }
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories) {
        super.readCustomNBT(nbt, categories);
        if (categories.contains(MachineNBTCategory.DATA)) {
            cookTime = Math.max(0, nbt.getInteger("cookTime"));
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        manageCooking();
    }

    public int getEnergyDrainMax() {
        ItemStack result = getSmeltingResult(inventory.getStackInSlot(INPUT_SLOT_ID));
        if (result != null) {
            return Math.max(1, (int) (1000 * getUpgradeMultiply(UpgradeTypes.PowerUsage)));
        }
        return 0;
    }

    /**
     * CE represents speed as a per-item tick threshold. Legacy speed upgrades
     * can have fractional multipliers below one; retain the one-tick minimum
     * instead of truncating to zero (which would make cooking consume no RF).
     */
    public int getSpeed() {
        if (getSmeltingResult(inventory.getStackInSlot(INPUT_SLOT_ID)) != null) {
            return Math.max(1, (int) (1 * getUpgradeMultiply(UpgradeTypes.Speed)));
        }
        return 0;
    }

    public int getEnergyDrainPerTick() {
        int maxEnergy = getEnergyDrainMax();
        int speed = getSpeed();
        if (maxEnergy > 0 && speed > 0) {
            return Math.max(1, maxEnergy / speed);
        }
        return 0;
    }

    public boolean isCooking() {
        return getSmeltingResult(inventory.getStackInSlot(INPUT_SLOT_ID)) != null
                && canPutInOutput()
                && getRedstoneActive();
    }

    @Override
    public float getProgress() {
        int speed = getSpeed();
        if (speed > 0) {
            return Math.min(1.0F, Math.max(0.0F, (float) cookTime / (float) speed));
        }
        return 0.0F;
    }

    /** Returns true if the current furnace result fits in the output slot. */
    public boolean canPutInOutput() {
        ItemStack input = inventory.getStackInSlot(INPUT_SLOT_ID);
        ItemStack result = getSmeltingResult(input);
        if (result == null || result.stackSize <= 0) {
            return false;
        }

        ItemStack output = inventory.getStackInSlot(OUTPUT_SLOT_ID);
        int resultStackLimit = Math.min(result.getMaxStackSize(), getInventoryStackLimit());
        if (output == null) {
            return result.stackSize <= resultStackLimit;
        }

        if (!output.isItemEqual(result) || !ItemStack.areItemStackTagsEqual(output, result)) {
            return false;
        }

        int stackLimit = Math.min(output.getMaxStackSize(), resultStackLimit);
        return output.stackSize + result.stackSize <= stackLimit;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return new int[] { INPUT_SLOT_ID, OUTPUT_SLOT_ID };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack item, int side) {
        return slot == INPUT_SLOT_ID && super.canInsertItem(slot, item, side);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack item, int side) {
        return slot == OUTPUT_SLOT_ID;
    }

    private void manageCooking() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }

        if (isCooking()) {
            int energyPerTick = getEnergyDrainPerTick();
            if (energyPerTick > 0 && energyStorage.getEnergyStored() >= energyPerTick) {
                cookTime++;
                energyStorage.modifyEnergyStored(-energyPerTick);
                UpdateClientPower();

                if (cookTime >= getSpeed()) {
                    cookTime = 0;
                    cookItem();
                }

                markDirty();
            }
        } else if (cookTime != 0) {
            cookTime = 0;
            markDirty();
        }
    }

    /** Consumes one input item and inserts the complete furnace result stack. */
    public void cookItem() {
        if (!canPutInOutput()) {
            return;
        }

        ItemStack input = inventory.getStackInSlot(INPUT_SLOT_ID);
        ItemStack result = getSmeltingResult(input);
        ItemStack output = inventory.getStackInSlot(OUTPUT_SLOT_ID);

        if (input.stackSize <= 1) {
            inventory.setInventorySlotContents(INPUT_SLOT_ID, null);
        } else {
            input.stackSize--;
        }

        if (output == null) {
            inventory.setInventorySlotContents(OUTPUT_SLOT_ID, result.copy());
        } else {
            output.stackSize += result.stackSize;
        }

        markDirty();
    }

    private ItemStack getSmeltingResult(ItemStack input) {
        if (input == null || !(input.getItem() instanceof ItemFood)) {
            return null;
        }
        return FurnaceRecipes.smelting().getSmeltingResult(input);
    }

    private static final class FoodInputSlot extends Slot {
        private FoodInputSlot(boolean mainSlot) {
            super(mainSlot);
        }

        @Override
        public boolean isValidForSlot(ItemStack item) {
            return item != null && item.getItem() instanceof ItemFood;
        }

        @Override
        public String getUnlocalizedTooltip() {
            return "gui.tooltip.slot.foodfurnace";
        }
    }
}
