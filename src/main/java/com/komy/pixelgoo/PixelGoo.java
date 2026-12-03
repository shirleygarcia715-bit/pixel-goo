package com.komy.pixelgoo;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(PixelGoo.MOD_ID)
public class PixelGoo {
    public static final String MOD_ID = "pixelgoo";

    public PixelGoo(IEventBus modBus) {
        ModAttachments.ATTACHMENT_TYPES.register(modBus);
    }
}
