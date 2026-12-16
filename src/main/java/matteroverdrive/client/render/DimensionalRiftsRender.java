package matteroverdrive.client.render;

import matteroverdrive.Reference;
import matteroverdrive.api.inventory.IBlockScanner;
import matteroverdrive.client.RenderHandler;
import matteroverdrive.world.DimensionalRifts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import org.lwjgl.opengl.GL11;

/**
 * Renders the optional CE dimensional-rift field for scanners that opt in.
 * The field is cached until the player changes world or block, avoiding CE's
 * per-frame noise regeneration while preserving its legacy 1.7.10 world API.
 */
public class DimensionalRiftsRender implements IWorldLastRenderer {
    private static final int GRID_SIZE = 128;
    private static final int GRID_HALF = GRID_SIZE / 2;
    private static final double FIELD_HEIGHT = 5.0D;
    private static final double HEIGHT_SMOOTHING = 0.05D;
    private static final float ACTIVE_THRESHOLD = 0.01F;

    private final float[][] points = new float[GRID_SIZE][GRID_SIZE];
    private final DimensionalRifts dimensionalRifts = new DimensionalRifts(1.0D);
    private World cachedWorld;
    private int cachedCenterX = Integer.MIN_VALUE;
    private int cachedCenterZ = Integer.MIN_VALUE;
    private boolean hasWaves;
    private double lastY;

    @Override
    public void onRenderWorldLast(RenderHandler handler, RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        World world = minecraft.theWorld;
        if (player == null || world == null) {
            return;
        }

        ItemStack heldItem = player.getHeldItem();
        if (heldItem == null || heldItem.getItem() == null
                || !(heldItem.getItem() instanceof IBlockScanner)
                || !((IBlockScanner) heldItem.getItem()).showsGravitationalWaves(heldItem)) {
            return;
        }

        Entity viewEntity = minecraft.renderViewEntity != null ? minecraft.renderViewEntity : player;
        float partialTicks = event.partialTicks;
        double viewX = interpolate(viewEntity.lastTickPosX, viewEntity.posX, partialTicks);
        double viewY = interpolate(viewEntity.lastTickPosY, viewEntity.posY, partialTicks);
        double viewZ = interpolate(viewEntity.lastTickPosZ, viewEntity.posZ, partialTicks);

        if (lastY == 0.0D) {
            lastY = 64.0D;
        }
        if (viewEntity.onGround) {
            lastY += (viewY - lastY) * HEIGHT_SMOOTHING;
        }

        int centerX = (int) Math.floor(viewX);
        int centerZ = (int) Math.floor(viewZ);
        updateField(world, centerX, centerZ);
        if (!hasWaves) {
            return;
        }

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glPointSize(6.0F);
            GL11.glTranslated(-viewX, -viewY, -viewZ);

            renderSurface(centerX, centerZ, lastY - viewY);
            renderWavePoints(centerX, centerZ, lastY - viewY);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void updateField(World world, int centerX, int centerZ) {
        if (world == cachedWorld && centerX == cachedCenterX && centerZ == cachedCenterZ) {
            return;
        }

        cachedWorld = world;
        cachedCenterX = centerX;
        cachedCenterZ = centerZ;
        hasWaves = false;
        for (int x = 0; x < GRID_SIZE; x++) {
            double xFade = Math.sin((x / (double) GRID_SIZE) * Math.PI);
            for (int z = 0; z < GRID_SIZE; z++) {
                double zFade = Math.sin((z / (double) GRID_SIZE) * Math.PI);
                float value = dimensionalRifts.getValueAt(world,
                        centerX + x - GRID_HALF, 0, centerZ + z - GRID_HALF);
                value *= (float) (xFade * zFade);
                points[x][z] = value;
                if (value > ACTIVE_THRESHOLD) {
                    hasWaves = true;
                }
            }
        }
    }

    private void renderSurface(int centerX, int centerZ, double yOffset) {
        Tessellator tessellator = Tessellator.instance;
        GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_LINE);
        tessellator.startDrawingQuads();
        for (int z = 0; z < GRID_SIZE; z++) {
            for (int x = 0; x < GRID_SIZE; x++) {
                float intensity = points[x][z];
                if (intensity <= ACTIVE_THRESHOLD) {
                    continue;
                }

                setVertexColor(tessellator, intensity);
                double worldX = centerX + x - GRID_HALF;
                double worldZ = centerZ + z - GRID_HALF;
                tessellator.addVertex(worldX, yOffset + getPointSafe(x, z) * FIELD_HEIGHT, worldZ);
                tessellator.addVertex(worldX, yOffset + getPointSafe(x, z + 1) * FIELD_HEIGHT, worldZ + 1.0D);
                tessellator.addVertex(worldX + 1.0D,
                        yOffset + getPointSafe(x + 1, z + 1) * FIELD_HEIGHT, worldZ + 1.0D);
                tessellator.addVertex(worldX + 1.0D,
                        yOffset + getPointSafe(x + 1, z) * FIELD_HEIGHT, worldZ);
            }
        }
        tessellator.draw();
        GL11.glPolygonMode(GL11.GL_FRONT_AND_BACK, GL11.GL_FILL);
    }

    private void renderWavePoints(int centerX, int centerZ, double yOffset) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawing(GL11.GL_POINTS);
        for (int z = 0; z < GRID_SIZE; z++) {
            for (int x = 0; x < GRID_SIZE; x++) {
                float intensity = points[x][z];
                if (intensity <= ACTIVE_THRESHOLD) {
                    continue;
                }
                setVertexColor(tessellator, intensity);
                tessellator.addVertex(centerX + x - GRID_HALF,
                        yOffset + intensity * FIELD_HEIGHT, centerZ + z - GRID_HALF);
            }
        }
        tessellator.draw();
    }

    private void setVertexColor(Tessellator tessellator, float intensity) {
        tessellator.setColorRGBA_F(
                Reference.COLOR_HOLO.getFloatR() * intensity,
                Reference.COLOR_HOLO.getFloatG() * intensity,
                Reference.COLOR_HOLO.getFloatB() * intensity,
                intensity);
    }

    private float getPointSafe(int x, int z) {
        int safeX = Math.max(0, Math.min(GRID_SIZE - 1, x));
        int safeZ = Math.max(0, Math.min(GRID_SIZE - 1, z));
        return points[safeX][safeZ];
    }

    private static double interpolate(double previous, double current, float partialTicks) {
        return previous + (current - previous) * partialTicks;
    }
}
