#!/usr/bin/env python3
"""Static guards for CE weapon config ports that retain legacy default balance."""

from __future__ import annotations

import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"

DEFAULTS = {
    "Phaser": {
        "RANGE": 18,
        "MAX_HEAT": 80,
        "MAX_CAPACITY": 32000,
        "BASE_SHOT_COOLDOWN": 10,
        "MAX_USE_TIME": 60,
    },
    "PhaserRifle": {
        "RANGE": 32,
        "MAX_HEAT": 80,
        "MAX_CAPACITY": 32000,
        "BASE_DAMAGE": 8,
        "SHOTSPEED": 4,
        "BASE_SHOT_COOLDOWN": 11,
        "MAX_USE_TIME": 512,
        "ENERGY_PER_SHOT": 1024,
    },
    "PlasmaShotgun": {
        "RANGE": 16,
        "MAX_HEAT": 80,
        "MAX_CAPACITY": 32000,
        "BASE_DAMAGE": 16,
        "SHOTSPEED": 3,
        "BASE_SHOT_COOLDOWN": 22,
        "MAX_CHARGE_TIME": 20,
        "ENERGY_PER_SHOT": 2560,
    },
    "IonSniper": {
        "RANGE": 96,
        "MAX_HEAT": 100,
        "MAX_CAPACITY": 32000,
        "BASE_DAMAGE": 21,
        "SHOTSPEED": 8,
        "BASE_SHOT_COOLDOWN": 30,
        "MAX_USE_TIME": 512,
        "ENERGY_PER_SHOT": 3072,
    },
    "OmniTool": {
        "RANGE": 48,
        "MAX_HEAT": 80,
        "MAX_CAPACITY": 32000,
        "BASE_DAMAGE": 7,
        "SHOTSPEED": 3,
        "BASE_SHOT_COOLDOWN": 18,
        "MAX_USE_TIME": 240,
        "ENERGY_PER_SHOT": 512,
    },
}

USAGE = {
    "Phaser": [
        "super(name, MAX_CAPACITY, 128, 128, RANGE);",
        "return MAX_HEAT;",
        "return MAX_USE_TIME;",
        "return BASE_SHOT_COOLDOWN;",
    ],
    "PhaserRifle": [
        "super(name, MAX_CAPACITY, 128, 128, RANGE);",
        "return MAX_HEAT;",
        "return MAX_USE_TIME;",
        "ENERGY_PER_SHOT / getShootCooldown(item)",
        "return BASE_DAMAGE;",
        "return SHOTSPEED;",
        "return BASE_SHOT_COOLDOWN;",
    ],
    "PlasmaShotgun": [
        "super(name, MAX_CAPACITY, 128, 128, RANGE);",
        "MAX_CHARGE_TIME",
        "return MAX_HEAT;",
        "ENERGY_PER_SHOT / getShootCooldown(item)",
        "return BASE_DAMAGE;",
        "return SHOTSPEED;",
        "return BASE_SHOT_COOLDOWN;",
    ],
    "IonSniper": [
        "super(name, MAX_CAPACITY, 128, 128, RANGE);",
        "return MAX_HEAT;",
        "return MAX_USE_TIME;",
        "ENERGY_PER_SHOT / getShootCooldown(item)",
        "return BASE_DAMAGE;",
        "return SHOTSPEED;",
        "return BASE_SHOT_COOLDOWN;",
    ],
    "OmniTool": [
        "super(name, MAX_CAPACITY, 128, 128, RANGE);",
        "return MAX_HEAT;",
        "return MAX_USE_TIME;",
        "ENERGY_PER_SHOT / getShootCooldown(item)",
        "return BASE_DAMAGE;",
        "return SHOTSPEED;",
        "return BASE_SHOT_COOLDOWN;",
    ],
}


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def require_tokens(name: str, source: str, tokens: list[str]) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"{name}: missing expected source guard(s): {missing}")


def main() -> int:
    config_path = JAVA / "handler/ConfigurationHandler.java"
    config_source = read(config_path)
    weapon_keys = re.findall(
        r'public static final String (KEY_WEAPON_[A-Z_]+) = "([^"]+)";', config_source
    )
    weapon_keys = [(name, value) for name, value in weapon_keys if name != "KEY_WEAPON_ENERGY_PACK_VALUE"]
    if len(weapon_keys) != 37:
        raise AssertionError(f"expected 37 tunable legacy weapon properties, found {len(weapon_keys)}")

    handler = read(JAVA / "handler/WeaponConfigHandler.java")
    for constant, value in weapon_keys:
        require_tokens(constant, handler, [f"ConfigurationHandler.{constant}"])
        language_key = "config.weapon_values." + value.lower().replace(" ", "_") + "="
        for locale in ("en_US", "ru_RU"):
            locale_source = read(ROOT / f"src/main/resources/assets/mo/lang/{locale}.lang")
            require_tokens(locale, locale_source, [language_key])

    for class_name, defaults in DEFAULTS.items():
        source = read(JAVA / f"items/weapon/{class_name}.java")
        for field, value in defaults.items():
            pattern = rf"public static int {field}\s*=\s*{value}\s*;"
            if not re.search(pattern, source):
                raise AssertionError(f"{class_name}.{field} must keep legacy default {value}")
        require_tokens(class_name, source, USAGE[class_name])

    require_tokens(
        "WeaponConfigHandler",
        handler,
        [
            "extends EnergyPackConfigHandler",
            "super.onConfigChanged(config)",
            "property.setMinValue(minValue)",
            "property.setMaxValue(maxValue)",
            "MAX_RANGE = 512",
            "MAX_DURATION = 72000",
            "MAX_COOLDOWN = 1200",
            "setLanguageKey(\"config.weapon_values.\"",
        ],
    )
    for class_name in DEFAULTS:
        require_tokens(
            "WeaponConfigHandler",
            handler,
            [
                f"applyItemValues(MatterOverdriveItems.{class_name[0].lower() + class_name[1:]},",
            ],
        )
    require_tokens(
        "EnergyWeapon",
        read(JAVA / "items/weapon/EnergyWeapon.java"),
        ["private int defaultRange;", "public void setDefaultRange(int defaultRange)", "Math.max(1, defaultRange)"],
    )

    print("PASS: 37 CE weapon config fields use validated bounds and preserve legacy default stats.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
