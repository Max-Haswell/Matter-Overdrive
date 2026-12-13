package matteroverdrive.client.render.block;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import cpw.mods.fml.client.registry.RenderingRegistry;
import matteroverdrive.blocks.BlockSpacetimeAccelerator;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import org.lwjgl.opengl.GL11;

/** Renders the CE accelerator's three cuboids with their corresponding texture-sheet UV regions. */
public class RendererBlockSpacetimeAccelerator implements ISimpleBlockRenderingHandler {
    private final int renderId;

    public RendererBlockSpacetimeAccelerator() {
        renderId = RenderingRegistry.getNextAvailableRenderId();
    }

    @Override
    public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
        if (!(block instanceof BlockSpacetimeAccelerator)) {
            return;
        }

        BlockSpacetimeAccelerator accelerator = (BlockSpacetimeAccelerator) block;
        GL11.glPushMatrix();
        GL11.glRotatef(90.0F, 0.0F, 1.0F, 0.0F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);

        Tessellator tessellator = Tessellator.instance;
        try {
            tessellator.startDrawingQuads();
            renderBox(accelerator, renderer, tessellator, BlockSpacetimeAccelerator.PART_BOTTOM,
                    4.0F / 16.0F, 0.0F, 4.0F / 16.0F,
                    12.0F / 16.0F, 8.0F / 16.0F, 12.0F / 16.0F,
                    true, false);
            renderBox(accelerator, renderer, tessellator, BlockSpacetimeAccelerator.PART_MIDDLE,
                    3.0F / 16.0F, 8.0F / 16.0F, 3.0F / 16.0F,
                    13.0F / 16.0F, 13.0F / 16.0F, 13.0F / 16.0F,
                    true, true);
            renderBox(accelerator, renderer, tessellator, BlockSpacetimeAccelerator.PART_TOP,
                    4.0F / 16.0F, 13.0F / 16.0F, 4.0F / 16.0F,
                    12.0F / 16.0F, 1.0F, 12.0F / 16.0F,
                    false, true);
            tessellator.draw();
        } finally {
            accelerator.setRenderPart(BlockSpacetimeAccelerator.PART_DEFAULT);
            accelerator.setBlockBoundsForItemRender();
            renderer.setRenderBoundsFromBlock(accelerator);
            GL11.glPopMatrix();
        }
    }

    private static void renderBox(BlockSpacetimeAccelerator block, RenderBlocks renderer,
                                  Tessellator tessellator, int part,
                                  float minX, float minY, float minZ,
                                  float maxX, float maxY, float maxZ,
                                  boolean renderDown, boolean renderUp) {
        block.setRenderPart(part);
        block.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
        renderer.setRenderBoundsFromBlock(block);

        if (renderDown) {
            tessellator.setNormal(0.0F, -1.0F, 0.0F);
            renderer.renderFaceYNeg(block, 0.0D, 0.0D, 0.0D, icon(block, 0));
        }
        if (renderUp) {
            tessellator.setNormal(0.0F, 1.0F, 0.0F);
            renderer.renderFaceYPos(block, 0.0D, 0.0D, 0.0D, icon(block, 1));
        }

        tessellator.setNormal(0.0F, 0.0F, -1.0F);
        renderer.renderFaceZNeg(block, 0.0D, 0.0D, 0.0D, icon(block, 2));
        tessellator.setNormal(0.0F, 0.0F, 1.0F);
        renderer.renderFaceZPos(block, 0.0D, 0.0D, 0.0D, icon(block, 3));
        tessellator.setNormal(-1.0F, 0.0F, 0.0F);
        renderer.renderFaceXNeg(block, 0.0D, 0.0D, 0.0D, icon(block, 4));
        tessellator.setNormal(1.0F, 0.0F, 0.0F);
        renderer.renderFaceXPos(block, 0.0D, 0.0D, 0.0D, icon(block, 5));
    }

    private static IIcon icon(BlockSpacetimeAccelerator block, int side) {
        return block.getIcon(side, 0);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
                                    RenderBlocks renderer) {
        if (!(block instanceof BlockSpacetimeAccelerator)) {
            return false;
        }

        BlockSpacetimeAccelerator accelerator = (BlockSpacetimeAccelerator) block;
        try {
            renderWorldBox(accelerator, world, x, y, z, renderer, BlockSpacetimeAccelerator.PART_BOTTOM,
                    4.0F / 16.0F, 0.0F, 4.0F / 16.0F,
                    12.0F / 16.0F, 8.0F / 16.0F, 12.0F / 16.0F);
            renderWorldBox(accelerator, world, x, y, z, renderer, BlockSpacetimeAccelerator.PART_MIDDLE,
                    3.0F / 16.0F, 8.0F / 16.0F, 3.0F / 16.0F,
                    13.0F / 16.0F, 13.0F / 16.0F, 13.0F / 16.0F);
            renderWorldBox(accelerator, world, x, y, z, renderer, BlockSpacetimeAccelerator.PART_TOP,
                    4.0F / 16.0F, 13.0F / 16.0F, 4.0F / 16.0F,
                    12.0F / 16.0F, 1.0F, 12.0F / 16.0F);
        } finally {
            accelerator.setRenderPart(BlockSpacetimeAccelerator.PART_DEFAULT);
            accelerator.setBlockBoundsForItemRender();
            renderer.setRenderBoundsFromBlock(accelerator);
        }
        return true;
    }

    private static void renderWorldBox(BlockSpacetimeAccelerator block, IBlockAccess world,
                                      int x, int y, int z, RenderBlocks renderer, int part,
                                      float minX, float minY, float minZ,
                                      float maxX, float maxY, float maxZ) {
        block.setRenderPart(part);
        block.setBlockBounds(minX, minY, minZ, maxX, maxY, maxZ);
        renderer.setRenderBoundsFromBlock(block);
        renderer.renderStandardBlock(block, x, y, z);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return renderId;
    }
}
