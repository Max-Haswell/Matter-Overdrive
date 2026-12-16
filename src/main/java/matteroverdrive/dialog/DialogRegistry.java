package matteroverdrive.dialog;

import matteroverdrive.api.dialog.IDialogMessage;
import matteroverdrive.api.dialog.IDialogRegistry;
import matteroverdrive.api.exceptions.MORuntimeException;
import net.minecraft.util.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public class DialogRegistry implements IDialogRegistry {
    int nextMessageID = 0;
    Map<Integer, IDialogMessage> messageMap;
    Map<IDialogMessage, Integer> messageIntegerMap;
    private final Map<ResourceLocation, IDialogMessage> namedDialogMessages;

    public DialogRegistry() {
        messageMap = new HashMap<>();
        messageIntegerMap = new HashMap<>();
        namedDialogMessages = new HashMap<>();
    }

    public IDialogMessage getMessage(int id) {
        return messageMap.get(id);
    }

    public IDialogMessage getMessage(ResourceLocation id) {
        return namedDialogMessages.get(id);
    }

    public int getMessageId(IDialogMessage dialogMessage) {
        Integer id = messageIntegerMap.get(dialogMessage);
        if (id == null)
            return -1;
        else return id;
    }

    public void registerMessage(IDialogMessage message) {
        messageMap.put(nextMessageID, message);
        messageIntegerMap.put(message, nextMessageID);
        nextMessageID++;
    }

    @Override
    public void registerMessage(ResourceLocation name, IDialogMessage message) {
        if (name == null || message == null) {
            throw new MORuntimeException("Dialog name and message must not be null.");
        }
        if (namedDialogMessages.containsKey(name)) {
            throw new MORuntimeException("Dialog message name is already registered: " + name);
        }
        registerMessage(message);
        namedDialogMessages.put(name, message);
    }
}
