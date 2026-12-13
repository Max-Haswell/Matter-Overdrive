package matteroverdrive.api.inventory;

/**
 * All machine stats that can be changed by {@link IUpgrade}.
 *
 * Keep the legacy constants in their original order: their ordinals are part
 * of the 1.7.10 API. CE-specific stats are appended rather than inserted.
 */
public enum UpgradeTypes {
    /** The speed of the machine. */
    Speed,
    /** The power usage of the machine. */
    PowerUsage,
    /** The main output of the machine. */
    Output,
    /** The secondary output of the machine. */
    SecondOutput,
    /** The fail rate of the machine. */
    Fail,
    /** The range of the machine. */
    Range,
    /** The power storage of the machine. */
    PowerStorage,
    /** The power transfer speed of the machine. */
    PowerTransfer,
    /** The matter storage of the machine. */
    MatterStorage,
    /** The matter transfer speed of the machine. */
    MatterTransfer,
    Other,
    /** The matter usage of a machine, added by the CE upgrade system. */
    MatterUsage,
    /** Suppresses supported machine sounds. */
    Muffler
}
