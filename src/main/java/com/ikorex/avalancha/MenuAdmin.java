package com.ikorex.avalancha;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;

/** Panel del staff: /avalancha menu */
public class MenuAdmin extends Cofre {
    private static String estado(Object o) {
        return o == null ? "§c✖ Sin marcar" : "§a✔ Marcado";
    }

    @Override
    protected void pintar() {
        Juego.Datos d = Juego.datos;
        poner(4, Items.SNOWBALL, "§b§lAvalancha Navideña",
                d.activo ? "§a● Evento en marcha" : "§7○ Evento detenido",
                "§7Clasificados: §f" + d.clasificados.size() + "/" + d.cupo);
        poner(10, Items.LIME_BANNER, "§a§lInicio", estado(d.inicio), "§eClic: §7marcar aquí");
        poner(12, Items.RED_BANNER, "§c§lFinal de la bajada", estado(d.fin), "§eClic: §7marcar aquí");
        poner(14, Items.SNOW_BLOCK, "§f§lPuntos de bolas", "§7Puestos: §f" + d.bolas.size(),
                "§eClic: §7agregar aquí", "§eClic derecho: §7borrar todos");
        poner(16, Items.PACKED_ICE, "§b§lRefugio", estado(d.refugio), "§7Radio: §f" + (int) d.radio,
                "§eClic: §7marcar aquí", "§eClic derecho: §7cambiar radio");
        poner(20, Items.COD, "§3§lPingüino Dormilón", "§eClic: §7colocarlo aquí");
        poner(22, Items.PLAYER_HEAD, "§6§lCupo: " + d.cupo, "§eClic: §7+10", "§eClic derecho: §7-10");
        poner(24, Items.CLOCK, "§e§lBolas cada " + d.intervalo / 20 + " s", "§eClic: §7+1", "§eClic derecho: §7-1");
        poner(31, Items.FEATHER, "§d§lVelocidad " + String.format("%.2f", d.velocidad),
                "§eClic: §7más rápida", "§eClic derecho: §7más lenta");
        poner(38, Items.EMERALD_BLOCK, "§a§lINICIAR", "§7Borra el progreso anterior");
        poner(40, Items.REDSTONE_BLOCK, "§c§lPARAR", "§7Cancela sin eliminar a nadie");
        poner(39, Items.BLUE_ICE, "§b§lTERMINAR", "§7Congela a los eliminados", "§7y muestra el leaderboard");
        poner(42, Items.TNT, "§4§lReiniciar progreso", "§eShift + clic §7para confirmar");
        poner(49, Items.GOLD_INGOT, "§6Mostrar leaderboard");
    }

    @Override
    protected void clic(ServerPlayer p, int slot, int boton, ClickType tipo) {
        Juego.Datos d = Juego.datos;
        boolean der = boton == 1;
        switch (slot) {
            case 10 -> d.inicio = Comandos.punto(p);
            case 12 -> d.fin = Comandos.punto(p);
            case 14 -> { if (der) d.bolas.clear(); else d.bolas.add(Comandos.punto(p)); }
            case 16 -> {
                if (der) d.radio = d.radio >= 10 ? 3 : Math.floor(d.radio) + 1;
                else d.refugio = Comandos.punto(p);
            }
            case 20 -> Comandos.ponerPinguino(p);
            case 22 -> d.cupo = Math.max(10, Math.min(1000, d.cupo + (der ? -10 : 10)));
            case 24 -> d.intervalo = Math.max(20, Math.min(1200, d.intervalo + (der ? -20 : 20)));
            case 31 -> d.velocidad = Math.max(0.1, Math.min(1.5, d.velocidad + (der ? -0.05 : 0.05)));
            case 38 -> {
                if (d.inicio == null || d.fin == null || d.refugio == null)
                    p.displayClientMessage(texto("§cFalta marcar inicio, final o refugio"), false);
                else { p.closeContainer(); Juego.iniciar(p.server); }
            }
            case 40 -> Juego.parar(p.server);
            case 39 -> { p.closeContainer(); Juego.terminar(p.server); }
            case 42 -> { if (tipo == ClickType.QUICK_MOVE) { Juego.parar(p.server); Juego.restaurar(p.server); Juego.reiniciar(); } }
            case 49 -> { p.closeContainer(); Juego.mostrarTabla(p.server); return; }
            default -> { return; }
        }
        Juego.guardar();
        Juego.sonido(p, net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f);
    }
}
