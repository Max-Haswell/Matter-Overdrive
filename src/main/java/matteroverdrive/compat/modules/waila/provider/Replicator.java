package matteroverdrive.compat.modules.waila.provider;

import matteroverdrive.compat.modules.waila.IWailaBodyProvider;
import matteroverdrive.matter_network.tasks.MatterNetworkTaskReplicatePattern;
import matteroverdrive.tile.TileEntityMachineReplicator;
import matteroverdrive.util.MatterHelper;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;

import java.util.List;

/** Displays the legacy Replicator's matter balance and active pattern task. */
public class Replicator implements IWailaBodyProvider {
    @Override
    public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor,
                                     IWailaConfigHandler config) {
        TileEntity tileEntity = accessor.getTileEntity();
        if (!(tileEntity instanceof TileEntityMachineReplicator)) {
            return currenttip;
        }

        TileEntityMachineReplicator machine = (TileEntityMachineReplicator) tileEntity;
        currenttip.add(EnumChatFormatting.AQUA + String.format("%s / %s %s",
                machine.getMatterStored(), machine.getMatterCapacity(), MatterHelper.MATTER_UNIT));

        MatterNetworkTaskReplicatePattern task = machine.getTaskQueue(0).peek();
        if (task != null && task.getPattern() != null) {
            ItemStack pattern = task.getPattern().toItemStack(false);
            if (pattern != null && pattern.getItem() != null && pattern.stackSize > 0) {
                currenttip.add(EnumChatFormatting.YELLOW + String.format("Replicating %s", pattern.getDisplayName()));
            }
        }
        return currenttip;
    }
}
