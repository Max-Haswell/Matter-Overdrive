package matteroverdrive.data.inventory;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.api.IUpgradeable;
import matteroverdrive.api.inventory.IUpgrade;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.client.render.HoloIcon;
import matteroverdrive.machines.MOTileEntityMachine;
import matteroverdrive.proxy.ClientProxy;
import net.minecraft.item.ItemStack;

import java.util.Map;

/** Legacy upgrade slot with support for CE's sound-only Muffler upgrade. */
public class UpgradeSlot extends Slot {
    private final IUpgradeable upgradeable;

    public UpgradeSlot(boolean isMainSlot, IUpgradeable upgradeable) {
        super(isMainSlot);
        this.upgradeable = upgradeable;
    }

    private boolean supportsMuffler() {
        return upgradeable instanceof MOTileEntityMachine
                && ((MOTileEntityMachine) upgradeable).hasSound();
    }

    @Override
    public boolean isValidForSlot(ItemStack item) {
        if (item == null || item.getItem() == null || !(item.getItem() instanceof IUpgrade)) {
            return false;
        }

        IUpgrade upgrade = (IUpgrade) item.getItem();
        UpgradeTypes mainUpgradeType = upgrade.getMainUpgrade(item);
        if (mainUpgradeType != null) {
            if (mainUpgradeType == UpgradeTypes.Muffler) {
                return supportsMuffler();
            }
            return upgradeable.isAffectedByUpgrade(mainUpgradeType);
        }

        Map<UpgradeTypes, Double> upgradeMap = upgrade.getUpgrades(item);
        for (Map.Entry<UpgradeTypes, Double> entry : upgradeMap.entrySet()) {
            if (entry.getKey() == UpgradeTypes.Muffler && supportsMuffler()) {
                return true;
            }
            if (upgradeable.isAffectedByUpgrade(entry.getKey())) {
                return true;
            }
        }
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public HoloIcon getHoloIcon() {
        return ClientProxy.holoIcons.getIcon("upgrade");
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean keepOnDismantle() {
        return true;
    }

    @Override
    public String getUnlocalizedTooltip() {
        return "gui.tooltip.slot.upgrade";
    }
}
