package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Pez que flota y gira. */
public class PezRender implements BlockEntityRenderer<PezEntidad> {
    private final ItemRenderer items;
    private final ItemStack pez = new ItemStack(Items.COD);

    public PezRender(BlockEntityRendererProvider.Context ctx) {
        items = ctx.getItemRenderer();
    }

    @Override
    public void render(PezEntidad be, float parcial, PoseStack pose, MultiBufferSource buffers, int luz, int overlay) {
        if (be.getLevel() == null) return;
        float t = be.getLevel().getGameTime() % 24000 + parcial;
        pose.pushPose();
        pose.translate(0.5, 0.55 + Math.sin(t * 0.1) * 0.12, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(t * 3f));
        pose.scale(0.9f, 0.9f, 0.9f);
        items.renderStatic(pez, ItemDisplayContext.GROUND, 0xF000F0, OverlayTexture.NO_OVERLAY,
                pose, buffers, be.getLevel(), 0);
        pose.popPose();
    }
}
