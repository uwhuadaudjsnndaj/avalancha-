package com.ikorex.avalancha;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;

/** Leaderboard animado: entra desde arriba y pasa las páginas solo. */
public class TablaHud {
    private static final int POR_PAGINA = 10;
    private static final long PAGINA_MS = 4000;
    private static Tabla tabla;
    private static long inicio;

    public static void mostrar(Tabla t) {
        tabla = t;
        inicio = System.currentTimeMillis();
    }

    public static void ocultar() {
        tabla = null;
    }

    public static void dibujar(GuiGraphics g, DeltaTracker delta) {
        if (tabla == null) return;
        Minecraft mc = Minecraft.getInstance();
        long t = System.currentTimeMillis() - inicio;
        int paginas = Math.max(1, (tabla.filas().size() + POR_PAGINA - 1) / POR_PAGINA);
        long total = Math.max(20000, paginas * PAGINA_MS + 3000);
        if (t > total) {
            tabla = null;
            return;
        }
        // entra y sale deslizándose
        float f = Math.min(1f, Math.min(t / 600f, (total - t) / 600f));
        f = 1 - (1 - f) * (1 - f) * (1 - f);
        int ancho = 200, alto = 48 + POR_PAGINA * 13;
        int x = (g.guiWidth() - ancho) / 2;
        int y = (int) (-alto + (alto + (g.guiHeight() - alto) / 2) * f);

        g.fill(x - 2, y - 2, x + ancho + 2, y + alto + 2, 0xFF7FD4FF);
        g.fill(x, y, x + ancho, y + alto, 0xF0101C34);
        g.fill(x, y, x + ancho, y + 30, 0xFF1D3F6E);
        g.drawCenteredString(mc.font, "§b§l❄ CLASIFICADOS ❄", x + ancho / 2, y + 6, 0xFFFFFF);
        g.drawCenteredString(mc.font, tabla.filas().size() + " / " + tabla.cupo(), x + ancho / 2, y + 18, 0xBFE9FF);

        int pagina = (int) (t / PAGINA_MS % paginas);
        long enPagina = t % PAGINA_MS;
        for (int i = 0; i < POR_PAGINA && pagina * POR_PAGINA + i < tabla.filas().size(); i++) {
            if (enPagina < i * 60) break; // las filas aparecen una a una
            int puesto = pagina * POR_PAGINA + i + 1;
            Tabla.Fila fila = tabla.filas().get(puesto - 1);
            int fy = y + 34 + i * 13;
            int color = puesto == 1 ? 0xFFD54A : puesto == 2 ? 0xDCE6F0 : puesto == 3 ? 0xE09A5A : 0xFFFFFF;
            boolean yo = mc.player != null && mc.player.getUUID().equals(fila.id());
            g.fill(x + 4, fy - 1, x + ancho - 4, fy + 11, yo ? 0x8040C060 : i % 2 == 0 ? 0x30FFFFFF : 0x18FFFFFF);
            g.drawString(mc.font, "#" + puesto, x + 8, fy + 1, color);
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(fila.id());
            PlayerSkin piel = info != null ? info.getSkin() : DefaultPlayerSkin.get(fila.id());
            PlayerFaceRenderer.draw(g, piel, x + 34, fy + 1, 8);
            g.drawString(mc.font, fila.nombre(), x + 47, fy + 1, color);
        }
        g.drawCenteredString(mc.font, "Página " + (pagina + 1) + "/" + paginas, x + ancho / 2, y + alto - 11, 0x8FA8C8);
    }
}
