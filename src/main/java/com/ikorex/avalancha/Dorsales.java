package com.ikorex.avalancha;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

import java.util.*;

/** Numeros de jugador, cuenta regresiva y voz de eliminados (lado cliente). */
final class Dorsales {
    // tamano real de cada textura
    private static final int[][] TAM = new int[10][];
    private static final Map<Integer, Integer> porEntidad = new HashMap<>();
    private static final Deque<Integer> voces = new ArrayDeque<>();
    private static int mio, cartel, cuenta = -1, esperaVoz;
    private static long recibido, cartelEn, cuentaEn;

    static ResourceLocation textura(String nombre) {
        return ResourceLocation.fromNamespaceAndPath(AvalanchaMod.ID, "textures/gui/" + nombre + ".png");
    }

    static int[] tam(int d) {
        return TAM[d];
    }

    static {
        int[][] t = {{57, 68},{36, 68},{52, 68},{54, 69},{58, 68},{52, 68},{54, 69},{46, 73},{54, 69},{52, 69}};
        System.arraycopy(t, 0, TAM, 0, 10);
    }

    static void recibir(List<Integer> n) {
        mio = n.get(0);
        porEntidad.clear();
        for (int i = 1; i + 1 < n.size(); i += 2) porEntidad.put(n.get(i), n.get(i + 1));
        recibido = System.currentTimeMillis();
    }

    static int de(int idEntidad) {
        return System.currentTimeMillis() - recibido < 1500 ? porEntidad.getOrDefault(idEntidad, 0) : 0;
    }

    static void caido(int numero) {
        if (numero < 0) voces.clear();
        else voces.add(numero);
    }

    static void cuenta(int n) {
        cuenta = n;
        cuentaEn = System.currentTimeMillis();
    }

    /** Las voces salen una por una para que no se pisen. */
    static void tick(Minecraft mc) {
        if (mc.level == null) {
            voces.clear();
            return;
        }
        if (esperaVoz > 0) {
            esperaVoz--;
            return;
        }
        Integer n = voces.poll();
        if (n == null) return;
        cartel = n;
        cartelEn = System.currentTimeMillis();
        esperaVoz = 60;
        if (n >= 1 && n <= Final.VOCES)
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
                    ResourceLocation.fromNamespaceAndPath(AvalanchaMod.ID, "voz." + n)), 1F, 1F));
    }

    static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui) return;
        long ahora = System.currentTimeMillis();
        int w = g.guiWidth(), h = g.guiHeight();
        // tu numero, arriba a la derecha dentro del marco
        if (mio > 0 && ahora - recibido < 1500) {
            g.blit(textura("marco"), w - 62, 4, 56, 60, 0, 0, 184, 198, 184, 198);
            numero(g, mio, w - 34, 22, 26, 40);
        }
        if (!(mc.screen instanceof Tutorial)) cuentaRegresiva(g, h / 2 - 70, 64);
        if (cartel > 0 && ahora - cartelEn < 2200) {
            numero(g, cartel, w / 2, h / 4 - 20, 44, 200);
            g.drawCenteredString(mc.font, "\u00a7c\u00a7lJUGADOR " + cartel + " ELIMINADO", w / 2, h / 4 + 30, 0xFFFFFFFF);
        }
    }

    static void cuentaRegresiva(GuiGraphics g, int y, int alto) {
        if (cuenta < 0 || System.currentTimeMillis() - cuentaEn >= 1100) return;
        int w = g.guiWidth();
        if (cuenta == 0) g.blit(textura("ya"), w / 2 - alto, y, alto * 2, alto, 0, 0, 130, 65, 130, 65);
        else numero(g, cuenta, w / 2, y, alto, 200);
    }

    private static void numero(GuiGraphics g, int n, int cx, int y, int alto, int maximo) {
        String s = Integer.toString(n);
        float escala = alto / 72F;
        int ancho = 0;
        for (char c : s.toCharArray()) ancho += TAM[c - '0'][0];
        escala = Math.min(escala, maximo / (float) ancho);
        int x = cx - Math.round(ancho * escala / 2);
        for (char c : s.toCharArray()) {
            int[] t = TAM[c - '0'];
            int dw = Math.round(t[0] * escala), dh = Math.round(t[1] * escala);
            g.blit(textura("n" + c), x, y, dw, dh, 0, 0, t[0], t[1], t[0], t[1]);
            x += dw;
        }
    }
}
