package matteroverdrive.compat.modules.waila;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import matteroverdrive.blocks.*;
import matteroverdrive.compat.Compat;
import matteroverdrive.compat.modules.waila.provider.Matter;
import matteroverdrive.compat.modules.waila.provider.Replicator;
import matteroverdrive.compat.modules.waila.provider.StarMap;
import matteroverdrive.compat.modules.waila.provider.Transporter;
import matteroverdrive.compat.modules.waila.provider.WeaponStation;
import matteroverdrive.machines.fusionReactorController.TileEntityMachineFusionReactorController;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * WAILA integration adapted to the existing 1.7.10 tile and block registry.
 */
@Compat("Waila")
public class CompatWaila {

    @Compat.Init
    public static void init(FMLInitializationEvent event) {
        FMLInterModComms.sendMessage("Waila", "register",
                "matteroverdrive.compat.modules.waila.CompatWaila.registerCallback");
    }

    public static void registerCallback(IWailaRegistrar registrar) {
        registrar.registerBodyProvider(new WeaponStation(), BlockWeaponStation.class);
        registrar.registerBodyProvider(new StarMap(), BlockStarMap.class);
        registrar.registerBodyProvider(new Transporter(), BlockTransporter.class);
        registrar.registerBodyProvider(new Replicator(), BlockReplicator.class);
        registrar.registerBodyProvider(new Matter(), BlockDecomposer.class);
        registrar.registerBodyProvider(new Matter(), BlockMatterRecycler.class);
        // MatterOverdriveBlocks registers this adapter class, not the legacy block class.
        registrar.registerBodyProvider(new Matter(), BlockMatterAnalyzerCE.class);
        // Preserve the existing Fusion Reactor tooltip provider.
        registrar.registerBodyProvider(new TileEntityMachineFusionReactorController(),
                BlockFusionReactorController.class);
    }
}
