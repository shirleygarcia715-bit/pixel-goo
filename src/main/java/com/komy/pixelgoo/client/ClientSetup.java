package com.komy.pixelgoo.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.komy.pixelgoo.PixelGoo;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = PixelGoo.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
            "key.pixelgoo.toggle", InputConstants.Type.KEYSYM, InputConstants.KEY_G, "key.categories.pixelgoo");
    public static final KeyMapping DASH_KEY = new KeyMapping(
            "key.pixelgoo.dash", InputConstants.Type.KEYSYM, InputConstants.KEY_V, "key.categories.pixelgoo");
    public static final KeyMapping PIXEL_SKIN_KEY = new KeyMapping(
            "key.pixelgoo.pixel_skin", InputConstants.Type.KEYSYM, InputConstants.KEY_B, "key.categories.pixelgoo");

    private ClientSetup() {}

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_KEY);
        event.register(DASH_KEY);
        event.register(PIXEL_SKIN_KEY);
    }
}
