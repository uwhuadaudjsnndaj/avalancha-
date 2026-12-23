package com.ikorex.avalancha;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Juego {
    public static class Punto {
        public String mundo;
        public double x, y, z;
        public float yaw;

        Vec3 vec() { return new Vec3(x, y, z); }
    }

    public static class Datos {
        public Punto inicio, fin, refugio;
        public double radio = 4;
        public List<Punto> bolas = new ArrayList<>();
        public int cupo = 100;
        public int intervalo = 60;        // ticks entre bolas
        public double velocidad = 0.45;   // bloques por tick
        public boolean activo;
        public Map<String, Set<Long>> peces = new HashMap<>();
        public Set<String> eliminados = new HashSet<>();  // en espectador hasta la próxima ronda
        public Set<String> dentro = new HashSet<>();      // ya enviados al inicio
        public Set<String> despertaron = new HashSet<>();
        public LinkedHashSet<String> caidos = new LinkedHashSet<>(); // eliminados en esta ronda
        public Map<String, String> nombres = new HashMap<>();
        public List<Punto> puntosPez = new ArrayList<>(); // donde hay peces puestos
        public LinkedHashMap<String, String> clasificados = new LinkedHashMap<>(); // uuid -> nombre
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static Datos datos = new Datos();
    private static Path archivo;
    private static int cuenta, reloj;
    private static final ServerBossEvent BARRA = new ServerBossEvent(Component.literal("Avalancha Navideña"),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);

    public static final int TICKS_IMPACTO = 45, TICKS_ESCENA = 80;
    private static final Map<UUID, Integer> congelados = new HashMap<>();
    private static final Set<UUID> revivir = new HashSet<>(); // ven la animacion y vuelven a la cima
    private static int tablaEn;

    public static void cargar(MinecraftServer server) {
        archivo = server.getWorldPath(LevelResource.ROOT).resolve("avalancha.json");
        datos = new Datos();
        cuenta = 0;
        try {
            if (Files.exists(archivo)) datos = GSON.fromJson(Files.readString(archivo), Datos.class);
        } catch (Exception e) {
            System.err.println("[Avalancha] No se pudo leer avalancha.json: " + e);
        }
    }

    public static void guardar() {
        try {
            Files.writeString(archivo, GSON.toJson(datos));
        } catch (IOException e) {
            System.err.println("[Avalancha] No se pudo guardar: " + e);
        }
    }

    public static void cerrar() {
        guardar();
        BARRA.removeAllPlayers();
    }

    public static boolean participa(ServerPlayer p) {
        return datos.activo && cuenta == 0 && !p.isCreative() && !p.isSpectator()
                && !datos.clasificados.containsKey(p.getStringUUID())
                && !datos.caidos.contains(p.getStringUUID()) && !congelados.containsKey(p.getUUID());
    }

    static ServerLevel nivel(MinecraftServer s, Punto p) {
        ResourceKey<Level> k = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(p.mundo));
        return s.getLevel(k);
    }

    /** Devuelve a aventura a los eliminados que estén conectados. */
    public static void restaurar(MinecraftServer server) {
        congelados.clear();
        revivir.clear();
        tablaEn = 0;
        datos.eliminados.addAll(datos.caidos);
        datos.caidos.clear();
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (datos.eliminados.remove(p.getStringUUID())) {
                p.setTicksFrozen(0);
                p.setGameMode(GameType.ADVENTURE);
            }
    }

    public static void iniciar(MinecraftServer server) {
        restaurar(server);
        reiniciar();
        datos.activo = true;
        cuenta = 200;
        Bolas.reiniciar();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isCreative() || p.isSpectator()) continue;
            alInicio(server, p);
            enviar(p, Red.TUTORIAL, List.of());
        }
        guardar();
    }

    /** Lo lleva arriba y lo pone en aventura para que no rompa la montaña. */
    private static void alInicio(MinecraftServer server, ServerPlayer p) {
        ServerLevel l = nivel(server, datos.inicio);
        if (l == null) return;
        p.stopRiding();
        p.setGameMode(GameType.ADVENTURE);
        p.teleportTo(l, datos.inicio.x, datos.inicio.y, datos.inicio.z, datos.inicio.yaw, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        datos.dentro.add(p.getStringUUID());
        datos.nombres.put(p.getStringUUID(), p.getGameProfile().getName());
    }

    public static boolean protegido(ServerPlayer p) {
        return datos.activo && !p.isCreative() && !p.isSpectator();
    }

    public static void salio(ServerPlayer p) {
        BARRA.removePlayer(p);
    }

    public static void parar(MinecraftServer server) {
        datos.activo = false;
        cuenta = 0;
        BARRA.removeAllPlayers();
        for (ServerLevel l : server.getAllLevels())
            for (BolaNieve b : l.getEntities(AvalanchaMod.BOLA, e -> true)) b.discard();
        guardar();
    }

    public static void reiniciar() {
        datos.dentro.clear();
        datos.peces.clear();
        datos.despertaron.clear();
        datos.clasificados.clear();
        guardar();
    }

    public static void tick(MinecraftServer server) {
        animarEliminados(server);
        if (tablaEn > 0 && --tablaEn == 0) mostrarTabla(server);
        if (reloj % 10 == 0) guiaStaff(server);
        reloj++;
        if (!datos.activo) return;
        List<ServerPlayer> todos = server.getPlayerList().getPlayers();
        for (ServerPlayer p : todos) // eliminados de una ronda anterior que vuelven
            if (datos.eliminados.remove(p.getStringUUID())) p.setGameMode(GameType.ADVENTURE);

        // los que entran tarde van al inicio; el que cae muy abajo de la pista, también
        for (ServerPlayer p : todos) {
            if (datos.caidos.contains(p.getStringUUID())) { // si reconecta, sigue eliminado
                if (!p.isSpectator() && !congelados.containsKey(p.getUUID())) p.setGameMode(GameType.SPECTATOR);
                continue;
            }
            if (p.isCreative() || p.isSpectator() || datos.clasificados.containsKey(p.getStringUUID())) continue;
            if (!datos.dentro.contains(p.getStringUUID()) || p.getY() < Math.min(datos.fin.y, datos.refugio.y) - 30)
                alInicio(server, p);
        }

        if (cuenta > 0) {
            // nadie puede adelantarse durante la cuenta regresiva
            for (ServerPlayer p : todos) {
                if (p.isCreative() || p.isSpectator()) continue;
                double dx = p.getX() - datos.inicio.x, dz = p.getZ() - datos.inicio.z;
                if (dx * dx + dz * dz > 9) alInicio(server, p);
            }
            if (cuenta % 20 == 0) {
                for (ServerPlayer p : todos) {
                    titulo(p, "§b§l" + cuenta / 20, "§fPrepárate para bajar la montaña");
                    sonido(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1f);
                }
            }
            if (--cuenta == 0) for (ServerPlayer p : todos) {
                titulo(p, "§f§l¡AVALANCHA!", "§7Busca 3 peces y despierta al pingüino");
                sonido(p, SoundEvents.PLAYER_LEVELUP, 0.8f);
            }
            return;
        }

        Bolas.tick(server);

        ambiente(server, todos);
        for (ServerPlayer p : todos) revisarRefugio(p);
        if (!datos.activo) return;

        if (reloj % 10 == 0)
            for (ServerPlayer p : todos) {
                String id = p.getStringUUID();
                int[] pez = guiaPeces(p);
                enviar(p, Red.HUD, List.of(Math.min(3, pecesDe(id)), datos.despertaron.contains(id) ? 1 : 0,
                        datos.clasificados.size(), datos.cupo, datos.caidos.size(), pez[0], pez[1]));
            }
    }

    static void enviar(ServerPlayer p, int tipo, List<Integer> numeros) {
        if (ServerPlayNetworking.canSend(p, Red.Estado.TYPE)) ServerPlayNetworking.send(p, new Red.Estado(tipo, numeros));
    }

    /** Una bola aplasto a p: cae eliminado mientras sobren jugadores; si no, vuelve arriba. */
    static void golpe(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        l.sendParticles(ParticleTypes.ITEM_SNOWBALL, p.getX(), p.getY() + 1, p.getZ(), 80, 0.8, 0.8, 0.8, 0.3);
        sonido(p, SoundEvents.PLAYER_HURT_FREEZE, 0.7f);
        p.invulnerableTime = 60;
        if (datos.caidos.size() < datos.dentro.size() - datos.cupo) {
            datos.caidos.add(p.getStringUUID());
            congelar(p);
            titulo(p, "§c§l¡APLASTADO!", "§7Quedas eliminado");
            for (ServerPlayer otro : p.server.getPlayerList().getPlayers())
                otro.sendSystemMessage(Component.literal("§c☠ " + p.getGameProfile().getName() + " §7fue aplastado"));
        } else {
            revivir.add(p.getUUID());
            congelar(p);
            titulo(p, "§c§l¡APLASTADO!", "§7Volverás a la cima...");
        }
        guardar();
    }

    private static void congelar(ServerPlayer p) {
        congelados.put(p.getUUID(), 0);
        p.stopRiding();
        Hielo h = AvalanchaMod.HIELO.create(p.serverLevel());
        if (h == null) return;
        h.setPos(p.getX(), p.getY(), p.getZ());
        h.dueno(p.getUUID());
        p.serverLevel().addFreshEntity(h);
    }

    /** Nieve cayendo sobre los jugadores y un aro giratorio en el refugio. */
    private static void ambiente(MinecraftServer server, List<ServerPlayer> todos) {
        if (reloj % 5 == 0)
            for (ServerPlayer p : todos)
                if (participa(p))
                    p.serverLevel().sendParticles(p, ParticleTypes.SNOWFLAKE, false,
                            p.getX(), p.getY() + 4, p.getZ(), 12, 6, 2, 6, 0.01);
        if (reloj % 4 != 0 || datos.refugio == null) return;
        Punto r = datos.refugio;
        ServerLevel l = nivel(server, r);
        if (l == null) return;
        for (int i = 0; i < 6; i++) {
            double a = reloj * 0.05 + i * Math.PI / 3;
            l.sendParticles(ParticleTypes.END_ROD, r.x + Math.cos(a) * datos.radio, r.y + 0.3,
                    r.z + Math.sin(a) * datos.radio, 1, 0, 0, 0, 0);
        }
    }

    public static void pezPuesto(Level l, BlockPos pos) {
        pezQuitado(l, pos);
        Punto p = new Punto();
        p.mundo = l.dimension().location().toString();
        p.x = pos.getX();
        p.y = pos.getY();
        p.z = pos.getZ();
        datos.puntosPez.add(p);
        guardar();
    }

    public static void pezQuitado(Level l, BlockPos pos) {
        String mundo = l.dimension().location().toString();
        if (datos.puntosPez.removeIf(p -> p.mundo.equals(mundo) && pos.equals(BlockPos.containing(p.x, p.y, p.z))))
            guardar();
    }

    /** Columna de luz sobre un pez, visible solo para p. */
    private static void columna(ServerPlayer p, Punto pez) {
        for (int i = 2; i <= 14; i += 2)
            p.serverLevel().sendParticles(p, ParticleTypes.END_ROD, true,
                    pez.x + 0.5, pez.y + i * 0.6, pez.z + 0.5, 1, 0.05, 0.2, 0.05, 0);
    }

    /** El staff en creativo ve donde estan los peces. */
    private static void guiaStaff(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!p.isCreative() || !p.hasPermissions(2)) continue;
            String mundo = p.level().dimension().location().toString();
            for (Punto pez : datos.puntosPez) if (pez.mundo.equals(mundo)) columna(p, pez);
        }
    }

    /** Marca los peces que le faltan y devuelve {metros al mas cercano o -1, flecha 0-7}. */
    private static int[] guiaPeces(ServerPlayer p) {
        String id = p.getStringUUID();
        if (!participa(p) || datos.despertaron.contains(id) || pecesDe(id) >= 3) return new int[] {-1, 0};
        String mundo = p.level().dimension().location().toString();
        Set<Long> tomados = datos.peces.getOrDefault(id, Set.of());
        Punto cerca = null;
        double mejor = Double.MAX_VALUE;
        for (Punto pez : datos.puntosPez) {
            if (!pez.mundo.equals(mundo) || tomados.contains(BlockPos.containing(pez.x, pez.y, pez.z).asLong())) continue;
            double d = p.position().distanceToSqr(pez.x + 0.5, pez.y, pez.z + 0.5);
            if (d < 48 * 48) columna(p, pez);
            if (d < mejor) {
                mejor = d;
                cerca = pez;
            }
        }
        if (cerca == null) return new int[] {-1, 0};
        double giro = Math.toDegrees(Math.atan2(-(cerca.x + 0.5 - p.getX()), cerca.z + 0.5 - p.getZ())) - p.getYRot();
        return new int[] {(int) Math.sqrt(mejor), Math.floorMod((int) Math.round(giro / 45.0), 8)};
    }

    private static int pecesDe(String id) {
        Set<Long> s = datos.peces.get(id);
        return s == null ? 0 : s.size();
    }

    public static void recogerPez(ServerPlayer p, BlockPos pos) {
        if (!participa(p)) return;
        String id = p.getStringUUID();
        if (datos.despertaron.contains(id) || pecesDe(id) >= 3) {
            p.displayClientMessage(Component.literal("§7Ya tienes tus 3 peces"), true);
            return;
        }
        if (!datos.peces.computeIfAbsent(id, k -> new HashSet<>()).add(pos.asLong())) {
            p.displayClientMessage(Component.literal("§cEste pez ya lo tomaste, busca otro"), true);
            return;
        }
        p.sendSystemMessage(Component.literal("§b🐟 ¡Pez conseguido! §f" + pecesDe(id) + "/3"));
        sonido(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f);
        guardar();
    }

    public static void hablar(ServerPlayer p, Pinguino pinguino) {
        if (!participa(p)) return;
        String id = p.getStringUUID();
        if (datos.despertaron.contains(id)) {
            p.sendSystemMessage(Component.literal("§b§lPingüino: §fYa me despertaste... corre al refugio."));
        } else if (pecesDe(id) < 3) {
            p.sendSystemMessage(Component.literal("§b§lPingüino: §7Zzz... pe... ces... §e(te faltan " + (3 - pecesDe(id)) + ")"));
        } else {
            datos.despertaron.add(id);
            pinguino.despertar();
            titulo(p, "§b§l¡Despertó!", "§fYa puedes entrar al refugio");
            sonido(p, SoundEvents.PLAYER_LEVELUP, 1.3f);
            guardar();
        }
    }

    private static void revisarRefugio(ServerPlayer p) {
        Punto r = datos.refugio;
        if (r == null || !participa(p) || !p.level().dimension().location().toString().equals(r.mundo)) return;
        Vec3 d = p.position().subtract(r.vec());
        if (d.lengthSqr() > datos.radio * datos.radio) return;
        String id = p.getStringUUID();
        if (!datos.despertaron.contains(id)) {
            Vec3 fuera = new Vec3(d.x, 0, d.z).normalize().scale(0.8);
            p.setDeltaMovement(fuera.x, 0.3, fuera.z);
            p.hurtMarked = true;
            p.displayClientMessage(Component.literal("§cPrimero despierta al Pingüino Dormilón"), true);
            return;
        }
        datos.clasificados.put(id, p.getGameProfile().getName());
        p.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 80, 0.5, 0.8, 0.5, 0.4);
        p.serverLevel().sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 2, p.getZ(), 50, 0.3, 0.3, 0.3, 0.15);
        int puesto = datos.clasificados.size();
        titulo(p, "§a§l¡CLASIFICADO!", "§fPuesto §e#" + puesto + "§7 de " + datos.cupo);
        sonido(p, SoundEvents.PLAYER_LEVELUP, 1f);
        guardar();
        if (puesto >= datos.cupo) terminar(p.server);
    }

    public static void terminar(MinecraftServer server) {
        if (!datos.activo) return;
        parar(server);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.sendSystemMessage(Component.literal("§b§lAvalancha terminada §8» §f" + datos.clasificados.size() + " clasificados"));
            if (p.isCreative() || p.isSpectator() || datos.clasificados.containsKey(p.getStringUUID())) continue;
            if (datos.caidos.contains(p.getStringUUID())) continue;
            boolean enEscena = revivir.remove(p.getUUID()); // ya esta en la animacion
            datos.caidos.add(p.getStringUUID());
            datos.nombres.put(p.getStringUUID(), p.getGameProfile().getName());
            if (!enEscena) congelar(p);
            titulo(p, "§c§lELIMINADO", "§7El frío te alcanzó...");
            sonido(p, SoundEvents.PLAYER_HURT_FREEZE, 0.8f);
        }
        tablaEn = TICKS_ESCENA + 10;
        guardar();
    }

    private static void animarEliminados(MinecraftServer server) {
        var it = congelados.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) { revivir.remove(e.getKey()); it.remove(); continue; }
            int t = e.getValue() + 1;
            e.setValue(t);
            ServerLevel l = p.serverLevel();
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 9, false, false));
            p.setTicksFrozen(130); // pantalla congelada sin llegar a hacer daño
            l.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1, p.getZ(), 5, 0.6, 0.8, 0.6, 0.02);
            if (t < 28 && t % 6 == 0) sonido(p, SoundEvents.GLASS_HIT, 0.6f + t / 40f);
            if (t == 28) sonido(p, SoundEvents.SNOWBALL_THROW, 0.5f);
            if (t == TICKS_IMPACTO) impacto(p);
            if (t < TICKS_IMPACTO) continue;
            if (revivir.contains(p.getUUID())) {
                if (t < TICKS_ESCENA) continue;
                revivir.remove(p.getUUID());
                p.setTicksFrozen(0);
                p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                p.invulnerableTime = 60;
                if (datos.activo) {
                    alInicio(server, p);
                    titulo(p, "§a§l¡Otra vez!", "§7Esquiva las bolas");
                }
            } else {
                p.setTicksFrozen(0);
                p.setGameMode(GameType.SPECTATOR);
                if (!datos.activo) datos.eliminados.add(p.getStringUUID());
            }
            it.remove();
            guardar();
        }
    }

    private static void impacto(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.7f, 0.5f);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SNOW_BREAK, SoundSource.PLAYERS, 2f, 0.5f);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 2f, 0.6f);
        l.sendParticles(ParticleTypes.ITEM_SNOWBALL, p.getX(), p.getY() + 1, p.getZ(), 100, 1, 0.8, 1, 0.25);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                p.getX(), p.getY() + 1, p.getZ(), 120, 0.5, 0.9, 0.5, 0.2);
        l.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 20, 0.2, 0.4, 0.2, 0.06);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.5f, 0.7f);
    }

    public static void mostrarTabla(MinecraftServer server) {
        List<Tabla.Fila> filas = new ArrayList<>();
        datos.clasificados.forEach((id, nombre) -> filas.add(new Tabla.Fila(UUID.fromString(id), nombre)));
        List<String> fuera = new ArrayList<>();
        for (String id : datos.caidos) fuera.add(datos.nombres.getOrDefault(id, "?"));
        Tabla tabla = new Tabla(filas, datos.cupo, fuera);
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (ServerPlayNetworking.canSend(p, Tabla.TYPE)) ServerPlayNetworking.send(p, tabla);
    }

    static void titulo(ServerPlayer p, String titulo, String sub) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(2, 40, 10));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(sub)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(titulo)));
    }

    static void sonido(ServerPlayer p, SoundEvent s, float tono) {
        p.playNotifySound(s, SoundSource.MASTER, 1f, tono);
    }
}
