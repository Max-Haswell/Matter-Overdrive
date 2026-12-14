package matteroverdrive.world;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.gameevent.TickEvent;
import matteroverdrive.Reference;
import matteroverdrive.data.world.GenPositionWorldData;
import matteroverdrive.handler.ConfigurationHandler;
import matteroverdrive.init.MatterOverdriveBlocks;
import matteroverdrive.util.IConfigSubscriber;
import matteroverdrive.util.MOLog;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.common.config.Property;

import java.util.*;

public class MOWorldGen implements IWorldGenerator, IConfigSubscriber {
    Random oreRandom;
    Random anomaliesRandom;
    Random buildingsRandom;
    public static WorldGenMinable dilithiumGen;
    public static WorldGenMinable tritaniumGen;
    public static MOAndroidHouseBuilding androidHouse;
    public static WorldGenGravitationalAnomaly anomalyGen;
    public static MOSandPit sandPit;
    public static MOWorldGenCrashedSpaceShip crashedSpaceShip;
    public static float BUILDING_SPAWN_CHANCE = 0.01f;
    public static final int TRITANIUM_VEINS_PER_CHUNK = 5;
    public static final int TRITANIUM_VEIN_SIZE = 4;
    public static final int DILITHIUM_VEINS_PER_CHUNK = 2;
    public static final int DILITHIUM_VEIN_SIZE = 3;
    public List<WeightedRandomMOWorldGenBuilding> buildings;
    public Queue<MOWorldGenBuilding.WorldGenBuildingWorker> worldGenBuildingQueue;
    HashSet<Integer> oreDimentionsBlacklist;
    private final Set<Integer> structureDimensionBlacklist = new HashSet<Integer>();

    boolean generateTritanium;
    boolean generateDilithium;
    boolean generateAnomalies;
    boolean generateBuildings;
    private final Map<Integer, Integer> anomalySpawnBaseYByDimension = new HashMap<Integer, Integer>();

    public MOWorldGen(ConfigurationHandler configurationHandler) {
        oreRandom = new Random();
        anomaliesRandom = new Random();
        buildingsRandom = new Random();
        buildings = new ArrayList<>();
        worldGenBuildingQueue = new ArrayDeque<>();

        tritaniumGen = new WorldGenMinable(MatterOverdriveBlocks.tritaniumOre, TRITANIUM_VEIN_SIZE);
        dilithiumGen = new WorldGenMinable(MatterOverdriveBlocks.dilithiumOre, DILITHIUM_VEIN_SIZE);
        buildings.add(new WeightedRandomMOWorldGenBuilding(new MOAndroidHouseBuilding("android_house"), 20));
        buildings.add(new WeightedRandomMOWorldGenBuilding(new MOSandPit("sand_pit_house", 3), 100));
        buildings.add(new WeightedRandomMOWorldGenBuilding(new MOWorldGenCrashedSpaceShip("crashed_ship"), 60));
        buildings.add(new WeightedRandomMOWorldGenBuilding(new MOWorldGenUnderwaterBase("underwater_base"), 20));
        buildings.add(new WeightedRandomMOWorldGenBuilding(new MOWorldGenCargoShip("cargo_ship"), 5));
        anomalyGen = new WorldGenGravitationalAnomaly("gravitational_anomaly", 0.005f, 2048, 2048 + 8192);
        oreDimentionsBlacklist = new HashSet<>();

        configurationHandler.subscribe(anomalyGen);
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
        switch (world.provider.dimensionId) {
            case -1:
                generateNether(world, random, chunkX * 16, chunkZ * 16);
                break;
            case 0:
                generateOverworld(world, random, chunkX * 16, chunkZ * 16);
                break;
            case 2:
                generateEnd(world, random, chunkX * 16, chunkZ * 16);
                break;
            default:
                generateOther(world, random, chunkX * 16, chunkZ * 16);
        }

        long worldSeed = world.getSeed();
        Random moRandom = new Random(worldSeed);
        long xSeed = moRandom.nextLong() >> 2 + 1L;
        long zSeed = moRandom.nextLong() >> 2 + 1L;
        long chunkSeed = (xSeed * chunkX + zSeed * chunkZ) ^ worldSeed;
        oreRandom.setSeed(chunkSeed);
        anomaliesRandom.setSeed(chunkSeed);
        buildingsRandom.setSeed(chunkSeed);
        generateGravitationalAnomalies(world, anomaliesRandom, chunkX * 16, chunkZ * 16, world.provider.dimensionId);
        generateOres(world, oreRandom, chunkX * 16, chunkZ * 16, world.provider.dimensionId);
        startGenerateBuildings(world, buildingsRandom, chunkX, chunkZ, chunkGenerator, chunkProvider);
    }

