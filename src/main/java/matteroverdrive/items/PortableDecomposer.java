package matteroverdrive.items;

import matteroverdrive.init.MatterOverdriveFluids;
import matteroverdrive.items.includes.MOItemEnergyContainer;
import matteroverdrive.util.MatterHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import java.text.DecimalFormat;
import java.util.List;

/**
 * Legacy 1.7.10 adapter for the CE portable decomposer's matter storage and
 * fluid transfer behavior. The RF item-container API and persisted NBT keys
 * remain those of the 1.7.10 base mod.
 */
public class PortableDecomposer extends MOItemEnergyContainer {
    private final int defaultMatter;
    private final float defaultMatterRatio;

    public PortableDecomposer(String name, int capacity, int chargeSpeed,
                              int defaultMatter, float defaultMatterRatio) {
        super(name, capacity, chargeSpeed, 0);
        this.defaultMatter = defaultMatter;
        this.defaultMatterRatio = defaultMatterRatio;
    }

    @Override
    public void addDetails(ItemStack itemstack, EntityPlayer player, List infos) {
        super.addDetails(itemstack, player, infos);
        infos.add(String.format("%s/%s %s",
                DecimalFormat.getIntegerInstance().format(getMatter(itemstack)),
                getMaxMatter(itemstack), MatterHelper.MATTER_UNIT));

        if (itemstack.getTagCompound() != null) {
            NBTTagList list = itemstack.getTagCompound().getTagList("Items", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < list.tagCount(); i++) {
                ItemStack stored = ItemStack.loadItemStackFromNBT(list.getCompoundTagAt(i));
                if (stored != null) {
                    infos.add(EnumChatFormatting.GRAY + stored.getDisplayName());
                }
            }
        }
    }

