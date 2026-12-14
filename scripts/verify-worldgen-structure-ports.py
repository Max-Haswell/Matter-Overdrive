#!/usr/bin/env python3
"""Validate the CE world-structure palette/orientation ports on the legacy API."""

from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
WORLD = ROOT / "src/main/java/matteroverdrive/world"


def require(source: str, snippets: tuple[str, ...], label: str) -> None:
    missing = [snippet for snippet in snippets if snippet not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(item) for item in missing)}")


def main() -> int:
    try:
        android_house = (WORLD / "MOAndroidHouseBuilding.java").read_text(encoding="utf-8")
        crashed_ship = (WORLD / "MOWorldGenCrashedSpaceShip.java").read_text(encoding="utf-8")
        underwater_base = (WORLD / "MOWorldGenUnderwaterBase.java").read_text(encoding="utf-8")

        # Keep the original package/class entry points used by MOWorldGen in the
        # 1.2 JAR while applying CE's known palette and machine-facing updates.
        require(
            android_house,
            (
                "package matteroverdrive.world;",
                "public class MOAndroidHouseBuilding extends MOWorldGenBuilding",
                "public MOAndroidHouseBuilding(String name)",
                "MatterOverdriveBlocks.industrialGlass",
                "MatterOverdriveBlocks.tritaniumCrate[14]",
                "ForgeDirection.WEST.ordinal()",
                "ForgeDirection.SOUTH.ordinal()",
                "ForgeDirection.EAST.ordinal()",
            ),
            "Android house legacy overlay",
        )
        # Forge's old source uses Reference.CHEST_GEN_ANDROID_HOUSE (not an
        # enum); checking this exact hook also protects the legacy loot behavior.
        if "ChestGenHooks.getInfo(Reference.CHEST_GEN_ANDROID_HOUSE)" not in android_house:
            raise ValueError("Android house no longer uses the compatible 1.7.10 chest-generation hook.")
        require(
            android_house,
            (
                "random.nextInt(10) + 10",
                "random.nextInt(200) < 10",
                "random.nextInt(3) + 3",
                "world.provider.dimensionId == 0",
                "MIN_DISTANCE_APART = 512",
                "public void spawnAndroid(World world, Random random, int x, int y, int z)",
                "public void spawnLegendary(World world, Random random, int x, int y, int z)",
            ),
            "Android house legacy behavior/API",
        )

        require(
            crashed_ship,
            (
                "package matteroverdrive.world;",
                "public class MOWorldGenCrashedSpaceShip extends MOWorldGenBuilding",
                "public MOWorldGenCrashedSpaceShip(String name)",
                "MatterOverdriveBlocks.industrialGlass",
                "MatterOverdriveBlocks.tritaniumCrate[12]",
                "ForgeDirection.WEST.ordinal()",
                "ForgeDirection.EAST.ordinal()",
                "Reference.CHEST_GEN_ANDROID_HOUSE",
                "questStack.getTagCompound().setIntArray(\"Pos\"",
                "MIN_DISTANCE_APART = 512",
                "world.provider.dimensionId == 0",
            ),
            "Crashed ship legacy overlay",
        )

        require(
            underwater_base,
            (
                "package matteroverdrive.world;",
                "public class MOWorldGenUnderwaterBase extends MOWorldGenBuilding",
                "public MOWorldGenUnderwaterBase(String name)",
                "MatterOverdriveBlocks.industrialGlass",
                "MatterOverdriveBlocks.pattern_storage",
                "block instanceof BlockTritaniumCrate",
                "block instanceof BlockPatternStorage",
                "0x4d12f4",
                "ForgeDirection.WEST.ordinal()",
                "BiomeGenBase.deepOcean",
                "blocksInWater > 26",
                "mutantScientist.setCustomNameTag(\"Mitko'Urrr\")",
                "public void onGenerationWorkerCreated(WorldGenBuildingWorker worker)",
            ),
            "Underwater base legacy overlay",
        )

        for label, source in (
            ("Android house", android_house),
            ("Crashed ship", crashed_ship),
            ("Underwater base", underwater_base),
        ):
            if "net.minecraft.util.math." in source or "net.minecraft.util.EnumFacing" in source:
                raise ValueError(f"{label} overlay accidentally uses post-1.7 Minecraft types.")

    except (OSError, UnicodeError, ValueError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print(
        "PASS: legacy structure classes retain their 1.7.10 entry points, loot/quest and spawn constraints, "
        "while CE palette and machine-facing updates are present."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
