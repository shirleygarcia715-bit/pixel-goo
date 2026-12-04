package com.komy.pixelgoo.network;

import com.komy.pixelgoo.PixelGoo;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: 0 alterna gosma; 1 alterna pixels da skin. */
public record TogglePayload(int form) implements CustomPacketPayload {
    public static final Type<TogglePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "toggle"));
    public static final StreamCodec<ByteBuf, TogglePayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, TogglePayload::form, TogglePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
