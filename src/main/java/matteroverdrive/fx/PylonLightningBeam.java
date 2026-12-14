package matteroverdrive.fx;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.World;

/** Short-lived CE-style electrical arc, sent to clients by the formed pylon. */
@SideOnly(Side.CLIENT)
public final class PylonLightningBeam extends EntityFX {
    private final double endX;
    private final double endY;
    private final double endZ;
    private final double length;
    private final float randomness;
    private final float speed;
    private final long visualSeed;

    public PylonLightningBeam(World world, double startX, double startY, double startZ,
                              double endX, double endY, double endZ, float randomness, float speed) {
        super(world, startX, startY, startZ, 0.0D, 0.0D, 0.0D);
        this.endX = endX;
        this.endY = endY;
        this.endZ = endZ;
        double dx = endX - startX;
        double dy = endY - startY;
        double dz = endZ - startZ;
        this.length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        this.randomness = Math.max(0.0F, randomness);
        this.speed = speed;
        this.visualSeed = this.rand.nextLong();
        this.particleMaxAge = 10 + this.rand.nextInt(10);
        this.particleAlpha = 1.0F;
        this.noClip = true;
        this.setSize(0.1F, 0.1F);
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
        if (this.length <= 0.0001D) {
            return;
        }

        double tickX = this.prevPosX + (this.posX - this.prevPosX) * (double) partialTicks - interpPosX;
        double tickY = this.prevPosY + (this.posY - this.prevPosY) * (double) partialTicks - interpPosY;
        double tickZ = this.prevPosZ + (this.posZ - this.prevPosZ) * (double) partialTicks - interpPosZ;
        double dirX = (this.endX - this.posX) / this.length;
        double dirY = (this.endY - this.posY) / this.length;
        double dirZ = (this.endZ - this.posZ) / this.length;
        int segments = Math.max(1, (int) Math.ceil(this.length * 10.0D));

        this.rand.setSeed((long) (this.particleAge * this.speed) + this.visualSeed);
        tessellator.setColorRGBA_F(this.particleRed, this.particleGreen, this.particleBlue, this.particleAlpha);
        tessellator.setBrightness(this.getBrightnessForRender(partialTicks));

        for (int segment = 0; segment < segments; segment++) {
            double from = segment / (double) segments;
            double to = (segment + 1) / (double) segments;
            double fromJitter = Math.sin(from * Math.PI) * this.randomness;
            double toJitter = Math.sin(to * Math.PI) * this.randomness;
            double fromX = from == 0.0D ? 0.0D : this.rand.nextGaussian() * fromJitter;
            double fromY = from == 0.0D ? 0.0D : this.rand.nextGaussian() * fromJitter;
            double fromZ = from == 0.0D ? 0.0D : this.rand.nextGaussian() * fromJitter;
            double toX = to == 1.0D ? 0.0D : this.rand.nextGaussian() * toJitter;
            double toY = to == 1.0D ? 0.0D : this.rand.nextGaussian() * toJitter;
            double toZ = to == 1.0D ? 0.0D : this.rand.nextGaussian() * toJitter;

            tessellator.addVertex(tickX + dirX * this.length * from + fromX,
                    tickY + dirY * this.length * from + fromY,
                    tickZ + dirZ * this.length * from + fromZ);
            tessellator.addVertex(tickX + dirX * this.length * to + toX,
                    tickY + dirY * this.length * to + toY,
                    tickZ + dirZ * this.length * to + toZ);
        }
    }
}
