package com.ikorex.avalancha;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Leaderboard que el servidor manda a cada jugador. */
public record Tabla(List<Fila> filas, int cupo, List<String> eliminados) implements CustomPacketPayload {
    public record Fila(UUID id, String nombre) { }

    public static final Type<Tabla> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath("avalancha", "tabla"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Tabla> CODEC =
            CustomPacketPayload.codec(Tabla::escribir, Tabla::leer);

    private void escribir(RegistryFriendlyByteBuf b) {
        b.writeVarInt(cupo);
        b.writeVarInt(filas.size());
        for (Fila f : filas) {
            b.writeUUID(f.id());
            b.writeUtf(f.nombre());
        }
        b.writeVarInt(eliminados.size());
        for (String nombre : eliminados) b.writeUtf(nombre);
    }

    private static Tabla leer(RegistryFriendlyByteBuf b) {
        int cupo = b.readVarInt();
        int n = b.readVarInt();
        List<Fila> filas = new ArrayList<>();
        for (int i = 0; i < n; i++) filas.add(new Fila(b.readUUID(), b.readUtf()));
        List<String> eliminados = new ArrayList<>();
        int m = b.readVarInt();
        for (int i = 0; i < m; i++) eliminados.add(b.readUtf());
        return new Tabla(filas, cupo, eliminados);
    }

    @Override
    public Type<Tabla> type() {
        return TYPE;
    }
}
