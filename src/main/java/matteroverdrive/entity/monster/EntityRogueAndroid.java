package matteroverdrive.entity.monster;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.handler.ConfigurationHandler;
import matteroverdrive.util.IConfigSubscriber;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.config.Property;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class EntityRogueAndroid implements IConfigSubscriber {

    private static HashSet<String> biomesBlacklist = new HashSet<>();
    private static HashSet<String> biomesWhitelist = new HashSet<>();
    public static HashSet<Integer> dimensionBlacklist = new HashSet<>();
    public static HashSet<Integer> dimensionWhitelist = new HashSet<>();
    private static List<BiomeGenBase.SpawnListEntry> spawnListEntries = new ArrayList<>();

    // Rogue Android options
    public static int MAX_ANDROIDS_PER_CHUNK = 4;
    public static boolean ANDROID_NAMES = true;
    public static boolean RENDER_ANDROID_LABEL = true;
    public static boolean UNLIMITED_WEAPON_ENERGY = true;
    public static float SPAWN_CHANCE = 0.1f;
    public static float LEGENDARY_SPAWN_CHANCE = 0.03f;
    public static boolean dropItems = true;


    public static void addAsBiomeGen(Class<? extends EntityLiving> entityClass) {
        spawnListEntries.add(new BiomeGenBase.SpawnListEntry(entityClass, 25, 1, 2));
        addInBiome(BiomeGenBase.getBiomeGenArray());
    }

    private static void addInBiome(BiomeGenBase[] biomes) {
        loadBiomeBlacklist(MatterOverdrive.configHandler);
        loadBiomesWhitelist(MatterOverdrive.configHandler);

        for (BiomeGenBase biome : biomes) {
            if (biome != null) {
                List spawnList = biome.getSpawnableList(EnumCreatureType.monster);
                for (BiomeGenBase.SpawnListEntry entry : spawnListEntries) {
                    if (isBiomeValid(biome) && !spawnList.contains(entry) && entry.itemWeight > 0) {
                        spawnList.add(entry);
                    }
                }
            }
        }
    }

    private static boolean isBiomeValid(BiomeGenBase biome) {
        if (biome != null) {
            if (biomesWhitelist.size() > 0) {
                return biomesWhitelist.contains(biome.biomeName.toLowerCase());
            } else {
                return !biomesBlacklist.contains(biome.biomeName.toLowerCase());
            }
        }
        return false;
    }

    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        String category = ConfigurationHandler.CATEGORY_ENTITIES + ".rogue_android";
        // Prefer the CE key when present, while retaining the existing 1.7.10 key
        // for worlds that already have spawn_chance configured.
        String spawnWeightKey = config.config.hasKey(category, "spawn_weight") ? "spawn_weight" : "spawn_chance";
        int spawnWeight = config.config.getInt(spawnWeightKey, category, 25, 0, 100,
                "The spawn weight of Rogue Androids in eligible biomes");
        for (BiomeGenBase.SpawnListEntry entry : spawnListEntries) {
            entry.itemWeight = spawnWeight;
        }

        loadDimensionBlacklist(config);
        loadDimensionWhitelist(config);
        loadBiomeBlacklist(config);
        loadBiomesWhitelist(config);

        MAX_ANDROIDS_PER_CHUNK = config.getInt("max_android_per_chunk", category, 4,
                "The max amount of Rogue Androids that can spawn in a given chunk");
        ANDROID_NAMES = config.getBool("android_names", category, true,
                "Whether Rogue Androids should have names");
        RENDER_ANDROID_LABEL = config.getBool("render_android_label", category, true,
                "Whether to render the name label above a Rogue Android (without a team)");
        UNLIMITED_WEAPON_ENERGY = config.getBool("unlimited_weapon_energy", category, true,
                "Do Ranged Rogue Androids have unlimited weapon energy in their weapons");
        EntityRangedRogueAndroidMob.DROP_NORMAL_WEAPONS = config.getBool("drop_weapons", category, true,
                "Should normal Rogue Androids have a chance to drop their weapons");
        EntityRangedRogueAndroidMob.DROP_LEGENDARY_WEAPONS = config.getBool("drop_legendary_weapons", category, true,
                "Should Legendary Rogue Androids drop their weapons");
        SPAWN_CHANCE = config.config.getFloat("spawn_chance_percent", category, 0.1f, 0.0f, 1.0f,
                "Chance for a selected Rogue Android spawn to actually occur");
        LEGENDARY_SPAWN_CHANCE = config.config.getFloat("legendary_spawn_chance_percent", category, 0.03f,
                0.0f, 1.0f,
                "Base chance for a Rogue Android to be legendary; multiplied by its level");
        dropItems = config.config.getBoolean("do_drops", category, true,
                "Should Rogue Androids drop any items");
    }

    private static void loadBiomeBlacklist(ConfigurationHandler config) {
        biomesBlacklist.clear();
        String[] blacklist = config.config.getStringList("biome.blacklist", ConfigurationHandler.CATEGORY_ENTITIES + ".rogue_android", new String[]{"Hell", "Sky", "MushroomIsland", "MushroomIslandShore"}, "Rogue Android biome blacklist");
        for (String blacklistItem : blacklist) {
            biomesBlacklist.add(blacklistItem.toLowerCase());
        }
    }

    private static void loadBiomesWhitelist(ConfigurationHandler configurationHandler) {
        biomesWhitelist.clear();
        String[] whitelist = configurationHandler.config.getStringList("biome.whitelist", ConfigurationHandler.CATEGORY_ENTITIES + "." + "rogue_android", new String[0], "Rogue Android biome whitelist");
        for (String whitelistItem : whitelist) {
            biomesWhitelist.add(whitelistItem.toLowerCase());
        }
    }

    private static void loadDimensionBlacklist(ConfigurationHandler configurationHandler) {
        dimensionBlacklist.clear();
        Property blacklistProp = configurationHandler.config.get(ConfigurationHandler.CATEGORY_ENTITIES + "." + "rogue_android", "dimension.blacklist", new int[]{1});
        blacklistProp.comment = "Rogue Android Dimension ID blacklist";
        int[] blacklist = blacklistProp.getIntList();
        for (int blacklistItem : blacklist) {
            dimensionBlacklist.add(blacklistItem);
        }
    }

    private static void loadDimensionWhitelist(ConfigurationHandler configurationHandler) {
        dimensionWhitelist.clear();
        Property whitelistProp = configurationHandler.config.get(ConfigurationHandler.CATEGORY_ENTITIES + ".rogue_android", "dimension.whitelist", new int[0]);
        whitelistProp.comment = "Rogue Android Dimension ID whitelist";
        int[] whitelist = whitelistProp.getIntList();

        for (int item : whitelist) {
            dimensionWhitelist.add(item);
        }
    }
}
