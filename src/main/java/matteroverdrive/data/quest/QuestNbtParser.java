package matteroverdrive.data.quest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagString;

import java.math.BigDecimal;

/** Converts the JSON NBT shape used by CE quest data into 1.7.10 NBT tags. */
public final class QuestNbtParser {
    private QuestNbtParser() {
    }

    public static NBTTagCompound readCompound(JsonElement element) {
        NBTBase tag = readTag(element);
        return tag instanceof NBTTagCompound ? (NBTTagCompound) tag : null;
    }

    private static NBTBase readTag(JsonElement element) {
        if (element == null || element.isJsonNull()) {
            return null;
        }
        if (element.isJsonObject()) {
            NBTTagCompound compound = new NBTTagCompound();
            JsonObject object = element.getAsJsonObject();
            for (java.util.Map.Entry<String, JsonElement> entry : object.entrySet()) {
                NBTBase child = readTag(entry.getValue());
                if (child != null) {
                    compound.setTag(entry.getKey(), child);
                }
            }
            return compound;
        }
        if (element.isJsonArray()) {
            NBTTagList list = new NBTTagList();
            JsonArray array = element.getAsJsonArray();
            for (JsonElement childElement : array) {
                NBTBase child = readTag(childElement);
                if (child != null) {
                    list.appendTag(child);
                }
            }
            return list;
        }
        if (!element.isJsonPrimitive()) {
            return null;
        }

        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (primitive.isBoolean()) {
            return new NBTTagByte((byte) (primitive.getAsBoolean() ? 1 : 0));
        }
        if (primitive.isNumber()) {
            BigDecimal number;
            try {
                number = primitive.getAsBigDecimal().stripTrailingZeros();
            } catch (NumberFormatException ignored) {
                return null;
            }
            if (number.scale() > 0) {
                return new NBTTagDouble(number.doubleValue());
            }
            try {
                long value = number.longValueExact();
                if (value >= Integer.MIN_VALUE && value <= Integer.MAX_VALUE) {
                    return new NBTTagInt((int) value);
                }
                return new NBTTagLong(value);
            } catch (ArithmeticException ignored) {
                return new NBTTagDouble(number.doubleValue());
            }
        }
        return new NBTTagString(primitive.getAsString());
    }
}
