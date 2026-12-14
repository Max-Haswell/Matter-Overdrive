package matteroverdrive.fx;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.World;

/**
 * CE-style pylon corona rendered as an additive line loop on the legacy particle
 * renderer. This remains a client-only particle and never participates in world
 * collision or server-side pylon logic.
 */
@SideOnly(Side.CLIENT)
public final class LightningCircle extends EntityFX {
    private final float randomness;
    private final float speed;
    private final float initialScale;
    private final float growth;
    private final long visualSeed;

    public LightningCircle(World world, double x, double y, double z, float randomness, float speed,
                           float scale, float growth) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.particleMaxAge = 10 + this.rand.nextInt(10);
        this.randomness = Math.max(0.0F, randomness);
        this.speed = speed;
        this.initialScale = Math.max(0.0F, scale);
        this.growth = Math.max(0.0F, growth);
        this.visualSeed = this.rand.nextLong();
        this.particleAlpha = 1.0F;
        this.noClip = true;
        this.setSize((this.initialScale + this.growth) * 2.0F, Math.max(0.1F, this.randomness * 4.0F));
    }

    public void setColor(float red, float green, float blue) {
        this.particleRed = clampColor(red);
        this.particleGreen = clampColor(green);
        this.particleBlue = clampColor(blue);
        this.particleAlpha = 1.0F;
    }

    private static float clampColor(float color) {
        return Math.max(0.0F, Math.min(1.0F, color));
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setDead();
        }
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
                               float rotationYZ, float rotationXY, float rotationXZ) {
        float progress = Math.min(1.0F, (this.particleAge + partialTicks) / (float) this.particleMaxAge);
        float scale = this.initialScale + progress * this.growth;
        double tickX = this.prevPosX + (this.posX - this.prevPosX) * (double) partialTicks - interpPosX;
        double tickY = this.prevPosY + (this.posY - this.prevPosY) * (double) partialTicks - interpPosY;
        double tickZ = this.prevPosZ + (this.posZ - this.prevPosZ) * (double) partialTicks - interpPosZ;

        this.rand.setSeed((long) (this.particleAge * this.speed) + this.visualSeed);
        double jitterX = this.rand.nextGaussian() * this.randomness;
        double jitterY = this.rand.nextGaussian() * this.randomness;
        double jitterZ = this.rand.nextGaussian() * this.randomness;
        tessellator.setColorRGBA_F(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha);
        tessellator.setBrightness(this.getBrightnessForRender(partialTicks));

        for (double angle = 0.0D; angle < Math.PI * 2.0D; angle += 0.1D) {
            double firstX = Math.sin(angle) * scale + jitterX;
            double firstZ = Math.cos(angle) * scale + jitterZ;
            tessellator.addVertex(tickX + firstX, tickY + jitterY, tickZ + firstZ);

            jitterX += this.rand.nextGaussian() * this.randomness;
            jitterY += this.rand.nextGaussian() * this.randomness;
            jitterZ += this.rand.nextGaussian() * this.randomness;
            double nextAngle = angle + 0.1D;
            double nextX = Math.sin(nextAngle) * scale + jitterX;
            double nextZ = Math.cos(nextAngle) * scale + jitterZ;
            tessellator.addVertex(tickX + nextX, tickY + jitterY, tickZ + nextZ);
        }
    }
}