    public void generateOverworld(World world, Random random, int chunkX, int chunkZ) {

    }

    public void generateNether(World world, Random random, int chunkX, int chunkZ) {

    }

    public void generateEnd(World world, Random random, int chunkX, int chunkZ) {

    }

    public void generateOther(World world, Random random, int chunkX, int chunkZ) {

    }

    public void generateOres(World world, Random random, int chunkX, int chunkZ, int dimentionID) {
        if (!oreDimentionsBlacklist.contains(dimentionID)) {
            if (generateDilithium) {
                for (int i = 0; i < DILITHIUM_VEINS_PER_CHUNK; i++) {
                    int x = chunkX + random.nextInt(16);
                    int z = chunkZ + random.nextInt(16);
                    int y = random.nextInt(28) + 4;

                    if (dilithiumGen.generate(world, random, x, y, z)) {

                    }
                }
            }

            if (generateTritanium) {
                for (int i = 0; i < TRITANIUM_VEINS_PER_CHUNK; i++) {
                    int x = chunkX + random.nextInt(16);
                    int z = chunkZ + random.nextInt(16);
                    int y = random.nextInt(60) + 4;

                    if (tritaniumGen.generate(world, random, x, y, z)) {

                    }
                }
            }
        }
    }

    private void generateGravitationalAnomalies(World world, Random random, int chunkX, int chunkZ, int dimention) {
        if (generateAnomalies) {
            int x = chunkX + random.nextInt(16);
            int z = chunkZ + random.nextInt(16);
            int baseY = anomalySpawnBaseYByDimension.containsKey(dimention)
                    ? anomalySpawnBaseYByDimension.get(dimention)
                    : 0;
            int verticalRange = Math.min(255 - baseY, 60);
            int y = Math.min(baseY + random.nextInt(verticalRange) + 4, 255);

            if (anomalyGen.generate(world, random, x, y, z)) {

            }
        }
    }

