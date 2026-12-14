package matteroverdrive.data.quest.rewards;

import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class ItemStackReward implements IQuestReward {
    ItemStack itemStack;
    private boolean visible = true;

    public ItemStackReward(Item item, int amount, int damage) {
        this.itemStack = new ItemStack(item, amount, damage);
    }

    public ItemStackReward(Item item, int amount) {
        this(item, amount, 0);
    }

    public ItemStackReward(Item item) {
        this(item, 1, 0);
    }

    public ItemStackReward(Block block, int amount, int damage) {
        this.itemStack = new ItemStack(block, amount, damage);
    }

    public ItemStackReward(Block block, int amount) {
        this(block, amount, 0);
    }

    public ItemStackReward(Block block) {
        this(block, 1, 0);
    }

    public ItemStackReward(ItemStack itemStack) {
        this.itemStack = itemStack;
    }

    @Override
    public void giveReward(QuestStack questStack, EntityPlayer entityPlayer) {
        // Keep the configured reward prototype intact when this quest is completed
        // by several players. If inventory insertion is partial, drop only the
        // remainder left in this fresh stack.
        ItemStack reward = itemStack.copy();
        if (!entityPlayer.inventory.addItemStackToInventory(reward)) {
            entityPlayer.worldObj.spawnEntityInWorld(new EntityItem(entityPlayer.worldObj, entityPlayer.posX,
                    entityPlayer.posY + entityPlayer.getEyeHeight(), entityPlayer.posZ, reward));
        }
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    @Override
    public boolean isVisible(QuestStack questStack) {
        return visible;
    }

    public ItemStackReward setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }
}
