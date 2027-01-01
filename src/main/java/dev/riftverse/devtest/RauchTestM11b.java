package dev.riftverse.devtest;

import dev.riftverse.Riftverse;
import dev.riftverse.tech.WeltenformerBlockEntity;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.MultiverseData;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.Zucht;
import dev.riftverse.universe.dichte.DichteBefehl;
import dev.riftverse.universe.dichte.Genom;
import dev.riftverse.universe.dichte.GenomBauplaene;
import dev.riftverse.universe.dichte.GenomBereiche;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.dichte.Merkmal;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 11b (Universums-Genom): Merkmale bleiben im Bereich ihres Typs, Mutationen sind selten,
 * feste Stufen aus dem Weltenformer kommen genau an, alle Zufallstypen haben 3D-Gelände, Regionen haben eigene Biome,
 * das Zurücksetzen beim ersten Start vergisst nur Zufalls- und gezüchtete Universen, und ein Universum mit allen
 * Merkmalen auf „sehr stark“ bleibt schnell genug.
 */
final class RauchTestM11b {
    /** Obergrenze für das Füllen eines Chunks mit allen Merkmalen auf „sehr stark“ (CI-Rechner sind langsam). */
    private static final double MAX_MS = 40;

    private static CompletableFuture<Double> messung;
    private static UniverseId maxId;

    private RauchTestM11b() {
    }

    static void aufbauen(MinecraftServer server) {
        // --- Würfeln im Bereich (M11b-01/02/18) ---------------------------------------------------
        int geprueft = 0, mutiert = 0, ausserhalb = 0;
        for (UniverseType t : Zucht.BASIS) {
            for (int i = 0; i < 200; i++) {
                Genom g = Genom.wuerfeln(t, 0x5EED0000L + i * 7919L + t.ordinal(), null);
                geprueft++;
                if (g.mutation() != null) mutiert++;
                else if (!g.imBereich(t)) ausserhalb++;
            }
        }
        check(ausserhalb == 0, "Genom: ohne Mutation liegt jedes Merkmal im Bereich der Tabelle (" + geprueft + " Genome)");
        check(mutiert > 0 && mutiert < geprueft / 20, "Genom: Mutationen sind selten (" + mutiert + " von " + geprueft + ")");
        check(GenomBereiche.fuer(UniverseType.LEERE) != null && GenomBereiche.fuer(UniverseType.SCHROTT) != null,
                "Genom: Bereiche für alle Zufallstypen aus der Tabelle");

        // --- Feste Stufen aus dem Weltenformer (M11b-10/11) ---------------------------------------
        int[] plan = GenomBauplaene.zufaellig();
        plan[Merkmal.BERGHOEHE.ordinal()] = 4;
        plan[Merkmal.WASSER.ordinal()] = 0;
        plan[Merkmal.HOEHLEN.ordinal()] = 2;
        Genom fest = Genom.wuerfeln(UniverseType.HOCHGRAVITATION, 12345L, plan);
        check(fest.w(Merkmal.BERGHOEHE) == 1.0 && fest.w(Merkmal.WASSER) == 0.0 && fest.w(Merkmal.HOEHLEN) == 0.5
                        && fest.mutation() == null,
                "Bauplan: feste Stufen gelten genau, auch außerhalb des Typbereichs (Hochgravitation mit sehr hohen Bergen)");

        ServerLevel over = server.overworld();
        Zucht zucht = new Zucht(UniverseType.KRISTALL, UniverseType.ORGANISCH, 1, true);
        int[] alles = new int[Merkmal.ALLE.length];
        java.util.Arrays.fill(alles, 4);
        maxId = WeltenformerBlockEntity.erschaffen(over, zucht, alles);
        int[] gespeichert = MultiverseData.get(server).bauplan(maxId);
        check(gespeichert != null && java.util.Arrays.equals(gespeichert, alles) && java.util.Arrays.equals(GenomBauplaene.get(maxId), alles),
                "Weltenformer: Bauplan steht in den Speicherdaten und im Zwischenspeicher");
        UniverseProfile mp = UniverseProfile.get(maxId);
        boolean alleVoll = mp.genom != null;
        for (Merkmal m : Merkmal.ALLE) alleVoll &= mp.genom != null && mp.genom.w(m) == 1.0;
        check(alleVoll && mp.gelaende instanceof GenomGelaende, "Gezüchtet: alle Merkmale „sehr stark“ kommen im Universum an");
        UniverseId zweit = WeltenformerBlockEntity.erschaffen(over, zucht);
        check(!zweit.equals(maxId) && Zucht.of(zweit).equals(zucht), "Weltenformer: zweite Zucht bekommt ein eigenes Universum");

        // --- Jeder Zufallstyp hat 3D-Gelände, nur die Leere bleibt bei ihren Kernen (M11b-04) ---------
        StringBuilder ohne = new StringBuilder();
        for (UniverseType t : UniverseType.values()) {
            if (t.einzigartig() || t == UniverseType.GEZUECHTET) continue;
            UniverseProfile p = UniverseProfile.get(new UniverseId(t, 3, -2));
            boolean ok = p.genom != null && (t == UniverseType.LEERE || t == UniverseType.WEISSE_EBENE ? p.gelaende == null : p.gelaende instanceof GenomGelaende);
            if (!ok) ohne.append(' ').append(t.id());
        }
        check(ohne.isEmpty(), "Alle Zufallstypen nutzen das Genom-Gelände" + ohne);
        UniverseProfile dorf = UniverseProfile.get(new UniverseId(UniverseType.MAGISCHES_DORF, 0, 0));
        check(dorf.genom == null && !(dorf.gelaende instanceof GenomGelaende), "Story-Welten bleiben unverändert (M11b-15)");
        UniverseProfile hoch = UniverseProfile.get(new UniverseId(UniverseType.SCHROTT, 1, 1));
        ServerLevel schrott = server.getLevel(UniverseType.SCHROTT.dimension());
        check(schrott != null && schrott.getHeight() == 384, "Zufallstypen bleiben 384 Blöcke hoch (M11b-06)");
        check(hoch.gelaende != null, "Schrottwelt hat Genom-Gelände");

        // --- Regionen mit eigenem Biom (M11b-07) ---------------------------------------------------
        regionsBiome(server);

        // --- Zurücksetzen beim ersten Start (M11b-09) ----------------------------------------------
        MultiverseData probe = MultiverseData.fromTag(new CompoundTag());
        check(probe.genomStand() < MultiverseData.GENOM_STAND, "Alte Speicherdaten ohne Genom-Stand werden erkannt");
        UniverseId zufall = new UniverseId(UniverseType.KRISTALL, 4, 4), einzig = new UniverseId(UniverseType.MAGISCHES_DORF, 0, 0);
        probe.record(zufall).visits = 3;
        probe.record(einzig).visits = 2;
        probe.nextZucht(zucht);
        probe.genomZuruecksetzen();
        check(probe.existing(zufall) == null && probe.existing(einzig) != null && probe.nextZucht(zucht) == 0
                        && probe.genomStand() == MultiverseData.GENOM_STAND,
                "Zurücksetzen: Zufalls- und gezüchtete Universen vergessen, einzigartige bleiben");
        UUID spieler = UUID.randomUUID();
        check(probe.umzugPruefen(spieler) && !probe.umzugPruefen(spieler), "Zurücksetzen: jeder Spieler wird genau einmal geprüft");
        check(MultiverseData.get(server).genomStand() == MultiverseData.GENOM_STAND, "Neue Welt startet mit aktuellem Genom-Stand");
        // probe hat den Zwischenspeicher geleert: den Bauplan des Testuniversums wieder eintragen
        GenomBauplaene.setzen(maxId, alles);
    }

