package matteroverdrive.handler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.items.food.AndroidPill;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Prevents Androids from consuming ordinary food; transformation pills remain usable. */
public final class AndroidFoodHandler {
    @SubscribeEvent
    public void onAndroidFoodUse(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR
                && event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        EntityPlayer player = event.entityPlayer;
        if (player == null) {
            return;
        }

        AndroidPlayer androidPlayer = AndroidPlayer.get(player);
        if (androidPlayer == null || !androidPlayer.isAndroid()) {
            return;
        }

        ItemStack heldItem = player.getCurrentEquippedItem();
        if (heldItem != null && heldItem.getItem() instanceof ItemFood
                && !(heldItem.getItem() instanceof AndroidPill)) {
            event.setCanceled(true);
        }
    }
}
