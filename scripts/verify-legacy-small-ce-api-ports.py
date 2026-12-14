#!/usr/bin/env python3
"""Validate small CE API additions adapted to Minecraft/Forge 1.7.10."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
EXPECTED_STATS = [
    ("FLEET_SIZE", "fleet_size"),
    ("BUILDINGS_SIZE", "building_size"),
    ("SHIP_BUILD_SPEED", "ship_build_speed"),
    ("BUILDING_BUILD_SPEED", "building_build_speed"),
    ("MATTER_STORAGE", "matter_storage"),
    ("ENERGY_PRODUCTION", "energy_production"),
    ("POPULATION_COUNT", "population_count"),
    ("HAPPINESS", "happiness"),
    ("MATTER_PRODUCTION", "matter_production"),
]


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        weighted = (JAVA / "data/WeightedRandomItemStack.java").read_text(encoding="utf-8")
        require(
            weighted,
            (
                "public class WeightedRandomItemStack extends WeightedRandom.Item",
                "public WeightedRandomItemStack(ItemStack stack)",
                "public WeightedRandomItemStack(ItemStack stack, int weight)",
                "public ItemStack getStack()",
                "stack == null || stack.stackSize <= 0 || stack.getItem() == null",
                "return stack.copy();",
            ),
            "Legacy weighted ItemStack empty-value adapter",
        )
        weighted_code = re.sub(r"//[^\n]*|/\*[\s\S]*?\*/", "", weighted)
        if "ItemStack.EMPTY" in weighted_code or ".isEmpty()" in weighted_code:
            raise ValueError("Weighted ItemStack adapter must not depend on the post-1.7 ItemStack API.")

        planet_stats = (JAVA / "api/starmap/PlanetStatType.java").read_text(encoding="utf-8")
        actual_stats = re.findall(r'^\s*([A-Z_]+)\("([a-z_]+)"\)', planet_stats, re.MULTILINE)
        if actual_stats != EXPECTED_STATS:
            raise ValueError(
                "PlanetStatType must preserve all nine legacy enum constants and ordinals while assigning CE names; "
                f"found {actual_stats!r}"
            )
        require(
            planet_stats,
            ("private final String unlocalizedName;", "public String getUnlocalizedName()"),
            "Planet stat localization API",
        )

        string_helper = (JAVA / "util/MOStringHelper.java").read_text(encoding="utf-8")
        require(
            string_helper,
            (
                "import matteroverdrive.api.starmap.PlanetStatType;",
                "public static String translateToLocal(PlanetStatType statType)",
                '"planet_stat." + statType.getUnlocalizedName() + ".name"',
            ),
            "Legacy planet stat localization helper",
        )

        for language, suffix in (("en_US", ".name"), ("ru_RU", ".name")):
            locale = (ROOT / f"src/main/resources/assets/mo/lang/{language}.lang").read_text(encoding="utf-8")
            for _, unlocalized_name in EXPECTED_STATS:
                require(locale, (f"planet_stat.{unlocalized_name}{suffix}=",), f"{language} planet stat names")

    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1

    print("PASS: CE planet-stat names and empty weighted stacks use additive legacy-safe 1.7.10 APIs.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
