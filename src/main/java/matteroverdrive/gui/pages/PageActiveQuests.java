package matteroverdrive.gui.pages;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.quest.rewards.ItemStackReward;
import matteroverdrive.entity.player.MOExtendedProperties;
import matteroverdrive.gui.GuiAndroidHud;
import matteroverdrive.gui.GuiDataPad;
import matteroverdrive.gui.element.*;
import matteroverdrive.gui.element.list.ListElementQuest;
import matteroverdrive.gui.events.IListHandler;
import matteroverdrive.items.DataPad;
import matteroverdrive.network.packet.server.PacketDataPadCommands;
import matteroverdrive.network.packet.server.PacketQuestActions;
import matteroverdrive.util.MOStringHelper;
import matteroverdrive.util.RenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_BLEND;
import static org.lwjgl.opengl.GL11.glEnable;

public class PageActiveQuests extends ElementBaseGroup implements IListHandler {
    ItemStack dataPadStack;
    MOElementListBox quests;
    ElementTextList questInfo;
    ElementBaseGroup questRewards;
    ElementScrollGroup questInfoGroup;

    public PageActiveQuests(GuiDataPad gui, int posX, int posY, int width, int height, String name, MOExtendedProperties extendedProperties) {
        super(gui, posX, posY, width, height);
        this.setName(name);
        quests = new MOElementListBox(gui, this, posX + 22, posY + 28, width - 44, 74);
        quests.textColor = Reference.COLOR_HOLO.multiplyWithoutAlpha(0.5f).getColor();
        quests.selectedTextColor = Reference.COLOR_HOLO.getColor();
        questInfo = new ElementTextList(gui, 0, 0, width - 15, Reference.COLOR_HOLO.getColor(), true);
        questRewards = new ElementBaseGroup(gui, 8, 8, width - 15, 24);
        questRewards.setName("Quest Rewards");
        questInfoGroup = new ElementScrollGroup(gui, 22, 120, width - 15, 80);
        questInfoGroup.addElement(questInfo);
        questInfoGroup.addElement(questRewards);
        questInfoGroup.setScrollerColor(Reference.COLOR_HOLO.getColor());
        loadQuests(extendedProperties);
    }

    @Override
    public FontRenderer getFontRenderer() {
        return Minecraft.getMinecraft().fontRenderer;
    }

    @Override
    public void init() {
        super.init();
        addElement(quests);
        addElement(questInfoGroup);
    }

    protected void loadQuests(MOExtendedProperties extendedProperties) {
        quests.clear();
        for (QuestStack questStack : extendedProperties.getQuestData().getActiveQuests()) {
            quests.add(new ListElementQuest(extendedProperties.getPlayer(), questStack, quests.getWidth()));
        }
    }

    public void refreshQuests(MOExtendedProperties extendedProperties) {
        loadQuests(extendedProperties);
        loadSelectedQuestInfo();
    }

    @Override
    public void drawForeground(int mouseX, int mouseY) {
        super.drawForeground(mouseX, mouseY);

        glEnable(GL_BLEND);
        RenderUtils.applyColorWithAlpha(Reference.COLOR_HOLO, 0.2f);
        Minecraft.getMinecraft().getTextureManager().bindTexture(GuiAndroidHud.top_element_bg);
        RenderUtils.drawPlane(60, sizeY / 2 - 10, 0, 174, 11);
    }

    @Override
    public void ListSelectionChange(String name, int selected) {
        if (dataPadStack.getTagCompound() == null) {
            dataPadStack.setTagCompound(new NBTTagCompound());
        }

        ((DataPad) dataPadStack.getItem()).setSelectedActiveQuest(dataPadStack, selected);
        questInfoGroup.setScroll(0);
        loadSelectedQuestInfo();
        MatterOverdrive.packetPipeline.sendToServer(new PacketDataPadCommands(dataPadStack));
    }

    private List<String> wrapQuestText(String text, int width) {
        FontRenderer fontRenderer = getFontRenderer();
        boolean unicode = fontRenderer.getUnicodeFlag();
        fontRenderer.setUnicodeFlag(true);
        try {
            return fontRenderer.listFormattedStringToWidth(text, width);
        } finally {
            fontRenderer.setUnicodeFlag(unicode);
        }
    }

    private List<String> wrapQuestObjective(QuestStack questStack, int index, int width) {
        FontRenderer fontRenderer = getFontRenderer();
        boolean unicode = fontRenderer.getUnicodeFlag();
        fontRenderer.setUnicodeFlag(true);
        try {
            return MatterOverdrive.questFactory.getFormattedQuestObjective(Minecraft.getMinecraft().thePlayer, questStack, index, width);
        } finally {
            fontRenderer.setUnicodeFlag(unicode);
        }
    }

    private int getQuestTextWidth() {
        return Math.max(1, Math.min(questInfo.getWidth(), questInfoGroup.getWidth() - 10));
    }

