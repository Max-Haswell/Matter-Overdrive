package matteroverdrive.world;

import matteroverdrive.util.math.MOMathHelper;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * Deterministic dimensional-efficiency field used by the CE Dimensional Pylon.
 * The CE implementation queried the client singleton for the seed; taking the
 * world explicitly keeps the same noise field available on dedicated servers.
 */
public class DimensionalRifts {
    private final double noiseScale;

    public DimensionalRifts(double noiseScale) {
        this.noiseScale = noiseScale;
    }

    public float getValueAt(World world, int x, int y, int z) {
        if (world == null) {
            return 0.0F;
        }

        // The CE noise is horizontal; y is intentionally not part of the field.
        float noise = (float) MOMathHelper.noise(x * noiseScale, world.getSeed(), z * noiseScale);
        float value = (float) (Math.pow(noise - 0.45F, 5.0D) * 180.0D);
        return MathHelper.clamp_float(value, 0.0F, 1.0F);
    }
}
