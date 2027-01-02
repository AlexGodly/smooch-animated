package com.alexgodly.smoochanim.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/** Smooth drawn icons for the kiss wheel: hearts, lips, faces and hands made of shapes, no textures. */
final class WheelIcons {
    private WheelIcons() {}

    private static final int HEART = 0xFFFF3D7F, HEART_LIGHT = 0xFFFF8DB3, HEART_DARK = 0xFFD81B5E;
    private static final int LIPS = 0xFFE8265E, LIPS_LIGHT = 0xFFFF7AA5, LIPS_LINE = 0xFF8E0F38;
    private static final int SKIN = 0xFFFFD7BE, SKIN_DARK = 0xFFF2B494, HAIR = 0xFF7A4A3A, EYE = 0xFF5A2A3A, WHITE = 0xFFFFFFFF;

    private static BufferBuilder b;
    private static Matrix4f m;
    private static float ox, oy, sc, alpha;

    /** Icon i centred on (cx, cy), about 2*size wide. */
    static void draw(GuiGraphics g, int i, float cx, float cy, float size, float a) {
        begin(g, cx, cy, size, a);
        switch (i) {
            case 0: surprise(); break;
            case 1: lips(0, 0, 1f); break;
            case 2: hug(); break;
            case 3: cheek(); break;
            case 4: dip(); break;
            case 5: faceHold(); break;
            case 6: forehead(); break;
            case 7: blow(); break;
            default: break;
        }
        end();
    }

    /** A plain heart, size = half its width. */
    static void heart(GuiGraphics g, float cx, float cy, float size, int color) {
        begin(g, cx, cy, size, 1f);
        heart(0, 0, 1f, color, lighter(color));
        end();
    }

    // ---- the icons, drawn in a -1..1 box ----

    private static void surprise() {
        heart(0, 0.05f, 0.95f, HEART, HEART_LIGHT);
        sparkle(0.78f, -0.72f, 0.26f, WHITE);
        sparkle(-0.82f, -0.5f, 0.18f, 0xFFFFE08A);
        sparkle(0.7f, 0.62f, 0.15f, WHITE);
        // a little question mark in the heart
        arc(0f, -0.12f, 0.24f, -2.4f, 1.2f, 0.11f, WHITE);
        rect(-0.055f, 0.1f, 0.055f, 0.3f, WHITE);
        circle(0f, 0.45f, 0.07f, WHITE);
    }

    private static void lips(float x, float y, float s) {
        // upper lip: two soft bumps
        ellipse(x - 0.36f * s, y - 0.12f * s, 0.42f * s, 0.26f * s, -0.25f, LIPS);
        ellipse(x + 0.36f * s, y - 0.12f * s, 0.42f * s, 0.26f * s, 0.25f, LIPS);
        ellipse(x, y - 0.02f * s, 0.75f * s, 0.18f * s, 0f, LIPS);
        // lower lip: one fuller curve
        ellipse(x, y + 0.2f * s, 0.62f * s, 0.3f * s, 0f, LIPS);
        ellipse(x, y + 0.27f * s, 0.34f * s, 0.11f * s, 0f, LIPS_LIGHT);
        // the line between them
        ellipse(x, y + 0.04f * s, 0.7f * s, 0.035f * s, 0f, LIPS_LINE);
        ellipse(x - 0.3f * s, y - 0.2f * s, 0.12f * s, 0.06f * s, -0.3f, LIPS_LIGHT);
    }

    private static void hug() {
        heart(-0.28f, -0.08f, 0.68f, 0xFFFF9FC0, 0xFFFFD0E0);
        heart(0.28f, 0.1f, 0.68f, HEART, HEART_LIGHT);
    }

    private static void cheek() {
        face(0f, 0.08f, 0.78f);
        // eyes closed happily and a smile
        arc(-0.27f, 0f, 0.12f, -2.6f, -0.5f, 0.05f, EYE);
        arc(0.27f, 0f, 0.12f, -2.6f, -0.5f, 0.05f, EYE);
        arc(0f, 0.18f, 0.24f, 0.5f, 2.6f, 0.055f, EYE);
        // blush and a kiss mark on the cheek
        ellipse(-0.42f, 0.22f, 0.13f, 0.08f, 0f, 0x90FF6F9A);
        lips(0.42f, 0.24f, 0.28f);
        heart(0.72f, -0.62f, 0.26f, HEART, HEART_LIGHT);
    }

