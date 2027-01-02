package dev.riftverse.devtest;

import dev.riftverse.himmel.Himmelsbild;
import dev.riftverse.minen.Laerm;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModLand;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.steppe.Bison;
import dev.riftverse.steppe.Herde;
import dev.riftverse.steppe.Herdentier;
import dev.riftverse.steppe.SteppenBestand;
import dev.riftverse.steppe.SteppenHandel;
import dev.riftverse.steppe.Steppenbewohner;
import dev.riftverse.steppe.Steppenwolf;
import dev.riftverse.steppe.Wildpferd;
import dev.riftverse.tech.BiomasseKesselBlockEntity;
import dev.riftverse.tech.Solarart;
import dev.riftverse.tech.SolarpanelBlockEntity;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.SpiegelZeit;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Landschaft;
import dev.riftverse.universe.weite.WeitePlan;
import dev.riftverse.universe.weite.WeitePlan.Platz;
import dev.riftverse.wueste.Sand;
import dev.riftverse.wueste.Sandsturm;
import dev.riftverse.wueste.Sandwurm;
import dev.riftverse.wueste.Wurmjagd;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.EnumSet;
import java.util.List;

import static dev.riftverse.devtest.RauchTest.check;

/** Rauchtest für Meilenstein 14b: Gelände, Lager und Herden der Steppe, Himmel, Sturm und Sandwurm der Wüste, Solarpanels. */
final class RauchTestM14b {
    private static ServerLevel steppe, wueste;
    private static Platz lager;
    private static BlockPos weide, sand;
    private static Bison bison;
    private static Vec3 bisonStart;
    private static Pig schwein;
    private static int ticks = -1, phase, seit;
    private static boolean fertig = true, gesprungen;

    private RauchTestM14b() {
    }

    static boolean fertig() {
        return fertig;
    }

    static void aufbauen(MinecraftServer server) {
        RauchTestM12b.dateien("wildpferd", "stehen", "grasen", "gehen", "rennen", "steigen");
        RauchTestM12b.dateien("bison", "stehen", "grasen", "gehen", "rennen", "drohen");
        RauchTestM12b.dateien("steppenwolf", "stehen", "gehen", "rennen", "beissen", "heulen");
        RauchTestM12b.dateien("steppenadler", "segeln", "fliegen", "sturz");
        RauchTestM12b.dateien("murmeltier", "stehen", "wachen", "gehen", "pfeifen");
        RauchTestM12b.dateien("steppenbewohner", "stehen", "gehen", "winken", "reden");
        steppe = server.getLevel(UniverseType.STEPPE.dimension());
        wueste = server.getLevel(UniverseType.DOPPELSONNEN_WUESTE.dimension());
        check(steppe != null && wueste != null, "14b: Steppe und Doppelsonnen-Wüste sind geladen");
        if (steppe == null || wueste == null) return;
        check(UniverseType.STEPPE.weight() == 8 && UniverseType.DOPPELSONNEN_WUESTE.weight() == 7, "14b: Gewichte 8 und 7");
        himmel();
        sturm();
        solar();
        steppenGelaende();
        wuestenGelaende();
        phase = 0;
        ticks = 0;
        seit = 0;
        fertig = false;
    }

    private static GenomGelaende gelaende(UniverseType t, int x, int z) {
        return (GenomGelaende) UniverseProfile.get(new UniverseId(t, x, z)).gelaende;
    }

    private static void himmel() {
        boolean zwei = true, berge = true;
        for (int i = 0; i < 30; i++) {
            Himmelsbild w = Himmelsbild.von(new UniverseId(UniverseType.DOPPELSONNEN_WUESTE, i, 1)), s = Himmelsbild.von(new UniverseId(UniverseType.STEPPE, i, 1));
            zwei &= w.zweite() != null && w.sonne() != null && w.sonne().groesse() > 2 * w.zweite().sonne().groesse();
            berge &= s.berge() != null && s.zweite() == null;
        }
        check(zwei, "14b: über der Wüste stehen eine große und eine kleine Sonne");
        check(berge, "14b: rund um die Steppe stehen Schneeberge");
        boolean hinUndHer = true, steigt = true;
        long vor = -1;
        for (long t = 0; t < 48_000; t += 37) {
            long v = SpiegelZeit.verschieben(SpiegelZeit.DOPPELSONNE, t);
            steigt &= v >= vor;
            vor = v;
            hinUndHer &= Math.abs(SpiegelZeit.zurueck(SpiegelZeit.DOPPELSONNE, v) - t) <= 2;
        }
        check(steigt && hinUndHer, "14b: die Uhr der Wüste läuft nie rückwärts und lässt sich umrechnen");
        int hell = 0, normal = 0;
        for (long t = 0; t < 24_000; t += 50) {
            if (Math.cos(wueste.dimensionType().timeOfDay(t) * Math.PI * 2) > 0) hell++;
            if (Math.cos(steppe.dimensionType().timeOfDay(t) * Math.PI * 2) > 0) normal++;
        }
        check(hell > normal * 1.2, "14b: in der Wüste ist der Tag länger (" + hell * 50 + " statt " + normal * 50 + " Ticks)");
    }

