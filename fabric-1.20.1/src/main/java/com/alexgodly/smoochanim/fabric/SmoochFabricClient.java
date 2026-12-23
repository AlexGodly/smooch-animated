package com.alexgodly.smoochanim.fabric;

import com.alexgodly.smoochanim.Smooch;
import com.alexgodly.smoochanim.SmoochConfig;
import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.FriendlyByteBuf;

public class SmoochFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (KeyMapping key : KissKeys.all()) KeyBindingHelper.registerKeyBinding(key);

        KissKeys.SEND = (action, a, b) -> {
            if (!ClientPlayNetworking.canSend(Smooch.ACTION_PACKET)) return false;
            FriendlyByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(action);
            buf.writeVarInt(a);
            buf.writeVarInt(b);
            ClientPlayNetworking.send(Smooch.ACTION_PACKET, buf);
            return true;
        };
        SmoochConfig.ON_SAVE = KissKeys::sendPrefs;

        ClientPlayNetworking.registerGlobalReceiver(Smooch.ANIM_PACKET, (client, handler, buf, sender) -> {
            int player = buf.readVarInt(), partner = buf.readVarInt(), style = buf.readVarInt(), ticks = buf.readVarInt();
            client.execute(() -> KissAnim.start(player, partner, style, ticks));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KissKeys.tick(client);
            KissAnim.tick(client);
        });
    }
}
