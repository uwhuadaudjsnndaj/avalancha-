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
    private static boolean yo, iba, saltaba;
    // ticks desde que tocaste suelo, salto pedido hace poco, y duracion del salto en curso
    private static int sinSuelo, pedido, saltando;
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
            jumping = false; // el salto lo controla el esqui
        }
    }

    /** {velocidad en bloques por tick, giro de -1 a 1, en el aire de 0 a 1} para animar a cada esquiador. */
    static float[] pose(int id) {
        return poses.getOrDefault(id, new float[] {0F, 0F, 0F});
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
            sinSuelo = pedido = saltando = 0;
        }
        boolean enSuelo = p.onGround();
        sinSuelo = enSuelo ? 0 : sinSuelo + 1;
        if (saltando > 0) saltando = enSuelo && saltando < 8 ? 0 : saltando - 1;
        // un toque = un salto; se acepta un poco antes de caer o justo despues de salir de un borde
        boolean tecla = mc.options.keyJump.isDown();
        if (tecla && !saltaba) pedido = 5;
        else if (pedido > 0) pedido--;
        saltaba = tecla;
        // A y D giran; al soltarlas los esquis vuelven solos a seguir la pista
        float lado = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
        float quiere = pendiente + lado * ABERTURA;
        float giro = enSuelo ? GIRO : GIRO * 0.4F; // en el aire se gira menos
        rumbo += Mth.clamp(Mth.wrapDegrees(quiere - rumbo), -giro, giro);
        // W acelera, S frena hasta detenerte
        if (mc.options.keyDown.isDown()) velocidad = Math.max(0, velocidad - FRENA);
        else {
            double meta = mc.options.keyUp.isDown() ? RAPIDO : CRUCERO;
            velocidad += Mth.clamp(meta - velocidad, -ACELERA, ACELERA);
        }
        double rad = Math.toRadians(rumbo);
        Vec3 v = p.getDeltaMovement();
        double vy = v.y;
        if (pedido > 0 && sinSuelo <= 4 && saltando == 0) {
            vy = 0.46;
            saltando = 16;
            pedido = 0;
            p.playSound(SoundEvents.SNOW_BREAK, 0.8F, 1.3F);
        } else if (!enSuelo && saltando == 0 && sinSuelo <= 3 && vy <= 0
                && !mc.level.noCollision(p, p.getBoundingBox().move(0, -1.1, 0))) {
            vy = -0.5; // pegado a la pista al bajar escalones, sin rebotar
        }
        p.setDeltaMovement(-Math.sin(rad) * velocidad, vy, Math.cos(rad) * velocidad);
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
            float[] pose = poses.computeIfAbsent(j.getId(), k -> new float[] {0F, 0F, 0F});
            float giro = 0F;
            if (rapidez > 0.03F) {
                float hacia = (float) Math.toDegrees(Math.atan2(-dx, dz));
                giro = Mth.clamp(Mth.wrapDegrees(hacia - pendiente) / ABERTURA, -1F, 1F);
                // el cuerpo y los esquis apuntan hacia donde se desliza
                j.yBodyRot += Mth.wrapDegrees(hacia - j.yBodyRot) * 0.6F;
            }
            pose[0] += (rapidez - pose[0]) * 0.25F;
            pose[1] += (giro - pose[1]) * 0.25F;
            boolean aire = !j.onGround() && Math.abs(j.getY() - j.yo) > 0.04;
            if (pose[2] > 0.6F && j.onGround()) // aterrizaje: nube de nieve
                for (int i = 0; i < 18; i++)
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, j.getX(), j.getY() + 0.1, j.getZ(),
                            (j.getRandom().nextDouble() - 0.5) * 0.3, 0.08, (j.getRandom().nextDouble() - 0.5) * 0.3);
            pose[2] = aire ? Math.min(1F, pose[2] + 0.2F) : j.onGround() ? 0F : pose[2] * 0.8F;
            if (rapidez > 0.15F && !aire) {
                int copos = 2 + (int) (Math.abs(pose[1]) * 6); // al girar levanta mas nieve
                for (int i = 0; i < copos; i++)
                    mc.level.addParticle(ParticleTypes.SNOWFLAKE, j.getX() - dx * 2 + (j.getRandom().nextDouble() - 0.5),
                            j.getY() + 0.1, j.getZ() - dz * 2 + (j.getRandom().nextDouble() - 0.5),
                            -dx * 0.2, 0.08, -dz * 0.2);
            }
        }
        LocalPlayer p = mc.player;
        if (!activo(p)) return;
        // solo frena si de verdad quedaste trabado, no por rozar un borde
        double movido = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
        if (p.horizontalCollision && movido < velocidad * 0.5) velocidad = Math.max(0.1, velocidad * 0.85);
        if (p.onGround() && velocidad > 0.25 && p.tickCount % 6 == 0)
            p.playSound(SoundEvents.SNOW_STEP, 0.6F, 0.6F + (float) velocidad);
    }
}
