package com.stiwta.client.render;

import com.stiwta.Stiwta;
import com.stiwta.entity.Mig21Entity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

/**
 * Parts with keyframe animations (gear, canopy, air brakes, flame) are handled by the animation
 * controllers. The control surfaces, cockpit levers and wheels only have pivots, so they move here.
 * The model is shared by every plane, so each of these is set on every frame.
 */
public class Mig21Model extends GeoModel<Mig21Entity> {
    private static final ResourceLocation MODEL = Stiwta.id("geo/entity/mig21bis.geo.json");
    private static final ResourceLocation TEXTURE = Stiwta.id("textures/entity/mig21bis.png");
    private static final ResourceLocation ANIMATION = Stiwta.id("animations/entity/mig21bis.animation.json");

    @Override
    public ResourceLocation getModelResource(Mig21Entity plane) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(Mig21Entity plane) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(Mig21Entity plane) {
        return ANIMATION;
    }

    @Override
    public void setCustomAnimations(Mig21Entity plane, long instanceId, AnimationState<Mig21Entity> state) {
        float partialTick = state.getPartialTick();
        float pitch = plane.getStickPitch(partialTick); // 1 = pulling up
        float roll = plane.getStickRoll(partialTick);   // 1 = rolling right
        float yaw = plane.getStickYaw(partialTick);     // 1 = turning right
        float flaps = plane.getFlaps(partialTick);

        // For a surface behind its hinge, positive X rotation moves the trailing edge down
        rotateX("aileron_l", roll * 15);
        rotateX("aileron_r", -roll * 15);
        rotateX("tailplane_l", -pitch * 14);
        rotateX("tailplane_r", -pitch * 14);
        rotateX("flap_l", flaps);
        rotateX("flap_r", flaps);
        rotateY("rudder", yaw * 18);

        GeoBone stick = bone("stick");
        if (stick != null) {
            stick.setRotX(stick.getInitialSnapshot().getRotX() + pitch * 12 * Mth.DEG_TO_RAD);
            stick.setRotZ(stick.getInitialSnapshot().getRotZ() - roll * 12 * Mth.DEG_TO_RAD);
        }
        rotateX("throttle", -(plane.getThrottle() - 0.5f) * 34);

        float wheels = -plane.getWheelAngle(partialTick) * Mth.RAD_TO_DEG;
        rotateX("wheel_nose", wheels * 1.6f); // smaller than the main wheels
        rotateMainWheel(plane, "wheel_l", wheels);
        rotateMainWheel(plane, "wheel_r", wheels);

        GeoBone flame = bone("afterburner");
        if (flame != null) {
            flame.setHidden(!plane.isAfterburnerOn());
        }
    }

    /**
     * The gear animations also tilt the main wheels. Until this plane has used them, put the tilt
     * back to zero here, or a wheel would keep the pose of another plane with its gear up.
     */
    private void rotateMainWheel(Mig21Entity plane, String name, float degrees) {
        GeoBone wheel = bone(name);
        if (wheel == null) {
            return;
        }
        if (!plane.hasGearMoved()) {
            wheel.setRotY(wheel.getInitialSnapshot().getRotY());
            wheel.setRotZ(wheel.getInitialSnapshot().getRotZ());
        }
        rotateX(name, degrees);
    }

    private GeoBone bone(String name) {
        return getAnimationProcessor().getBone(name);
    }

    private void rotateX(String name, float degrees) {
        GeoBone bone = bone(name);
        if (bone != null) {
            bone.setRotX(bone.getInitialSnapshot().getRotX() + degrees * Mth.DEG_TO_RAD);
        }
    }

    private void rotateY(String name, float degrees) {
        GeoBone bone = bone(name);
        if (bone != null) {
            bone.setRotY(bone.getInitialSnapshot().getRotY() + degrees * Mth.DEG_TO_RAD);
        }
    }
}
