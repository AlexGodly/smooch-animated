package com.alexgodly.smoochanim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Quaternionf;

/** Small client things that are named differently in this Minecraft version. */
public final class ClientCompat {
    private ClientCompat() {}

    public static void rotate(PoseStack ps, Quaternionf q) {
        ps.mulPose(q);
    }

    public static Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        mc.gui.setScreen(screen);
    }
}
