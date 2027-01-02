"""Writes the few files that differ between 1.21.11 and the 26.x releases (common/e*)."""
import os

ROOT = os.path.abspath(os.path.dirname(__file__) + "/..")

ERAS = {
    # name: options
    "e1211": dict(gfx="GuiGraphics", render="render", bg="renderBackground", mouse_args=True, text="drawString",
                  tex="dynamic", poll="window", rotate="mulPose", overlay="displayClientMessage"),
    "e261": dict(gfx="GuiGraphicsExtractor", render="extractRenderState", bg="extractBackground", mouse_args=True, text="text",
                 tex="dynamic", poll="window", rotate="mulPose", overlay="sendOverlayMessage"),
    "e262": dict(gfx="GuiGraphicsExtractor", render="extractRenderState", bg="extractBackground", mouse_args=True, text="text",
                 tex="dynamic", poll="window", rotate="mulPose", overlay="sendOverlayMessage", gui=True),
    "e263": dict(gfx="GuiGraphicsExtractor", render="extractRenderState", bg="extractBackground", mouse_args=True, text="text",
                 tex="dynamic", poll="plain", rotate="rotate", overlay="sendOverlayMessage", gui=True),
    "e264": dict(gfx="GuiGraphicsExtractor", render="extractRenderState", bg="extractBackground", mouse_args=False, text="text",
                 tex="provider", poll="plain", rotate="rotate", overlay="sendOverlayMessage", gui=True),
}

COMPAT = '''package com.alexgodly.smoochanim;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Small things that are named differently in this Minecraft version. */
public final class Compat {
    private Compat() {}

    /** A message above the hotbar. */
    public static void overlay(ServerPlayer player, Component msg) {
        @OVERLAY@
    }
}
'''

CLIENT_COMPAT = '''package com.alexgodly.smoochanim.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.joml.Quaternionf;

/** Small client things that are named differently in this Minecraft version. */
public final class ClientCompat {
    private ClientCompat() {}

    public static void rotate(PoseStack ps, Quaternionf q) {
        ps.@ROTATE@(q);
    }

    public static Screen screen(Minecraft mc) {
        return mc.@SCREEN@;
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        mc.@SETSCREEN@(screen);
    }
}
'''

