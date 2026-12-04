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
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GooManager {
    private static final ResourceLocation JUMP_ID = ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "goo_jump");
    private static final double JUMP_AMOUNT = 0.35;
    private static final Map<UUID, Long> LAST_TOGGLE = new HashMap<>();

    private GooManager() {}

    public static boolean isGoo(Player player) { return player.getData(ModAttachments.GOO_FORM); }
    public static boolean isPixelSkin(Player player) { return player.getData(ModAttachments.PIXEL_SKIN_FORM); }
    public static boolean isSqueezed(Player player) { return player.getData(ModAttachments.GOO_SQUEEZED); }

    /** Squeeze only when the player is crouching, grounded, and adjacent to a fence. */
    public static void updateSqueeze(ServerPlayer player) {
        boolean shouldSqueeze = isGoo(player) && player.isCrouching() && player.onGround() && nearFence(player);
        if (shouldSqueeze == isSqueezed(player)) return;
        player.setData(ModAttachments.GOO_SQUEEZED, shouldSqueeze);
        player.refreshDimensions();
    }

    private static boolean nearFence(Player player) {
        BlockPos base = player.blockPosition();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dz != 0) && player.level().getBlockState(base.offset(dx, dy, dz)).is(BlockTags.FENCES)) return true;
                }
            }
        }
        return false;
    }

    public static void toggle(ServerPlayer player) { toggle(player, 0); }

    public static void toggle(ServerPlayer player, int form) {
        long now = player.level().getGameTime();
        Long last = LAST_TOGGLE.get(player.getUUID());
        if (last != null && now - last < 10) return;
        LAST_TOGGLE.put(player.getUUID(), now);
        if (form == 1) setPixelSkin(player, !isPixelSkin(player));
        else setGoo(player, !isGoo(player));
    }

    public static void forget(UUID uuid) { LAST_TOGGLE.remove(uuid); }

    public static void setPixelSkin(ServerPlayer player, boolean enabled) {
        if (enabled == isPixelSkin(player)) return;
        if (enabled && isGoo(player)) {
            AABB full = EntityDimensions.scalable(0.6F, 1.8F).makeBoundingBox(player.position());
            if (!player.level().noCollision(player, full)) {
                player.displayClientMessage(Component.translatable("message.pixelgoo.no_room"), true);
                return;
            }
            setGoo(player, false);
        }
        player.setData(ModAttachments.PIXEL_SKIN_FORM, enabled);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH,
                SoundSource.PLAYERS, 0.7F, enabled ? 1.5F : 1.1F);
        player.serverLevel().sendParticles(ParticleTypes.CRIT,
                player.getX(), player.getY() + 0.8, player.getZ(), 18, 0.3, 0.5, 0.3, 0.08);
        player.displayClientMessage(Component.translatable(enabled ? "message.pixelgoo.pixel_on" : "message.pixelgoo.pixel_off"), true);
    }

    public static void setGoo(ServerPlayer player, boolean goo) {
        if (goo == isGoo(player)) return;
        if (goo && isPixelSkin(player)) {
            player.setData(ModAttachments.PIXEL_SKIN_FORM, false);
        }
        if (!goo) {
            AABB full = EntityDimensions.scalable(0.6F, 1.8F).makeBoundingBox(player.position());
            if (!player.level().noCollision(player, full)) {
                player.displayClientMessage(Component.translatable("message.pixelgoo.no_room"), true);
                return;
            }
        }
        player.setData(ModAttachments.GOO_FORM, goo);
        if (!goo && isSqueezed(player)) player.setData(ModAttachments.GOO_SQUEEZED, false);
        applyModifiers(player);
        player.refreshDimensions();
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SLIME_SQUISH,
                SoundSource.PLAYERS, 1.0F, goo ? 0.8F : 1.3F);
        player.serverLevel().sendParticles(ParticleTypes.ITEM_SLIME,
                player.getX(), player.getY() + 0.5, player.getZ(), 24, 0.25, 0.35, 0.25, 0.08);
        player.displayClientMessage(Component.translatable(goo ? "message.pixelgoo.on" : "message.pixelgoo.off"), true);
    }

    public static void applyModifiers(Player player) {
        boolean goo = isGoo(player);
        AttributeInstance scale = player.getAttribute(Attributes.SCALE);
        if (scale != null && scale.hasModifier(ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "goo_scale"))) {
            scale.removeModifier(ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "goo_scale"));
        }
        sync(player, Attributes.JUMP_STRENGTH, JUMP_ID, JUMP_AMOUNT, goo);
    }

    private static void sync(Player player, Holder<Attribute> attribute, ResourceLocation id, double amount, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        boolean has = instance.hasModifier(id);
        if (on && !has) instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        else if (!on && has) instance.removeModifier(id);
    }
}
