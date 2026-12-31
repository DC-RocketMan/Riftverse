package dev.riftverse.devtest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.riftverse.Riftverse;
import dev.riftverse.lumora.Harzader;
import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.lumora.ding.Herbarium;
import dev.riftverse.lumora.tier.Gleitrochen;
import dev.riftverse.lumora.tier.Klippenschwinge;
import dev.riftverse.lumora.tier.Lumbok;
import dev.riftverse.lumora.tier.LumoraBestand;
import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.Nachtpirscher;
import dev.riftverse.lumora.tier.Schleierqualle;
import dev.riftverse.lumora.tier.Stachelroller;
import dev.riftverse.lumora.tier.Sumpflauerer;
import dev.riftverse.universe.Einzigartig;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModLumora;
import dev.riftverse.universe.UniverseType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 12b (Tiere von Lumora): Modell- und Animationsdateien passen zum Code, die Tiere stehen in den
 * richtigen Biomen, und das Verhalten stimmt. Lumbok: Schlägt man einen, stürmt die ganze Herde los und trifft auch.
 */
final class RauchTestM12b {
    private static final List<Lumbok> herde = new ArrayList<>();
    private static Lumbok kalb;
    private static Husk gegner;
    private static int phase, serverTicks, schlagBei;

    private RauchTestM12b() {
    }

