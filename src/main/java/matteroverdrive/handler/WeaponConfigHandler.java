package matteroverdrive.handler;

import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.items.weapon.EnergyWeapon;
import matteroverdrive.items.weapon.IonSniper;
import matteroverdrive.items.weapon.OmniTool;
import matteroverdrive.items.weapon.Phaser;
import matteroverdrive.items.weapon.PhaserRifle;
import matteroverdrive.items.weapon.PlasmaShotgun;
import net.minecraftforge.common.config.Property;

import java.util.Locale;

/** Loads the CE weapon-tuning options while keeping legacy balance as the defaults. */
public class WeaponConfigHandler extends EnergyPackConfigHandler {
    private static final int MAX_RANGE = 512;
    private static final int MAX_DURATION = 72000;
    private static final int MAX_COOLDOWN = 1200;
    private static final int MAX_HEAT = 1000000;
    private static final int MAX_DAMAGE_OR_SPEED = 1024;

    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        super.onConfigChanged(config);

        Phaser.RANGE = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASER_RANGE_VALUE,
                18, 1, MAX_RANGE, "Phaser base range in blocks.");
        Phaser.MAX_HEAT = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASER_HEAT_VALUE,
                80, 1, MAX_HEAT, "Phaser maximum heat.");
        Phaser.MAX_CAPACITY = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASER_CAPACITY_VALUE,
                32000, 0, Integer.MAX_VALUE, "Phaser internal energy capacity in RF.");
        Phaser.BASE_SHOT_COOLDOWN = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASER_COOLDOWN_VALUE,
                10, 1, MAX_COOLDOWN, "Phaser cooldown between shots in ticks.");
        Phaser.MAX_USE_TIME = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASER_USE_VALUE,
                60, 1, MAX_DURATION, "Phaser maximum item-use duration in ticks.");

        PhaserRifle.RANGE = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_RANGE_VALUE,
                32, 1, MAX_RANGE, "Phaser Rifle base range in blocks.");
        PhaserRifle.MAX_HEAT = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_HEAT_VALUE,
                80, 1, MAX_HEAT, "Phaser Rifle maximum heat.");
        PhaserRifle.BASE_DAMAGE = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_DAMAGE_VALUE,
                8, 0, MAX_DAMAGE_OR_SPEED, "Phaser Rifle base projectile damage.");
        PhaserRifle.MAX_CAPACITY = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_CAPACITY_VALUE,
                32000, 0, Integer.MAX_VALUE, "Phaser Rifle internal energy capacity in RF.");
        PhaserRifle.SHOTSPEED = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_SPEED_VALUE,
                4, 0, MAX_DAMAGE_OR_SPEED, "Phaser Rifle projectile speed.");
        PhaserRifle.BASE_SHOT_COOLDOWN = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_COOLDOWN_VALUE,
                11, 1, MAX_COOLDOWN, "Phaser Rifle cooldown between shots in ticks.");
        PhaserRifle.MAX_USE_TIME = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_USE_VALUE,
                512, 1, MAX_DURATION, "Phaser Rifle maximum item-use duration in ticks.");
        PhaserRifle.ENERGY_PER_SHOT = readInt(config, ConfigurationHandler.KEY_WEAPON_PHASERRIFLE_ENERGY_VALUE,
                1024, 0, Integer.MAX_VALUE, "Phaser Rifle energy cost per shot in RF.");

        PlasmaShotgun.RANGE = readInt(config, ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_RANGE_VALUE,
                16, 1, MAX_RANGE, "Plasma Shotgun base range in blocks.");
        PlasmaShotgun.MAX_HEAT = readInt(config, ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_HEAT_VALUE,
                80, 1, MAX_HEAT, "Plasma Shotgun maximum heat.");
        PlasmaShotgun.BASE_DAMAGE = readInt(config, ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_DAMAGE_VALUE,
                16, 0, MAX_DAMAGE_OR_SPEED, "Plasma Shotgun base projectile damage.");
        PlasmaShotgun.MAX_CAPACITY = readInt(config, ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_CAPACITY_VALUE,
                32000, 0, Integer.MAX_VALUE, "Plasma Shotgun internal energy capacity in RF.");
        PlasmaShotgun.SHOTSPEED = readInt(config, ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_SPEED_VALUE,
                3, 0, MAX_DAMAGE_OR_SPEED, "Plasma Shotgun projectile speed.");
        PlasmaShotgun.BASE_SHOT_COOLDOWN = readInt(config,
                ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_COOLDOWN_VALUE,
                22, 1, MAX_COOLDOWN, "Plasma Shotgun cooldown between shots in ticks.");
        PlasmaShotgun.MAX_CHARGE_TIME = readInt(config,
                ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_CHARGE_VALUE,
                20, 1, MAX_DURATION, "Plasma Shotgun charge duration in ticks.");
        PlasmaShotgun.ENERGY_PER_SHOT = readInt(config,
                ConfigurationHandler.KEY_WEAPON_PLASMASHOTGUN_ENERGY_VALUE,
                2560, 0, Integer.MAX_VALUE, "Plasma Shotgun energy cost per shot in RF.");

        IonSniper.RANGE = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_RANGE_VALUE,
                96, 1, MAX_RANGE, "Ion Sniper base range in blocks.");
        IonSniper.MAX_HEAT = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_HEAT_VALUE,
                100, 1, MAX_HEAT, "Ion Sniper maximum heat.");
        IonSniper.BASE_DAMAGE = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_DAMAGE_VALUE,
                21, 0, MAX_DAMAGE_OR_SPEED, "Ion Sniper base projectile damage.");
        IonSniper.MAX_CAPACITY = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_CAPACITY_VALUE,
                32000, 0, Integer.MAX_VALUE, "Ion Sniper internal energy capacity in RF.");
        IonSniper.SHOTSPEED = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_SPEED_VALUE,
                8, 0, MAX_DAMAGE_OR_SPEED, "Ion Sniper projectile speed.");
        IonSniper.BASE_SHOT_COOLDOWN = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_COOLDOWN_VALUE,
                30, 1, MAX_COOLDOWN, "Ion Sniper cooldown between shots in ticks.");
        IonSniper.MAX_USE_TIME = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_USE_VALUE,
                512, 1, MAX_DURATION, "Ion Sniper maximum item-use duration in ticks.");
        IonSniper.ENERGY_PER_SHOT = readInt(config, ConfigurationHandler.KEY_WEAPON_ION_ENERGY_VALUE,
                3072, 0, Integer.MAX_VALUE, "Ion Sniper energy cost per shot in RF.");

        OmniTool.RANGE = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_RANGE_VALUE,
                48, 1, MAX_RANGE, "Omni Tool base range in blocks.");
        OmniTool.MAX_HEAT = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_HEAT_VALUE,
                80, 1, MAX_HEAT, "Omni Tool maximum heat.");
        OmniTool.BASE_DAMAGE = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_DAMAGE_VALUE,
                7, 0, MAX_DAMAGE_OR_SPEED, "Omni Tool base projectile damage.");
        OmniTool.MAX_CAPACITY = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_CAPACITY_VALUE,
                32000, 0, Integer.MAX_VALUE, "Omni Tool internal energy capacity in RF.");
        OmniTool.SHOTSPEED = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_SPEED_VALUE,
                3, 0, MAX_DAMAGE_OR_SPEED, "Omni Tool projectile speed.");
        OmniTool.BASE_SHOT_COOLDOWN = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_COOLDOWN_VALUE,
                18, 1, MAX_COOLDOWN, "Omni Tool cooldown between shots in ticks.");
        OmniTool.MAX_USE_TIME = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_USE_VALUE,
                240, 1, MAX_DURATION, "Omni Tool maximum item-use duration in ticks.");
        OmniTool.ENERGY_PER_SHOT = readInt(config, ConfigurationHandler.KEY_WEAPON_OMNITOOL_ENERGY_VALUE,
                512, 0, Integer.MAX_VALUE, "Omni Tool energy cost per shot in RF.");

        applyItemValues(MatterOverdriveItems.phaser, Phaser.RANGE, Phaser.MAX_CAPACITY);
        applyItemValues(MatterOverdriveItems.phaserRifle, PhaserRifle.RANGE, PhaserRifle.MAX_CAPACITY);
        applyItemValues(MatterOverdriveItems.plasmaShotgun, PlasmaShotgun.RANGE, PlasmaShotgun.MAX_CAPACITY);
        applyItemValues(MatterOverdriveItems.ionSniper, IonSniper.RANGE, IonSniper.MAX_CAPACITY);
        applyItemValues(MatterOverdriveItems.omniTool, OmniTool.RANGE, OmniTool.MAX_CAPACITY);
    }

    private int readInt(ConfigurationHandler config, String key, int defaultValue,
                        int minValue, int maxValue, String comment) {
        Property property = config.config.get(ConfigurationHandler.CATEGORY_WEAPON, key, defaultValue);
        property.comment = comment;
        property.setMinValue(minValue);
        property.setMaxValue(maxValue);
        property.setLanguageKey("config.weapon_values." + key.toLowerCase(Locale.ROOT).replace(' ', '_'));
        return property.getInt(defaultValue);
    }

    private void applyItemValues(EnergyWeapon weapon, int range, int capacity) {
        if (weapon != null) {
            weapon.setDefaultRange(range);
            weapon.setCapacity(capacity);
        }
    }
}
