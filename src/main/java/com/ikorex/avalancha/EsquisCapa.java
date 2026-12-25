package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Esquis y bastones de caramelo, hechos con bloques pequeños. */
final class EsquisCapa extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    EsquisCapa(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> padre) {
        super(padre);
    }

    @Override
    public void render(PoseStack pila, MultiBufferSource buffer, int luz, AbstractClientPlayer j, float paso,
                       float fuerza, float parcial, float edad, float yaw, float pitch) {
        if (!Esqui.lleva(j) || j.isInvisible()) return;
        // en este espacio los pies estan en y = 1.5, "y" crece hacia abajo y -z es el frente
        for (float x : new float[] {-0.14F, 0.14F}) {
            for (int i = 0; i < 8; i++) // tabla a franjas
                caja(pila, buffer, luz, i % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE,
                        x - 0.07F, 1.45F, -0.85F + i * 0.19F, 0.14F, 0.05F, 0.19F);
            caja(pila, buffer, luz, Blocks.RED_CONCRETE, x - 0.07F, 1.38F, -0.97F, 0.14F, 0.07F, 0.13F); // punta
        }
        for (float x : new float[] {-0.45F, 0.45F}) {
            for (int i = 0; i < 6; i++) // baston
                caja(pila, buffer, luz, i % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE,
                        x - 0.025F, 0.66F + i * 0.13F, -0.1F, 0.05F, 0.13F, 0.05F);
            caja(pila, buffer, luz, Blocks.GRAY_CONCRETE, x - 0.07F, 1.38F, -0.145F, 0.14F, 0.04F, 0.14F);
        }
    }

    private static void caja(PoseStack pila, MultiBufferSource buffer, int luz, Block bloque,
                             float x, float y, float z, float ancho, float alto, float largo) {
        pila.pushPose();
        pila.translate(x, y, z);
        pila.scale(ancho, alto, largo);
        Minecraft.getInstance().getBlockRenderer()
                .renderSingleBlock(bloque.defaultBlockState(), pila, buffer, luz, OverlayTexture.NO_OVERLAY);
        pila.popPose();
    }
}
