package matteroverdrive.world;

import matteroverdrive.Reference;
import matteroverdrive.blocks.BlockDecorative;
import matteroverdrive.blocks.BlockTritaniumCrate;
import matteroverdrive.data.world.GenPositionWorldData;
import matteroverdrive.data.world.WorldPosition2D;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.init.MatterOverdriveBlocks;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.init.MatterOverdriveQuests;
import matteroverdrive.data.quest.logic.QuestLogicBlockInteract;
import matteroverdrive.data.quest.logic.QuestLogicTradeRoute;
import matteroverdrive.tile.TileEntityHoloSign;
import matteroverdrive.tile.TileEntityTritaniumCrate;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Random;

/** CE cargo-ship structure and loot adapted to the legacy 1.7.10 image generator. */
public class MOWorldGenCargoShip extends MOWorldGenBuilding {
    private static final int MIN_DISTANCE_APART = 4096;

    private final String[] holoTexts = new String[]{
            "Critical\nError", "Contacting\nSection 9", "System\nFailure",
            "Emergency\nPower\nOffline", "System\nReboot\nFailure", "Help Me", "I Need\nWater"
    };
    private final WeightedRandomChestContent[] cargoShipLoot;
    private Worker activeWorker;

    public MOWorldGenCargoShip(String name) {
        super(name, new ResourceLocation(Reference.PATH_WORLD_TEXTURES + "cargo_ship.png"), 58, 23);

        for (BlockDecorative blockDecorative : BlockDecorative.decorativeBlocks) {
            addMapping(blockDecorative.getBlockColor(0), blockDecorative);
        }
        addMapping(0xdb9c3a, MatterOverdriveBlocks.holoSign);
        addMapping(0x5fffbe, MatterOverdriveBlocks.transporter);
        addMapping(0xd2fb50, MatterOverdriveBlocks.industrialGlass);
        addMapping(0xdc01d8, Blocks.wooden_pressure_plate);
        addMapping(0xfc6b34, new BlockMapping(true, Blocks.gold_ore, Blocks.iron_ore, Blocks.coal_ore,
                MatterOverdriveBlocks.tritaniumOre));
        addMapping(0xeff73d, MatterOverdriveBlocks.fusionReactorIO);
        addMapping(0x1b2ff7, MatterOverdriveBlocks.network_pipe);
        addMapping(0x1f2312, MatterOverdriveBlocks.tritaniumCrate[10]); // Lime crate: quest contract destination.
        addMapping(0xab4824, Blocks.fence);
        addMapping(0x68d738, Blocks.carpet);
        addMapping(0xbdea8f, Blocks.ladder);
        addMapping(0x0d1626, MatterOverdriveBlocks.network_switch);
        addMapping(0xa8ed1c, MatterOverdriveBlocks.network_pipe);
        addMapping(0x4b285d, Blocks.oak_stairs);
        addMapping(0xcfd752, MatterOverdriveBlocks.network_router);
        addMapping(0x4d8dd3, MatterOverdriveBlocks.pattern_monitor);
        addMapping(0x6b3534, Blocks.bed);
        addMapping(0xff00ff, Blocks.air);
        addMapping(0x69960c, MatterOverdriveBlocks.tritaniumCrate[1]); // Red crate: captain's chest.

        // Scale each CE weight by six so the two pill variants and six barrel
        // variants can be represented as separate legacy weighted entries.
        cargoShipLoot = new WeightedRandomChestContent[]{
                loot(MatterOverdriveItems.emergency_ration, 0, 600),
                loot(MatterOverdriveItems.earl_gray_tea, 0, 300),
                loot(MatterOverdriveItems.romulan_ale, 0, 300),
                loot(MatterOverdriveItems.androidPill, 1, 30),
                loot(MatterOverdriveItems.androidPill, 2, 30),
                loot(MatterOverdriveItems.weapon_module_barrel, 0, 8),
                loot(MatterOverdriveItems.weapon_module_barrel, 1, 8),
                loot(MatterOverdriveItems.weapon_module_barrel, 2, 8),
                loot(MatterOverdriveItems.weapon_module_barrel, 3, 8),
                loot(MatterOverdriveItems.weapon_module_barrel, 4, 8),
                loot(MatterOverdriveItems.weapon_module_barrel, 5, 8),
                loot(MatterOverdriveItems.hc_battery, 0, 60),
                loot(MatterOverdriveItems.h_compensator, 0, 60),
                loot(MatterOverdriveItems.me_conversion_matrix, 0, 60),
                loot(MatterOverdriveItems.matterContainer, 0, 90),
                loot(MatterOverdriveItems.phaser, 0, 60)
        };
    }

    private static WeightedRandomChestContent loot(Item item, int metadata, int weight) {
        return new WeightedRandomChestContent(new ItemStack(item, 1, metadata), 1, 1, weight);
    }

    @Override
    public int getMetaFromColor(int color, Random random) {
        return 255 - getAlphaFromColor(color);
    }

