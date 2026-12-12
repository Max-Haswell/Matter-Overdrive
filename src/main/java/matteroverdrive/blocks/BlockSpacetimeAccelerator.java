package matteroverdrive.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.blocks.includes.MOBlockMachine;
import matteroverdrive.tile.TileEntityMachineSpacetimeAccelerator;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * A 1.7.10 block wrapper for the CE Spacetime Accelerator.
 *
 * The CE block uses the 1.12 state/model system, so this backport uses the
 * legacy icon renderer while keeping the original machine's behavior and recipe.
 */
public class BlockSpacetimeAccelerator extends MOBlockMachine {
    @SideOnly(Side.CLIENT)
    private IIcon sideIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topBottomIcon;

    public BlockSpacetimeAccelerator(Material material, String name) {
        super(material, name);
        setHardness(20.0F);
        setResistance(9.0F);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(1.0F);
        setHasGui(true);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        sideIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_sides");
        topBottomIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_top_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return side == 0 || side == 1 ? topBottomIcon : sideIcon;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMachineSpacetimeAccelerator();
    }
}
