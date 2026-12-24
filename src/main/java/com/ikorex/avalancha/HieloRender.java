package com.ikorex.avalancha;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 0-20 púas y hielo · 20-45 tiembla y cae la bola · 45 estalla · 45-80 sube el alma. */
public class HieloRender extends EntityRenderer<Hielo> {
    private final BlockRenderDispatcher bloques;
    private final ItemRenderer items;

    public HieloRender(EntityRendererProvider.Context ctx) {
        super(ctx);
        bloques = ctx.getBlockRenderDispatcher();
        items = ctx.getItemRenderer();
    }

    private static float tope(float v) {
        return Math.max(0, Math.min(1, v));
    }

    @Override
    public void render(Hielo e, float yaw, float parcial, PoseStack pose, MultiBufferSource buffers, int luz) {
        float t = e.tickCount + parcial;
        float imp = Juego.TICKS_IMPACTO;

        if (t < imp) {
            // púas de hielo que brotan una tras otra
            for (int i = 0; i < 8; i++) {
                float s = tope((t - i) / 8f);
                double a = i * Math.PI / 4;
                float h = (i % 2 == 0 ? 1.3f : 0.8f) * s;
                cubo(pose, buffers, luz, Blocks.PACKED_ICE, (float) Math.cos(a) * 1.1f, h / 2,
                        (float) Math.sin(a) * 1.1f, 0.25f, h, 0.25f, i * 45, 0);
            }
            float sube = tope((t - 6) / 16f);
            float tiembla = (float) Math.sin(t * 3) * 0.08f * tope((t - 20) / 25f);
            if (sube > 0)
                cubo(pose, buffers, luz, Blocks.ICE, tiembla, 1.05f * sube, 0, 1.15f, 2.1f * sube, 1.15f, 0, 0);
            if (t > 28) { // bola gigante que cae acelerando
                float c = tope((t - 28) / (imp - 28));
                float y = 2.9f + 7f * (1 - c * c);
                // aro de aviso que se cierra en el suelo antes del golpe
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8;
                    float rad = 2.6f - 1.4f * c;
                    cubo(pose, buffers, 0xF000F0, Blocks.RED_CONCRETE, (float) Math.cos(a) * rad, 0.04f,
                            (float) Math.sin(a) * rad, 0.2f, 0.06f, 0.2f, 0, 0);
                }
                for (int x = -2; x <= 2; x++)
                    for (int yy = -2; yy <= 2; yy++)
                        for (int z = -2; z <= 2; z++) {
                            int d = x * x + yy * yy + z * z;
                            if (d > 6 || d < 3) continue;
                            cubo(pose, buffers, luz, Blocks.SNOW_BLOCK, x * 0.38f, y + yy * 0.38f, z * 0.38f,
                                    0.4f, 0.4f, 0.4f, 0, 0);
                        }
            }
        } else {
            float d = t - imp;
            // trozos que salen volando, rebotan contra el suelo y se encogen
            float tam = 1 - tope((d - 18) / 15f);
            for (int i = 0; i < 28 && tam > 0; i++) {
                float a = i * 2.4f;
                float fuerza = 0.09f + (i % 5) * 0.025f;
                float y = Math.max(0.12f, 1 + (0.12f + (i % 7) * 0.045f) * d - 0.0224f * d * d);
                boolean suelo = y <= 0.12f;
                float r = fuerza * Math.min(d, 16);
                float lado = (0.18f + (i % 3) * 0.07f) * tam;
                cubo(pose, buffers, luz, i % 3 == 0 ? Blocks.SNOW_BLOCK : Blocks.ICE, (float) Math.cos(a) * r, y,
                        (float) Math.sin(a) * r, lado, lado, lado, i * 40 + Math.min(d, 16) * 20, suelo ? 0 : d * 25);
            }
            // onda de choque
            if (d < 14)
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI / 12;
                    float r = 0.5f + d * 0.22f;
                    float s = 0.3f * (1 - d / 14f);
                    cubo(pose, buffers, luz, Blocks.SNOW_BLOCK, (float) Math.cos(a) * r, s / 2,
                            (float) Math.sin(a) * r, s, s, s, i * 15, 0);
                }
            if (d > 6) alma(e, t, d - 6, pose, buffers);
        }
        super.render(e, yaw, parcial, pose, buffers, luz);
    }

    /** La cabeza del eliminado sube girando con un halo y se desvanece. */
    private void alma(Hielo e, float t, float d, PoseStack pose, MultiBufferSource buffers) {
        float tam = tope(d / 6f) * (1 - tope((d - 20) / 9f));
        if (tam <= 0) return;
        ItemStack cabeza = new ItemStack(Items.PLAYER_HEAD);
        var red = Minecraft.getInstance().getConnection();
        PlayerInfo info = red == null ? null : e.dueno().map(red::getPlayerInfo).orElse(null);
        if (info != null) cabeza.set(DataComponents.PROFILE, new ResolvableProfile(info.getProfile()));

        float x = (float) Math.sin(d * 0.3) * 0.2f;
        float y = 0.8f + d * 0.09f;
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.YP.rotationDegrees(d * 18));
        pose.scale(1.8f * tam, 1.8f * tam, 1.8f * tam);
        items.renderStatic(cabeza, ItemDisplayContext.GROUND, 0xF000F0, OverlayTexture.NO_OVERLAY,
                pose, buffers, e.level(), 0);
        pose.popPose();
        for (int i = 0; i < 10; i++) { // halo
            double a = i * Math.PI / 5 + t * 0.15;
            cubo(pose, buffers, 0xF000F0, Blocks.GOLD_BLOCK, x + (float) Math.cos(a) * 0.45f * tam, y + 0.8f * tam,
                    (float) Math.sin(a) * 0.45f * tam, 0.13f * tam, 0.07f * tam, 0.13f * tam, 0, 0);
        }
    }

    /** Un bloque centrado en (x,y,z) con su tamaño y giro. */
    private void cubo(PoseStack pose, MultiBufferSource buffers, int luz, Block bloque, float x, float y, float z,
                      float ancho, float alto, float fondo, float giroY, float giroX) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(giroY));
        pose.mulPose(Axis.XP.rotationDegrees(giroX));
        pose.scale(ancho, alto, fondo);
        pose.translate(-0.5f, -0.5f, -0.5f);
        bloques.renderSingleBlock(bloque.defaultBlockState(), pose, buffers, luz, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(Hielo e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
