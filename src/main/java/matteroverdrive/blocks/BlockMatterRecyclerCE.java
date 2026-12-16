package matteroverdrive.blocks;

import matteroverdrive.tile.TileEntityMachineMatterRecyclerCE;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Reuses the legacy Recycler block and its registry identity while constructing
 * the small CE-compatible tile adapter.
 */
public class BlockMatterRecyclerCE extends BlockMatterRecycler {
    public BlockMatterRecyclerCE(Material material, String name) {
        super(material, name);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMachineMatterRecyclerCE();
    }
}
