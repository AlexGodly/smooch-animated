package com.alexgodly.smoochanim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;

/** Small client things that are named differently in this Minecraft version. */
public final class ClientCompat {
    private ClientCompat() {}

    public static void rotate(PoseStack ps, Quaternionf q) {
        ps.mulPose(q);
    }
}
