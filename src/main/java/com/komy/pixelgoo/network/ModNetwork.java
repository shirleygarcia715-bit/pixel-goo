package com.komy.pixelgoo.network;

import com.komy.pixelgoo.GooManager;
import com.komy.pixelgoo.PixelGoo;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@EventBusSubscriber(modid = PixelGoo.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModNetwork {
    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TogglePayload.TYPE, TogglePayload.CODEC, ModNetwork::handleToggle);
    }

    private static void handleToggle(TogglePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            GooManager.toggle(player);
        }
    }
}
