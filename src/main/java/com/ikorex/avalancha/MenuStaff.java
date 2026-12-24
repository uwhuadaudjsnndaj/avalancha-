package com.ikorex.avalancha;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** Panel del staff con el estilo del Laberinto. */
final class MenuStaff extends Screen {
    private static final String[] AYUDA = {"Guarda aquí la salida de los jugadores", "Guarda aquí la meta: las bolas ruedan hacia ella",
            "Clic: agregar · Clic der.: quitar último · Shift + clic der.: todos", "Clic: guardar aquí · Clic der.: cambiar radio",
            "Coloca aquí al Pingüino Dormilón", "Plazas del refugio · Clic: +10 · Clic der.: -10", "Segundos entre bolas de un mismo punto",
            "Velocidad · Clic: subir · Clic der.: bajar", "Empieza una ronda con los puntos guardados", "Detiene sin eliminar a nadie",
            "Elimina a los que faltan y muestra resultados", "Shift + clic: borra el progreso, conserva los puntos", "Muestra los resultados",
            "Clic: poner un balde aquí · Clic der.: quitar todos",
            "Shift + clic: borra puntos, peces, pingüino y progreso"};
    private static final int[] ORDEN = {0, 1, 2, 3, 4, 13, 5, 6, 7, 8, 9, 10, 11, 12, 14};
    private List<Integer> n;

    MenuStaff(List<Integer> numeros) {
        super(Component.literal("Panel Avalancha"));
        n = numeros;
    }

    void actualizar(List<Integer> numeros) {
        n = numeros;
    }

    private int x() {
        return width / 2 - 150;
    }

    private int y() {
        return height / 2 - 100;
    }

    private static int lugar(int i) {
        for (int k = 0; k < ORDEN.length; k++) if (ORDEN[k] == i) return k;
        return 0;
    }

    private int bx(int i) {
        return x() + 8 + (lugar(i) % 3) * 96;
    }

    private int by(int i) {
        int k = lugar(i);
        return y() + 42 + (k / 3) * 24 + (k >= 9 ? 8 : 0);
    }

    private static String marca(int v) {
        return v > 0 ? "§a✔ §f" : "§c✘ §f";
    }

    private String texto(int i) {
        return switch (i) {
            case 0 -> marca(n.get(0)) + "Inicio";
            case 1 -> marca(n.get(1)) + "Meta";
            case 2 -> marca(n.get(2)) + "Bolas (" + n.get(2) + ")";
            case 3 -> marca(n.get(3)) + "Refugio (" + n.get(4) + " m)";
            case 4 -> "§bPoner pingüino";
            case 5 -> "§6Cupo: " + n.get(5);
            case 6 -> "§eBola cada " + n.get(6) + " s";
            case 7 -> "§dRapidez " + String.format(java.util.Locale.ROOT, "%.2f", n.get(7) / 100.0);
            case 8 -> "§a§lINICIAR";
            case 9 -> "§c§lDETENER";
            case 10 -> "§b§lTERMINAR";
            case 11 -> "§fBorrar ronda";
            case 13 -> marca(n.get(10) >= 3 ? 1 : 0) + "Peces (" + n.get(10) + ")";
            case 14 -> "§eRestablecer todo";
            default -> "§6Resultados";
        };
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        Estilo.panel(g, x(), y(), 300, 200, "§6§l❄ AVALANCHA NAVIDEÑA ❄");
        g.drawCenteredString(font, (n.get(8) == 1 ? "§a● En curso" : "§7○ Detenido") + " §8· §fClasificados §a"
                + n.get(9) + "§7/" + n.get(5), width / 2, y() + 29, Estilo.BLANCO);
        for (int i = 0; i < ORDEN.length; i++)
            Estilo.boton(g, bx(i), by(i), 92, 20, texto(i), Estilo.dentro(mx, my, bx(i), by(i), 92, 20));
        for (int i = 0; i < ORDEN.length; i++)
            if (Estilo.dentro(mx, my, bx(i), by(i), 92, 20))
                g.renderTooltip(font, Component.literal("§e" + AYUDA[i]), mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        for (int i = 0; i < ORDEN.length; i++) {
            if (!Estilo.dentro(mx, my, bx(i), by(i), 92, 20)) continue;
            if ((i == 11 || i == 14) && !hasShiftDown()) {
                Estilo.sonar(SoundEvents.ITEM_BREAK, 1.4F);
                return true;
            }
            Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
            ClientPlayNetworking.send(new Red.Accion(i == 2 && boton == 1 && hasShiftDown() ? 15 : i, boton == 1));
            if (i == 8 || i == 10 || i == 12) onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
