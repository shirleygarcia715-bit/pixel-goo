package com.komy.pixelgoo.client;

import com.komy.pixelgoo.GooManager;
import com.komy.pixelgoo.PixelGoo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.Random;

/** Adds tiny textured fragments sampled from the player's actual skin around the vanilla model. */
@EventBusSubscriber(modid = PixelGoo.MOD_ID, value = Dist.CLIENT)
public final class PixelSkinOverlay {
    private PixelSkinOverlay() {}

    @SubscribeEvent
    public static void afterPlayerRender(RenderPlayerEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        if (player.isSpectator() || player.isInvisible() || !GooManager.isPixelSkin(player)) return;

        ResourceLocation skin = player.getSkin().texture();
        MultiBufferSource buffers = event.getMultiBufferSource();
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(skin));
        PoseStack pose = event.getPoseStack();
        PoseStack.Pose p = pose.last();
        float tick = player.tickCount + event.getPartialTick();
        Random random = new Random(player.getUUID().getLeastSignificantBits());

        var velocity = player.getDeltaMovement();
        float fall = Mth.clamp((float) -velocity.y * 0.24F, 0.0F, 0.38F);
        float squash = 1.0F + Mth.clamp((float) velocity.y * 0.35F, -0.18F, 0.22F);
        pose.pushPose();
        pose.translate(0.0F, 1.0F - squash, 0.0F);
        pose.scale(1.0F - (squash - 1.0F) * 0.35F, squash, 1.0F - (squash - 1.0F) * 0.35F);
        p = pose.last();
        // More coherent pixel shell; some cubes shed outward while falling.
        for (int i = 0; i < 112; i++) {
            float a = random.nextFloat() * (float) (Math.PI * 2.0);
            float y = 0.12F + random.nextFloat() * 1.62F;
            float radius = 0.18F + random.nextFloat() * (i % 5 == 0 ? 0.42F : 0.22F);
            float bob = Mth.sin(tick * 0.08F + i * 0.7F) * 0.025F;
            float shed = fall * (i % 4 == 0 ? 1.0F : 0.25F);
            float x = Mth.cos(a) * radius + Mth.sin(tick * 0.035F + i) * 0.025F + Mth.cos(a) * shed;
            float z = Mth.sin(a) * radius + bob + Mth.sin(a) * shed;
            y -= shed * (0.3F + random.nextFloat() * 0.8F);
            float size = 0.014F + random.nextFloat() * (i % 8 == 0 ? 0.045F : 0.027F);
            float u = (random.nextInt(64) + 0.5F) / 64.0F;
            float v = (random.nextInt(64) + 0.5F) / 64.0F;
            drawCube(vc, p, x, y, z, size, u, v, 0xDFFFFFFF);
        }
        pose.popPose();
    }

    private static void drawCube(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z,
                                 float h, float u, float v, int color) {
        float x0=x-h, x1=x+h, y0=y-h, y1=y+h, z0=z-h, z1=z+h;
        face(vc,p,x0,y1,z0,x0,y1,z1,x1,y1,z1,x1,y1,z0,0,1,0,u,v,color);
        face(vc,p,x0,y0,z1,x0,y0,z0,x1,y0,z0,x1,y0,z1,0,-1,0,u,v,color);
        face(vc,p,x1,y0,z0,x0,y0,z0,x0,y1,z0,x1,y1,z0,0,0,-1,u,v,color);
        face(vc,p,x0,y0,z1,x1,y0,z1,x1,y1,z1,x0,y1,z1,0,0,1,u,v,color);
        face(vc,p,x0,y0,z0,x0,y0,z1,x0,y1,z1,x0,y1,z0,-1,0,0,u,v,color);
        face(vc,p,x1,y0,z1,x1,y0,z0,x1,y1,z0,x1,y1,z1,1,0,0,u,v,color);
    }

    private static void face(VertexConsumer vc, PoseStack.Pose p,
                             float ax,float ay,float az,float bx,float by,float bz,
                             float cx,float cy,float cz,float dx,float dy,float dz,
                             float nx,float ny,float nz,float u,float v,int color) {
        vertex(vc,p,ax,ay,az,nx,ny,nz,u,v,color);
        vertex(vc,p,bx,by,bz,nx,ny,nz,u,v,color);
        vertex(vc,p,cx,cy,cz,nx,ny,nz,u,v,color);
        vertex(vc,p,dx,dy,dz,nx,ny,nz,u,v,color);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose p,float x,float y,float z,
                               float nx,float ny,float nz,float u,float v,int color) {
        vc.addVertex(p,x,y,z).setColor(255,255,255,(color >>> 24) & 255).setUv(u,v).setOverlay(0)
                .setLight(0xF000F0).setNormal(p,nx,ny,nz);
    }
}
