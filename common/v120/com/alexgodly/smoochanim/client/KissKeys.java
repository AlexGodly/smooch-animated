package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** All the kiss keys: random kiss, favorite kiss, one per animation and blow a kiss. */
public final class KissKeys {
    public static final String CATEGORY = "key.categories.smooch_animated";
    public static final KeyMapping RANDOM = new KeyMapping("key.smooch_animated.kiss", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
    public static final KeyMapping FAVORITE = new KeyMapping("key.smooch_animated.favorite", InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY);
    public static final KeyMapping BLOW = new KeyMapping("key.smooch_animated.blow", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
    public static final KeyMapping[] EACH = new KeyMapping[Kisses.COUNT];

    static {
        for (int i = 0; i < Kisses.COUNT; i++) {
            EACH[i] = new KeyMapping("key.smooch_animated.kiss." + Kisses.KEYS[i], InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY);
        }
    }

    /** Sends an action to the server: set by the loader. Returns false if the server doesn't have the mod. */
    public interface Sender {
        boolean send(int action, int a, int b);
    }

    public static Sender SEND = (action, a, b) -> false;
    private static Object lastConnection;

    private KissKeys() {}

    public static List<KeyMapping> all() {
        List<KeyMapping> list = new ArrayList<>();
        list.add(RANDOM);
        list.add(FAVORITE);
        list.add(BLOW);
        for (KeyMapping k : EACH) list.add(k);
        return list;
    }

    public static void tick(Minecraft mc) {
        Object conn = mc.getConnection();
        if (conn != lastConnection) {
            lastConnection = conn;
            if (conn != null) sendPrefs();
            else KissAnim.clear();
        }
        if (mc.player == null) return;
        while (RANDOM.consumeClick()) SEND.send(Smooch.ACTION_KISS, -1, 0);
        while (FAVORITE.consumeClick()) SEND.send(Smooch.ACTION_KISS, SmoochConfig.get().favoriteKiss, 0);
        while (BLOW.consumeClick()) SEND.send(Smooch.ACTION_BLOW, 0, 0);
        for (int i = 0; i < EACH.length; i++) {
            while (EACH[i].consumeClick()) SEND.send(Smooch.ACTION_KISS, i, 0);
        }
    }

    /** Tells the server which kiss is our favorite and whether crouch-kissing uses it. */
    public static void sendPrefs() {
        SmoochConfig cfg = SmoochConfig.get();
        SEND.send(Smooch.ACTION_PREFS, cfg.favoriteKiss, cfg.crouchUsesFavorite ? 1 : 0);
    }
}
