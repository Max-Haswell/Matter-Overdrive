#!/usr/bin/env python3
"""Verify the CE-style Inscriber XML adapter preserves legacy recipes and IMC."""

from __future__ import annotations

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def read(relative: str) -> str:
    return (JAVA / relative).read_text(encoding="utf-8")


def require(source: str, tokens: tuple[str, ...], label: str) -> None:
    missing = [token for token in tokens if token not in source]
    if missing:
        raise ValueError(f"{label} is missing: {', '.join(repr(token) for token in missing)}")


def main() -> int:
    try:
        loader = read("handler/recipes/InscriberRecipeXmlLoader.java")
        require(
            loader,
            (
                '"/assets/mo/recipes/inscriber.xml"',
                "loadConfiguredRecipes(File configFile)",
                "registerFromXml(String xml)",
                "XMLConstants.FEATURE_SECURE_PROCESSING",
                "disallow-doctype-decl",
                "external-general-entities",
                "external-parameter-entities",
                '"matteroverdrive".equalsIgnoreCase(modId)',
                "Reference.MOD_ID",
                'Item.itemRegistry.getObject(modId + ":" + itemName)',
                'InscriberRecipes.registerRecipe(recipe)',
                "primary, secondary, and output stacks",
            ),
            "Legacy Inscriber XML adapter",
        )

        recipes = read("init/MatterOverdriveRecipes.java")
        require(
            recipes,
            (
                '"MatterMegadrive"',
                '"recipes/inscriber.xml"',
                "InscriberRecipeXmlLoader.loadConfiguredRecipes(recipeFile)",
                "registerDefaultInscriberRecipes()",
                "64000, 300",
                "88000, 600",
                "114000, 1200",
            ),
            "Inscriber configuration registration and legacy fallback",
        )
        main_class = read("MatterOverdrive.java")
        require(
            main_class,
            (
                "public static File configDirectory;",
                "configDirectory = event.getModConfigurationDirectory();",
                "MatterOverdriveRecipes.registerInscriberRecipes(event);",
            ),
            "Legacy configuration-directory handoff",
        )

        imc_api = read("api/IMC.java")
        require(
            imc_api,
            (
                'String MATTER_REGISTRY_BLACKLIST = "registry:blacklist:add";',
                'String MATTER_REGISTRY_BLACKLIST_MOD = "registry:blacklist:mod:add";',
                'String MATTER_REGISTER = "registry:matter:add";',
                'String INSCRIBER_RECIPE = "registry:inscriber:recipe:add";',
                'FMLInterModComms.sendMessage("mo", IMC.INSCRIBER_RECIPE, xml)',
            ),
            "Stable public IMC keys and CE XML documentation",
        )

        imc = read("imc/MOIMCHandler.java")
        require(
            imc,
            (
                "public static void imcCallback(FMLInterModComms.IMCEvent event)",
                "case IMC.INSCRIBER_RECIPE:",
                "msg.isStringMessage()",
                "InscriberRecipeXmlLoader.registerFromXml(msg.getStringValue())",
                "msg.isNBTMessage()",
                'containsAllTags(data, "Main", "Sec", "Output", "Energy", "Time")',
                "new InscriberRecipe(mainStack, secStack, output, energy, time)",
                "InscriberRecipes.registerRecipe(recipe)",
            ),
            "Dual-format Inscriber IMC handler",
        )

        xml_path = ROOT / "src/main/resources/assets/mo/recipes/inscriber.xml"
        root = ET.parse(xml_path).getroot()
        if root.tag != "recipes":
            raise ValueError("Default Inscriber XML root must be <recipes>.")
        entries = root.findall("recipe")
        expected = [
            (64000, 300, "isolinear_circuit", 0, "gold_ingot", 0, 1),
            (88000, 600, "isolinear_circuit", 1, "diamond", 0, 2),
            (114000, 1200, "isolinear_circuit", 2, "emerald", 0, 3),
        ]
        if len(entries) != len(expected):
            raise ValueError(f"Default Inscriber XML has {len(entries)} recipes; expected {len(expected)}.")
        seen: set[tuple[str, str, int, str, str, int]] = set()
        for index, (entry, wanted) in enumerate(zip(entries, expected)):
            primary = entry.find("primary")
            secondary = entry.find("secondary")
            output = entry.find("output")
            if primary is None or secondary is None or output is None:
                raise ValueError(f"Inscriber recipe #{index + 1} must define primary, secondary, and output.")
            actual = (
                int(entry.attrib["energy"]),
                int(entry.attrib["time"]),
                primary.attrib["name"],
                int(primary.attrib["meta"]),
                secondary.attrib["name"],
                int(secondary.attrib["meta"]),
                int(output.attrib["meta"]),
            )
            if actual != wanted:
                raise ValueError(f"Inscriber recipe #{index + 1} differs from base/CE values: {actual!r}.")
            if primary.attrib.get("modid") not in ("mo", "matteroverdrive"):
                raise ValueError(f"Primary recipe namespace is not legacy/CE compatible: {primary.attrib!r}.")
            if output.attrib.get("modid") not in ("mo", "matteroverdrive"):
                raise ValueError(f"Output recipe namespace is not legacy/CE compatible: {output.attrib!r}.")
            if output.attrib["name"] != primary.attrib["name"]:
                raise ValueError(f"Output item should remain the Isolinear Circuit: {output.attrib!r}.")
            if secondary.attrib.get("modid") != "minecraft":
                raise ValueError(f"Vanilla secondary item namespace is incorrect: {secondary.attrib!r}.")
            if any(int(stack.attrib.get("count", "1")) != 1 for stack in (primary, secondary, output)):
                raise ValueError(f"Unexpected stack count in base Inscriber recipe #{index + 1}.")
            key = (
                primary.attrib.get("modid", ""), primary.attrib["name"], int(primary.attrib["meta"]),
                secondary.attrib.get("modid", ""), secondary.attrib["name"], int(secondary.attrib["meta"]),
            )
            if key in seen:
                raise ValueError(f"Duplicate Inscriber input pair: {key!r}.")
            seen.add(key)

    except (OSError, UnicodeError, ValueError, ET.ParseError, KeyError) as error:
        print(str(error), file=sys.stderr)
        return 1

    print("CE-style Inscriber XML recipes and legacy IMC checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
