package matteroverdrive.items.tools;

import matteroverdrive.Reference;
import matteroverdrive.init.MatterOverdriveItems;
import net.minecraft.item.ItemSpade;

/** The 1.7.10 tritanium shovel, using the shared tritanium tool material. */
public class TritaniumShovel extends ItemSpade {
    public TritaniumShovel(String name) {
        super(MatterOverdriveItems.toolMaterialTritanium);
        setUnlocalizedName(name);
        setTextureName(Reference.MOD_ID + ":" + name);
    }
}
