package matteroverdrive.compat.modules.waila.provider;

import matteroverdrive.compat.modules.waila.IWailaBodyProvider;
import matteroverdrive.tile.TileEntityWeaponStation;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

/** Displays the weapon currently being upgraded at a legacy Weapon Station. */
public class WeaponStation implements IWailaBodyProvider {
    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
                                     IWailaConfigHandler config) {
        TileEntity tileEntity = accessor.getTileEntity();
        if (!(tileEntity instanceof TileEntityWeaponStation)) {
            return currenttip;
        }

        TileEntityWeaponStation weaponStation = (TileEntityWeaponStation) tileEntity;
        ItemStack weapon = weaponStation.getStackInSlot(weaponStation.INPUT_SLOT);
        if (weapon != null && weapon.stackSize > 0 && weapon.getItem() != null) {
            currenttip.add(EnumChatFormatting.YELLOW + "Current Weapon: " + EnumChatFormatting.WHITE
                    + weapon.getDisplayName());
        }
        return currenttip;
    }
}
