package matteroverdrive.items.food;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import net.minecraft.item.ItemFood;

/**
 * Shared legacy food-item base matching the CE constructor contract.
 * Minecraft 1.7.10 uses the texture atlas, so setTextureName replaces CE's
 * model-registration callback here.
 */
public class MOItemFood extends ItemFood {
    public String name;

    public MOItemFood(String name, int amount, float saturation, boolean isWolfFood) {
        super(amount, saturation, isWolfFood);
        this.name = name;
        setUnlocalizedName(name);
        setTextureName(Reference.MOD_ID + ":" + name);
        setCreativeTab(MatterOverdrive.tabMatterOverdrive_food);
    }
}
