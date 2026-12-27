package com.stiwta.network;

import com.stiwta.Stiwta;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Pilot to server, every tick: what the plane is doing. Position travels in the vanilla vehicle packet. */
public record ControlPayload(int entityId, float throttle, float speed, float yaw, float pitch, float roll,
                             float vx, float vy, float vz, int flags, int controls)
        implements CustomPacketPayload {
    public static final int AFTERBURNER = 1;
    public static final int GEAR_DOWN = 2;
    public static final int AIRBRAKE = 4;
    public static final int AIRBORNE = 8;
    public static final int TRAILS = 16;

    public static final Type<ControlPayload> TYPE = new Type<>(Stiwta.id("control"));
    public static final StreamCodec<FriendlyByteBuf, ControlPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.entityId);
                buffer.writeFloat(payload.throttle);
                buffer.writeFloat(payload.speed);
                buffer.writeFloat(payload.yaw);
                buffer.writeFloat(payload.pitch);
                buffer.writeFloat(payload.roll);
                buffer.writeFloat(payload.vx);
                buffer.writeFloat(payload.vy);
                buffer.writeFloat(payload.vz);
                buffer.writeByte(payload.flags);
                buffer.writeByte(payload.controls);
            },
            buffer -> new ControlPayload(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat(),
                    buffer.readFloat(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                    buffer.readFloat(), buffer.readFloat(), buffer.readByte(), buffer.readByte()));

    public static int flags(boolean afterburner, boolean gearDown, boolean airbrake, boolean airborne,
                            boolean trails) {
        return (afterburner ? AFTERBURNER : 0) | (gearDown ? GEAR_DOWN : 0)
                | (airbrake ? AIRBRAKE : 0) | (airborne ? AIRBORNE : 0) | (trails ? TRAILS : 0);
    }

    public boolean has(int flag) {
        return (flags & flag) != 0;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
