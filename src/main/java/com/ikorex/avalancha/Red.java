package com.ikorex.avalancha;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/** Mensajes entre servidor y clientes. */
public final class Red {
    public static final int HUD = 0, PANEL = 1, TUTORIAL = 2, ESQUI = 3, DORSALES = 4, CAIDO = 5, CUENTA = 6;

    /** Servidor a cliente: HUD, panel del staff o tutorial. */
    public record Estado(int tipo, List<Integer> numeros) implements CustomPacketPayload {
        public static final Type<Estado> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("avalancha", "estado"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC =
                CustomPacketPayload.codec(Estado::escribir, Estado::leer);

        private void escribir(RegistryFriendlyByteBuf b) {
            b.writeVarInt(tipo);
            b.writeVarInt(numeros.size());
            for (int n : numeros) b.writeVarInt(n);
        }

        private static Estado leer(RegistryFriendlyByteBuf b) {
            int tipo = b.readVarInt();
            int cuantos = b.readVarInt();
            List<Integer> numeros = new ArrayList<>();
            for (int i = 0; i < cuantos; i++) numeros.add(b.readVarInt());
            return new Estado(tipo, numeros);
        }

        @Override
        public Type<Estado> type() {
            return TYPE;
        }
    }

    /** Cliente a servidor: boton del panel del staff. */
    public record Accion(int boton, boolean derecho) implements CustomPacketPayload {
        public static final Type<Accion> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("avalancha", "accion"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Accion> CODEC =
                CustomPacketPayload.codec(Accion::escribir, Accion::leer);

        private void escribir(RegistryFriendlyByteBuf b) {
            b.writeVarInt(boton);
            b.writeBoolean(derecho);
        }

        private static Accion leer(RegistryFriendlyByteBuf b) {
            return new Accion(b.readVarInt(), b.readBoolean());
        }

        @Override
        public Type<Accion> type() {
            return TYPE;
        }
    }
}
