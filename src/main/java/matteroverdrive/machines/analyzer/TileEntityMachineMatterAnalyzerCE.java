package matteroverdrive.machines.analyzer;

import matteroverdrive.api.inventory.UpgradeTypes;

/**
 * Legacy-compatible adapter for the CE Analyzer's automation and muffler
 * behavior. The original GUI/database slot and all other legacy upgrades stay
 * intact; only the face-accessible slots and muffler upgrade are extended.
 */
public class TileEntityMachineMatterAnalyzerCE extends TileEntityMachineMatterAnalyzer {
    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        // CE exposes only the analysis input to automation. Keep the legacy
        // database/scanner slot available through the Analyzer GUI only.
        return new int[]{input_slot};
    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return type == UpgradeTypes.Muffler || super.isAffectedByUpgrade(type);
    }

    @Override
    public float soundVolume() {
        if (getUpgradeMultiply(UpgradeTypes.Muffler) >= 2.0d) {
            return 0.0f;
        }
        return super.soundVolume();
    }
}
