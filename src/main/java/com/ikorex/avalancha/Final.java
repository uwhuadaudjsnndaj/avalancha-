package com.ikorex.avalancha;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Final del evento: los que no clasificaron caen uno por uno y todos miran. */
final class Final {
    static final int VOCES = 200;

    private record Sitio(ServerLevel nivel, Vec3 pos, float yaw) {}

    private static final Map<UUID, Sitio> fila = new LinkedHashMap<>();
    private static final Set<UUID> publico = new HashSet<>();
    private static final Deque<UUID> turnos = new ArrayDeque<>();
    private static Sitio foco;
    private static UUID actual;
    private static int t, pausa;
    private static boolean corriendo;

    static boolean activo() {
        return corriendo;
    }

    static void empezar(MinecraftServer server, List<ServerPlayer> pierden) {
        limpiar();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) Juego.enviar(p, Red.CAIDO, List.of(-1));
        for (ServerPlayer p : pierden) {
            fila.put(p.getUUID(), new Sitio(p.serverLevel(), suelo(p), abajo(p)));
            turnos.add(p.getUUID());
        }
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isCreative()) continue; // el staff se mueve libre
            if (!p.isSpectator() || fila.containsKey(p.getUUID())) publico.add(p.getUUID());
            p.stopRiding();
            p.setGameMode(GameType.SPECTATOR);
            Juego.titulo(p, "§4§lFIN DEL TIEMPO", "§7Los que no llegaron...");
        }
        // con muchos eliminados se va mas rapido, siempre dando tiempo a la voz
        pausa = turnos.size() <= 20 ? Juego.TICKS_ESCENA + 10 : 64;
        t = -60;
        corriendo = true;
    }

    /** Direccion cuesta abajo: la camara se pone ahi para no quedar dentro de la montania. */
    private static float abajo(ServerPlayer p) {
        Juego.Punto a = Juego.datos.inicio, b = Juego.datos.fin;
        if (a == null || b == null) return p.getYRot();
        return (float) Math.toDegrees(Math.atan2(-(b.x - a.x), b.z - a.z));
    }

    private static Vec3 suelo(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        BlockPos b = p.blockPosition();
        for (int i = 0; i < 24 && !p.onGround(); i++) {
            BlockPos abajo = b.below(i);
            if (!l.getBlockState(abajo).getCollisionShape(l, abajo).isEmpty())
                return new Vec3(p.getX(), abajo.getY() + 1, p.getZ());
        }
        return p.position();
    }

    static void tick(MinecraftServer server) {
        if (!corriendo) return;
        t++;
        if (t < 0) return;
        if (actual == null || t >= pausa) {
            actual = null;
            foco = null;
            while (!turnos.isEmpty() && actual == null) {
                UUID id = turnos.poll();
                if (server.getPlayerList().getPlayer(id) != null) actual = id;
            }
            if (actual == null) {
                // espera a que termine la ultima escena
                if (server.getPlayerList().getPlayers().stream().noneMatch(p -> Juego.enEscena(p.getUUID())))
                    terminar(server);
                return;
            }
            t = 0;
            foco = fila.get(actual);
            ServerPlayer v = server.getPlayerList().getPlayer(actual);
            v.setGameMode(GameType.ADVENTURE);
            v.teleportTo(foco.nivel, foco.pos.x, foco.pos.y, foco.pos.z, foco.yaw, 0);
            v.setDeltaMovement(Vec3.ZERO);
        }
        camara(server);
        ServerPlayer v = server.getPlayerList().getPlayer(actual);
        if (v == null) return;
        if (t == 10) {
            Juego.ejecutar(v);
            Juego.anunciar(server, Juego.dorsal(v));
        }
    }

    /** Todos (menos la victima) se quedan delante de ella, mirandola. */
    private static void camara(MinecraftServer server) {
        double rad = Math.toRadians(foco.yaw);
        Vec3 ojo = foco.pos.add(-Math.sin(rad) * 6, 2.8, Math.cos(rad) * 6);
        Vec3 d = foco.pos.add(0, 1, 0).subtract(ojo.add(0, 1.62, 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.getUUID().equals(actual) || !p.isSpectator() || Juego.enEscena(p.getUUID())) continue;
            if (p.serverLevel() != foco.nivel || p.position().distanceToSqr(ojo) > 0.25)
                p.teleportTo(foco.nivel, ojo.x, ojo.y, ojo.z, yaw, pitch);
        }
    }

    private static void terminar(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (publico.contains(p.getUUID()) && !fila.containsKey(p.getUUID())) {
                p.setGameMode(GameType.ADVENTURE);
                Juego.Punto r = Juego.datos.refugio;
                ServerLevel l = r == null ? null : Juego.nivel(server, r);
                if (l != null) p.teleportTo(l, r.x, r.y, r.z, r.yaw, 0);
            }
        for (UUID id : fila.keySet()) Juego.datos.eliminados.add(id.toString());
        for (UUID id : publico)
            if (server.getPlayerList().getPlayer(id) == null) Juego.datos.eliminados.add(id.toString());
        limpiar();
        Juego.mostrarTabla(server);
        Juego.guardar();
    }

    /** Se corta el final (nueva ronda o reset): nadie se queda de espectador por error. */
    static void cancelar(MinecraftServer server) {
        if (!corriendo) return;
        for (UUID id : publico) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) p.setGameMode(GameType.ADVENTURE);
            else Juego.datos.eliminados.add(id.toString());
        }
        limpiar();
    }

    private static void limpiar() {
        fila.clear();
        publico.clear();
        turnos.clear();
        actual = null;
        foco = null;
        corriendo = false;
    }
}
