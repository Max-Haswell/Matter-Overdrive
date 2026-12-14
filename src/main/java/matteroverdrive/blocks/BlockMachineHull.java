package matteroverdrive.blocks;

import cofh.api.block.IDismantleable;
import matteroverdrive.blocks.includes.MOBlock;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.ArrayList;

/**
 * CE machine-hull block behavior adapted to the legacy CoFH wrench API.
 */
public class BlockMachineHull extends MOBlock implements IDismantleable {
    public BlockMachineHull(Material material, String name) {
        super(material, name);
        setHardness(30.0F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    public ArrayList<ItemStack> dismantleBlock(EntityPlayer player, World world, int x, int y, int z,
                                                boolean returnDrops) {
        ArrayList<ItemStack> drops = new ArrayList<>(1);
        if (world.getBlock(x, y, z) != this) {
            return drops;
        }

        ItemStack blockDrop = new ItemStack(this);
        if (!world.setBlockToAir(x, y, z)) {
            return drops;
        }

        drops.add(blockDrop.copy());
        if (returnDrops) {
            ItemStack remaining = blockDrop.copy();
            if (!player.inventory.addItemStackToInventory(remaining)) {
                player.dropPlayerItemWithRandomChoice(remaining, false);
            }
        } else {
            dropBlockAsItem(world, x, y, z, blockDrop.copy());
        }
        return drops;
    }

    @Override
    public boolean canDismantle(EntityPlayer player, World world, int x, int y, int z) {
        return true;
    }
}
