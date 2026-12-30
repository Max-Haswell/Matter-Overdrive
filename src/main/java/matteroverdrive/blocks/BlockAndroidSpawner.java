package matteroverdrive.blocks;

import matteroverdrive.blocks.includes.MOBlockMachine;
import matteroverdrive.init.MatterOverdriveIcons;
import matteroverdrive.tile.TileEntityAndroidSpawner;
import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

public class BlockAndroidSpawner extends MOBlockMachine {
    public BlockAndroidSpawner(Material material, String name) {
        super(material, name);
        blockHardness = -1;
        setHasGui(true);
    }

    @Override
    public IIcon getIcon(int side, int metadata) {
        // No dedicated android_spawner texture exists; like other machines
        // without a TESR, fall back to the shared machine base texture
        // instead of the missing "mo:android_spawner" icon.
        return MatterOverdriveIcons.Base;
    }

    @Override
    public TileEntity createNewTileEntity(World p_149915_1_, int p_149915_2_) {
        return new TileEntityAndroidSpawner();
    }
}
