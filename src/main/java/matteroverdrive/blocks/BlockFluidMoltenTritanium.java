package matteroverdrive.blocks;

import net.minecraft.block.material.Material;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidFinite;
import net.minecraftforge.fluids.Fluid;

/**
 * Legacy-API adaptation of the CE molten-tritanium displacement rule.
 *
 * Keep the 1.7.10 finite-fluid implementation (and its existing block
 * registration) while preventing it from replacing other liquid blocks.
 */
public class BlockFluidMoltenTritanium extends BlockFluidFinite {
    public BlockFluidMoltenTritanium(Fluid fluid, Material material) {
        super(fluid, material);
    }

    @Override
    public boolean canDisplace(IBlockAccess world, int x, int y, int z) {
        return !world.getBlock(x, y, z).getMaterial().isLiquid()
                && super.canDisplace(world, x, y, z);
    }

    @Override
    public boolean displaceIfPossible(World world, int x, int y, int z) {
        return !world.getBlock(x, y, z).getMaterial().isLiquid()
                && super.displaceIfPossible(world, x, y, z);
    }
}