    static void aufbauen(MinecraftServer server, ServerLevel level, BlockPos base) {
        dateien("lumbok", "stehen", "gehen", "rennen", "fressen", "drohen", "stoss");

        dateien("gleitrochen", "gleiten", "schlagen", "hieb");
        dateien("nachtpirscher", "stehen", "gehen", "schleichen", "rennen", "fauchen", "sprung", "biss");
        dateien("schleierqualle", "schweben", "nesseln");
        dateien("sumpflauerer", "stehen", "gehen", "schwimmen", "drohen", "biss");
        dateien("klippenschwinge", "kreisen", "schlagen", "sturz", "schrei", "krallen");
        dateien("stachelroller", "stehen", "gehen", "kugel", "rollen");
        dateien("glimmhuepfer", "stehen", "huepfen");
        check(LumoraBestand.lebtIn(ModEntities.LUMBOK.get(), biom("bluetenlichtungen")) && !LumoraBestand.lebtIn(ModEntities.LUMBOK.get(), biom("leuchtsumpf"))
                && LumoraBestand.lebtIn(ModEntities.SUMPFLAUERER.get(), biom("leuchtsumpf")) && LumoraBestand.lebtIn(ModEntities.GLIMMHUEPFER.get(), biom("sporental")),
                "12b: jede Art lebt in ihren Biomen");
        ServerLevel lumora = server.getLevel(UniverseType.LUMORA.dimension());
        check(lumora != null && lumora.dimensionType().ambientLight() > 0.05f, "12b: unter den schwebenden Bergen ist es nicht stockdunkel");

        // Bestand: rund um die Ankunft auffüllen, die Obergrenze hält
        BlockPos ank = Einzigartig.of(UniverseType.LUMORA).ankunft();
        for (int cx = -3; cx <= 3; cx++) for (int cz = -3; cz <= 3; cz++) lumora.setChunkForced((ank.getX() >> 4) + cx, (ank.getZ() >> 4) + cz, true);
        check(LumoraWesen.beiAnkunft(lumora, ank.getCenter()) && !LumoraWesen.beiAnkunft(lumora, ank.getCenter().add(60, 0, 0)), "12b: an der Ankunft jagt nichts");
        gehegeBauen(level, base.south(40));
        lumenharz(server, level, base.south(60));

        // Gehege: 22 × 22 mit Glaswand
        for (int cx = base.getX() >> 4; cx <= (base.getX() + 22) >> 4; cx++) {
            for (int cz = base.getZ() >> 4; cz <= (base.getZ() + 22) >> 4; cz++) level.setChunkForced(cx, cz, true);
        }
        for (int x = 0; x < 22; x++) {
            for (int z = 0; z < 22; z++) {
                level.setBlock(base.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                if (x == 0 || z == 0 || x == 21 || z == 21) {
                    for (int y = 0; y < 3; y++) level.setBlock(base.offset(x, y, z), Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            Lumbok l = ModEntities.LUMBOK.get().create(level);
            l.moveTo(base.getX() + 4.5, base.getY(), base.getZ() + 4.5 + i * 5, 0, 0);
            l.setPersistenceRequired();
            level.addFreshEntity(l);
            herde.add(l);
        }
        kalb = ModEntities.LUMBOK.get().create(level);
        kalb.setBaby(true);
        kalb.moveTo(base.getX() + 3.5, base.getY(), base.getZ() + 17.5, 0, 0);
        level.addFreshEntity(kalb);
        check(kalb.getBbHeight() < herde.getFirst().getBbHeight(), "12b: Lumbok-Kälber sind kleiner");
        check(herde.getFirst().isFood(new ItemStack(ModLumora.LATERNENGRAS.get())), "12b: Lumboks fressen Laternengras");

        gegner = EntityType.HUSK.create(level);
        gegner.moveTo(base.getX() + 16.5, base.getY(), base.getZ() + 9.5, 0, 0);
        gegner.setNoAi(true);
        gegner.setPersistenceRequired();
        level.addFreshEntity(gegner);
    }

    static boolean fertig() {
        return phase == 3 && versuchPhase == 2;
    }

    // ------------------------------------------------------------------ Teil 2: Lumenharz, Herbarium, Sporennächte

    private static void lumenharz(MinecraftServer server, ServerLevel level, BlockPos p) {
        // Harzader zapfen und nachwachsen lassen
        level.setBlock(p, ModLumora.LUMENHOLZ_ADER.get().defaultBlockState(), Block.UPDATE_ALL);
        check(level.getBlockState(p).getValue(Harzader.VOLL) && level.getBlockState(p).getLightEmission(level, p) == 11, "12b: eine frische Harzader ist voll und leuchtet");
        Harzader.zapfen(level.getBlockState(p), level, p, Direction.UP);
        check(!level.getBlockState(p).getValue(Harzader.VOLL) && level.getBlockState(p).getLightEmission(level, p) == 0, "12b: angezapft wird die Ader dunkel");
        int ticks = 0;
        while (!level.getBlockState(p).getValue(Harzader.VOLL) && ticks < 5000) {
            level.getBlockState(p).randomTick(level, p, level.random);
            ticks++;
        }
        check(ticks < 5000, "12b: die Harzader wächst nach (nach " + ticks + " Zufallsticks)");

        // Herbarium: 36 Einträge, jede Pflanze zählt einmal, die Lampe gibt es genau einmal
        ItemStack buch = new ItemStack(ModLumora.HERBARIUM.get());
        check(Herbarium.eintraege().size() == 36, "12b: das Herbarium hat 36 Pflanzen (" + Herbarium.eintraege().size() + ")");
        check(Herbarium.eintragen(buch, Blocks.OAK_LOG.defaultBlockState()) == null, "12b: fremde Pflanzen kommen nicht ins Herbarium");
        for (Herbarium.Eintrag e : Herbarium.eintraege()) Herbarium.eintragen(buch, e.bild().get().defaultBlockState());
        check(Herbarium.anzahl(buch) == 36 && Herbarium.eintragen(buch, ModLumora.LUMENHOLZ.get().defaultBlockState()) == null, "12b: alle 36 lassen sich eintragen, doppelte nicht");
        check(Herbarium.belohnen(buch) && !Herbarium.belohnen(buch), "12b: das volle Herbarium gibt genau eine goldene Lampe");

        // Rezepte
        StringBuilder fehlt = new StringBuilder();
        for (String r : new String[]{"lumora/lumenlinse", "lumora/lumenlampe_tuerkis", "lumora/lumenlampe_violett", "lumora/lumenlampe_magenta", "lumora/lumenfackel",
                "lumora/leder_aus_lumbok_haut", "lumora/leuchtteppich", "lumora/klauendolch", "lumora/spektralpfeil_aus_leuchtstachel", "lumora/herbarium",
                "praezisions_montierer/modul_nachtsicht_linse_lumen"}) {
            if (server.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("riftverse", r)).isEmpty()) fehlt.append(' ').append(r);
        }
        check(fehlt.isEmpty(), "12b: alle Rezepte aus Teil 2 sind da" + fehlt);

        // Licht gegen den Nachtpirscher: eine Fackel wirkt 7, eine Lumenfackel 12 Blöcke weit
        BlockPos q = p.offset(0, 0, 30);
        level.setBlock(q.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(q, Blocks.TORCH.defaultBlockState(), Block.UPDATE_ALL);
        boolean nah = Nachtpirscher.lichtBei(level, q.east(6)), fern = Nachtpirscher.lichtBei(level, q.east(11));
        level.setBlock(q, ModLumora.LUMENFACKEL.get().defaultBlockState(), Block.UPDATE_ALL);
        check(nah && !fern && Nachtpirscher.lichtBei(level, q.east(11)) && !Nachtpirscher.lichtBei(level, q.east(14)), "12b: Fackeln wirken 7, Lumenfackeln 12 Blöcke weit");

        // Sporennächte: aus je sechs Tagen genau einer
        boolean genau = true;
        for (long b = 0; b < 50; b++) {
            int n = 0;
            for (long t = 0; t < 6; t++) if (LumoraVerhalten.sporentag(b * 6 + t)) n++;
            genau &= n == 1;
        }
        check(genau, "12b: aus je sechs Nächten ist eine Sporennacht");
    }

    private static ResourceKey<Biome> biom(String name) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("riftverse", "lumora_" + name));
    }

    // ------------------------------------------------------------------ die übrigen Tiere

    /** Ein Tier, sein Gegner (ein stiller Wüstenzombie), was es auslöst und was danach gelten muss. */
    private record Versuch(String text, LivingEntity tier, Husk gegner, Runnable los, BooleanSupplier ziel) {
    }

    private static final List<Versuch> versuche = new ArrayList<>();
    private static int versuchPhase, versuchStart;

    /** Sechs Boxen nebeneinander, 12 × 12, oben offen. */
    private static void gehegeBauen(ServerLevel level, BlockPos b) {
        for (int i = 0; i < 6; i++) {
            BlockPos e = b.east(i * 13);
            for (int cx = e.getX() >> 4; cx <= (e.getX() + 12) >> 4; cx++) for (int cz = e.getZ() >> 4; cz <= (e.getZ() + 12) >> 4; cz++) level.setChunkForced(cx, cz, true);
            for (int x = 0; x < 13; x++) for (int z = 0; z < 13; z++) {
                level.setBlock(e.offset(x, -1, z), Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
                boolean wand = x == 0 || z == 0 || x == 12 || z == 12;
                for (int y = 0; y < 3; y++) level.setBlock(e.offset(x, y, z), wand ? Blocks.GLASS.defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        Nachtpirscher np = tier(level, ModEntities.NACHTPIRSCHER.get(), b.offset(3, 0, 6));
        Husk g1 = gegner(level, b.offset(9, 0, 6));
        versuche.add(new Versuch("der Nachtpirscher faucht und springt sein Opfer an", np, g1, () -> np.jage(g1), () -> g1.getHealth() < g1.getMaxHealth()));
        Sumpflauerer sl = tier(level, ModEntities.SUMPFLAUERER.get(), b.offset(13 + 3, 0, 6));
        Husk g2 = gegner(level, b.offset(13 + 8, 0, 6));
        versuche.add(new Versuch("der Sumpflauerer schnellt vor und beißt", sl, g2, () -> sl.jage(g2), () -> g2.getHealth() < g2.getMaxHealth()));
        Klippenschwinge ks = tier(level, ModEntities.KLIPPENSCHWINGE.get(), b.offset(26 + 6, 16, 6));
        Husk g3 = gegner(level, b.offset(26 + 6, 0, 6));
        versuche.add(new Versuch("die Klippenschwinge stößt herab", ks, g3, () -> ks.jage(g3), () -> g3.getHealth() < g3.getMaxHealth()));
        Gleitrochen gr = tier(level, ModEntities.GLEITROCHEN.get(), b.offset(39 + 6, 8, 6));
        Husk g4 = gegner(level, b.offset(39 + 6, 0, 6));
        versuche.add(new Versuch("ein geschlagener Gleitrochen wehrt sich", gr, g4, () -> gr.hurt(level.damageSources().mobAttack(g4), 1), () -> g4.getHealth() < g4.getMaxHealth()));
        Schleierqualle sq = tier(level, ModEntities.SCHLEIERQUALLE.get(), b.offset(52 + 6, 1, 6));
        Husk g5 = gegner(level, b.offset(52 + 6, 0, 6));
        versuche.add(new Versuch("die Schleierqualle nesselt bei Berührung und lässt schweben", sq, g5, () -> sq.setPos(g5.position().add(0, 0.6, 0)),
                () -> g5.getHealth() < g5.getMaxHealth() && g5.hasEffect(MobEffects.LEVITATION)));
        Stachelroller sr = tier(level, ModEntities.STACHELROLLER.get(), b.offset(65 + 5, 0, 6));
        Husk g6 = gegner(level, b.offset(65 + 7, 0, 6));
        versuche.add(new Versuch("der Stachelroller rollt sich ein und sticht", sr, g6, () -> sr.hurt(level.damageSources().mobAttack(g6), 1), () -> {
            if (sr.eingerollt() && sr.invulnerableTime <= 10 && g6.getHealth() == g6.getMaxHealth()) sr.hurt(level.damageSources().mobAttack(g6), 1);
            return sr.eingerollt() && g6.getHealth() < g6.getMaxHealth() && sr.isAlive();
        }));
    }

    private static <T extends Mob> T tier(ServerLevel level, EntityType<T> typ, BlockPos p) {
        T t = typ.create(level);
        t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, -90, 0);
        t.setPersistenceRequired();
        level.addFreshEntity(t);
        return t;
    }

    private static Husk gegner(ServerLevel level, BlockPos p) {
        Husk h = tier(level, EntityType.HUSK, p);
        h.setNoAi(true);
        return h;
    }

    /** Zweimal auffüllen: Die Obergrenze gilt auch, wenn schon Tiere da sind. */
    private static void bestandPruefen(MinecraftServer server) {
        ServerLevel lumora = server.getLevel(UniverseType.LUMORA.dimension());
        BlockPos ank = Einzigartig.of(UniverseType.LUMORA).ankunft();
        int neu = LumoraBestand.auffuellen(lumora, ank.getCenter(), 200) + LumoraBestand.auffuellen(lumora, ank.getCenter(), 200);
        check(neu > 3 && neu <= LumoraBestand.HOECHSTENS, "12b: der Bestand füllt sich und bleibt bei höchstens " + LumoraBestand.HOECHSTENS + " (" + neu + " Tiere)");
    }

    private static void versucheTick(MinecraftServer server) {
        if (versuche.isEmpty() || versuchPhase == 2) return;
        if (versuchPhase == 0) {
            if (serverTicks > 2000 || versuche.stream().allMatch(v -> v.tier.tickCount >= 20)) {
                bestandPruefen(server);
                versuche.forEach(v -> v.los.run());
                versuchPhase = 1;
                versuchStart = serverTicks;
            }
            return;
        }
        versuche.removeIf(v -> {
            boolean ok = v.ziel.getAsBoolean();
            if (ok) check(true, "12b: " + v.text);
            return ok;
        });
        if (versuche.isEmpty() || serverTicks - versuchStart > 500) {
            for (Versuch v : versuche) check(false, "12b: " + v.text + " (Tier " + v.tier.position() + " Alter " + v.tier.tickCount + ", Gegner " + v.gegner.position()
                    + ", Zustand " + (v.tier instanceof LumoraWesen w ? w.zustand() : -1) + ")");
            versuchPhase = 2;
        }
    }

    /**
     * Läuft jeden Server-Tick. Der Ablauf richtet sich nach dem Alter der Tiere, nicht nach der Tickzahl des Servers: In frisch
     * erzwungenen Chunks ticken Tiere je nach Rechner erst später los, und ein Schlag im Alter 0 löst keine Gegenwehr aus
     * (HurtByTargetGoal vergleicht den Zeitpunkt mit 0).
     */
    static void tick(ServerLevel level) {
        if (fertig() || herde.isEmpty()) return;
        serverTicks++;
        versucheTick(level.getServer());
        if (phase == 3) return;
        int alter = herde.stream().mapToInt(l -> l.tickCount).min().orElse(0);
        if (phase == 0 && alter >= 20) {
            Riftverse.LOGGER.info("RIFTVERSE-RAUCHTEST: 12b: Tiere sind nach {} Server-Ticks 20 Ticks alt", serverTicks);
            schlagen(level);
            schlagBei = alter;
            phase = 1;
        } else if (phase == 1 && alter >= schlagBei + 15) {
            herdePruefen();
            phase = 2;
        } else if (phase == 2 && (gegner.getHealth() < gegner.getMaxHealth() || alter >= schlagBei + 320)) {
            ergebnis();
            phase = 3;
        } else if (serverTicks > 2400) {
            check(false, "12b: die Tiere ticken nicht (Alter " + alter + " nach " + serverTicks + " Server-Ticks)");
            phase = 3;
        }
    }

    /** Die Tiere laufen schon: einen Lumbok schlagen. */
    private static void schlagen(ServerLevel level) {
        check(herde.stream().allMatch(l -> l.getTarget() == null), "12b: Lumboks sind friedlich, solange keiner schlägt");
        herde.getFirst().hurt(level.damageSources().mobAttack(gegner), 1);
    }

    /** Kurz danach: Die ganze Herde hat das Ziel, das Kalb nicht. */
    private static void herdePruefen() {
        long n = herde.stream().filter(l -> l.getTarget() == gegner).count();
        check(n == herde.size(), "12b: die ganze Herde stürmt los (" + n + " von " + herde.size() + ")");
    }

    private static void ergebnis() {
        check(gegner.isDeadOrDying() || gegner.getHealth() < gegner.getMaxHealth(),
                "12b: der Sturm trifft (Gegner hat noch " + gegner.getHealth() + " von " + gegner.getMaxHealth() + ")");
        check(kalb.isAlive() && herde.stream().allMatch(Lumbok::isAlive), "12b: die Herde lebt noch");
    }

    /** Modell, Texturen und Animationen liegen im Mod, und jede benutzte Animation gibt es. */
    private static void dateien(String tier, String... anims) {
        StringBuilder fehlt = new StringBuilder();
        for (String d : new String[]{"geo/entity/" + tier + ".geo.json", "textures/entity/" + tier + ".png", "textures/entity/" + tier + "_leuchten.png"}) {
            if (RauchTestM12b.class.getResource("/assets/riftverse/" + d) == null) fehlt.append(' ').append(d);
        }
        try (InputStream in = RauchTestM12b.class.getResourceAsStream("/assets/riftverse/animations/entity/" + tier + ".animation.json")) {
            JsonObject a = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("animations");
            for (String n : anims) if (!a.has(n)) fehlt.append(" Animation ").append(n);
        } catch (Exception e) {
            fehlt.append(" Animationen (").append(e).append(')');
        }
        check(fehlt.isEmpty(), "12b: " + tier + " hat Modell, Texturen und Animationen" + fehlt);
    }
}
