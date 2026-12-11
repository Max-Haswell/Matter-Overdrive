package matteroverdrive.items;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.items.includes.MOBaseItem;

/** Crafting base for the CE Holo Sights item family. */
public class HoloSightsBase extends MOBaseItem {
    public HoloSightsBase(String name) {
        super(name);
        setMaxStackSize(8);
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(MatterOverdrive.tabMatterOverdrive_modules);
    }
}
