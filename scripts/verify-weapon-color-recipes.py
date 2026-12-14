#!/usr/bin/env python3
"""Guard CE weapon-color recipes against legacy metadata/order regressions."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RECIPE_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveRecipes.java"
EXPECTED_DYE_METADATA = [1, 2, 4, 3, 9, 12, 14, 10, 0, 8]


def require(condition: bool, message: str) -> None:
    if not condition:
        raise AssertionError(message)


def main() -> int:
    source = RECIPE_SOURCE.read_text(encoding="utf-8")

    mapping = re.search(
        r"WEAPON_MODULE_COLOR_DYE_METADATA\s*=\s*\{([^}]+)\}", source
    )
    require(mapping is not None, "Missing weapon color to vanilla dye metadata map.")
    actual_metadata = [int(value) for value in re.findall(r"\d+", mapping.group(1))]
    require(
        actual_metadata == EXPECTED_DYE_METADATA,
        "WeaponModuleColor metadata must map to red, green, blue, brown, pink, "
        "light blue, orange/gold, lime, black, and gray vanilla dyes in that order; "
        f"got {actual_metadata}.",
    )

    method = re.search(
        r"private static void registerWeaponModuleColorRecipes\(\)\s*\{(.*?)\n    \}",
        source,
        re.DOTALL,
    )
    require(method is not None, "Could not find registerWeaponModuleColorRecipes().")
    body = method.group(1)
    for token, explanation in (
        ("moduleColor < WEAPON_MODULE_COLOR_DYE_METADATA.length", "all ten color metadata values"),
        ("getDyeOreIngredients(dyeMetadata)", "OreDictionary dyes and vanilla fallback"),
        ("new ItemStack(MatterOverdriveItems.weapon_module_color, 1, moduleColor)", "legacy item ID and metadata"),
        ('" G ", " D ", " # "', "CE crafting pattern"),
        ("'G', \"blockGlass\"", "OreDictionary glass ingredient"),
        ("new ItemStack(MatterOverdriveItems.item_upgrade, 1, 0)", "base upgrade metadata 0"),
        ("addRecipe(createShapedOreRecipe(", "legacy Forge shaped OreDictionary recipes"),
    ):
        require(token in body, f"Recipe set is missing {explanation} ({token}).")

    require(
        source.count("registerWeaponModuleColorRecipes();") == 1,
        "Weapon color recipes must be registered once from registerBlockRecipes().",
    )
    require(
        "private static final int[] WEAPON_MODULE_COLOR_DYE_METADATA" in source,
        "The legacy color-to-dye mapping must remain explicit and reviewable.",
    )

    print(
        "PASS: all ten CE weapon-color recipes preserve legacy metadata and use "
        "OreDictionary glass/dyes with vanilla dye fallback."
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except AssertionError as error:
        print(f"FAIL: {error}", file=sys.stderr)
        raise SystemExit(1)
