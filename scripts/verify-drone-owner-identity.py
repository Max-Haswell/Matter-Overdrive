#!/usr/bin/env python3
"""Guard CE Drone UUID ownership and legacy-save migration on the 1.7.10 API."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        drone = (JAVA / "entity/EntityDrone.java").read_text(encoding="utf-8")
        require(
            drone,
            (
                "public class EntityDrone extends EntityFlying implements IEntityOwnable {",
                "public String func_152113_b()",
                "private static final int OWNER_UUID_WATCHER_ID = 22;",
                'dataWatcher.addObject(OWNER_UUID_WATCHER_ID, "");',
                'tag.setString("OwnerUUID", ownerId == null ? "" : ownerId.toString());',
                'tag.setString("DroneOwner", getOwnerName());',
                'tag.hasKey("DroneOwner", 8)',
                'tag.hasKey("Owner", 8)',
                "dataWatcher.updateObject(OWNER_UUID_WATCHER_ID, looksLikeUuid(ownerId) ? ownerId : \"\");",
                "UUID.fromString(ownerId)",
                "public UUID getOwnerId()",
                "public void setOwnerId(UUID ownerId)",
                "public boolean isOwner(EntityLivingBase entity)",
                "ownerId.equals(player.getUniqueID())",
                "worldObj.playerEntities",
                "FOLLOW_START_DISTANCE_SQ = 25.0D",
                "FOLLOW_STOP_DISTANCE_SQ = 9.0D",
                "movingToOwner",
                "setOwner(player);",
                'worldObj.spawnParticle("magicCrit"',
                "public boolean canBePushed()",
                "public boolean doesEntityNotTriggerPressurePlate()",
                "protected boolean canTriggerWalking()",
                "public float getEyeHeight()",
                "public Team getTeam()",
                "public boolean isOnSameTeam(EntityLivingBase other)",
                "return false;\n    }\n\n    @Override\n    public boolean doesEntityNotTriggerPressurePlate()",
            ),
            "CE Drone ownership, legacy interaction hooks, and follow behavior",
        )
        for modern_api in (
            "EntityDataManager",
            "BlockPos",
            "EnumHand",
            "net.minecraft.util.math",
        ):
            if modern_api in drone:
                raise ValueError(f"Drone overlay contains post-1.7 API reference {modern_api!r}.")

        release_guard = (ROOT / "build.gradle").read_text(encoding="utf-8")
        require(
            release_guard,
            (
                "matteroverdrive/entity/EntityDrone.class",
                "Release Drone is missing CE owner persistence, combat, interaction, or particle behavior.",
            ),
            "Drone client/server release verification",
        )
    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("CE Drone UUID ownership and legacy NBT migration checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
