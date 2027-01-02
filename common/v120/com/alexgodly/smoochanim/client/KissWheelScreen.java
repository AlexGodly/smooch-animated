package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * Hold the wheel key, point the mouse at a kiss and let go. Pink petals, hearts in the middle.
 * The icons are drawn here in code, pixel by pixel.
 */
public class KissWheelScreen extends Screen {
    /** What each slice does: -1 random kiss, 0..COUNT-1 that kiss, BLOW blow a kiss. */
    private static final int[] SLICES = {-1, Kisses.SWEET, Kisses.HUG, Kisses.CHEEK, Kisses.DIP, Kisses.FACE_HOLD, Kisses.FOREHEAD, Kisses.BLOW};
    private static final String[] NAMES = {"Surprise me", "Sweet kiss", "Hug kiss", "Cheek kiss", "Dip kiss", "Face hold", "Forehead kiss", "Blow a kiss"};
    private static final String[] TIPS = {"A random kiss", "Lips meet, on tiptoe", "Arms around each other", "A peck on the cheek",
            "Lower them back slowly", "Hands on their face", "A kiss on the forehead", "Send one from afar"};

    // colors (ARGB)
    private static final int PETAL = 0xC8451A35;
    private static final int PETAL_EDGE = 0xE0FFB7CF;
    private static final int PETAL_HOT = 0xF0FF5C93;
    private static final int PETAL_HOT_IN = 0xF0FF8FB4;
    private static final int PETAL_OFF = 0x90302028;
    private static final int CENTER = 0xE8FFF0F5;
    private static final int CENTER_RING = 0xFFFF7AA2;

    private final InputConstants.Key key;
    /** Stays open without the key held (used to take screenshots of it). */
    public static boolean pinned;
    private int hovered = -1;
    private float open;   // 0..1 opening animation
    private long opened;

