package matteroverdrive.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.blocks.includes.MOBlockMachine;
import matteroverdrive.client.render.block.MOBlockRenderer;
import matteroverdrive.tile.TileEntityMicrowave;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Overlay replacement for the legacy microwave block, with inventory bounds
 * matching the appliance's existing world bounds.
 */
public class BlockMicrowave extends MOBlockMachine {
    private static final float PIXEL = 1.0F / 16.0F;
    private static final int ITEM_FACING = 3;

    private IIcon frontIcon;
    private IIcon backIcon;

    public BlockMicrowave(Material material, String name) {
        super(material, name);
        setHardness(20.0F);
        setResistance(9.0F);
        setHarvestLevel("pickaxe", 2);
        setHasGui(true);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMicrowave();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side < 0 || side >= ForgeDirection.OPPOSITES.length) {
            return this.blockIcon;
        }
        if (side == meta) {
            return frontIcon;
        } else if (ForgeDirection.OPPOSITES[side] == meta) {
            return backIcon;
        }

        return this.blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister iconRegister) {
        this.blockIcon = iconRegister.registerIcon(Reference.MOD_ID + ":microwave");
        this.frontIcon = iconRegister.registerIcon(Reference.MOD_ID + ":microwave_front");
        this.backIcon = iconRegister.registerIcon(Reference.MOD_ID + ":microwave_back");
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return MOBlockRenderer.renderID;
    }

    /**
     * The shared inventory renderer forces metadata 3. The front and back
     * textures contain transparent pixels outside the microwave's reduced
     * bounds, so using the default full-cube item bounds exposes those pixels
     * as holes in NEI and held-item renders.
     */
    @Override
    public void setBlockBoundsForItemRender() {
        setBoundsForFacing(ITEM_FACING);
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBoundsForFacing(world.getBlockMetadata(x, y, z));
    }

    private void setBoundsForFacing(int metadata) {
        ForgeDirection direction = ForgeDirection.getOrientation(metadata);

        if (direction == ForgeDirection.WEST || direction == ForgeDirection.EAST) {
            setBlockBounds(3 * PIXEL, 0, PIXEL, 13 * PIXEL, 10 * PIXEL, 15 * PIXEL);
        } else {
            setBlockBounds(PIXEL, 0, 3 * PIXEL, 15 * PIXEL, 10 * PIXEL, 13 * PIXEL);
        }
    }
}
