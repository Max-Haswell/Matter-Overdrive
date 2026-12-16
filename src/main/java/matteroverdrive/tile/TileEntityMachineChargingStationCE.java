package matteroverdrive.tile;

/**
 * Adds the CE spelling for the range accessor without replacing the legacy
 * Charging Station tile or changing its multiblock, RF, NBT or configuration
 * behavior. {@link #getRage()} remains inherited for binary compatibility.
 */
public class TileEntityMachineChargingStationCE extends TileEntityMachineChargingStation {
    /** CE-compatible alias for the legacy, misspelled {@link #getRage()} API. */
    public int getRange() {
        return getRage();
    }
}
