package matteroverdrive.api.weapon;

import matteroverdrive.Reference;

import java.util.Locale;

/** CE weapon stat names, with their corresponding stable legacy stat IDs. */
public enum WeaponStats implements IWeaponStat {
    DAMAGE,
    BLOCK_DAMAGE,
    EXPLOSION_DAMAGE,
    FIRE_DAMAGE,
    AMMO,
    EFFECT,
    FIRE_RATE,
    HEAL,
    ACCURACY,
    MAX_HEAT,
    RANGE,
    RICOCHET;

    @Override
    public boolean isPositive(float value) {
        switch (this) {
            case DAMAGE:
                return value == 0;
            case BLOCK_DAMAGE:
                return true;
            case EXPLOSION_DAMAGE:
            case FIRE_DAMAGE:
            case AMMO:
            case EFFECT:
            case FIRE_RATE:
            case HEAL:
                return value > 0;
            default:
                return false;
        }
    }

    @Override
    public String getName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Map CE stat names onto the legacy 1.7.10 integer API. Custom CE stat
     * names that have no legacy equivalent intentionally return -1.
     */
    public static int getLegacyStatId(IWeaponStat stat) {
        if (stat == null || stat.getName() == null) {
            return -1;
        }

        String name = stat.getName().toLowerCase(Locale.ROOT);
        switch (name) {
            case "damage":
                return Reference.WS_DAMAGE;
            case "block_damage":
                return Reference.WS_BLOCK_DAMAGE;
            case "explosion_damage":
                return Reference.WS_EXPLOSION_DAMAGE;
            case "fire_damage":
                return Reference.WS_FIRE_DAMAGE;
            case "ammo":
                return Reference.WS_AMMO;
            case "effect":
                return Reference.WS_EFFECT;
            case "fire_rate":
                return Reference.WS_FIRE_RATE;
            case "heal":
                return Reference.WS_HEAL;
            case "accuracy":
                return Reference.WS_ACCURACY;
            case "max_heat":
                return Reference.WS_MAX_HEAT;
            case "range":
                return Reference.WS_RANGE;
            case "ricochet":
                return Reference.WS_RICOCHET;
            default:
                return -1;
        }
    }
}
