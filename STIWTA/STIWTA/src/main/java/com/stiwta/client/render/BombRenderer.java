package com.stiwta.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stiwta.entity.BombEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BombRenderer extends GeoEntityRenderer<BombEntity> {
    /** Height of the bomb's axis above the model origin, in blocks. */
    private static final double AXIS = 4.64 / 16;

    public BombRenderer(EntityRendererProvider.Context context) {
        super(context, new BombModel());
        this.shadowRadius = 0.4f;
    }

    @Override
    protected void applyRotations(BombEntity bomb, PoseStack poseStack, float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        float yaw = Mth.rotLerp(partialTick, bomb.yRotO, bomb.getYRot());
        float pitch = Mth.lerp(partialTick, bomb.xRotO, bomb.getXRot());

        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.translate(0, AXIS, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.translate(0, -AXIS, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180)); // the model's nose points to -Z
    }
}
