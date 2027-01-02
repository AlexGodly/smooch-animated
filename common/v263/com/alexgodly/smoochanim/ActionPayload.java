package com.alexgodly.smoochanim;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: a kiss key, the wheel or the player's preferences. */
public record ActionPayload(int action, int a, int b) implements CustomPacketPayload {
    public static final Type<ActionPayload> TYPE = new Type<>(Smooch.id("action"));
    public static final StreamCodec<ByteBuf, ActionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ActionPayload::action,
            ByteBufCodecs.VAR_INT, ActionPayload::a,
            ByteBufCodecs.VAR_INT, ActionPayload::b,
            ActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
