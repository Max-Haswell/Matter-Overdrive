package matteroverdrive.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.api.wrench.IWrenchable;
import matteroverdrive.blocks.includes.MOBlockContainer;
import matteroverdrive.machines.dimensional_pylon.TileEntityMachineDimensionalPylon;
import matteroverdrive.util.MachineHelper;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Legacy block wrapper for the CE Dimensional Pylon.
 *
 * Metadata stores the three multiblock render states: standalone, controller,
 * and hidden structure member. The 1.7.10 wrench callback and rotateBlock()
 * both delegate to the existing 2 x 3 x 2 structure formation routine.
 */
public class BlockPylon extends MOBlockContainer implements IWrenchable {
    public static final int TYPE_NORMAL = 0;
    public static final int TYPE_MAIN = 1;
    public static final int TYPE_DUMMY = 2;

    private int renderId;

    @SideOnly(Side.CLIENT)
    private IIcon constructionIcon;

    public BlockPylon(Material material, String name) {
        super(material, name);
        setHardness(8.0F);
        setLightOpacity(0);
        setResistance(9.0F);
        setHarvestLevel("pickaxe", 2);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        constructionIcon = register.registerIcon(Reference.MOD_ID + ":construction_block");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        return constructionIcon;
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    public void setRenderId(int renderId) {
        this.renderId = renderId;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMachineDimensionalPylon();
    }

    @Override
    public int damageDropped(int metadata) {
        return TYPE_NORMAL;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        if (world.getBlockMetadata(x, y, z) == TYPE_DUMMY) {
            return false;
        }

        ForgeDirection direction = ForgeDirection.getOrientation(side);
        int adjacentX = x + direction.offsetX;
        int adjacentY = y + direction.offsetY;
        int adjacentZ = z + direction.offsetZ;
        if (world.getBlock(adjacentX, adjacentY, adjacentZ) == this
                && world.getBlockMetadata(adjacentX, adjacentY, adjacentZ) == TYPE_DUMMY) {
            return false;
        }
        return super.shouldSideBeRendered(world, x, y, z, side);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        // MOBlock normally stores horizontal facing in metadata; the pylon uses
        // metadata exclusively for its multiblock role, so placed blocks start standalone.
        world.setBlockMetadataWithNotify(x, y, z, TYPE_NORMAL, 2);
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof TileEntityMachineDimensionalPylon) {
            ((TileEntityMachineDimensionalPylon) tile).onPlaced(world, placer);
        }
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection axis) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityMachineDimensionalPylon
                && ((TileEntityMachineDimensionalPylon) tile).tryFormStructure(world, x, y, z);
    }

    @Override
    public boolean onWrenchHit(ItemStack stack, EntityPlayer player, World world,
                               int x, int y, int z, int side,
                               float hitX, float hitY, float hitZ) {
        TileEntity tile = world.getTileEntity(x, y, z);
        return tile instanceof TileEntityMachineDimensionalPylon
                && ((TileEntityMachineDimensionalPylon) tile).tryFormStructure(world, x, y, z);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side,
                                    float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }

        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof TileEntityMachineDimensionalPylon)) {
            return false;
        }

        TileEntityMachineDimensionalPylon pylon = (TileEntityMachineDimensionalPylon) tile;
        if (!pylon.isPartOfStructure()) {
            return false;
        }

        return MachineHelper.canOpenMachine(world, pylon.getMainX(), pylon.getMainY(), pylon.getMainZ(),
                player, true, "alert.no_rights");
    }
}
