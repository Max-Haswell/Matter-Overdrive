package matteroverdrive.data.quest.rewards;

import matteroverdrive.api.quest.QuestStack;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

/** Reuses an immutable reward prototype while giving every player a fresh stack. */
public final class TradeRouteAgreementCopyReward extends ItemStackReward {
    public TradeRouteAgreementCopyReward(ItemStack itemStack) {
        super(itemStack.copy());
    }

    @Override
    public void giveReward(QuestStack questStack, EntityPlayer entityPlayer) {
        ItemStack reward = getItemStack().copy();
        if (!entityPlayer.inventory.addItemStackToInventory(reward)) {
            entityPlayer.worldObj.spawnEntityInWorld(new EntityItem(entityPlayer.worldObj,
                    entityPlayer.posX, entityPlayer.posY + entityPlayer.getEyeHeight(), entityPlayer.posZ, reward));
        }
    }
}