    private static void regionsBiome(MinecraftServer server) {
        ServerLevel u = null;
        UniverseId id = null;
        for (UniverseType t : Zucht.BASIS) {
            for (int i = 0; i < 12 && id == null; i++) {
                UniverseId kandidat = new UniverseId(t, i, 2);
                UniverseProfile p = UniverseProfile.get(kandidat);
                if (p.regionen != null && p.regionen.arten() >= 2) {
                    id = kandidat;
                    u = server.getLevel(t.dimension());
                }
            }
            if (id != null) break;
        }
        check(id != null && u != null, "Es gibt Universen mit mehreren Regionsarten");
        if (id == null || u == null) return;
        BiomeSource src = u.getChunkSource().getGenerator().getBiomeSource();
        var sampler = u.getChunkSource().randomState().sampler();
        Set<Holder<Biome>> gesehen = new HashSet<>();
        int c0 = Multiverse.cellCenter(id.cellX()), c1 = Multiverse.cellCenter(id.cellZ());
        for (int dx = -1600; dx <= 1600; dx += 160) {
            for (int dz = -1600; dz <= 1600; dz += 160) {
                gesehen.add(src.getNoiseBiome(QuartPos.fromBlock(c0 + dx), QuartPos.fromBlock(64), QuartPos.fromBlock(c1 + dz), sampler));
            }
        }
        check(gesehen.size() >= 2, "Regionen: ein Universum mit mehreren Regionsarten hat mehrere Biome (" + gesehen.size() + ")");
    }

    static void messenStarten(MinecraftServer server) {
        ServerLevel u = server.getLevel(UniverseType.GEZUECHTET.dimension());
        if (u == null || maxId == null) return;
        int cx = Multiverse.cellCenter(maxId.cellX()) >> 4, cz = Multiverse.cellCenter(maxId.cellZ()) >> 4;
        messung = DichteBefehl.zeitImHintergrund(u, 32, cx + 6, cz + 6);
    }

    /** Ist die Messung durch (oder gar nicht gestartet)? */
    static boolean fertig() {
        return messung == null || messung.isDone();
    }

    static void ergebnis() {
        Double ms = messung != null && messung.isDone() && !messung.isCompletedExceptionally() ? messung.getNow(null) : null;
        if (ms == null) {
            check(false, "Genom-Leistungsmessung: " + (messung == null ? "nicht gestartet"
                    : messung.isDone() ? "abgebrochen, siehe Log" : "nicht rechtzeitig fertig geworden"));
            return;
        }
        String text = String.format(Locale.ROOT, "%.2f ms/Chunk mit allen Merkmalen auf „sehr stark“", ms);
        Riftverse.LOGGER.info("RIFTVERSE-RAUCHTEST: Leistung Genom {}", text);
        check(ms < MAX_MS, "Leistung Genom: " + text);
    }
}
