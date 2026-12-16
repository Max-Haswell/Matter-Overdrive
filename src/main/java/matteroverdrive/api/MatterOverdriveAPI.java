package matteroverdrive.api;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.api.android.IAndroidStatRegistry;
import matteroverdrive.api.android.IAndroidStatRenderRegistry;
import matteroverdrive.api.dialog.IDialogRegistry;
import matteroverdrive.api.matter.IMatterRegistry;
import matteroverdrive.api.renderer.IBionicPartRenderRegistry;
import matteroverdrive.api.starmap.IStarmapRenderRegistry;

/**
 * Additive Community Edition API name for the legacy Matter Overdrive API.
 *
 * <p>The getters deliberately retain the 1.7.10 registry interfaces. The
 * implementation exposed by {@link #getInstance()} is the existing API
 * singleton, so old and new entry points observe the same registries.</p>
 */
public interface MatterOverdriveAPI extends IMOApi {
    /**
     * Returns the existing Matter Overdrive API singleton through the CE name.
     */
    static MatterOverdriveAPI getInstance() {
        return (MatterOverdriveAPI) MOApi.instance();
    }

    @Override
    IMatterRegistry getMatterRegistry();

    @Override
    IAndroidStatRegistry getAndroidStatRegistry();

    @Override
    IDialogRegistry getDialogRegistry();

    @Override
    @SideOnly(Side.CLIENT)
    IAndroidStatRenderRegistry getAndroidStatRenderRegistry();

    @Override
    @SideOnly(Side.CLIENT)
    IBionicPartRenderRegistry getBionicStatRenderRegistry();

    @Override
    @SideOnly(Side.CLIENT)
    IStarmapRenderRegistry getStarmapRenderRegistry();
}
