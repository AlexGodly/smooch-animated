package com.alexgodly.smoochanim.forge;

import com.alexgodly.smoochanim.SmoochConfig;
import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

final class SmoochForgeClient {
    private SmoochForgeClient() {}

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            for (KeyMapping key : KissKeys.all()) event.register(key);
        });
        KissKeys.SEND = (action, a, b) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null || !Network.serverHasMod(mc.getConnection().getConnection())) return false;
            Network.CHANNEL.sendToServer(new Network.Action(action, a, b));
            return true;
        };
        SmoochConfig.ON_SAVE = KissKeys::sendPrefs;
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            KissKeys.tick(mc);
            KissAnim.tick(mc);
        });
    }
}
