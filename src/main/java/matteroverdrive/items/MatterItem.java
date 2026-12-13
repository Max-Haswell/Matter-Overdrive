package matteroverdrive.items;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.items.includes.MOBaseItem;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import java.util.List;

/**
 * CE's three collectible matter variants, adapted to the 1.7.10 metadata/icon APIs.
 * The CE snapshot defines no recipe or use for these items, so this class intentionally
 * keeps them as creative-tab items rather than inventing gameplay behavior.
 */
public class MatterItem extends MOBaseItem {
    public static final String[] SUB_ITEM_NAMES = {"antimatter", "darkmatter", "redmatter"};
    private static final String[] ICON_NAMES = {"2527", "unknown", "origin"};

    private IIcon[] icons;

    public MatterItem(String name) {
        super(name);
        setCreativeTab(MatterOverdrive.tabMatterOverdrive);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    private static int getVariantIndex(int metadata) {
        return metadata >= 0 && metadata < SUB_ITEM_NAMES.length ? metadata : 0;
    }

    public static MatterType getType(ItemStack stack) {
        int metadata = stack == null ? 0 : stack.getItemDamage();
        return MatterType.values()[getVariantIndex(metadata)];
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        int metadata = stack == null ? 0 : stack.getItemDamage();
        return super.getUnlocalizedName() + "." + SUB_ITEM_NAMES[getVariantIndex(metadata)];
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs creativeTabs, List list) {
        for (int metadata = 0; metadata < SUB_ITEM_NAMES.length; metadata++) {
            list.add(new ItemStack(item, 1, metadata));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        icons = new IIcon[ICON_NAMES.length];
        for (int metadata = 0; metadata < ICON_NAMES.length; metadata++) {
            icons[metadata] = iconRegister.registerIcon(Reference.MOD_ID + ":" + ICON_NAMES[metadata]);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        int metadata = getVariantIndex(damage);
        return icons == null ? itemIcon : icons[metadata];
    }

    public enum MatterType {
        ANTIMATTER,
        DARKMATTER,
        REDMATTER
    }
}
