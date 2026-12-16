package matteroverdrive.compat.modules.waila.provider;

import matteroverdrive.compat.modules.waila.IWailaBodyProvider;
import matteroverdrive.tile.TileEntityMachineStarMap;
import matteroverdrive.util.MOStringHelper;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

/** Displays the selected Star Map level without trusting potentially stale NBT. */
public class StarMap implements IWailaBodyProvider {
    private static final String[] LEVELS = {
            "gui.tooltip.page.galaxy",
            "gui.tooltip.page.quadrant",
            "gui.tooltip.page.star",
            "gui.tooltip.page.planet",
            "gui.tooltip.page.planet_stats"
    };

    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
                                     IWailaConfigHandler config) {
        TileEntity tileEntity = accessor.getTileEntity();
        if (!(tileEntity instanceof TileEntityMachineStarMap)) {
            return currenttip;
        }

        int zoomLevel = ((TileEntityMachineStarMap) tileEntity).getZoomLevel();
        String mode = zoomLevel >= 0 && zoomLevel < LEVELS.length
                ? MOStringHelper.translateToLocal(LEVELS[zoomLevel])
                : MOStringHelper.translateToLocal("gui.tooltip.page.unknown");
        currenttip.add(String.format("%s%s: %s%s (%d)", EnumChatFormatting.YELLOW,
                MOStringHelper.translateToLocal("gui.tooltip.starmap.current_mode"),
                EnumChatFormatting.WHITE, mode, zoomLevel));
        return currenttip;
    }
}
