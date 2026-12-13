package matteroverdrive.client.render.tileentity;

import matteroverdrive.Reference;
import matteroverdrive.blocks.BlockHoloSign;
import matteroverdrive.tile.TileEntityHoloSign;
import matteroverdrive.util.MOBlockHelper;
import matteroverdrive.util.RenderUtils;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Legacy 1.7.10 adaptation of the CE hologram renderer. In addition to formatting
 * codes, adjoining signs that face the same way share their text area.
 */
public class TileEntityRendererHoloSign extends TileEntitySpecialRenderer {
    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        if (!(tileEntity instanceof TileEntityHoloSign) || tileEntity.getWorldObj() == null) {
            return;
        }

        World world = tileEntity.getWorldObj();
        int meta = world.getBlockMetadata(tileEntity.xCoord, tileEntity.yCoord, tileEntity.zCoord);
        ForgeDirection side = ForgeDirection.getOrientation(meta);
        TileEntityHoloSign holoSign = (TileEntityHoloSign) tileEntity;

        RenderUtils.beginDrawinngBlockScreen(x, y, z, side, Reference.COLOR_HOLO, tileEntity, -0.8375, 0.2f);

        String text = holoSign.getText();
        if (text != null) {
            for (EnumChatFormatting formatting : EnumChatFormatting.values()) {
                String code = formatting.toString();
                text = text.replaceAll(code.replace('\u00a7', '&'), code);
            }

            String[] lines = text.split("\\n");
            int leftMargin = 10;
            int rightMargin = 10;
            float maxSize = 4f;

            ForgeDirection leftSide = ForgeDirection.getOrientation(MOBlockHelper.getLeftSide(meta));
            if (hasSameFacingSign(world, tileEntity.xCoord + leftSide.offsetX,
                    tileEntity.yCoord + leftSide.offsetY, tileEntity.zCoord + leftSide.offsetZ, meta)) {
                leftMargin = -80;
                maxSize = 8;
            }

            ForgeDirection rightSide = ForgeDirection.getOrientation(MOBlockHelper.getRightSide(meta));
            if (hasSameFacingSign(world, tileEntity.xCoord + rightSide.offsetX,
                    tileEntity.yCoord + rightSide.offsetY, tileEntity.zCoord + rightSide.offsetZ, meta)) {
                rightMargin = -80;
                maxSize = 8;
            }

            if (holoSign.getConfigs().getBoolean("AutoLineSize", false)) {
                RenderUtils.drawScreenInfoWithLocalAutoSize(lines, Reference.COLOR_HOLO, side,
                        leftMargin, rightMargin, maxSize);
            } else {
                RenderUtils.drawScreenInfoWithGlobalAutoSize(lines, Reference.COLOR_HOLO, side,
                        leftMargin, rightMargin, maxSize);
            }
        }

        RenderUtils.endDrawinngBlockScreen();
    }

    private boolean hasSameFacingSign(World world, int x, int y, int z, int facing) {
        return world.getBlock(x, y, z) instanceof BlockHoloSign
                && world.getBlockMetadata(x, y, z) == facing;
    }
}
