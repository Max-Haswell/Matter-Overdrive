package matteroverdrive.handler.quest;

import matteroverdrive.api.quest.IQuest;
import matteroverdrive.api.quest.Quest;

import java.util.HashSet;
import java.util.Set;

/**
 * Adds CE's duplicate-instance guard while retaining the legacy Quests class,
 * registry methods, IDs, and on-disk/network representation.
 */
public class QuestsCE extends Quests {
    private final Set<IQuest> registeredQuestInstances = new HashSet<IQuest>();

    @Override
    public void registerQuest(String name, Quest quest) {
        if (registeredQuestInstances.contains(quest)) {
            throw new RuntimeException(name + " Quest is already registered");
        }
        super.registerQuest(name, quest);
        registeredQuestInstances.add(quest);
    }

    @Override
    public void registerQuestAt(Integer id, String name, IQuest quest) {
        if (registeredQuestInstances.contains(quest)) {
            throw new RuntimeException(name + " Quest is already registered");
        }
        super.registerQuestAt(id, name, quest);
        registeredQuestInstances.add(quest);
    }
}
