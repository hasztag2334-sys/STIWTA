package com.stiwta.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stiwta.Stiwta;
import com.stiwta.entity.Mig21Entity;
import com.stiwta.flight.PlaneGeometry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Draws the pylon under the fuselage, and the bomb on it while one is loaded. */
public class MountedBombLayer extends GeoRenderLayer<Mig21Entity> {
    private static final ResourceLocation PYLON = Stiwta.id("geo/entity/pylon.geo.json");

    public MountedBombLayer(GeoRenderer<Mig21Entity> renderer) {
        super(renderer);
    }

    @Override
    public void renderForBone(PoseStack poseStack, Mig21Entity plane, GeoBone bone, RenderType renderType,
                              MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                              int packedLight, int packedOverlay) {
        if (!bone.getName().equals("fuselage")) {
            return;
        }
        // the pylon uses the bomb's texture too
        RenderType type = RenderType.entityCutoutNoCull(BombModel.TEXTURE);
        VertexConsumer consumer = bufferSource.getBuffer(type);
        draw(PYLON, poseStack, plane, type, bufferSource, consumer, partialTick, packedLight, packedOverlay);

        if (plane.isBombLoaded()) {
            poseStack.pushPose();
            // the bomb model's origin is its underside; -Z is forwards
            poseStack.translate(0, PlaneGeometry.BOMB_UP, -PlaneGeometry.BOMB_FORWARD);
            draw(BombModel.MODEL, poseStack, plane, type, bufferSource, consumer, partialTick, packedLight,
                    packedOverlay);
            poseStack.popPose();
        }
    }

    private void draw(ResourceLocation location, PoseStack poseStack, Mig21Entity plane, RenderType type,
                      MultiBufferSource bufferSource, VertexConsumer consumer, float partialTick,
                      int packedLight, int packedOverlay) {
        BakedGeoModel model = GeckoLibCache.getBakedModels().get(location);
        if (model == null) {
            return;
        }
        for (GeoBone root : model.topLevelBones()) {
            getRenderer().renderRecursively(poseStack, plane, root, type, bufferSource, consumer, true,
                    partialTick, packedLight, packedOverlay, 0xFFFFFFFF);
        }
    }
}
