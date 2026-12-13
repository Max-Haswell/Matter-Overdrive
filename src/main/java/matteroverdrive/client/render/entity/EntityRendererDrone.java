package matteroverdrive.client.render.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.client.model.ModelDrone;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

@SideOnly(Side.CLIENT)
public class EntityRendererDrone extends RenderLiving {
    private static final ResourceLocation TEXTURE = new ResourceLocation(Reference.PATH_ENTITIES + "drone_default.png");

    public EntityRendererDrone() {
        super(new ModelDrone(), 0.25F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
