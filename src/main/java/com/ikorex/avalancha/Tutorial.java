package com.ikorex.avalancha;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tutorial de la cuenta atras: las paginas pasan solas y se cierra al empezar. */
final class Tutorial extends Screen {
    private static final String[][] PAGINAS = {
            {"Baja la montaña", "Mantén W para avanzar, gira con el ratón o con A y D, frena o da reversa con S y salta con Espacio. Esquiva las bolas de nieve gigantes y los obstáculos. ¡Si una te aplasta, puedes quedar eliminado!"},
            {"Busca 3 peces", "En las cuevas de hielo hay baldes con peces. Toma uno de 3 baldes distintos."},
            {"Despierta al pingüino", "Lleva los 3 peces al Pingüino Dormilón y entra al refugio antes de que se llene."}};
    private int reloj;

    Tutorial() {
        super(Component.literal("Tutorial"));
    }

    private int pagina() {
        return Math.min(2, reloj / 66);
    }

    @Override
    public void tick() {
        if (++reloj % 66 == 0 && reloj < 190) Estilo.sonar(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F);
        if (reloj >= 195) onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float parcial) {
        renderBackground(g, mx, my, parcial);
        int p = pagina(), x = width / 2 - 125, y = height / 2 - 90;
        Estilo.panel(g, x, y, 250, 180, "§6§l" + PAGINAS[p][0]);
        g.pose().pushPose();
        g.pose().translate(width / 2F, y + 54 + (float) Math.sin((reloj + parcial) * 0.15F) * 3F, 0);
        g.pose().scale(2.5F, 2.5F, 1F);
        g.renderItem(new ItemStack(p == 0 ? Items.SNOWBALL : p == 1 ? Items.COD : Items.BELL), -8, -8);
        g.pose().popPose();
        g.drawWordWrap(font, Component.literal(PAGINAS[p][1]), x + 18, y + 88, 214, Estilo.BLANCO);
        for (int i = 0; i < 3; i++)
            g.fill(width / 2 - 16 + i * 12, y + 140, width / 2 - 8 + i * 12, y + 143, i <= p ? Estilo.ORO : 0x60FFFFFF);
        g.fill(x + 20, y + 156, x + 230, y + 162, 0xFF2A0A10);
        g.fill(x + 20, y + 156, x + 20 + (int) (210 * Math.min(1F, reloj / 195F)), y + 162, Estilo.VERDE);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        Dorsales.cuentaRegresiva(g, Math.max(2, y - 44), 40);
        g.pose().popPose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
