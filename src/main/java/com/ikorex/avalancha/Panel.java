package com.ikorex.avalancha;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** Parte del servidor del panel del staff (/avalancha menu). */
final class Panel {
    static void abrir(ServerPlayer p) {
        if (!ServerPlayNetworking.canSend(p, Red.Estado.TYPE)) return;
        Juego.Datos d = Juego.datos;
        ServerPlayNetworking.send(p, new Red.Estado(Red.PANEL, List.of(
                d.inicio == null ? 0 : 1, d.fin == null ? 0 : 1, d.bolas.size(), d.refugio == null ? 0 : 1,
                (int) d.radio, d.cupo, d.intervalo / 20, (int) Math.round(d.velocidad * 100),
                d.activo ? 1 : 0, d.clasificados.size(), d.puntosPez.size())));
    }

    static void ponerPez(ServerPlayer p) {
        BlockPos pos = p.blockPosition();
        if (!p.level().getBlockState(pos).canBeReplaced()) {
            p.displayClientMessage(Component.literal("§cAquí no cabe el balde: párate en un espacio libre"), false);
            return;
        }
        p.level().setBlockAndUpdate(pos, AvalanchaMod.PEZ.defaultBlockState());
        p.displayClientMessage(Component.literal("§b🐟 Balde con pez colocado. Total: §f" + Juego.datos.puntosPez.size()), false);
    }

    static void quitarPeces(MinecraftServer server) {
        for (Juego.Punto pt : List.copyOf(Juego.datos.puntosPez)) {
            ServerLevel l = Juego.nivel(server, pt);
            BlockPos pos = BlockPos.containing(pt.x, pt.y, pt.z);
            if (l != null && l.getBlockState(pos).is(AvalanchaMod.PEZ)) l.removeBlock(pos, false);
        }
        Juego.datos.puntosPez.clear();
    }

    static void accion(ServerPlayer p, Red.Accion a) {
        if (!p.hasPermissions(2)) return; // solo staff
        Juego.Datos d = Juego.datos;
        boolean der = a.derecho();
        switch (a.boton()) {
            case 0 -> d.inicio = Comandos.punto(p);
            case 1 -> d.fin = Comandos.punto(p);
            case 2 -> {
                if (der) { if (!d.bolas.isEmpty()) d.bolas.remove(d.bolas.size() - 1); }
                else {
                    d.bolas.add(Comandos.punto(p));
                    p.displayClientMessage(Component.literal("§b❄ Punto de bolas #" + d.bolas.size() + " §7en "
                            + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()
                            + (d.fin == null ? " §e(falta la meta)" : " §7→ hacia la meta")), false);
                }
            }
            case 14 -> Juego.restablecer(p.server);
            case 15 -> d.bolas.clear();
            case 3 -> {
                if (der) d.radio = d.radio >= 10 ? 3 : Math.floor(d.radio) + 1;
                else d.refugio = Comandos.punto(p);
            }
            case 4 -> Comandos.ponerPinguino(p);
            case 5 -> d.cupo = Math.max(1, Math.min(1000, d.cupo + (der ? -10 : 10)));
            case 6 -> d.intervalo = Math.max(20, Math.min(1200, d.intervalo + (der ? -20 : 20)));
            case 7 -> d.velocidad = Math.max(0.1, Math.min(1.5, d.velocidad + (der ? -0.05 : 0.05)));
            case 8 -> {
                String falta = Juego.falta(p.server);
                if (falta != null)
                    p.displayClientMessage(Component.literal("§c" + falta), false);
                else Juego.iniciar(p.server);
            }
            case 9 -> Juego.parar(p.server);
            case 10 -> Juego.terminar(p.server);
            case 11 -> { Juego.parar(p.server); Juego.restaurar(p.server); Juego.reiniciar(); }
            case 12 -> Juego.mostrarTabla(p.server);
            case 13 -> {
                if (der) quitarPeces(p.server);
                else ponerPez(p);
            }
            default -> { return; }
        }
        Juego.guardar();
        Juego.sonido(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f);
        if (a.boton() != 8 && a.boton() != 10 && a.boton() != 12) abrir(p);
    }
}
