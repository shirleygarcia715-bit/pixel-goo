package com.komy.pixelgoo;

import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Estado sincronizado das duas formas especiais. */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, PixelGoo.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> GOO_FORM =
            ATTACHMENT_TYPES.register("goo_form", () ->
                    AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> GOO_SQUEEZED =
            ATTACHMENT_TYPES.register("goo_squeezed", () ->
                    AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> PIXEL_SKIN_FORM =
            ATTACHMENT_TYPES.register("pixel_skin_form", () ->
                    AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    private ModAttachments() {}
}
