package matteroverdrive.data.quest.logic;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.QuestItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Legacy superclass used by the base JAR's craft/collect objectives. It keeps
 * the 1.7.10 API while sharing CE item selection and matching behavior.
 */
public abstract class QuestLogicRandomItem extends AbstractQuestLogic {
    QuestItem[] items;
    boolean randomItem;
    boolean anyItem;

    protected void init(QuestItem[] questItems) {
        this.items = questItems == null ? new QuestItem[0] : questItems.clone();
        this.randomItem = true;
    }

    /** Loads the CE item-target fields without requiring the 1.12 quest API. */
    @Override
    public void loadFromJson(JsonObject object) {
        super.loadFromJson(object);
        if (object != null && object.has("items") && object.get("items").isJsonArray()) {
            JsonArray itemArray = object.getAsJsonArray("items");
            items = new QuestItem[itemArray.size()];
            for (int i = 0; i < itemArray.size(); i++) {
                JsonElement element = itemArray.get(i);
                items[i] = element != null && element.isJsonObject()
                        ? new QuestItem(element.getAsJsonObject()) : null;
            }
        }
        randomItem = booleanValue(object, "random", false);
        anyItem = booleanValue(object, "any", false);
    }

    protected void initItemType(Random random, QuestStack questStack) {
        if (items == null || items.length == 0 || anyItem) {
            return;
        }
        List<Integer> availableItems = new ArrayList<Integer>();
        for (int i = 0; i < items.length; i++) {
            QuestItem item = items[i];
            if (item != null && item.canItemExist()) {
                availableItems.add(i);
            }
        }
        if (availableItems.isEmpty()) {
            return;
        }
        int selectedItem = randomItem
                ? availableItems.get(random.nextInt(availableItems.size()))
                : availableItems.get(0);
        setItemType(questStack, selectedItem);
    }

    @Override
    public boolean canAccept(QuestStack questStack, EntityPlayer entityPlayer) {
        if (items == null || items.length == 0) {
            return false;
        }
        for (QuestItem item : items) {
            if (item != null && item.canItemExist()) {
                return true;
            }
        }
        return false;
    }

    /** Matches the selected target, or any configured target when CE "any" is enabled. */
    public boolean matches(QuestStack questStack, ItemStack itemStack) {
        if (itemStack == null || items == null) {
            return false;
        }
        if (anyItem) {
            for (QuestItem item : items) {
                if (item != null && item.matches(itemStack)) {
                    return true;
                }
            }
            return false;
        }
        QuestItem item = getSelectedItem(questStack);
        return item != null && item.matches(itemStack);
    }

    public String getItemName(QuestStack questStack) {
        if (anyItem) {
            StringBuilder names = new StringBuilder();
            if (items != null) {
                for (QuestItem item : items) {
                    if (names.length() > 0) {
                        names.append(", ");
                    }
                    ItemStack stack = item == null ? null : item.getItemStack();
                    names.append(stack == null ? "Unknown Item" : stack.getDisplayName());
                }
            }
            return names.length() == 0 ? "Unknown Item" : names.toString();
        }
        ItemStack stack = getItem(questStack);
        return stack == null ? "Unknown Item" : stack.getDisplayName();
    }

    public ItemStack getItem(QuestStack questStack) {
        QuestItem item = getSelectedItem(questStack);
        return item == null ? null : item.getItemStack();
    }

    protected QuestItem getSelectedItem(QuestStack questStack) {
        if (items == null || items.length == 0) {
            return null;
        }
        int itemType = getItemType(questStack);
        if (itemType < 0 || itemType >= items.length) {
            return null;
        }
        return items[itemType];
    }

    public int getItemType(QuestStack questStack) {
        if (hasTag(questStack)) {
            int itemType = getTag(questStack).getByte("ItemType");
            return itemType < 0 ? itemType + 256 : itemType;
        }
        return 0;
    }

    public void setItemType(QuestStack questStack, int itemType) {
        initTag(questStack);
        getTag(questStack).setByte("ItemType", (byte) itemType);
    }

    public QuestLogicRandomItem setRandomItem(boolean randomItem) {
        this.randomItem = randomItem;
        return this;
    }

    public QuestLogicRandomItem setAnyItem(boolean anyItem) {
        this.anyItem = anyItem;
        return this;
    }

    private static boolean booleanValue(JsonObject object, String key, boolean defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsBoolean() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
    }
}
