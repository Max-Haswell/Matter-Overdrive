package matteroverdrive.gui;

import matteroverdrive.container.ContainerFactory;
import matteroverdrive.gui.element.ElementMatterStored;
import matteroverdrive.gui.element.MOElementEnergy;
import matteroverdrive.tile.TileEntityMachineSpacetimeAccelerator;
import net.minecraft.entity.player.InventoryPlayer;

public class GuiSpacetimeAccelerator extends MOGuiMachine<TileEntityMachineSpacetimeAccelerator> {
    private final ElementMatterStored matterStored;
    private final MOElementEnergy energy;

    public GuiSpacetimeAccelerator(InventoryPlayer inventoryPlayer, TileEntityMachineSpacetimeAccelerator machine) {
        super(ContainerFactory.createMachineContainer(machine, inventoryPlayer), machine);
        name = "spacetime_accelerator";
        matterStored = new ElementMatterStored(this, 74, 39, machine.getMatterStorage());
        energy = new MOElementEnergy(this, 100, 39, machine.getEnergyStorage());
    }

    @Override
    public void initGui() {
        super.initGui();
        pages.get(0).addElement(matterStored);
        pages.get(0).addElement(energy);
        AddMainPlayerSlots(this.inventorySlots, pages.get(0));
        AddHotbarPlayerSlots(this.inventorySlots, this);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTick, int mouseX, int mouseY) {
        super.drawGuiContainerBackgroundLayer(partialTick, mouseX, mouseY);
        energy.setEnergyRequiredPerTick(-machine.getEnergyUsage());
        matterStored.setDrainPerTick(-machine.getMatterUsage());
    }
}
