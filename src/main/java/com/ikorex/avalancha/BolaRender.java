package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Bola de nieve redonda, con textura de nieve apelmazada, que va rodando. */
public class BolaRender extends EntityRenderer<BolaNieve> {
    private static final ResourceLocation NIEVE = ResourceLocation.fromNamespaceAndPath("avalancha", "textures/entity/bola_nieve.png");
    private static final int ANILLOS = 20, GAJOS = 32;
    private static final float RADIO = 1.3f;

    public BolaRender(EntityRendererProvider.Context ctx) {
        super(ctx);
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

        esfera(pose, buffers, luz, RADIO);
        pose.popPose();
        super.render(e, yaw, parcial, pose, buffers, luz);
    }

    /** Esfera con bultos y la textura de nieve envuelta una sola vez. La usan las dos bolas gigantes. */
    static void esfera(PoseStack pose, MultiBufferSource buffers, int luz, float radio) {
        VertexConsumer v = buffers.getBuffer(RenderType.entitySolid(NIEVE));
        PoseStack.Pose p = pose.last();
        for (int i = 0; i < ANILLOS; i++)
            for (int j = 0; j < GAJOS; j++) {
                punto(v, p, i, j, radio, luz);
                punto(v, p, i + 1, j, radio, luz);
                punto(v, p, i + 1, j + 1, radio, luz);
                punto(v, p, i, j + 1, radio, luz);
            }
    }

    private static void punto(VertexConsumer v, PoseStack.Pose p, int i, int j, float radio, int luz) {
        double lat = Math.PI * i / ANILLOS - Math.PI / 2, lon = 2 * Math.PI * (j % GAJOS) / GAJOS;
        float nx = (float) (Math.cos(lat) * Math.cos(lon));
        float ny = (float) Math.sin(lat);
        float nz = (float) (Math.cos(lat) * Math.sin(lon));
        // bultos: el mismo vertice siempre tiene el mismo radio, para que no queden huecos
        boolean polo = i == 0 || i == ANILLOS;
        int ruido = polo ? 0 : Math.floorMod(i * 73 + (j % GAJOS) * 151, 11);
        float r = radio * (0.96f + ruido * 0.008f);
        v.addVertex(p, nx * r, ny * r, nz * r)
                .setColor(255, 255, 255, 255)
                .setUv((float) j / GAJOS, (float) i / ANILLOS)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(luz)
                .setNormal(p, nx, ny, nz);
    }

    @Override
    public ResourceLocation getTextureLocation(BolaNieve e) {
        return NIEVE;
    }
}
