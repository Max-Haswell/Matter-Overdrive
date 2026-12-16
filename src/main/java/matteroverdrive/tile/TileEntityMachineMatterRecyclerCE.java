package matteroverdrive.tile;

import matteroverdrive.api.inventory.UpgradeTypes;

/**
 * Selective legacy-API adapter for the CE Recycler's running conditions.
 *
 * <p>The legacy Recycler class remains the implementation and therefore keeps
 * its inventory, energy storage, progress NBT, sided-inventory and CoFH RF
 * contracts. Only the CE redstone/energy gate and Muffler upgrade are added.</p>
 */
public class TileEntityMachineMatterRecyclerCE extends TileEntityMachineMatterRecycler {
    @Override
    public boolean isRecycling() {
        return getRedstoneActive()
                && energyStorage.getEnergyStored() > 0
                && super.isRecycling();
    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return type == UpgradeTypes.Muffler || super.isAffectedByUpgrade(type);
    }
}
