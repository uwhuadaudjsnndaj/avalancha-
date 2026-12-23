package com.ikorex.avalancha;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class Comandos {
    public static void registrar(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("avalancha").requires(s -> s.hasPermission(2))
            .then(literal("inicio").executes(c -> {
                Juego.datos.inicio = aqui(c);
                return ok(c, "Inicio guardado");
            }))
            .then(literal("final").executes(c -> {
                Juego.datos.fin = aqui(c);
                return ok(c, "Final de la bajada guardado (hacia ahí ruedan las bolas)");
            }))
            .then(literal("refugio").then(argument("radio", DoubleArgumentType.doubleArg(1, 50)).executes(c -> {
                Juego.datos.refugio = aqui(c);
                Juego.datos.radio = DoubleArgumentType.getDouble(c, "radio");
                return ok(c, "Refugio guardado");
            })))
            .then(literal("bola")
                .then(literal("agregar").executes(c -> {
                    Juego.datos.bolas.add(aqui(c));
                    return ok(c, "Punto de bolas #" + Juego.datos.bolas.size());
                }))
                .then(literal("borrar").executes(c -> {
                    Juego.datos.bolas.clear();
                    return ok(c, "Puntos de bolas borrados");
                })))
            .then(literal("pez")
                .then(literal("agregar").executes(c -> {
                    Panel.ponerPez(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(literal("borrar").executes(c -> {
                    Panel.quitarPeces(c.getSource().getServer());
                    return ok(c, "Peces borrados");
                })))
            .then(literal("pinguino").executes(c -> {
                ponerPinguino(c.getSource().getPlayerOrException());
                return ok(c, "Pingüino colocado");
            }))
            .then(literal("menu").executes(c -> {
                Panel.abrir(c.getSource().getPlayerOrException());
                return 1;
            }))
            .then(literal("cupo").then(argument("n", IntegerArgumentType.integer(1, 1000)).executes(c -> {
                Juego.datos.cupo = IntegerArgumentType.getInteger(c, "n");
                return ok(c, "Cupo: " + Juego.datos.cupo);
            })))
            .then(literal("intervalo").then(argument("segundos", IntegerArgumentType.integer(1, 60)).executes(c -> {
                Juego.datos.intervalo = 20 * IntegerArgumentType.getInteger(c, "segundos");
                return ok(c, "Intervalo de bolas actualizado");
            })))
            .then(literal("velocidad").then(argument("v", DoubleArgumentType.doubleArg(0.1, 1.5)).executes(c -> {
                Juego.datos.velocidad = DoubleArgumentType.getDouble(c, "v");
                return ok(c, "Velocidad actualizada");
            })))
            .then(literal("iniciar").executes(c -> {
                Juego.Datos x = Juego.datos;
                if (x.inicio == null || x.fin == null || x.refugio == null) {
                    c.getSource().sendFailure(Component.literal("Falta marcar inicio, final o refugio"));
                    return 0;
                }
                Juego.iniciar(c.getSource().getServer());
                return ok(c, "Evento iniciado");
            }))
            .then(literal("parar").executes(c -> {
                Juego.parar(c.getSource().getServer());
                return ok(c, "Evento detenido");
            }))
            .then(literal("terminar").executes(c -> {
                Juego.terminar(c.getSource().getServer());
                return ok(c, "Evento terminado");
            }))
            .then(literal("reset").executes(c -> {
                Juego.parar(c.getSource().getServer());
                Juego.restaurar(c.getSource().getServer());
                Juego.reiniciar();
                return ok(c, "Progreso borrado");
            })));
    }

    private static Juego.Punto aqui(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return punto(c.getSource().getPlayerOrException());
    }

    static Juego.Punto punto(ServerPlayer p) {
        Juego.Punto pt = new Juego.Punto();
        pt.mundo = p.level().dimension().location().toString();
        pt.x = p.getX();
        pt.y = p.getY();
        pt.z = p.getZ();
        pt.yaw = p.getYRot();
        return pt;
    }

    static void ponerPinguino(ServerPlayer p) {
        for (Pinguino viejo : p.serverLevel().getEntities(AvalanchaMod.PINGUINO, e -> true)) viejo.discard();
        Pinguino n = AvalanchaMod.PINGUINO.create(p.serverLevel());
        if (n == null) return;
        n.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        p.serverLevel().addFreshEntity(n);
    }

    private static int ok(CommandContext<CommandSourceStack> c, String texto) {
        Juego.guardar();
        c.getSource().sendSuccess(() -> Component.literal("§b[Avalancha] §f" + texto), false);
        return 1;
    }
}
