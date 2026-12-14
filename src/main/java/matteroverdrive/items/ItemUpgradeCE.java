package matteroverdrive.items;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import cpw.mods.fml.common.registry.GameRegistry;
import matteroverdrive.Reference;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.init.MatterOverdriveRecipes;
import matteroverdrive.util.MOStringHelper;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Legacy 1.7.10 extension of ItemUpgrade with the CE matter-usage stat and
 * metadata-8 muffler. The existing metadata values 0..7 and item registry name
 * remain unchanged.
 */
public class ItemUpgradeCE extends ItemUpgrade {
    public static final int MUFFLER_METADATA = 8;

    @SideOnly(Side.CLIENT)
    private IIcon mufflerIcon;

    public ItemUpgradeCE(String name) {
        super(name);
    }

    @Override
    public void register(String name) {
        // Register the same item ID without inheriting the legacy recipes. The CE
        // recipe set is installed later, after Matter Overdrive's OreDictionary
        // entries (including gemDilithium) have been registered.
        GameRegistry.registerItem(this, name);
    }

    /** Register the CE upgrade recipes using legacy ItemStacks and OreDictionary ingredients. */
    public void registerRecipes() {
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 0),
                " R ", " C ", " T ",
                'R', "dustRedstone",
                'C', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 0),
                'T', MatterOverdriveItems.tritanium_plate));
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 1),
                " R ", "GUG", " E ",
                'R', "dustRedstone",
                'G', "dustGlowstone",
                'U', new ItemStack(this, 1, 0),
                'E', "gemEmerald"));
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 2),
                " B ", "RUR", " C ",
                'B', MatterOverdriveItems.battery,
                'R', "dustRedstone",
                'U', new ItemStack(this, 1, 0),
                'C', "gemQuartz"));
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 3),
                " D ", "RUR", " G ",
                'D', "gemDiamond",
                'R', "dustRedstone",
                'U', new ItemStack(this, 1, 0),
                'G', "ingotGold"));
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 4),
                " E ", "RUR", " G ",
                'E', "enderpearl",
                'R', "dustRedstone",
                'U', new ItemStack(this, 1, 0),
                'G', "ingotGold"));
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 5),
                " G ", "RUR", " B ",
                'G', "ingotGold",
                'R', "dustRedstone",
                'U', new ItemStack(this, 1, 0),
                'B', MatterOverdriveItems.hc_battery));
        GameRegistry.addRecipe(new ShapelessOreRecipe(
                new ItemStack(this, 1, 6),
                "gemDilithium", Items.nether_star, new ItemStack(this, 1, 1)));
        GameRegistry.addRecipe(new ShapedOreRecipe(
                new ItemStack(this, 1, 7),
                " R ", "MUM", " R ",
                'R', "dustRedstone",
                'M', MatterOverdriveItems.s_magnet,
                'U', new ItemStack(this, 1, 0)));
        GameRegistry.addRecipe(MatterOverdriveRecipes.createShapedOreRecipe(
                new ItemStack(this, 1, MUFFLER_METADATA),
                " R ", "WUW", " R ",
                'R', "dustRedstone",
                'W', MatterOverdriveRecipes.getWoolOreIngredients(),
                'U', new ItemStack(this, 1, 0)));
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        if (stack != null && stack.getItemDamage() == MUFFLER_METADATA) {
            return getUnlocalizedName() + ".muffler";
        }
        return super.getUnlocalizedName(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs creativeTabs, List list) {
        super.getSubItems(item, creativeTabs, list);
        list.add(new ItemStack(item, 1, MUFFLER_METADATA));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        super.registerIcons(iconRegister);
        mufflerIcon = iconRegister.registerIcon(Reference.MOD_ID + ":upgrade_muffler");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return damage == MUFFLER_METADATA ? mufflerIcon : super.getIconFromDamage(damage);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addDetails(ItemStack stack, EntityPlayer player, List infos) {
        if (stack != null && stack.getItemDamage() == MUFFLER_METADATA) {
            infos.add(EnumChatFormatting.GREEN
                    + MOStringHelper.translateToLocal("upgradetype.Muffler.description"));
            return;
        }
        super.addDetails(stack, player, infos);
    }

    @Override
    public Map<UpgradeTypes, Double> getUpgrades(ItemStack stack) {
        if (stack != null && stack.getItemDamage() == MUFFLER_METADATA) {
            Map<UpgradeTypes, Double> muffler = new HashMap<UpgradeTypes, Double>();
            muffler.put(UpgradeTypes.Muffler, 2.0D);
            return muffler;
        }

        Map<UpgradeTypes, Double> upgrades = new HashMap<UpgradeTypes, Double>(super.getUpgrades(stack));
        if (stack != null) {
            switch (stack.getItemDamage()) {
                case 1:
                case 3:
                    upgrades.put(UpgradeTypes.MatterUsage, 1.25D);
                    break;
                case 4:
                    upgrades.put(UpgradeTypes.MatterUsage, 1.5D);
                    break;
                case 6:
                    upgrades.put(UpgradeTypes.MatterUsage, 2.0D);
                    break;
                default:
                    break;
            }
        }
        return upgrades;
    }

    @Override
    public UpgradeTypes getMainUpgrade(ItemStack stack) {
        if (stack != null && stack.getItemDamage() == MUFFLER_METADATA) {
            return UpgradeTypes.Muffler;
        }
        return super.getMainUpgrade(stack);
    }
}
