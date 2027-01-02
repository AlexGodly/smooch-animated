package com.alexgodly.smoochanim;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Small things that are named differently in this Minecraft version. */
public final class Compat {
    private Compat() {}

    /** A message above the hotbar. */
    public static void overlay(ServerPlayer player, Component msg) {
        player.displayClientMessage(msg, true);
    }
}