    private int getObjectiveTextWidth(int availableWidth) {
        FontRenderer fontRenderer = getFontRenderer();
        boolean unicode = fontRenderer.getUnicodeFlag();
        fontRenderer.setUnicodeFlag(true);
        int markerWidth;
        try {
            markerWidth = Math.max(10, fontRenderer.getStringWidth(Reference.UNICODE_UNCOMPLETED_OBJECTIVE + " "));
        } finally {
            fontRenderer.setUnicodeFlag(unicode);
        }
        return Math.max(1, availableWidth - markerWidth);
    }

    private void loadSelectedQuestInfo() {
        questInfo.clearLines();
        IMOListBoxElement selectedElement = quests.getSelectedElement();
        if (selectedElement != null) {
            QuestStack selectedQuest = (QuestStack) selectedElement.getValue();
            String info = selectedQuest.getInfo(Minecraft.getMinecraft().thePlayer);
            int textWidth = getQuestTextWidth();
            if (info != null) {
                info = info.replace("/n/", "\n");
                List<String> list = wrapQuestText(info, textWidth);
                for (String s : list) {
                    questInfo.addLine(s);
                }
                questInfo.addLine("");
            }
            for (int i = 0; i < selectedQuest.getObjectivesCount(Minecraft.getMinecraft().thePlayer); i++) {
                List<String> objectiveLines = wrapQuestObjective(selectedQuest, i, getObjectiveTextWidth(textWidth));
                questInfo.addLines(objectiveLines);
            }
            questInfo.addLine("");
            questInfo.addLine(String.format(EnumChatFormatting.GOLD + MOStringHelper.translateToLocal("gui.quest.rewards.summary"), selectedQuest.getXP(Minecraft.getMinecraft().thePlayer)));
            List<IQuestReward> rewards = new ArrayList<>();
            selectedQuest.addRewards(rewards, Minecraft.getMinecraft().thePlayer);
            questRewards.getElements().clear();
            int visibleItemRewardCount = 0;
            for (IQuestReward reward : rewards) {
                if (reward.isVisible(selectedQuest) && reward instanceof ItemStackReward) {
                    ElementItemPreview itemPreview = new ElementItemPreview(gui, visibleItemRewardCount * 20, 1,
                            ((ItemStackReward) reward).getItemStack());
                    itemPreview.setItemSize(1);
                    itemPreview.setRenderOverlay(true);
                    itemPreview.setSize(18, 18);
                    itemPreview.setDrawTooltip(true);
                    itemPreview.setBackground(null);
                    questRewards.addElement(itemPreview);
                    visibleItemRewardCount++;
                }
            }
            questRewards.setSize(questRewards.getWidth(), visibleItemRewardCount > 0 ? 20 : 0);

            if (selectedQuest == null) {
                ((GuiDataPad) gui).completeQuestButton.setEnabled(false);
                ((GuiDataPad) gui).abandonQuestButton.setEnabled(false);
            } else {
                ((GuiDataPad) gui).completeQuestButton.setEnabled(QuestStack.canComplete(Minecraft.getMinecraft().thePlayer, selectedQuest));
                ((GuiDataPad) gui).abandonQuestButton.setEnabled(true);
            }
        } else {
            ((GuiDataPad) gui).completeQuestButton.setEnabled(false);
            ((GuiDataPad) gui).abandonQuestButton.setEnabled(false);
        }
    }

    public void setDataPadStack(ItemStack dataPadStack) {
        this.dataPadStack = dataPadStack;
        if (dataPadStack.getTagCompound() != null) {
            quests.setSelectedIndex(((DataPad) dataPadStack.getItem()).getActiveSelectedQuest(dataPadStack));
            questInfoGroup.setScroll(dataPadStack.getTagCompound().getShort("QuestInfoScroll"));
            loadSelectedQuestInfo();
        }
    }

    public void onGuiClose() {
        if (dataPadStack.hasTagCompound()) {
            dataPadStack.getTagCompound().setShort("QuestInfoScroll", (short) questInfoGroup.getScroll());
        }
        MatterOverdrive.packetPipeline.sendToServer(new PacketDataPadCommands(dataPadStack));
    }

    @Override
    public void handleElementButtonClick(MOElementBase element, String elementName, int mouseButton) {
        super.handleElementButtonClick(element, elementName, mouseButton);
        if (elementName.equalsIgnoreCase("complete_quest")) {
            MatterOverdrive.packetPipeline.sendToServer(new PacketQuestActions(PacketQuestActions.QUEST_ACTION_COMPLETE, quests.getSelectedIndex(), Minecraft.getMinecraft().thePlayer));
        } else if (elementName.equalsIgnoreCase("abandon_quest")) {
            MatterOverdrive.packetPipeline.sendToServer(new PacketQuestActions(PacketQuestActions.QUEST_ACTION_ABONDON, quests.getSelectedIndex(), Minecraft.getMinecraft().thePlayer));
        }
    }
}
