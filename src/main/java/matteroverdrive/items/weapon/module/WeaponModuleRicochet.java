package matteroverdrive.items.weapon.module;

import cpw.mods.fml.common.registry.GameRegistry;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.weapon.IWeaponModule;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.items.includes.MOBaseItem;
import matteroverdrive.util.MOStringHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.ShapedOreRecipe;

import java.util.List;

/**
 * CE ricochet module adapted to the 1.7.10 weapon-module API.
 */
public class WeaponModuleRicochet extends MOBaseItem implements IWeaponModule {
    public WeaponModuleRicochet(String name) {
        super(name);
        setCreativeTab(MatterOverdrive.tabMatterOverdrive_modules);
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    @Override
    public void register() {
        super.register();
    }

    /** Register the CE recipe after the vanilla and mod OreDictionary entries are ready. */
    public void registerRecipes() {
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this), " G ", "DSD", " T ",
                'G', "blockGlass",
                'D', Items.fire_charge,
                'S', "slimeball",
                'T', MatterOverdriveItems.tritanium_plate));
    }

    @Override
    public boolean hasDetails(ItemStack itemStack) {
        return true;
    }

    @Override
    public void addDetails(ItemStack itemStack, EntityPlayer player, List infos) {
        super.addDetails(itemStack, player, infos);
        infos.add(MOStringHelper.translateToLocal("moduleslot." + getSlot(itemStack) + ".name"));
    }

    @Override
    public int getSlot(ItemStack module) {
        return Reference.MODULE_OTHER;
    }

    @Override
    public String getModelPath() {
        return null;
    }

    @Override
    public ResourceLocation getModelTexture(ItemStack module) {
        return null;
    }

    @Override
    public String getModelName(ItemStack module) {
        return null;
    }

    @Override
    public float modifyWeaponStat(int statID, ItemStack module, ItemStack weapon, float originalStat) {
        return statID == Reference.WS_RICOCHET ? 100f : originalStat;
    }
}
