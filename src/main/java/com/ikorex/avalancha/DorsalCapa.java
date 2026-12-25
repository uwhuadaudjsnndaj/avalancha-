package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** El numero del jugador en la espalda. */
final class DorsalCapa extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    DorsalCapa(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) {
        super(padre);
    }

    @Override
    public void render(PoseStack pila, MultiBufferSource buffer, int luz, AbstractClientPlayer j, float paso,
                       float fuerza, float parcial, float edad, float yaw, float pitch) {
        int n = Dorsales.de(j.getId());
        if (n <= 0 || j.isInvisible()) return;
        String s = Integer.toString(n);
        float total = 0;
        for (char c : s.toCharArray()) total += Dorsales.tam(c - '0')[0];
        float escala = Math.min(0.32F / 72F, 0.46F / total);
        pila.pushPose();
        getParentModel().body.translateAndRotate(pila);
        PoseStack.Pose pose = pila.last();
        float x = total * escala / 2; // visto desde atras, la izquierda es +x
        for (char c : s.toCharArray()) {
            int[] t = Dorsales.tam(c - '0');
            float x2 = x - t[0] * escala, y = 0.12F, y2 = y + t[1] * escala, z = 0.19F;
            VertexConsumer v = buffer.getBuffer(RenderType.entityCutoutNoCull(Dorsales.textura("n" + c)));
            punto(v, pose, x, y, z, 0, 0, luz);
            punto(v, pose, x, y2, z, 0, 1, luz);
            punto(v, pose, x2, y2, z, 1, 1, luz);
            punto(v, pose, x2, y, z, 1, 0, luz);
            x = x2;
        }
        pila.popPose();
    }

    private static void punto(VertexConsumer v, PoseStack.Pose pose, float x, float y, float z, float u, float w, int luz) {
        v.addVertex(pose, x, y, z).setColor(-1).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(luz).setNormal(pose, 0, 0, 1);
    }
}
