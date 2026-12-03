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

/** Troca o modelo do jogador pelo corpo de gosma pixelada. */
@EventBusSubscriber(modid = PixelGoo.MOD_ID, value = Dist.CLIENT)
public final class GooRenderEvents {
    private GooRenderEvents() {}

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (player.isSpectator() || !GooManager.isGoo(player)) return;

        event.setCanceled(true); // some com o modelo humano (nome/armadura também, nesta versão)
        if (player.isInvisible()) return;
        GooModel.render(player, event.getPoseStack(), event.getMultiBufferSource(),
                event.getPackedLight(), event.getPartialTick());
    }

    /** Sem mão humana em primeira pessoa quando é gosma. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player local = Minecraft.getInstance().player;
        if (local != null && GooManager.isGoo(local)) {
            event.setCanceled(true);
        }
    }
}
