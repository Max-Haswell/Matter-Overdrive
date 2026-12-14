package matteroverdrive.items;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.api.quest.IQuest;
import matteroverdrive.api.quest.Quest;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.WeightedRandomQuest;
import matteroverdrive.gui.GuiQuestPreview;
import matteroverdrive.init.MatterOverdriveQuests;
import matteroverdrive.items.includes.MOBaseItem;
import net.minecraft.client.Minecraft;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.WeightedRandom;
import net.minecraft.world.World;

import java.util.List;

public class Contract extends MOBaseItem {
    public Contract(String name) {
        super(name);
    }

    public QuestStack getQuest(ItemStack itemStack) {
        if (itemStack.getTagCompound() != null) {
            QuestStack questStack = QuestStack.loadFromNBT(itemStack.getTagCompound());
            return questStack;
        }
        return null;
    }

    @Override
    public boolean hasDetails(ItemStack stack) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addDetails(ItemStack itemstack, EntityPlayer player, List infos) {
        QuestStack questStack = QuestStack.loadFromNBT(itemstack.getTagCompound());
        if (questStack != null) {
            for (int i = 0; i < questStack.getObjectivesCount(player); i++) {
                infos.add(MatterOverdrive.questFactory.getFormattedQuestObjective(player, questStack, i));
            }
        }
    }

    /**
     * Show a ready-to-inspect example contract for every registered quest in
     * the creative tab, matching the CE item-list behavior without changing
     * the legacy contract-use packet/API.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tabs, List items) {
        if (tabs != null && tabs != MatterOverdrive.tabMatterOverdrive) {
            return;
        }
        if (MatterOverdrive.quests == null || MatterOverdrive.questFactory == null) {
            return;
        }

        for (String questName : MatterOverdrive.quests.getAllQuestName()) {
            IQuest quest = MatterOverdrive.quests.getQuestByName(questName);
            if (quest == null) {
                continue;
            }
            QuestStack questStack = MatterOverdrive.questFactory.generateQuestStack(itemRand, quest);
            if (questStack == null) {
                continue;
            }

            ItemStack stack = new ItemStack(item);
            NBTTagCompound tag = new NBTTagCompound();
            questStack.writeToNBT(tag);
            stack.setTagCompound(tag);
            items.add(stack);
        }
    }

    @Override
    public String getItemStackDisplayName(ItemStack itemStack) {
        QuestStack questStack = getQuest(itemStack);
        if (questStack != null && questStack.getTitle() != null) {
            return questStack.getTitle();
        }
        return super.getItemStackDisplayName(itemStack);
    }

    public ItemStack onItemRightClick(ItemStack itemstack, World world, EntityPlayer entityplayer) {
        if (world.isRemote) {
            openGui(itemstack);
        } else {
            QuestStack questStack = getQuest(itemstack);
            if (questStack == null) {
                Quest quest = ((WeightedRandomQuest) WeightedRandom.getRandomItem(itemRand, MatterOverdriveQuests.contractGeneration)).getQuest();
                questStack = MatterOverdrive.questFactory.generateQuestStack(itemRand, quest);
                NBTTagCompound questTag = new NBTTagCompound();
                questStack.writeToNBT(questTag);
                itemstack.setTagCompound(questTag);
            }
        }
        return itemstack;
    }

    @SideOnly(Side.CLIENT)
    private void openGui(ItemStack stack) {
        QuestStack questStack = getQuest(stack);
        if (questStack != null) {
            Minecraft.getMinecraft().displayGuiScreen(new GuiQuestPreview(getQuest(stack)));
        }
    }
}
