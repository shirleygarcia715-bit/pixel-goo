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

@EventBusSubscriber(modid = PixelGoo.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean wasOnGround = true;
    private static double lastVy = 0.0;
    private static int dashCooldown = 0;
    private static int landingEffectTicks = 0;

    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        while (ClientSetup.TOGGLE_KEY.consumeClick()) PacketDistributor.sendToServer(new TogglePayload(0));
        while (ClientSetup.PIXEL_SKIN_KEY.consumeClick()) PacketDistributor.sendToServer(new TogglePayload(1));

        boolean goo = GooManager.isGoo(player);
        if (dashCooldown > 0) dashCooldown--;
        if (landingEffectTicks > 0) landingEffectTicks--;

        if (!goo) {
            while (ClientSetup.DASH_KEY.consumeClick()) { }
            wasOnGround = player.onGround();
            return;
        }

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

        boolean onGround = player.onGround();
        if (!onGround) {
            lastVy = player.getDeltaMovement().y;
        } else if (!wasOnGround && lastVy < -0.6 && !player.isShiftKeyDown() && !player.isInWater()) {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x, Math.min(0.9, -lastVy * 0.7), v.z);
            landingEffectTicks = 7;
            squish(player, 0.85F);
            groundBurst(player);
        }
        wasOnGround = onGround;

        if (player.horizontalCollision && !onGround && !player.isInWater()) {
            boolean forward = mc.options.keyUp.isDown();
            boolean hold = mc.options.keyShift.isDown();
            if (forward || hold) {
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, hold ? 0.0 : 0.18, v.z);
                player.fallDistance = 0;
            }
        }

        // O modo goo deixa a hitbox compacta; partículas acompanham os pés e o contato com o chão.
        if (player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() > 0.002) {
            if (player.getRandom().nextInt(3) == 0) {
                player.level().addParticle(ParticleTypes.ITEM_SLIME,
                        player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.42,
                        player.getY() + 0.04,
                        player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.42,
                        0, 0.03, 0);
            }
        }
    }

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

    private static void groundBurst(LocalPlayer player) {
        for (int i = 0; i < 30; i++) {
            double a = Math.PI * 2 * i / 30.0;
            double speed = 0.06 + player.getRandom().nextDouble() * 0.22;
            double lift = 0.04 + player.getRandom().nextDouble() * 0.18;
            player.level().addParticle(ParticleTypes.ITEM_SLIME,
                    player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.18,
                    player.getY() + 0.06 + player.getRandom().nextDouble() * 0.12,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.18,
                    Math.cos(a) * speed, lift, Math.sin(a) * speed);
        }
        for (int i = 0; i < 10; i++) {
            player.level().addParticle(ParticleTypes.CRIT,
                    player.getX() + (player.getRandom().nextDouble() - 0.5) * 0.5,
                    player.getY() + 0.08,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5) * 0.5,
                    (player.getRandom().nextDouble() - 0.5) * 0.12, 0.08,
                    (player.getRandom().nextDouble() - 0.5) * 0.12);
        }
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 0.8F, 1.0F, false);
    }

    private static void squish(LocalPlayer player, float pitch) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0F, pitch, false);
    }
}