    @Override
    public boolean onItemUse(ItemStack itemStack, EntityPlayer entityPlayer, World world,
                             int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(x, y, z) instanceof IFluidHandler)) {
            return false;
        }

        // The old handler was only queried in simulate mode, while the item
        // immediately discarded that much Matter. Commit exactly the amount
        // accepted by the destination, on the authoritative side only.
        if (world.isRemote) {
            return true;
        }

        int available = getMatter(itemStack);
        if (available <= 0) {
            return true;
        }

        IFluidHandler handler = (IFluidHandler) world.getTileEntity(x, y, z);
        FluidStack fluidStack = new FluidStack(MatterOverdriveFluids.matterPlasma, available);
        int simulatedFill = handler.fill(ForgeDirection.getOrientation(side), fluidStack, false);
        simulatedFill = Math.max(0, Math.min(available, simulatedFill));
        if (simulatedFill > 0) {
            FluidStack committedFluid = new FluidStack(MatterOverdriveFluids.matterPlasma, simulatedFill);
            int filled = handler.fill(ForgeDirection.getOrientation(side), committedFluid, true);
            filled = Math.max(0, Math.min(simulatedFill, filled));
            if (filled > 0) {
                setMatter(itemStack, Math.max(0.0F, getStoredMatter(itemStack) - filled));
            }
        }
        return true;
    }

    public int getMatter(ItemStack itemStack) {
        float stored = getStoredMatter(itemStack);
        return stored <= 0.0F ? 0 : MathHelper.floor_float(stored);
    }

    private float getStoredMatter(ItemStack itemStack) {
        if (itemStack == null || itemStack.getTagCompound() == null
                || !itemStack.getTagCompound().hasKey("Matter")) {
            return 0.0F;
        }

        NBTTagCompound tag = itemStack.getTagCompound();
        float matter;
        if (tag.hasKey("Matter", Constants.NBT.TAG_FLOAT)) {
            matter = tag.getFloat("Matter");
        } else if (tag.hasKey("Matter", Constants.NBT.TAG_DOUBLE)) {
            matter = (float) tag.getDouble("Matter");
        } else {
            // Accept older integer-valued stacks as well as the float values
            // written by the original 1.7.10 decomposer.
            matter = tag.getInteger("Matter");
        }
        return Float.isNaN(matter) || Float.isInfinite(matter) ? 0.0F : Math.max(0.0F, matter);
    }

    public void setMatter(ItemStack itemStack, float matter) {
        if (itemStack.getTagCompound() == null) {
            itemStack.setTagCompound(new NBTTagCompound());
        }
        float safeMatter = Float.isNaN(matter) || Float.isInfinite(matter)
                ? 0.0F : Math.max(0.0F, matter);
        itemStack.getTagCompound().setFloat("Matter", safeMatter);
    }

    public float getMaxMatter(ItemStack itemStack) {
        if (itemStack.getTagCompound() != null && itemStack.getTagCompound().hasKey("MaxMatter")) {
            float maxMatter = itemStack.getTagCompound().getFloat("MaxMatter");
            if (!Float.isNaN(maxMatter) && !Float.isInfinite(maxMatter)) {
                return Math.max(0.0F, maxMatter);
            }
        }
        return Math.max(0, defaultMatter);
    }

    public boolean isStackListed(ItemStack decomposer, ItemStack itemStack) {
        if (decomposer.getTagCompound() == null || !MatterHelper.containsMatter(itemStack)) {
            return false;
        }

        NBTTagList stackList = decomposer.getTagCompound().getTagList("Items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < stackList.tagCount(); i++) {
            ItemStack stored = ItemStack.loadItemStackFromNBT(stackList.getCompoundTagAt(i));
            if (stored != null && stored.isItemEqual(itemStack)
                    && ItemStack.areItemStackTagsEqual(stored, itemStack)) {
                return true;
            }
        }
        return false;
    }

    public void addStackToList(ItemStack decomposer, ItemStack itemStack) {
        if (decomposer.getTagCompound() == null) {
            decomposer.setTagCompound(new NBTTagCompound());
        }

        NBTTagList list = decomposer.getTagCompound().getTagList("Items", Constants.NBT.TAG_COMPOUND);
        if (MatterHelper.containsMatter(itemStack)) {
            NBTTagCompound itemTag = new NBTTagCompound();
            itemStack.writeToNBT(itemTag);
            list.appendTag(itemTag);
        }
        decomposer.getTagCompound().setTag("Items", list);
    }

    public void decomposeItem(ItemStack decomposer, ItemStack itemStack) {
        if (!MatterHelper.containsMatter(itemStack) || !isStackListed(decomposer, itemStack)
                || defaultMatterRatio <= 0.0F) {
            return;
        }

        float matterPerItem = MatterHelper.getMatterAmountFromItem(itemStack) * defaultMatterRatio;
        if (matterPerItem <= 0.0F || Float.isNaN(matterPerItem) || Float.isInfinite(matterPerItem)) {
            return;
        }

        int energyPerItem = MathHelper.ceiling_float_int(matterPerItem / defaultMatterRatio);
        if (energyPerItem <= 0) {
            return;
        }

        float freeMatter = getMaxMatter(decomposer) - getStoredMatter(decomposer);
        int energyStored = Math.max(0, getEnergyStored(decomposer));
        if (freeMatter < matterPerItem || energyStored < energyPerItem) {
            return;
        }

        int countByMatter = (int) Math.floor(freeMatter / matterPerItem);
        int countByEnergy = energyStored / energyPerItem;
        int itemsTaken = Math.min(itemStack.stackSize, Math.min(countByMatter, countByEnergy));
        if (itemsTaken <= 0) {
            return;
        }

        setEnergyStored(decomposer, energyStored - itemsTaken * energyPerItem);
        setMatter(decomposer, getStoredMatter(decomposer) + itemsTaken * matterPerItem);
        itemStack.stackSize = Math.max(0, itemStack.stackSize - itemsTaken);
    }
}
