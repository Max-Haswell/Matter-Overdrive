package matteroverdrive.compat.nei;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import matteroverdrive.Reference;

/** Optional NEI integration. NEI discovers classes named NEI*Config when installed. */
public class NEIMatterOverdriveConfig implements IConfigureNEI {
    @Override
    public void loadConfig() {
        // Exact registry match: keep the internal helper block in-world, but out of NEI's item panel.
        API.hideItem("<mo:bounding_box>");
    }

    @Override
    public String getName() {
        return Reference.MOD_DISPLAY_NAME;
    }

    @Override
    public String getVersion() {
        return Reference.getVersion();
    }
}
