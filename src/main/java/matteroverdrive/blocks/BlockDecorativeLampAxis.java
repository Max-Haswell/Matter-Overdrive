package matteroverdrive.blocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.List;

/**
 * Legacy renderer adapter for the CE Tritanium Lamp's two visible axis states.
 *
 * <p>The six legacy face textures are retained. Metadata 0 is the default
 * Y/Z-facing model; metadata 1 turns the front/back stripe onto the X axis.
 * The base 1.7.10 block had no rotated variants, so its ordinary item/drop
 * metadata remains 0 and the extra state is created only by side placement or
 * the legacy wrench callback.</p>
 */
public class BlockDecorativeLampAxis extends BlockDecorative {
    public BlockDecorativeLampAxis(Material material, String name, float hardness,
                                   int harvestLevel, float resistance, int mapColor,
                                   String[] iconNames) {
        super(material, name, hardness, harvestLevel, resistance, mapColor, iconNames);
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ, int metadata) {
        if (metadata == 0 && (side == 4 || side == 5)) {
            return 1;
        }
        return metadata;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z,
                                EntityLivingBase placer, ItemStack stack) {
        int metadata = world.getBlockMetadata(x, y, z);
        if (stack != null && stack.getItemDamage() != 0) {
            metadata = stack.getItemDamage();
        }
        if (world.getBlockMetadata(x, y, z) != metadata) {
            world.setBlockMetadataWithNotify(x, y, z, metadata, 2);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs creativeTabs, List list) {
        list.add(new ItemStack(item, 1, 0));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int metadata) {
        if (metadata == 1) {
            switch (side) {
                case 2:
                    return icons[4];
                case 3:
                    return icons[5];
                case 4:
                    return icons[2];
                case 5:
                    return icons[3];
                default:
                    return super.getIcon(side, 0);
            }
        }
        return super.getIcon(side, metadata);
    }

    @Override
    public boolean rotateBlock(World world, int x, int y, int z, ForgeDirection side) {
        int metadata = world.getBlockMetadata(x, y, z);
        if (metadata != 0 && metadata != 1) {
            return false;
        }
        world.setBlockMetadataWithNotify(x, y, z, metadata == 0 ? 1 : 0, 3);
        return true;
    }
}
