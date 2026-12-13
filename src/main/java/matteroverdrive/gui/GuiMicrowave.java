package matteroverdrive.gui;

import matteroverdrive.Reference;
import matteroverdrive.container.ContainerFactory;
import matteroverdrive.container.ContainerMachine;
import matteroverdrive.gui.element.ElementDualScaled;
import matteroverdrive.gui.element.ElementInventorySlot;
import matteroverdrive.gui.element.ElementSlot;
import matteroverdrive.gui.element.MOElementEnergy;
import matteroverdrive.tile.TileEntityMicrowave;
import net.minecraft.entity.player.InventoryPlayer;

/** CE-style screen for the legacy microwave inventory and energy state. */
public class GuiMicrowave extends MOGuiMachine<TileEntityMicrowave> {
    private final MOElementEnergy energyElement;
    private final ElementDualScaled cookProgress;
    private final ElementSlot outputSlot;

    public GuiMicrowave(InventoryPlayer inventoryPlayer, TileEntityMicrowave machine) {
        super(ContainerFactory.createMachineContainer(machine, inventoryPlayer), machine);

        name = "microwave";
        energyElement = new MOElementEnergy(this, 100, 39, machine.getEnergyStorage());
        cookProgress = new ElementDualScaled(this, 32, 54);
        outputSlot = new ElementInventorySlot(this, getContainer().getSlotAt(machine.OUTPUT_SLOT_ID),
                64, 52, 22, 22, "big");

        cookProgress.setMode(1);
        cookProgress.setSize(24, 16);
        cookProgress.setTexture(Reference.TEXTURE_ARROW_PROGRESS, 48, 16);
    }

    @Override
    public void initGui() {
        super.initGui();

        pages.get(0).addElement(outputSlot);
        pages.get(0).addElement(energyElement);
        addElement(cookProgress);

        AddMainPlayerSlots(inventorySlots, pages.get(0));
        AddHotbarPlayerSlots(inventorySlots, this);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partialTicks, mouseX, mouseY);
        cookProgress.setQuantity(Math.round(((ContainerMachine<?>) getContainer()).getProgress() * 24));
        updateEnergyTooltip();
    }

    private void updateEnergyTooltip() {
        if (machine.getStackInSlot(machine.INPUT_SLOT_ID) != null) {
            energyElement.setEnergyRequired(-machine.getEnergyDrainMax());
            energyElement.setEnergyRequiredPerTick(-machine.getEnergyDrainPerTick());
        } else {
            energyElement.setEnergyRequired(0);
            energyElement.setEnergyRequiredPerTick(0);
        }
    }
}
