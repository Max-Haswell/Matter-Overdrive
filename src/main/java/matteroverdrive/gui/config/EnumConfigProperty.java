package matteroverdrive.gui.config;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.IConfigElement;

import java.util.Map;
import java.util.TreeMap;

public class EnumConfigProperty extends GuiConfigEntries.SelectValueEntry {
    public EnumConfigProperty(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement, getSelectableValues(configElement));
    }

    @Override
    public void updateValueButtonText() {
        super.updateValueButtonText();
        int index = 0;
        try {
            index = Integer.parseInt(getCurrentValue());
        } catch (NumberFormatException ignored) {
        }
        String[] validValues = configElement.getValidValues();
        if (index < 0 || index >= validValues.length) {
            index = 0;
        }
        btnValue.displayString = validValues[index];
    }

    private static Map<Object, String> getSelectableValues(IConfigElement configElement) {
        Map<Object, String> selectableValues = new TreeMap<Object, String>();

        for (int i = 0; i < configElement.getValidValues().length; i++) {
            selectableValues.put(i, configElement.getValidValues()[i]);
        }

        return selectableValues;
    }
}
