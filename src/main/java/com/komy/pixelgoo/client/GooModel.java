package com.komy.pixelgoo.client;

import com.komy.pixelgoo.PixelGoo;
import com.komy.pixelgoo.ModAttachments;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Corpo da gosma: um monte de cubinhos (pixels) formando uma silhueta irregular,
 * com ondulação, achatamento ao pular/cair, olhos e pixels soltos que se desprendem e voltam.
 */
public final class GooModel {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(PixelGoo.MOD_ID, "textures/entity/goo.png");

    private record Cube(float x, float y, float z, float size, float u, float v, float phase, int faceMask) {}
    private record Floater(float dx, float dy, float dz, float phase, float u, float v) {}

    private static final List<Cube> BODY = new ArrayList<>();
    private static final List<Floater> FLOATERS = new ArrayList<>();

    private static final float CELL = 0.1F;
    private static final int ALPHA = 215;

    static {
        Random rng = new Random(1337L);

        // 1) Blob irregular: elipsoide com a borda "roída" por ruído, só a casca é desenhada.
        Set<Integer> filled = new HashSet<>();
        for (int i = -5; i <= 5; i++) {
            for (int j = 0; j <= 8; j++) {
                for (int k = -5; k <= 5; k++) {
                    float x = i * CELL, y = j * CELL, z = k * CELL;
                    float d = sq(x / 0.44F) + sq((y - 0.05F) / 0.66F) + sq(z / 0.44F);
                    if (d <= 1.0F + (rng.nextFloat() - 0.5F) * 0.3F) filled.add(key(i, j, k));
                }
            }
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        for (int i = -5; i <= 5; i++) {
            for (int j = 0; j <= 8; j++) {
                for (int k = -5; k <= 5; k++) {
                    if (!filled.contains(key(i, j, k))) continue;
                    int faceMask = 0;
                    for (int d = 0; d < dirs.length; d++) {
                        int[] dir = dirs[d];
                        if (!filled.contains(key(i + dir[0], j + dir[1], k + dir[2]))) faceMask |= 1 << d;
                    }
                    if (faceMask == 0) continue;
                    BODY.add(new Cube(i * CELL, j * CELL, k * CELL, CELL * 0.96F,
                            texelU(rng.nextInt(15)), texelV(rng.nextInt(16)), rng.nextFloat() * 6.2832F, faceMask));
                }
            }
        }

        // 2) Pixels soltos que saem do corpo e voltam.
        for (int n = 0; n < 14; n++) {
            double yaw = rng.nextDouble() * Math.PI * 2;
            double pitch = (rng.nextDouble() - 0.2) * Math.PI * 0.8;
            FLOATERS.add(new Floater(
                    (float) (Math.cos(yaw) * Math.cos(pitch)), (float) Math.sin(pitch), (float) (Math.sin(yaw) * Math.cos(pitch)),
                    rng.nextFloat() * 6.2832F, texelU(rng.nextInt(15)), texelV(rng.nextInt(16))));
        }
    }

    private GooModel() {}

    private static boolean nearFence(Player player) {
        BlockPos base = player.blockPosition();
        for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            if (player.level().getBlockState(base.offset(dx, dy, dz)).is(BlockTags.FENCES)) return true;
        }
        return false;
    }

    private static float sq(float v) { return v * v; }
    private static int key(int i, int j, int k) { return ((i + 8) << 16) | ((j + 8) << 8) | (k + 8); }
    private static float texelU(int tx) { return (tx + 0.5F) / 16.0F; }
    private static float texelV(int ty) { return (ty + 0.5F) / 16.0F; }

