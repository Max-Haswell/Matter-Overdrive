package matteroverdrive.client.render.tileentity;

import matteroverdrive.Reference;
import matteroverdrive.tile.TileEntityGravitationalAnomaly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Sphere;

/**
 * Client-only rendering adaptation of the CE event-horizon and accretion-disk effect.
 * This changes visuals only; anomaly tick cadence and block/entity guards remain in
 * the legacy tile entity.
 */
public class TileEntityRendererGravitationalAnomaly extends TileEntitySpecialRenderer {
    public static final ResourceLocation core = new ResourceLocation(
            Reference.PATH_BLOCKS + "gravitational_anomaly_core.png");
    public static final ResourceLocation black = new ResourceLocation(Reference.PATH_BLOCKS + "black.png");

    private final Sphere sphereModel = new Sphere();

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if (!(tileEntity instanceof TileEntityGravitationalAnomaly) || tileEntity.getWorldObj() == null) {
            return;
        }

        TileEntityGravitationalAnomaly anomaly = (TileEntityGravitationalAnomaly) tileEntity;
        World world = tileEntity.getWorldObj();
        double eventHorizon = anomaly.getEventHorizon();
        if (Double.isNaN(eventHorizon) || Double.isInfinite(eventHorizon) || eventHorizon <= 0.0D) {
            return;
        }

        long worldTime = world.getTotalWorldTime();
        double animatedRadius = eventHorizon * (Math.sin(worldTime * 0.1D) * 0.1D + 0.9D);

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            renderEventHorizon(x, y, z, worldTime, animatedRadius);
            renderAccretionDisk(x, y, z, worldTime, animatedRadius);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void renderEventHorizon(double x, double y, double z, long worldTime, double radius) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            GL11.glRotatef((float) (worldTime % 360L), 0.0F, 0.0F, 1.0F);
            bindTexture(black);
            GL11.glScalef((float) radius, (float) radius, (float) radius);
            GL11.glColor4f(0.0F, 0.0F, 0.0F, 1.0F);
            sphereModel.draw(0.33F, 8, 8);
        } finally {
            GL11.glPopMatrix();
        }

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            GL11.glRotatef((float) (worldTime % 360L), 0.0F, 1.0F, 0.0F);
            bindTexture(black);
            float outerRadius = (float) radius + 0.5F;
            GL11.glScalef(outerRadius, outerRadius, outerRadius);
            GL11.glColor4f(0.0F, 0.0F, 0.2F, 0.8F);
            sphereModel.draw(0.33F, 8, 8);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void renderAccretionDisk(double x, double y, double z, long worldTime, double radius) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDisable(GL11.GL_LIGHTING);
            // The quad is two-sided, so the disk remains visible from either side of the camera.
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glTranslated(x + 0.5D, y + 0.5D, z + 0.5D);
            GL11.glRotatef(RenderManager.instance.playerViewY, 0.0F, -1.0F, 0.0F);
            GL11.glRotatef(RenderManager.instance.playerViewX, 1.0F, 0.0F, 0.0F);
            // Rotate around the billboard's local normal so the disk still animates in its plane.
            GL11.glRotatef((float) (worldTime % 360L), 0.0F, 0.0F, 1.0F);
            bindTexture(core);
            // Keep the core texture's blue-gray colors instead of tinting it red.
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(-radius, -radius, 0.0D, 0.0D, 0.0D);
            tessellator.addVertexWithUV(radius, -radius, 0.0D, 1.0D, 0.0D);
            tessellator.addVertexWithUV(radius, radius, 0.0D, 1.0D, 1.0D);
            tessellator.addVertexWithUV(-radius, radius, 0.0D, 0.0D, 1.0D);
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
