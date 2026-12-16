#!/usr/bin/env python3
"""Check that English and Russian language files have matching keys and tokens."""

from __future__ import annotations

import re
import sys
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
LANG_DIR = ROOT / "src/main/resources/assets/mo/lang"
TOKEN_RE = re.compile(r"%\d+\$[sdif]|%[sdif]|\$[A-Za-z0-9_]+|/n|\\\\n|§[0-9a-fk-or]|<br>")
REQUIRED_TRANSLATIONS = {
    "entity.Cow.name": ("Cow", "Корова"),
    "entity.Chicken.name": ("Chicken", "Курица"),
    "quest.entity.Cow.genitive": ("Cow", "коровы"),
    "quest.entity.Chicken.genitive": ("Chicken", "курицы"),
    "tile.inscriber.name": ("Molecular Inscriber", "Молекулярный гравировщик"),
    "gui.inscriber.name": ("Molecular Inscriber", "Молекулярный гравировщик"),
    "tile.decorative.variant.rotated": ("Rotated", "Повернутая версия"),
    "tooltip.weapon.power_use": ("Power Use", "Расход энергии"),
    "tooltip.weapon.per_second": ("/s", "/с"),
    "tooltip.weapon.damage": ("Damage", "Урон"),
    "tooltip.weapon.dps": ("DPS", "Урон/с"),
    "tooltip.weapon.speed": ("Speed", "Скорострельность"),
    "tooltip.weapon.speed_unit": ("s/m", "выстр./мин"),
    "tooltip.weapon.range": ("Range", "Дальность"),
    "tooltip.weapon.range_unit": ("b", "бл."),
    "tooltip.weapon.accuracy": ("Accuracy", "Точность"),
    "tooltip.weapon.heat": ("Heat", "Нагрев"),
    "gui.tooltip.starmap.current_mode": ("Current Mode", "Текущий режим"),
    "gui.tooltip.starmap.distance": ("Distance", "Расстояние"),
    "gui.tooltip.starmap.distance_unit": ("LY", "св. л."),
    "gui.tooltip.starmap.enter": ("Enter", "Открыть"),
    "gui.tooltip.starmap.travel_to": ("Travel To", "Отправиться"),
    "planet_stat.fleet_size.name": ("Fleet Size", "Размер флота"),
    "planet_stat.building_size.name": ("Building Size", "Количество зданий"),
    "planet_stat.ship_build_speed.name": ("Ship Build Speed", "Скорость строительства кораблей"),
    "planet_stat.building_build_speed.name": ("Building Build Speed", "Скорость строительства зданий"),
    "planet_stat.matter_storage.name": ("Matter Storage", "Хранилище материи"),
    "planet_stat.energy_production.name": ("Energy Production", "Производство энергии"),
    "planet_stat.population_count.name": ("Population Count", "Население"),
    "planet_stat.happiness.name": ("Happiness", "Уровень счастья"),
    "planet_stat.matter_production.name": ("Matter Production", "Производство материи"),
    "gui.config.spawn_amount": ("Spawn amount", "Количество андроидов"),
    "gui.config.spawn_range": ("Spawn radius", "Радиус появления"),
    "gui.config.spawn_delay": ("Spawn delay [20 ticks = 1 second]", "Задержка появления [20 тиков = 1 с]"),
    "gui.config.team": ("Scoreboard team", "Команда в таблице очков"),
    "config.android_hud.show_entity": ("Show Entity HUD elements", "Показывать HUD-информацию о сущностях"),
    "config.android_hud.hud_movement": ("HUD Movement", "Движение интерфейса андроида"),
}


def read_language(path: Path) -> dict[str, str]:
    entries: dict[str, str] = {}
    errors: list[str] = []
    for line_number, raw in enumerate(path.read_text(encoding="utf-8-sig").splitlines(), 1):
        stripped = raw.strip()
        if not stripped or stripped.startswith("#"):
            continue
        if "=" not in raw:
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: missing '='")
            continue
        key, value = raw.split("=", 1)
        key = key.strip()
        if not key:
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: empty key")
        elif key in entries:
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: duplicate key {key}")
        elif not value.strip():
            errors.append(f"{path.relative_to(ROOT)}:{line_number}: empty value for {key}")
        else:
            entries[key] = value
    if errors:
        raise ValueError("\n".join(errors))
    return entries


def main() -> int:
    try:
        english = read_language(LANG_DIR / "en_US.lang")
        russian = read_language(LANG_DIR / "ru_RU.lang")
    except (OSError, UnicodeError, ValueError) as error:
        print(error, file=sys.stderr)
        return 1

    missing = sorted(english.keys() - russian.keys())
    extra = sorted(russian.keys() - english.keys())
    if missing or extra:
        if missing:
            print("Russian translations are missing: " + ", ".join(missing), file=sys.stderr)
        if extra:
            print("Russian file has unknown keys: " + ", ".join(extra), file=sys.stderr)
        return 1

    required_mismatches = [
        f"{key}: expected EN={expected_english!r}, RU={expected_russian!r}; "
        f"found EN={english.get(key)!r}, RU={russian.get(key)!r}"
        for key, (expected_english, expected_russian) in REQUIRED_TRANSLATIONS.items()
        if english.get(key) != expected_english or russian.get(key) != expected_russian
    ]
    if required_mismatches:
        print("Required translation mismatch:\n" + "\n".join(required_mismatches), file=sys.stderr)
        return 1

    legacy_name_matches = [
        f"{language}:{key}={value}"
        for language, entries in (("en_US", english), ("ru_RU", russian))
        for key, value in entries.items()
        if "Matter Megadrive" in value
    ]
    if legacy_name_matches:
        print("Outdated displayed mod name found in localization:\n" + "\n".join(legacy_name_matches), file=sys.stderr)
        return 1

    mismatches: list[str] = []
    for key in english:
        en_tokens = Counter(TOKEN_RE.findall(english[key]))
        ru_tokens = Counter(TOKEN_RE.findall(russian[key]))
        if en_tokens != ru_tokens:
            mismatches.append(
                f"{key}: EN={dict(en_tokens)} RU={dict(ru_tokens)}"
            )
    if mismatches:
        print("Placeholder/format-token mismatches:\n" + "\n".join(mismatches), file=sys.stderr)
        return 1

    print(f"PASS: {len(english)} matching English/Russian keys; no duplicate keys or format-token mismatches.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
