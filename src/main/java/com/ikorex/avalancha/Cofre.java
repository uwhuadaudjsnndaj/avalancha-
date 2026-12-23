package com.ikorex.avalancha;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/** Menú de cofre de 6 filas, de solo lectura, que se repinta tras cada clic. */
public abstract class Cofre {
    protected final SimpleContainer caja = new SimpleContainer(54);

    protected abstract void pintar();
    protected abstract void clic(ServerPlayer p, int slot, int boton, ClickType tipo);

    public void abrir(ServerPlayer p, String titulo) {
        refrescar();
        p.openMenu(new SimpleMenuProvider((id, inv, j) ->
                new ChestMenu(MenuType.GENERIC_9x6, id, inv, caja, 6) {
                    @Override
                    public void clicked(int slot, int boton, ClickType tipo, Player pl) {
                        if (slot >= 0 && slot < 54 && (tipo == ClickType.PICKUP || tipo == ClickType.QUICK_MOVE))
                            clic(p, slot, boton, tipo);
                        if (p.containerMenu == this) {
                            refrescar();
                            sendAllDataToRemote();
                        }
                    }

                    @Override
                    public ItemStack quickMoveStack(Player pl, int slot) {
                        return ItemStack.EMPTY;
                    }
                }, Component.literal(titulo)));
        Juego.sonido(p, SoundEvents.BOOK_PAGE_TURN, 1f);
    }

    private void refrescar() {
        caja.clearContent();
        pintar();
        for (int i = 0; i < 54; i++) {
            if (!caja.getItem(i).isEmpty()) continue;
            boolean borde = i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8;
            if (borde) poner(i, i % 2 == 0 ? Items.LIGHT_BLUE_STAINED_GLASS_PANE : Items.WHITE_STAINED_GLASS_PANE, " ");
        }
    }

    protected static Component texto(String s) {
        return Component.literal(s).withStyle(e -> e.withItalic(false));
    }

    protected ItemStack poner(int slot, Item item, String nombre, String... lineas) {
        ItemStack s = new ItemStack(item);
        s.set(DataComponents.CUSTOM_NAME, texto(nombre));
        List<Component> lore = new ArrayList<>();
        for (String l : lineas) lore.add(texto(l));
        s.set(DataComponents.LORE, new ItemLore(lore));
        caja.setItem(slot, s);
        return s;
    }
}
