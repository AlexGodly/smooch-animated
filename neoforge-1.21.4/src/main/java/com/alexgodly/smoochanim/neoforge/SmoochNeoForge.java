package com.alexgodly.smoochanim.neoforge;

import com.alexgodly.smoochanim.ActionPayload;
import com.alexgodly.smoochanim.AnimPayload;
import com.alexgodly.smoochanim.KissHandler;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochCommands;
import com.alexgodly.smoochanim.SmoochConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Smooch.MOD_ID)
public class SmoochNeoForge {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, Smooch.MOD_ID);
    private static final DeferredHolder<SoundEvent, SoundEvent> KISS = sound("kiss");
    private static final DeferredHolder<SoundEvent, SoundEvent> SPARKLE = sound("sparkle");
    private static final DeferredHolder<SoundEvent, SoundEvent> EFFECTS = sound("effects");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Smooch.id(name)));
    }

    /** Set on the client: plays an animation the server sent. */
    static java.util.function.Consumer<AnimPayload> ON_ANIM = p -> {};

    public SmoochNeoForge(IEventBus modBus, ModContainer container) {
        SOUNDS.register(modBus);
        Smooch.KISS = KISS;
        Smooch.SPARKLE = SPARKLE;
        Smooch.EFFECTS = EFFECTS;

        SmoochConfig.init(FMLPaths.CONFIGDIR.get());

        modBus.addListener(RegisterPayloadHandlersEvent.class, event -> event.registrar("1").optional()
                .playToServer(ActionPayload.TYPE, ActionPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer player) Smooch.onAction(player, payload.action(), payload.a(), payload.b());
                }))
                .playToClient(AnimPayload.TYPE, AnimPayload.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> ON_ANIM.accept(payload))));
        Smooch.ANIMATE = SmoochNeoForge::animate;

        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> SmoochCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> KissHandler.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) KissHandler.forget(player);
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> KissHandler.clear());

        if (FMLEnvironment.dist.isClient()) SmoochNeoForgeClient.init(modBus, container);
    }

    private static void animate(ServerPlayer about, int player, int partner, int style, int ticks) {
        Entity other = partner >= 0 ? about.serverLevel().getEntity(partner) : null;
        AnimPayload msg = new AnimPayload(player, partner, style, ticks);
        for (ServerPlayer p : about.serverLevel().players()) {
            boolean near = p == about || p == other || p.distanceToSqr(about) < 160 * 160
                    || (other != null && p.distanceToSqr(other) < 160 * 160);
            if (near && p.connection.hasChannel(AnimPayload.TYPE)) PacketDistributor.sendToPlayer(p, msg);
        }
    }
}