    private boolean shouldGenerate(Block block, ConfigurationHandler config) {
        Property p = config.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN, ConfigurationHandler.CATEGORY_WORLD_SPAWN + "." + block.getUnlocalizedName(), true);
        p.setLanguageKey(block.getUnlocalizedName() + ".name");
        return p.getBoolean(true);
    }

    private void startGenerateBuildings(World world, Random random, int chunkX, int chunkZ, IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
        if (generateBuildings && !structureDimensionBlacklist.contains(world.provider.dimensionId)
                && random.nextDouble() < BUILDING_SPAWN_CHANCE) {
            int XCoord = chunkX * 16 + random.nextInt(16);
            int ZCoord = chunkZ * 16 + random.nextInt(16);
            int YCoord = world.getHeightValue(XCoord, ZCoord) - 2;

            WeightedRandomMOWorldGenBuilding building = getRandomBuilding(world, XCoord, YCoord, ZCoord, random);
            if (building != null)
                startBuildingGeneration(building.worldGenBuilding, XCoord, YCoord, ZCoord, random, world, chunkGenerator, chunkProvider, false);
        }
    }

    public MOWorldGenBuilding.WorldGenBuildingWorker startBuildingGeneration(MOWorldGenBuilding building, int x, int y, int z, Random random, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider, boolean forceGeneration) {
        if (building != null && (forceGeneration || (building.shouldGenerate(random, world, x, y, z) && building.isLocationValid(world, x, y, z)))) {
            MOWorldGenBuilding.WorldGenBuildingWorker worker = building.createWorker(random, x, y, z, world, chunkGenerator, chunkProvider);
            worldGenBuildingQueue.add(worker);
            return worker;
        }
        return null;
    }

    public void manageBuildingGeneration(TickEvent.WorldTickEvent worldTickEvent) {
        MOWorldGenBuilding.WorldGenBuildingWorker worker = worldGenBuildingQueue.peek();
        if (worker != null) {
            if (worker.generate()) {
                worldGenBuildingQueue.remove();
                return;
            }
        }
    }

    public WeightedRandomMOWorldGenBuilding getRandomBuilding(World world, int x, int y, int z, Random random) {
        int totalWeight = getTotalBuildingsWeight(random, world, x, y, z, buildings);
        if (totalWeight <= 0) {
            return null;
        }
        return getBuilding(random, world, x, y, z, buildings, random.nextInt(totalWeight));
    }

    public int getTotalBuildingsWeight(Random random, World world, int x, int y, int z, Collection p_76272_0_) {
        int i = 0;
        WeightedRandomMOWorldGenBuilding building;

        for (Iterator iterator = p_76272_0_.iterator(); iterator.hasNext(); i += building.getWeight(random, world, x, y, z)) {
            building = (WeightedRandomMOWorldGenBuilding) iterator.next();
        }

        return i;
    }

    public WeightedRandomMOWorldGenBuilding getBuilding(Random random, World world, int x, int y, int z, Collection par1Collection, int weight) {
        int j = weight;
        Iterator iterator = par1Collection.iterator();
        WeightedRandomMOWorldGenBuilding building;

        do {
            if (!iterator.hasNext()) {
                return null;
            }

            building = (WeightedRandomMOWorldGenBuilding) iterator.next();
            j -= building.getWeight(random, world, x, y, z);
        }
        while (j >= 0);

        return building;
    }

    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        Property shouldGenerateOres = config.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN, ConfigurationHandler.CATEGORY_WORLD_SPAWN_ORES, true);
        shouldGenerateOres.comment = "Should Matter Overdrive Megadrive ore blocks be generated?";
        generateTritanium = shouldGenerate(MatterOverdriveBlocks.tritaniumOre, config) && shouldGenerateOres.getBoolean(true);
        generateDilithium = shouldGenerate(MatterOverdriveBlocks.dilithiumOre, config) && shouldGenerateOres.getBoolean(true);
        Property shouldGenerateOthers = config.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN, ConfigurationHandler.CATEGORY_WORLD_SPAWN_OTHER, true);
        shouldGenerateOthers.comment = "Should other Matter Overdrive Megadrive world blocks be generated?";
        generateAnomalies = shouldGenerate(MatterOverdriveBlocks.gravitational_anomaly, config) && shouldGenerateOthers.getBoolean(true);
        loadAnomalySpawnBaseY(config);
        this.oreDimentionsBlacklist.clear();
        Property oreDimentionBlacklistProp = config.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN, "ore_gen_blacklist", new int[]{-1, 2});
        oreDimentionBlacklistProp.comment = "A blacklist of all the Dimensions ores shouldn't spawn in";
        oreDimentionBlacklistProp.setLanguageKey("config.ore_gen_blacklist.name");
        int[] oreDimentionBlacklist = oreDimentionBlacklistProp.getIntList();
        for (int i = 0; i < oreDimentionBlacklist.length; i++) {
            this.oreDimentionsBlacklist.add(oreDimentionBlacklist[i]);
        }
        generateBuildings = config.getBool("generate buildings", ConfigurationHandler.CATEGORY_WORLD_GEN, true, "Should Matter Overdrive Megadrive buildings generate (ImageGen)?");

        Property houseProperty = config.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN, ConfigurationHandler.KEY_HOUSE, true);
        houseProperty.setComment("Should the Matter Overdrive Mad Scientist village house generate?");
        houseProperty.setLanguageKey("config.world_gen.generate_house.name");
        MadScientistHouse.generateBuilding = houseProperty.getBoolean(true);

        updateBuildingWeight(config, "android_house", ConfigurationHandler.KEY_ANDROID_HOUSE_SPAWN_CHANCE,
                20, "config.world_gen.android_house_spawn_chance.name", "Android House");
        updateBuildingWeight(config, "sand_pit_house", ConfigurationHandler.KEY_SAND_PIT_SPAWN_CHANCE,
                100, "config.world_gen.sand_pit_spawn_chance.name", "Sand Pit");
        updateBuildingWeight(config, "crashed_ship", ConfigurationHandler.KEY_CRASHED_SHIP_SPAWN_CHANCE,
                60, "config.world_gen.crashed_ship_spawn_chance.name", "Crashed Space Ship");
        updateBuildingWeight(config, "underwater_base", ConfigurationHandler.KEY_UNDERWATER_BASE_SPAWN_CHANCE,
                20, "config.world_gen.underwater_base_spawn_chance.name", "Underwater Base");
        updateBuildingWeight(config, "cargo_ship", ConfigurationHandler.KEY_CARGO_SHIP_SPAWN_CHANCE,
                5, "config.world_gen.cargo_ship_spawn_chance.name", "Cargo Ship");

        structureDimensionBlacklist.clear();
        Property structureBlacklist = config.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN,
                ConfigurationHandler.KEY_STRUCTURE_GEN_BLACKLIST, new int[0]);
        structureBlacklist.setComment("Dimensions where Matter Overdrive structures should not spawn. "
                + "The empty default preserves the legacy all-dimension behavior.");
        structureBlacklist.setLanguageKey("config.structure_gen_blacklist.name");
        for (int dimensionId : structureBlacklist.getIntList()) {
            structureDimensionBlacklist.add(dimensionId);
        }
    }

    private void updateBuildingWeight(ConfigurationHandler configurationHandler, String buildingName, String propertyKey,
                                      int defaultWeight, String languageKey, String displayName) {
        Property property = configurationHandler.config.get(ConfigurationHandler.CATEGORY_WORLD_GEN,
                propertyKey, defaultWeight);
        property.setComment(displayName + " selection weight (0-100), applied after the existing per-chunk "
                + "structure-generation roll. This is not a per-chunk spawn chance.");
        property.setMinValue(0);
        property.setMaxValue(100);
        property.setLanguageKey(languageKey);

        int storedWeight = property.getInt(defaultWeight);
        int weight = Math.max(0, Math.min(100, storedWeight));
        if (weight != storedWeight) {
            property.set(weight);
        }

        for (int i = 0; i < buildings.size(); i++) {
            WeightedRandomMOWorldGenBuilding building = buildings.get(i);
            if (buildingName.equals(building.worldGenBuilding.getName())) {
                // Replace the immutable weighted entry without changing selector order or building state.
                buildings.set(i, new WeightedRandomMOWorldGenBuilding(building.worldGenBuilding, weight));
                return;
            }
        }
    }

    private void loadAnomalySpawnBaseY(ConfigurationHandler configurationHandler) {
        anomalySpawnBaseYByDimension.clear();
        String category = ConfigurationHandler.CATEGORY_WORLD_GEN + ".gravitational_anomaly";
        Property spawnYLevels = configurationHandler.config.get(
                category,
                ConfigurationHandler.KEY_GRAVITATIONAL_ANOMALY_SPAWN_LEVEL,
                new String[0]);
        spawnYLevels.comment = "Optional per-dimension gravitational anomaly base Y values, formatted as dimension_id:base_y. "
                + "Unlisted dimensions keep the legacy Y range (4-63). Valid base_y values are 0-254.";

        for (String entry : spawnYLevels.getStringList()) {
            String[] parts = entry.split(":", -1);
            if (parts.length != 2) {
                MOLog.warn("Ignoring invalid gravitational anomaly spawn Y entry '%s'; expected dimension_id:base_y.", entry);
                continue;
            }

            try {
                int dimension = Integer.parseInt(parts[0].trim());
                int baseY = Integer.parseInt(parts[1].trim());
                if (baseY < 0 || baseY >= 255) {
                    MOLog.warn("Ignoring gravitational anomaly spawn Y entry '%s'; base_y must be in [0, 254].", entry);
                    continue;
                }
                anomalySpawnBaseYByDimension.put(dimension, baseY);
            } catch (NumberFormatException exception) {
                MOLog.warn("Ignoring invalid gravitational anomaly spawn Y entry '%s'.", entry);
            }
        }
    }

    public static GenPositionWorldData getWorldPositionData(World world) {
        GenPositionWorldData data = (GenPositionWorldData) world.loadItemData(GenPositionWorldData.class, Reference.WORLD_DATA_MO_GEN_POSITIONS);
        if (data == null) {
            data = new GenPositionWorldData(Reference.WORLD_DATA_MO_GEN_POSITIONS);
            world.setItemData(Reference.WORLD_DATA_MO_GEN_POSITIONS, data);
        }
        return data;
    }
}