    private static void dip() {
        // a swooping arrow
        arc(0f, -0.35f, 0.72f, 0.35f, 2.8f, 0.14f, 0xFFFFE3EC);
        tri(0.62f, -0.1f, 0.95f, -0.32f, 0.9f, 0.08f, 0xFFFFE3EC);
        heart(-0.1f, -0.52f, 0.42f, HEART, HEART_LIGHT);
    }

    private static void faceHold() {
        face(0f, 0.05f, 0.62f);
        arc(-0.2f, 0f, 0.09f, -2.6f, -0.5f, 0.045f, EYE);
        arc(0.2f, 0f, 0.09f, -2.6f, -0.5f, 0.045f, EYE);
        lips(0f, 0.3f, 0.22f);
        // two hands cupping the cheeks
        hand(-0.72f, 0.25f, 0.55f, 0.45f);
        hand(0.72f, 0.25f, 0.55f, -0.45f);
    }

    private static void forehead() {
        face(0f, 0.2f, 0.66f);
        // hair on top
        ellipse(0f, -0.22f, 0.62f, 0.3f, 0f, HAIR);
        arc(-0.22f, 0.16f, 0.1f, -2.6f, -0.5f, 0.045f, EYE);
        arc(0.22f, 0.16f, 0.1f, -2.6f, -0.5f, 0.045f, EYE);
        arc(0f, 0.34f, 0.18f, 0.5f, 2.6f, 0.045f, EYE);
        // the kiss on the forehead
        lips(0f, -0.62f, 0.32f);
        heart(0.55f, -0.8f, 0.2f, HEART, HEART_LIGHT);
    }

    private static void blow() {
        hand(-0.4f, 0.35f, 0.95f, 0.7f);
        heart(0.1f, -0.15f, 0.26f, HEART, HEART_LIGHT);
        heart(0.42f, -0.48f, 0.34f, HEART, HEART_LIGHT);
        heart(0.78f, -0.82f, 0.2f, 0xFFFF9FC0, 0xFFFFD0E0);
    }

    // ---- building blocks ----

    private static void face(float x, float y, float r) {
        circle(x, y, r, SKIN);
        ellipse(x + r * 0.35f, y + r * 0.35f, r * 0.55f, r * 0.45f, 0.6f, SKIN_DARK & 0x60FFFFFF);
    }

    private static void hand(float x, float y, float s, float tilt) {
        ellipse(x, y, 0.44f * s, 0.61f * s, tilt, SKIN_DARK);   // outline so it stands out from a face
        ellipse(x, y, 0.38f * s, 0.55f * s, tilt, SKIN);
        for (int f = 0; f < 4; f++) {
            float fx = x + (f - 1.5f) * 0.17f * s * (float) Math.cos(tilt) - 0.5f * s * (float) Math.sin(tilt);
            float fy = y - 0.5f * s * (float) Math.cos(tilt) - (f - 1.5f) * 0.17f * s * (float) Math.sin(tilt);
            ellipse(fx, fy, 0.08f * s, 0.24f * s, tilt, SKIN);
        }
        ellipse(x + 0.35f * s * (float) Math.cos(tilt), y - 0.05f * s, 0.09f * s, 0.2f * s, tilt + 0.8f, SKIN_DARK);
    }

