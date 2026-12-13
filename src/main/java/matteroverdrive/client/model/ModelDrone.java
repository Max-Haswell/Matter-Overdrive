package matteroverdrive.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/** Legacy 1.7.10 model adapted from the CE drone model. */
@SideOnly(Side.CLIENT)
public class ModelDrone extends ModelBase {
    private final ModelRenderer body;
    private final ModelRenderer upperFlap;
    private final ModelRenderer lowerFlap;
    private final ModelRenderer leftFlap;
    private final ModelRenderer rightFlap;
    private final ModelRenderer leftExhaust;
    private final ModelRenderer rightExhaust;
    private final ModelRenderer eye;

    public ModelDrone() {
        textureWidth = 64;
        textureHeight = 32;

        body = new ModelRenderer(this, 0, 0);
        body.addBox(-3F, -3F, -3F, 6, 5, 6);
        body.setRotationPoint(0F, 16F, 0F);

        upperFlap = new ModelRenderer(this, 0, 19);
        upperFlap.addBox(-1F, -3F, -1F, 2, 4, 1);
        upperFlap.setRotationPoint(0F, -3F, -3F);
        body.addChild(upperFlap);

        lowerFlap = new ModelRenderer(this, 7, 19);
        lowerFlap.addBox(-1F, -1F, -1F, 2, 4, 1);
        lowerFlap.setRotationPoint(0F, 2F, -3F);
        body.addChild(lowerFlap);

        leftFlap = new ModelRenderer(this, 0, 13);
        leftFlap.addBox(-1F, -1F, -1F, 2, 4, 1);
        leftFlap.setRotationPoint(3F, 0F, -3F);
        body.addChild(leftFlap);

        rightFlap = new ModelRenderer(this, 7, 13);
        rightFlap.addBox(-1F, -3F, -1F, 2, 4, 1);
        rightFlap.setRotationPoint(-3F, 0F, -3F);
        body.addChild(rightFlap);

        leftExhaust = new ModelRenderer(this, 26, 0);
        leftExhaust.addBox(-1F, -1F, 0F, 2, 3, 3);
        leftExhaust.setRotationPoint(3F, 0F, 2F);
        body.addChild(leftExhaust);

        rightExhaust = new ModelRenderer(this, 26, 7);
        rightExhaust.addBox(-1F, -1F, 0F, 2, 3, 3);
        rightExhaust.setRotationPoint(-3F, 0F, 2F);
        body.addChild(rightExhaust);

        eye = new ModelRenderer(this, 14, 13);
        eye.addBox(-1F, -1F, -0.5F, 2, 2, 1);
        eye.setRotationPoint(0F, 0F, -3F);
        body.addChild(eye);
    }

    @Override
    public void render(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                       float headYaw, float headPitch, float scale) {
        setRotationAngles(limbSwing, limbSwingAmount, ageInTicks, headYaw, headPitch, scale, entity);
        body.render(scale);
    }

    @Override
    public void setRotationAngles(float limbSwing, float limbSwingAmount, float ageInTicks,
                                  float headYaw, float headPitch, float scale, Entity entity) {
        body.rotateAngleX = headPitch / (180F / (float) Math.PI);
        body.rotateAngleY = headYaw / (180F / (float) Math.PI);

        // Animate the four small stabilizer fins even while the drone is hovering.
        float flap = (float) Math.sin(ageInTicks * 0.65F) * 0.32F;
        upperFlap.rotateAngleX = -0.7853982F - flap;
        lowerFlap.rotateAngleX = 0.7853982F + flap;
        leftFlap.rotateAngleX = 0.7853982F + flap;
        leftFlap.rotateAngleZ = -1.570796F;
        rightFlap.rotateAngleX = -0.7853982F - flap;
        rightFlap.rotateAngleZ = -1.570796F;
        leftExhaust.rotateAngleX = -1.0F + flap - body.rotateAngleX;
        rightExhaust.rotateAngleX = -1.0F + flap - body.rotateAngleX;
    }
}