    public KissWheelScreen(InputConstants.Key key) {
        super(Component.translatable("screen.smooch_animated.wheel"));
        this.key = key;
        this.opened = System.currentTimeMillis();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (pinned) return;
        // let go of the key: do it
        long window = Minecraft.getInstance().getWindow().getWindow();
        boolean down = key.getType() == InputConstants.Type.MOUSE
                ? org.lwjgl.glfw.GLFW.glfwGetMouseButton(window, key.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                : InputConstants.isKeyDown(window, key.getValue());
        if (!down) choose();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            choose();
            return true;
        }
        if (button == 1) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean keyReleased(int keyCode, int scan, int mods) {
        if (key.getType() == InputConstants.Type.KEYSYM && keyCode == key.getValue()) {
            choose();
            return true;
        }
        return super.keyReleased(keyCode, scan, mods);
    }

    private void choose() {
        int h = hovered;
        onClose();
        if (h < 0) return;
        int what = SLICES[h];
        if (!enabled(what)) return;
        if (what == Kisses.BLOW) KissKeys.SEND.send(Smooch.ACTION_BLOW, 0, 0);
        else KissKeys.SEND.send(Smooch.ACTION_KISS, what, 0);
    }

    private static boolean enabled(int what) {
        SmoochConfig cfg = SmoochConfig.get();
        if (what == Kisses.BLOW) return cfg.blowKiss;
        return what < 0 || cfg.enabled(what);
    }

    @Override
    public void renderBackground(GuiGraphics g) {
        // soft pink glow instead of the usual dark background
        g.fillGradient(0, 0, width, height, 0x30FF6E9A, 0x60401020);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        open = Math.min(1f, (System.currentTimeMillis() - opened) / 160f);
        float ease = 1f - (1f - open) * (1f - open) * (1f - open);
        int cx = width / 2, cy = height / 2;
        float outer = Math.min(width, height) * 0.36f * (0.7f + 0.3f * ease);
        float inner = outer * 0.38f;
        int n = SLICES.length;

        double dx = mx - cx, dy = my - cy;
        hovered = -1;
        if (dx * dx + dy * dy > inner * inner * 0.5) {
            double a = Math.atan2(dx, -dy);   // 0 at the top, clockwise
            if (a < 0) a += Math.PI * 2;
            hovered = (int) Math.floor((a + Math.PI / n) / (Math.PI * 2 / n)) % n;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        float gapAngle = 0.03f;
        for (int i = 0; i < n; i++) {
            float a0 = (float) (Math.PI * 2 * (i - 0.5) / n) + gapAngle;
            float a1 = (float) (Math.PI * 2 * (i + 0.5) / n) - gapAngle;
            boolean hot = i == hovered;
            boolean on = enabled(SLICES[i]);
            float ro = hot ? outer * 1.07f : outer;
            int cOut = !on ? PETAL_OFF : hot ? PETAL_HOT : PETAL;
            int cIn = !on ? PETAL_OFF : hot ? PETAL_HOT_IN : 0xC8652A4A;
            ring(b, m, cx, cy, inner, ro, a0, a1, cIn, cOut);
            ring(b, m, cx, cy, ro - 1.5f, ro, a0, a1, PETAL_EDGE, PETAL_EDGE);   // light edge
        }
        // the center: a soft white disc with a pink ring
        ring(b, m, cx, cy, 0, inner - 4, 0, (float) Math.PI * 2, CENTER, CENTER);
        ring(b, m, cx, cy, inner - 4, inner - 2, 0, (float) Math.PI * 2, CENTER_RING, CENTER_RING);
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        // icons and names on the petals
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            float r = (inner + outer) / 2f * (i == hovered ? 1.04f : 1f);
            int ix = cx + (int) (Math.sin(a) * r);
            int iy = cy - (int) (Math.cos(a) * r);
            int scale = outer > 110 ? 3 : 2;
            WheelIcons.draw(g, i, ix, iy - 6, scale, enabled(SLICES[i]) ? 1f : 0.35f);
            String name = NAMES[i];
            int color = !enabled(SLICES[i]) ? 0xFF8A7080 : i == hovered ? 0xFFFFFFFF : 0xFFFFD6E4;
            g.drawString(font, name, ix - font.width(name) / 2, iy + 6 * scale - 2, color, true);
        }

        // the middle says what you're pointing at
        String title = hovered >= 0 ? NAMES[hovered] : "Pick a kiss";
        String tip = hovered >= 0 ? (enabled(SLICES[hovered]) ? TIPS[hovered] : "Turned off in settings") : "Let go to cancel";
        WheelIcons.heart(g, cx, cy - 14, 2, 0xFFFF5C93);
        g.drawString(font, title, cx - font.width(title) / 2, cy + 2, 0xFFB0245A, false);
        g.pose().pushPose();
        g.pose().translate(cx, cy + 14, 0);
        g.pose().scale(0.75f, 0.75f, 1f);
        g.drawString(font, tip, -font.width(tip) / 2, 0, 0xFF9A5A72, false);
        g.pose().popPose();
        String hint = "Let go to kiss · Right-click to cancel";
        g.drawString(font, hint, cx - font.width(hint) / 2, (int) (cy + outer * 1.07f + 10), 0xFFFFE3EC, true);
    }

    /** A piece of a ring between two angles (0 at the top, clockwise), made of triangles. */
    private static void ring(BufferBuilder b, Matrix4f m, float cx, float cy, float r0, float r1, float a0, float a1, int cIn, int cOut) {
        int steps = Math.max(2, (int) ((a1 - a0) / 0.08f));
        for (int s = 0; s < steps; s++) {
            float t0 = a0 + (a1 - a0) * s / steps;
            float t1 = a0 + (a1 - a0) * (s + 1) / steps;
            float x00 = cx + Mth.sin(t0) * r0, y00 = cy - Mth.cos(t0) * r0;
            float x01 = cx + Mth.sin(t0) * r1, y01 = cy - Mth.cos(t0) * r1;
            float x10 = cx + Mth.sin(t1) * r0, y10 = cy - Mth.cos(t1) * r0;
            float x11 = cx + Mth.sin(t1) * r1, y11 = cy - Mth.cos(t1) * r1;
            v(b, m, x00, y00, cIn); v(b, m, x11, y11, cOut); v(b, m, x01, y01, cOut);
            v(b, m, x00, y00, cIn); v(b, m, x10, y10, cIn); v(b, m, x11, y11, cOut);
        }
    }

    private static void v(BufferBuilder b, Matrix4f m, float x, float y, int argb) {
        b.vertex(m, x, y, 0).color((argb >> 16) & 255, (argb >> 8) & 255, argb & 255, (argb >>> 24) & 255).endVertex();
    }
}
