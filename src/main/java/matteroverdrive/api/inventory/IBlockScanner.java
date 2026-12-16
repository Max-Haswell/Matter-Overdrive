package matteroverdrive.api.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;

public interface IBlockScanner {
    MovingObjectPosition getScanningPos(ItemStack itemStack, EntityPlayer player);

    boolean destroysBlocks(ItemStack itemStack);

    /**
     * Optional client overlay capability. A default keeps existing third-party
     * scanner implementations binary-compatible and disabled unless opted in.
     */
    default boolean showsGravitationalWaves(ItemStack itemStack) {
        return false;
    }
}
