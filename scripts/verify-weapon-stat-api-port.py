#!/usr/bin/env python3
"""Guard the CE typed weapon-stat API adapted to legacy 1.7.10 modules."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
EXPECTED_STATS = [
    "DAMAGE",
    "BLOCK_DAMAGE",
    "EXPLOSION_DAMAGE",
    "FIRE_DAMAGE",
    "AMMO",
    "EFFECT",
    "FIRE_RATE",
    "HEAL",
    "ACCURACY",
    "MAX_HEAT",
    "RANGE",
    "RICOCHET",
]
LEGACY_IDS = {
    "DAMAGE": ("WS_DAMAGE", 0),
    "AMMO": ("WS_AMMO", 1),
    "EFFECT": ("WS_EFFECT", 2),
    "RANGE": ("WS_RANGE", 3),
    "FIRE_DAMAGE": ("WS_FIRE_DAMAGE", 4),
    "BLOCK_DAMAGE": ("WS_BLOCK_DAMAGE", 5),
    "EXPLOSION_DAMAGE": ("WS_EXPLOSION_DAMAGE", 6),
    "FIRE_RATE": ("WS_FIRE_RATE", 7),
    "HEAL": ("WS_HEAL", 8),
    "MAX_HEAT": ("WS_MAX_HEAT", 9),
    "ACCURACY": ("WS_ACCURACY", 10),
    "RICOCHET": ("WS_RICOCHET", 12),
}


def fail(message: str) -> int:
    print(f"FAIL: {message}", file=sys.stderr)
    return 1


def enum_constants(source: str, enum_name: str) -> list[str]:
    declaration = re.search(rf"enum\s+{re.escape(enum_name)}\b[^{{]*{{", source)
    if declaration is None:
        raise ValueError(f"Missing enum declaration {enum_name}")

    start = declaration.end()
    depth = 1
    fragment_start = start
    constants: list[str] = []
    for index in range(start, len(source)):
        char = source[index]
        if char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth == 0:
                break
        elif depth == 1 and char in ",;":
            fragment = source[fragment_start:index].strip()
            match = re.match(r"([A-Z][A-Z0-9_]*)\b", fragment)
            if match:
                constants.append(match.group(1))
            if char == ";":
                return constants
            fragment_start = index + 1
    raise ValueError(f"Enum {enum_name} has no terminating constant semicolon")


def main() -> int:
    try:
        stat_api = (JAVA / "api/weapon/IWeaponStat.java").read_text(encoding="utf-8")
        stats = (JAVA / "api/weapon/WeaponStats.java").read_text(encoding="utf-8")
        module = (JAVA / "api/weapon/IWeaponModule.java").read_text(encoding="utf-8")
        weapon_helper = (JAVA / "util/WeaponHelper.java").read_text(encoding="utf-8")
        string_helper = (JAVA / "util/MOStringHelper.java").read_text(encoding="utf-8")
        reference = (JAVA / "Reference.java").read_text(encoding="utf-8")
        english = (ROOT / "src/main/resources/assets/mo/lang/en_US.lang").read_text(encoding="utf-8")
        russian = (ROOT / "src/main/resources/assets/mo/lang/ru_RU.lang").read_text(encoding="utf-8")

        if "net.minecraft.util.IStringSerializable" in stat_api or "net.minecraft.util.math." in stat_api:
            raise ValueError("The typed stat API must use the legacy API, not 1.12-only Minecraft types.")
        for method in ("String getName();", "boolean isPositive(float value);"):
            if method not in stat_api:
                raise ValueError(f"IWeaponStat is missing CE API method {method!r}")

        actual_stats = enum_constants(stats, "WeaponStats")
        if actual_stats != EXPECTED_STATS:
            raise ValueError(f"WeaponStats order changed: expected {EXPECTED_STATS!r}, got {actual_stats!r}")
        if "return name().toLowerCase(Locale.ROOT);" not in stats:
            raise ValueError("Weapon stat names must be stable lowercase IDs independent of the host locale.")
        is_positive = stats.split("public boolean isPositive(float value)", 1)[1].split("\n    }", 1)[0]
        for snippet in (
            "case DAMAGE:\n                return value == 0;",
            "case BLOCK_DAMAGE:\n                return true;",
            "case EXPLOSION_DAMAGE:\n            case FIRE_DAMAGE:\n            case AMMO:\n            case EFFECT:\n            case FIRE_RATE:\n            case HEAL:\n                return value > 0;",
            "default:\n                return false;",
        ):
            if snippet not in is_positive:
                raise ValueError(f"CE isPositive semantics changed; missing {snippet!r}")
        for name in ("ACCURACY", "MAX_HEAT", "RANGE", "RICOCHET"):
            if f"case {name}:" in is_positive:
                raise ValueError(f"CE isPositive semantics changed for {name}: it must remain false by default.")

        for snippet in (
            "public static int getLegacyStatId(IWeaponStat stat)",
            "if (stat == null || stat.getName() == null)",
            'String name = stat.getName().toLowerCase(Locale.ROOT);',
            "default:\n                return -1;",
        ):
            if snippet not in stats:
                raise ValueError(f"WeaponStats is missing required legacy adapter behavior {snippet!r}")

        mapping_body = stats.split("public static int getLegacyStatId(IWeaponStat stat)", 1)[1]
        for name, (legacy_name, value) in LEGACY_IDS.items():
            if f'case "{name.lower()}":\n                return Reference.{legacy_name};' not in mapping_body:
                raise ValueError(f"Missing typed-to-legacy stat mapping: {name} -> {legacy_name}")
            if not re.search(rf"public static final int {legacy_name}\s*=\s*{value}\s*;", reference):
                raise ValueError(f"Legacy stat ID changed: {legacy_name} must remain {value}")

        # The legacy method stays abstract and retains its exact descriptor. The
        # CE overload is additive and must safely leave unknown stats unchanged.
        if not re.search(
            r"\bfloat\s+modifyWeaponStat\s*\(\s*int\s+statID\s*,\s*ItemStack\s+module\s*,\s*ItemStack\s+weapon\s*,\s*float\s+originalStat\s*\)\s*;",
            module,
        ):
            raise ValueError("IWeaponModule lost the original abstract integer-stat API method.")
        typed_method = re.search(
            r"default\s+float\s+modifyWeaponStat\s*\(\s*IWeaponStat\s+statID\s*,\s*ItemStack\s+module\s*,\s*ItemStack\s+weapon\s*,\s*float\s+originalStat\s*\)\s*\{([\s\S]*?)\n\s*}",
            module,
        )
        if typed_method is None:
            raise ValueError("IWeaponModule is missing the binary-safe default CE typed-stat bridge.")
        for snippet in (
            "WeaponStats.getLegacyStatId(statID)",
            "legacyStatID < 0 ? originalStat",
            "modifyWeaponStat(legacyStatID, module, weapon, originalStat)",
        ):
            if snippet not in typed_method.group(1):
                raise ValueError(f"Typed weapon stat bridge is missing {snippet!r}")

        for signature in (
            "public static float modifyStat(int stat, ItemStack weapon, float original)",
            "public static boolean hasStat(int stat, ItemStack weapon)",
            "public static float modifyStat(IWeaponStat stat, ItemStack weapon, float original)",
            "public static boolean hasStat(IWeaponStat stat, ItemStack weapon)",
        ):
            if signature not in weapon_helper:
                raise ValueError(f"WeaponHelper is missing additive typed/legacy overload {signature!r}")
        if "legacyStatID < 0 ? original : modifyStat(legacyStatID, weapon, original)" not in weapon_helper:
            raise ValueError("Unknown typed stats must leave WeaponHelper.modifyStat unchanged.")
        if "legacyStatID >= 0 && hasStat(legacyStatID, weapon)" not in weapon_helper:
            raise ValueError("Unknown typed stats must not match a legacy WeaponHelper.hasStat check.")

        for signature in (
            "public static String weaponStatTranslateToLocal(int type)",
            "public static String weaponStatToInfo(int type, double value, boolean good)",
            "public static String weaponStatTranslateToLocal(IWeaponStat type)",
            "public static String weaponStatToInfo(IWeaponStat stat, float value)",
            '"weaponstat." + type.getName() + ".name"',
            "stat.isPositive(value)",
        ):
            if signature not in string_helper:
                raise ValueError(f"MOStringHelper is missing CE/legacy stat-format behavior {signature!r}")

        for name in (stat.lower() for stat in EXPECTED_STATS):
            key = f"weaponstat.{name}.name="
            if english.count(key) != 1 or russian.count(key) != 1:
                raise ValueError(f"Bilingual typed-stat localization must contain exactly one {key!r} key")

        build = (ROOT / "build.gradle").read_text(encoding="utf-8")
        for class_path in (
            "matteroverdrive/api/weapon/IWeaponStat.class",
            "matteroverdrive/api/weapon/WeaponStats.class",
            "matteroverdrive/api/weapon/IWeaponModule.class",
            "matteroverdrive/util/WeaponHelper.class",
            "matteroverdrive/util/MOStringHelper.class",
        ):
            if f"'{class_path}'" not in build:
                raise ValueError(f"Client/server JAR class guard is missing {class_path}")
        for descriptor in (
            "(ILnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;F)F",
            "(Lmatteroverdrive/api/weapon/IWeaponStat;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;F)F",
            "(ILnet/minecraft/item/ItemStack;F)F",
            "(Lmatteroverdrive/api/weapon/IWeaponStat;Lnet/minecraft/item/ItemStack;F)F",
            "(ILnet/minecraft/item/ItemStack;)Z",
            "(Lmatteroverdrive/api/weapon/IWeaponStat;Lnet/minecraft/item/ItemStack;)Z",
            "(I)Ljava/lang/String;",
            "(Lmatteroverdrive/api/weapon/IWeaponStat;)Ljava/lang/String;",
            "(IDZ)Ljava/lang/String;",
            "(ID)Ljava/lang/String;",
            "(Lmatteroverdrive/api/weapon/IWeaponStat;F)Ljava/lang/String;",
        ):
            if descriptor not in build:
                raise ValueError(f"Client/server JAR bytecode guard is missing a weapon-stat API descriptor {descriptor}")

        workflow = (ROOT / ".github/workflows/build-releases.yml").read_text(encoding="utf-8")
        if workflow.count("scripts/verify-weapon-stat-api-port.py") != 1:
            raise ValueError("The typed weapon-stat verifier must run exactly once in the full release workflow.")

    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: CE typed weapon stats map to legacy module hooks; old descriptors stay intact, typed helpers/locales "
        "are present, and unknown custom stats remain harmless."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
