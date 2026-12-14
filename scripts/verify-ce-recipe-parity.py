#!/usr/bin/env python3
"""Guard selected CE recipe ports against legacy metadata/ingredient regressions."""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / "src/main/java/matteroverdrive"


def fail(message: str) -> int:
    print(message, file=sys.stderr)
    return 1


def method_body(source: str, signature: str) -> str:
    start = source.find(signature)
    if start < 0:
        raise ValueError(f"Could not find method {signature!r}")

    opening = source.find("{", start)
    if opening < 0:
        raise ValueError(f"Could not find the body for {signature!r}")

    depth = 0
    quote: str | None = None
    escaped = False
    for index in range(opening, len(source)):
        char = source[index]
        if quote is not None:
            if escaped:
                escaped = False
            elif char == "\\":
                escaped = True
            elif char == quote:
                quote = None
            continue

        if char in ('"', "'"):
            quote = char
        elif char == "{":
            depth += 1
        elif char == "}":
            depth -= 1
            if depth == 0:
                return source[opening + 1 : index]

    raise ValueError(f"Unclosed method body for {signature!r}")


def require(source: str, snippets: tuple[str, ...], label: str) -> None:
    for snippet in snippets:
        if snippet not in source:
            raise ValueError(f"{label} is missing {snippet!r}")


