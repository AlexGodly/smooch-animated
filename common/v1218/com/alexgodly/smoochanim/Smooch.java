package com.alexgodly.smoochanim;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Supplier;

public final class Smooch {
    public static final String MOD_ID = "smooch_animated";
    public static final Logger LOGGER = LoggerFactory.getLogger("Smooch Animated");

    public static final int ACTION_KISS = 0;
    public static final int ACTION_BLOW = 1;
    public static final int ACTION_PREFS = 2;

    public interface Animator {
        /** Show the animation to everyone who can see {@code about}, plus the partner. */
        void send(ServerPlayer about, int player, int partner, int style, int ticks);
    }

    public static Animator ANIMATE = (about, player, partner, style, ticks) -> {};

    /** Handles an action sent by a client. */
    public static void onAction(ServerPlayer player, int action, int a, int b) {
        if (action == ACTION_KISS) KissHandler.onKeybind(player, a);
        else if (action == ACTION_BLOW) KissHandler.onBlow(player);
        else if (action == ACTION_PREFS) KissHandler.onPrefs(player, a, b != 0);
    }

    public static Supplier<SoundEvent> KISS;
    public static Supplier<SoundEvent> SPARKLE;
    public static Supplier<SoundEvent> EFFECTS;

    private Smooch() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
