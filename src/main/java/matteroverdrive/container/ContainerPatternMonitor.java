package matteroverdrive.container;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.api.matter.IMatterDatabase;
import matteroverdrive.data.BlockPos;
import matteroverdrive.data.ItemPattern;
import matteroverdrive.network.packet.client.PacketPatternMonitorSync;
import matteroverdrive.network.packet.client.PacketSyncTaskQueue;
import matteroverdrive.tile.TileEntityMachinePatternMonitor;
import matteroverdrive.util.MOContainerHelper;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ICrafting;
import net.minecraft.tileentity.TileEntity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ContainerPatternMonitor extends ContainerMachine<TileEntityMachinePatternMonitor> {
    private static final int PATTERN_SYNC_INTERVAL = 10;

    private List<String> lastPatternSignature;
    private long lastPatternSyncTick;

    public ContainerPatternMonitor(InventoryPlayer inventory, TileEntityMachinePatternMonitor machine) {
        super(inventory, machine);
    }

    @Override
    public void init(InventoryPlayer inventory) {
        addAllSlotsFromInventory(machine.getInventoryContainer());
        MOContainerHelper.AddPlayerSlots(inventory, this, 45, 89, false, true);
    }

    @Override
    public void addCraftingToCrafters(ICrafting icrafting) {
        super.addCraftingToCrafters(icrafting);
        if (icrafting instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) icrafting;
            MatterOverdrive.packetPipeline.sendTo(new PacketSyncTaskQueue(machine, 0), player);
            sendPatternSnapshot(player);
            lastPatternSignature = getPatternSignature();
            if (machine.getWorldObj() != null) {
                lastPatternSyncTick = machine.getWorldObj().getTotalWorldTime();
            }
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();

        if (machine == null || machine.getWorldObj() == null || machine.getWorldObj().isRemote) {
            return;
        }

        long worldTime = machine.getWorldObj().getTotalWorldTime();
        if (worldTime - lastPatternSyncTick < PATTERN_SYNC_INTERVAL) {
            return;
        }
        lastPatternSyncTick = worldTime;

        List<String> currentSignature = getPatternSignature();
        if (currentSignature.equals(lastPatternSignature)) {
            return;
        }

        lastPatternSignature = currentSignature;
        for (Object crafter : crafters) {
            if (crafter instanceof EntityPlayerMP) {
                sendPatternSnapshot((EntityPlayerMP) crafter);
            }
        }
    }

    private void sendPatternSnapshot(EntityPlayerMP player) {
        MatterOverdrive.packetPipeline.sendTo(new PacketPatternMonitorSync(machine), player);
    }

    private List<String> getPatternSignature() {
        List<String> signature = new ArrayList<String>();
        if (machine == null || machine.getWorldObj() == null) {
            return signature;
        }

        for (BlockPos position : machine.getDatabases()) {
            TileEntity tile = position.getTileEntity(machine.getWorldObj());
            if (!(tile instanceof IMatterDatabase)) {
                continue;
            }

            List<ItemPattern> patterns = ((IMatterDatabase) tile).getPatterns();
            if (patterns == null) {
                continue;
            }
            for (ItemPattern pattern : patterns) {
                if (pattern == null) {
                    continue;
                }
                signature.add(pattern.getItemID() + ":" + pattern.getDamage() + ":"
                        + pattern.getProgress() + ":" + pattern.getCount());
            }
        }

        Collections.sort(signature);
        return signature;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int slot, int newValue) {
        super.updateProgressBar(slot, newValue);
    }
}