SCREEN = '''package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.@GFX@;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
@TEXIMPORTS@
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

import java.util.concurrent.CompletableFuture;

/**
 * Hold the wheel key, point the mouse at a kiss and let go. Pink petals, hearts in the middle.
 * The petals and icons are painted by {@link WheelArt} and shown as textures.
 */
public class KissWheelScreen extends Screen {
    private final InputConstants.Key key;
    /** Stays open without the key held (used to take screenshots of it). */
    public static boolean pinned;
    /** Slice to show as pointed at (tests only), -1 = follow the mouse. */
    public static int testHover = -1;
    private int hovered = -1;
    private final long opened;

    // the painted wheel, kept between openings
    private static WheelArt.Art art;
    private static CompletableFuture<WheelArt.Art> painting;
    private static long paintingKey;
    private static Identifier baseTex;
    private static final Identifier[] hotTex = new Identifier[WheelArt.SLICES.length];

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
        if (!keyDown()) choose();
    }

    private boolean keyDown() {
@POLL@
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (key.getType() == InputConstants.Type.MOUSE && event.button() == key.getValue()) return true;
        if (event.button() == 0) {
            choose();
            return true;
        }
        if (event.button() == 1) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (!pinned && key.getType() == InputConstants.Type.MOUSE && event.button() == key.getValue()) {
            choose();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!pinned && key.getType() != InputConstants.Type.MOUSE && event.key() == key.getValue()) {
            choose();
            return true;
        }
        return super.keyReleased(event);
    }

    private void choose() {
        int h = hovered;
        onClose();
        if (h < 0) return;
        int what = WheelArt.SLICES[h];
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
    public void @BG@(@GFX@ g@MOUSEPARAMS@) {
        // soft pink glow instead of the usual dark background
        g.fillGradient(0, 0, width, height, 0x30FF6E9A, 0x60401020);
    }

    @Override
    public void @RENDER@(@GFX@ g@MOUSEPARAMS@) {
@MOUSEVARS@
        float open = Math.min(1f, (System.currentTimeMillis() - opened) / 160f);
        float ease = 1f - (1f - open) * (1f - open) * (1f - open);
        int cx = width / 2, cy = height / 2;
        float outer = Math.min(width, height) * 0.38f;
        float grow = 0.7f + 0.3f * ease;
        float inner = WheelArt.inner(outer) * grow;

        hovered = WheelArt.hovered((mx - cx) / grow, (my - cy) / grow, outer);
        if (testHover >= 0) hovered = testHover;

        int n = WheelArt.SLICES.length;
        boolean[] on = new boolean[n];
        for (int i = 0; i < n; i++) on[i] = enabled(WheelArt.SLICES[i]);
        float px = (float) Minecraft.getInstance().getWindow().getGuiScale();
        WheelArt.Art a = art(outer, px, on);

        if (a != null) {
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().scale(grow / a.px, grow / a.px);
            int h = a.base.w / 2;
            g.blit(baseTex, -h, -h, h, h, 0f, 1f, 0f, 1f);
            if (hovered >= 0) {
                WheelArt.Layer l = a.hot[hovered];
                g.blit(hotTex[hovered], l.x - h, l.y - h, l.x - h + l.w, l.y - h + l.h, 0f, 1f, 0f, 1f);
            }
            g.pose().popMatrix();
        }

        // the names, under each icon
        for (int i = 0; i < n; i++) {
            boolean hot = i == hovered;
            float[] at = WheelArt.labelAt(i, outer, hot);
            int color = !on[i] ? 0xFF9A8090 : hot ? 0xFFFFFFFF : 0xFFFFDDE8;
            text(g, pretty(WheelArt.NAMES[i]), cx + at[0] * grow, cy + at[1] * grow, at[2] * grow, (hot ? 1.15f : 1f) * grow, color, true);
        }

        // the middle says what you're pointing at
        String title = hovered >= 0 ? WheelArt.NAMES[hovered] : "Pick a kiss";
        String tip = hovered >= 0 ? (on[hovered] ? WheelArt.TIPS[hovered] : "Turned off in settings") : "Point at one";
        float room = (inner - 10) * 1.6f;
        text(g, pretty(title), cx, cy + 1 * grow, room, 1.1f * grow, 0xFFB0245A, false);
        text(g, pretty(tip), cx, cy + 13 * grow, room, 0.8f * grow, 0xFF9A5A72, false);
        text(g, pretty("Let go to kiss   \\u00b7   Right-click to cancel"), cx, cy + outer * WheelArt.HOT_GROW * grow + 10, width, 1f, 0xFFFFE3EC, true);
    }

    /** The painted wheel for this size, painting it in the background the first time. */
    private static WheelArt.Art art(float outer, float px, boolean[] on) {
        long k = WheelArt.key(outer, px, on);
        if (art != null && art.key == k) return art;
        if (painting == null || paintingKey != k) {
            paintingKey = k;
            painting = CompletableFuture.supplyAsync(() -> WheelArt.build(outer, px, on));
        }
        if (!painting.isDone()) return null;
        WheelArt.Art done = painting.getNow(null);
        painting = null;
        if (done == null) return null;
        upload(done);
        art = done;
        return art;
    }

    private static NativeImage image(WheelArt.Layer l) {
        NativeImage img = new NativeImage(l.w, l.h, false);
        for (int y = 0; y < l.h; y++) {
            for (int x = 0; x < l.w; x++) img.setPixel(x, y, l.argb[y * l.w + x]);
        }
        return img;
    }

    private static void upload(WheelArt.Art a) {
        var textures = Minecraft.getInstance().getTextureManager();
        if (baseTex != null) textures.release(baseTex);
        for (Identifier id : hotTex) if (id != null) textures.release(id);
        baseTex = Smooch.id("wheel/base");
        put(baseTex, "base", a.base);
        for (int i = 0; i < a.hot.length; i++) {
            hotTex[i] = Smooch.id("wheel/hot_" + i);
            put(hotTex[i], "hot_" + i, a.hot[i]);
        }
    }

    private static void put(Identifier id, String name, WheelArt.Layer l) {
@PUT@
    }

    /** Centered text, shrunk to fit the width. */
    private void text(@GFX@ g, Component s, float cx, float y, float room, float scale, int color, boolean shadow) {
        float k = Math.min(scale, room / Math.max(1, font.width(s)));
        g.pose().pushMatrix();
        g.pose().translate(cx, y);
        g.pose().scale(k, k);
        g.@TEXT@(font, s, -font.width(s) / 2, -4, color, shadow);
        g.pose().popMatrix();
    }

    /** The smoother rounded font instead of the blocky one. */
    private static Component pretty(String s) {
        return Component.literal(s).withStyle(st -> st.withFont(new FontDescription.Resource(Identifier.withDefaultNamespace("uniform"))));
    }
}
'''


