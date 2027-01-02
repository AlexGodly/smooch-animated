package com.alexgodly.smoochanim;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: play a kiss animation. partner is -1 for a kiss blown at nobody. */
public record AnimPayload(int player, int partner, int style, int ticks) implements CustomPacketPayload {
    public static final Type<AnimPayload> TYPE = new Type<>(Smooch.id("anim"));
    public static final StreamCodec<ByteBuf, AnimPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AnimPayload::player,
            ByteBufCodecs.VAR_INT, AnimPayload::partner,
            ByteBufCodecs.VAR_INT, AnimPayload::style,
            ByteBufCodecs.VAR_INT, AnimPayload::ticks,
            AnimPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
