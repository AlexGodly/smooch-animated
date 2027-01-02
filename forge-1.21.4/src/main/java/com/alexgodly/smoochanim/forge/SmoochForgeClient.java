package com.alexgodly.smoochanim.forge;

import com.alexgodly.smoochanim.SmoochConfig;
import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.List;

final class SmoochForgeClient {
    static final List<KeyMapping> KEYS = KissKeys.create("key.categories.smooch_animated", InputConstants.Type.KEYSYM);

    private SmoochForgeClient() {}

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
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
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            KissKeys.tick(mc);
            KissAnim.tick(mc);
        });
        ConfigHook.register();
    }
}
