package matteroverdrive.client.render.entity;

import matteroverdrive.Reference;
import matteroverdrive.entity.monster.EntityRogueAndroid;
import matteroverdrive.entity.monster.EntityRogueAndroidMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class EntityRendererRogueAndroid extends RenderBiped {
    private boolean hologram;
    public static final ResourceLocation texture = new ResourceLocation(Reference.PATH_ENTITIES + "android.png");
    public static final ResourceLocation texture_hologram = new ResourceLocation(Reference.PATH_ENTITIES + "android_holo.png");

    public EntityRendererRogueAndroid(ModelBiped modelBase, float f, boolean hologram) {
        super(modelBase, f, 1);
        this.hologram = hologram;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        if (hologram) {
            return texture_hologram;
        } else {
            return texture;
        }
    }

    @Override
    protected boolean func_110813_b(EntityLiving entityLiving) {
        if (entityLiving.getTeam() != null) {
            return true;
        } else {
            return EntityRogueAndroid.ANDROID_NAMES &&
                EntityRogueAndroid.RENDER_ANDROID_LABEL &&
                Minecraft.getMinecraft().thePlayer.getDistanceToEntity(entityLiving) < 18;
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entityLiving, float partialTicks) {
        if (entityLiving instanceof EntityRogueAndroidMob
                && ((EntityRogueAndroidMob) entityLiving).getIsLegendary()) {
            GL11.glScaled(1.5, 1.5, 1.5);
        }
        super.preRenderCallback(entityLiving, partialTicks);
    }

    /** Keep the projection's fixed pose while leaving model-part drawing to RenderBiped. */
    @Override
    protected void rotateCorpse(EntityLivingBase entity, float ageInTicks, float rotationYaw, float partialTicks) {
        super.rotateCorpse(entity, ageInTicks, hologram ? 0.0F : rotationYaw, partialTicks);
    }

    /** Preserve the hologram's front-facing pose without duplicating vanilla render passes. */
    @Override
    protected void renderModel(EntityLivingBase entity, float limbSwing, float limbSwingAmount,
                               float ageInTicks, float netHeadYaw, float headPitch, float scale) {
        super.renderModel(entity, limbSwing, limbSwingAmount, ageInTicks,
                hologram ? 0.0F : netHeadYaw, headPitch, scale);
    }

    /**
     * Use the standard RenderBiped pipeline for both variants. Angelica can then
     * batch the model parts without interleaving them with the hologram's former
     * hand-written GL/render-pass draws.
     */
    @Override
    public void doRender(EntityLivingBase entity, double x, double y, double z, float yaw, float partialTicks) {
        if (hologram) {
            GL11.glDisable(GL11.GL_CULL_FACE);
        }
        try {
            super.doRender(entity, x, y, z, yaw, partialTicks);
        } finally {
            if (hologram) {
                GL11.glEnable(GL11.GL_CULL_FACE);
            }
        }
    }
}
