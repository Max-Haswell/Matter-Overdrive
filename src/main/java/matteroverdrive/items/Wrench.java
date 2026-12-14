package matteroverdrive.items;

import cofh.api.block.IDismantleable;
import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.wrench.IWrenchable;
import matteroverdrive.items.includes.MOBaseItem;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/**
 * Legacy 1.7.10 wrench with the CE block callback adapted to Forge's old
 * interaction event and CoFH dismantling interfaces.
 */
public class Wrench extends MOBaseItem {
    public Wrench(String name) {
        super(name);
        setMaxStackSize(1);
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world,
                                  int x, int y, int z, int side,
                                  float hitX, float hitY, float hitZ) {
        Block block = world.getBlock(x, y, z);
        if (block == null || block == Blocks.air) {
            return false;
        }

        PlayerInteractEvent event = new PlayerInteractEvent(player,
                PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, x, y, z, side, world);
        if (MinecraftForge.EVENT_BUS.post(event)
                || event.getResult() == Event.Result.DENY
                || event.useBlock == Event.Result.DENY
                || event.useItem == Event.Result.DENY) {
            return false;
        }

        boolean result = false;
        if (player.isSneaking() && block instanceof IDismantleable) {
            IDismantleable dismantleable = (IDismantleable) block;
            if (dismantleable.canDismantle(player, world, x, y, z)) {
                if (!world.isRemote) {
                    dismantleable.dismantleBlock(player, world, x, y, z, false);
                }
                result = true;
            }
        } else if (block instanceof IWrenchable) {
            // Stateful CE callbacks run on the server only. Returning false
            // leaves onItemUseFirst unhandled so normal block activation continues.
            if (!world.isRemote) {
                result = ((IWrenchable) block).onWrenchHit(stack, player, world,
                        x, y, z, side, hitX, hitY, hitZ);
            }
        } else if (!player.isSneaking()
                && block.rotateBlock(world, x, y, z, ForgeDirection.getOrientation(side))) {
            if (block == Blocks.chest) {
                TileEntity tile = world.getTileEntity(x, y, z);
                if (tile instanceof TileEntityChest) {
                    TileEntityChest chest = (TileEntityChest) tile;
                    if (chest.adjacentChestXNeg != null || chest.adjacentChestXPos != null
                            || chest.adjacentChestZNeg != null || chest.adjacentChestZPos != null) {
                        TileEntityChest masterChest = chest.adjacentChestXNeg == null && chest.adjacentChestZNeg == null
                                ? chest
                                : chest.adjacentChestXNeg == null ? chest.adjacentChestZNeg : chest.adjacentChestXNeg;
                        if (masterChest != chest) {
                            int masterX = masterChest.xCoord;
                            int masterY = masterChest.yCoord;
                            int masterZ = masterChest.zCoord;
                            int metadata = world.getBlockMetadata(masterX, masterY, masterZ);
                            world.setBlockMetadataWithNotify(masterX, masterY, masterZ, metadata ^ 1, 3);
                        } else {
                            block.rotateBlock(world, x, y, z, ForgeDirection.getOrientation(side));
                        }
                    }
                }
            }
            result = true;
        }

        if (result) {
            player.swingItem();
        }
        return result && !world.isRemote;
    }

    @Override
    public boolean hasDetails(ItemStack stack) {
        return true;
    }
}
