package matteroverdrive.items.weapon.module;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.weapon.IWeaponScope;
import matteroverdrive.items.includes.MOBaseItem;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import java.util.List;

/**
 * CE holographic sight adapted to the 1.7.10 weapon-module and OBJ-renderer APIs.
 * The four metadata variants use separate reticles but share the same module slot.
 */
public class WeaponModuleHoloSights extends MOBaseItem implements IWeaponScope {
    public static final String[] VARIANT_NAMES = {"normal", "wide", "small", "dot"};
    private IIcon[] icons;

    public WeaponModuleHoloSights(String name) {
        super(name);
        setCreativeTab(MatterOverdrive.tabMatterOverdrive_modules);
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    private int getVariant(ItemStack stack) {
        int damage = stack.getItemDamage();
        return damage >= 0 && damage < VARIANT_NAMES.length ? damage : 0;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + VARIANT_NAMES[getVariant(stack)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs creativeTabs, List list) {
        for (int i = 0; i < VARIANT_NAMES.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        icons = new IIcon[VARIANT_NAMES.length];
        for (int i = 0; i < VARIANT_NAMES.length; i++) {
            icons[i] = iconRegister.registerIcon(Reference.MOD_ID + ":holo_sight_" + i);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        int variant = damage >= 0 && damage < VARIANT_NAMES.length ? damage : 0;
        return icons == null ? itemIcon : icons[variant];
    }

    @Override
    public int getSlot(ItemStack module) {
        return Reference.MODULE_SIGHTS;
    }

    @Override
    public String getModelPath() {
        return Reference.PATH_MODEL_ITEMS + "weapon_module_holo_sights.obj";
    }

    @Override
    public ResourceLocation getModelTexture(ItemStack module) {
        return new ResourceLocation(Reference.PATH_ELEMENTS + "holo_sight_" + getVariant(module) + ".png");
    }

    @Override
    public String getModelName(ItemStack module) {
        return "holo_sights";
    }

    @Override
    public float modifyWeaponStat(int statID, ItemStack module, ItemStack weapon, float originalStat) {
        return originalStat;
    }

    @Override
    public float getYOffset(ItemStack scopeStack, ItemStack weaponStack) {
        return -0.18f;
    }

    @Override
    public float getZoomAmount(ItemStack scopeStack, ItemStack weaponStack) {
        return 0.3f;
    }

    @Override
    public float getAccuracyModify(ItemStack scopeStack, ItemStack weaponStack, boolean zoomed, float originalAccuracy) {
        return originalAccuracy * (zoomed ? 0.6f : 0.8f);
    }
}
