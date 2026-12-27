package com.stiwta.client.render;

import com.stiwta.Stiwta;
import com.stiwta.entity.BombEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BombModel extends GeoModel<BombEntity> {
    public static final ResourceLocation MODEL = Stiwta.id("geo/entity/rn24.geo.json");
    public static final ResourceLocation TEXTURE = Stiwta.id("textures/entity/rn24.png");
    private static final ResourceLocation ANIMATION = Stiwta.id("animations/entity/rn24.animation.json");

    @Override
    public ResourceLocation getModelResource(BombEntity bomb) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(BombEntity bomb) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(BombEntity bomb) {
        return ANIMATION;
    }
}
