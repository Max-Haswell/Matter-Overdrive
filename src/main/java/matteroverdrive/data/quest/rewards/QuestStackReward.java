package matteroverdrive.data.quest.rewards;

import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.entity.player.MOExtendedProperties;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;

public class QuestStackReward implements IQuestReward {
    QuestStack questStack;
    String[] copyNBT;
    private boolean visible = true;

    public QuestStackReward(QuestStack questStack) {
        this.questStack = questStack;
    }

    public QuestStackReward setCopyNBT(String... copyNBT) {
        this.copyNBT = copyNBT;
        return this;
    }

    public QuestStackReward setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }

    @Override
    public boolean isVisible(QuestStack questStack) {
        return visible;
    }

    private static void copyPositionTags(NBTTagCompound source, NBTTagCompound target) {
        for (String key : new String[]{"Pos", "pos"}) {
            NBTBase position = source.getTag(key);
            if (position != null) {
                target.setTag(key, position.copy());
            }
        }
    }

    @Override
    public void giveReward(QuestStack completedQuest, EntityPlayer entityPlayer) {
        if (this.questStack != null && this.questStack.canAccept(entityPlayer, this.questStack)) {
            MOExtendedProperties extendedProperties = MOExtendedProperties.get(entityPlayer);
            if (extendedProperties != null) {
                QuestStack questStack = this.questStack.copy();
                questStack.getQuest().initQuestStack(entityPlayer.getRNG(), questStack);
                if (copyNBT != null && copyNBT.length > 0 && completedQuest.getTagCompound() != null) {
                    if (questStack.getTagCompound() == null) {
                        questStack.setTagCompound(new NBTTagCompound());
                    }

                    for (String key : copyNBT) {
                        if ("Pos".equals(key) || "pos".equals(key)) {
                            // Position keys are aliases across the 1.7.10 and CE
                            // formats. Copy whichever encodings exist under their
                            // original keys so packed longs are never mislabeled as
                            // legacy int arrays (and old saves remain unchanged).
                            copyPositionTags(completedQuest.getTagCompound(), questStack.getTagCompound());
                            continue;
                        }

                        NBTBase nbtBase = completedQuest.getTagCompound().getTag(key);
                        if (nbtBase != null) {
                            questStack.getTagCompound().setTag(key, nbtBase.copy());
                        }
                    }
                }
                extendedProperties.addQuest(questStack);
            }
        }
    }
}
