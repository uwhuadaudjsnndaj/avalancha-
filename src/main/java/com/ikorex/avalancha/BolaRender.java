package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/** Bola redonda hecha de mini bloques de nieve que va rodando. */
public class BolaRender extends EntityRenderer<BolaNieve> {
    private final BlockRenderDispatcher bloques;

    public BolaRender(EntityRendererProvider.Context ctx) {
        super(ctx);
        bloques = ctx.getBlockRenderDispatcher();
        shadowRadius = 1.3f;
    }

    @Override
    public void render(BolaNieve e, float yaw, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        float t = e.tickCount + parcial;
        float crece = Math.min(1f, 0.2f + t / 15f);                 // nace pequeña y crece
        float salto = (float) Math.abs(Math.sin(t * 0.3));          // va dando botes
        float aplasta = salto < 0.3f ? (0.3f - salto) * 0.5f : 0f;  // se aplasta al tocar el suelo

        pose.pushPose();
        pose.translate(0, salto * 0.35, 0);
        pose.scale(crece * (1f + aplasta), crece * (1f - aplasta), crece * (1f + aplasta));
        pose.translate(0, 1.25, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees((e.tickCount + parcial) * 18f));
        float lado = 2.7f / 7f;
        for (int x = -3; x <= 3; x++)
            for (int y = -3; y <= 3; y++)
                for (int z = -3; z <= 3; z++) {
                    int d = x * x + y * y + z * z;
                    if (d > 12 || d < 6) continue; // solo la cáscara
                    pose.pushPose();
                    pose.translate((x - 0.5f) * lado, (y - 0.5f) * lado, (z - 0.5f) * lado);
                    pose.scale(lado, lado, lado);
                    bloques.renderSingleBlock(Blocks.SNOW_BLOCK.defaultBlockState(), pose, buffers, luz, OverlayTexture.NO_OVERLAY);
                    pose.popPose();
                }
        pose.popPose();
        super.render(e, yaw, parcial, pose, buffers, luz);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(BolaNieve e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
