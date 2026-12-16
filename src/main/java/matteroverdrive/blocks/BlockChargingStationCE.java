package matteroverdrive.blocks;

import matteroverdrive.tile.TileEntityMachineChargingStationCE;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Keeps the legacy Charging Station block and multiblock behavior, but creates
 * a tile that also exposes the CE {@code getRange()} API name.
 */
public class BlockChargingStationCE extends BlockChargingStation {
    public BlockChargingStationCE(Material material, String name) {
        super(material, name);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int metadata) {
        return new TileEntityMachineChargingStationCE();
    }
}