    private static void sturm() {
        int n = 0;
        for (int tag = 0; tag < 600; tag++) if (Sandsturm.beginn(new UniverseId(UniverseType.DOPPELSONNEN_WUESTE, tag % 5, 2), tag) >= 0) n++;
        check(n > 150 && n < 250, "14b: etwa an jedem dritten Tag ein Sandsturm (" + n + " von 600)");
        check(Sandsturm.staerke(Sandsturm.KOMMT - 1) == 0 && Sandsturm.abstand(0) > 200 && Sandsturm.abstand(Sandsturm.KOMMT) == 0
                && Sandsturm.staerke(Sandsturm.KOMMT + 200) == 1 && Sandsturm.staerke(Sandsturm.GANZ) < 0.01f, "14b: erst kommt die Wand, dann der Sturm");
    }

    private static void solar() {
        Solarart[] a = Solarart.values();
        check(a[1].leistung == 8 * a[0].leistung && a[2].leistung == 8 * a[1].leistung && a[3].leistung == 8 * a[2].leistung, "14b: jeder Solarverbund leistet so viel wie seine acht Teile");
        boolean alle = true;
        for (Solarart s : a) alle &= ModWeite.SOLAR.get(s).get().newBlockEntity(BlockPos.ZERO, ModWeite.SOLAR.get(s).get().defaultBlockState()) instanceof SolarpanelBlockEntity e && e.outputPerTick() >= s.leistung;
        check(alle, "14b: alle fünf Solarpanels haben ihren Generator");
        check(BiomasseKesselBlockEntity.burnDuration(new ItemStack(ModWeite.WINDGRAS.get())) == 200 && BiomasseKesselBlockEntity.burnDuration(new ItemStack(ModWeite.WINDGRASBALLEN.get())) == 1800,
                "14b: Windgras brennt im Biomasse-Kessel");
    }

    // ------------------------------------------------------------------ Gelände

