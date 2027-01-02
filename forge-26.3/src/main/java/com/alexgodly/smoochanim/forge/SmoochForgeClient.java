package com.alexgodly.smoochanim.forge;

import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.List;

final class SmoochForgeClient {
    static final List<KeyMapping> KEYS = KissKeys.create(KeyMapping.Category.register(Smooch.id("main")), InputConstants.Type.KEYBOARD);

    private SmoochForgeClient() {}

    static void init(FMLJavaModLoadingContext context) {
        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            for (KeyMapping key : KEYS) event.register(key);
        });
        KissKeys.SEND = (action, a, b) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null || !Network.serverHasMod(mc.getConnection().getConnection())) return false;
            Network.send(new Network.Action(action, a, b));
            return true;
        };
        SmoochConfig.ON_SAVE = KissKeys::sendPrefs;
        Network.ON_ANIM = msg -> KissAnim.start(msg.player(), msg.partner(), msg.style(), msg.ticks());
        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
            Minecraft mc = Minecraft.getInstance();
            KissKeys.tick(mc);
            KissAnim.tick(mc);
        });
        ConfigHook.register();
    }
}
