package com.komy.pixelgoo.client;

import com.komy.pixelgoo.GooManager;
import com.komy.pixelgoo.PixelGoo;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Goo replaces the model; pixel-skin mode keeps the vanilla skin and overlays skin fragments. */
@EventBusSubscriber(modid = PixelGoo.MOD_ID, value = Dist.CLIENT)
public final class GooRenderEvents {
    private GooRenderEvents() {}

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player.isSpectator() || !GooManager.isGoo(player)) return;
        event.setCanceled(true);
        if (player.isInvisible()) return;
        GooModel.render(player, event.getPoseStack(), event.getMultiBufferSource(),
                event.getPackedLight(), event.getPartialTick());
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player local = Minecraft.getInstance().player;
        if (local != null && GooManager.isGoo(local)) event.setCanceled(true);
    }
}
