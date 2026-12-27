package com.stiwta.network;

import com.stiwta.StiwtaConfig;
import com.stiwta.entity.Mig21Entity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {
    private ModNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToServer(ControlPayload.TYPE, ControlPayload.CODEC, ModNetwork::handleControl);
        registrar.playToServer(ActionPayload.TYPE, ActionPayload.CODEC, ModNetwork::handleAction);
    }

    private static void handleControl(ControlPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Mig21Entity plane = flownBy(context.player(), payload.entityId());
            if (plane != null) {
                plane.applyControl(payload);
            }
        });
    }

    private static void handleAction(ActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Mig21Entity plane = flownBy(context.player(), payload.entityId());
            if (plane == null || !(context.player() instanceof ServerPlayer pilot)) {
                return;
            }
            if (payload.action() == ActionPayload.DROP_BOMB) {
                plane.releaseBomb(pilot);
            } else if (payload.action() == ActionPayload.CRASH && StiwtaConfig.SERVER.crashes.get()) {
                plane.crash(new Vec3(payload.x(), payload.y(), payload.z()));
            }
        });
    }

    /** Only the pilot of a plane may send messages about it. */
    private static Mig21Entity flownBy(Player player, int entityId) {
        if (player.level().getEntity(entityId) instanceof Mig21Entity plane
                && plane.getControllingPassenger() == player) {
            return plane;
        }
        return null;
    }
}
