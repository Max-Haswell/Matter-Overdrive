#!/usr/bin/env python3
"""Validate the CE creative-tab icon mapping while preserving legacy tab keys."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MOD_SOURCE = ROOT / "src/main/java/matteroverdrive/MatterOverdrive.java"
BLOCKS_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveBlocks.java"

EXPECTED_ICONS = {
    "tabMatterOverdrive": "MatterOverdriveItems.matter_scanner",
    "tabMatterOverdrive_modules": "MatterOverdriveItems.weapon_module_color",
    "tabMatterOverdrive_upgrades": "MatterOverdriveItems.item_upgrade",
    "tabMatterOverdrive_food": "MatterOverdriveItems.earl_gray_tea",
    "tabMatterOverdrive_ships": "MatterOverdriveItems.colonizerShip",
    "tabMatterOverdrive_buildings": "MatterOverdriveItems.buildingBase",
    "tabMatterOverdrive_decorative": "new ItemBlock(MatterOverdriveBlocks.decorative_tritanium_plate)",
}


def fail(message: str) -> int:
    print(message, file=sys.stderr)
    return 1


def main() -> int:
    try:
        mod_source = MOD_SOURCE.read_text(encoding="utf-8")
        blocks_source = BLOCKS_SOURCE.read_text(encoding="utf-8")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    for tab, icon in EXPECTED_ICONS.items():
        declaration = rf"\b{re.escape(tab)}\s*=\s*new MatterOverdriveTab\(\"{re.escape(tab)}\"\)"
        if re.search(declaration, mod_source) is None:
            return fail(f"Legacy creative tab field/key changed or is missing: {tab}")
        assignment = rf"\b{re.escape(tab)}\.item\s*=\s*{re.escape(icon)}\s*;"
        if re.search(assignment, mod_source) is None:
            return fail(f"Creative tab {tab} does not use the CE-compatible icon {icon}.")

    if "decorative_tritanium_plate = new BlockDecorative(" not in blocks_source:
        return fail("The CE decorative-tab icon block is not constructed by the legacy block registry.")
    if "decorative_tritanium_plate.register();" not in blocks_source:
        return fail("The CE decorative-tab icon block is not registered on the legacy path.")

    print("PASS: all seven legacy creative tabs use CE-compatible icons, retaining their original translation keys.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
