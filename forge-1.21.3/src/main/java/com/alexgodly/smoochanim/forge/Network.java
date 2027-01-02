package com.alexgodly.smoochanim.forge;

import com.alexgodly.smoochanim.Smooch;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.function.Consumer;

public final class Network {
    static final SimpleChannel CHANNEL = ChannelBuilder.named(Smooch.id("main"))
            .networkProtocolVersion(1)
            .optional()
            .simpleChannel();

    /** Set on the client: plays an animation the server sent. */
    static Consumer<Anim> ON_ANIM = msg -> {};

    private Network() {}

    public record Action(int action, int a, int b) {}

    public record Anim(int player, int partner, int style, int ticks) {}

    static void register() {
        CHANNEL.messageBuilder(Action.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {
                    buf.writeVarInt(msg.action());
                    buf.writeVarInt(msg.a());
                    buf.writeVarInt(msg.b());
                })
                .decoder(buf -> new Action(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()))
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.getSender();
                    if (player != null) Smooch.onAction(player, msg.action(), msg.a(), msg.b());
                })
                .add();
        CHANNEL.messageBuilder(Anim.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> {
                    buf.writeVarInt(msg.player());
                    buf.writeVarInt(msg.partner());
                    buf.writeVarInt(msg.style());
                    buf.writeVarInt(msg.ticks());
                })
                .decoder(buf -> new Anim(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()))
                .consumerMainThread((msg, ctx) -> ON_ANIM.accept(msg))
                .add();
        Smooch.ANIMATE = Network::animate;
    }

    private static void animate(ServerPlayer about, int player, int partner, int style, int ticks) {
        Entity other = partner >= 0 ? about.serverLevel().getEntity(partner) : null;
        Anim msg = new Anim(player, partner, style, ticks);
        for (ServerPlayer p : about.serverLevel().players()) {
            boolean near = p == about || p == other || p.distanceToSqr(about) < 160 * 160
                    || (other != null && p.distanceToSqr(other) < 160 * 160);
            if (near) CHANNEL.send(msg, PacketDistributor.PLAYER.with(p));
        }
    }

    static boolean serverHasMod(Connection connection) {
        return CHANNEL.isRemotePresent(connection);
    }

    static void send(Action msg) {
        CHANNEL.send(msg, PacketDistributor.SERVER.noArg());
    }
}
