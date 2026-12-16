package matteroverdrive.items.weapon.module;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.weapon.IWeaponModule;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.items.includes.MOBaseItem;
import matteroverdrive.util.MOStringHelper;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.ShapedOreRecipe;

import java.util.List;

public class WeaponModuleBarrel extends MOBaseItem implements IWeaponModule {
    public static final int DAMAGE_BARREL_ID = 0;
    public static final int FIRE_BARREL_ID = 1;
    public static final int EXPLOSION_BARREL_ID = 2;
    public static final int HEAL_BARREL_ID = 3;
    public static final int DOOMSDAY_BARREL_ID = 4;
    public static final int BLOCK_BARREL_ID = 5;
    public static final String[] names = {"damage", "fire", "explosion", "heal", "doomsday", "block"};
    private IIcon[] icons;

    public WeaponModuleBarrel(String name) {
        super(name);
        setCreativeTab(MatterOverdrive.tabMatterOverdrive_modules);
        this.setHasSubtypes(true);
        this.setMaxDamage(0);
        this.setMaxStackSize(1);
    }

    public void register() {
        super.register();
    }

    /** Register CE barrel recipes after the mod's OreDictionary entries are available. */
    public void registerRecipes() {
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this, 1, DAMAGE_BARREL_ID),
                " G ", "RDR", " T ",
                'T', MatterOverdriveItems.tritanium_plate, 'D', "gemDilithium",
                'R', "dustRedstone", 'G', "blockGlass"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this, 1, FIRE_BARREL_ID),
                " G ", "BFB", " T ",
                'T', MatterOverdriveItems.tritanium_plate, 'F', Items.fire_charge,
                'B', Items.blaze_rod, 'G', "blockGlass"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this, 1, EXPLOSION_BARREL_ID),
                " B ", "BRB", "DTD",
                'T', MatterOverdriveItems.tritanium_plate, 'R', Items.blaze_rod,
                'B', Blocks.tnt, 'D', "gemDiamond"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this, 1, HEAL_BARREL_ID),
                " S ", "SAS", "ETE",
                'T', MatterOverdriveItems.tritanium_plate, 'A', Items.golden_apple,
                'S', Items.sugar, 'E', "gemEmerald"));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this, 1, DOOMSDAY_BARREL_ID),
                " G ", "SRS", "DTD",
                'G', "blockGlass", 'S', Items.nether_star,
                'R', new ItemStack(MatterOverdriveItems.isolinear_circuit, 1, 3),
                'T', MatterOverdriveItems.tritanium_plate, 'D', Items.fire_charge));
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(this, 1, BLOCK_BARREL_ID),
                " S ", "SAS", "ETE",
                'S', Blocks.tnt, 'A', "gemDilithium", 'E', Items.fire_charge,
                'T', MatterOverdriveItems.tritanium_plate));
    }

    @Override
    public boolean hasDetails(ItemStack itemStack) {
        return true;
    }

    @Override
    public void addDetails(ItemStack itemstack, EntityPlayer player, List infos) {
        super.addDetails(itemstack, player, infos);
        int damage = itemstack.getItemDamage();
        switch (damage) {
            case 0:
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_DAMAGE, 1.5f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_AMMO, 0.5f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_EFFECT, 0.5f));
                break;
            case 1:
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_AMMO, 0.5f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_DAMAGE, 0.75f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_FIRE_DAMAGE, 1));
                break;
            case 2:
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_EXPLOSION_DAMAGE, 1));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_AMMO, 0.2));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_EFFECT, 0.5));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_FIRE_RATE, 0.15));
                break;
            case 3:
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_DAMAGE, 0));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_AMMO, 0.5));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_HEAL, 0.1));
                break;
            case DOOMSDAY_BARREL_ID:
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_EXPLOSION_DAMAGE, 3.0f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_AMMO, 0.2f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_EFFECT, 0.3f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_FIRE_RATE, 0.1f));
                break;
            case BLOCK_BARREL_ID:
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_DAMAGE, 0));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_AMMO, 0.5f));
                infos.add(MOStringHelper.weaponStatToInfo(Reference.WS_BLOCK_DAMAGE, 3.0f));
                break;
        }
    }

    @Override
    public int getSlot(ItemStack module) {
        return Reference.MODULE_BARREL;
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
        int damage = module.getItemDamage();
        switch (damage) {
            case 0:
                if (statID == Reference.WS_DAMAGE)
                    return originalStat * 1.5f;
                else if (statID == Reference.WS_AMMO)
                    return originalStat * 0.5f;
                else if (statID == Reference.WS_EFFECT)
                    return originalStat * 0.5f;
                break;
            case 1:
                if (statID == Reference.WS_AMMO)
                    return originalStat * 0.5f;
                if (statID == Reference.WS_DAMAGE)
                    return originalStat * 0.75f;
                if (statID == Reference.WS_FIRE_DAMAGE)
                    return originalStat + 1;
                break;
            case 2:
                if (statID == Reference.WS_EXPLOSION_DAMAGE)
                    return originalStat + 1;
                else if (statID == Reference.WS_AMMO)
                    return originalStat * 0.2f;
                else if (statID == Reference.WS_EFFECT)
                    return originalStat * 0.5f;
                else if (statID == Reference.WS_FIRE_RATE)
                    return originalStat * 0.15f;
                break;
            case 3:
                if (statID == Reference.WS_DAMAGE)
                    return 0;
                else if (statID == Reference.WS_AMMO)
                    return originalStat * 0.5f;
                else if (statID == Reference.WS_HEAL)
                    return originalStat + 0.1f;
                break;
            case DOOMSDAY_BARREL_ID:
                if (statID == Reference.WS_EXPLOSION_DAMAGE)
                    // Legacy explosion strength is additive and is requested with a zero base.
                    return originalStat + 3.0f;
                else if (statID == Reference.WS_AMMO)
                    return originalStat * 0.2f;
                else if (statID == Reference.WS_EFFECT)
                    return originalStat * 0.3f;
                else if (statID == Reference.WS_FIRE_RATE)
                    return originalStat * 0.1f;
                break;
            case BLOCK_BARREL_ID:
                if (statID == Reference.WS_DAMAGE)
                    return 0;
                else if (statID == Reference.WS_AMMO)
                    return originalStat * 0.5f;
                else if (statID == Reference.WS_BLOCK_DAMAGE)
                    return originalStat * 3.0f;
                break;
        }
        return originalStat;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs creativeTabs, List list) {
        for (int i = 0; i < names.length; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons == null ? itemIcon : icons[getSafeMetadata(damage)];
    }

    @Override
    public String getUnlocalizedName(ItemStack itemStack) {
        return this.getUnlocalizedName() + "." + names[getSafeMetadata(itemStack.getItemDamage())];
    }

    private int getSafeMetadata(int damage) {
        return MathHelper.clamp_int(damage, 0, names.length - 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister iconRegister) {
        icons = new IIcon[names.length];

        for (int i = 0; i < names.length; i++) {
            icons[i] = iconRegister.registerIcon(Reference.MOD_ID + ":barrel_" + names[i]);
        }
    }
}
