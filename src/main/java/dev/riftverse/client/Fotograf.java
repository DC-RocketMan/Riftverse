package dev.riftverse.client;

import dev.riftverse.Riftverse;
import dev.riftverse.universe.UniverseType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import software.bernie.geckolib.animatable.GeoEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fotostudio (Meilenstein 12b, M12b-02): Mit {@code -Driftverse.fotos=<skript>} legt das Spiel selbst eine Welt an,
 * arbeitet das Skript ab, speichert Bildschirmfotos und beendet sich. So sieht man Tiere und Welten im echten Spiel, auch
 * auf einem GitHub-Rechner ohne Bildschirm. Die Schritte beschreibt {@code tools/fotos/README.md}. Ohne die Eigenschaft tut
 * die Klasse nichts.
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class Fotograf {
    private static final String SKRIPT = System.getProperty("riftverse.fotos");
    private static final Pattern BODEN = Pattern.compile("\\{([bu]):(-?\\d+),(-?\\d+)(?:,([+-]?\\d+(?:\\.\\d+)?))?}");
    /** So lange (Ticks) wartet ein Foto höchstens darauf, dass die Umgebung fertig gezeichnet ist. */
    private static final int GEDULD = 1200;
    /** Notbremse: Danach beendet sich das Spiel in jedem Fall. */
    private static final long HOECHSTDAUER_MS = 20 * 60_000L;

    private static final Deque<String> schritte = new ArrayDeque<>();
    private static long beginn;
    private static boolean gestartet, fertig;
    private static int warten, gewartet, ruhig;
    private static UniverseType welt = null;
    private static CompletableFuture<Void> server;

    private static int schirmZeit;

    private Fotograf() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (SKRIPT == null || fertig) return;
        Minecraft mc = Minecraft.getInstance();
        if (beginn == 0) beginn = System.currentTimeMillis();
        if (System.currentTimeMillis() - beginn > HOECHSTDAUER_MS) {
            ende(mc, "Höchstdauer erreicht, " + schritte.size() + " Schritte offen");
            return;
        }
        try {
            if (!gestartet) {
                if (mc.getOverlay() == null && mc.screen instanceof TitleScreen) weltAnlegen(mc);
                return;
            }
            if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
            mc.options.hideGui = true;
            if (mc.screen != null && !(schritte.peek() != null && schritte.peek().startsWith("herbarium"))) mc.setScreen(null);
            if (server != null) {
                if (!server.isDone()) return;
                server.join();
                server = null;
            }
            if (warten > 0) {
                warten--;
                return;
            }
            if (schritte.isEmpty()) {
                ende(mc, "alle Schritte erledigt");
                return;
            }
            if (schritt(mc, schritte.peek())) schritte.poll();
        } catch (Throwable e) {
            Riftverse.LOGGER.error("RIFTVERSE-FOTOS: Fehler bei „{}“", schritte.peek(), e);
            schritte.poll();
            server = null;
        }
    }

    private static void weltAnlegen(Minecraft mc) throws Exception {
        gestartet = true;
        for (String z : Files.readAllLines(Path.of(SKRIPT))) {
            String s = z.strip();
            if (!s.isEmpty() && !s.startsWith("#")) schritte.add(s);
        }
        Riftverse.LOGGER.info("RIFTVERSE-FOTOS: {} Schritte, Grafik {}", schritte.size(), com.mojang.blaze3d.platform.GlUtil.getRenderer());
        GameRules regeln = new GameRules();
        regeln.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        regeln.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        regeln.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        regeln.getRule(GameRules.RULE_SENDCOMMANDFEEDBACK).set(false, null);
        LevelSettings einstellungen = new LevelSettings("Fotostudio", GameType.SPECTATOR, false, Difficulty.NORMAL, true, regeln,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("fotostudio", einstellungen, new WorldOptions(1L, false, false),
                r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
    }

    /** Führt einen Schritt aus; false heißt: im nächsten Tick noch einmal. */
    private static boolean schritt(Minecraft mc, String zeile) {
        String[] t = zeile.split("\\s+", 2);
        String rest = t.length > 1 ? t[1] : "";
        IntegratedServer srv = mc.getSingleplayerServer();
        switch (t[0].toLowerCase(Locale.ROOT)) {
            case "welt" -> {
                for (UniverseType u : UniverseType.values()) if (u.id().equals(rest)) welt = u;
                warten = 5;
            }
            case "befehl" -> auf(srv, () -> {
                ServerLevel l = level(srv);
                srv.getCommands().performPrefixedCommand(srv.createCommandSourceStack().withLevel(l).withPosition(spieler(srv).position())
                        .withEntity(spieler(srv)), einsetzen(l, rest));
            });
            case "kamera" -> {
                auf(srv, () -> {
                    ServerLevel l = level(srv);
                    String[] z = einsetzen(l, rest).replace("nach", " ").strip().split("\\s+");
                    double[] d = new double[6];
                    for (int i = 0; i < 6; i++) d[i] = Double.parseDouble(z[i]);
                    ServerPlayer p = spieler(srv);
                    double auge = 1.62;
                    Vec3 v = new Vec3(d[3] - d[0], d[4] - d[1], d[5] - d[2]);
                    float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z));
                    float pitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
                    p.setGameMode(GameType.CREATIVE);
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.setInvisible(true);
                    p.teleportTo(l, d[0], d[1] - auge, d[2], yaw, pitch);
                });
                warten = 10;
            }
            case "tier" -> {
                // tier <typ> <abstand> <höhe>: Kamera schräg vor das nächste Tier dieser Art, mit freier Sicht
                auf(srv, () -> {
                    String[] z = rest.strip().split("\\s+");
                    ServerLevel l = level(srv);
                    ServerPlayer p = spieler(srv);
                    Entity ziel = null;
                    for (Entity e : l.getAllEntities()) {
                        if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().equals(z[0])
                                && (ziel == null || e.distanceToSqr(p) < ziel.distanceToSqr(p))) ziel = e;
                    }
                    if (ziel == null) {
                        Riftverse.LOGGER.warn("RIFTVERSE-FOTOS: kein {} in der Nähe", z[0]);
                        return;
                    }
                    double weit = Double.parseDouble(z[1]), hoch = Double.parseDouble(z[2]);
                    Vec3 mitte = ziel.getBoundingBox().getCenter(), beste = null;
                    for (int grad : new int[]{35, -35, 70, -70, 0, 110, -110, 180}) {
                        Vec3 k = mitte.add(Vec3.directionFromRotation(0, ziel.getYRot() + grad).scale(weit)).add(0, hoch, 0);
                        if (l.clip(new net.minecraft.world.level.ClipContext(mitte, k, net.minecraft.world.level.ClipContext.Block.VISUAL,
                                net.minecraft.world.level.ClipContext.Fluid.NONE, ziel)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                            beste = k;
                            break;
                        }
                    }
                    if (beste == null) beste = mitte.add(0, weit, 0.1);
                    Vec3 v = mitte.subtract(beste);
                    p.setGameMode(GameType.CREATIVE);
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.setInvisible(true);
                    p.teleportTo(l, beste.x, beste.y - 1.62, beste.z, (float) Math.toDegrees(Math.atan2(-v.x, v.z)),
                            (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z))));
                });
                warten = 3;
            }
            case "herbarium" -> {
                // herbarium <name> <anzahl>: aufgeschlagenes Buch mit so vielen Einträgen fotografieren
                String[] z = rest.strip().split("\\s+");
                if (mc.screen == null) {
                    net.minecraft.world.item.ItemStack buch = new net.minecraft.world.item.ItemStack(dev.riftverse.registry.ModLumora.HERBARIUM.get());
                    var alle = dev.riftverse.lumora.ding.Herbarium.eintraege();
                    for (int i = 0; i < Integer.parseInt(z[1]); i++) {
                        dev.riftverse.lumora.ding.Herbarium.eintragen(buch, alle.get((i * 7) % alle.size()).bild().get().defaultBlockState());
                    }
                    dev.riftverse.client.lumora.HerbariumScreen.oeffnen(buch);
                    schirmZeit = 0;
                }
                if (++schirmZeit < 6) return false;
                bild(mc, z[0]);
                schirmZeit = 0;
                mc.setScreen(null);
            }
            case "zaehle" -> auf(srv, () -> {
                java.util.Map<String, Integer> n = new java.util.TreeMap<>();
                for (Entity e : level(srv).getAllEntities()) if (e instanceof GeoEntity) n.merge(e.getType().toShortString(), 1, Integer::sum);
                Riftverse.LOGGER.info("RIFTVERSE-FOTOS: Tiere bei {}: {}", rest.strip(), n);
            });
            // spur: fremde Fußspur quer vor die Kamera (Weiße Ebene)
            case "spur" -> dev.riftverse.client.weiss.Fussspuren.fremd(mc.player.position(), Vec3.directionFromRotation(0, mc.player.getYRot()), mc.level.getGameTime());
            // blick <sonne|mond|planet|galaxie>: Kamera dreht sich zu diesem Himmelskörper
            case "blick" -> {
                String[] z = rest.strip().split("\\s+");
                float[] b = dev.riftverse.client.himmel.HimmelClient.blick(mc.level, mc.player.blockPosition(), z[0]);
                if (b == null) Riftverse.LOGGER.warn("RIFTVERSE-FOTOS: kein {} am Himmel", z[0]);
                else {
                    float dreh = z.length > 1 ? Float.parseFloat(z[1]) : 0, neig = z.length > 2 ? Float.parseFloat(z[2]) : 0;
                    auf(srv, () -> {
                        ServerPlayer p = spieler(srv);
                        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), b[0] + dreh, b[1] + neig);
                    });
                }
                warten = 4;
            }
            case "sicht" -> mc.options.fov().set(Integer.parseInt(rest.strip()));
            // Alles, was im F3-Bildschirm stünde (auch von anderen Mods), ins Protokoll
            case "f3" -> {
                // die rechte Spalte liest den angesehenen Block; den setzt sonst erst das Zeichnen
                for (String w : new String[]{"block", "liquid"}) {
                    try {
                        var fd = net.minecraft.client.gui.components.DebugScreenOverlay.class.getDeclaredField(w);
                        fd.setAccessible(true);
                        fd.set(mc.getDebugOverlay(), mc.player.pick(20, 0, false));
                    } catch (ReflectiveOperationException e) {
                        Riftverse.LOGGER.warn("RIFTVERSE-FOTOS: F3 nicht lesbar: {}", e.toString());
                    }
                }
                for (String w : new String[]{"getGameInformation", "getSystemInformation"}) {
                    try {
                        var m = net.minecraft.client.gui.components.DebugScreenOverlay.class.getDeclaredMethod(w);
                        m.setAccessible(true);
                        for (Object o : (List<?>) m.invoke(mc.getDebugOverlay())) if (!String.valueOf(o).isBlank()) Riftverse.LOGGER.info("RIFTVERSE-FOTOS: F3 {}", o);
                    } catch (ReflectiveOperationException e) {
                        Riftverse.LOGGER.warn("RIFTVERSE-FOTOS: F3 nicht lesbar: {}", e.toString());
                    }
                }
            }
            case "fern" -> dev.riftverse.client.fern.FernConfig.FERNSICHT.set(dev.riftverse.client.fern.FernConfig.Stufe.valueOf(rest.strip()));
            case "dh" -> {
                if (net.neoforged.fml.ModList.get().isLoaded("distanthorizons")) dev.riftverse.fern.DhGelaende.fotostudio();
            }
            case "warte" -> warten = Integer.parseInt(rest.strip());
            case "anim" -> auf(srv, () -> {
                for (Entity e : level(srv).getAllEntities()) if (e instanceof GeoEntity g) g.triggerAnim("aktion", rest.strip());
            });
            case "foto" -> {
                if (!gezeichnet(mc)) return false;
                bild(mc, rest.strip());
                warten = 2;
            }
            case "serie", "film" -> {
                // film beginnt sofort, damit kurze Aktionen nicht schon vorbei sind
                if (t[0].equalsIgnoreCase("serie") && !gezeichnet(mc)) return false;
                String[] z = rest.strip().split("\\s+");
                int n = Integer.parseInt(z[1]), abstand = Integer.parseInt(z[2]);
                schritte.poll();
                for (int i = n; i >= 1; i--) {
                    schritte.addFirst("warte " + abstand);
                    schritte.addFirst("sofort " + z[0] + "_" + i);
                }
                schritte.addFirst("warte 0");   // wird vom Aufrufer entfernt
            }
            case "sofort" -> bild(mc, rest.strip());
            default -> Riftverse.LOGGER.error("RIFTVERSE-FOTOS: unbekannter Schritt „{}“", zeile);
        }
        return true;
    }

    /** Ist die Umgebung seit einigen Ticks vollständig geladen und gezeichnet? */
    private static boolean gezeichnet(Minecraft mc) {
        gewartet++;
        ruhig = mc.levelRenderer.hasRenderedAllSections() && geladen(mc) ? ruhig + 1 : 0;
        if (ruhig < 25 && gewartet < GEDULD) return false;
        if (gewartet >= GEDULD) Riftverse.LOGGER.warn("RIFTVERSE-FOTOS: Umgebung nicht rechtzeitig fertig");
        gewartet = 0;
        ruhig = 0;
        return true;
    }

    /** Sind die Chunks um den Spieler da? Nach einem weiten Sprung zeigt die Zahl der geladenen Chunks noch die alte Umgebung. */
    private static boolean geladen(Minecraft mc) {
        int r = Math.max(4, mc.options.getEffectiveRenderDistance() - 2);
        net.minecraft.world.level.ChunkPos m = mc.player.chunkPosition();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            if (x * x + z * z <= r * r && !mc.level.getChunkSource().hasChunk(m.x + x, m.z + z)) return false;
        }
        return true;
    }

    private static void bild(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {
        });
        Riftverse.LOGGER.info("RIFTVERSE-FOTOS: Bild {} ({} s, {} Bilder/s)", name, (System.currentTimeMillis() - beginn) / 1000, mc.getFps());
    }

    private static void auf(IntegratedServer srv, Runnable r) {
        server = srv.submit(r);
    }

    private static ServerPlayer spieler(IntegratedServer srv) {
        return srv.getPlayerList().getPlayers().getFirst();
    }

    private static ServerLevel level(IntegratedServer srv) {
        ServerLevel l = welt == null ? null : srv.getLevel(welt.dimension());
        return l == null ? srv.overworld() : l;
    }

    private static String einsetzen(ServerLevel l, String s) {
        Matcher m = BODEN.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            int x = Integer.parseInt(m.group(2)), z = Integer.parseInt(m.group(3));
            l.getChunk(x >> 4, z >> 4);
            double y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (m.group(1).equals("u")) {
                // Boden unter schwebenden Bergen: von Y 150 abwärts der erste feste Block
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 150, z);
                while (p.getY() > l.getMinBuildHeight() && !l.getBlockState(p).isFaceSturdy(l, p, Direction.UP)) p.move(0, -1, 0);
                y = p.getY() + 1;
            }
            if (m.group(4) != null) y += Double.parseDouble(m.group(4));
            // ganze Zahlen ohne Komma: fill und setblock nehmen nichts anderes
            m.appendReplacement(sb, y == Math.rint(y) ? String.valueOf((long) y) : String.format(Locale.ROOT, "%.2f", y));
        }
        return m.appendTail(sb).toString();
    }

    private static void ende(Minecraft mc, String grund) {
        fertig = true;
        Riftverse.LOGGER.info("RIFTVERSE-FOTOS: ENDE ({})", grund);
        mc.stop();
    }
}