    @Override
    protected boolean isLocationValid(World world, int x, int y, int z) {
        y = Math.min(y + 86, world.getHeight() - 18);
        return world.getBlock(x, y, z) == Blocks.air
                && world.getBlock(x + layerWidth, y, z) == Blocks.air
                && world.getBlock(x, y, z + layerHeight) == Blocks.air
                && world.getBlock(x + layerWidth, y, z + layerHeight) == Blocks.air
                && world.getBlock(x, y + 16, z) == Blocks.air
                && world.getBlock(x + layerWidth, y + 16, z) == Blocks.air
                && world.getBlock(x, y + 16, z + layerHeight) == Blocks.air
                && world.getBlock(x + layerWidth, y + 16, z + layerHeight) == Blocks.air;
    }

    @Override
    protected boolean shouldGenerate(Random random, World world, int x, int y, int z) {
        return world.getBiomeGenForCoords(x, z) != BiomeGenBase.hell
                && isFarEnoughFromOthers(world, x, z, MIN_DISTANCE_APART);
    }

    @Override
    public void onGenerationWorkerCreated(WorldGenBuildingWorker worker) {
        setyOffset(86);
    }

    @Override
    public WorldGenBuildingWorker createWorker(Random random, int x, int y, int z, World world,
                                                IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
        Worker worker = new Worker();
        worker.init(this, random, x, y, z, world, chunkGenerator, chunkProvider);
        onGenerationWorkerCreated(worker);
        GenPositionWorldData data = MOWorldGen.getWorldPositionData(world);
        if (data != null) {
            data.addPosition(getName(), new WorldPosition2D(x + layerWidth / 2, z + layerHeight / 2));
        }
        return worker;
    }

    @Override
    protected void onGeneration(Random random, World world, int x, int y, int z) {
        Worker worker = activeWorker;
        if (worker != null && worker.hasContractDestination && worker.contractQuest != null) {
            TileEntity tileEntity = world.getTileEntity(worker.contractX, worker.contractY, worker.contractZ);
            if (tileEntity instanceof TileEntityTritaniumCrate) {
                ItemStack contract = worker.contractQuest.getContract();
                ((TileEntityTritaniumCrate) tileEntity).getInventory().addItem(contract);
            }
        }
    }

    @Override
    public void onBlockPlace(World world, Block block, int x, int y, int z, Random random, int color) {
        Worker worker = activeWorker;
        if (world.isRemote || worker == null) {
            return;
        }

        if (block == MatterOverdriveBlocks.holoSign) {
            if (colorsMatch(color, 0xd8ff00)) {
                world.setBlockMetadataWithNotify(x, y, z, ForgeDirection.EAST.ordinal(), 3);
            } else if (colorsMatch(color, 0xaccb00)) {
                world.setBlockMetadataWithNotify(x, y, z, ForgeDirection.WEST.ordinal(), 3);
            }
            TileEntity tileEntity = world.getTileEntity(x, y, z);
            if (tileEntity instanceof TileEntityHoloSign && random.nextInt(100) < 30) {
                ((TileEntityHoloSign) tileEntity).setText(holoTexts[random.nextInt(holoTexts.length)]);
            }
        } else if (block instanceof BlockTritaniumCrate) {
            TileEntity tileEntity = world.getTileEntity(x, y, z);
            if (!(tileEntity instanceof TileEntityTritaniumCrate)) {
                return;
            }

            IInventory inventory = (TileEntityTritaniumCrate) tileEntity;
            WeightedRandomChestContent.generateChestContents(random, cargoShipLoot, inventory, 1);

            if (colorsMatch(color, 0x69960c) && worker.contractQuest != null) {
                QuestLogicBlockInteract.setBlockPosition(worker.contractQuest, x, y, z,
                        world.provider.dimensionId);
                ItemStack agreement = new ItemStack(MatterOverdriveItems.isolinear_circuit)
                        .setStackDisplayName(QuestLogicTradeRoute.AGREEMENT_NAME);
                ((TileEntityTritaniumCrate) tileEntity).getInventory().addItem(agreement);
            } else if (colorsMatch(color, 0x1f2312) && !worker.questAdded && worker.contractQuest != null) {
                worker.questAdded = true;
                worker.hasContractDestination = true;
                worker.contractX = x;
                worker.contractY = y;
                worker.contractZ = z;
            }
        }
    }

    private final class Worker extends WorldGenBuildingWorker {
        private final QuestStack contractQuest = MatterOverdriveQuests.tradeRoute == null
                ? null : new QuestStack(MatterOverdriveQuests.tradeRoute);
        private boolean questAdded;
        private boolean hasContractDestination;
        private int contractX;
        private int contractY;
        private int contractZ;

        @Override
        public boolean generate() {
            Worker previousWorker = activeWorker;
            activeWorker = this;
            try {
                return super.generate();
            } finally {
                activeWorker = previousWorker;
            }
        }
    }
}
