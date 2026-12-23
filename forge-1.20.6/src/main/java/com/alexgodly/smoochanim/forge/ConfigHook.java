package com.alexgodly.smoochanim.forge;

import net.minecraftforge.fml.ModList;

final class ConfigHook {
    private ConfigHook() {}

    static void register() {
        if (!ModList.get().isLoaded("cloth_config")) return;
        try {
            Class.forName("com.alexgodly.smoochanim.forge.ClothScreen").getMethod("register").invoke(null);
        } catch (ReflectiveOperationException ignored) {
            // built without Cloth Config support
        }
    }
}
