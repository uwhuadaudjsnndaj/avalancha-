package com.ikorex.avalancha;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/** Mientras dura tu animacion de muerte la ves en tercera persona. */
final class Camara {
    private static CameraType antes;

    static void tick(Minecraft mc) {
        boolean escena = false;
        if (mc.level != null && mc.player != null)
            for (Entity e : mc.level.entitiesForRendering())
                if (e instanceof Hielo h && h.dueno().map(mc.player.getUUID()::equals).orElse(false)
                        && h.tickCount < Juego.TICKS_ESCENA - 2) {
                    escena = true;
                    break;
                }
        if (escena && antes == null) {
            antes = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (!escena && antes != null) {
            mc.options.setCameraType(antes);
            antes = null;
        }
    }
}
