package matteroverdrive.compat.modules.computercraft;

import cpw.mods.fml.common.Optional;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralProvider;
import matteroverdrive.machines.fusionReactorController.TileEntityMachineFusionReactorController;
import matteroverdrive.machines.transporter.TileEntityMachineTransporter;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

@Optional.Interface(modid = "ComputerCraft", iface = "dan200.computercraft.api.peripheral.IPeripheralProvider")
public class MOPeripheralProvider implements IPeripheralProvider {
    @Override
    @Optional.Method(modid = "ComputerCraft")
    public IPeripheral getPeripheral(World world, int x, int y, int z, int side) {
        TileEntity tileEntity = world.getTileEntity(x, y, z);

        if (tileEntity instanceof TileEntityMachineTransporter) {
            return (TileEntityMachineTransporter) tileEntity;
        } else if (tileEntity instanceof TileEntityMachineFusionReactorController) {
            return (TileEntityMachineFusionReactorController) tileEntity;
        }

        return null;
    }
}
