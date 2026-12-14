package matteroverdrive.gui.element;

import matteroverdrive.Reference;
import matteroverdrive.api.transport.TransportLocation;
import matteroverdrive.gui.MOGuiBase;
import matteroverdrive.gui.events.IListHandler;
import matteroverdrive.machines.transporter.TileEntityMachineTransporter;

import java.util.ArrayList;
import java.util.List;

public class ElementTransportList extends MOElementListBox {
    TileEntityMachineTransporter transporter;

    public ElementTransportList(MOGuiBase containerScreen, IListHandler listHandler, int x, int y, int width, int height, TileEntityMachineTransporter transporter) {
        super(containerScreen, listHandler, x, y, width, height);
        this.transporter = transporter;
    }

    @Override
    public void DrawElement(int i, int x, int y, int selectedLineColor, int selectedTextColor, boolean selected, boolean BG) {
        TransportLocation position = transporter.getPositions().get(i);

        if (BG) {
            if (selected) {
                MOElementButton.HOVER_TEXTURE_DARK.render(x, y, getElementWidth(i), getElementHeight(i));
            } else {
                MOElementButton.NORMAL_TEXTURE.render(x, y, getElementWidth(i), getElementHeight(i));
            }
        } else {
            gui.drawCenteredString(getFontRenderer(), position.name, x + getElementWidth(i) / 2,
                    y + getElementHeight(i) / 2 - 4,
                    transporter.isLocationValid(position) ? selectedTextColor : Reference.COLOR_HOLO_RED.getColor());
        }
    }

    @Override
    public void drawElementTooltip(int index, int mouseX, int mouseY) {
        TransportLocation position = transporter.getPositions().get(index);
        List<String> tooltip = new ArrayList<>();

        if (!transporter.isLocationValid(position)) {
            tooltip.add("Invalid destination.");
        } else {
            tooltip.add(String.format("[%s, %s, %s]", position.x, position.y, position.z));
        }

        gui.setTooltip(tooltip);
    }

    @Override
    public int getElementHeight(int id) {
        return 20;
    }

    @Override
    public int getElementWidth(int id) {
        return sizeX - 4;
    }

    @Override
    protected boolean shouldBeDisplayed(IMOListBoxElement element) {
        return true;
    }

    @Override
    public IMOListBoxElement getElement(int index) {

        return null;
    }

    public int getElementCount() {

        return transporter.getPositions().size();
    }
}
