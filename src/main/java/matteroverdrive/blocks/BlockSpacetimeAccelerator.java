package matteroverdrive.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.blocks.includes.MOBlockMachine;
import matteroverdrive.handler.ConfigurationHandler;
import matteroverdrive.tile.TileEntityMachineSpacetimeAccelerator;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * A 1.7.10 block wrapper for the CE Spacetime Accelerator.
 *
 * CE's block model is a three-piece cuboid mesh whose faces use cropped regions
 * of two texture sheets. RendererBlockSpacetimeAccelerator restores that mesh;
 * these per-face sprites are the equivalent of the original model's UV crops.
 */
public class BlockSpacetimeAccelerator extends MOBlockMachine {
    public static final int PART_DEFAULT = -1;
    public static final int PART_BOTTOM = 0;
    public static final int PART_MIDDLE = 1;
    public static final int PART_TOP = 2;

    private int renderId;
    private int renderPart = PART_DEFAULT;
    public boolean showWave = true;

    @SideOnly(Side.CLIENT)
    private IIcon sideIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topBottomIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomSideNorthSouthIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomSideEastWestIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomFaceIcon;
    @SideOnly(Side.CLIENT)
    private IIcon middleSideIcon;
    @SideOnly(Side.CLIENT)
    private IIcon middleTopIcon;
    @SideOnly(Side.CLIENT)
    private IIcon middleBottomIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topSideNorthSouthIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topSideEastWestIcon;
    @SideOnly(Side.CLIENT)
    private IIcon topFaceIcon;

    public BlockSpacetimeAccelerator(Material material, String name) {
        super(material, name);
        setHardness(20.0F);
        setResistance(9.0F);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(1.0F);
        setHasGui(true);
        setBlockBounds(4.0F / 16.0F, 0.0F, 4.0F / 16.0F,
                12.0F / 16.0F, 1.0F, 12.0F / 16.0F);
    }

    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        super.onConfigChanged(config);
        showWave = config.getMachineBool(getUnlocalizedName(), "wave_particle", true,
                "Show the wave particle when the machine is active.");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        sideIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_sides");
        topBottomIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_top_bottom");
        bottomSideNorthSouthIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_bottom_sides_ns");
        bottomSideEastWestIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_bottom_sides_ew");
        bottomFaceIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_bottom_face");
        middleSideIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_middle_sides");
        middleTopIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_middle_top");
        middleBottomIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_middle_bottom");
        topSideNorthSouthIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_top_sides_ns");
        topSideEastWestIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_top_sides_ew");
        topFaceIcon = register.registerIcon(Reference.MOD_ID + ":spacetime_accelerator_top_face");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        if (renderPart == PART_BOTTOM) {
            if (side == 0) {
                return mapIconToFace(bottomFaceIcon, side);
            }
            IIcon icon = side == 4 || side == 5 ? bottomSideEastWestIcon : bottomSideNorthSouthIcon;
            return mapIconToFace(icon, side);
        }
        if (renderPart == PART_MIDDLE) {
            if (side == 0) {
                return mapIconToFace(middleBottomIcon, side);
            }
            if (side == 1) {
                return mapIconToFace(middleTopIcon, side);
            }
            return mapIconToFace(middleSideIcon, side);
        }
        if (renderPart == PART_TOP) {
            if (side == 1) {
                return mapIconToFace(topFaceIcon, side);
            }
            IIcon icon = side == 4 || side == 5 ? topSideEastWestIcon : topSideNorthSouthIcon;
            return mapIconToFace(icon, side);
        }

        // Safe fallback for vanilla callers that do not use the custom renderer.
        return side == 0 || side == 1 ? topBottomIcon : sideIcon;
    }

    /**
     * RenderBlocks normally crops an icon's UVs to the block-space bounds. These
     * sprites are already cropped from the CE texture sheets, so remap each face's
     * bounds to the full sprite to avoid sampling only its center pixels.
     */
    @SideOnly(Side.CLIENT)
    private IIcon mapIconToFace(IIcon icon, int side) {
        if (icon == null) {
            return null;
        }

        float minX;
        float maxX;
        float minY;
        float maxY;
        float minZ;
        float maxZ;
        if (renderPart == PART_BOTTOM) {
            minX = 4.0F / 16.0F;
            maxX = 12.0F / 16.0F;
            minY = 0.0F;
            maxY = 8.0F / 16.0F;
            minZ = 4.0F / 16.0F;
            maxZ = 12.0F / 16.0F;
        } else if (renderPart == PART_MIDDLE) {
            minX = 3.0F / 16.0F;
            maxX = 13.0F / 16.0F;
            minY = 8.0F / 16.0F;
            maxY = 13.0F / 16.0F;
            minZ = 3.0F / 16.0F;
            maxZ = 13.0F / 16.0F;
        } else {
            minX = 4.0F / 16.0F;
            maxX = 12.0F / 16.0F;
            minY = 13.0F / 16.0F;
            maxY = 1.0F;
            minZ = 4.0F / 16.0F;
            maxZ = 12.0F / 16.0F;
        }

        float minU;
        float maxU;
        float minV;
        float maxV;
        if (side == 0 || side == 1) {
            minU = minX;
            maxU = maxX;
            minV = minZ;
            maxV = maxZ;
        } else if (side == 2 || side == 3) {
            minU = minX;
            maxU = maxX;
            minV = minY;
            maxV = maxY;
        } else {
            minU = minZ;
            maxU = maxZ;
            minV = minY;
            maxV = maxY;
        }

        return new FaceMappedIcon(icon, minU, maxU, minV, maxV);
    }

    @SideOnly(Side.CLIENT)
    private static final class FaceMappedIcon implements IIcon {
        private final IIcon icon;
        private final float minU;
        private final float maxU;
        private final float minV;
        private final float maxV;

        private FaceMappedIcon(IIcon icon, float minU, float maxU, float minV, float maxV) {
            this.icon = icon;
            this.minU = minU;
            this.maxU = maxU;
            this.minV = minV;
            this.maxV = maxV;
        }

        @Override
        public int getIconWidth() {
            return icon.getIconWidth();
        }

        @Override
        public int getIconHeight() {
            return icon.getIconHeight();
        }

        @Override
        public float getMinU() {
            return icon.getMinU();
        }

        @Override
        public float getMaxU() {
            return icon.getMaxU();
        }

        @Override
        public float getInterpolatedU(double u) {
            return icon.getInterpolatedU((u - minU * 16.0D) / (maxU - minU));
        }

        @Override
        public float getMinV() {
            return icon.getMinV();
        }

        @Override
        public float getMaxV() {
            return icon.getMaxV();
        }

        @Override
        public float getInterpolatedV(double v) {
            return icon.getInterpolatedV((v - minV * 16.0D) / (maxV - minV));
        }

        @Override
        public String getIconName() {
            return icon.getIconName();
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        // The lower and upper boxes meet the middle box; their internal faces are
        // omitted in the CE model as well.
        if (renderPart == PART_BOTTOM && side == 1) {
            return false;
        }
        if (renderPart == PART_TOP && side == 0) {
            return false;
        }
        return super.shouldSideBeRendered(world, x, y, z, side);
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    public void setRenderId(int renderId) {
        this.renderId = renderId;
    }

    public void setRenderPart(int renderPart) {
        this.renderPart = renderPart;
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(4.0F / 16.0F, 0.0F, 4.0F / 16.0F,
                12.0F / 16.0F, 1.0F, 12.0F / 16.0F);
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
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMachineSpacetimeAccelerator();
    }
}
