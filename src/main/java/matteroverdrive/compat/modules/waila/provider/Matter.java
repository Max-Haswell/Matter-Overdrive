package matteroverdrive.compat.modules.waila.provider;

import matteroverdrive.compat.modules.waila.IWailaBodyProvider;
import matteroverdrive.tile.MOTileEntityMachineMatter;
import matteroverdrive.util.MatterHelper;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

/** Displays stored matter for legacy machines that expose the MO matter base class. */
public class Matter implements IWailaBodyProvider {
    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
                                     IWailaConfigHandler config) {
        TileEntity tileEntity = accessor.getTileEntity();
        if (tileEntity instanceof MOTileEntityMachineMatter) {
            MOTileEntityMachineMatter machine = (MOTileEntityMachineMatter) tileEntity;
            currenttip.add(EnumChatFormatting.AQUA + String.format("%s / %s %s",
                    machine.getMatterStored(), machine.getMatterCapacity(), MatterHelper.MATTER_UNIT));
        }
        return currenttip;
    }
}
