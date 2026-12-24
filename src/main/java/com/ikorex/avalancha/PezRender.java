package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Pez naranja que asoma la cabeza desde un balde de madera. */
public class PezRender implements BlockEntityRenderer<PezEntidad> {
    private static final int BRILLO = 0xF000F0;
    private final BlockRenderDispatcher bloques;

    public PezRender(BlockEntityRendererProvider.Context ctx) {
        bloques = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(PezEntidad be, float parcial, PoseStack pose, MultiBufferSource buffers, int luz, int overlay) {
        if (be.getLevel() == null) return;
        float t = be.getLevel().getGameTime() % 24000 + parcial;

        // balde de madera con aros de hierro y agua
        cubo(pose, buffers, luz, Blocks.SPRUCE_PLANKS, 0.5f, 0.04f, 0.5f, 0.6f, 0.08f, 0.6f);
        for (int lado = -1; lado <= 1; lado += 2) {
            cubo(pose, buffers, luz, Blocks.SPRUCE_PLANKS, 0.5f + lado * 0.31f, 0.26f, 0.5f, 0.08f, 0.5f, 0.7f);
            cubo(pose, buffers, luz, Blocks.SPRUCE_PLANKS, 0.5f, 0.26f, 0.5f + lado * 0.31f, 0.54f, 0.5f, 0.08f);
            for (float h : new float[] {0.11f, 0.41f}) {
                cubo(pose, buffers, luz, Blocks.IRON_BLOCK, 0.5f + lado * 0.355f, h, 0.5f, 0.02f, 0.05f, 0.73f);
                cubo(pose, buffers, luz, Blocks.IRON_BLOCK, 0.5f, h, 0.5f + lado * 0.355f, 0.73f, 0.05f, 0.02f);
            }
        }
        cubo(pose, buffers, luz, Blocks.LIGHT_BLUE_CONCRETE, 0.5f, 0.42f, 0.5f, 0.54f, 0.03f, 0.54f); // agua
        cubo(pose, buffers, luz, Blocks.SNOW_BLOCK, 0.2f, 0.53f, 0.3f, 0.14f, 0.06f, 0.24f);          // nieve en el borde

        pose.pushPose();
        pose.translate(0.5, 0.6 + Math.sin(t * 0.1) * 0.05, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(t * 1.2f));
        pose.mulPose(Axis.ZP.rotationDegrees(68 + (float) Math.sin(t * 0.2) * 8)); // asoma la cabeza
        pose.scale(0.8f, 0.8f, 0.8f);
        // medidas en pixeles (1/16); la cabeza mira hacia +X
        parte(pose, buffers, Blocks.ORANGE_CONCRETE, 0, 0, 0, 9, 6, 4);       // cuerpo
        parte(pose, buffers, Blocks.ORANGE_CONCRETE, 5.5f, 0, 0, 2, 5, 3.4f); // cabeza
        parte(pose, buffers, Blocks.ORANGE_CONCRETE, 7, -0.5f, 0, 1, 3, 2.4f);
        parte(pose, buffers, Blocks.WHITE_CONCRETE, 0.5f, -2.6f, 0, 8, 1.4f, 4.2f);   // panza
        parte(pose, buffers, Blocks.WHITE_CONCRETE, 1.5f, 0, 0, 1.2f, 6.2f, 4.2f);    // franjas
        parte(pose, buffers, Blocks.WHITE_CONCRETE, -2.5f, 0, 0, 1.2f, 6.2f, 4.2f);
        parte(pose, buffers, Blocks.RED_CONCRETE, -0.5f, 3.8f, 0, 5, 1.6f, 1);        // aleta de arriba
        parte(pose, buffers, Blocks.RED_CONCRETE, -1.5f, 5, 0, 2.5f, 1, 1);
        for (int lado = -1; lado <= 1; lado += 2) {
            parte(pose, buffers, Blocks.RED_CONCRETE, 1.5f, -1.5f, lado * 2.8f, 2.5f, 1, 1.8f); // aletas
            parte(pose, buffers, Blocks.WHITE_CONCRETE, 5.5f, 1, lado * 1.75f, 1.8f, 1.8f, 0.3f); // ojo
            parte(pose, buffers, Blocks.BLACK_CONCRETE, 5.8f, 1, lado * 1.95f, 1, 1, 0.3f);
        }
        // cola que se mueve
        pose.translate(-4.5 / 16, 0, 0);
        pose.mulPose(Axis.YP.rotationDegrees((float) Math.sin(t * 0.5) * 22f));
        parte(pose, buffers, Blocks.ORANGE_CONCRETE, -1, 0, 0, 2, 3, 2);
        parte(pose, buffers, Blocks.RED_CONCRETE, -2.5f, 1.8f, 0, 2, 3, 1);
        parte(pose, buffers, Blocks.RED_CONCRETE, -2.5f, -1.8f, 0, 2, 3, 1);
        pose.popPose();
    }

    private void parte(PoseStack pose, MultiBufferSource buffers, Block b, float x, float y, float z,
                       float ancho, float alto, float fondo) {
        cubo(pose, buffers, BRILLO, b, x / 16, y / 16, z / 16, ancho / 16, alto / 16, fondo / 16);
    }

    private void cubo(PoseStack pose, MultiBufferSource buffers, int luz, Block b, float x, float y, float z,
                      float ancho, float alto, float fondo) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(ancho, alto, fondo);
        pose.translate(-0.5f, -0.5f, -0.5f);
        bloques.renderSingleBlock(b.defaultBlockState(), pose, buffers, luz, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
