package matteroverdrive.api.weapon;

/**
 * Typed weapon-stat marker adapted from the CE API without depending on the
 * 1.12-only IStringSerializable interface.
 */
public interface IWeaponStat {
    /** Returns the stable, lowercase identifier for this stat. */
    String getName();

    /** Returns whether a value is considered beneficial for this stat. */
    boolean isPositive(float value);
}
