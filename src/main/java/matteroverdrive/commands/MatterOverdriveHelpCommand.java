package matteroverdrive.commands;

import matteroverdrive.Reference;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

/** General command index following the CE's /matteroverdrive help command. */
public final class MatterOverdriveHelpCommand extends CommandBase {
    @Override
    public String getCommandName() {
        return "matteroverdrive";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/matteroverdrive";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        sender.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "["
                + Reference.MOD_DISPLAY_NAME + "] " + EnumChatFormatting.RESET + "Commands"));
        sender.addChatMessage(new ChatComponentText("/android - Android management"));
        sender.addChatMessage(new ChatComponentText("/matterregistry and /matter_registry - Matter registry"));
        sender.addChatMessage(new ChatComponentText("/quest - Quest management"));
        sender.addChatMessage(new ChatComponentText("/mo_gen - World generation"));
        sender.addChatMessage(new ChatComponentText("/world_image_gen - World image import/export"));
    }
}
