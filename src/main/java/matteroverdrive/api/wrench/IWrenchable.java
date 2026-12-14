package matteroverdrive.api.wrench;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/**
 * Optional legacy 1.7.10 callback for blocks with wrench-specific behavior.
 * Returning {@code true} consumes the wrench interaction; {@code false} leaves
 * the click unhandled so ordinary block activation can continue.
 */
public interface IWrenchable {
    boolean onWrenchHit(ItemStack stack, EntityPlayer player, World world,
                        int x, int y, int z, int side,
                        float hitX, float hitY, float hitZ);
}
