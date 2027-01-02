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
    private static int wheel = -1;

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            String s = msg.getString();
            if (s.startsWith("[SHOT] ")) {
                pending = s.substring(7).trim();
                wait = 2;
            } else if (s.startsWith("[WHEEL] ")) {
                wheel = Integer.parseInt(s.substring(8).trim());
            } else if (s.startsWith("[KEY] ")) {
                int n = Integer.parseInt(s.substring(6).trim());
                com.alexgodly.smoochanim.client.KissKeys.SEND.send(com.alexgodly.smoochanim.Smooch.ACTION_KISS, n, 0);
            } else if (s.startsWith("[CLOSE]")) {
                wheel = -2;
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            mc.options.hideGui = true;
            if (wheel == -2) {
                com.alexgodly.smoochanim.client.KissWheelScreen.pinned = false;
                com.alexgodly.smoochanim.client.ClientCompat.setScreen(mc, null);
                wheel = -1;
            } else if (wheel >= 0) {
                com.alexgodly.smoochanim.client.KissWheelScreen.pinned = true;
                com.alexgodly.smoochanim.client.KissWheelScreen.testHover = wheel;
                if (!(com.alexgodly.smoochanim.client.ClientCompat.screen(mc) instanceof com.alexgodly.smoochanim.client.KissWheelScreen)) {
                    com.alexgodly.smoochanim.client.ClientCompat.setScreen(mc, new com.alexgodly.smoochanim.client.KissWheelScreen(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.r")));
                }
                wheel = -1;
            }
            if (pending != null && --wait <= 0) {
                String name = pending;
                pending = null;
                Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), 1, m -> System.out.println("SHOT saved " + name));
            }
        });
    }
}
