package com.ikorex.avalancha;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class AvalanchaMod implements ModInitializer {
    public static final String ID = "avalancha";

    public static final Block PEZ = new PezBlock(BlockBehaviour.Properties.of()
            .strength(-1.0f, 3600000.0f).noCollission().noOcclusion().lightLevel(s -> 9));

    public static final BlockEntityType<PezEntidad> PEZ_ENTIDAD =
            BlockEntityType.Builder.of(PezEntidad::new, PEZ).build(null);

    public static final EntityType<Pinguino> PINGUINO = EntityType.Builder
            .<Pinguino>of(Pinguino::new, MobCategory.MISC)
            .sized(3.6f, 4.8f).clientTrackingRange(10).build("pinguino");

    public static final EntityType<BolaNieve> BOLA = EntityType.Builder
            .<BolaNieve>of(BolaNieve::new, MobCategory.MISC)
            .sized(2.5f, 2.5f).clientTrackingRange(12).updateInterval(1).noSave().build("bola_nieve");

    public static final EntityType<Hielo> HIELO = EntityType.Builder
            .<Hielo>of(Hielo::new, MobCategory.MISC)
            .sized(1.1f, 2.1f).clientTrackingRange(10).noSave().build("hielo");

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        for (int i = 1; i <= Final.VOCES; i++)
            Registry.register(BuiltInRegistries.SOUND_EVENT, id("voz." + i),
                    net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id("voz." + i)));
        Registry.register(BuiltInRegistries.BLOCK, id("pez_congelado"), PEZ);
        Item pezItem = Registry.register(BuiltInRegistries.ITEM, id("pez_congelado"),
                new BlockItem(PEZ, new Item.Properties()));
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("pez_congelado"), PEZ_ENTIDAD);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, id("pinguino"), PINGUINO);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, id("bola_nieve"), BOLA);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, id("hielo"), HIELO);
        PayloadTypeRegistry.playS2C().register(Tabla.TYPE, Tabla.CODEC);
        PayloadTypeRegistry.playS2C().register(Red.Estado.TYPE, Red.Estado.CODEC);
        PayloadTypeRegistry.playC2S().register(Red.Accion.TYPE, Red.Accion.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Red.Accion.TYPE,
                (accion, contexto) -> Panel.accion(contexto.player(), accion));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(e -> e.accept(pezItem));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> Comandos.registrar(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(Juego::cargar);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> Juego.cerrar());
        ServerTickEvents.END_SERVER_TICK.register(Juego::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> Juego.salio(handler.player));
        // durante el evento nadie muere (caídas, golpes, frío...). /kill sigue funcionando
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entidad, fuente, cantidad) ->
                !(entidad instanceof ServerPlayer p && Juego.protegido(p))
                        || fuente.is(DamageTypeTags.BYPASSES_INVULNERABILITY));
    }
}
