package com.komy.pixelgoo.client;

import com.komy.pixelgoo.GooManager;
import com.komy.pixelgoo.PixelGoo;
import com.komy.pixelgoo.network.TogglePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Habilidades que dependem de movimento (o cliente é quem manda na posição do jogador):
 * pulo de gelatina, escalar paredes, impulso e rastro de gosma.
 */
@EventBusSubscriber(modid = PixelGoo.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean wasOnGround = true;
    private static double lastVy = 0.0;
    private static int dashCooldown = 0;

    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        while (ClientSetup.TOGGLE_KEY.consumeClick()) {
            PacketDistributor.sendToServer(new TogglePayload());
        }

        boolean goo = GooManager.isGoo(player);
        if (dashCooldown > 0) dashCooldown--;

        if (!goo) {
            while (ClientSetup.DASH_KEY.consumeClick()) { /* descarta */ }
            wasOnGround = player.onGround();
            return;
        }

        // Impulso: lança a gosma pra frente.
        while (ClientSetup.DASH_KEY.consumeClick()) {
            if (dashCooldown == 0) {
                Vec3 look = player.getLookAngle();
                Vec3 dir = new Vec3(look.x, 0, look.z).normalize();
                player.setDeltaMovement(dir.x * 1.2, 0.3, dir.z * 1.2);
                player.fallDistance = 0;
                dashCooldown = 25;
                squish(player, 1.4F);
            }
        }

        // Pulo de gelatina: quica ao cair de altura (segure SHIFT pra não quicar).
        boolean onGround = player.onGround();
        if (!onGround) {
            lastVy = player.getDeltaMovement().y;
        } else if (!wasOnGround && lastVy < -0.6 && !player.isShiftKeyDown() && !player.isInWater()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, Math.min(0.9, -lastVy * 0.7), v.z);
            squish(player, 1.0F);
        }
        wasOnGround = onGround;

        // Escalar paredes: ande contra a parede (W sobe, SHIFT gruda e segura).
        if (player.horizontalCollision && !onGround && !player.isInWater()) {
            boolean forward = mc.options.keyUp.isDown();
            boolean hold = mc.options.keyShift.isDown();
            if (forward || hold) {
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, hold ? 0.0 : 0.18, v.z);
                player.fallDistance = 0;
            }
        }
    }

    /** Rastro de gosminha de qualquer jogador em forma de gosma (inclusive os outros no multiplayer). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide || !GooManager.isGoo(player)) return;

        if (player.getDeltaMovement().horizontalDistanceSqr() > 0.003 && player.getRandom().nextInt(4) == 0) {
            player.level().addParticle(ParticleTypes.ITEM_SLIME,
                    player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.4,
                    player.getY() + 0.1,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.4,
                    0, 0, 0);
        }
    }

    private static void squish(LocalPlayer player, float pitch) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0F, pitch, false);
    }
}
