package matteroverdrive.blocks;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import net.minecraft.block.BlockGlass;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;

import java.util.Random;

/** Industrial-strength, light-emitting glass adapted to the 1.7.10 block API. */
public class BlockIndustrialGlass extends BlockGlass {
    public BlockIndustrialGlass(String name) {
        super(Material.glass, false);
        setBlockName(name);
        setBlockTextureName(Reference.MOD_ID + ":glass");
        setCreativeTab(MatterOverdrive.tabMatterOverdrive);
        setHardness(30.0F);
        setResistance(10.0F);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(10.0F / 15.0F);
    }

    public void register() {
        GameRegistry.registerBlock(this, getUnlocalizedName().substring(5));
    }

    @Override
    public int quantityDropped(Random random) {
        return 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister iconRegister) {
        blockIcon = iconRegister.registerIcon(Reference.MOD_ID + ":glass");
    }
}
