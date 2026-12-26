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
    private static final double MAXIMA = 0.46, ACELERA = 0.012, ROCE = 0.008, FRENA = 0.03, REVERSA = 0.18;
    // grados: cuanto suman A y D a donde miras, y cuanto pueden girar los esquis por tick
    private static final float ABERTURA = 45F, GIRO = 7F;

    private static final Set<Integer> esquiando = new HashSet<>();
    private static final Map<Integer, float[]> poses = new HashMap<>(); // {velocidad, giro, aire, direccion}
    private static float rumbo;
    private static double antesX, antesY, antesZ;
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
        yo = n.get(0) == 1;
        esquiando.clear();
        esquiando.addAll(n.subList(1, n.size()));
        recibido = System.currentTimeMillis();
    }

    private static boolean vigente() {
        return System.currentTimeMillis() - recibido < 4000;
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
            rumbo = p.getYRot();
            velocidad = 0; // nunca arranca solo
            sinSuelo = pedido = saltando = 0;
            antesX = p.getX();
            antesY = p.getY();
            antesZ = p.getZ();
        }
        // si te teletransportaron (caida, golpe, staff) empiezas quieto
        if (Math.hypot(p.getX() - antesX, p.getZ() - antesZ) > 3) {
            velocidad = 0;
            antesY = p.getY();
        }
        double bajada = antesY - p.getY();
        antesX = p.getX();
        antesY = p.getY();
        antesZ = p.getZ();
        boolean enSuelo = p.onGround();
        sinSuelo = enSuelo ? 0 : sinSuelo + 1;
        if (saltando > 0) saltando = enSuelo && saltando < 8 ? 0 : saltando - 1;
        // un toque = un salto; se acepta un poco antes de caer o justo despues de salir de un borde
        boolean tecla = mc.options.keyJump.isDown();
        if (tecla && !saltaba) pedido = 5;
        else if (pedido > 0) pedido--;
        saltaba = tecla;
        // vas hacia donde miras; A y D inclinan el giro a los lados
        boolean adelante = mc.options.keyUp.isDown(), atras = mc.options.keyDown.isDown();
        float lado = (mc.options.keyRight.isDown() ? 1 : 0) - (mc.options.keyLeft.isDown() ? 1 : 0);
        if (velocidad < 0) lado = -lado; // en reversa, D tambien te lleva a la derecha
        float quiere = p.getYRot() + lado * ABERTURA;
        float giro = enSuelo ? GIRO : GIRO * 0.4F; // en el aire se gira menos
        if (Math.abs(velocidad) < 0.05) rumbo = quiere; // casi parado, los esquis apuntan de una vez
        else rumbo += Mth.clamp(Mth.wrapDegrees(quiere - rumbo), -giro, giro);
        // W avanza; S frena y, si sigues presionando, da reversa; sin tocar nada te detienes
        if (atras) velocidad -= velocidad > 0 ? FRENA : ACELERA;
        else if (adelante) velocidad += velocidad < 0 ? FRENA : ACELERA;
        else velocidad -= Math.signum(velocidad) * Math.min(ROCE, Math.abs(velocidad));
        if (velocidad > 0.05 && bajada > 0.05) velocidad += 0.006; // en bajada corre un poco mas
        if (velocidad > 0.2 && bajada < -0.05) velocidad = Math.max(0.2, velocidad - 0.02); // subiendo cuesta
        velocidad = Mth.clamp(velocidad, -REVERSA, MAXIMA);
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
            float[] pose = poses.computeIfAbsent(j.getId(), k -> new float[] {0F, 0F, 0F, j.getYRot()});
            float giro = 0F;
            if (rapidez > 0.03F) {
                float hacia = (float) Math.toDegrees(Math.atan2(-dx, dz));
                giro = Mth.clamp(Mth.wrapDegrees(hacia - pose[3]) / 5F, -1F, 1F); // se inclina al girar
                pose[3] = hacia;
                // en reversa el esquiador sigue mirando al frente, no se voltea
                if (Math.abs(Mth.wrapDegrees(hacia - j.yHeadRot)) > 100F) hacia += 180F;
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
        if (p.horizontalCollision && movido < Math.abs(velocidad) * 0.5) velocidad *= 0.85;
        if (p.onGround() && velocidad > 0.25 && p.tickCount % 6 == 0)
            p.playSound(SoundEvents.SNOW_STEP, 0.6F, 0.6F + (float) velocidad);
    }
}
