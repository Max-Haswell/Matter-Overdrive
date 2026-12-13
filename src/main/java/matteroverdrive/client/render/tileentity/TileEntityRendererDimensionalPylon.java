package matteroverdrive.client.render.tileentity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.blocks.BlockPylon;
import matteroverdrive.machines.dimensional_pylon.TileEntityMachineDimensionalPylon;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.AdvancedModelLoader;
import net.minecraftforge.client.model.IModelCustom;
import org.lwjgl.opengl.GL11;

/** Renders the tall OBJ model from the pylon's controller block. */
@SideOnly(Side.CLIENT)
public class TileEntityRendererDimensionalPylon extends TileEntitySpecialRenderer {
    private static final ResourceLocation TEXTURE = new ResourceLocation(Reference.PATH_BLOCKS + "pylon.png");
    private final IModelCustom model = AdvancedModelLoader.loadModel(
            new ResourceLocation(Reference.PATH_MODEL_BLOCKS + "pylon.obj"));

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTick) {
        if (!(tileEntity instanceof TileEntityMachineDimensionalPylon)
                || tileEntity.getWorldObj() == null
                || tileEntity.getWorldObj().getBlockMetadata(tileEntity.xCoord, tileEntity.yCoord,
                tileEntity.zCoord) != BlockPylon.TYPE_MAIN) {
            return;
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        bindTexture(TEXTURE);
        model.renderAll();
        GL11.glPopMatrix();
    }
}
