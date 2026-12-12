package matteroverdrive.items;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.Reference;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.ResourceLocation;

/** A jukebox record that reuses Matter Overdrive's existing transformation track. */
public class ItemRecordTransformation extends ItemRecord {
    public ItemRecordTransformation() {
        super("matteroverdrive.transformation");
        setUnlocalizedName("record_transformation");
        setTextureName(Reference.MOD_ID + ":record_transformation");
        setCreativeTab(MatterOverdrive.tabMatterOverdrive);
    }

    @Override
    public ResourceLocation getRecordResource(String name) {
        // The base 1.7.10 sound manifest already registers this streaming track.
        return new ResourceLocation(Reference.MOD_ID, "transformation_music");
    }
}
