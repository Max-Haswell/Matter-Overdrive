package matteroverdrive.data.quest;

import com.google.gson.JsonObject;
import cpw.mods.fml.common.Loader;
import matteroverdrive.Reference;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Legacy item descriptor with the CE quest JSON and match options preserved. */
public class QuestItem {
    ItemStack itemStack;
    int itemAmount;
    int itemDamage;
    String name;
    String mod;
    NBTTagCompound nbtTagCompound;
    private boolean ignoreDamage;
    private boolean ignoreNBT;
    private boolean matchAnyNbt;

    public QuestItem(ItemStack itemStack) {
        this.itemStack = itemStack;
        this.itemAmount = itemStack == null ? 1 : itemStack.stackSize;
        this.itemDamage = itemStack == null ? 0 : itemStack.getItemDamage();
        this.matchAnyNbt = false;
    }

    /** CE data format: id, count, damage, mod, nbt, ignore_damage, and ignore_nbt. */
    public QuestItem(JsonObject object) {
        this.name = stringValue(object, "id", null);
        this.mod = stringValue(object, "mod", null);
        this.itemAmount = intValue(object, "count", 1);
        this.itemDamage = intValue(object, "damage", 0);
        this.nbtTagCompound = QuestNbtParser.readCompound(object.get("nbt"));
        this.ignoreDamage = booleanValue(object, "ignore_damage", false);
        this.ignoreNBT = booleanValue(object, "ignore_nbt", false);
        this.matchAnyNbt = nbtTagCompound == null;
    }

    public QuestItem(String name, String mod) {
        this(name, mod, 1, 0, null);
    }

    public QuestItem(String name, String mod, int itemAmount) {
        this(name, mod, itemAmount, 0, null);
    }

    public QuestItem(String name, String mod, int itemAmount, int itemDamage) {
        this(name, mod, itemAmount, itemDamage, null);
    }

    public QuestItem(String name, String mod, int itemAmount, int itemDamage, NBTTagCompound tagCompound) {
        this.name = name;
        this.mod = mod;
        this.itemAmount = itemAmount;
        this.itemDamage = itemDamage;
        this.nbtTagCompound = tagCompound;
        this.matchAnyNbt = tagCompound == null;
    }

    public boolean isModded() {
        return mod != null && !mod.isEmpty();
    }

    public boolean isModPresent() {
        if (!isModded()) {
            return true;
        }
        String modId = "matteroverdrive".equalsIgnoreCase(mod) ? Reference.MOD_ID : mod;
        return Loader.isModLoaded(modId);
    }

    public boolean canItemExist() {
        return isModPresent() && getItemStack() != null;
    }

    public ItemStack getItemStack() {
        if (itemStack != null) {
            return itemStack;
        }
        if (name == null || (isModded() && !isModPresent())) {
            return null;
        }
        Item item = (Item) Item.itemRegistry.getObject(normalizeRegistryName(name));
        if (item == null) {
            return null;
        }
        ItemStack stack = new ItemStack(item, itemAmount > 0 ? itemAmount : 1, itemDamage);
        if (nbtTagCompound != null) {
            stack.setTagCompound((NBTTagCompound) nbtTagCompound.copy());
        }
        return stack;
    }

    /** Match behavior follows CE's ignore_damage and ignore_nbt switches. */
    public boolean matches(ItemStack candidate) {
        if (candidate == null) {
            return false;
        }
        ItemStack expected = getItemStack();
        if (expected == null || expected.getItem() != candidate.getItem()) {
            return false;
        }
        if (!ignoreDamage && expected.getItemDamage() != candidate.getItemDamage()) {
            return false;
        }
        if (ignoreNBT) {
            return true;
        }
        if (matchAnyNbt && itemStack == null) {
            return true;
        }
        return ItemStack.areItemStackTagsEqual(expected, candidate);
    }

    public static QuestItem fromItemStack(ItemStack itemStack) {
        return new QuestItem(itemStack);
    }

    private static String normalizeRegistryName(String name) {
        if (name.startsWith("matteroverdrive:")) {
            return Reference.MOD_ID + name.substring("matteroverdrive".length());
        }
        return name;
    }

    private static String stringValue(JsonObject object, String key, String defaultValue) {
        return object != null && object.has(key) && !object.get(key).isJsonNull()
                ? object.get(key).getAsString() : defaultValue;
    }

    private static int intValue(JsonObject object, String key, int defaultValue) {
        try {
            return object != null && object.has(key) && !object.get(key).isJsonNull()
                    ? object.get(key).getAsInt() : defaultValue;
        } catch (RuntimeException ignored) {
            return defaultValue;
        }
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
