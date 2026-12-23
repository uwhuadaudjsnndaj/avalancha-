package com.ikorex.avalancha;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.List;

/** Menu final: podio, clasificados y eliminados. */
final class Resultados extends Screen {
    private final Tabla tabla;
    private int reloj, pagina;

    Resultados(Tabla tabla) {
        super(Component.literal("Resultados"));
        this.tabla = tabla;
    }

    private int paginas() {
        return Math.max(1, (Math.max(tabla.filas().size() - 3, tabla.eliminados().size()) + 3) / 4);
    }

    @Override
    public void tick() {
        reloj++;
        if (reloj % 80 == 0) pagina = (pagina + 1) % paginas();
        if (reloj == 10) Estilo.sonar(SoundEvents.PLAYER_LEVELUP, 1F);
    }

    private void fila(GuiGraphics g, String marca, String nombre, int x, int y, String color) {
        g.drawString(font, marca, x, y + 1, Estilo.BLANCO);
        Estilo.cabeza(g, nombre, x + 22, y, 9);
        g.drawString(font, color + font.plainSubstrByWidth(nombre, 96), x + 35, y + 1, Estilo.BLANCO);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        int x = width / 2 - 155, y = height / 2 - 116;
        float t = (reloj + parcial) / 20F;
        Estilo.panel(g, x, y, 310, 232, "§6§l✦ CLASIFICADOS " + tabla.filas().size() + "/" + tabla.cupo() + " ✦");

        // podio: 2, 1, 3 subiendo desde abajo
        int[] puesto = {1, 0, 2}, alto = {34, 48, 24}, color = {0xFFDCE6F0, 0xFFFFCD2D, 0xFFE09A5A};
        for (int i = 0; i < 3; i++) {
            int p = puesto[i], cx = x + 75 + i * 80;
            float v = Math.min(1F, Math.max(0F, t - 0.2F * i));
            int h = (int) (alto[i] * v), base = y + 124;
            g.fill(cx - 30, base - h, cx + 30, base, Estilo.alfa(color[i], 0.85F));
            g.drawCenteredString(font, "§l" + (p + 1), cx, base - h + 6, Estilo.BLANCO);
            if (p >= tabla.filas().size() || v < 1F) continue;
            String nombre = tabla.filas().get(p).nombre();
            Estilo.cabeza(g, nombre, cx - 8, base - h - 28, 16);
            g.drawCenteredString(font, font.plainSubstrByWidth(nombre, 72), cx, base - h - 10, Estilo.BLANCO);
        }

        g.drawString(font, "§a§l✔ Clasificados", x + 12, y + 132, Estilo.BLANCO);
        g.drawString(font, "§c§l☠ Eliminados", x + 162, y + 132, Estilo.BLANCO);
        g.fill(x + 154, y + 132, x + 155, y + 186, 0x60FFCD2D);
        for (int k = 0; k < 4; k++) {
            int ly = y + 143 + k * 11, i = 3 + pagina * 4 + k, j = pagina * 4 + k;
            if (i < tabla.filas().size()) fila(g, "§7" + (i + 1), tabla.filas().get(i).nombre(), x + 12, ly, "§f");
            if (j < tabla.eliminados().size()) fila(g, "§4✖", tabla.eliminados().get(j), x + 162, ly, "§c");
        }
        g.drawCenteredString(font, "§7Página " + (pagina + 1) + "/" + paginas(), width / 2, y + 190, Estilo.BLANCO);
        Estilo.boton(g, width / 2 - 40, y + 204, 80, 20, "Cerrar", Estilo.dentro(mx, my, width / 2 - 40, y + 204, 80, 20));
        // confeti a los lados
        int[] c = {0xFF2838, 0xFFC828, 0x3C8CE6, 0x28DC60};
        for (int i = 0; i < 60; i++) {
            int fx = (i * 67 + (int) (Math.sin(t * 2 + i) * 6) + width) % width;
            int fy = (int) ((i * 41 + t * (30 + i % 5 * 14)) % height);
            if (fx < x - 6 || fx > x + 314) g.fill(fx, fy, fx + 2, fy + 3, 0xFF000000 | c[i % 4]);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int boton) {
        if (!Estilo.dentro(mx, my, width / 2 - 40, height / 2 + 88, 80, 20)) return false;
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
