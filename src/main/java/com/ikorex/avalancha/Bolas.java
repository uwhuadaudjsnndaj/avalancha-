package com.ikorex.avalancha;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Las bolas salen una por una, por turnos entre los puntos y con pausas distintas. */
final class Bolas {
    private static final Random AZAR = new Random();
    private static final List<Integer> turnos = new ArrayList<>();
    private static int espera;

    static void reiniciar() {
        turnos.clear();
        espera = 20;
    }

    static void tick(MinecraftServer server) {
        Juego.Datos d = Juego.datos;
        if (d.fin == null || d.bolas.isEmpty() || --espera > 0) return;
        // "intervalo" es cada cuanto repite un mismo punto; entre bolas hay al menos 8 ticks
        int base = Math.max(8, d.intervalo / d.bolas.size());
        espera = Math.max(8, (int) (base * (0.7 + AZAR.nextDouble() * 0.6)));
        if (turnos.isEmpty()) {
            for (int i = 0; i < d.bolas.size(); i++) turnos.add(i);
            Collections.shuffle(turnos, AZAR);
        }
        int i = turnos.remove(turnos.size() - 1);
        if (i >= d.bolas.size()) return;
        Juego.Punto s = d.bolas.get(i);
        ServerLevel l = Juego.nivel(server, s);
        if (l == null || !l.isLoaded(BlockPos.containing(s.x, s.y, s.z))) return;
        BolaNieve b = AvalanchaMod.BOLA.create(l);
        if (b == null) return;
        b.setPos(s.x + AZAR.nextDouble() * 3 - 1.5, s.y + 0.5, s.z + AZAR.nextDouble() * 3 - 1.5);
        b.lanzar(d.fin.vec(), d.velocidad);
        l.addFreshEntity(b);
        l.playSound(null, s.x, s.y, s.z, SoundEvents.SNOW_BREAK, SoundSource.HOSTILE, 2F, 0.6F);
    }
}
