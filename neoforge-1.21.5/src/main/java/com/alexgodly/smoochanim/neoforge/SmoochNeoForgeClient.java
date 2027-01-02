package com.alexgodly.smoochanim.neoforge;

import com.alexgodly.smoochanim.ActionPayload;
import com.alexgodly.smoochanim.ConfigScreens;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.NeoForge;

import java.util.List;

final class SmoochNeoForgeClient {
    static final List<KeyMapping> KEYS = KissKeys.create("key.categories.smooch_animated", InputConstants.Type.KEYSYM);

    private SmoochNeoForgeClient() {}

    static void init(IEventBus modBus, ModContainer container) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            for (KeyMapping key : KEYS) event.register(key);
        });
        KissKeys.SEND = (action, a, b) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() == null || !mc.getConnection().hasChannel(ActionPayload.TYPE)) return false;
            PacketDistributor.sendToServer(new ActionPayload(action, a, b));
            return true;
        };
        SmoochConfig.ON_SAVE = KissKeys::sendPrefs;
        SmoochNeoForge.ON_ANIM = p -> KissAnim.start(p.player(), p.partner(), p.style(), p.ticks());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> {
            Minecraft mc = Minecraft.getInstance();
            KissKeys.tick(mc);
            KissAnim.tick(mc);
        });
        if (ModList.get().isLoaded("cloth_config")) {
            container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> ConfigScreens.create(parent));
        }
    }
}