def main():
    for era, o in ERAS.items():
        base = f"{ROOT}/common/{era}/com/alexgodly/smoochanim"
        os.makedirs(base + "/client", exist_ok=True)
        overlay = "player.displayClientMessage(msg, true);" if o["overlay"] == "displayClientMessage" else "player.sendOverlayMessage(msg);"
        open(base + "/Compat.java", "w").write(COMPAT.replace("@OVERLAY@", overlay))
        gui = o.get("gui", False)
        open(base + "/client/ClientCompat.java", "w").write(CLIENT_COMPAT.replace("@ROTATE@", o["rotate"])
                                                          .replace("@SCREEN@", "gui.screen()" if gui else "screen")
                                                          .replace("@SETSCREEN@", "gui.setScreen" if gui else "setScreen"))
        if o["poll"] == "window":
            poll = ("        var window = Minecraft.getInstance().getWindow();\n"
                    "        if (key.getType() == InputConstants.Type.MOUSE) {\n"
                    "            return org.lwjgl.glfw.GLFW.glfwGetMouseButton(window.handle(), key.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS;\n"
                    "        }\n"
                    "        return InputConstants.isKeyDown(window, key.getValue());")
        else:
            poll = ("        // mouse buttons are handled in mouseReleased\n"
                    "        if (key.getType() == InputConstants.Type.MOUSE) return true;\n"
                    "        return InputConstants.isKeyDown(key.getValue());")
        if o["tex"] == "dynamic":
            teximports = "import net.minecraft.client.renderer.texture.DynamicTexture;"
            put = ('        Minecraft.getInstance().getTextureManager().register(id,\n'
                   '                new DynamicTexture(() -> "smooch_animated wheel " + name, image(l)));')
        else:
            teximports = ("import net.minecraft.client.renderer.texture.ExternalTextureProvider;\n"
                          "import net.minecraft.client.renderer.texture.TextureResources;")
            put = ('        TextureResources res = TextureResources.from2dImage(() -> "smooch_animated wheel " + name, image(l));\n'
                   '        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(res));')
        s = SCREEN
        rep = {"@GFX@": o["gfx"], "@RENDER@": o["render"], "@BG@": o["bg"], "@TEXT@": o["text"],
               "@MOUSEPARAMS@": ", int mx, int my, float partial" if o["mouse_args"] else "",
               "@MOUSEVARS@": "" if o["mouse_args"] else "        int mx = g.mouseX(), my = g.mouseY();",
               "@POLL@": poll, "@TEXIMPORTS@": teximports, "@PUT@": put}
        for k, v in rep.items():
            s = s.replace(k, v)
        s = s.replace("\n\n        float open", "\n        float open") if o["mouse_args"] else s
        open(base + "/client/KissWheelScreen.java", "w").write(s)
        print("wrote", era)


if __name__ == "__main__":
    main()
