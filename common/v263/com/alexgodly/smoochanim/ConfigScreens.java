package com.alexgodly.smoochanim;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ConfigScreens {
    private ConfigScreens() {}

    public static Screen create(Screen parent) {
        SmoochConfig cfg = SmoochConfig.get();
        SmoochConfig def = new SmoochConfig();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("config.smooch_animated.title"))
                .setSavingRunnable(SmoochConfig::save);
        ConfigEntryBuilder eb = builder.entryBuilder();

        ConfigCategory general = builder.getOrCreateCategory(Component.translatable("config.smooch_animated.general"));
        general.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kissByCrouching"), cfg.kissByCrouching)
                .setDefaultValue(def.kissByCrouching)
                .setTooltip(Component.translatable("config.smooch_animated.kissByCrouching.tooltip"))
                .setSaveConsumer(v -> cfg.kissByCrouching = v).build());
        general.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kissByKeybind"), cfg.kissByKeybind)
                .setDefaultValue(def.kissByKeybind)
                .setTooltip(Component.translatable("config.smooch_animated.kissByKeybind.tooltip"))
                .setSaveConsumer(v -> cfg.kissByKeybind = v).build());
        general.addEntry(eb.startDoubleField(Component.translatable("config.smooch_animated.reach"), cfg.reach)
                .setDefaultValue(def.reach).setMin(1.0).setMax(16.0)
                .setSaveConsumer(v -> cfg.reach = v).build());
        general.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.heartsOnKiss"), cfg.heartsOnKiss)
                .setDefaultValue(def.heartsOnKiss)
                .setSaveConsumer(v -> cfg.heartsOnKiss = v).build());
        general.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.heartsWhileHolding"), cfg.heartsWhileHolding)
                .setDefaultValue(def.heartsWhileHolding)
                .setSaveConsumer(v -> cfg.heartsWhileHolding = v).build());
        general.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.sounds"), cfg.sounds)
                .setDefaultValue(def.sounds)
                .setSaveConsumer(v -> cfg.sounds = v).build());

        ConfigCategory anim = builder.getOrCreateCategory(Component.translatable("config.smooch_animated.animations"));
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kiss.sweet"), cfg.sweetKiss)
                .setDefaultValue(def.sweetKiss).setSaveConsumer(v -> cfg.sweetKiss = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kiss.hug"), cfg.hugKiss)
                .setDefaultValue(def.hugKiss).setSaveConsumer(v -> cfg.hugKiss = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kiss.cheek"), cfg.cheekKiss)
                .setDefaultValue(def.cheekKiss).setSaveConsumer(v -> cfg.cheekKiss = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kiss.dip"), cfg.dipKiss)
                .setDefaultValue(def.dipKiss).setSaveConsumer(v -> cfg.dipKiss = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kiss.face_hold"), cfg.faceHoldKiss)
                .setDefaultValue(def.faceHoldKiss).setSaveConsumer(v -> cfg.faceHoldKiss = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.kiss.forehead"), cfg.foreheadKiss)
                .setDefaultValue(def.foreheadKiss).setSaveConsumer(v -> cfg.foreheadKiss = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.together"), cfg.togetherKiss)
                .setTooltip(Component.translatable("config.smooch_animated.together.tooltip"))
                .setDefaultValue(def.togetherKiss).setSaveConsumer(v -> cfg.togetherKiss = v).build());
        anim.addEntry(eb.startDoubleField(Component.translatable("config.smooch_animated.animationSeconds"), cfg.animationSeconds)
                .setDefaultValue(def.animationSeconds).setMin(0.5).setMax(10.0)
                .setSaveConsumer(v -> cfg.animationSeconds = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.blowKiss"), cfg.blowKiss)
                .setDefaultValue(def.blowKiss).setSaveConsumer(v -> cfg.blowKiss = v).build());
        anim.addEntry(eb.startDoubleField(Component.translatable("config.smooch_animated.blowReach"), cfg.blowReach)
                .setDefaultValue(def.blowReach).setMin(2.0).setMax(64.0)
                .setSaveConsumer(v -> cfg.blowReach = v).build());
        anim.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.blowKissEffects"), cfg.blowKissEffects)
                .setDefaultValue(def.blowKissEffects)
                .setTooltip(Component.translatable("config.smooch_animated.blowKissEffects.tooltip"))
                .setSaveConsumer(v -> cfg.blowKissEffects = v).build());

        ConfigCategory mine = builder.getOrCreateCategory(Component.translatable("config.smooch_animated.mine"));
        Component[] names = new Component[Kisses.COUNT];
        for (int i = 0; i < Kisses.COUNT; i++) names[i] = Component.translatable("config.smooch_animated.kiss." + Kisses.KEYS[i]);
        mine.addEntry(eb.startIntSlider(Component.translatable("config.smooch_animated.favoriteKiss"), cfg.favoriteKiss, 0, Kisses.COUNT - 1)
                .setDefaultValue(def.favoriteKiss)
                .setTextGetter(v -> names[Math.max(0, Math.min(Kisses.COUNT - 1, v))])
                .setTooltip(Component.translatable("config.smooch_animated.favoriteKiss.tooltip"))
                .setSaveConsumer(v -> cfg.favoriteKiss = v).build());
        mine.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.crouchUsesFavorite"), cfg.crouchUsesFavorite)
                .setDefaultValue(def.crouchUsesFavorite)
                .setTooltip(Component.translatable("config.smooch_animated.crouchUsesFavorite.tooltip"))
                .setSaveConsumer(v -> cfg.crouchUsesFavorite = v).build());
        mine.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.smoothCamera"), cfg.smoothCamera)
                .setDefaultValue(def.smoothCamera)
                .setTooltip(Component.translatable("config.smooch_animated.smoothCamera.tooltip"))
                .setSaveConsumer(v -> cfg.smoothCamera = v).build());
        mine.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.showAnimations"), cfg.showAnimations)
                .setDefaultValue(def.showAnimations)
                .setSaveConsumer(v -> cfg.showAnimations = v).build());

        ConfigCategory cooldown = builder.getOrCreateCategory(Component.translatable("config.smooch_animated.cooldown"));
        cooldown.addEntry(eb.startBooleanToggle(Component.translatable("config.smooch_animated.cooldownEnabled"), cfg.cooldownEnabled)
                .setDefaultValue(def.cooldownEnabled)
                .setTooltip(Component.translatable("config.smooch_animated.cooldownEnabled.tooltip"))
                .setSaveConsumer(v -> cfg.cooldownEnabled = v).build());
        cooldown.addEntry(eb.startIntField(Component.translatable("config.smooch_animated.cooldownSeconds"), cfg.cooldownSeconds)
                .setDefaultValue(def.cooldownSeconds).setMin(0)
                .setSaveConsumer(v -> cfg.cooldownSeconds = v).build());
        cooldown.addEntry(eb.startEnumSelector(Component.translatable("config.smooch_animated.cooldownMode"), SmoochConfig.CooldownMode.class, cfg.cooldownMode)
                .setDefaultValue(def.cooldownMode)
                .setEnumNameProvider(m -> Component.translatable("config.smooch_animated.cooldownMode." + m.name().toLowerCase()))
                .setTooltip(Component.translatable("config.smooch_animated.cooldownMode.tooltip"))
                .setSaveConsumer(v -> cfg.cooldownMode = v).build());

        ConfigCategory effects = builder.getOrCreateCategory(Component.translatable("config.smooch_animated.effects"));
        for (SmoochConfig.EffectEntry e : cfg.effects) {
            String path = e.id.contains(":") ? e.id.substring(e.id.indexOf(':') + 1) : e.id;
            SubCategoryBuilder sub = eb.startSubCategory(Component.translatable("effect." + e.id.replace(':', '.')));
            sub.add(eb.startBooleanToggle(Component.translatable("config.smooch_animated.effect.enabled"), e.enabled)
                    .setDefaultValue(true).setSaveConsumer(v -> e.enabled = v).build());
            sub.add(eb.startIntField(Component.translatable("config.smooch_animated.effect.seconds"), e.seconds)
                    .setDefaultValue(path.equals("saturation") ? 1 : 20).setMin(1)
                    .setSaveConsumer(v -> e.seconds = v).build());
            sub.add(eb.startIntSlider(Component.translatable("config.smooch_animated.effect.level"), e.level, 1, 10)
                    .setDefaultValue(1).setSaveConsumer(v -> e.level = v).build());
            effects.addEntry(sub.build());
        }

        return builder.build();
    }
}
