#!/usr/bin/env python3
"""Guard the tritanium plate recipe against a dust-to-ingot duplication loop."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RECIPE_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveRecipes.java"
PLATE_RECIPE = re.compile(
    r"addShaped(?:Ore)?Recipe\s*\(\s*new ItemStack\s*\(\s*"
    r"MatterOverdriveItems\.tritanium_plate(?:\s*,\s*(\d+))?\s*\)\s*,\s*"
    r"((?:\"[^\"]*\"\s*,\s*)+?)'T'\s*,\s*"
    r"(?:new ItemStack\s*\(\s*MatterOverdriveItems\.tritanium_ingot\s*\)|"
    r"getOreDictionaryIngredients\s*\(\s*\"ingotTritanium\"\s*,\s*"
    r"new ItemStack\s*\(\s*MatterOverdriveItems\.tritanium_ingot\s*\)\s*\))\s*\)",
    re.DOTALL,
)


def main() -> int:
    source = RECIPE_SOURCE.read_text(encoding="utf-8")
    matches = list(PLATE_RECIPE.finditer(source))
    if len(matches) != 1:
        print(
            "Expected exactly one shaped recipe that crafts tritanium plates directly "
            f"from tritanium ingots; found {len(matches)}.",
            file=sys.stderr,
        )
        return 1

    match = matches[0]
    output_count = int(match.group(1) or "1")
    pattern_rows = re.findall(r'"([^\"]*)"', match.group(2))
    ingot_count = sum(row.count("T") for row in pattern_rows)
    minimum_ingots = 3 * output_count
    if ingot_count < minimum_ingots:
        print(
            "Tritanium plate recipe is unbalanced: "
            f"{output_count} plate(s) cost {ingot_count} ingot(s), but at least "
            f"{minimum_ingots} are required to balance 3 dust -> 3 ingots.",
            file=sys.stderr,
        )
        return 1

    print(
        "PASS: tritanium plate crafting costs at least 3 ingots per plate; "
        "crushing and smelting cannot duplicate ingots."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
