package com.komy.pixelgoo.network;

import com.komy.pixelgoo.PixelGoo;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: "quero virar / desvirar gosma". */
public record TogglePayload() implements CustomPacketPayload {
    public static final Type<TogglePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "toggle"));
    public static final StreamCodec<ByteBuf, TogglePayload> CODEC = StreamCodec.unit(new TogglePayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
