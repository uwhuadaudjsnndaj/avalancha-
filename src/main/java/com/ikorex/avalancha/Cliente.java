package com.ikorex.avalancha;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
                (tabla, ctx) -> ctx.client().execute(() -> ctx.client().setScreen(new Resultados(tabla))));
        ClientPlayNetworking.registerGlobalReceiver(Red.Estado.TYPE, (estado, ctx) -> ctx.client().execute(() -> {
            if (estado.tipo() == Red.HUD) Hud.recibir(estado.numeros());
            else if (estado.tipo() == Red.TUTORIAL) ctx.client().setScreen(new Tutorial());
            else if (ctx.client().screen instanceof MenuStaff menu) menu.actualizar(estado.numeros());
            else ctx.client().setScreen(new MenuStaff(estado.numeros()));
        }));
        HudRenderCallback.EVENT.register(Hud::dibujar);
        ClientTickEvents.END_CLIENT_TICK.register(Camara::tick);
        BlockEntityRenderers.register(AvalanchaMod.PEZ_ENTIDAD, PezRender::new);
        BlockRenderLayerMap.INSTANCE.putBlock(AvalanchaMod.PEZ, RenderType.cutout());
        EntityRendererRegistry.register(AvalanchaMod.PINGUINO, PinguinoRender::new);
        EntityRendererRegistry.register(AvalanchaMod.BOLA, BolaRender::new);
    }
}
