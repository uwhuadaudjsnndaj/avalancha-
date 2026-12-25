package com.ikorex.avalancha;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Fisica del esqui. El movimiento del jugador lo decide su propio cliente. */
final class Esqui {
    // bloques por tick: ajusta aqui si va muy rapido o muy lento
    private static final double MAXIMA = 0.65, FRENADO = 0.15, ACELERA = 0.012, FRENA = 0.04;
    private static final float GIRO = 6F, ABERTURA = 70F;

    private static final Set<Integer> esquiando = new HashSet<>();
    private static float pendiente, rumbo;
    private static boolean yo, iba;
    private static double velocidad;
    private static long recibido;

    static void recibir(List<Integer> n) {
        pendiente = n.get(0);
        yo = n.get(1) == 1;
        esquiando.clear();
        esquiando.addAll(n.subList(2, n.size()));
        recibido = System.currentTimeMillis();
    }

    private static boolean vigente() {
        return System.currentTimeMillis() - recibido < 1500;
    }

    static boolean lleva(Entity e) {
        return vigente() && esquiando.contains(e.getId());
    }

    private static boolean activo(LocalPlayer p) {
        return p != null && yo && vigente() && !p.isSpectator() && !p.getAbilities().flying;
    }

    static void antes(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (mc.isPaused() || !activo(p)) {
            if (!mc.isPaused()) iba = false;
            return;
        }
        if (!iba) {
            iba = true;
            rumbo = pendiente;
            velocidad = FRENADO;
        }
        // se gira hacia donde mira, pero nunca cuesta arriba
        float quiere = pendiente + Mth.clamp(Mth.wrapDegrees(p.getYRot() - pendiente), -ABERTURA, ABERTURA);
        rumbo += Mth.clamp(Mth.wrapDegrees(quiere - rumbo), -GIRO, GIRO);
        if (mc.options.keyDown.isDown()) velocidad = Math.max(FRENADO, velocidad - FRENA);
        else velocidad = Math.min(MAXIMA, velocidad + ACELERA);
        double rad = Math.toRadians(rumbo);
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(-Math.sin(rad) * velocidad, v.y, Math.cos(rad) * velocidad);
    }

    static void despues(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) return;
        for (var j : mc.level.players()) {
            if (!lleva(j)) continue;
            j.walkAnimation.setSpeed(0F); // las piernas no caminan sobre los esquis
            double dx = j.getX() - j.xo, dz = j.getZ() - j.zo;
            if (dx * dx + dz * dz > 0.04)
                for (int i = 0; i < 3; i++)
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, j.getX() - dx * 2 + (j.getRandom().nextDouble() - 0.5),
                            j.getY() + 0.1, j.getZ() - dz * 2 + (j.getRandom().nextDouble() - 0.5), -dx * 0.2, 0.08, -dz * 0.2);
        }
        LocalPlayer p = mc.player;
        if (!activo(p)) return;
        if (p.horizontalCollision) velocidad = FRENADO; // chocar contra algo te frena
        if (p.onGround() && velocidad > 0.3 && p.tickCount % 6 == 0)
            p.playSound(SoundEvents.SNOW_STEP, 0.6F, 0.6F + (float) velocidad);
    }
}
