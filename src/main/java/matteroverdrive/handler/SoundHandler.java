package matteroverdrive.handler;

import matteroverdrive.Reference;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.machines.MOTileEntityMachine;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import java.util.Random;

/** Legacy sound helper, extended to silence the Replicator's one-shot chime. */
public class SoundHandler {
    protected static Random soundRand = new Random();

    public static void PlaySoundAt(World world, String name, Entity entity) {
        PlaySoundAt(world, name, entity, 1.0f, 1.0f, 0.1f, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, Entity entity, float maxVolume) {
        PlaySoundAt(world, name, entity, maxVolume, 1f, 0.1f, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, Entity entity, float maxVolume, float maxPitch) {
        PlaySoundAt(world, name, entity, maxVolume, maxPitch, 0.1f, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, Entity entity, float maxVolume, float maxPitch,
                                   float maxVolumeDeviation) {
        PlaySoundAt(world, name, entity, maxVolume, maxPitch, maxVolumeDeviation, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, Entity entity, float maxVolume, float maxPitch,
                                   float maxVolumeDeviation, float maxPitchDeviation) {
        float pitchDeviation = maxPitch * maxPitchDeviation * soundRand.nextFloat();
        float volumeDeviation = maxVolume * maxVolumeDeviation * soundRand.nextFloat();
        float volume = (maxVolume - maxVolumeDeviation) + volumeDeviation;
        float pitch = (maxPitch - maxPitchDeviation) + pitchDeviation;
        world.playSoundAtEntity(entity, Reference.MOD_ID + ":" + name, volume, pitch);
    }

    public static void PlaySoundAt(World world, String name, float x, float y, float z) {
        PlaySoundAt(world, name, x, y, z, 1.0f, 1.0f, 0.1f, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, float x, float y, float z, float maxVolume) {
        PlaySoundAt(world, name, x, y, z, maxVolume, 1.0f, 0.1f, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, float x, float y, float z, float maxVolume,
                                   float maxPitch) {
        PlaySoundAt(world, name, x, y, z, maxVolume, maxPitch, 0.1f, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, float x, float y, float z, float maxVolume,
                                   float maxPitch, float maxVolumeDeviation) {
        PlaySoundAt(world, name, x, y, z, maxVolume, maxPitch, maxVolumeDeviation, 0.1f);
    }

    public static void PlaySoundAt(World world, String name, float x, float y, float z, float maxVolume,
                                   float maxPitch, float maxVolumeDeviation, float maxPitchDeviation) {
        if (isMuffledReplicatorSound(world, name, x, y, z)) {
            return;
        }

        float pitchDeviation = maxPitch * maxPitchDeviation * soundRand.nextFloat();
        float volumeDeviation = maxVolume * maxVolumeDeviation * soundRand.nextFloat();
        // Match the established entity-overload calculation: jitter from the
        // lower bound instead of subtracting the same random value twice.
        float volume = (maxVolume - maxVolumeDeviation) + volumeDeviation;
        float pitch = (maxPitch - maxPitchDeviation) + pitchDeviation;
        world.playSoundEffect(x, y, z, Reference.MOD_ID + ":" + name, volume, pitch);
    }

    private static boolean isMuffledReplicatorSound(World world, String name, float x, float y, float z) {
        if (world == null || !"replicate_success".equals(name)) {
            return false;
        }

        TileEntity tile = world.getTileEntity(MathHelper.floor_double(x), MathHelper.floor_double(y),
                MathHelper.floor_double(z));
        return tile instanceof MOTileEntityMachine
                && ((MOTileEntityMachine) tile).getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0D;
    }
}
