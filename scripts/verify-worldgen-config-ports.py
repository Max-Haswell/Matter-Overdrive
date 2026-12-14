#!/usr/bin/env python3
"""Static guards for legacy-compatible CE structure-generation config ports.

These checks protect source contracts and configuration bounds; they do not
simulate or claim in-game village/world generation behavior.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"

WEIGHTS = {
    "android_house": ("KEY_ANDROID_HOUSE_SPAWN_CHANCE", 20, "android_house_spawn_chance"),
    "sand_pit_house": ("KEY_SAND_PIT_SPAWN_CHANCE", 100, "sand_pit_spawn_chance"),
    "crashed_ship": ("KEY_CRASHED_SHIP_SPAWN_CHANCE", 60, "crashed_ship_spawn_chance"),
    "underwater_base": ("KEY_UNDERWATER_BASE_SPAWN_CHANCE", 20, "underwater_base_spawn_chance"),
    "cargo_ship": ("KEY_CARGO_SHIP_SPAWN_CHANCE", 5, "cargo_ship_spawn_chance"),
}


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def require(source: str, snippets: tuple[str, ...], label: str) -> None:
    missing = [snippet for snippet in snippets if snippet not in source]
    if missing:
        raise ValueError(f"{label} is missing {missing!r}")


def bounded_weight(value: int) -> int:
    """Mirror the explicit 0..100 runtime clamp for boundary guard cases."""
    return max(0, min(100, value))


def main() -> int:
    try:
        config = (JAVA / "handler/ConfigurationHandler.java").read_text(encoding="utf-8")
        worldgen = (JAVA / "world/MOWorldGen.java").read_text(encoding="utf-8")
        house = (JAVA / "world/MadScientistHouse.java").read_text(encoding="utf-8")

        require(
            config,
            (
                'KEY_HOUSE = "generate house"',
                'KEY_STRUCTURE_GEN_BLACKLIST = "structure_gen_blacklist"',
            ),
            "ConfigurationHandler",
        )
        for constant, _, _ in WEIGHTS.values():
            if not re.search(rf'{constant} = "[^"]+";', config):
                raise ValueError(f"ConfigurationHandler has no CE-compatible key {constant}")

        # Default weights remain exactly the 1.7.10 selector's original values.
        original_defaults = {
            'new MOAndroidHouseBuilding("android_house"), 20': 20,
            'new MOSandPit("sand_pit_house", 3), 100': 100,
            'new MOWorldGenCrashedSpaceShip("crashed_ship"), 60': 60,
            'new MOWorldGenUnderwaterBase("underwater_base"), 20': 20,
            'new MOWorldGenCargoShip("cargo_ship"), 5': 5,
        }
        for snippet in original_defaults:
            if snippet not in worldgen:
                raise ValueError(f"legacy selector default changed or missing: {snippet}")

        require(
            worldgen,
            (
                "private final Set<Integer> structureDimensionBlacklist = new HashSet<Integer>()",
                "generateBuildings && !structureDimensionBlacklist.contains(world.provider.dimensionId)",
                "random.nextDouble() < BUILDING_SPAWN_CHANCE",
                "ConfigurationHandler.KEY_HOUSE",
                "houseProperty.comment =",
                "MadScientistHouse.generateBuilding = houseProperty.getBoolean(true)",
                'ConfigurationHandler.KEY_STRUCTURE_GEN_BLACKLIST, new int[0]',
                "structureBlacklist.comment =",
                "property.comment = displayName +",
                "structureDimensionBlacklist.clear()",
                "structureDimensionBlacklist.add(dimensionId)",
                "property.setMinValue(0)",
                "property.setMaxValue(100)",
                "int weight = Math.max(0, Math.min(100, storedWeight))",
                "buildings.set(i, new WeightedRandomMOWorldGenBuilding(building.worldGenBuilding, weight))",
                "if (totalWeight <= 0)",
                'structureBlacklist.setLanguageKey("config.structure_gen_blacklist.name")',
            ),
            "MOWorldGen configuration adapter",
        )

        for building, (constant, default, locale_key) in WEIGHTS.items():
            call = (
                f'updateBuildingWeight(config, "{building}", ConfigurationHandler.{constant},\n'
                f'                {default}, "config.world_gen.{locale_key}.name"'
            )
            if call not in worldgen:
                raise ValueError(f"{building} must map its legacy weight {default} to the CE config key")

        if bounded_weight(-1) != 0 or bounded_weight(0) != 0 or bounded_weight(100) != 100 or bounded_weight(101) != 100:
            raise ValueError("weight clamp boundary cases are incorrect")

        house_generation_start = house.index("public boolean addComponentParts(World world, Random random, StructureBoundingBox boundingBox)")
        house_generation = house[house_generation_start:]
        require(
            house,
            (
                "public class MadScientistHouse extends StructureVillagePieces.Village",
                "public MadScientistHouse()",
                "func_74898_a(StructureVillagePieces.Start start, List list, Random",
                "func_143012_a(NBTTagCompound",
                "func_143011_b(NBTTagCompound",
                "public static boolean generateBuilding = true",
            ),
            "MadScientistHouse legacy overlay",
        )
        require(
            house_generation,
            (
                "if (!generateBuilding)",
                "return true;",
                "if (this.field_143015_k < 0)",
            ),
            "MadScientistHouse config gate",
        )
        if "net.minecraft.util.math." in house or "net.minecraft.util.EnumFacing" in house:
            raise ValueError("MadScientistHouse overlay must retain Minecraft 1.7.10 structure APIs")

        for locale in ("en_US", "ru_RU"):
            locale_source = (ROOT / f"src/main/resources/assets/mo/lang/{locale}.lang").read_text(encoding="utf-8")
            for _, (_, _, locale_key) in WEIGHTS.items():
                require(locale_source, (f"config.world_gen.{locale_key}.name=",), locale)
            require(
                locale_source,
                (
                    "config.world_gen.generate_house.name=",
                    "config.structure_gen_blacklist.name=",
                ),
                locale,
            )

    except (OSError, UnicodeError, ValueError, IndexError) as error:
        return fail(str(error))

    print(
        "PASS: structure weights keep legacy defaults, use bounded CE config keys, "
        "and preserve the 1.7.10 village-house entry points."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
