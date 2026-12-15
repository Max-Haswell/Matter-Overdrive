package matteroverdrive.gui.element;

import matteroverdrive.Reference;
import matteroverdrive.api.transport.TransportLocation;
import matteroverdrive.gui.MOGuiBase;
import matteroverdrive.gui.events.IListHandler;
import matteroverdrive.machines.transporter.TileEntityMachineTransporter;
import matteroverdrive.util.MOStringHelper;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

/**
 * Legacy GUI overlay for CE's selected-row treatment and destination tooltip.
 * TransportLocation coordinates are absolute world coordinates in 1.7.10.
 */
public class ElementTransportList extends MOElementListBox {
    TileEntityMachineTransporter transporter;

    public ElementTransportList(MOGuiBase containerScreen, IListHandler listHandler,
                                int x, int y, int width, int height,
                                TileEntityMachineTransporter transporter) {
        super(containerScreen, listHandler, x, y, width, height);
        this.transporter = transporter;
    }

    @Override
    public void DrawElement(int index, int x, int y, int selectedLineColor,
                            int selectedTextColor, boolean selected, boolean background) {
        TransportLocation position = transporter.getPositions().get(index);
        if (background) {
            if (selected) {
                MOElementButton.HOVER_TEXTURE_DARK.render(x, y, getElementWidth(index), getElementHeight(index));
            } else {
                MOElementButton.NORMAL_TEXTURE.render(x, y, getElementWidth(index), getElementHeight(index));
            }
        } else {
            gui.drawCenteredString(getFontRenderer(), position.name,
                    x + getElementWidth(index) / 2, y + getElementHeight(index) / 2 - 4,
                    transporter.isLocationValid(position) ? selectedTextColor : Reference.COLOR_HOLO_RED.getColor());
        }
    }

    @Override
    public void drawElementTooltip(int index, int mouseX, int mouseY) {
        TransportLocation position = transporter.getPositions().get(index);
        List<String> tooltip = new ArrayList<String>(1);

        if (!transporter.isLocationValid(position)) {
            tooltip.add(MOStringHelper.translateToLocal("gui.transporter.destination.invalid"));
        } else {
            tooltip.add(String.format("[%d, %d, %d]", position.x, position.y, position.z));
        }

        // Match the legacy list-box tooltip coordinate convention used by ElementTaskList.
        GL11.glPushMatrix();
        GL11.glTranslatef(-posX, 0, 0);
        gui.setTooltip(tooltip);
        GL11.glPopMatrix();
    }

    @Override
    public int getElementHeight(int index) {
        return 20;
    }

    @Override
    public int getElementWidth(int index) {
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

    @Override
    public int getElementCount() {
        return transporter.getPositions().size();
    }
}
