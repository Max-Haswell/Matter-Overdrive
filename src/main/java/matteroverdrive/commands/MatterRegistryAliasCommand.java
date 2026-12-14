package matteroverdrive.commands;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

import java.util.List;

/** Exposes the CE command name while preserving the mature 1.7.10 implementation. */
public final class MatterRegistryAliasCommand extends CommandBase {
    private final MatterRegistryCommands legacyCommand = new MatterRegistryCommands();

    @Override
    public String getCommandName() {
        return "matterregistry";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/matterregistry <recalculate|blacklist|register> ...";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return legacyCommand.getRequiredPermissionLevel();
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        legacyCommand.processCommand(sender, arguments);
    }

    @SuppressWarnings("rawtypes")
    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        return legacyCommand.addTabCompletionOptions(sender, arguments);
    }

    @Override
    public boolean isUsernameIndex(String[] arguments, int index) {
        return arguments.length >= 4 && arguments[0].equalsIgnoreCase("register") && index == 3;
    }
}
