package matteroverdrive.init;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.blocks.BlockTritaniumCrate;
import matteroverdrive.data.recipes.EnergyPackRecipe;
import matteroverdrive.data.recipes.InscriberRecipe;
import matteroverdrive.handler.recipes.InscriberRecipeXmlLoader;
import matteroverdrive.handler.recipes.InscriberRecipes;
import matteroverdrive.items.ItemUpgradeCE;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.RecipeSorter;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MatterOverdriveRecipes {
    public static final List<IRecipe> recipes = new ArrayList<>();

    // The 1.12 recipe data uses the modern LightGray name; legacy Forge commonly
    // registers this dye as Silver, so accept both OreDictionary aliases.
    private static final String[][] DYE_ORE_NAMES = {
            {"dyeBlack"}, {"dyeRed"}, {"dyeGreen"}, {"dyeBrown"},
            {"dyeBlue"}, {"dyePurple"}, {"dyeCyan"}, {"dyeLightGray", "dyeSilver"},
            {"dyeGray"}, {"dyePink"}, {"dyeLime"}, {"dyeYellow"},
            {"dyeLightBlue"}, {"dyeMagenta"}, {"dyeOrange"}, {"dyeWhite"}
    };

    // WeaponModuleColor uses a compact CE order rather than vanilla dye metadata.
    private static final int[] WEAPON_MODULE_COLOR_DYE_METADATA = {1, 2, 4, 3, 9, 12, 14, 10, 0, 8};

    public static void registerBlockRecipes(FMLInitializationEvent event) {
        RecipeSorter.register("mo:energy_pack_recipe", EnergyPackRecipe.class, RecipeSorter.Category.SHAPELESS, "");

        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decomposer), "TCT", "S S", "NTM", 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'M', MatterOverdriveItems.me_conversion_matrix, 'N', MatterOverdriveItems.integration_matrix, 'S', Blocks.sticky_piston, 'T', MatterOverdriveItems.tritanium_plate);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.replicator), "PCF", "IHI", "NTM", 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'M', MatterOverdriveItems.me_conversion_matrix, 'H', MatterOverdriveItems.h_compensator, 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'N', MatterOverdriveItems.integration_matrix, 'T', MatterOverdriveItems.tritanium_plate, 'F', MatterOverdriveItems.networkFlashDrive, 'P', MatterOverdriveItems.pattern_drive);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.network_router), "IGI", "DFC", " M ", 'M', MatterOverdriveItems.machine_casing, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'D', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'F', MatterOverdriveItems.networkFlashDrive);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.network_switch), " G ", "CFC", " M ", 'M', MatterOverdriveItems.machine_casing, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0), 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'F', MatterOverdriveItems.networkFlashDrive);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.matter_pipe, 8), " G ", "IMI", " G ", 'M', MatterOverdriveItems.s_magnet, 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.network_pipe, 16), "IGI", "BCB", "IGI", 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'B', getOreDictionaryIngredients("ingotGold", new ItemStack(Items.gold_ingot)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.matter_analyzer), " C ", "PMF", "ONO", 'O', getOreDictionaryIngredients("blockIron", new ItemStack(Blocks.iron_block)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'M', MatterOverdriveItems.me_conversion_matrix, 'N', MatterOverdriveItems.integration_matrix, 'P', MatterOverdriveItems.pattern_drive, 'F', MatterOverdriveItems.networkFlashDrive);
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.tritanium_block), "TTT", "TTT", "TTT", 'T', "ingotTritanium"));
        addRecipe(new ShapelessOreRecipe(new ItemStack(MatterOverdriveItems.tritanium_ingot, 9), "blockTritanium"));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.machine_hull), " T ", "T T", " T ", 'T', MatterOverdriveItems.tritanium_plate);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.solar_panel), "CGC", "GQG", "KMK", 'C', Items.coal, 'Q', getOreDictionaryIngredients("blockQuartz", new ItemStack(Blocks.quartz_block)), 'K', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'M', MatterOverdriveItems.machine_casing, 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.weapon_station), "   ", "GFR", "CMB", 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'B', MatterOverdriveItems.battery, 'G', getOreDictionaryIngredients("dustGlowstone", new ItemStack(Items.glowstone_dust)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'M', MatterOverdriveItems.machine_casing, 'F', MatterOverdriveItems.forceFieldEmitter);
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.pattern_storage),
                "B3B", "TCT", "2M1",
                'B', getWoolOreIngredients(),
                '1', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0),
                '2', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1),
                '3', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2),
                'C', Blocks.chest,
                'M', MatterOverdriveItems.machine_casing,
                'T', "ingotTritanium"));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.pattern_monitor), " H ", "1N1", " F ", '1', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'H', MatterOverdriveBlocks.holoSign, 'N', MatterOverdriveBlocks.network_switch, 'F', MatterOverdriveItems.networkFlashDrive);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.transporter), "TGT", "CMC", "NBH", 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'M', MatterOverdriveItems.me_conversion_matrix, 'H', MatterOverdriveItems.h_compensator, 'N', MatterOverdriveItems.integration_matrix, 'T', MatterOverdriveItems.tritanium_plate, 'G', getOreDictionaryIngredients("glowstone", new ItemStack(Blocks.glowstone)), 'B', MatterOverdriveItems.hc_battery);
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.fusion_reactor_coil), "TMT", "M M", "CMC", 'M', MatterOverdriveItems.s_magnet, 'T', MatterOverdriveItems.tritanium_plate, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.recycler), "T T", "1P2", "NTM", '2', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), '1', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0), 'M', MatterOverdriveItems.me_conversion_matrix, 'N', MatterOverdriveItems.integration_matrix, 'T', MatterOverdriveItems.tritanium_plate, 'P', Blocks.piston);
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.gravitational_stabilizer), " H ", "TST", "CMC", 'M', MatterOverdriveItems.machine_casing, 'S', MatterOverdriveItems.spacetime_equalizer, 'T', MatterOverdriveItems.tritanium_plate, 'C', MatterOverdriveItems.s_magnet, 'H', MatterOverdriveBlocks.holoSign);
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.fusion_reactor_controller), "CHC", "2M3", "CTC", 'C', MatterOverdriveBlocks.fusion_reactor_coil, '2', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), '3', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'M', MatterOverdriveItems.machine_casing, 'T', MatterOverdriveItems.tritanium_plate, 'H', MatterOverdriveBlocks.holoSign);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.androidStation), "THA", "2F3", "GMR", '3', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), '2', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'F', MatterOverdriveItems.forceFieldEmitter, 'G', getOreDictionaryIngredients("dustGlowstone", new ItemStack(Items.glowstone_dust)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'M', MatterOverdriveItems.machine_casing, 'H', new ItemStack(MatterOverdriveItems.androidParts, 1, 0), 'T', new ItemStack(MatterOverdriveItems.androidParts, 1, 3), 'A', new ItemStack(MatterOverdriveItems.androidParts, 1, 1));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.starMap), " S ", "CFC", "GMR", 'S', MatterOverdriveItems.security_protocol, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'M', MatterOverdriveItems.machine_casing, 'F', MatterOverdriveItems.forceFieldEmitter, 'G', getOreDictionaryIngredients("dustGlowstone", new ItemStack(Items.glowstone_dust)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.chargingStation), " F ", "EDR", "BMB", 'M', MatterOverdriveItems.machine_casing, 'B', MatterOverdriveItems.hc_battery, 'E', Items.ender_eye, 'R', Items.repeater, 'F', MatterOverdriveItems.forceFieldEmitter, 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.heavy_matter_pipe, 8), "RMR", "TMT", "RMR", 'M', MatterOverdriveItems.s_magnet, 'T', MatterOverdriveItems.tritanium_plate, 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.holoSign), "GGG", "g0g", " T ", 'G', "blockGlass", 'g', getOreDictionaryIngredients("dustGlowstone", new ItemStack(Items.glowstone_dust)), '0', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0), 'T', MatterOverdriveItems.tritanium_plate));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.forceGlass, 4), " G ", "GTG", " G ", 'G', Blocks.glass, 'T', MatterOverdriveItems.tritanium_plate);
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.industrialGlass, 4), " T ", "TMT", " T ", 'T', "blockGlass", 'M', MatterOverdriveItems.tritanium_plate));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.spacetimeAccelerator), "THT", "DDD", "THT", 'T', MatterOverdriveItems.tritanium_plate, 'H', MatterOverdriveItems.h_compensator, 'D', "gemDilithium"));
        BlockTritaniumCrate.registerRecipes(MatterOverdriveBlocks.tritaniumCrate);
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.inscriber), "IDI", "TPT", "RMR", 'M', MatterOverdriveItems.machine_casing, 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)), 'T', MatterOverdriveItems.tritanium_plate, 'P', Blocks.piston, 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.fusionReactorIO), "TGT", "C C", "TGT", 'G', getOreDictionaryIngredients("ingotGold", new ItemStack(Items.gold_ingot)), 'T', MatterOverdriveItems.tritanium_plate, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.contractMarket), " T ", "GEG", " M ", 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'G', getOreDictionaryIngredients("ingotGold", new ItemStack(Items.gold_ingot)), 'E', getOreDictionaryIngredients("gemEmerald", new ItemStack(Items.emerald)), 'M', MatterOverdriveItems.machine_casing);

        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_tritanium_plate, 12), "##", "##", '#', MatterOverdriveItems.tritanium_plate);
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_beams, 6),
                "#T#", "#T#", "#T#",
                '#', MatterOverdriveBlocks.decorative_tritanium_plate,
                'T', "nuggetTritanium"));
        registerYellowDecorativeStripeRecipes();
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_holo_matrix, 8), "###", "#I#", "###", '#', MatterOverdriveBlocks.decorative_tritanium_plate, 'I', new ItemStack(MatterOverdriveItems.isolinear_circuit));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_carbon_fiber_plate, 8), "###", "#C#", "###", '#', MatterOverdriveBlocks.decorative_tritanium_plate, 'C', new ItemStack(Items.coal));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_vent_bright, 6), " # ", "T T", " # ", '#', MatterOverdriveItems.tritanium_plate, 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_vent_dark, 8), "###", "#B#", "###", '#', MatterOverdriveBlocks.decorative_vent_bright, 'B', new ItemStack(Items.dye));
        addShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_clean, 8), "TT", "TT", 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_floor_tiles, 12), "###", "#Q#", "###", '#', Blocks.clay, 'Q', Items.quartz);
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_floor_tiles_green, 12), "#G#", "#Q#", "#G#", '#', Blocks.clay, 'Q', Items.quartz, 'G', new ItemStack(Items.dye, 1, 2));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_floot_tile_white, 12), "#W#", "#Q#", "#W#", '#', Blocks.clay, 'Q', Items.quartz, 'W', new ItemStack(Items.dye, 1, 15));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_separator, 8),
                "###", "#N#", "###",
                '#', MatterOverdriveBlocks.decorative_tritanium_plate,
                'N', "nuggetTritanium"));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_floor_noise, 32),
                "#G#", "#B#", "#G#",
                '#', Blocks.clay, 'B', Items.bone, 'G', Blocks.gravel);
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_white_plate, 8),
                "#W#", "###", "#W#",
                '#', MatterOverdriveBlocks.decorative_tritanium_plate,
                'W', getWoolOreIngredients()));
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_coils, 12), "###", "#C#", "###", '#', MatterOverdriveBlocks.decorative_tritanium_plate, 'C', MatterOverdriveItems.s_magnet);
        addShapedRecipe(new ItemStack(MatterOverdriveBlocks.decorative_stripes, 8), "#B#", "###", "#Y#", '#', MatterOverdriveBlocks.decorative_tritanium_plate, 'B', new ItemStack(Items.dye), 'Y', new ItemStack(Items.dye, 11));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_tritanium_lamp, 2),
                "###", "#G#", "GGG", '#', MatterOverdriveBlocks.decorative_tritanium_plate, 'G', "dustGlowstone"));
        registerColoredDecorativeRecipes();
        registerWeaponModuleColorRecipes();
    }

    private static void registerYellowDecorativeStripeRecipes() {
        for (ItemStack dyeIngredient : getDyeOreIngredients(11)) {
            addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveBlocks.decorative_tritanium_plate_stripe, 8),
                    "###", "###", "#Y#",
                    '#', MatterOverdriveBlocks.decorative_tritanium_plate,
                    'Y', dyeIngredient));
        }
    }

    /**
     * CE uses the generic wool OreDictionary tag. Include the common legacy
     * alias and all vanilla metadata values so the recipes still work when a
     * 1.7.10 modpack has not populated either generic entry.
     */
    public static ArrayList<ItemStack> getWoolOreIngredients() {
        ArrayList<ItemStack> ingredients = new ArrayList<>();
        addOreDictionaryIngredients(ingredients, "wool");
        addOreDictionaryIngredients(ingredients, "blockWool");
        for (int color = 0; color < 16; color++) {
            addUniqueIngredient(ingredients, new ItemStack(Blocks.wool, 1, color));
        }
        return ingredients;
    }

    /**
     * Resolve a CE OreDictionary input and keep vanilla fallback stacks for
     * packs that do not populate an optional tag.
     */
    private static ArrayList<ItemStack> getOreDictionaryIngredients(String oreName, ItemStack... fallbacks) {
        ArrayList<ItemStack> ingredients = new ArrayList<>();
        addOreDictionaryIngredients(ingredients, oreName);
        for (ItemStack fallback : fallbacks) {
            if (fallback != null) {
                addUniqueIngredient(ingredients, fallback);
            }
        }
        return ingredients;
    }

    /** CE's paneGlass input accepts every vanilla glass-pane variant. */
    private static ArrayList<ItemStack> getGlassPaneOreIngredients() {
        ArrayList<ItemStack> ingredients = new ArrayList<>();
        addOreDictionaryIngredients(ingredients, "paneGlass");
        addUniqueIngredient(ingredients, new ItemStack(Blocks.glass_pane));
        for (int color = 0; color < 16; color++) {
            addUniqueIngredient(ingredients, new ItemStack(Blocks.stained_glass_pane, 1, color));
        }
        return ingredients;
    }

    private static void addOreDictionaryIngredients(ArrayList<ItemStack> ingredients, String oreName) {
        for (ItemStack oreStack : OreDictionary.getOres(oreName)) {
            if (oreStack != null) {
                addUniqueIngredient(ingredients, oreStack);
            }
        }
    }

    /**
     * Ports the CE dye recipes for the existing legacy metadata blocks without
     * registering a second set of block IDs. Metadata follows vanilla dye order.
     */
    private static void registerColoredDecorativeRecipes() {
        for (int color = 0; color < DYE_ORE_NAMES.length; color++) {
            for (ItemStack dyeIngredient : getDyeOreIngredients(color)) {
                registerColoredDecorativeRecipeSet(color, dyeIngredient);
            }
        }
    }

    private static void registerColoredDecorativeRecipeSet(int color, ItemStack dyeIngredient) {
        addRecipe(createShapedOreRecipe(
                new ItemStack(MatterOverdriveBlocks.getDecorative_tritanium_plate_colored, 8, color),
                "###", "#D#", "###",
                '#', MatterOverdriveBlocks.decorative_tritanium_plate,
                'D', dyeIngredient));
        addRecipe(createShapedOreRecipe(
                new ItemStack(MatterOverdriveBlocks.decorative_floor_tile_colored, 32, color),
                "#P#", "#D#", "#P#",
                '#', Blocks.clay,
                'P', MatterOverdriveItems.tritanium_ingot,
                'D', dyeIngredient));
        addRecipe(createShapedOreRecipe(
                new ItemStack(MatterOverdriveBlocks.decorative_floor_tiles_colored, 32, color),
                "#P#", "#D#", "###",
                '#', Blocks.clay,
                'P', MatterOverdriveItems.tritanium_plate,
                'D', dyeIngredient));
    }

    /**
     * Ports the CE recipes for existing weapon-color metadata without changing
     * the item ID or the color order used by saved ItemStacks.
     */
    private static void registerWeaponModuleColorRecipes() {
        for (int moduleColor = 0; moduleColor < WEAPON_MODULE_COLOR_DYE_METADATA.length; moduleColor++) {
            int dyeMetadata = WEAPON_MODULE_COLOR_DYE_METADATA[moduleColor];
            for (ItemStack dyeIngredient : getDyeOreIngredients(dyeMetadata)) {
                addRecipe(createShapedOreRecipe(
                        new ItemStack(MatterOverdriveItems.weapon_module_color, 1, moduleColor),
                        " G ", " D ", " # ",
                        'G', "blockGlass",
                        'D', dyeIngredient,
                        '#', new ItemStack(MatterOverdriveItems.item_upgrade, 1, 0)));
            }
        }
    }

    public static ArrayList<ItemStack> getDyeOreIngredients(int color) {
        ArrayList<ItemStack> ingredients = new ArrayList<>();
        for (String oreName : DYE_ORE_NAMES[color]) {
            for (ItemStack oreStack : OreDictionary.getOres(oreName)) {
                if (oreStack != null) {
                    addUniqueIngredient(ingredients, oreStack);
                }
            }
        }

        // Keep the recipes available even when a modpack has not populated the
        // optional dye OreDictionary entry (or only uses the legacy alias).
        addUniqueIngredient(ingredients, new ItemStack(Items.dye, 1, color));
        return ingredients;
    }

    private static void addUniqueIngredient(ArrayList<ItemStack> ingredients, ItemStack candidate) {
        ItemStack singleItem = candidate.copy();
        singleItem.stackSize = 1;
        for (ItemStack ingredient : ingredients) {
            if (ItemStack.areItemStacksEqual(ingredient, singleItem)) {
                return;
            }
        }
        ingredients.add(singleItem);
    }

    public static void registerItemRecipes(FMLInitializationEvent event) {
        ((ItemUpgradeCE) MatterOverdriveItems.item_upgrade).registerRecipes();
        MatterOverdriveItems.weapon_module_barrel.registerRecipes();
        MatterOverdriveItems.weaponModuleRicochet.registerRecipes();

        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.battery), " R ", "TGT", "TDT", 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'G', getOreDictionaryIngredients("ingotGold", new ItemStack(Items.gold_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.hc_battery), " P ", "DBD", " P ", 'B', MatterOverdriveItems.battery, 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)), 'P', MatterOverdriveItems.tritanium_plate);
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.matter_scanner), "III", "GDG", "IRI", 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'D', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'G', getOreDictionaryIngredients("ingotGold", new ItemStack(Items.gold_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.h_compensator), " M ", "CPC", "DED", 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)), 'M', MatterOverdriveItems.machine_casing, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0), 'P', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'E', Items.ender_eye);
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.integration_matrix), " M ", "GPG", "DED", 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'M', MatterOverdriveItems.machine_casing, 'P', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'E', getOreDictionaryIngredients("enderpearl", new ItemStack(Items.ender_pearl)), 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.machine_casing), " T ", "I I", "GRG", 'G', getOreDictionaryIngredients("ingotGold", new ItemStack(Items.gold_ingot)), 'T', MatterOverdriveItems.tritanium_plate, 'I', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.s_magnet, 4), "RRR", "TET", "RRR", 'E', getOreDictionaryIngredients("enderpearl", new ItemStack(Items.ender_pearl)), 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.me_conversion_matrix), "EIE", "CDC", "EIE", 'E', getOreDictionaryIngredients("enderpearl", new ItemStack(Items.ender_pearl)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritanium_plate), "TTT", 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.phaser),
                "IGI", "IPH", "WCW",
                'I', "ingotIron",
                'G', "blockGlass",
                'P', MatterOverdriveItems.plasmaCore,
                'W', getWoolOreIngredients(),
                'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2),
                'H', MatterOverdriveItems.weaponHandle));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.pattern_drive), " E ", "RMR", " C ", 'M', MatterOverdriveItems.machine_casing, 'E', getOreDictionaryIngredients("enderpearl", new ItemStack(Items.ender_pearl)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.security_protocol), "PP", "CP", 'P', getOreDictionaryIngredients("paper", new ItemStack(Items.paper)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.wrench),
                "T T", " Y ", " T ",
                'T', "ingotTritanium",
                'Y', getWoolOreIngredients()));
        addShapedRecipe(new ItemStack(MatterOverdriveItems.spacetime_equalizer), " M ", "EHE", " M ", 'M', MatterOverdriveItems.s_magnet, 'E', Items.ender_pearl, 'H', MatterOverdriveItems.h_compensator);
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.forceFieldEmitter), "CGC", "CDC", "P1P", 'P', MatterOverdriveItems.tritanium_plate, 'D', getOreDictionaryIngredients("gemDilithium", new ItemStack(MatterOverdriveItems.dilithium_crystal)), '1', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1), 'C', MatterOverdriveItems.s_magnet, 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.networkFlashDrive), "RCR", 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.transportFlashDrive), " I ", "RCR", " I ", 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addRecipe(new EnergyPackRecipe(new ItemStack(MatterOverdriveItems.tritanium_plate), new ItemStack(MatterOverdriveItems.battery), new ItemStack(Items.gunpowder)));
        addRecipe(new EnergyPackRecipe(new ItemStack(MatterOverdriveItems.tritanium_plate), new ItemStack(MatterOverdriveItems.hc_battery), new ItemStack(Items.gunpowder)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.phaserRifle),
                "III", "SPC", "WHB",
                'I', Items.iron_ingot,
                'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2),
                'W', getWoolOreIngredients(),
                'S', MatterOverdriveItems.weaponReceiver,
                'D', MatterOverdriveItems.dilithium_crystal,
                'P', MatterOverdriveItems.plasmaCore,
                'B', MatterOverdriveItems.battery,
                'H', MatterOverdriveItems.weaponHandle));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.matterContainer, 4), "TMT", " T ", 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'M', MatterOverdriveItems.s_magnet));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritanium_ingot), "###", "###", "###", '#', "nuggetTritanium"));
        addRecipe(new ShapelessOreRecipe(new ItemStack(MatterOverdriveItems.tritanium_nugget, 9), "ingotTritanium"));
        addShapelessRecipe(new ItemStack(MatterOverdriveItems.dataPad), Items.book, new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.omniTool), "IFC", "SPI", " BH", 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'S', MatterOverdriveItems.weaponReceiver, 'P', MatterOverdriveItems.plasmaCore, 'B', MatterOverdriveItems.battery, 'F', MatterOverdriveItems.forceFieldEmitter, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'H', MatterOverdriveItems.weaponHandle);
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumAxe), "XX ", "X# ", " # ", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), '#', getOreDictionaryIngredients("stickWood", new ItemStack(Items.stick)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumPickaxe), "XXX", " # ", " # ", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), '#', getOreDictionaryIngredients("stickWood", new ItemStack(Items.stick)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumShovel), " X ", " # ", " # ", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), '#', getOreDictionaryIngredients("stickWood", new ItemStack(Items.stick)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumSword), " X ", " X ", " # ", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), '#', getOreDictionaryIngredients("stickWood", new ItemStack(Items.stick)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumHoe), "XX ", " # ", " # ", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), '#', getOreDictionaryIngredients("stickWood", new ItemStack(Items.stick)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumHelemet), "XCX", "X X", "   ", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumChestplate), "X X", "XCX", "XXX", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumLeggings), "XCX", "X X", "X X", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.tritaniumBoots), "   ", "X X", "X X", 'X', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.isolinear_circuit), "I", "R", "G", 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.sniperScope), "IIC", "GFG", "III", 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 'G', getGlassPaneOreIngredients(), 'F', MatterOverdriveItems.forceFieldEmitter);
        addShapedRecipe(new ItemStack(MatterOverdriveItems.holoSightsBase), "T T", "TTT", 'T', MatterOverdriveItems.tritanium_plate);
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.weaponModuleHoloSights, 1, 0), "GGG", "TFT", "TIT", 'G', "blockGlass", 'T', "ingotTritanium", 'F', MatterOverdriveItems.forceFieldEmitter, 'I', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.weaponModuleHoloSights, 1, 1), "GGG", "TFT", "TIT", 'G', "blockGlass", 'T', "ingotTritanium", 'F', MatterOverdriveItems.forceFieldEmitter, 'I', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.weaponModuleHoloSights, 1, 2), "GGG", "TFT", "TIT", 'G', "blockGlass", 'T', "ingotTritanium", 'F', MatterOverdriveItems.forceFieldEmitter, 'I', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.weaponModuleHoloSights, 1, 3), " G ", "TFT", "TIT", 'G', "blockGlass", 'T', "ingotTritanium", 'F', MatterOverdriveItems.forceFieldEmitter, 'I', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2)));
        addRecipe(createShapedOreRecipe(new ItemStack(MatterOverdriveItems.weaponHandle),
                "TWT", "I I", "I I",
                'I', "ingotIron",
                'W', getWoolOreIngredients(),
                'T', "ingotTritanium"));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.weaponReceiver), "IRT", "   ", "IIT", 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'R', getOreDictionaryIngredients("dustRedstone", new ItemStack(Items.redstone)), 'T', getOreDictionaryIngredients("ingotTritanium", new ItemStack(MatterOverdriveItems.tritanium_ingot)));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.plasmaCore), "GI ", "MCM", " IG", 'G', getOreDictionaryIngredients("blockGlass", new ItemStack(Blocks.glass)), 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'M', MatterOverdriveItems.s_magnet, 'C', new ItemStack(MatterOverdriveItems.matterContainer));
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.plasmaShotgun), "SP ", "ICH", "SPB", 'S', MatterOverdriveItems.weaponReceiver, 'P', MatterOverdriveItems.plasmaCore, 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 'B', MatterOverdriveItems.battery, 'H', MatterOverdriveItems.weaponHandle);
        addShapedOreRecipe(new ItemStack(MatterOverdriveItems.ionSniper), "ICI", "SPP", " HB", 'I', getOreDictionaryIngredients("ingotIron", new ItemStack(Items.iron_ingot)), 'S', MatterOverdriveItems.weaponReceiver, 'P', MatterOverdriveItems.plasmaCore, 'H', MatterOverdriveItems.weaponHandle, 'B', MatterOverdriveItems.battery, 'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 3));
        addShapedRecipe(new ItemStack(MatterOverdriveItems.portableDecomposer), " T ", "IPM", " T ", 'T', MatterOverdriveItems.tritanium_plate, 'I', MatterOverdriveItems.integration_matrix, 'M', MatterOverdriveItems.me_conversion_matrix, 'P', Blocks.sticky_piston);
    }

    public static void registerInscriberRecipes(FMLInitializationEvent event) {
        File configRoot = MatterOverdrive.configDirectory != null
                ? MatterOverdrive.configDirectory : new File("config");
        File recipeFile = new File(new File(configRoot, "MatterMegadrive"), "recipes/inscriber.xml");
        if (!InscriberRecipeXmlLoader.loadConfiguredRecipes(recipeFile)) {
            registerDefaultInscriberRecipes();
        }
    }

    private static void registerDefaultInscriberRecipes() {
        InscriberRecipes.registerRecipe(new InscriberRecipe(new ItemStack(MatterOverdriveItems.isolinear_circuit), new ItemStack(Items.gold_ingot), new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), 64000, 300));
        InscriberRecipes.registerRecipe(new InscriberRecipe(new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 1), new ItemStack(Items.diamond), new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), 88000, 600));
        InscriberRecipes.registerRecipe(new InscriberRecipe(new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 2), new ItemStack(Items.emerald), new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 3), 114000, 1200));
    }

    private static int internalRecipeIngredientId;

    /**
     * Forge 1.7.10's ShapedOreRecipe accepts an OreDictionary name, but rejects
     * a raw List<ItemStack> as an ingredient. Normalize our resolved alternatives
     * to a private OreDictionary tag before handing the recipe to Forge.
     */
    public static ShapedOreRecipe createShapedOreRecipe(ItemStack output, Object... params) {
        Object[] forgeParams = params.clone();
        for (int i = 0; i < forgeParams.length; i++) {
            if (forgeParams[i] instanceof List<?>) {
                forgeParams[i] = registerInternalRecipeIngredient((List<?>) forgeParams[i]);
            }
        }
        return new ShapedOreRecipe(output, forgeParams);
    }

    private static String registerInternalRecipeIngredient(List<?> alternatives) {
        if (alternatives.isEmpty()) {
            throw new IllegalArgumentException("Cannot register an empty shaped-recipe ingredient list");
        }

        String oreName = "mo_internalRecipeIngredient_" + internalRecipeIngredientId++;
        for (Object alternative : alternatives) {
            if (!(alternative instanceof ItemStack)) {
                throw new IllegalArgumentException("Unsupported shaped-recipe list ingredient: " + alternative);
            }
            ItemStack stack = ((ItemStack) alternative).copy();
            stack.stackSize = 1;
            OreDictionary.registerOre(oreName, stack);
        }
        return oreName;
    }

    public static void addShapedOreRecipe(ItemStack output, Object... params) {
        addRecipe(createShapedOreRecipe(output, params));
    }

    public static void addShapedRecipe(ItemStack output, Object... params) {
        recipes.add(GameRegistry.addShapedRecipe(output, params));
    }

    public static void addShapelessRecipe(ItemStack output, Object... items) {
        GameRegistry.addShapelessRecipe(output, items);
    }

    public static void addRecipe(IRecipe recipe) {
        recipes.add(recipe);
        GameRegistry.addRecipe(recipe);
    }
}
