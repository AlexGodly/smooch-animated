package com.alexgodly.smoochanim;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class SmoochConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file;

    public enum CooldownMode { PER_PLAYER, PER_PAIR }

    public static class EffectEntry {
        public String id;
        public boolean enabled = true;
        public int seconds = 20;
        public int level = 1;

        public EffectEntry() {}

        EffectEntry(String id, int seconds) {
            this.id = id;
            this.seconds = seconds;
        }
    }

    public boolean kissByCrouching = true;
    public boolean kissByKeybind = true;
    public double reach = 3.0;
    public boolean heartsOnKiss = true;
    public boolean heartsWhileHolding = true;
    public boolean sounds = true;
    public boolean cooldownEnabled = true;
    public int cooldownSeconds = 300;
    public CooldownMode cooldownMode = CooldownMode.PER_PLAYER;
    public List<EffectEntry> effects = defaultEffects();

    // Animations
    public boolean sweetKiss = true;
    public boolean hugKiss = true;
    public boolean cheekKiss = true;
    public boolean dipKiss = true;
    public boolean faceHoldKiss = true;
    public boolean foreheadKiss = true;
    /** Kissing each other at the same moment plays a special kiss. */
    public boolean togetherKiss = true;
    public double animationSeconds = 2.5;
    public boolean blowKiss = true;
    public double blowReach = 24.0;
    public boolean blowKissEffects = false;
    // This player's own choices (client side)
    public int favoriteKiss = Kisses.SWEET;
    public boolean crouchUsesFavorite = false;
    public boolean smoothCamera = true;
    public boolean showAnimations = true;

    public boolean enabled(int style) {
        switch (style) {
            case Kisses.SWEET: return sweetKiss;
            case Kisses.HUG: return hugKiss;
            case Kisses.CHEEK: return cheekKiss;
            case Kisses.DIP: return dipKiss;
            case Kisses.FACE_HOLD: return faceHoldKiss;
            case Kisses.FOREHEAD: return foreheadKiss;
            default: return false;
        }
    }

    public int animationTicks() {
        return (int) Math.round(animationSeconds * 20);
    }

    private static SmoochConfig instance;

    public static void init(Path configDir) {
        file = configDir.resolve("smooch_animated.json");
        load();
    }

    public static SmoochConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static List<EffectEntry> defaultEffects() {
        List<EffectEntry> list = new ArrayList<>();
        for (String id : new String[]{"regeneration", "absorption", "resistance", "strength", "speed", "haste",
                "jump_boost", "health_boost", "fire_resistance", "water_breathing", "night_vision", "luck",
                "slow_falling", "hero_of_the_village"}) {
            list.add(new EffectEntry("minecraft:" + id, 20));
        }
        list.add(new EffectEntry("minecraft:saturation", 1));
        return list;
    }

    public static void load() {
        SmoochConfig cfg = null;
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                cfg = GSON.fromJson(r, SmoochConfig.class);
            } catch (Exception e) {
                Smooch.LOGGER.warn("Couldn't read {}, using defaults: {}", file, e.getMessage());
            }
        }
        if (cfg == null) cfg = new SmoochConfig();
        cfg.sanitize();
        instance = cfg;
        save();
    }

    /** Called after the settings are saved (the client sends its kiss choices to the server). */
    public static Runnable ON_SAVE;

    public static void save() {
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(instance, w);
            }
            if (ON_SAVE != null) ON_SAVE.run();
        } catch (IOException e) {
            Smooch.LOGGER.warn("Couldn't save {}: {}", file, e.getMessage());
        }
    }

    public static void reset() {
        instance = new SmoochConfig();
        save();
    }

    private void sanitize() {
        if (effects == null) effects = defaultEffects();
        if (cooldownMode == null) cooldownMode = CooldownMode.PER_PLAYER;
        reach = Math.max(1.0, Math.min(16.0, reach));
        animationSeconds = Math.max(0.5, Math.min(10.0, animationSeconds));
        blowReach = Math.max(2.0, Math.min(64.0, blowReach));
        if (!Kisses.valid(favoriteKiss)) favoriteKiss = Kisses.SWEET;
        cooldownSeconds = Math.max(0, cooldownSeconds);
        effects.removeIf(e -> e == null || e.id == null || e.id.isBlank());
        for (EffectEntry e : effects) {
            e.seconds = Math.max(1, e.seconds);
            e.level = Math.max(1, Math.min(255, e.level));
        }
    }
}
