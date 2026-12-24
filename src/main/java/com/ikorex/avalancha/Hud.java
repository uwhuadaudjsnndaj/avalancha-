package com.ikorex.avalancha;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Menu de estado abajo a la izquierda. */
final class Hud {
    private static List<Integer> n; // peces, desperto, clasificados, cupo, eliminados
    private static long recibido;
    private static final String[] FLECHAS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    static void recibir(List<Integer> numeros) {
        n = numeros;
        recibido = System.currentTimeMillis();
    }

    static void dibujar(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (n == null || mc.options.hideGui || System.currentTimeMillis() - recibido > 1500) return;
        Font f = mc.font;
        int x = 6, y = g.guiHeight() - 84;
        Estilo.caja(g, x, y, 128, 74, Estilo.ORO, 0xE00B1420);
        for (int i = 0; i < 124; i += 8) g.fill(x + 2 + i, y + 2, x + 6 + i, y + 4, Estilo.ROJO);
        g.drawCenteredString(f, "§6§l❄ AVALANCHA ❄", x + 64, y + 7, Estilo.BLANCO);
        for (int i = 0; i < 3; i++) {
            int sx = x + 8 + i * 20;
            boolean tiene = i < n.get(0);
            Estilo.caja(g, sx, y + 18, 18, 18, tiene ? Estilo.VERDE : 0xFF4A5568, tiene ? 0x702ECC71 : 0x50000000);
            if (tiene) g.renderItem(new ItemStack(Items.COD), sx + 1, y + 19);
        }
        g.drawString(f, n.get(1) == 1 ? "§a¡Listo!" : "§ePeces", x + 70, y + 23, Estilo.BLANCO);
        g.drawString(f, "§fRefugio §a" + n.get(2) + "§7/" + n.get(3), x + 8, y + 39, Estilo.BLANCO);
        g.drawString(f, "§fEliminados §c" + n.get(4), x + 8, y + 50, Estilo.BLANCO);
        String guia = n.get(1) == 1 ? "§aEntra al refugio"
                : n.get(0) >= 3 ? "§eDespierta al pingüino"
                : n.get(5) < 0 ? "§7Busca los baldes" : "§bBalde " + FLECHAS[n.get(6)] + " §f" + n.get(5) + " m";
        g.drawString(f, guia, x + 8, y + 61, Estilo.BLANCO);
    }
}
