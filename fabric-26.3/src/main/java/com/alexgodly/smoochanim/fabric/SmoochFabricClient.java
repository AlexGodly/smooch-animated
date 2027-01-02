package com.alexgodly.smoochanim.fabric;

import com.alexgodly.smoochanim.ActionPayload;
import com.alexgodly.smoochanim.AnimPayload;
import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissKeys;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

public class SmoochFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Smooch.id("main"));
        for (KeyMapping key : KissKeys.create(category, InputConstants.Type.KEYBOARD)) KeyMappingHelper.registerKeyMapping(key);

        KissKeys.SEND = (action, a, b) -> {
            if (!ClientPlayNetworking.canSend(ActionPayload.TYPE)) return false;
            ClientPlayNetworking.send(new ActionPayload(action, a, b));
            return true;
        };
        SmoochConfig.ON_SAVE = KissKeys::sendPrefs;

        ClientPlayNetworking.registerGlobalReceiver(AnimPayload.TYPE, (payload, context) ->
                context.client().execute(() -> KissAnim.start(payload.player(), payload.partner(), payload.style(), payload.ticks())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KissKeys.tick(client);
            KissAnim.tick(client);
        });
    }
}
