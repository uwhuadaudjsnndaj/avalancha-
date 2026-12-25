package com.ikorex.avalancha;

import net.minecraft.client.Minecraft;
import java.util.Map;
import java.util.HashMap;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.Input;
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
    private static final double CRUCERO = 0.36, RAPIDO = 0.48, ACELERA = 0.007, FRENA = 0.025;
    // grados: cuanto se puede girar desde la linea de la pista y que tan rapido responde
    private static final float ABERTURA = 55F, GIRO = 5F;

    private static final Set<Integer> esquiando = new HashSet<>();
    private static final Map<Integer, float[]> poses = new HashMap<>(); // {velocidad, giro}
    private static float pendiente, rumbo;
    private static boolean yo, iba;
    private static double velocidad;
    private static long recibido;

    /** Mientras esquias las teclas no hacen caminar: solo dirigen los esquis (se puede saltar). */
    private static final class Mandos extends Input {
        private final Minecraft mc;

        Mandos(Minecraft mc) {
            this.mc = mc;
        }

        @Override
        public void tick(boolean lento, float factor) {
            jumping = mc.options.keyJump.isDown();
        }
    }

    /** {velocidad en bloques por tick, giro de -1 a 1} para animar a cada esquiador. */
    static float[] pose(int id) {
        return poses.getOrDefault(id, new float[] {0F, 0F});
    }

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
        if (mc.isPaused()) return;
        if (!activo(p)) {
            iba = false;
            if (p != null && p.input instanceof Mandos) p.input = new KeyboardInput(mc.options);
            return;
        }
        if (!(p.input instanceof Mandos)) p.input = new Mandos(mc);
        if (!iba) {
            iba = true;
            rumbo = pendiente;
            velocidad = 0.12;
        }
        // A y D giran; al soltarlas los esquis vuelven solos a seguir la pista
        float lado = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
        float quiere = pendiente + lado * ABERTURA;
        rumbo += Mth.clamp(Mth.wrapDegrees(quiere - rumbo), -GIRO, GIRO);
        // W acelera, S frena hasta detenerte
        if (mc.options.keyDown.isDown()) velocidad = Math.max(0, velocidad - FRENA);
        else {
            double meta = mc.options.keyUp.isDown() ? RAPIDO : CRUCERO;
            velocidad += Mth.clamp(meta - velocidad, -ACELERA, ACELERA);
        }
        double rad = Math.toRadians(rumbo);
        Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(-Math.sin(rad) * velocidad, v.y, Math.cos(rad) * velocidad);
    }

    static void despues(Minecraft mc) {
        if (mc.level == null) {
            poses.clear();
            return;
        }
        if (mc.isPaused()) return;
        poses.keySet().removeIf(id -> !vigente() || !esquiando.contains(id));
        for (var j : mc.level.players()) {
            if (!lleva(j)) continue;
            j.walkAnimation.setSpeed(0F); // las piernas no caminan sobre los esquis
            double dx = j.getX() - j.xo, dz = j.getZ() - j.zo;
            float rapidez = (float) Math.sqrt(dx * dx + dz * dz);
            float[] pose = poses.computeIfAbsent(j.getId(), k -> new float[] {0F, 0F});
            float giro = 0F;
            if (rapidez > 0.03F) {
                float hacia = (float) Math.toDegrees(Math.atan2(-dx, dz));
                giro = Mth.clamp(Mth.wrapDegrees(hacia - pendiente) / ABERTURA, -1F, 1F);
                // el cuerpo y los esquis apuntan hacia donde se desliza
                j.yBodyRot += Mth.wrapDegrees(hacia - j.yBodyRot) * 0.6F;
            }
            pose[0] += (rapidez - pose[0]) * 0.25F;
            pose[1] += (giro - pose[1]) * 0.25F;
            if (rapidez > 0.15F) {
                int copos = 2 + (int) (Math.abs(pose[1]) * 6); // al girar levanta mas nieve
                for (int i = 0; i < copos; i++)
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, j.getX() - dx * 2 + (j.getRandom().nextDouble() - 0.5),
                            j.getY() + 0.1, j.getZ() - dz * 2 + (j.getRandom().nextDouble() - 0.5),
                            -dx * 0.2, 0.08, -dz * 0.2);
            }
        }
        LocalPlayer p = mc.player;
        if (!activo(p)) return;
        if (p.horizontalCollision) velocidad = 0.1; // chocar contra algo te frena
        if (p.onGround() && velocidad > 0.25 && p.tickCount % 6 == 0)
            p.playSound(SoundEvents.SNOW_STEP, 0.6F, 0.6F + (float) velocidad);
    }
}
