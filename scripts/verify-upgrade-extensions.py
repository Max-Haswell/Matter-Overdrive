#!/usr/bin/env python3
"""Validate additive CE machine-upgrade ports and legacy enum compatibility."""

from __future__ import annotations

import re
import struct
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"
RESOURCE = ROOT / "src/main/resources/assets/mo"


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


def require_snippets(path: Path, snippets: tuple[str, ...]) -> str:
    text = path.read_text(encoding="utf-8")
    for snippet in snippets:
        if snippet not in text:
            raise ValueError(f"{path.relative_to(ROOT)} is missing {snippet!r}")
    return text


def main() -> int:
    try:
        enum_source = (JAVA / "api/inventory/UpgradeTypes.java").read_text(encoding="utf-8")
        enum_match = re.search(r"public enum UpgradeTypes\s*\{(.*?)\n\}", enum_source, re.S)
        if enum_match is None:
            return fail("Could not read UpgradeTypes enum constants.")
        constants = re.findall(r"^\s*([A-Za-z][A-Za-z0-9_]*)\s*,?\s*$", enum_match.group(1), re.M)
        legacy_constants = [
            "Speed", "PowerUsage", "Output", "SecondOutput", "Fail", "Range",
            "PowerStorage", "PowerTransfer", "MatterStorage", "MatterTransfer", "Other",
        ]
        expected_constants = legacy_constants + ["MatterUsage", "Muffler"]
        if constants != expected_constants:
            return fail(
                "UpgradeTypes must preserve the legacy ordinal sequence and append MatterUsage/Muffler; "
                f"found {constants!r}"
            )

        item_upgrade = require_snippets(
            JAVA / "items/ItemUpgradeCE.java",
            (
                "MUFFLER_METADATA = 8",
                "GameRegistry.registerItem(this, name);",
                "public void registerRecipes()",
                '" R ", "WUW", " R "',
                "'W', MatterOverdriveRecipes.getWoolOreIngredients()",
                "MatterOverdriveRecipes.createShapedOreRecipe(",
                '\'R\', "dustRedstone"',
                "mufflerIcon = iconRegister.registerIcon(Reference.MOD_ID + \":upgrade_muffler\")",
                "muffler.put(UpgradeTypes.Muffler, 2.0D)",
                "upgrades.put(UpgradeTypes.MatterUsage, 1.25D)",
                "upgrades.put(UpgradeTypes.MatterUsage, 1.5D)",
                "upgrades.put(UpgradeTypes.MatterUsage, 2.0D)",
            ),
        )
        register_body = item_upgrade.split('public void register(String name)', 1)[1]
        register_body = register_body.split('public void registerRecipes()', 1)[0]
        if 'GameRegistry.registerItem(this, name);' not in register_body or 'super.register(name)' in register_body:
            return fail("ItemUpgradeCE must avoid duplicating the legacy recipes before registering CE variants.")
        recipes_body = item_upgrade.split('public void registerRecipes()', 1)[1]
        recipes_body = recipes_body.split('\n    @Override', 1)[0]
        if recipes_body.count('GameRegistry.addRecipe(new ShapedOreRecipe(') != 7:
            return fail("CE must register seven direct shaped upgrade recipes for metadata 0-5 and 7.")
        for output in ("0", "1", "2", "3", "4", "5", "7"):
            token = f"new ShapedOreRecipe(\n                new ItemStack(this, 1, {output}),"
            if token not in recipes_body:
                return fail(f"Missing CE shaped upgrade output metadata {output}.")
        if "MatterOverdriveRecipes.createShapedOreRecipe(\n                new ItemStack(this, 1, MUFFLER_METADATA)," not in recipes_body:
            return fail("The muffler's wool alternatives must use the Forge 1.7.10 shaped-recipe adapter.")
        if 'GameRegistry.addRecipe(new ShapelessOreRecipe(\n                new ItemStack(this, 1, 6),' not in recipes_body:
            return fail("CE upgrade metadata 6 must have exactly one shapeless recipe.")
        for ingredient in (
            '"dustRedstone"', '"dustGlowstone"', '"gemEmerald"', '"gemQuartz"',
            '"gemDiamond"', '"enderpearl"', '"ingotGold"', '"gemDilithium"',
        ):
            if ingredient not in recipes_body:
                return fail(f"CE upgrade recipe is missing OreDictionary ingredient {ingredient}.")
        if "MatterOverdriveRecipes.getWoolOreIngredients()" not in recipes_body:
            return fail("The CE muffler recipe must accept OreDictionary and vanilla wool ingredients.")
        if '" G ", "RUR", " B "' not in recipes_body or "'G', \"ingotGold\"" not in recipes_body:
            return fail("CE power-storage recipe must retain its top-center gold ingot.")
        if "new ItemStack(this, 1, 0)" not in recipes_body or "new ItemStack(this, 1, 1)" not in recipes_body:
            return fail("CE upgrade chaining must require metadata 0, and metadata 1 for Hyper-Speed.")
        require_snippets(
            JAVA / "init/MatterOverdriveItems.java",
            ('public static ItemUpgrade item_upgrade;', 'item_upgrade = new ItemUpgradeCE("upgrade");'),
        )
        require_snippets(
            JAVA / "init/MatterOverdriveRecipes.java",
            (
                "public static void registerItemRecipes(FMLInitializationEvent event)",
                "((ItemUpgradeCE) MatterOverdriveItems.item_upgrade).registerRecipes();",
            ),
        )
        require_snippets(
            JAVA / "tile/TileEntityMachineSpacetimeAccelerator.java",
            (
                "UpgradeTypes.Speed,\n            UpgradeTypes.MatterUsage);",
                "return BASE_MATTER_USAGE * getUpgradeMultiply(UpgradeTypes.MatterUsage);",
            ),
        )
        require_snippets(
            JAVA / "machines/MOTileEntityMachine.java",
            (
                "type == UpgradeTypes.Muffler && hasSound()",
                "getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0D",
                "effectiveVolume = 0.0F;",
                "stopSound();",
            ),
        )
        require_snippets(
            JAVA / "data/inventory/UpgradeSlot.java",
            ("private boolean supportsMuffler()", "return supportsMuffler();"),
        )
        require_snippets(
            JAVA / "handler/SoundHandler.java",
            (
                '"replicate_success".equals(name)',
                "getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0D",
                "(maxVolume - maxVolumeDeviation) + volumeDeviation",
                "(maxPitch - maxPitchDeviation) + pitchDeviation",
            ),
        )
        require_snippets(
            JAVA / "machines/dimensional_pylon/TileEntityMachineDimensionalPylon.java",
            ("return type == UpgradeTypes.Muffler;",),
        )
        require_snippets(
            JAVA / "machines/dimensional_pylon/ComponentPowerGeneration.java",
            ("machine.getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0D",),
        )

        english = read_language(RESOURCE / "lang/en_US.lang")
        russian = read_language(RESOURCE / "lang/ru_RU.lang")
        translations = {
            "item.upgrade.muffler.name": ("Muffler Upgrade", "Улучшение «Тишина»"),
            "upgradetype.MatterUsage.name": ("Matter Usage", "Потребление материи"),
            "upgradetype.Muffler.name": ("Muffling", "Шумоподавление"),
            "upgradetype.Muffler.description": (
                "Muffles all sound in the machine.",
                "Глушит весь шум, исходящий от машины.",
            ),
        }
        for key, (expected_english, expected_russian) in translations.items():
            if english.get(key) != expected_english or russian.get(key) != expected_russian:
                return fail(
                    f"Missing or incorrect upgrade localization {key}: "
                    f"EN={english.get(key)!r}, RU={russian.get(key)!r}"
                )

        texture = RESOURCE / "textures/items/upgrade_muffler.png"
        png = texture.read_bytes()
        if len(png) < 24 or png[:8] != b"\x89PNG\r\n\x1a\n" or png[12:16] != b"IHDR":
            return fail("Muffler upgrade icon is not a valid PNG.")
        width, height = struct.unpack(">II", png[16:24])
        if (width, height) != (16, 16):
            return fail(f"Expected a 16x16 CE muffler icon; found {width}x{height}.")
    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: legacy upgrade ordinals are preserved; CE MatterUsage and metadata-8 Muffler "
        "are registered, applied, localized, and packaged with their icon."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
