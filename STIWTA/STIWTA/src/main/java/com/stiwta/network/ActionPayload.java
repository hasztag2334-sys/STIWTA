package com.stiwta.network;

import com.stiwta.Stiwta;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Pilot to server: a one-off event. */
public record ActionPayload(int entityId, int action) implements CustomPacketPayload {
    public static final int DROP_BOMB = 0;
    public static final int CRASH = 1;

    public static final Type<ActionPayload> TYPE = new Type<>(Stiwta.id("action"));
    public static final StreamCodec<FriendlyByteBuf, ActionPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.entityId);
                buffer.writeVarInt(payload.action);
            },
            buffer -> new ActionPayload(buffer.readVarInt(), buffer.readVarInt()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
