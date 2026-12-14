#!/usr/bin/env python3
"""Guard selected CE recipe ports against legacy metadata/ingredient regressions."""

from __future__ import annotations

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
                "new ItemStack(this, 1, MUFFLER_METADATA)",
                "'W', MatterOverdriveRecipes.getWoolOreIngredients()",
            ),
            "CE muffler recipe",
        )
    except (OSError, UnicodeError, ValueError) as error:
        return fail(str(error))

    print(
        "PASS: CE decorative counts/shapes and wool/dye OreDictionary ingredients are "
        "preserved with vanilla fallbacks; colored crate IDs and metadata remain unchanged."
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
