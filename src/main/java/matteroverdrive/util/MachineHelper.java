package matteroverdrive.util;

import cpw.mods.fml.common.network.internal.FMLNetworkHandler;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.machines.MOTileEntityMachine;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChatStyle;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;

public class MachineHelper {
    public static boolean canOpenMachine(World world, int x, int y, int z, EntityPlayer player, boolean hasGui, String errorMessage) {
        if (world.isRemote) {
            return true;
        } else if (hasGui) {
            TileEntity tileEntity = world.getTileEntity(x, y, z);
            if (tileEntity instanceof MOTileEntityMachine) {
                MOTileEntityMachine machine = (MOTileEntityMachine) tileEntity;
                if (machine.isUseableByPlayer(player)) {
                    FMLNetworkHandler.openGui(player, MatterOverdrive.instance, -1, world, x, y, z);
                    return true;
                }

                IChatComponent detail;
                if ("alert.not_android".equals(errorMessage)) {
                    // Let the client resolve this translation using the player's selected language.
                    detail = new ChatComponentTranslation(errorMessage);
                } else {
                    detail = new ChatComponentText(MOStringHelper.translateToLocal(errorMessage)
                            .replace("$0", machine.getInventoryName()));
                }
                player.addChatMessage(createPrefixedMessage(detail));
            }
        }

        return false;
    }

    public static boolean canRemoveMachine(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        TileEntity tileEntity = world.getTileEntity(x, y, z);
        if (tileEntity != null && tileEntity instanceof MOTileEntityMachine) {
            MOTileEntityMachine machine = (MOTileEntityMachine) tileEntity;
            if (!player.capabilities.isCreativeMode && machine.hasOwner()
                    && !machine.getOwner().equals(player.getGameProfile().getId())) {
                IChatComponent detail = new ChatComponentText(MOStringHelper.translateToLocal("alert.no_rights.break")
                        .replace("$0", machine.getInventoryName()));
                player.addChatMessage(createPrefixedMessage(detail));
                return false;
            }
        }
        return true;
    }

    private static ChatComponentText createPrefixedMessage(IChatComponent detail) {
        ChatComponentText message = new ChatComponentText(EnumChatFormatting.GOLD + "["
                + Reference.MOD_DISPLAY_NAME + "] " + EnumChatFormatting.RED);
        message.appendSibling(detail);
        message.setChatStyle(new ChatStyle().setColor(EnumChatFormatting.RED));
        return message;
    }
}
