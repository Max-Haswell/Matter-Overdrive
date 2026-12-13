package matteroverdrive.items;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.init.MatterOverdriveBlocks;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.init.MatterOverdriveFluids;
import matteroverdrive.items.includes.MOBaseItem;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

public class MatterContainer extends MOBaseItem {
    // Keep the legacy FluidContainerRegistry amount (32 mB) while adding machine transfer support.
    private static final int FLUID_TRANSFER_AMOUNT = 32;

    IIcon centerFill;
    IIcon bottomFill;
    boolean isFull;

    public MatterContainer(String name, boolean isFull) {
        super(name);
        this.isFull = isFull;
        setMaxStackSize(8);
    }

    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        this.itemIcon = iconRegister.registerIcon(Reference.MOD_ID + ":" + "container");
        centerFill = iconRegister.registerIcon(Reference.MOD_ID + ":" + "container_center_fill");
        bottomFill = iconRegister.registerIcon(Reference.MOD_ID + ":" + "container_bottom_fill");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return isFull;
    }

    @Override
    public int getRenderPasses(int metadata) {
        return isFull ? 3 : 1;
    }

    /**
     * Transfer one legacy container's worth of matter plasma to or from a machine.
     * Returning null lets the original block pickup/placement behavior continue.
     */
    private ItemStack transferFluidToHandler(ItemStack itemStack, World world, EntityPlayer player, MovingObjectPosition hit) {
        if (MatterOverdriveFluids.matterPlasma == null
                || !player.canPlayerEdit(hit.blockX, hit.blockY, hit.blockZ, hit.sideHit, itemStack)) {
            return null;
        }

        TileEntity tileEntity = world.getTileEntity(hit.blockX, hit.blockY, hit.blockZ);
        if (!(tileEntity instanceof IFluidHandler)) {
            return null;
        }

        IFluidHandler handler = (IFluidHandler) tileEntity;
        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        FluidStack containerFluid = new FluidStack(MatterOverdriveFluids.matterPlasma, FLUID_TRANSFER_AMOUNT);

        if (isFull) {
            int simulatedFill = handler.fill(side, containerFluid, false);
            if (simulatedFill != FLUID_TRANSFER_AMOUNT) {
                return null;
            }
            if (world.isRemote) {
                return itemStack;
            }

            int filled = handler.fill(side, containerFluid, true);
            return filled == FLUID_TRANSFER_AMOUNT
                    ? darinFluid(itemStack, player, MatterOverdriveItems.matterContainer)
                    : null;
        }

        FluidStack simulatedDrain = handler.drain(side, FLUID_TRANSFER_AMOUNT, false);
        if (!isMatterPlasma(simulatedDrain) || simulatedDrain.amount != FLUID_TRANSFER_AMOUNT) {
            return null;
        }
        if (world.isRemote) {
            return itemStack;
        }

        FluidStack drained = handler.drain(side, FLUID_TRANSFER_AMOUNT, true);
        if (!isMatterPlasma(drained) || drained.amount != FLUID_TRANSFER_AMOUNT) {
            return null;
        }
        return darinFluid(itemStack, player, MatterOverdriveItems.matterContainerFull);
    }

    private boolean isMatterPlasma(FluidStack fluidStack) {
        return fluidStack != null && fluidStack.getFluid() == MatterOverdriveFluids.matterPlasma;
    }

    public ItemStack onItemRightClick(ItemStack itemStack, World world, EntityPlayer entityPlayer) {
        MovingObjectPosition movingobjectposition = this.getMovingObjectPositionFromPlayer(world, entityPlayer, !isFull);

        if (movingobjectposition == null) {
            return itemStack;
        } else {
            if (movingobjectposition.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                int i = movingobjectposition.blockX;
                int j = movingobjectposition.blockY;
                int k = movingobjectposition.blockZ;

                ItemStack transferred = transferFluidToHandler(itemStack, world, entityPlayer, movingobjectposition);
                if (transferred != null) {
                    return transferred;
                }

                if (!world.canMineBlock(entityPlayer, i, j, k)) {
                    return itemStack;
                }

                if (!isFull) {
                    if (!entityPlayer.canPlayerEdit(i, j, k, movingobjectposition.sideHit, itemStack)) {
                        return itemStack;
                    }

                    Block block = world.getBlock(i, j, k);
                    int l = world.getBlockMetadata(i, j, k);

                    if (block == MatterOverdriveBlocks.blockMatterPlasma && l == 0) {
                        world.setBlockToAir(i, j, k);
                        return this.darinFluid(itemStack, entityPlayer, MatterOverdriveItems.matterContainerFull);
                    }
                } else {
                    if (!this.isFull) {
                        return new ItemStack(MatterOverdriveItems.matterContainer);
                    }

                    if (movingobjectposition.sideHit == 0) {
                        --j;
                    }

                    if (movingobjectposition.sideHit == 1) {
                        ++j;
                    }

                    if (movingobjectposition.sideHit == 2) {
                        --k;
                    }

                    if (movingobjectposition.sideHit == 3) {
                        ++k;
                    }

                    if (movingobjectposition.sideHit == 4) {
                        --i;
                    }

                    if (movingobjectposition.sideHit == 5) {
                        ++i;
                    }

                    if (!entityPlayer.canPlayerEdit(i, j, k, movingobjectposition.sideHit, itemStack)) {
                        return itemStack;
                    }

                    if (this.tryPlaceContainedLiquid(world, i, j, k) && !entityPlayer.capabilities.isCreativeMode) {
                        itemStack.stackSize--;
                        if (itemStack.stackSize > 1) {
                            if (!entityPlayer.inventory.addItemStackToInventory(new ItemStack(MatterOverdriveItems.matterContainer))) {
                                entityPlayer.dropPlayerItemWithRandomChoice(new ItemStack(MatterOverdriveItems.matterContainer), false);
                            }
                        } else if (itemStack.stackSize <= 0) {
                            return new ItemStack(MatterOverdriveItems.matterContainer);
                        }
                    }
                }
            }
        }
        return itemStack;
    }

    private ItemStack darinFluid(ItemStack itemStack, EntityPlayer entityPlayer, Item item) {
        if (entityPlayer.capabilities.isCreativeMode) {
            return itemStack;
        } else if (--itemStack.stackSize <= 0) {
            return new ItemStack(item);
        } else {
            if (!entityPlayer.inventory.addItemStackToInventory(new ItemStack(item))) {
                entityPlayer.dropPlayerItemWithRandomChoice(new ItemStack(item, 1, 0), false);
            }

            return itemStack;
        }
    }

    public boolean tryPlaceContainedLiquid(World world, int x, int y, int z) {
        if (!isFull) {
            return false;
        } else {
            Material material = world.getBlock(x, y, z).getMaterial();

            if (!world.isAirBlock(x, y, z)) {
                return false;
            } else {
                if (!world.isRemote && !material.isLiquid()) {
                    world.func_147480_a(x, y, z, true);
                }

                world.setBlock(x, y, z, MatterOverdriveBlocks.blockMatterPlasma, 0, 3);

                return true;
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        if (pass == 1 && isFull) {
            return centerFill;
        } else if (pass == 2 && isFull) {
            return bottomFill;
        } else {
            return itemIcon;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack itemStack, int pass) {
        if (pass == 1 && isFull) {
            return Reference.COLOR_MATTER.getColor();
        } else if (pass == 2 && isFull) {
            return Reference.COLOR_YELLOW_STRIPES.getColor();
        }
        return super.getColorFromItemStack(itemStack, pass);
    }
}
