#!/usr/bin/env python3
"""Guard colored decorative recipes against unsupported collection ingredients."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RECIPE_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveRecipes.java"
RECIPE_SET = re.compile(
    r"private static void registerColoredDecorativeRecipeSet\(int color, ItemStack dyeIngredient\)\s*\{(.*?)\n    \}",
    re.DOTALL,
)


def main() -> int:
    source = RECIPE_SOURCE.read_text(encoding="utf-8")
    match = RECIPE_SET.search(source)
    if match is None:
        print("Could not find the colored decorative recipe set.", file=sys.stderr)
        return 1

    recipe_set = match.group(1)
    if recipe_set.count("createShapedOreRecipe(") != 3:
        print("Expected three normalized shaped recipes per dye ingredient.", file=sys.stderr)
        return 1
    if recipe_set.count("'D', dyeIngredient") != 3:
        print("Each colored recipe must use one ItemStack dye ingredient.", file=sys.stderr)
        return 1
    if "'D', getDyeOreIngredients(" in source:
        print("A dye ingredient collection must not be passed directly to ShapedOreRecipe.", file=sys.stderr)
        return 1
    if "for (ItemStack dyeIngredient : getDyeOreIngredients(color))" not in source:
        print("Ore-dictionary dye variants must be registered as separate recipes.", file=sys.stderr)
        return 1
    if "ItemStack.areItemStacksEqual(ingredient, singleItem)" not in source:
        print("Dye ingredients must be normalized and deduplicated before recipes are registered.", file=sys.stderr)
        return 1

    print("PASS: colored decorative recipes register individual, deduplicated ItemStack dye ingredients.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
