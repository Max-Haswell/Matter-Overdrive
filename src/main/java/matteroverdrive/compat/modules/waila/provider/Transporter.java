package matteroverdrive.compat.modules.waila.provider;

import matteroverdrive.api.transport.ITransportList;
import matteroverdrive.api.transport.TransportLocation;
import matteroverdrive.compat.modules.waila.IWailaBodyProvider;
import matteroverdrive.tile.MOTileEntityMachineMatter;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

/** Adds CE's destination, energy, and matter readouts to the legacy Transporter tooltip. */
public class Transporter implements IWailaBodyProvider {
    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
                                     IWailaConfigHandler config) {
        TileEntity tileEntity = accessor.getTileEntity();
        if (!(tileEntity instanceof MOTileEntityMachineMatter) || !(tileEntity instanceof ITransportList)) {
            return currenttip;
        }

        MOTileEntityMachineMatter transporter = (MOTileEntityMachineMatter) tileEntity;
        TransportLocation location = getSelectedLocation(tileEntity);
        if (location != null) {
            String locationName = location.name == null || location.name.isEmpty() ? "Unknown" : location.name;
            currenttip.add(String.format("%sSelected Location: %s%s", EnumChatFormatting.YELLOW,
                    EnumChatFormatting.WHITE, locationName));
            currenttip.add(String.format("%sDestination is: %s X:%d Y:%d Z:%d", EnumChatFormatting.YELLOW,
                    EnumChatFormatting.WHITE, location.x, location.y, location.z));
        }
        currenttip.add(String.format("%sEnergy available: %s %d", EnumChatFormatting.YELLOW,
                EnumChatFormatting.WHITE, transporter.getEnergyStorage().getEnergyStored()));
        currenttip.add(String.format("%sMatter available: %s %d", EnumChatFormatting.YELLOW,
                EnumChatFormatting.WHITE, transporter.getMatterStored()));
        return currenttip;
    }

    private TransportLocation getSelectedLocation(TileEntity tileEntity) {
        try {
            Object location = tileEntity.getClass().getMethod("getSelectedLocation").invoke(tileEntity);
            return location instanceof TransportLocation ? (TransportLocation) location : null;
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // The transporter class also implements optional ComputerCraft and OpenComputers APIs.
            return null;
        }
    }
}
