#!/usr/bin/env python3
"""Static checks for the legacy-compatible CE Energy Pack config port."""

from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def require(path: Path, *tokens: str) -> str:
    source = path.read_text(encoding="utf-8")
    missing = [token for token in tokens if token not in source]
    if missing:
        raise AssertionError(f"{path.relative_to(ROOT)}: missing {missing}")
    return source


def main() -> int:
    config = JAVA / "handler/ConfigurationHandler.java"
    config_source = require(
        config,
        'CATEGORY_WEAPON = "weapon values"',
        'KEY_WEAPON_ENERGY_PACK_VALUE = "energy pack value"',
        "getCategory(CATEGORY_WEAPON)",
        "getCategory(ConfigurationHandler.CATEGORY_WEAPON)",
    )
    event_start = config_source.index("public void onConfigChanged(")
    event_end = config_source.index("\n    }", event_start)
    event_handler = config_source[event_start:event_end]
    guard = "if (!Reference.MOD_ID.equals(eventArgs.modID))"
    if not (guard in event_handler and event_handler.index(guard) < event_handler.index("config.save();")):
        raise AssertionError("foreign config events must be ignored before save/subscriber notification")
    if not (event_handler.index("config.save();") < event_handler.index("subscriber.onConfigChanged(this);")):
        raise AssertionError("own config changes must save before notifying subscribers")

    pack = JAVA / "items/weapon/EnergyPack.java"
    require(
        pack,
        "DEFAULT_ENERGY_AMOUNT = 32000",
        "public static int ENERGYPACKVALUE = DEFAULT_ENERGY_AMOUNT",
        "return ENERGYPACKVALUE;",
    )

    subscriber = JAVA / "handler/EnergyPackConfigHandler.java"
    require(
        subscriber,
        "ConfigurationHandler.CATEGORY_WEAPON",
        "ConfigurationHandler.KEY_WEAPON_ENERGY_PACK_VALUE",
        "EnergyPack.DEFAULT_ENERGY_AMOUNT",
        "property.setMinValue(0)",
        "property.setMaxValue(Integer.MAX_VALUE)",
        'property.setLanguageKey("config.weapon_values.energy_pack_value")',
        "EnergyPack.ENERGYPACKVALUE = property.getInt(EnergyPack.DEFAULT_ENERGY_AMOUNT)",
    )

    main_source = require(
        ROOT / "src/main/java/matteroverdrive/MatterOverdrive.java",
        "MatterOverdriveItems.init(event);",
        "configHandler.subscribe(new WeaponConfigHandler());",
    )
    if main_source.index("MatterOverdriveItems.init(event);") > main_source.index(
        "configHandler.subscribe(new WeaponConfigHandler());"
    ):
        raise AssertionError("weapon config subscriber must be registered after item initialization")

    weapon_subscriber = JAVA / "handler/WeaponConfigHandler.java"
    require(weapon_subscriber, "extends EnergyPackConfigHandler", "super.onConfigChanged(config)")

    require(
        ROOT / "src/main/resources/assets/mo/lang/en_US.lang",
        "config.weapon_values.name=Weapon Values",
        "config.weapon_values.energy_pack_value=Energy Pack Maximum Energy (RF)",
    )
    require(
        ROOT / "src/main/resources/assets/mo/lang/ru_RU.lang",
        "config.weapon_values.name=Параметры оружия",
        "config.weapon_values.energy_pack_value=Максимальная энергия энергопакета (RF)",
    )

    print("Energy Pack configuration and config-event dispatch checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
