package matteroverdrive.handler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import matteroverdrive.api.events.MOEventDialogConstruct;
import matteroverdrive.entity.player.MOExtendedProperties;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

/** Routes legacy 1.7.10 right-clicks into the active quest event pipeline. */
public final class QuestInteractionEventHandler {
    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.entityPlayer == null || event.entityPlayer.worldObj.isRemote) {
            return;
        }

        MOExtendedProperties extendedProperties = MOExtendedProperties.get(event.entityPlayer);
        if (extendedProperties != null) {
            extendedProperties.onEvent(event);
        }
    }

    @SubscribeEvent
    public void onDialogConstruct(MOEventDialogConstruct event) {
        if (event.entityPlayer == null) {
            return;
        }

        // Dialog options are assembled on both sides; active conversation quests
        // add their conditional options to the local main message on each side.
        MOExtendedProperties extendedProperties = MOExtendedProperties.get(event.entityPlayer);
        if (extendedProperties != null) {
            extendedProperties.onEvent(event);
        }
    }
}
