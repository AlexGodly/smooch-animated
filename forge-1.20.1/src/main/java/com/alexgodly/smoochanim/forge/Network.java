package com.alexgodly.smoochanim.forge;

import com.alexgodly.smoochanim.KissHandler;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.client.KissAnim;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String VERSION = "2";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Smooch.KISS_PACKET,
            () -> VERSION, v -> true, v -> true);

    private Network() {}

    public record Kiss() {}

    public record Action(int action, int a, int b) {}

    public record Anim(int player, int partner, int style, int ticks) {}

    static void register() {
        CHANNEL.messageBuilder(Kiss.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {})
                .decoder(buf -> new Kiss())
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) KissHandler.onKeybind(player);
                })
                .add();
        CHANNEL.messageBuilder(Action.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {
                    buf.writeVarInt(msg.action());
                    buf.writeVarInt(msg.a());
                    buf.writeVarInt(msg.b());
                })
                .decoder(buf -> new Action(buf.readVarInt(), buf.readVarInt(), buf.readVarInt()))
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer player = ctx.get().getSender();
                    if (player != null) Smooch.onAction(player, msg.action(), msg.a(), msg.b());
                })
                .add();
        CHANNEL.messageBuilder(Anim.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> {
                    buf.writeVarInt(msg.player());
                    buf.writeVarInt(msg.partner());
                    buf.writeVarInt(msg.style());
                    buf.writeVarInt(msg.ticks());
                })
                .decoder(buf -> new Anim(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()))
                .consumerMainThread((msg, ctx) -> KissAnim.start(msg.player(), msg.partner(), msg.style(), msg.ticks()))
                .add();
        Smooch.ANIMATE = Network::animate;
    }

    private static void animate(ServerPlayer about, int player, int partner, int style, int ticks) {
        Entity other = partner >= 0 ? about.level().getEntity(partner) : null;
        Anim msg = new Anim(player, partner, style, ticks);
        for (ServerPlayer p : about.serverLevel().players()) {
            boolean near = p == about || p == other || p.distanceToSqr(about) < 160 * 160
                    || (other != null && p.distanceToSqr(other) < 160 * 160);
            if (near) CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), msg);
        }
    }

    static boolean serverHasMod(Connection connection) {
        return CHANNEL.isRemotePresent(connection);
    }
}
