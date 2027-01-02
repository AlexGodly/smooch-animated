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
    /** Slice to show as pointed at (tests only), -1 = follow the mouse. */
    public static int testHover = -1;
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
        float outer = Math.min(width, height) * 0.38f * (0.7f + 0.3f * ease);
        float inner = outer * 0.44f;
        int n = SLICES.length;

        double dx = mx - cx, dy = my - cy;
        hovered = -1;
        if (dx * dx + dy * dy > inner * inner * 0.5) {
            double a = Math.atan2(dx, -dy);   // 0 at the top, clockwise
            if (a < 0) a += Math.PI * 2;
            hovered = (int) Math.floor((a + Math.PI / n) / (Math.PI * 2 / n)) % n;
        }
        if (testHover >= 0) hovered = testHover;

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

        // icon and name inside each petal
        float band = outer - inner;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            boolean hot = i == hovered;
            boolean on = enabled(SLICES[i]);
            float grow = hot ? 1.07f : 1f;
            float r = (inner + band * 0.42f) * grow;
            float sx = (float) Math.sin(a), sy = (float) -Math.cos(a);
            float size = band * (hot ? 0.24f : 0.2f);
            WheelIcons.draw(g, i, cx + sx * r, cy + sy * r - size * 0.15f, size, on ? 1f : 0.35f);
            float rn = (inner + band * 0.8f) * grow;
            float room = (float) (rn * Math.PI * 2 / n) * 0.82f;
            int color = !on ? 0xFF9A8090 : hot ? 0xFFFFFFFF : 0xFFFFDDE8;
            text(g, pretty(NAMES[i]), cx + Math.round(sx * rn), cy + Math.round(sy * rn) - 3, room, hot ? 0.95f : 0.8f, color, true);
        }

        // the middle says what you're pointing at
        String title = hovered >= 0 ? NAMES[hovered] : "Pick a kiss";
        String tip = hovered >= 0 ? (enabled(SLICES[hovered]) ? TIPS[hovered] : "Turned off in settings") : "Point at one";
        float room = (inner - 8) * 2;
        WheelIcons.heart(g, cx, cy - 13, inner * 0.16f, 0xFFFF5C93);
        text(g, pretty(title), cx, cy + 1, room, 1.1f, 0xFFB0245A, false);
        text(g, pretty(tip), cx, cy + 13, room, 0.8f, 0xFF9A5A72, false);
        text(g, pretty("Let go to kiss   ·   Right-click to cancel"), cx, (int) (cy + outer * 1.07f + 10), width, 1f, 0xFFFFE3EC, true);
    }

    /** Centered text, shrunk to fit the width. */
    private void text(GuiGraphics g, Component s, int cx, int y, float room, float scale, int color, boolean shadow) {
        float k = Math.min(scale, room / Math.max(1, font.width(s)));
        g.pose().pushPose();
        g.pose().translate(cx, y, 0);
        g.pose().scale(k, k, 1f);
        g.drawString(font, s, -font.width(s) / 2, -4, color, shadow);
        g.pose().popPose();
    }

    /** The smoother rounded font instead of the blocky one. */
    private static Component pretty(String s) {
        return Component.literal(s).withStyle(st -> st.withFont(new net.minecraft.resources.ResourceLocation("minecraft", "uniform")));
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
