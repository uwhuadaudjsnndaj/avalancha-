package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Bola de nieve redonda, con bultos, trozos de hielo y piedras, que va rodando. */
public class BolaRender extends EntityRenderer<BolaNieve> {
    private static final ResourceLocation NIEVE = ResourceLocation.withDefaultNamespace("textures/block/snow.png");
    private static final int ANILLOS = 14, GAJOS = 20;
    private static final float RADIO = 1.3f;
    private final BlockRenderDispatcher bloques;

    public BolaRender(EntityRendererProvider.Context ctx) {
        super(ctx);
        bloques = ctx.getBlockRenderDispatcher();
        shadowRadius = 1.3f;
    }

    @Override
    public void render(BolaNieve e, float yaw, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        float t = e.tickCount + parcial;
        float crece = Math.min(1f, 0.2f + t / 15f);
        float salto = (float) Math.abs(Math.sin(t * 0.3));
        float aplasta = salto < 0.3f ? (0.3f - salto) * 0.35f : 0f;

        pose.pushPose();
        pose.translate(0, salto * 0.35, 0);
        pose.scale(crece * (1f + aplasta), crece * (1f - aplasta), crece * (1f + aplasta));
        pose.translate(0, RADIO, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(t * 14f));

        VertexConsumer v = buffers.getBuffer(RenderType.entitySolid(NIEVE));
        PoseStack.Pose p = pose.last();
        for (int i = 0; i < ANILLOS; i++)
            for (int j = 0; j < GAJOS; j++) {
                punto(v, p, i, j, 0, 0, luz);
                punto(v, p, i + 1, j, 0, 1, luz);
                punto(v, p, i + 1, j + 1, 1, 1, luz);
                punto(v, p, i, j + 1, 1, 0, luz);
            }

        // trozos incrustados que dejan ver el giro
        for (int i = 0; i < 16; i++) {
            double y = 1 - 2 * (i + 0.5) / 16, r = Math.sqrt(1 - y * y), a = i * 2.399963;
            Block bloque = i % 4 == 0 ? Blocks.STONE : i % 2 == 0 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK;
            float lado = 0.22f + (i % 3) * 0.08f;
            pose.pushPose();
            pose.translate(Math.cos(a) * r * RADIO, y * RADIO, Math.sin(a) * r * RADIO);
            pose.mulPose(Axis.YP.rotationDegrees(i * 37));
            pose.mulPose(Axis.ZP.rotationDegrees(i * 53));
            pose.scale(lado, lado, lado);
            pose.translate(-0.5f, -0.5f, -0.5f);
            bloques.renderSingleBlock(bloque.defaultBlockState(), pose, buffers, luz, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
        super.render(e, yaw, parcial, pose, buffers, luz);
    }

    private void punto(VertexConsumer v, PoseStack.Pose p, int i, int j, float u, float w, int luz) {
        double lat = Math.PI * i / ANILLOS - Math.PI / 2, lon = 2 * Math.PI * (j % GAJOS) / GAJOS;
        float nx = (float) (Math.cos(lat) * Math.cos(lon));
        float ny = (float) Math.sin(lat);
        float nz = (float) (Math.cos(lat) * Math.sin(lon));
        // bultos: el mismo vertice siempre tiene el mismo radio, para que no queden huecos
        boolean polo = i == 0 || i == ANILLOS;
        int ruido = polo ? 0 : Math.floorMod(i * 73 + (j % GAJOS) * 151, 11);
        float r = RADIO * (0.95f + ruido * 0.01f);
        int tono = 215 + ruido * 4;
        v.addVertex(p, nx * r, ny * r, nz * r)
                .setColor(tono, tono + 3 > 255 ? 255 : tono + 3, 255, 255)
                .setUv(u, w)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(luz)
                .setNormal(p, nx, ny, nz);
    }

    @Override
    public ResourceLocation getTextureLocation(BolaNieve e) {
        return NIEVE;
    }
}
