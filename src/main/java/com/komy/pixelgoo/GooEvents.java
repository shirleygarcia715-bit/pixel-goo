package com.komy.pixelgoo;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityDimensions;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Eventos de lógica (servidor). */
@EventBusSubscriber(modid = PixelGoo.MOD_ID)
public final class GooEvents {
    private static final Map<UUID, Double> PRE_TICK_VELOCITY_Y = new HashMap<>();
    private static final Map<UUID, Boolean> PRE_TICK_ON_GROUND = new HashMap<>();

    private GooEvents() {}

    @SubscribeEvent
    public static void onPlayerTickPre(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        GooManager.applyModifiers(player);
        UUID id = player.getUUID();
        if (!GooManager.isGoo(player)) {
            setSqueezed(player, false);
            return;
        }
        updateFenceSqueeze(player);
        PRE_TICK_VELOCITY_Y.put(id, player.getDeltaMovement().y);
        PRE_TICK_ON_GROUND.put(id, player.onGround());

    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        UUID id = player.getUUID();

        if (!GooManager.isGoo(player)) {
            PRE_TICK_VELOCITY_Y.remove(id);
            PRE_TICK_ON_GROUND.remove(id);
            return;
        }

        // Física de aterrissagem autoritativa no servidor: quique de slime.
        Double fallY = PRE_TICK_VELOCITY_Y.remove(id);
        Boolean wasGrounded = PRE_TICK_ON_GROUND.remove(id);
        if (fallY != null && Boolean.FALSE.equals(wasGrounded)
                && player.onGround() && fallY < -0.6 && !player.isInWater()) {
            Vec3 velocity = player.getDeltaMovement();
            player.setDeltaMovement(velocity.x, Math.min(0.85, -fallY * 0.65), velocity.z);
            player.hasImpulse = true;
            player.fallDistance = 0;
            player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME,
                    player.getX(), player.getY() + 0.06, player.getZ(),
                    18, 0.32, 0.05, 0.32, 0.10);
            player.serverLevel().playSound(null, player.blockPosition(),
                    SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 0.8F, 1.0F);
        }

        // Regeneração lenta: 1 ponto de vida (meio coração) a cada 3 segundos.
        if (player.tickCount % 60 == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(1.0F);
        }
    }

    /**
     * Dimensões normais fora da cerca. Durante a passagem, a gosma se achata
     * temporariamente para caber sob a travessa inferior e entre os postes.
     * Não desativa colisão: blocos e os próprios postes continuam sólidos.
     */
    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player) || !GooManager.isGoo(player)) return;
        boolean squeezed = player.getData(ModAttachments.GOO_SQUEEZED);
        event.setNewSize(EntityDimensions.scalable(squeezed ? 0.18F : 0.6F, squeezed ? 0.30F : 1.8F));
    }

    private static void updateFenceSqueeze(ServerPlayer player) {
        double x = player.getX(), y = player.getY(), z = player.getZ();
        int minX = Mth.floor(x - 1.1), maxX = Mth.floor(x + 1.1);
        int minY = Mth.floor(y - 0.1), maxY = Mth.floor(y + 1.7);
        int minZ = Mth.floor(z - 1.1), maxZ = Mth.floor(z + 1.1);
        boolean nearFence = false;
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            if (player.level().getBlockState(pos).getBlock() instanceof FenceBlock) {
                nearFence = true;
                break;
            }
        }
        setSqueezed(player, nearFence);
    }

    private static void setSqueezed(ServerPlayer player, boolean squeezed) {
        if (player.getData(ModAttachments.GOO_SQUEEZED) == squeezed) return;
        player.setData(ModAttachments.GOO_SQUEEZED, squeezed);
        player.refreshDimensions();
    }

    /** Corpo gelatinoso: não leva dano de queda. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && GooManager.isGoo(player)) {
            event.setDamageMultiplier(0.0F);
            if (event.getDistance() > 2.0F) {
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_FALL,
                        SoundSource.PLAYERS, 0.8F, 1.0F);
                player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME,
                        player.getX(), player.getY() + 0.05, player.getZ(), 18, 0.35, 0.05, 0.35, 0.12);
            }
        }
    }

    /** Pixels voam quando a gosma é atingida. */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && GooManager.isGoo(player)) {
            player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME,
                    player.getX(), player.getY() + 0.3, player.getZ(), 12, 0.25, 0.2, 0.25, 0.1);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        GooManager.forget(id);
        PRE_TICK_VELOCITY_Y.remove(id);
        PRE_TICK_ON_GROUND.remove(id);
    }

    /** /goo — alternativa à tecla, útil pra testar. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("goo").executes(ctx -> {
            GooManager.toggle(ctx.getSource().getPlayerOrException(), 0);
            return 1;
        }));
        dispatcher.register(Commands.literal("pixelskin").executes(ctx -> {
            GooManager.toggle(ctx.getSource().getPlayerOrException(), 1);
            return 1;
        }));
    }
}
