package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** All the kiss keys: random kiss, favorite kiss, one per animation, blow a kiss and the kiss wheel. */
public final class KissKeys {
    public static KeyMapping RANDOM, FAVORITE, BLOW, WHEEL;
    public static final KeyMapping[] EACH = new KeyMapping[Kisses.COUNT];

    /** Sends an action to the server: set by the loader. Returns false if the server doesn't have the mod. */
    public interface Sender {
        boolean send(int action, int a, int b);
    }

    public static Sender SEND = (action, a, b) -> false;
    private static Object lastConnection;

    private KissKeys() {}

    /** Makes the keys. keyboard is the key type for normal keys (its name changed between versions). */
    public static List<KeyMapping> create(KeyMapping.Category category, InputConstants.Type keyboard) {
        RANDOM = new KeyMapping("key.smooch_animated.kiss", keyboard, 75 /* K */, category);
        FAVORITE = new KeyMapping("key.smooch_animated.favorite", keyboard, -1, category);
        BLOW = new KeyMapping("key.smooch_animated.blow", keyboard, 74 /* J */, category);
        WHEEL = new KeyMapping("key.smooch_animated.wheel", keyboard, 82 /* R */, category);
        for (int i = 0; i < Kisses.COUNT; i++) {
            EACH[i] = new KeyMapping("key.smooch_animated.kiss." + Kisses.KEYS[i], keyboard, -1, category);
        }
        List<KeyMapping> list = new ArrayList<>();
        list.add(WHEEL);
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
        if (mc.player == null || WHEEL == null) return;
        while (WHEEL.consumeClick()) {
            if (ClientCompat.screen(mc) == null) ClientCompat.setScreen(mc, new KissWheelScreen(InputConstants.getKey(WHEEL.saveString())));
        }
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
