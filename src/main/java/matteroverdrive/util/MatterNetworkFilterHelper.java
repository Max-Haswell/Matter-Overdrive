package matteroverdrive.util;

import matteroverdrive.api.network.IMatterNetworkFilter;
import matteroverdrive.data.BlockPos;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.List;

/**
 * Legacy 1.7.10 serialization adapter for Matter Network destination filters.
 *
 * <p>The compact legacy representation stores the high and low halves of each
 * packed coordinate in an int array. The previous list of coordinate
 * compounds remains readable for existing items and saved packets.</p>
 */
public final class MatterNetworkFilterHelper {
    private static final int XZ_MASK = 0x3FFFFFF;
    private static final long Y_MASK = 0xFFFL;

    private MatterNetworkFilterHelper() {
    }

    public static List<BlockPos> getPositions(NBTTagCompound filter) {
        List<BlockPos> positions = new ArrayList<BlockPos>();
        if (filter == null) {
            return positions;
        }

        if (filter.hasKey(IMatterNetworkFilter.CONNECTIONS_TAG, Constants.NBT.TAG_INT_ARRAY)) {
            int[] packedPositions = filter.getIntArray(IMatterNetworkFilter.CONNECTIONS_TAG);
            for (int i = 0; i + 1 < packedPositions.length; i += 2) {
                long packed = ((long) packedPositions[i] << 32) | (packedPositions[i + 1] & 0xFFFFFFFFL);
                positions.add(unpack(packed));
            }
        }

        // The original 1.7.10 format used one NBTTagCompound per position.
        NBTTagList legacyPositions = filter.getTagList(IMatterNetworkFilter.CONNECTIONS_TAG, Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < legacyPositions.tagCount(); i++) {
            positions.add(new BlockPos(legacyPositions.getCompoundTagAt(i)));
        }
        return positions;
    }

    public static void writePositions(NBTTagCompound filter, List<BlockPos> positions) {
        if (filter == null) {
            return;
        }

        List<BlockPos> uniquePositions = new ArrayList<BlockPos>();
        if (positions != null) {
            for (BlockPos position : positions) {
                if (position != null && !contains(uniquePositions, position)) {
                    uniquePositions.add(position);
                }
            }
        }

        int[] packedPositions = new int[uniquePositions.size() * 2];
        for (int i = 0; i < uniquePositions.size(); i++) {
            long packed = pack(uniquePositions.get(i));
            packedPositions[i * 2] = (int) (packed >>> 32);
            packedPositions[i * 2 + 1] = (int) packed;
        }
        filter.setIntArray(IMatterNetworkFilter.CONNECTIONS_TAG, packedPositions);
    }

    public static boolean contains(NBTTagCompound filter, BlockPos position) {
        return contains(getPositions(filter), position);
    }

    public static boolean contains(List<BlockPos> positions, BlockPos position) {
        if (positions == null || position == null) {
            return false;
        }
        for (BlockPos candidate : positions) {
            if (sameCoordinates(candidate, position)) {
                return true;
            }
        }
        return false;
    }

    public static boolean sameCoordinates(BlockPos first, BlockPos second) {
        return first != null && second != null
                && first.x == second.x && first.y == second.y && first.z == second.z;
    }

    private static long pack(BlockPos position) {
        return ((long) (position.x & XZ_MASK) << 38)
                | ((long) (position.z & XZ_MASK) << 12)
                | ((long) position.y & Y_MASK);
    }

    private static BlockPos unpack(long packed) {
        int x = (int) (packed >> 38);
        int z = (int) ((packed >> 12) & XZ_MASK);
        if (z >= (1 << 25)) {
            z -= (1 << 26);
        }
        int y = (int) (packed & Y_MASK);
        return new BlockPos(x, y, z);
    }
}