    public static void render(Player player, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        float t = player.tickCount + partial;
        float seed = (player.getId() * 13) % 100;
        Vec3 vel = player.getDeltaMovement();
        float speed = (float) Math.sqrt(vel.x * vel.x + vel.z * vel.z);

        // Squash & stretch: estica subindo, achata caindo, "respira" parado.
        float sy = 1.0F + Mth.clamp((float) vel.y * 0.7F, -0.3F, 0.35F) + 0.035F * Mth.sin(t * 0.2F + seed);
        float sxz = 1.0F / Mth.sqrt(sy);
        float wobble = 0.010F + Math.min(speed, 0.3F) * 0.1F;

        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));

        pose.pushPose();
        boolean fenceNearby = nearFence(player);
        float squeeze = fenceNearby ? 0.38F : 0.58F;
        float bodyXz = squeeze * sxz;
        float bodyY = fenceNearby ? Math.max(0.92F, sy) : sy * 1.45F;
        pose.scale(bodyXz, bodyY, bodyXz);
        PoseStack.Pose p = pose.last();

        for (Cube c : BODY) {
            float ox = Mth.sin(t * 0.17F + c.phase) * wobble;
            float oy = Mth.sin(t * 0.23F + c.phase * 1.7F) * wobble;
            float oz = Mth.cos(t * 0.19F + c.phase * 0.6F) * wobble;
            float falling = Mth.clamp((float) -vel.y * 0.22F, 0.0F, 0.32F);
            float radial = Mth.clamp((float) Math.sqrt(c.x * c.x + c.z * c.z), 0.0F, 0.5F);
            float breakAway = falling * (0.35F + radial);
            ox += Mth.cos(c.phase) * breakAway;
            oy -= falling * (0.12F + c.y * 0.3F);
            oz += Mth.sin(c.phase) * breakAway;
            cube(vc, p, c.x + ox, c.y + oy, c.z + oz, c.size / 2, c.u, c.v, light, overlay, c.faceMask);
        }

        // Pixels que se desprendem (cycle alto) e voltam pra superfície (cycle baixo).
        for (Floater f : FLOATERS) {
            float cycle = Math.max(0.0F, Mth.sin(t * 0.08F + f.phase));
            float detach = cycle * cycle;
            float r = 0.40F + 0.38F * detach;
            float bob = Mth.sin(t * 0.3F + f.phase) * 0.02F;
            float fx = f.dx * r - (float) vel.x * 3.0F * detach;
            float fy = 0.32F + f.dy * r * 1.2F + bob;
            float fz = f.dz * r - (float) vel.z * 3.0F * detach;
            cube(vc, p, fx, Math.max(0.03F, fy), fz, 0.028F, f.u, f.v, light, overlay);
        }

        // Olhos virados pra direção do corpo.
        float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        float fwdX = -Mth.sin(yaw), fwdZ = Mth.cos(yaw);
        float sideX = Mth.cos(yaw), sideZ = Mth.sin(yaw);
        for (int s = -1; s <= 1; s += 2) {
            float ex = fwdX * 0.36F + sideX * 0.13F * s;
            float ez = fwdZ * 0.36F + sideZ * 0.13F * s;
            cube(vc, p, ex, 0.42F, ez, 0.045F, 15.5F / 16.0F, 0.5F / 16.0F, light, overlay);
            cube(vc, p, ex + fwdX * 0.05F, 0.42F, ez + fwdZ * 0.05F, 0.025F, 15.5F / 16.0F, 1.5F / 16.0F, light, overlay);
        }

        pose.popPose();
    }

    private static void cube(VertexConsumer vc, PoseStack.Pose pose, float cx, float cy, float cz, float h,
                             float u, float v, int light, int overlay) {
        cube(vc, pose, cx, cy, cz, h, u, v, light, overlay, 63);
    }

    /** Draws only exposed voxel faces; removes the thousands of hidden interior faces. */
    private static void cube(VertexConsumer vc, PoseStack.Pose pose, float cx, float cy, float cz, float h,
                             float u, float v, int light, int overlay, int mask) {
        float x0 = cx - h, x1 = cx + h, y0 = cy - h, y1 = cy + h, z0 = cz - h, z1 = cz + h;
        if ((mask & (1 << 2)) != 0) quad(vc, pose, x0,y1,z0, x0,y1,z1, x1,y1,z1, x1,y1,z0, 0,1,0,u,v,light,overlay);
        if ((mask & (1 << 3)) != 0) quad(vc, pose, x0,y0,z1, x0,y0,z0, x1,y0,z0, x1,y0,z1, 0,-1,0,u,v,light,overlay);
        if ((mask & (1 << 5)) != 0) quad(vc, pose, x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0, 0,0,-1,u,v,light,overlay);
        if ((mask & (1 << 4)) != 0) quad(vc, pose, x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1, 0,0,1,u,v,light,overlay);
        if ((mask & (1 << 1)) != 0) quad(vc, pose, x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0, -1,0,0,u,v,light,overlay);
        if ((mask & (1 << 0)) != 0) quad(vc, pose, x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1, 1,0,0,u,v,light,overlay);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float nx, float ny, float nz, float u, float v, int light, int overlay) {
        vertex(vc, pose, ax, ay, az, nx, ny, nz, u, v, light, overlay);
        vertex(vc, pose, bx, by, bz, nx, ny, nz, u, v, light, overlay);
        vertex(vc, pose, cx, cy, cz, nx, ny, nz, u, v, light, overlay);
        vertex(vc, pose, dx, dy, dz, nx, ny, nz, u, v, light, overlay);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z,
                               float nx, float ny, float nz, float u, float v, int light, int overlay) {
        vc.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, ALPHA)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
