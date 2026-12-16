package matteroverdrive.data.inventory;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.api.matter.IMatterPatternStorage;
import matteroverdrive.client.render.HoloIcon;
import matteroverdrive.proxy.ClientProxy;
import matteroverdrive.tile.TileEntityMachinePatternStorage;
import net.minecraft.item.ItemStack;

public class PatternStorageSlot extends Slot {
    private final TileEntityMachinePatternStorage database;
    private final int storageId;

    public PatternStorageSlot(boolean isMainSlot) {
        this(isMainSlot, null, -1);
    }

    public PatternStorageSlot(boolean isMainSlot, TileEntityMachinePatternStorage database, int storageId) {
        super(isMainSlot);
        this.database = database;
        this.storageId = storageId;
    }

    @Override
    public boolean isValidForSlot(ItemStack item) {
        return item.getItem() instanceof IMatterPatternStorage;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public HoloIcon getHoloIcon() {
        return ClientProxy.holoIcons.getIcon("pattern_storage");
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public String getUnlocalizedTooltip() {
        return "gui.tooltip.slot.pattern_storage";
    }

    /** Notify the owning legacy machine when this drive slot changes. */
    @Override
    public void onSlotChanged() {
        if (database != null) {
            database.onPatternStorageChange(storageId);
        }
    }
}
