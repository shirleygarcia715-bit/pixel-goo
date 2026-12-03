package com.komy.pixelgoo;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Eventos de lógica (servidor). */
@EventBusSubscriber(modid = PixelGoo.MOD_ID)
public final class GooEvents {
    private GooEvents() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        GooManager.applyModifiers(player);

        // Recomposição lenta: a gosma se regenera sozinha (1 coração a cada 3 s).
        if (GooManager.isGoo(player) && player.tickCount % 60 == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(1.0F);
        }
    }

    /** Corpo gelatinoso: não leva dano de queda. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && GooManager.isGoo(player)) {
            event.setDamageMultiplier(0.0F);
            if (event.getDistance() > 2.5F) {
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH,
                        SoundSource.PLAYERS, 0.8F, 1.0F);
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
        GooManager.forget(event.getEntity().getUUID());
    }

    /** /goo — alternativa à tecla, útil pra testar. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("goo").executes(ctx -> {
            GooManager.toggle(ctx.getSource().getPlayerOrException());
            return 1;
        }));
    }
}
