package com.komy.pixelgoo;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Lógica compartilhada da transformação (roda no servidor; o cliente só lê o estado). */
public final class GooManager {
    private static final ResourceLocation SCALE_ID = ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "goo_scale");
    private static final ResourceLocation JUMP_ID = ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "goo_jump");

    /** Tamanho da gosma: 55% do normal => ~0,33 x 0,99 blocos, cabe em frestas de 1 bloco. */
    private static final double SCALE_AMOUNT = -0.45;
    private static final double JUMP_AMOUNT = 0.35;

    private static final Map<UUID, Long> LAST_TOGGLE = new HashMap<>();

    private GooManager() {}

    public static boolean isGoo(Player player) {
        return player.getData(ModAttachments.GOO_FORM);
    }

    public static void toggle(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = LAST_TOGGLE.get(player.getUUID());
        if (last != null && now - last < 10) return; // anti-spam
        LAST_TOGGLE.put(player.getUUID(), now);
        setGoo(player, !isGoo(player));
    }

    public static void forget(UUID uuid) {
        LAST_TOGGLE.remove(uuid);
    }

    public static void setGoo(ServerPlayer player, boolean goo) {
        if (goo == isGoo(player)) return;

        // Recomposição: só volta ao normal se houver espaço pro corpo inteiro.
        if (!goo) {
            AABB full = EntityDimensions.scalable(0.6F, 1.8F).makeBoundingBox(player.position());
            if (!player.level().noCollision(player, full)) {
                player.displayClientMessage(Component.translatable("message.pixelgoo.no_room"), true);
                return;
            }
        }

        player.setData(ModAttachments.GOO_FORM, goo);
        applyModifiers(player);

        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH,
                SoundSource.PLAYERS, 1.0F, goo ? 0.8F : 1.3F);
        player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME,
                player.getX(), player.getY() + 0.5, player.getZ(), 30, 0.3, 0.4, 0.3, 0.1);
        player.displayClientMessage(Component.translatable(goo ? "message.pixelgoo.on" : "message.pixelgoo.off"), true);
    }

    /** Garante que os atributos batem com o estado atual (chamado todo tick no servidor). */
    public static void applyModifiers(Player player) {
        boolean goo = isGoo(player);
        sync(player, Attributes.SCALE, SCALE_ID, SCALE_AMOUNT, goo);
        sync(player, Attributes.JUMP_STRENGTH, JUMP_ID, JUMP_AMOUNT, goo);
    }

    private static void sync(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        boolean has = instance.hasModifier(id);
        if (on && !has) {
            instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (!on && has) {
            instance.removeModifier(id);
        }
    }
}
