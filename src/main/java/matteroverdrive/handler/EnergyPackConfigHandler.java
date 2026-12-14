package matteroverdrive.handler;

import matteroverdrive.items.weapon.EnergyPack;
import matteroverdrive.util.IConfigSubscriber;
import net.minecraftforge.common.config.Property;

public class EnergyPackConfigHandler implements IConfigSubscriber {
    @Override
    public void onConfigChanged(ConfigurationHandler config) {
        Property property = config.config.get(
                ConfigurationHandler.CATEGORY_WEAPON,
                ConfigurationHandler.KEY_WEAPON_ENERGY_PACK_VALUE,
                EnergyPack.DEFAULT_ENERGY_AMOUNT);
        property.comment = "Maximum energy supplied by an Energy Pack, in RF.";
        property.setMinValue(0);
        property.setMaxValue(Integer.MAX_VALUE);
        property.setLanguageKey("config.weapon_values.energy_pack_value");
        EnergyPack.ENERGYPACKVALUE = property.getInt(EnergyPack.DEFAULT_ENERGY_AMOUNT);
    }
}