def main() -> int:
    try:
        recipes = (JAVA / "init/MatterOverdriveRecipes.java").read_text(encoding="utf-8")
        block_recipes = method_body(recipes, "public static void registerBlockRecipes(")
        require(
            block_recipes,
            (
                'new ItemStack(MatterOverdriveBlocks.decorative_beams, 6)',
                '"#T#", "#T#", "#T#"',
                "'T', \"nuggetTritanium\"",
                'new ItemStack(MatterOverdriveBlocks.decorative_coils, 12)',
                'new ItemStack(MatterOverdriveBlocks.decorative_floor_noise, 32)',
                '"#G#", "#B#", "#G#"',
                'new ItemStack(MatterOverdriveBlocks.decorative_separator, 8)',
                '"###", "#N#", "###"',
                "registerYellowDecorativeStripeRecipes();",
                'new ItemStack(MatterOverdriveBlocks.network_router), "IGI", "DFC", " M "',
                'new ItemStack(MatterOverdriveBlocks.network_switch), " G ", "CFC", " M "',
                'new ItemStack(MatterOverdriveBlocks.tritanium_block), "TTT", "TTT", "TTT", \'T\', "ingotTritanium"',
                'new ShapelessOreRecipe(new ItemStack(MatterOverdriveItems.tritanium_ingot, 9), "blockTritanium")',
            ),
            "CE block recipes",
        )
        if '"OMO"' in block_recipes:
            raise ValueError("Network Router/Switch recipes must not retain the undefined legacy O ingredient.")

        item_recipes = method_body(recipes, "public static void registerItemRecipes(")
        require(
            item_recipes,
            (
                'new ItemStack(MatterOverdriveItems.transportFlashDrive), " I ", "RCR", " I "',
                "new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0)",
                "new ItemStack(MatterOverdriveItems.dataPad), Items.book, new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0)",
            ),
            "CE item recipes",
        )
        if '"ECR"' in item_recipes:
            raise ValueError("Transport Flash Drive recipe must not retain its undefined legacy E ingredient.")

        # Broad CE OreDictionary parity batch: patterns and output metadata stay
        # legacy-compatible; these checks guard the ingredient tag per recipe.
        oredict_recipe_tags = {
            "MatterOverdriveBlocks.replicator": ("ingotIron",),
            "MatterOverdriveBlocks.network_router": ("ingotIron", "blockGlass"),
            "MatterOverdriveBlocks.network_switch": ("blockGlass",),
            "MatterOverdriveBlocks.matter_pipe": ("blockGlass", "ingotIron"),
            "MatterOverdriveBlocks.network_pipe": ("blockGlass", "ingotIron", "ingotGold"),
            "MatterOverdriveBlocks.matter_analyzer": ("blockIron",),
            "MatterOverdriveBlocks.solar_panel": ("blockQuartz", "blockGlass"),
            "MatterOverdriveBlocks.weapon_station": ("dustGlowstone", "dustRedstone"),
            "MatterOverdriveBlocks.transporter": ("glowstone",),
            "MatterOverdriveBlocks.androidStation": ("dustGlowstone", "dustRedstone"),
            "MatterOverdriveBlocks.starMap": ("dustGlowstone", "dustRedstone"),
            "MatterOverdriveBlocks.chargingStation": ("gemDilithium",),
            "MatterOverdriveBlocks.heavy_matter_pipe": ("dustRedstone",),
            "MatterOverdriveBlocks.inscriber": ("gemDilithium", "dustRedstone", "ingotIron"),
            "MatterOverdriveBlocks.fusionReactorIO": ("ingotGold",),
            "MatterOverdriveBlocks.contractMarket": ("ingotTritanium", "ingotGold", "gemEmerald"),
            "MatterOverdriveBlocks.decorative_vent_bright": ("ingotTritanium",),
            "MatterOverdriveBlocks.decorative_clean": ("ingotTritanium",),
            "MatterOverdriveItems.battery": ("ingotTritanium", "gemDilithium", "dustRedstone", "ingotGold"),
            "MatterOverdriveItems.hc_battery": ("gemDilithium",),
            "MatterOverdriveItems.matter_scanner": ("ingotIron", "dustRedstone", "ingotGold"),
            "MatterOverdriveItems.h_compensator": ("gemDilithium",),
            "MatterOverdriveItems.integration_matrix": ("blockGlass", "enderpearl", "gemDilithium"),
            "MatterOverdriveItems.machine_casing": ("ingotGold", "ingotTritanium", "dustRedstone"),
            "MatterOverdriveItems.s_magnet": ("enderpearl", "ingotTritanium", "dustRedstone"),
            "MatterOverdriveItems.me_conversion_matrix": ("enderpearl", "ingotIron", "gemDilithium"),
            "MatterOverdriveItems.tritanium_plate": ("ingotTritanium",),
            "MatterOverdriveItems.pattern_drive": ("enderpearl", "dustRedstone"),
            "MatterOverdriveItems.security_protocol": ("paper",),
            "MatterOverdriveItems.forceFieldEmitter": ("gemDilithium", "blockGlass"),
            "MatterOverdriveItems.networkFlashDrive": ("dustRedstone",),
            "MatterOverdriveItems.transportFlashDrive": ("ingotIron", "dustRedstone"),
            "MatterOverdriveItems.omniTool": ("ingotIron",),
            "MatterOverdriveItems.tritaniumAxe": ("ingotTritanium", "stickWood"),
            "MatterOverdriveItems.tritaniumPickaxe": ("ingotTritanium", "stickWood"),
            "MatterOverdriveItems.tritaniumShovel": ("ingotTritanium", "stickWood"),
            "MatterOverdriveItems.tritaniumSword": ("ingotTritanium", "stickWood"),
            "MatterOverdriveItems.tritaniumHoe": ("ingotTritanium", "stickWood"),
            "MatterOverdriveItems.tritaniumHelemet": ("ingotTritanium",),
            "MatterOverdriveItems.tritaniumChestplate": ("ingotTritanium",),
            "MatterOverdriveItems.tritaniumLeggings": ("ingotTritanium",),
            "MatterOverdriveItems.tritaniumBoots": ("ingotTritanium",),
            "MatterOverdriveItems.isolinear_circuit": ("blockGlass", "dustRedstone", "ingotIron"),
            "MatterOverdriveItems.sniperScope": ("ingotIron", "paneGlass"),
            "MatterOverdriveItems.weaponReceiver": ("ingotIron", "dustRedstone", "ingotTritanium"),
            "MatterOverdriveItems.plasmaCore": ("blockGlass", "ingotIron"),
            "MatterOverdriveItems.plasmaShotgun": ("ingotIron",),
            "MatterOverdriveItems.ionSniper": ("ingotIron",),
        }
        for output, ore_names in oredict_recipe_tags.items():
            recipe_body = block_recipes if output.startswith("MatterOverdriveBlocks.") else item_recipes
            marker = f"addShapedOreRecipe(new ItemStack({output}"
            matches = [line for line in recipe_body.splitlines() if marker in line]
            if len(matches) != 1:
                raise ValueError(f"Expected one OreDictionary recipe for {output}; found {len(matches)}.")
            line = matches[0]
            for ore_name in ore_names:
                expected = (
                    "getGlassPaneOreIngredients()" if ore_name == "paneGlass"
                    else f'getOreDictionaryIngredients("{ore_name}"'
                )
                if expected not in line:
                    raise ValueError(f"{output} is missing CE ingredient {ore_name!r}.")

        shaped_ore_factory = method_body(recipes, "public static ShapedOreRecipe createShapedOreRecipe(")
        require(
            shaped_ore_factory,
            (
                "Object[] forgeParams = params.clone();",
                "forgeParams[i] instanceof List<?>",
                "registerInternalRecipeIngredient((List<?>) forgeParams[i])",
                "return new ShapedOreRecipe(output, forgeParams);",
            ),
            "Forge 1.7.10 shaped OreDictionary ingredient compatibility",
        )
        internal_ingredient_registration = method_body(
            recipes, "private static String registerInternalRecipeIngredient("
        )
        require(
            internal_ingredient_registration,
            (
                "if (alternatives.isEmpty())",
                "alternative instanceof ItemStack",
                "((ItemStack) alternative).copy()",
                "stack.stackSize = 1;",
                "OreDictionary.registerOre(oreName, stack);",
            ),
            "private OreDictionary alternative registration",
        )
        shaped_ore_wrapper = method_body(recipes, "public static void addShapedOreRecipe(")
        require(
            shaped_ore_wrapper,
            ("addRecipe(createShapedOreRecipe(output, params));",),
            "legacy shaped OreDictionary wrapper",
        )
        direct_shaped_ore_constructors = [
            line for line in recipes.splitlines()
            if "new ShapedOreRecipe(" in line
        ]
        if len(direct_shaped_ore_constructors) != 1 or "return new ShapedOreRecipe(output, forgeParams);" not in direct_shaped_ore_constructors[0]:
            raise ValueError(
                "MatterOverdriveRecipes must construct shaped recipes only through its 1.7.10 ingredient normalizer."
            )
        ore_fallbacks = method_body(recipes, "private static ArrayList<ItemStack> getOreDictionaryIngredients(")
        require(
            ore_fallbacks,
            (
                "addOreDictionaryIngredients(ingredients, oreName);",
                "for (ItemStack fallback : fallbacks)",
                "addUniqueIngredient(ingredients, fallback);",
            ),
            "generic OreDictionary vanilla fallback",
        )
        pane_fallbacks = method_body(recipes, "private static ArrayList<ItemStack> getGlassPaneOreIngredients(")
        require(
            pane_fallbacks,
            (
                'addOreDictionaryIngredients(ingredients, "paneGlass");',
                "new ItemStack(Blocks.glass_pane)",
                "new ItemStack(Blocks.stained_glass_pane, 1, color)",
            ),
            "glass-pane OreDictionary fallback",
        )

        new_shaped_ore_lines = [
            line for line in block_recipes.splitlines() + item_recipes.splitlines()
            if "addShapedOreRecipe(new ItemStack(" in line
        ]
        if len(new_shaped_ore_lines) != len(oredict_recipe_tags):
            raise ValueError(
                f"Expected {len(oredict_recipe_tags)} converted shaped recipes; "
                f"found {len(new_shaped_ore_lines)}."
            )
        for line in new_shaped_ore_lines:
            output_end = line.find(")", line.find("new ItemStack("))
            first_key = line.find("'", output_end)
            pattern_region = line[output_end + 1:first_key]
            pattern_rows = re.findall(r'"([^"\\]*(?:\\.[^"\\]*)*)"', pattern_region)
            used_symbols = set("".join(pattern_rows)) - {" "}
            key_symbols = set(re.findall(r"'([^']*)'\s*,", line[first_key:]))
            if used_symbols != key_symbols:
                raise ValueError(
                    "Shaped OreDictionary recipe symbols differ from its ingredient keys: "
                    f"used={sorted(used_symbols)}, keys={sorted(key_symbols)}."
                )

        if "'E', Items.ender_pearl" in next(
            (line for line in block_recipes.splitlines() if "new ItemStack(MatterOverdriveBlocks.transporter)" in line),
            "",
        ):
            raise ValueError("Transporter recipe retains the unused legacy ender-pearl key.")
        if "'G', Blocks.glass" in next(
            (line for line in block_recipes.splitlines() if "new ItemStack(MatterOverdriveBlocks.heavy_matter_pipe" in line),
            "",
        ):
            raise ValueError("Heavy Matter Pipe recipe retains the unused legacy glass key.")

        stripe_recipe = method_body(recipes, "private static void registerYellowDecorativeStripeRecipes()")
        require(
            stripe_recipe,
            (
                "getDyeOreIngredients(11)",
                '"###", "###", "#Y#"',
                "MatterOverdriveBlocks.decorative_tritanium_plate_stripe, 8",
                "'Y', dyeIngredient",
            ),
            "CE yellow decorative stripe recipe",
        )

        wool_ingredients = method_body(recipes, "public static ArrayList<ItemStack> getWoolOreIngredients()")
        require(
            wool_ingredients,
            (
                'addOreDictionaryIngredients(ingredients, "wool");',
                'addOreDictionaryIngredients(ingredients, "blockWool");',
                "for (int color = 0; color < 16; color++)",
                "new ItemStack(Blocks.wool, 1, color)",
            ),
            "CE wool ingredient fallback",
        )
        if recipes.count("getWoolOreIngredients()") < 7:
            raise ValueError("Expected generic wool ingredients on all six affected legacy recipes.")

        dye_ingredients = method_body(recipes, "public static ArrayList<ItemStack> getDyeOreIngredients(int color)")
        require(
            dye_ingredients,
            (
                "for (String oreName : DYE_ORE_NAMES[color])",
                "new ItemStack(Items.dye, 1, color)",
            ),
            "CE dye ingredient fallback",
        )

        crate_source = (JAVA / "blocks/BlockTritaniumCrate.java").read_text(encoding="utf-8")
        crate_recipes = method_body(crate_source, "public static void registerRecipes(BlockTritaniumCrate[] crates)")
        require(
            crate_recipes,
            (
                "for (int i = 0; i < crates.length; i++)",
                "MatterOverdriveRecipes.getDyeOreIngredients(i)",
                "new ShapedOreRecipe(new ItemStack(crates[i])",
                "'D', dyeIngredient",
            ),
            "colored Tritanium Crate recipes",
        )

        upgrade_source = (JAVA / "items/ItemUpgradeCE.java").read_text(encoding="utf-8")
        upgrade_recipes = method_body(upgrade_source, "public void registerRecipes()")
        require(
            upgrade_recipes,
            (
                "GameRegistry.addRecipe(MatterOverdriveRecipes.createShapedOreRecipe(",
                "new ItemStack(this, 1, MUFFLER_METADATA)",
                "'W', MatterOverdriveRecipes.getWoolOreIngredients()",
            ),
            "CE muffler recipe",
        )
    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: 48 CE shaped recipes map to OreDictionary tags with vanilla fallbacks; "
        "pattern/key symbols match and decorative, wool/dye, and crate metadata remain intact."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
