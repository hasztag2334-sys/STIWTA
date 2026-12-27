package com.stiwta.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stiwta.entity.Mig21Entity;
import com.stiwta.flight.PlaneGeometry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class Mig21Renderer extends GeoEntityRenderer<Mig21Entity> {
    public Mig21Renderer(EntityRendererProvider.Context context) {
        super(context, new Mig21Model());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        addRenderLayer(new MountedBombLayer(this));
        this.shadowRadius = 2.5f;
    }

    /** Translucent, for the canopy glass. */
    @Override
    public RenderType getRenderType(Mig21Entity plane, ResourceLocation texture, MultiBufferSource bufferSource,
                                    float partialTick) {
        return RenderType.entityTranslucent(texture);
    }

    /**
     * GeckoLib only turns non-living entities around, so yaw, pitch and roll are all applied here,
     * in the same order as {@link PlaneGeometry#toWorldOffset}.
     */
    @Override
    protected void applyRotations(Mig21Entity plane, PoseStack poseStack, float ageInTicks, float rotationYaw,
                                  float partialTick, float nativeScale) {
        float[] attitude = plane.attitude(partialTick);

        poseStack.mulPose(Axis.YP.rotationDegrees(-attitude[0]));
        poseStack.translate(0, PlaneGeometry.PIVOT_UP, PlaneGeometry.PIVOT_FORWARD);
        poseStack.mulPose(Axis.XP.rotationDegrees(attitude[1]));
        poseStack.mulPose(Axis.ZP.rotationDegrees(attitude[2]));
        poseStack.translate(0, -PlaneGeometry.PIVOT_UP, -PlaneGeometry.PIVOT_FORWARD);
        poseStack.mulPose(Axis.YP.rotationDegrees(180)); // the model's nose points to -Z
    }
}
