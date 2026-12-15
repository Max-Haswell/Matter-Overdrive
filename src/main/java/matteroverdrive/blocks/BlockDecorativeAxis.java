package matteroverdrive.blocks;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Legacy 1.7.10 adapter for the CE axis-oriented, full-cube decorative blocks.
 *
 * <p>The old renderer already represents the two visibly distinct CE states
 * (X versus Y/Z) with metadata 1 and 0. Keep those legacy values instead of
 * introducing new metadata or changing saved block/item data.</p>
 */
public class BlockDecorativeAxis extends BlockDecorative {
    public BlockDecorativeAxis(Material material, String blockName, String iconName,
                               float hardness, int harvestLevel, float resistance, int mapColor) {
        super(material, blockName, iconName, hardness, harvestLevel, resistance, mapColor);
        setRotated(true);
    }

    /** Selects the CE X-axis appearance when placed against a side on the X axis. */
    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ, int metadata) {
        if (metadata == 0 && (side == 4 || side == 5)) {
            return 1;
        }
        return metadata;
    }

    /**
     * BlockDecorative's legacy callback copies ItemStack damage after placement.
     * Preserve that behavior for explicit non-zero legacy variants, while
     * retaining the axis selected by onBlockPlaced for the normal item variant.
     */
    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        int metadata = world.getBlockMetadata(x, y, z);
        if (stack != null && stack.getItemDamage() != 0) {
            metadata = stack.getItemDamage();
        }
        if (world.getBlockMetadata(x, y, z) != metadata) {
            world.setBlockMetadataWithNotify(x, y, z, metadata, 2);
        }
    }

    /** The old wrench API can toggle the two visually distinct axis states. */
    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection side) {
        int metadata = world.getBlockMetadata(x, y, z);
        if (metadata != 0 && metadata != 1) {
            return false;
        }
        world.setBlockMetadataWithNotify(x, y, z, metadata == 0 ? 1 : 0, 3);
        return true;
    }
}