    /** Heart shape from the classic curve; s = half width. */
    private static void heart(float x, float y, float s, int color, int shine) {
        int n = 48;
        float px = 0, py = 0;
        float[] xs = new float[n + 1], ys = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            double t = Math.PI * 2 * i / n;
            double hx = 16 * Math.pow(Math.sin(t), 3);
            double hy = -(13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t));
            xs[i] = x + (float) hx / 16f * s;
            ys[i] = y + (float) hy / 16f * s + 0.1f * s;
        }
        for (int i = 0; i < n; i++) tri(x, y, xs[i], ys[i], xs[i + 1], ys[i + 1], color);
        ellipse(x - 0.42f * s, y - 0.38f * s, 0.2f * s, 0.12f * s, -0.6f, shine);
    }

    private static void sparkle(float x, float y, float s, int color) {
        tri(x, y - s, x + s * 0.22f, y, x - s * 0.22f, y, color);
        tri(x, y + s, x + s * 0.22f, y, x - s * 0.22f, y, color);
        tri(x - s, y, x, y - s * 0.22f, x, y + s * 0.22f, color);
        tri(x + s, y, x, y - s * 0.22f, x, y + s * 0.22f, color);
    }

    private static void circle(float x, float y, float r, int color) {
        ellipse(x, y, r, r, 0f, color);
    }

    private static void ellipse(float x, float y, float rx, float ry, float rot, int color) {
        int n = 32;
        float c = (float) Math.cos(rot), s = (float) Math.sin(rot);
        float lx = x + rx * c, ly = y + rx * s;
        for (int i = 1; i <= n; i++) {
            double t = Math.PI * 2 * i / n;
            float ex = (float) Math.cos(t) * rx, ey = (float) Math.sin(t) * ry;
            float nx = x + ex * c - ey * s, ny = y + ex * s + ey * c;
            tri(x, y, lx, ly, nx, ny, color);
            lx = nx;
            ly = ny;
        }
    }

    /** A thick arc; angles in radians, 0 = right, clockwise on screen. */
    private static void arc(float x, float y, float r, float a0, float a1, float w, int color) {
        int n = 24;
        for (int i = 0; i < n; i++) {
            float t0 = a0 + (a1 - a0) * i / n, t1 = a0 + (a1 - a0) * (i + 1) / n;
            float ix0 = x + (float) Math.cos(t0) * (r - w / 2), iy0 = y + (float) Math.sin(t0) * (r - w / 2);
            float ox0 = x + (float) Math.cos(t0) * (r + w / 2), oy0 = y + (float) Math.sin(t0) * (r + w / 2);
            float ix1 = x + (float) Math.cos(t1) * (r - w / 2), iy1 = y + (float) Math.sin(t1) * (r - w / 2);
            float ox1 = x + (float) Math.cos(t1) * (r + w / 2), oy1 = y + (float) Math.sin(t1) * (r + w / 2);
            tri(ix0, iy0, ox0, oy0, ox1, oy1, color);
            tri(ix0, iy0, ox1, oy1, ix1, iy1, color);
        }
        circle(x + (float) Math.cos(a0) * r, y + (float) Math.sin(a0) * r, w / 2, color);
        circle(x + (float) Math.cos(a1) * r, y + (float) Math.sin(a1) * r, w / 2, color);
    }

    private static void rect(float x0, float y0, float x1, float y1, int color) {
        tri(x0, y0, x1, y0, x1, y1, color);
        tri(x0, y0, x1, y1, x0, y1, color);
    }

    private static int lighter(int c) {
        int r = Math.min(255, ((c >> 16) & 255) + 70), g = Math.min(255, ((c >> 8) & 255) + 70), bl = Math.min(255, (c & 255) + 70);
        return (c & 0xFF000000) | (r << 16) | (g << 8) | bl;
    }

    // ---- drawing ----

    private static void begin(GuiGraphics g, float cx, float cy, float size, float a) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        m = g.pose().last().pose();
        b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        ox = cx;
        oy = cy;
        sc = size;
        alpha = a;
    }

    private static void end() {
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void tri(float x0, float y0, float x1, float y1, float x2, float y2, int c) {
        v(x0, y0, c);
        v(x1, y1, c);
        v(x2, y2, c);
    }

    private static void v(float x, float y, int c) {
        int a = (int) (((c >>> 24) & 255) * alpha);
        b.vertex(m, ox + x * sc, oy + y * sc, 0).color((c >> 16) & 255, (c >> 8) & 255, c & 255, a).endVertex();
    }
}