    private static void steppenGelaende() {
        boolean nah = true, fluss = false, flach = true, alle = true, berge = true, anteile = true;
        double kleinster = 999, groesster = 0;
        for (int i = 0; i < 4; i++) {
            GenomGelaende g = gelaende(UniverseType.STEPPE, i, -i);
            Landschaft l = g.landschaft();
            int mx = Multiverse.cellCenter(UniverseType.STEPPE, i), mz = Multiverse.cellCenter(UniverseType.STEPPE, -i);
            nah &= g.plan().plaetzeNahe(mx, mz, 260, true).stream().anyMatch(Platz::bewohnt);
            EnumSet<Landschaft.Ort> orte = EnumSet.noneOf(Landschaft.Ort.class);
            double gipfel = 0;
            Landschaft fern = l.fern();
            int gras = 0, berg = 0, punkte = 0;
            for (int x = -6080; x <= 6080; x += 40) for (int z = -6080; z <= 6080; z += 40) {
                double h = fern.hoehe(mx + x, mz + z);
                Landschaft.Ort o = l.ort(mx + x, mz + z);
                orte.add(o);
                punkte++;
                if (o.tiefland()) gras++;
                if (o == Landschaft.Ort.GEBIRGE) {
                    berg++;
                    berge &= Math.hypot(x, z) > 4200;
                }
                gipfel = Math.max(gipfel, h);
                fluss |= h < l.spiegel;
                if (Math.hypot(x, z) < 240) flach &= l.steil(mx + x, mz + z) < 1;
            }
            anteile &= gras > punkte * 0.55 && berg > punkte * 0.16 && berg < punkte * 0.28;
            alle &= orte.size() == 8;
            kleinster = Math.min(kleinster, gipfel);
            groesster = Math.max(groesster, gipfel);
        }
        check(nah, "14b: in jeder Steppe liegt ein bewohntes Lager nahe der Ankunft");
        check(fluss && flach, "14b: die Steppe ist um die Ankunft sanft und hat Flüsse");
        check(alle, "Landschaft: jede Steppe hat alle acht Unterbiome");
        check(anteile && berge, "Landschaft: die Steppe ist vor allem Grasland, das Gebirge ein Rand weit weg von der Ankunft");
        check(kleinster > 290 && groesster < 440, "Landschaft: echte Berge am Rand, Gipfel zwischen Y " + (int) kleinster + " und " + (int) groesster);
        // Client und Server rechnen getrennt und müssen auf dasselbe kommen
        GenomGelaende g0 = gelaende(UniverseType.STEPPE, 0, 0);
        UniverseProfile.cacheLeeren();
        Landschaft a = g0.landschaft(), b = gelaende(UniverseType.STEPPE, 0, 0).landschaft();
        boolean gleich = a != b;
        for (int k = 0; k < 12000; k += 2) gleich &= a.hoehe(k, 12287 - k) == b.hoehe(k, 12287 - k) && a.hoehe(k, 300 + k % 97) == b.hoehe(k, 300 + k % 97);
        check(gleich, "Landschaft: zweimal berechnet, genau gleich");
        // Der leere Rand liegt jetzt weiter draußen, und dort, wo er früher war, ist Land
        int alt = steppe.getChunk(4096 >> 4, 2048 >> 4).getHeight(Heightmap.Types.WORLD_SURFACE_WG, 0, 0), neu = steppe.getChunk(0, 2048 >> 4).getHeight(Heightmap.Types.WORLD_SURFACE_WG, 8, 0);
        UniverseId rand = new UniverseId(UniverseType.STEPPE, -3, 2);
        check(alt > 40 && neu < 0 && rand.equals(Multiverse.at(UniverseType.STEPPE, rand.minX(), rand.minZ() + 12287)) && rand.mitteX() == -3 * 12288 + 6144,
                "Weite Welten: 12.288 Blöcke breit, mit Leere dazwischen (" + alt + ", " + neu + ")");
        WeitePlan plan = gelaende(UniverseType.STEPPE, 0, 0).plan();
        int m = Multiverse.cellCenter(UniverseType.STEPPE, 0);
        lager = plan.plaetzeNahe(m, m, 260, true).stream().filter(Platz::bewohnt).findFirst().orElseThrow();
        for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) steppe.setChunkForced((lager.x() >> 4) + cx, (lager.z() >> 4) + cz, true);
        ruhe(steppe, m, m, "Steppe");
        int filz = 0, tuer = 0, bett = 0, gras = 0, boden = 0;
        for (int x = -60; x <= 60; x++) for (int z = -60; z <= 60; z++) {
            boolean drin = Math.hypot(x, z) < 27;
            if (!drin) {
                BlockPos p = steppe.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(lager.x() + x, 0, lager.z() + z));
                if (steppe.getBlockState(p.below()).is(Blocks.GRASS_BLOCK) || steppe.getBlockState(p.below()).is(ModLand.GRASNARBE.get())) {
                    boden++;
                    if (steppe.getBlockState(p).is(ModWeite.WINDGRAS.get()) || steppe.getBlockState(p).getBlock() instanceof dev.riftverse.land.Landpflanze) gras++;
                }
                continue;
            }
            for (int y = 0; y < 9; y++) {
                BlockState s = steppe.getBlockState(new BlockPos(lager.x() + x, lager.y() + y, lager.z() + z));
                if (s.is(ModWeite.JURTENFILZ.get())) filz++;
                if (s.getBlock() instanceof DoorBlock) tuer++;
                if (s.getBlock() instanceof BedBlock) bett++;
            }
        }
        int n = lager.jurten().size();
        check(filz > n * 40 && tuer == n * 2 && bett == n * 4, "14b: " + n + " Jurten mit Tür und zwei Betten (" + filz + " Filz, " + tuer + ", " + bett + ")");
        check(boden > 5000 && gras > boden * 0.4, "14b: Gras bedeckt die Steppe (" + gras + " von " + boden + ")");
        // eine Weide abseits des Lagers
        weide = new BlockPos(lager.x() + 46, 0, lager.z() + 46);
    }

    private static void wuestenGelaende() {
        boolean trocken = true, fels = true;
        int gaenge = 0;
        for (int i = 0; i < 3; i++) {
            UniverseId id = new UniverseId(UniverseType.DOPPELSONNEN_WUESTE, i, i);
            GenomGelaende g = (GenomGelaende) UniverseProfile.get(id).gelaende;
            int m = Multiverse.cellCenter(UniverseType.DOPPELSONNEN_WUESTE, i);
            trocken &= !UniverseProfile.get(id).hasFluid();
            fels &= !Double.isNaN(g.plan().felsOben(m, m));
            for (int k = 0; k < 4000; k++) if (g.wurmgang(m + k % 200 * 5 - 500, 5 + k / 200 * 2, m + k * 7 % 900 - 450) < 1) gaenge++;
        }
        check(trocken && fels, "14b: in der Wüste gibt es kein Wasser, und man kommt auf Fels an");
        check(gaenge > 50 && gaenge < 1500, "14b: Wurmgänge durchziehen den Boden (" + gaenge + " von 12000 Stellen)");
        oasen(wueste);
        int m = Multiverse.cellCenter(UniverseType.DOPPELSONNEN_WUESTE, 0);
        for (int cx = -5; cx <= 5; cx++) for (int cz = -5; cz <= 5; cz++) wueste.setChunkForced((m >> 4) + cx, (m >> 4) + cz, true);
        check(!Sand.tief(wueste, m, m), "14b: unter den Felsen der Ankunft passt kein Wurm");
        sand = null;
        for (int i = 0; i < 400 && sand == null; i++) {
            double w = i * 2.4, l = 28 + i * 0.07;
            int x = m + (int) (Math.cos(w) * l), z = m + (int) (Math.sin(w) * l);
            boolean frei = true;
            for (int q = 0; q < 8 && frei; q++) frei = Sand.tief(wueste, x + Math.cos(q * 0.785) * 9, z + Math.sin(q * 0.785) * 9);
            if (frei) sand = new BlockPos(x, Sand.oben(wueste, x, z), z);
        }
        check(sand != null, "14b: offener, tiefer Sand neben der Ankunft");
        if (sand == null) return;
        int glas = Sandsturm.verglasen(wueste, sand.offset(7, 0, 7).atY(Sand.oben(wueste, sand.getX() + 7, sand.getZ() + 7)));
        check(glas >= 3, "14b: ein Blitz macht aus Sand Sonnenglas (" + glas + ")");
    }

    /** Der Boden muss von Anfang an zur Ruhe gekommen sein: Jede Änderung ließe den Chunk neu zeichnen. */
    private static void ruhe(ServerLevel l, int mx, int mz, String wo) {
        java.util.Map<String, Integer> arten = new java.util.TreeMap<>();
        int wechsel = 0, versuche = 0;
        for (int x = -24; x < 24; x++) for (int z = -24; z < 24; z++) {
            int oben = l.getHeight(Heightmap.Types.WORLD_SURFACE, mx + x, mz + z);
            for (int y = oben - 5; y <= oben; y++) {
                BlockPos p = new BlockPos(mx + x, y, mz + z);
                var vorher = l.getBlockState(p);
                if (!vorher.isRandomlyTicking()) continue;
                java.util.Map<BlockPos, net.minecraft.world.level.block.state.BlockState> umgebung = new java.util.HashMap<>();
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -3, -1), p.offset(1, 1, 1))) umgebung.put(q.immutable(), l.getBlockState(q));
                versuche++;
                for (int i = 0; i < 3; i++) l.getBlockState(p).randomTick(l, p, l.random);
                for (var e : umgebung.entrySet()) {
                    var jetzt = l.getBlockState(e.getKey());
                    if (jetzt == e.getValue()) continue;
                    wechsel++;
                    arten.merge(e.getValue().getBlock().getDescriptionId() + ">" + jetzt.getBlock().getDescriptionId() + " unter " + l.getBlockState(e.getKey().above()).getBlock().getDescriptionId(), 1, Integer::sum);
                }
            }
        }
        check(wechsel < 40, "Landschaft: der Boden in der " + wo + " bleibt ruhig (" + wechsel + " Änderungen bei " + versuche + " Blöcken) " + arten);
    }

    /** Alle fünf Landschaften in jeder Wüste, dazu hier und da eine Oase mit Wasser und Palmen. */
    private static void oasen(ServerLevel wueste) {
        boolean alle = true, selten = true;
        java.util.List<Integer> zahlen = new java.util.ArrayList<>();
        WeitePlan.Oase oase = null;
        for (int i = 0; i < 4; i++) {
            UniverseId id = new UniverseId(UniverseType.DOPPELSONNEN_WUESTE, i, -i);
            GenomGelaende g = gelaende(UniverseType.DOPPELSONNEN_WUESTE, i, -i);
            EnumSet<Landschaft.Ort> orte = EnumSet.noneOf(Landschaft.Ort.class);
            java.util.Set<WeitePlan.Oase> da = new java.util.HashSet<>();
            for (int x = 100; x < 12188; x += 24) for (int z = 100; z < 12188; z += 24) {
                orte.add(g.landschaft().ort(id.minX() + x, id.minZ() + z));
                WeitePlan.Oase o = g.plan().oaseBei(id.minX() + x, id.minZ() + z, 12);
                if (o != null) da.add(o);
            }
            alle &= orte.size() == 5;
            selten &= da.size() <= 7;
            zahlen.add(da.size());
            // die nächste zur Ankunft, damit der Test nicht ans Ende der Welt muss
            if (oase == null && !da.isEmpty()) oase = da.stream().min(java.util.Comparator.comparingInt(WeitePlan.Oase::x)).get();
        }
        check(alle, "Landschaft: jede Wüste hat alle fünf Unterbiome");
        check(selten && oase != null, "Landschaft: Oasen sind selten (" + zahlen + " in vier Wüsten)");
        if (oase == null) return;
        int wasser = 0, palmen = 0;
        for (int x = -40; x <= 40; x++) for (int z = -40; z <= 40; z++) {
            int bx = oase.x() + x, bz = oase.z() + z;
            wueste.getChunk(bx >> 4, bz >> 4);
            if (wueste.getBlockState(new BlockPos(bx, oase.y(), bz)).is(Blocks.WATER)) wasser++;
            for (int y = 1; y < 5; y++) if (wueste.getBlockState(new BlockPos(bx, oase.y() + y, bz)).is(ModLand.DATTELSTAMM.get())) palmen++;
        }
        ruhe(wueste, oase.x(), oase.z(), "Oase");
        check(wasser > 80 && palmen > 6, "Landschaft: die Oase hat einen Teich (" + wasser + " Blöcke) und Palmen (" + palmen + " Stammstücke)");
        check(wueste.getBiome(new BlockPos(oase.x(), oase.y(), oase.z())).is(dev.riftverse.Riftverse.id("wueste_oase")), "Landschaft: dort ist das Biom Oase");
    }

    // ------------------------------------------------------------------ Ablauf

    private static void weiter() {
        phase++;
        seit = ticks;
    }

    static void tick() {
        if (fertig || ticks < 0) return;
        ticks++;
        switch (phase) {
            case 0 -> {
                if (ticks < 60) return;
                bewohner();
                herden();
                weiter();
            }
            case 1 -> {
                if (ticks - seit < 90) return;
                check(bison.position().subtract(bisonStart).horizontalDistance() > 7, "14b: die Bisonherde rennt los (" + (int) bison.position().subtract(bisonStart).horizontalDistance() + " Blöcke in 90 Ticks)");
                if (sand == null) {
                    fertig = true;
                    return;
                }
                wurmRufen();
                weiter();
            }
            case 2 -> {
                Wurmjagd.Stand s = Wurmjagd.bei(Vec3.atCenterOf(sand));
                if (s.wurm() != null && s.wurm().zustand() == Sandwurm.BRICHT) gesprungen = true;
                // Das Schwein bleibt stehen, wo es ist
                if (schwein.isAlive()) Wurmjagd.hoeren(wueste, schwein.position(), Laerm.Art.SCHRITT, 1, schwein);
                if (schwein.isAlive() && ticks - seit < 1200) return;
                check(gesprungen && !schwein.isAlive(), "14b: der Sandwurm kommt, springt und frisst das Schwein (nach " + (ticks - seit) + " Ticks" + (schwein.isAlive() ? ", Unruhe " + (int) s.unruhe() + ", Wurm " + (s.wurm() == null ? "keiner" : s.wurm().zustand() + " bei " + s.wurm().blockPosition() + ", Ziel " + sand) : "") + ")");
                check(Sand.oben(wueste, sand.getX(), sand.getZ()) < sand.getY() || Sand.oben(wueste, schwein.getX(), schwein.getZ()) < sand.getY(), "14b: er hinterlässt einen Trichter im Sand");
                if (s.wurm() != null) s.wurm().discard();
                fertig = true;
            }
            default -> fertig = true;
        }
    }

    private static void bewohner() {
        int n = SteppenBestand.besiedeln(steppe, lager);
        List<Steppenbewohner> da = steppe.getEntitiesOfClass(Steppenbewohner.class, AABB.ofSize(new Vec3(lager.x(), lager.y(), lager.z()), 80, 40, 80));
        EnumSet<SteppenHandel.Beruf> berufe = EnumSet.noneOf(SteppenHandel.Beruf.class);
        boolean handelt = true;
        for (Steppenbewohner b : da) {
            berufe.add(b.beruf());
            handelt &= b.getOffers().size() >= 5;
        }
        check(n == lager.jurten().size() + 1 && da.size() == n, "14b: das Lager zieht ein (" + da.size() + " Bewohner)");
        check(berufe.size() == 4 && handelt, "14b: alle vier Berufe handeln " + berufe);
        check(SteppenBestand.besiedeln(steppe, lager) == 0, "14b: am selben Tag zieht niemand nach");
    }

    private static void herden() {
        Vec3 w = Vec3.atBottomCenterOf(steppe.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, weide));
        Wildpferd leit = SteppenBestand.herde(steppe, null, ModEntities.WILDPFERD.get(), w, 12);
        check(leit != null && leit.leittier() && Herde.mitglieder(leit).size() == 12, "14b: zwölf Wildpferde mit einem Leittier");
        if (leit != null) {
            leit.tameWithName(FakePlayerFactory.getMinecraft(steppe));
            check(Herde.mitglieder(leit).stream().allMatch(m -> m instanceof Wildpferd p && p.isTamed()), "14b: mit dem Leittier ist die ganze Herde zahm");
            check(leit.isFood(new ItemStack(ModWeite.WINDGRAS.get())), "14b: Pferde mögen Windgras");
        }
        Vec3 b = Vec3.atBottomCenterOf(steppe.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(lager.x() - 46, 0, lager.z() - 46)));
        bison = SteppenBestand.herde(steppe, null, ModEntities.BISON.get(), b, 8);
        if (bison == null) {
            check(false, "14b: Bisons gesetzt");
            return;
        }
        Steppenwolf wolf = ModEntities.STEPPENWOLF.get().create(steppe);
        wolf.moveTo(b.x - 2, b.y, b.z);
        bisonStart = bison.position();
        bison.hurt(steppe.damageSources().mobAttack(wolf), 1);
        long rennen = Herde.mitglieder(bison).stream().filter(m -> ((Herdentier) (PathfinderMob) m).rennzeit() > 100).count();
        check(rennen == 8, "14b: ein Schlag löst die Stampede aus (" + rennen + " von 8 rennen)");
    }

    private static void wurmRufen() {
        Wurmjagd.vergessen();
        Vec3 aufFels = Vec3.atBottomCenterOf(new BlockPos(Multiverse.cellCenter(UniverseType.DOPPELSONNEN_WUESTE, 0), Sand.oben(wueste, Multiverse.cellCenter(UniverseType.DOPPELSONNEN_WUESTE, 0), Multiverse.cellCenter(UniverseType.DOPPELSONNEN_WUESTE, 0)), Multiverse.cellCenter(UniverseType.DOPPELSONNEN_WUESTE, 0)));
        for (int i = 0; i < 30; i++) Wurmjagd.hoeren(wueste, aufFels, Laerm.Art.RENNEN, 1, null);
        check(Wurmjagd.bei(aufFels).unruhe() == 0, "14b: auf Fels hört der Wurm nichts");
        Vec3 p = Vec3.atBottomCenterOf(sand);
        Wurmjagd.hoeren(wueste, p, Laerm.Art.SCHRITT, 1, null);
        double gehen = Wurmjagd.bei(p).unruhe();
        Wurmjagd.vergessen();
        Wurmjagd.hoeren(wueste, p, Laerm.Art.RENNEN, 1, null);
        check(gehen > 0 && Wurmjagd.bei(p).unruhe() > gehen * 2, "14b: Rennen weckt ihn schneller als Gehen");
        schwein = EntityType.PIG.create(wueste);
        schwein.moveTo(p.x, p.y, p.z, 0, 0);
        schwein.setNoAi(true);
        schwein.setPersistenceRequired();
        wueste.addFreshEntity(schwein);
        for (int i = 0; i < 40; i++) Wurmjagd.hoeren(wueste, p, Laerm.Art.RENNEN, 1, schwein);
    }
}
