package com.stiwta.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stiwta.StiwtaConfig;
import com.stiwta.entity.Mig21Entity;
import com.stiwta.flight.FlightModel;
import com.stiwta.flight.PlaneGeometry;
import com.stiwta.network.ActionPayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientEvents {
    private static boolean aboard;
    private static boolean hintShown;
    private static CameraType cameraBefore;
    private static boolean poseChanged;

    private ClientEvents() {
    }

    public static void beforeTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        Mig21Entity plane = flownPlane(minecraft);
        updateCamera(minecraft, plane != null);

        if (plane == null) {
            drainPresses();
            return;
        }

        plane.setInput(new FlightModel.Input(
                axis(Keys.THROTTLE_UP, Keys.THROTTLE_DOWN),
                axis(Keys.PITCH_UP, Keys.PITCH_DOWN),
                axis(Keys.ROLL_RIGHT, Keys.ROLL_LEFT),
                axis(Keys.YAW_RIGHT, Keys.YAW_LEFT)));

        while (Keys.GEAR.consumeClick()) {
            plane.toggleGear();
        }
        while (Keys.AIRBRAKE.consumeClick()) {
            plane.toggleAirbrake();
        }
        while (Keys.AFTERBURNER.consumeClick()) {
            plane.toggleAfterburner();
        }
        while (Keys.BOMB.consumeClick()) {
            PacketDistributor.sendToServer(new ActionPayload(plane.getId(), ActionPayload.DROP_BOMB,
                    plane.getX(), plane.getY(), plane.getZ()));
        }
    }

    private static Mig21Entity flownPlane(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.player.getVehicle() instanceof Mig21Entity plane
                && plane.getControllingPassenger() == minecraft.player) {
            return plane;
        }
        return null;
    }

    private static int axis(KeyMapping positive, KeyMapping negative) {
        return (positive.isDown() ? 1 : 0) - (negative.isDown() ? 1 : 0);
    }

    private static void drainPresses() {
        for (KeyMapping key : new KeyMapping[]{Keys.GEAR, Keys.AIRBRAKE, Keys.AFTERBURNER, Keys.BOMB}) {
            while (key.consumeClick()) {
                // presses made outside the plane are not saved up
            }
        }
    }

    /** Third person on boarding, and back to the old view on leaving. */
    private static void updateCamera(Minecraft minecraft, boolean nowAboard) {
        if (nowAboard == aboard) {
            return;
        }
        aboard = nowAboard;
        if (nowAboard) {
            cameraBefore = minecraft.options.getCameraType();
            if (StiwtaConfig.CLIENT.thirdPersonOnBoard.get()) {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
            showHint(minecraft);
        } else if (cameraBefore != null && StiwtaConfig.CLIENT.thirdPersonOnBoard.get()) {
            minecraft.options.setCameraType(cameraBefore);
        }
    }

    private static void showHint(Minecraft minecraft) {
        if (hintShown || minecraft.player == null) {
            return;
        }
        hintShown = true;
        minecraft.player.displayClientMessage(Component.translatable("message.stiwta.controls",
                name(Keys.THROTTLE_UP), name(Keys.THROTTLE_DOWN), name(Keys.PITCH_UP), name(Keys.PITCH_DOWN),
                name(Keys.ROLL_LEFT), name(Keys.ROLL_RIGHT), name(Keys.YAW_LEFT), name(Keys.YAW_RIGHT),
                name(Keys.GEAR), name(Keys.AIRBRAKE), name(Keys.AFTERBURNER), name(Keys.BOMB)), false);
    }

    private static Component name(KeyMapping key) {
        return key.getTranslatedKeyMessage();
    }

    public static void cameraDistance(CalculateDetachedCameraDistanceEvent event) {
        if (flownPlane(Minecraft.getInstance()) != null) {
            event.setDistance(StiwtaConfig.CLIENT.cameraDistance.get().floatValue());
        }
    }

    /**
     * Both views are fixed to the airframe, with the mouse looking around relative to it. That
     * keeps the camera steady through loops and rolls.
     */
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        Mig21Entity plane = flownPlane(minecraft);
        if (plane == null || event.getCamera().getEntity() != minecraft.player) {
            return;
        }
        float[] attitude = plane.attitude((float) event.getPartialTick());
        float[] view = PlaneGeometry.cockpitView(attitude[0], attitude[1], attitude[2],
                Mth.wrapDegrees(minecraft.player.getYRot() - plane.seatYaw()), minecraft.player.getXRot());
        event.setYaw(view[0]);
        event.setPitch(view[1]);
        if (StiwtaConfig.CLIENT.cockpitCameraRoll.get()) {
            event.setRoll(view[2]);
        }
    }

    /** Tilts the pilot's model with the plane, turning about the eyes so the head stays in place. */
    public static void beforePlayerRender(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!(player.getVehicle() instanceof Mig21Entity plane)) {
            return;
        }
        float partialTick = event.getPartialTick();
        float[] attitude = plane.attitude(partialTick);
        // cancels the model's own body turn, so that it faces along the nose
        float body = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, player.getEyeHeight(), 0);
        pose.mulPose(Axis.YP.rotationDegrees(-attitude[0]));
        pose.mulPose(Axis.XP.rotationDegrees(attitude[1]));
        pose.mulPose(Axis.ZP.rotationDegrees(attitude[2]));
        pose.mulPose(Axis.YP.rotationDegrees(body));
        pose.translate(0, -player.getEyeHeight(), 0);
        poseChanged = true;
    }

    public static void afterPlayerRender(RenderPlayerEvent.Post event) {
        if (poseChanged) {
            event.getPoseStack().popPose();
            poseChanged = false;
        }
    }
}
