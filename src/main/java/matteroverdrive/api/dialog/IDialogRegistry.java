package matteroverdrive.api.dialog;

import net.minecraft.util.ResourceLocation;

/**
 * Used to globally store all message.
 * And get messages by ID. This is useful for reusing messages on different NPCs, questing progression and message lookup by ID.
 */
public interface IDialogRegistry {
    /**
     * Register Message to Matter Megadrive Dialog Registry.
     *
     * @param message The Dialog Message
     */
    void registerMessage(IDialogMessage message);

    /**
     * Register a message under a stable resource identifier when supported.
     * The default adapter keeps legacy registry implementations binary-safe by
     * retaining their numeric registration behavior.
     *
     * @param name resource identifier for the message
     * @param message dialog message to register
     */
    default void registerMessage(ResourceLocation name, IDialogMessage message) {
        registerMessage(message);
    }

    /**
     * Gets a message by an ID.
     *
     * @param uuid The individual ID of the message.
     * @return The message that is assigned to the ID;
     */
    IDialogMessage getMessage(int uuid);

    /**
     * Gets the ID for a given Message
     *
     * @param dialogMessage the message
     * @return the id of the message
     */
    int getMessageId(IDialogMessage dialogMessage);
}
