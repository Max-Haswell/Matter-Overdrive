package matteroverdrive.items;

import matteroverdrive.api.network.IMatterNetworkConnection;
import matteroverdrive.api.network.IMatterNetworkFilter;
import matteroverdrive.client.data.Color;
import matteroverdrive.data.BlockPos;
import matteroverdrive.util.MatterNetworkFilterHelper;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

import java.util.List;

/**
 * Legacy item adapter for the CE compact Matter Network destination filter.
 */
public class NetworkFlashDrive extends FlashDrive implements IMatterNetworkFilter {

    public NetworkFlashDrive(String name, Color color) {
        super(name, color);
        setMaxStackSize(1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addDetails(ItemStack itemstack, EntityPlayer player, List infos) {
        super.addDetails(itemstack, player, infos);
        if (itemstack.hasTagCompound()) {
            for (BlockPos pos : MatterNetworkFilterHelper.getPositions(itemstack.getTagCompound())) {
                Block block = pos.getBlock(player.worldObj);
                String name = block != null && block != Blocks.air ? block.getLocalizedName() : "Unknown";
                infos.add(String.format("[%s,%s,%s] %s", pos.x, pos.y, pos.z, name));
            }
        }
    }

    @Override
    public boolean onItemUse(ItemStack itemStack, EntityPlayer entityPlayer, World world,
                             int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ) {
        TileEntity tileEntity = world.getTileEntity(x, y, z);
        if (!(tileEntity instanceof IMatterNetworkConnection)) {
            return false;
        }

        BlockPos connectionPosition = ((IMatterNetworkConnection) tileEntity).getPosition();
        List<BlockPos> positions = MatterNetworkFilterHelper.getPositions(itemStack.getTagCompound());
        for (int i = 0; i < positions.size(); i++) {
            if (MatterNetworkFilterHelper.sameCoordinates(positions.get(i), connectionPosition)) {
                positions.remove(i);
                if (!itemStack.hasTagCompound()) {
                    itemStack.setTagCompound(new NBTTagCompound());
                }
                MatterNetworkFilterHelper.writePositions(itemStack.getTagCompound(), positions);
                return true;
            }
        }

        positions.add(new BlockPos(connectionPosition.x, connectionPosition.y, connectionPosition.z));
        if (!itemStack.hasTagCompound()) {
            itemStack.setTagCompound(new NBTTagCompound());
        }
        MatterNetworkFilterHelper.writePositions(itemStack.getTagCompound(), positions);
        return true;
    }

    @Override
    public NBTTagCompound getFilter(ItemStack stack) {
        return stack != null ? stack.getTagCompound() : null;
    }
}
