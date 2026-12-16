#!/usr/bin/env python3
"""Validate the additive CE matter subtype item and its legacy resources."""

from __future__ import annotations

import re
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ITEM_SOURCE = ROOT / "src/main/java/matteroverdrive/items/MatterItem.java"
REGISTRY_SOURCE = ROOT / "src/main/java/matteroverdrive/init/MatterOverdriveItems.java"
RESOURCE_DIR = ROOT / "src/main/resources/assets/mo"
LOCALIZATION_DIR = RESOURCE_DIR / "lang"
VARIANTS = {
    "antimatter": ("2527", "Antimatter", "Антиматерия"),
    "darkmatter": ("unknown", "Dark Matter", "Тёмная материя"),
    "redmatter": ("origin", "Red Matter", "Красная материя"),
}


def fail(message: str) -> int:
    print(message, file=sys.stderr)
    return 1


def read_language(path: Path) -> dict[str, str]:
    entries: dict[str, str] = {}
    for raw in path.read_text(encoding="utf-8-sig").splitlines():
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        key, separator, value = line.partition("=")
        if separator:
            entries[key.strip()] = value
    return entries


def main() -> int:
    try:
        item_source = ITEM_SOURCE.read_text(encoding="utf-8")
        registry_source = REGISTRY_SOURCE.read_text(encoding="utf-8")
        english = read_language(LOCALIZATION_DIR / "en_US.lang")
        russian = read_language(LOCALIZATION_DIR / "ru_RU.lang")
    except (OSError, UnicodeError) as error:
        return fail(str(error))

    variant_match = re.search(r"SUB_ITEM_NAMES\s*=\s*\{([^}]+)}", item_source)
    icon_match = re.search(r"ICON_NAMES\s*=\s*\{([^}]+)}", item_source)
    if variant_match is None or icon_match is None:
        return fail("Matter item metadata names or icon mapping are missing.")

    variants = re.findall(r'"([^"]+)"', variant_match.group(1))
    icons = re.findall(r'"([^"]+)"', icon_match.group(1))
    expected_variants = list(VARIANTS)
    expected_icons = [VARIANTS[name][0] for name in expected_variants]
    if variants != expected_variants:
        return fail(f"Unexpected matter subtype order: {variants!r}")
    if icons != expected_icons:
        return fail(f"Matter subtype icons do not match their CE mapping: {icons!r}")

    required_code = (
        "setHasSubtypes(true);",
        "setMaxDamage(0);",
        "matterItem = new MatterItem(\"matter\");",
        "matterItem.register();",
        "for (int metadata = 0; metadata < SUB_ITEM_NAMES.length; metadata++)",
        "metadata >= 0 && metadata < SUB_ITEM_NAMES.length ? metadata : 0",
        "MatterType.values()[getVariantIndex(metadata)]",
        'SUB_ITEM_NAMES[getVariantIndex(metadata)]',
        "int metadata = getVariantIndex(damage);",
        "return icons == null ? itemIcon : icons[metadata];",
    )
    for snippet in required_code:
        if snippet not in item_source + registry_source:
            return fail(f"Matter subtype item is missing required registration/metadata behavior: {snippet}")

    for variant, (icon, english_name, russian_name) in VARIANTS.items():
        texture = RESOURCE_DIR / "textures/items" / f"{icon}.png"
        try:
            png = texture.read_bytes()
        except OSError as error:
            return fail(f"Missing matter subtype texture {texture.relative_to(ROOT)}: {error}")
        if len(png) < 24 or png[:8] != b"\x89PNG\r\n\x1a\n" or png[12:16] != b"IHDR":
            return fail(f"Invalid PNG texture: {texture.relative_to(ROOT)}")
        width, height = struct.unpack(">II", png[16:24])
        if not (1 <= width <= 256 and 1 <= height <= 256):
            return fail(f"Unexpected texture dimensions {width}x{height}: {texture.relative_to(ROOT)}")

        key = f"item.matter.{variant}.name"
        if english.get(key) != english_name or russian.get(key) != russian_name:
            return fail(
                f"Missing or incorrect matter localization {key}: "
                f"EN={english.get(key)!r}, RU={russian.get(key)!r}"
            )

    print("PASS: three matter subtypes have bounded metadata, distinct icons, registration, and EN/RU names.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
