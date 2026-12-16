package matteroverdrive.api.quest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import matteroverdrive.MatterOverdrive;
import net.minecraft.entity.player.EntityPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * Legacy Quest base with additive CE metadata and lookup helpers. Existing 1.7.10
 * constructors, fields, reward semantics, and boolean event API are retained.
 */
public abstract class Quest implements IQuest {
    protected String title;
    protected int xpReward;
    protected List<IQuestReward> questRewards;

    public Quest(String title, int xpReward) {
        this.title = title;
        this.xpReward = xpReward;
        this.questRewards = new ArrayList<>();
    }

    /** CE JSON adapter; missing or non-numeric xp keeps the legacy zero default. */
    public Quest(String title, JsonObject jsonObject) {
        this(title, getXpReward(jsonObject));
    }

    /** Resolves a registered quest through the legacy 1.7.10 registry. */
    public static IQuest getQuestFromName(String name) {
        if (name == null || MatterOverdrive.quests == null) {
            return null;
        }
        return MatterOverdrive.quests.getQuestByName(name);
    }

    @Override
    public String getName() {
        return title;
    }

    public String getTitle(QuestStack questStack) {
        return title;
    }

    public String getTitle(QuestStack questStack, EntityPlayer entityPlayer) {
        return getTitle(questStack);
    }

    public Quest addQuestRewards(IQuestReward... questRewards) {
        for (IQuestReward itemStack : questRewards) {
            this.questRewards.add(itemStack);
        }
        return this;
    }

    /** CE-compatible collection overload; appended rewards preserve list order. */
    public Quest addQuestRewards(List<IQuestReward> rewards) {
        this.questRewards.addAll(rewards);
        return this;
    }

    @Override
    public void setCompleted(QuestStack questStack, EntityPlayer entityPlayer) {
        questStack.completed = true;
    }

    private static int getXpReward(JsonObject jsonObject) {
        if (jsonObject == null || !jsonObject.has("xp")) {
            return 0;
        }
        JsonElement element = jsonObject.get("xp");
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return 0;
        }
        return element.getAsInt();
    }
}
