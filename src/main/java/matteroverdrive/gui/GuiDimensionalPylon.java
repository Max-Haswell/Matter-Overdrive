package matteroverdrive.gui;

import matteroverdrive.Reference;
import matteroverdrive.container.ContainerFactory;
import matteroverdrive.machines.dimensional_pylon.TileEntityMachineDimensionalPylon;
import matteroverdrive.util.MOEnergyHelper;
import matteroverdrive.util.MOStringHelper;
import matteroverdrive.util.MatterHelper;
import net.minecraft.entity.player.InventoryPlayer;

import java.text.DecimalFormat;

/** Legacy GUI adaptation showing the pylon's CE efficiency and generation stats. */
public class GuiDimensionalPylon extends MOGuiMachine<TileEntityMachineDimensionalPylon> {
    private final DecimalFormat percentFormat = new DecimalFormat("0.0");
    private final DecimalFormat compactFormat = new DecimalFormat("0.#");

    public GuiDimensionalPylon(InventoryPlayer inventoryPlayer, TileEntityMachineDimensionalPylon machine) {
        super(ContainerFactory.createMachineContainer(machine, inventoryPlayer), machine);
        name = "dimensional_pylon";
    }

    @Override
    public void initGui() {
        super.initGui();
        AddMainPlayerSlots(this.inventorySlots, pages.get(0));
        AddHotbarPlayerSlots(this.inventorySlots, pages.get(0));
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        super.drawGuiContainerForegroundLayer(mouseX, mouseY);
        if (pages.isEmpty() || !pages.get(0).isVisible()) {
            return;
        }

        int labelColor = Reference.COLOR_GUI_DARKER.getColor();
        int matterColor = Reference.COLOR_MATTER.getColor();
        int energyColor = Reference.COLOR_HOLO_RED.getColor();
        int x = 91;
        int y = 39;

        drawLine("gui.dimensional_pylon.efficiency",
                percentFormat.format(machine.getDimensionalValue() * 100.0F) + "%", x, y, labelColor);
        drawLine("gui.dimensional_pylon.power", "+" + machine.getEnergyGenPerTick()
                + MOEnergyHelper.ENERGY_UNIT + "/t", x, y + 14, energyColor);
        drawLine("gui.dimensional_pylon.matter", "-" + machine.getMatterDrainPerSec()
                + MatterHelper.MATTER_UNIT + "/t", x, y + 28, matterColor);
        drawLine("gui.dimensional_pylon.charge", machine.getCharge() + "/"
                + TileEntityMachineDimensionalPylon.MAX_CHARGE, x, y + 42, matterColor);
        drawLine("gui.dimensional_pylon.energy_stored", formatCompact(machine.getEnergyStorage().getEnergyStored())
                + "/" + formatCompact(machine.getEnergyStorage().getMaxEnergyStored()), x, y + 56, energyColor);
        drawLine("gui.dimensional_pylon.matter_stored", formatCompact(machine.getMatterStored())
                + "/" + formatCompact(machine.getMatterCapacity()), x, y + 70, matterColor);
    }

    private String formatCompact(int value) {
        if (value >= 1000000) {
            return compactFormat.format(value / 1000000.0D) + "M";
        }
        if (value >= 1000) {
            return compactFormat.format(value / 1000.0D) + "k";
        }
        return Integer.toString(value);
    }

    private void drawLine(String key, String value, int x, int y, int color) {
        String label = MOStringHelper.translateToLocal(key) + ": ";
        fontRendererObj.drawStringWithShadow(label + value, x, y, color);
    }
}
