package matteroverdrive.compat.eventhelper;

import cpw.mods.fml.common.Mod;
import matteroverdrive.compat.EventHelperBridge;

/**
 * Server-distributed compatibility mod. Forge enforces the EventHelper dependency here,
 * while the client release omits this class entirely and is accepted as a remote peer.
 */
@Mod(modid = "mo_eventhelper_compat", name = "Matter Overdrive EventHelper Compatibility", version = "1.0.0",
		dependencies = "required-after:EventHelper;required-after:mo", acceptableRemoteVersions = "*")
public final class EventHelperCompatMod
{
	public EventHelperCompatMod()
	{
		// Install while Forge constructs mod instances, before Matter Overdrive starts
		// registering blocks and tile entities during pre-initialization.
		EventHelperBridge.install(new EventHelperProvider());
	}
}
