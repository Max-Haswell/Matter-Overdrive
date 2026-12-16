#!/usr/bin/env python3
"""Validate legacy-compatible guide entries and CE-era 1.7.10 guide pages."""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
INFO = ROOT / "src/main/resources/assets/mo/info"
GUIDES = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveGuides.java"
LANG = ROOT / "src/main/resources/assets/mo/lang"

REQUIRED_PAGES = (
    "weapon.modules.barrels.xml",
    "weapon.modules.holo_sights.xml",
    "weapon.modules.ricochet.xml",
    "upgrades.xml",
    "tile.pylon.xml",
    "tile.spacetime_accelerator.xml",
    "tile.microwave.xml",
    "tile.industrial_glass.xml",
    "tile.pattern_monitor.xml",
    "tritanium_tools.xml",
    "matter_plasma.xml",
    "item.transport_flash_drive.xml",
    "tile.pattern_storage.xml",
)


def require(condition: bool, message: str) -> None:
    if not condition:
        raise ValueError(message)


def read(relative: str) -> str:
    return (ROOT / relative).read_text(encoding="utf-8")


def parse_page(language: str, filename: str) -> tuple[ET.Element, str]:
    path = INFO / language / filename
    try:
        text = path.read_text(encoding="utf-8")
        root = ET.fromstring(text)
    except (OSError, UnicodeError, ET.ParseError) as error:
        raise ValueError(f"Invalid guide page {path.relative_to(ROOT)}: {error}") from error

    require(root.tag == "entry", f"{path.relative_to(ROOT)} must use an <entry> root.")
    require(
        root.get("stylesheet") == "mo:info/styles/guide.css",
        f"{path.relative_to(ROOT)} must use the legacy mo namespace stylesheet.",
    )
    pages = root.findall("page")
    require(bool(pages), f"{path.relative_to(ROOT)} has no guide pages.")
    for page in pages:
        require(page.find("title") is not None, f"A page in {path.relative_to(ROOT)} has no title.")

    # GuideElementAbstract in the 1.7.10 base parses metadata through `damage`.
    # The CE XML uses `meta`; accepting it here would silently display the wrong
    # subtype in the legacy recipe/detail elements.
    require(
        re.search(r"\b(?:item|block)\s+[^\]]*\bmeta\s*=", text) is None,
        f"{path.relative_to(ROOT)} uses CE `meta=` shortcode syntax; use legacy `damage=`.",
    )
    require(
        "matteroverdrive:" not in text,
        f"{path.relative_to(ROOT)} contains the CE resource namespace instead of `mo:`.",
    )
    return root, text


def shortcode_damage_values(text: str, item_name: str) -> set[int]:
    values: set[int] = set()
    for shortcode in re.findall(r"\[(?:item|block)\s+[^\]]+\]", text):
        name = re.search(r"\bname=([^\s\]]+)", shortcode)
        damage = re.search(r"\bdamage=(\d+)", shortcode)
        if name is not None and name.group(1) == item_name:
            values.add(int(damage.group(1)) if damage is not None else 0)
    return values


def main() -> int:
    try:
        guides = GUIDES.read_text(encoding="utf-8")
        holo_sights = read("src/main/java/matteroverdrive/items/weapon/module/WeaponModuleHoloSights.java")
        en_entries = read("src/main/resources/assets/mo/lang/en_US.lang")
        ru_entries = read("src/main/resources/assets/mo/lang/ru_RU.lang")

        # The override is sourced from the verified legacy guide registry. New
        # entries are appended after all legacy entries, preserving saved IDs.
        for token in (
            "MatterOverdriveBlocks.microwave",
            "MatterOverdriveBlocks.spacetimeAccelerator",
            "MatterOverdriveBlocks.industrialGlass",
            "MatterOverdriveBlocks.pylon",
            "MatterOverdriveItems.tritaniumShovel",
            "MatterOverdriveItems.weaponModuleHoloSights",
            "MatterOverdriveItems.weaponModuleRicochet",
            "Add CE-era guides only after the legacy entries so saved Data Pad guide IDs remain stable.",
        ):
            require(token in guides, f"Guide registry is missing required CE entry or ID-compatibility guard: {token}.")
        legacy_last_entry = guides.index("MatterOverdriveBlocks.chargingStation")
        ce_entry_start = guides.index("// Add CE-era guides only after the legacy entries")
        require(ce_entry_start > legacy_last_entry, "New guide entries must follow all legacy entries to preserve their IDs.")
        require(
            'VARIANT_NAMES = {"normal", "wide", "small", "dot"}' in holo_sights
            and "return damage >= 0 && damage < VARIANT_NAMES.length ? damage : 0;" in holo_sights
            and "VARIANT_NAMES[getVariant(stack)]" in holo_sights
            and "return icons == null ? itemIcon : icons[variant];" in holo_sights,
            "Holo Sight metadata must be bounded before name/icon lookup and tolerate icons not yet registered.",
        )

        for key in (
            "guide.entry.weapon.modules.holo_sights.name",
            "guide.entry.weapon.modules.ricochet.name",
        ):
            require(key + "=" in en_entries, f"Missing English guide label {key}.")
            require(key + "=" in ru_entries, f"Missing Russian guide label {key}.")

        page_text: dict[tuple[str, str], str] = {}
        for language in ("en_US", "ru_RU"):
            for filename in REQUIRED_PAGES:
                _, page_text[(language, filename)] = parse_page(language, filename)

        for language in ("en_US", "ru_RU"):
            barrels = page_text[(language, "weapon.modules.barrels.xml")]
            require(
                shortcode_damage_values(barrels, "weapon_module_barrel") == set(range(6)),
                f"{language} barrel guide must document recipes/details for metadata 0 through 5.",
            )
            require("Doomsday" in barrels and "V.E.N.O.M." in barrels, f"{language} barrel guide omits a CE module.")

            sights = page_text[(language, "weapon.modules.holo_sights.xml")]
            require(
                shortcode_damage_values(sights, "weapon_module_holo_sights") == set(range(4)),
                f"{language} Holo Sight guide must link all four metadata recipes.",
            )
            upgrades = page_text[(language, "upgrades.xml")]
            require(
                shortcode_damage_values(upgrades, "upgrade") == set(range(9)),
                f"{language} upgrade guide must use legacy metadata 0 through 8.",
            )
            require("damage=8" in upgrades, f"{language} upgrade guide omits the Muffler recipe/detail shortcode.")

        transport_en = page_text[("en_US", "item.transport_flash_drive.xml")]
        require("Sneak" in transport_en and "Shift" in transport_en, "Transport Flash Drive guide must document clearing and coordinate details.")
        transport_ru = page_text[("ru_RU", "item.transport_flash_drive.xml")]
        require("присяд" in transport_ru.lower() and "shift" in transport_ru.lower(), "Russian Transport Flash Drive guide is incomplete.")

        print("PASS: CE-era guide entries preserve legacy IDs and bilingual pages use 1.7.10 paths and metadata syntax.")
        return 0
    except (OSError, UnicodeError, ValueError) as error:
        print(f"FAIL: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
