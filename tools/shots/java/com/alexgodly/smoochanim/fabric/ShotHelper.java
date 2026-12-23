package com.alexgodly.smoochanim.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

/** Test runs only: saves a screenshot when the server says "[SHOT] name". */
public class ShotHelper implements ClientModInitializer {
    private static String pending;
    private static int wait;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            String s = msg.getString();
            if (s.startsWith("[SHOT] ")) {
                pending = s.substring(7).trim();
                wait = 2;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            mc.options.hideGui = true;
            if (pending != null && --wait <= 0) {
                String name = pending;
                pending = null;
                Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> System.out.println("SHOT saved " + name));
            }
        });
    }
}
