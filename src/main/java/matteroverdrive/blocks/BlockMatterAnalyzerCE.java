package matteroverdrive.blocks;

import matteroverdrive.machines.analyzer.TileEntityMachineMatterAnalyzerCE;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Legacy-API adapter for the CE Analyzer tile behavior.
 *
 * <p>Keep the original BlockMatterAnalyzer superclass so its block properties,
 * textures, and registry identity remain unchanged.</p>
 */
public class BlockMatterAnalyzerCE extends BlockMatterAnalyzer {
    public BlockMatterAnalyzerCE(Material material, String name) {
        super(material, name);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMachineMatterAnalyzerCE();
    }
}
