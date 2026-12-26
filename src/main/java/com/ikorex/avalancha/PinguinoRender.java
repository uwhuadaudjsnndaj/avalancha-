package com.ikorex.avalancha;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/** Dibuja los modelos de Blockbench ya convertidos a caras (x,y,z,u,v por vértice). */
public class PinguinoRender extends EntityRenderer<Pinguino> {
    private static final ResourceLocation TEXTURA =
            ResourceLocation.fromNamespaceAndPath(AvalanchaMod.ID, "textures/entity/pinguino.png");
    private final float[][] despierto = leer("despierto");
    private final float[][] dormido = leer("dormido");
    private static final float ESCALA = 3.6f;

    public PinguinoRender(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 1.8f;
    }

    private static float[][] leer(String nombre) {
        String ruta = "/assets/avalancha/modelos/" + nombre + ".json";
        try (Reader r = new InputStreamReader(PinguinoRender.class.getResourceAsStream(ruta), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(r, float[][].class);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo leer " + ruta, e);
        }
    }

    @Override
    public void render(Pinguino e, float yaw, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        float t = e.tickCount + parcial;
        float desde = t - e.cambio; // ticks desde que despertó o se volvió a dormir
        boolean arriba = e.despierto();

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180f - e.getYRot()));

        Anim an = Anim.de(arriba, t, desde);
        pose.translate(0, an.salto * ESCALA / 1.2f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(an.giro));
        pose.mulPose(Axis.ZP.rotationDegrees(an.balanceo));
        pose.scale(ESCALA * an.ancho, ESCALA * an.alto, ESCALA * an.ancho);

        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURA));
        if (arriba) {
            // piezas del modelo: 0-3 patas, 4-6 cuerpo, 7-8 y 9-10 alas, 11 cuello, 12-14 cabeza
            for (int i = 0; i < 4; i++) {
                pose.pushPose();
                pose.translate(0, (i == 1 || i == 3) ? an.pataIzq : an.pataDer, 0);
                piezas(pose, vc, despierto, i, i + 1, luz);
                pose.popPose();
            }
            piezas(pose, vc, despierto, 4, 7, luz);
            girar(pose, vc, 7, 9, -0.32f, 0.88f, Axis.ZP.rotationDegrees(-an.alaIzq), luz);
            girar(pose, vc, 9, 11, 0.32f, 0.88f, Axis.ZP.rotationDegrees(an.alaDer), luz);
            piezas(pose, vc, despierto, 11, 12, luz);
            girar(pose, vc, 12, 15, 0f, 0.96f,
                    Axis.ZP.rotationDegrees(an.cabeza).mul(Axis.XP.rotationDegrees(an.cabeceo)), luz);
        } else {
            piezas(pose, vc, dormido, 0, dormido.length / 6, luz);
        }
        pose.popPose();

        if (!arriba) zetas(t, pose, buffers, luz);
        super.render(e, yaw, parcial, pose, buffers, luz);
    }

    private void girar(PoseStack pose, VertexConsumer vc, int de, int hasta, float x, float y,
                       Quaternionf giro, int luz) {
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(giro);
        pose.translate(-x, -y, 0);
        piezas(pose, vc, despierto, de, hasta, luz);
        pose.popPose();
    }

    private static void piezas(PoseStack pose, VertexConsumer vc, float[][] modelo, int de, int hasta, int luz) {
        PoseStack.Pose p = pose.last();
        for (int c = de * 6; c < hasta * 6; c++) {
            float[] q = modelo[c];
            Vector3f a = new Vector3f(q[5] - q[0], q[6] - q[1], q[7] - q[2]);
            Vector3f n = a.cross(new Vector3f(q[10] - q[0], q[11] - q[1], q[12] - q[2])).normalize();
            for (int i = 0; i < 20; i += 5) {
                vc.addVertex(p, q[i], q[i + 1], q[i + 2]).setColor(-1).setUv(q[i + 3], q[i + 4])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(luz).setNormal(p, n.x, n.y, n.z);
            }
        }
    }

    /** Tres "Z" que suben flotando mientras duerme. */
    private void zetas(float t, PoseStack pose, MultiBufferSource buffers, int luz) {
        for (int i = 0; i < 3; i++) {
            float f = (t / 60f + i / 3f) % 1f;
            pose.pushPose();
            pose.translate(Math.sin(f * 6) * 0.6, 3.3 + f * 3.6, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            float tam = 0.06f + 0.075f * f;
            pose.scale(tam, -tam, tam);
            int alfa = 40 + (int) (215 * (1f - f));
            getFont().drawInBatch("Z", -3, 0, (alfa << 24) | 0xBFE9FF, false, pose.last().pose(),
                    buffers, Font.DisplayMode.NORMAL, 0, luz);
            pose.popPose();
        }
    }

    /** Sin letrero: tampoco el que ya estaba guardado en el mundo ni al apuntarle. */
    @Override
    protected boolean shouldShowName(Pinguino e) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(Pinguino e) {
        return TEXTURA;
    }
}
