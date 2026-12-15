#!/usr/bin/env python3
"""Guard CE quest-position NBT compatibility on the legacy 1.7.10 API."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def read(relative_path: str) -> str:
    return (JAVA / relative_path).read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def signed(value: int, bits: int) -> int:
    value &= (1 << bits) - 1
    sign = 1 << (bits - 1)
    return value - (1 << bits) if value & sign else value


def pack_position(x: int, y: int, z: int) -> int:
    packed = ((x & 0x3FFFFFF) << 38) | ((z & 0x3FFFFFF) << 12) | (y & 0xFFF)
    return signed(packed, 64)


def unpack_position(packed: int) -> tuple[int, int, int]:
    x = signed(packed >> 38, 26)
    y = signed(packed, 12)
    z = signed(packed >> 12, 26)
    return x, y, z


def teleport_distance_allowed(distance: int, minimum: int, maximum: int) -> bool:
    return maximum <= minimum or (distance > minimum and distance < maximum)


def main() -> int:
    try:
        position = read("data/quest/LegacyQuestPosition.java")
        require(
            position,
            (
                'LEGACY_POSITION_TAG = "Pos"',
                'CE_POSITION_TAG = "pos"',
                "questStack == null ? null : getPositionFromTag(questStack.getTagCompound())",
                "public static BlockPos getPositionFromTag(NBTTagCompound tag)",
                "readIntArray(tag, LEGACY_POSITION_TAG)",
                "tag.hasKey(CE_POSITION_TAG, Constants.NBT.TAG_LONG)",
                "readIntArray(tag, CE_POSITION_TAG)",
                "Constants.NBT.TAG_INT_ARRAY",
                "position.length < 3",
                "packedPosition >> 38",
                "packedPosition << 52 >> 52",
                "packedPosition << 26 >> 38",
            ),
            "Legacy/CE quest-position decoder",
        )

        place_block = read("data/quest/logic/QuestLogicPlaceBlock.java")
        require(
            place_block,
            (
                "public class QuestLogicPlaceBlock extends QuestLogicBlock",
                "QuestLogicPlaceBlock(int radius, ItemStack blockStack)",
                "QuestLogicPlaceBlock(int radius, ItemStack blockStack, int minBlockPlace, int maxBlockPlace)",
                "QuestLogicPlaceBlock(int radius, Block block)",
                "QuestLogicPlaceBlock(int radius, Block block, int blockMetadata)",
                "QuestLogicPlaceBlock(int radius, Block block, int blockMetadata, int minBlockPlace, int maxBlockPlace)",
                'setShort("Placed", (short) placed)',
                'setShort("MaxPlaced", (short) maxBlockPlace)',
                "LegacyQuestPosition.getPosition(questStack)",
                "if (placed >= maximum)",
                "setBlockPlaced(questStack, placed + 1)",
                "if (autoComplete && isObjectiveCompleted(questStack, entityPlayer, 0))",
            ),
            "Legacy placed-block objective and save contract",
        )
        place_event = place_block.split("public boolean onEvent", 1)[1].split(
            "public void onTaken", 1
        )[0]
        if not (
            place_event.index("if (placed >= maximum)")
            < place_event.index("setBlockPlaced(questStack, placed + 1)")
            < place_event.index("if (autoComplete && isObjectiveCompleted")
        ):
            raise ValueError("Placed-block goal guard, counter update, and auto-completion are out of order.")

        teleport = read("data/quest/logic/QuestLogicTeleport.java")
        require(
            teleport,
            (
                "public class QuestLogicTeleport extends AbstractQuestLogic",
                "QuestLogicTeleport()",
                "QuestLogicTeleport(BlockPos pos)",
                "QuestLogicTeleport(BlockPos pos, int minDistance, int maxDistance)",
                "pos != null ? pos : LegacyQuestPosition.getPosition(questStack)",
                "target != null && maxDistance > minDistance",
                "transportEvent.destination.getDistance(target.x, target.y, target.z)",
                "distance >= maxDistance || distance <= minDistance",
                'setBoolean("Teleported", true)',
                'getBoolean("Teleported")',
            ),
            "Legacy transport objective and CE target NBT support",
        )

        entity_reward = read("data/quest/rewards/EntityReward.java")
        require(
            entity_reward,
            (
                "LegacyQuestPosition.getPositionFromTag(questData)",
                "questPosition.x + offsetX",
                "questPosition.y + offsetY",
                "questPosition.z + offsetZ",
            ),
            "Registered entity reward position decoding",
        )
        failed_pig_reward = read("data/quest/rewards/FailedPigQuestReward.java")
        require(
            failed_pig_reward,
            (
                "LegacyQuestPosition.getPositionFromTag(data)",
                "position.x + 0.5D",
                "position.y - 2.0D",
                "position.z + 0.5D",
            ),
            "Legacy failed-pig reward position decoding",
        )

        block_interact = read("data/quest/logic/QuestLogicBlockInteract.java")
        require(
            block_interact,
            (
                'tag.setIntArray(POSITION_TAG, new int[]{x, y, z})',
                'tag.setLong("pos", packPosition(x, y, z))',
                "LegacyQuestPosition.getPosition(questStack)",
                "private static long packPosition(int x, int y, int z)",
            ),
            "Cargo Ship block-interaction position compatibility",
        )

        for point in ((0, 0, 0), (13, 72, -29), (-33554432, -2048, 33554431),
                      (33554431, 2047, -33554432)):
            if unpack_position(pack_position(*point)) != point:
                raise ValueError(f"Packed CE BlockPos round-trip failed for {point}.")

        for distance, minimum, maximum, expected in (
            (1, 0, 0, True),  # no explicit interval: default constructor accepts a teleport
            (2, 2, 8, False),
            (5, 2, 8, True),
            (8, 2, 8, False),
        ):
            if teleport_distance_allowed(distance, minimum, maximum) != expected:
                raise ValueError(f"Teleport distance-boundary case failed: {(distance, minimum, maximum)}")

        if any(token in position + place_block + teleport + block_interact + entity_reward + failed_pig_reward
               for token in ("net.minecraft.util.math.", "BlockPos.fromLong", "getBlockPos()")):
            raise ValueError("Quest position port references a post-1.7.10 Minecraft API.")

        release_build = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_build,
            (
                "requiredQuestPositionClassPaths",
                "matteroverdrive/data/quest/LegacyQuestPosition.class",
                "matteroverdrive/data/quest/logic/QuestLogicPlaceBlock.class",
                "matteroverdrive/data/quest/logic/QuestLogicTeleport.class",
                "Release is missing a legacy-compatible quest-position class",
            ),
            "Client/server JAR quest-position release guard",
        )
        workflow = (ROOT / ".github/workflows/build-releases.yml").read_text(encoding="utf-8")
        require(
            workflow,
            (
                "Validate legacy CE quest-position objectives",
                "scripts/verify-quest-position-ports.py",
            ),
            "Full release-workflow quest-position validation",
        )
    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("Legacy CE quest-position objective and NBT compatibility checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
