package matteroverdrive.data.quest;

import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.BlockPos;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants;

/**
 * Reads quest target positions written by the 1.7.10 quests and by the CE
 * 1.12.2 quest helpers, without changing the existing save keys.
 */
public final class LegacyQuestPosition {
    private static final String LEGACY_POSITION_TAG = "Pos";
    private static final String CE_POSITION_TAG = "pos";

    private LegacyQuestPosition() {
    }

    public static BlockPos getPosition(QuestStack questStack) {
        return questStack == null ? null : getPositionFromTag(questStack.getTagCompound());
    }

    public static BlockPos getPositionFromTag(NBTTagCompound tag) {
        if (tag == null) {
            return null;
        }

        // Preserve the original 1.7.10 key as authoritative when both formats
        // are present on a migrated contract.
        BlockPos legacyPosition = readIntArray(tag, LEGACY_POSITION_TAG);
        if (legacyPosition != null) {
            return legacyPosition;
        }

        // CE uses BlockPos.toLong() for its canonical key, with an int-array
        // fallback used by older/intermediate quest data.
        if (tag.hasKey(CE_POSITION_TAG, Constants.NBT.TAG_LONG)) {
            return unpack(tag.getLong(CE_POSITION_TAG));
        }
        return readIntArray(tag, CE_POSITION_TAG);
    }

    private static BlockPos readIntArray(NBTTagCompound tag, String key) {
        if (!tag.hasKey(key, Constants.NBT.TAG_INT_ARRAY)) {
            return null;
        }
        int[] position = tag.getIntArray(key);
        if (position.length < 3) {
            return null;
        }
        return new BlockPos(position[0], position[1], position[2]);
    }

    /** Decodes the 26-bit X / 12-bit Y / 26-bit Z layout of CE BlockPos.toLong(). */
    private static BlockPos unpack(long packedPosition) {
        int x = (int) (packedPosition >> 38);
        int y = (int) (packedPosition << 52 >> 52);
        int z = (int) (packedPosition << 26 >> 38);
        return new BlockPos(x, y, z);
    }
}
