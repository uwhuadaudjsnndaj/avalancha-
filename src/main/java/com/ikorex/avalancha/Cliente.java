package com.ikorex.avalancha;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class Cliente implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(AvalanchaMod.HIELO, HieloRender::new);
        ClientPlayNetworking.registerGlobalReceiver(Tabla.TYPE,
                (tabla, ctx) -> ctx.client().execute(() -> TablaHud.mostrar(tabla)));
        ClientPlayConnectionEvents.DISCONNECT.register((h, c) -> TablaHud.ocultar());
        HudRenderCallback.EVENT.register(TablaHud::dibujar);
        BlockEntityRenderers.register(AvalanchaMod.PEZ_ENTIDAD, PezRender::new);
        BlockRenderLayerMap.INSTANCE.putBlock(AvalanchaMod.PEZ, RenderType.cutout());
        EntityRendererRegistry.register(AvalanchaMod.PINGUINO, PinguinoRender::new);
        EntityRendererRegistry.register(AvalanchaMod.BOLA, BolaRender::new);
    }
}
