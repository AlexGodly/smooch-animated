package com.alexgodly.smoochanim.fabric;

import com.alexgodly.smoochanim.KissHandler;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;

import java.util.LinkedHashSet;
import java.util.Set;

public class SmoochFabric implements ModInitializer {
    private static SoundEvent sound(String name) {
        ResourceLocation id = Smooch.id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    @Override
    public void onInitialize() {
        SoundEvent kiss = sound("kiss"), sparkle = sound("sparkle"), effects = sound("effects");
        Smooch.KISS = () -> kiss;
        Smooch.SPARKLE = () -> sparkle;
        Smooch.EFFECTS = () -> effects;

        SmoochConfig.init(FabricLoader.getInstance().getConfigDir());

        ServerPlayNetworking.registerGlobalReceiver(Smooch.KISS_PACKET, (server, player, handler, buf, sender) ->
                server.execute(() -> KissHandler.onKeybind(player)));
        ServerPlayNetworking.registerGlobalReceiver(Smooch.ACTION_PACKET, (server, player, handler, buf, sender) -> {
            int action = buf.readVarInt(), a = buf.readVarInt(), b = buf.readVarInt();
            server.execute(() -> Smooch.onAction(player, action, a, b));
        });
        Smooch.ANIMATE = SmoochFabric::animate;

        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((d, access, env) -> com.alexgodly.smoochanim.SmoochCommands.register(d));
        ServerTickEvents.END_SERVER_TICK.register(KissHandler::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> KissHandler.forget(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> KissHandler.clear());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> SmoochConfig.load());
    }

    private static void animate(ServerPlayer about, int player, int partner, int style, int ticks) {
        Set<ServerPlayer> to = new LinkedHashSet<>(PlayerLookup.tracking(about));
        to.add(about);
        Entity other = partner >= 0 ? about.level().getEntity(partner) : null;
        if (other instanceof ServerPlayer sp) {
            to.add(sp);
            to.addAll(PlayerLookup.tracking(sp));
        }
        for (ServerPlayer p : to) {
            if (!ServerPlayNetworking.canSend(p, Smooch.ANIM_PACKET)) continue;
            FriendlyByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(player);
            buf.writeVarInt(partner);
            buf.writeVarInt(style);
            buf.writeVarInt(ticks);
            ServerPlayNetworking.send(p, Smooch.ANIM_PACKET, buf);
        }
    }
}
