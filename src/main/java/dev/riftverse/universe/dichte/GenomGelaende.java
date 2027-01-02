package dev.riftverse.universe.dichte;

import dev.riftverse.registry.ModBlocks;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile.Palette;
import dev.riftverse.universe.UniverseProfile.Terrain;
import dev.riftverse.universe.UniverseType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Das Gelände aller Zufalls- und gezüchteten Universen ab Meilenstein 11b: jede der neun Grundformen als 3D-Dichte,
 * eingestellt durch die 15 Merkmale des {@link Genom Genoms} (Entscheidungen M11b-03 bis M11b-08).
 * <ul>
 *     <li><b>Grundform</b> (Hügelland, Tafelberge, Schluchtenland, Nadelfelsen, Seenplatte, Kraterfeld, Müllberge,
 *     Schwebeinseln, Plattgedrückte Ebene) gibt die Gestalt, die Merkmale stellen ihre Bausteine ein.</li>
 *     <li><b>Regionen:</b> Regionsvielfalt bestimmt, wie viele Regionsarten es gibt (1 bis 6). Jede hat ihre eigene
 *     Palette und ihre eigene Grundform; an den Grenzen gehen die Formen weich ineinander über.</li>
 *     <li><b>Wunder:</b> seltene Riesenformen (Riesenbogen, Riesennadel, schwebender Monolith, Riesenkrater,
 *     Naturbrücke).</li>
 * </ul>
 * Unveränderlich und ohne Zustand, damit mehrere Generator-Threads es gleichzeitig benutzen können.
 */
public final class GenomGelaende implements Gelaende {

    /** Über dieser Höhe wächst kein Gelände, damit 384 Blöcke hohe Welten Luft zum Himmel behalten (M11b-06). */
    private static final int DECKE = 300;
    /** Halbe Breite des Übergangs zwischen zwei Regionsformen. */
    private static final double UEBERGANG = 36;
    /** Radius der Heimatinsel in der Niedriggravitation (dort landen die Rifts). */
    public static final int HEIMATINSEL_R = 150;

    private final UniverseType look;
    private final Genom genom;
    private final long seed;
    private final int mitteX, mitteZ;
    private final Regionskarte regionen;
    private final Terrain[] formen;
    private final Palette[] paletten;
    private final Block[] baender;
    /** Sonderbiom jeder Regionsart (Meilenstein 11c); Art 0 ist immer {@link Unterart#GRUND}. */
    private final Unterart[] unterarten;
    /** Kristallfarbe jeder Regionsart (nur Kristallwelt, sonst null). */
    @Nullable
    private final Kristallfarbe[] farben;
    /** Wasserspiegel, den das Profil gewählt hat (für Ufer), oder Integer.MIN_VALUE. */
    private volatile int wasser = Integer.MIN_VALUE;
    /** Brücken zwischen Schwebeinseln je Rasterzelle (Meilenstein 11c, M11c-11). */
    private final java.util.concurrent.ConcurrentHashMap<Long, Bruecke> bruecken = new java.util.concurrent.ConcurrentHashMap<>();

    // Aus dem Genom abgeleitete Größen
    private final double massstab, amplitude, grund, steil, ueber, grate, schweb, schlucht, wunder, schichten;
    private final double stufe, nadelZelle, wunderRaster;

    private final SimplexNoise n1, n2, nDetail, nGrat, nTafel, nSchlucht, nInsel, nInselHoehe, nZacken, nHalde, nBand;
    private final ImprovedNoise r3Ueber, r3Wand, r3Fenster, r3Rauh;
    // Meilenstein 11c: eigener Zufallsstrom, damit das Gelände von 11b gleich bleibt
    private final SimplexNoise nFeld, nDekoFeld, nRelief, nUfer;
    // Meilenstein 14b: Plätze der Steppe und der Wüste, sonst null
    @Nullable
    private final dev.riftverse.universe.weite.WeitePlan plan;

    /**
     * @param formen   Grundform jeder Regionsart (Art 0 ist die gewürfelte Grundform des Universums)
     * @param paletten Gesteinspalette jeder Regionsart
     */
    public GenomGelaende(UniverseType look, Genom genom, long seed, int cellX, int cellZ, Regionskarte regionen,
                         Terrain[] formen, Palette[] paletten) {
        this.look = look;
        this.genom = genom;
        this.seed = seed;
        this.mitteX = Multiverse.cellCenter(cellX);
        this.mitteZ = Multiverse.cellCenter(cellZ);
        this.regionen = regionen;
        this.formen = formen;
        this.baender = baender(look);

        // Sonderbiome (M11c): die Arten ab 1 bekommen die Sonderbiome des Typs in gewürfelter Reihenfolge
        RandomSource ru = RandomSource.create(UniverseId.mix(seed ^ 0x554E544552L));
        List<Unterart> sonder = new java.util.ArrayList<>(Unterart.fuer(look));
        for (int i = sonder.size() - 1; i > 0; i--) java.util.Collections.swap(sonder, i, ru.nextInt(i + 1));
        this.unterarten = new Unterart[formen.length];
        this.paletten = paletten.clone();
        for (int i = 0; i < formen.length; i++) {
            unterarten[i] = i > 0 && i - 1 < sonder.size() ? sonder.get(i - 1) : Unterart.GRUND;
            if (unterarten[i].palette != null) this.paletten[i] = unterarten[i].palette;
        }
        if (look == UniverseType.KRISTALL) {
            Kristallfarbe[] alle = Kristallfarbe.values();
            int start = ru.nextInt(alle.length);
            this.farben = new Kristallfarbe[formen.length];
            for (int i = 0; i < formen.length; i++) farben[i] = alle[(start + i) % alle.length];
        } else {
            this.farben = null;
        }

        double b = genom.w(Merkmal.BERGHOEHE), w = genom.w(Merkmal.WEITE);
        this.amplitude = 6 + 70 * b + 120 * b * b;
        this.steil = genom.w(Merkmal.SCHROFFHEIT);
        // Hohe Berge brauchen Platz, sonst wird jede Welt zum Nadelwald; Schroffheit erlaubt steilere Hänge
        this.massstab = 70 + w * w * 420 + amplitude * (1.3 - 0.6 * steil);
        this.ueber = genom.w(Merkmal.UEBERHAENGE);
        this.grate = genom.w(Merkmal.GRATE);
        this.schweb = genom.w(Merkmal.SCHWEBENDES);
        this.schlucht = genom.w(Merkmal.SCHLUCHTEN);
        this.wunder = genom.w(Merkmal.WUNDER);
        this.schichten = genom.w(Merkmal.SCHICHTEN);
        this.stufe = 6 + 10 * (1 - steil);
        this.nadelZelle = 24 + 30 * w;
        double kehr = 1 - wunder;
        this.wunderRaster = wunder <= 0 ? 0 : 500 + 3500 * Math.pow(kehr, 2.5);   // sehr stark: eines je 500 × 500 Blöcke

        RandomSource r = RandomSource.create(UniverseId.mix(seed ^ 0x47454C414E44L));
        this.grund = 64 + r.nextInt(10);
        this.n1 = new SimplexNoise(r);
        this.n2 = new SimplexNoise(r);
        this.nDetail = new SimplexNoise(r);
        this.nGrat = new SimplexNoise(r);
        this.nTafel = new SimplexNoise(r);
        this.nSchlucht = new SimplexNoise(r);
        this.nInsel = new SimplexNoise(r);
        this.nInselHoehe = new SimplexNoise(r);
        this.nZacken = new SimplexNoise(r);
        this.nHalde = new SimplexNoise(r);
        this.nBand = new SimplexNoise(r);
        this.r3Ueber = new ImprovedNoise(r);
        this.r3Wand = new ImprovedNoise(r);
        this.r3Fenster = new ImprovedNoise(r);
        this.r3Rauh = new ImprovedNoise(r);
        RandomSource r2 = RandomSource.create(UniverseId.mix(seed ^ 0x3131434445L));
        this.nFeld = new SimplexNoise(r2);
        this.nDekoFeld = new SimplexNoise(r2);
        this.nRelief = new SimplexNoise(r2);
        this.nUfer = new SimplexNoise(r2);
        this.plan = look == UniverseType.STEPPE || look == UniverseType.DOPPELSONNEN_WUESTE
                ? new dev.riftverse.universe.weite.WeitePlan(this, look, seed, mitteX, mitteZ) : null;
    }

    // ------------------------------------------------------------------ Meilenstein 14b: Steppe und Doppelsonnen-Wüste

    /** Lager, Steinkreise, Bäume, Felsen und Gerippe, oder null außerhalb der beiden Welten. */
    @Nullable
    public dev.riftverse.universe.weite.WeitePlan plan() {
        return plan;
    }

    /** Wasserspiegel der Flüsse in der Steppe. */
    public int flussSpiegel() {
        return (int) grund - 4;
    }

    private double flussWert(double x, double z) {
        double wx = x + 70 * n2.getValue(x / 260.0, z / 260.0), wz = z + 70 * n2.getValue(z / 260.0 + 9.3, x / 260.0);
        return nSchlucht.getValue(wx / 950.0, wz / 950.0);
    }

    /** Ungefährer Abstand zur Flussmitte in Blöcken. */
    public double flussAbstand(double x, double z) {
        double v = flussWert(x, z), e = 6;
        double gx = (flussWert(x + e, z) - v) / e, gz = (flussWert(x, z + e) - v) / e;
        return Math.abs(v) / (Math.sqrt(gx * gx + gz * gz) + 0.0004);
    }

    public double flussBreite() {
        return 3.5 + 9 * genom.w(Merkmal.WASSER);
    }

    /** Die Steppe ohne Plätze: lange, flache Wellen und ab und zu ein Fluss in einem breiten Tal (M14-13). */
    public double grasland(double x, double z) {
        double s = flussSpiegel(), lang = 300 + 200 * genom.w(Merkmal.WEITE);
        double h = grund + 5 + amplitude * 0.62 * fbm(n1, x / lang, z / lang, 3) + 0.9 * fbm(nDetail, x / 38.0, z / 38.0, 2);
        h = Math.max(h, s + 2.6 + 0.5 * nDetail.getValue(x / 50.0, z / 50.0));
        double d = flussAbstand(x, z), w = flussBreite();
        if (d < w) return s - 0.6 - 2.6 * (1 - (d / w) * (d / w));
        double k = glatt((d - w) / 75);
        return s + 0.4 + Math.min(1.2, (d - w) * 0.35) + (h - s - 1.6) * k;
    }

    /** Richtung, aus der in der Wüste der Wind weht (Bogenmaß); die Dünenkämme stehen quer dazu. */
    public double wind() {
        return einheit(hash(7, 7, 0x57494E44L), 0) * Math.PI * 2;
    }

    /** Das Dünenmeer ohne Felsen: flache Rücken auf der Windseite, steile Hänge im Windschatten (M14-22). */
    public double duenen(double x, double z) {
        double wi = wind(), c = Math.cos(wi), s = Math.sin(wi), u = x * c + z * s, v = -x * s + z * c;
        double weite = genom.w(Merkmal.WEITE), lang = 46 + 34 * weite;
        double q = (u + 26 * nInsel.getValue(u / 330.0, v / 150.0) + 7 * nTafel.getValue(u / 160.0 + 5.1, v / 48.0)) / lang;
        double i = Math.floor(q), f = q - i;
        double profil = f < 0.72 ? Math.pow(glatt(f / 0.72), 0.9) : 1 - glatt((f - 0.72) / 0.28);
        double hoch = 9 + 17 * genom.w(Merkmal.BERGHOEHE);
        double gross = glatt(0.55 + 0.8 * nHalde.getValue(u / 420.0, v / 300.0));
        double kamm = 0.74 + 0.36 * nZacken.getValue(v / 110.0, i * 3.71);
        // kleine Querdünen auf den großen
        double q2 = (u * 0.86 + v * 0.5 + 5 * nDetail.getValue(u / 60.0, v / 60.0)) / 19, f2 = q2 - Math.floor(q2);
        double klein = f2 < 0.7 ? f2 / 0.7 : (1 - f2) / 0.3;
        return grund + 1 + 9 * fbm(n1, x / 520.0, z / 520.0, 2) + profil * hoch * (0.4 + 0.8 * gross) * kamm + 1.3 * klein;
    }

    /**
     * Gänge des Sandwurms (M14-28): runde Röhren, wo zwei Rauschfelder zugleich fast null sind.
     *
     * @return unter 1 im Gang, bis 1,3 in der glatt geschliffenen Wand, sonst größer
     */
    public double wurmgang(double x, double y, double z) {
        if (y > grund + 26 || y < -40) return 9;
        double a = r3Fenster.noise(x / 96.0, y / 70.0, z / 96.0), b = r3Rauh.noise(x / 96.0 + 41.3, y / 70.0 + 7.7, z / 96.0 - 23.9);
        double weit = 0.058 + 0.03 * genom.w(Merkmal.HOEHLEN);
        return Math.sqrt(a * a + b * b) / weit;
    }

    /** Brechen hier Wurmgänge bis an die Oberfläche durch? */
    public boolean wurmloch(int x, int z) {
        return look == UniverseType.DOPPELSONNEN_WUESTE && Math.hypot(x - mitteX, z - mitteZ) > 60 && nUfer.getValue(x / 150.0, z / 150.0) > 0.42;
    }

    private static final Block[] STREIFEN = {Blocks.RED_TERRACOTTA, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA,
            Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA};

    /** Streifen der Tafelberge: Die Schichten laufen auf gleicher Höhe durch die ganze Wüste, kaum gewellt. */
    private Block streifen(int y, double versatz) {
        int k = (int) Math.floor(y + versatz);
        long h = hash(Math.floorDiv(k, 2), 0, 0x53545249L);
        // dicke Lagen aus Orange und Ziegel, dazwischen dünne helle und dunkle
        long dick = hash(Math.floorDiv(k, 7), 1, 0x53545249L);
        if ((h & 15) < 9) return switch ((int) (dick >>> 4 & 7)) {
            case 0, 1, 2 -> Blocks.ORANGE_TERRACOTTA;
            case 3, 4 -> Blocks.TERRACOTTA;
            case 5 -> Blocks.YELLOW_TERRACOTTA;
            case 6 -> Blocks.WHITE_TERRACOTTA;
            default -> Blocks.RED_TERRACOTTA;
        };
        return STREIFEN[(int) ((h >>> 8) % STREIFEN.length)];
    }

    /** Oberkante des Felsens in dieser Spalte, oder NaN (nur im Dünenmeer). */
    public double felsOben(int x, int z) {
        return plan == null ? Double.NaN : plan.felsOben(x, z);
    }

    /** Vom Profil: der gewählte Wasserspiegel, für Ufer und Glasseen. */
    public void wasserSetzen(int spiegel) {
        this.wasser = spiegel;
    }

    /** Sonderbiom an einer Stelle. */
    public Unterart unterartBei(int x, int z) {
        return unterarten[artBei(x, z)];
    }

    /** Sonderbiom einer Regionsart (für das Biom). */
    public Unterart unterart(int art) {
        return unterarten[art];
    }

    /** Kristallfarbe an einer Stelle (Kristallwelt), sonst Violett. */
    public Kristallfarbe farbeBei(int x, int z) {
        return farben == null ? Kristallfarbe.VIOLETT : farben[artBei(x, z)];
    }

    /**
     * Felder statt gleichmäßiger Streuung (M11c-01): Faktor auf die Pflanzendichte, 0 auf Lichtungen, bis 2 in dichten
     * Feldern, im Mittel etwa 1.
     */
    public float feld(int x, int z) {
        double v = glatt((fbm(nFeld, x / 85.0, z / 85.0, 2) + 0.3) * 1.7);
        return (float) Math.min(2.0, 2.3 * Math.pow(v, 1.5));
    }

    /** Wie {@link #feld}, für die Typ-Deko (eigenes Rauschen, größere Flecken). */
    public float dekoFeld(int x, int z) {
        double v = glatt((fbm(nDekoFeld, x / 130.0, z / 130.0, 2) + 0.3) * 1.6);
        return (float) Math.min(2.2, 2.4 * Math.pow(v, 1.6));
    }

    public Genom genom() {
        return genom;
    }

    public Regionskarte regionen() {
        return regionen;
    }

    /** Regionsart an einer Stelle (0 ist die Hauptart). */
    public int artBei(int x, int z) {
        return regionen.bei(spiegel(x), z).art();
    }

    /**
     * Wie dicht die Pflanzen in der Regionsart an dieser Stelle stehen, als Faktor auf die Vegetation des Genoms: die
     * Hauptart 1, die anderen zwischen 0,4 und 1,6 (M11b-07).
     */
    public float pflanzenFaktor(int x, int z) {
        int art = artBei(x, z);
        if (art == 0) return 1f;
        return (float) (0.4 + 1.2 * einheit(hash(art, 0, 0x50464C5AL), 8));
    }

    /** Grundform der Regionsart an einer Stelle. */
    public Terrain formBei(int x, int z) {
        return formen[regionen.bei(spiegel(x), z).art()];
    }

    // ------------------------------------------------------------------ Rauschen

    private static double fbm(SimplexNoise n, double x, double z, int octaves) {
        double sum = 0, amp = 1, freq = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += n.getValue(x * freq, z * freq) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.0;
        }
        return sum / norm;
    }

    private static double grat(SimplexNoise n, double x, double z, int octaves) {
        double sum = 0, amp = 1, freq = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            double v = 1 - Math.abs(n.getValue(x * freq, z * freq));
            sum += v * v * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.1;
        }
        return sum / norm;
    }

    private static double glatt(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private long hash(long a, long b, long salz) {
        return UniverseId.mix(seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ salz);
    }

    private static double einheit(long h, int verschiebung) {
        return ((h >>> verschiebung) & 0xFFFF) / 65535.0;
    }

    /** Spiegelwelt: das Gelände ist an der Mittelachse des Universums gespiegelt. */
    private int spiegel(int x) {
        return look == UniverseType.SPIEGEL && x > mitteX ? 2 * mitteX - x : x;
    }

    // ------------------------------------------------------------------ Höhe der Grundformen (2D)

    /**
     * Grobe Bodenhöhe ohne 3D-Teile, für den Wasserspiegel und für Wunder, die auf dem Boden stehen.
     * {@link Double#NaN}, wo es keinen Boden gibt (Schwebeinseln).
     */
    public double bodenHoehe(int x, int z) {
        x = spiegel(x);
        Regionskarte.Region reg = regionen.bei(x, z);
        double h = hoeheArt(reg.art(), x, z);
        double w = uebergang(reg);
        if (w > 0.001) {
            double h2 = hoeheArt(reg.nachbar(), x, z);
            if (Double.isNaN(h) || Double.isNaN(h2)) return Double.isNaN(h) ? h2 : h;
            h += (h2 - h) * w;
        }
        return h;
    }

    private static double uebergang(Regionskarte.Region reg) {
        return reg.nachbar() == reg.art() ? 0 : 0.5 * (1 - glatt(reg.abstand() / UEBERGANG));
    }

    /** Grundhöhe: Hügel, mit Schroffheit zu Graten verschärft. */
    private double basisRelief(int x, int z) {
        double f = 1 / massstab;
        double weich = fbm(n1, x * f, z * f, 4);
        double scharf = 2 * grat(nGrat, x * f * 0.9, z * f * 0.9, 3) - 1;
        double n = weich + (scharf - weich) * steil * 0.7;
        return n + 0.08 * fbm(nDetail, x / 26.0, z / 26.0, 2);
    }

    private double hoehe(Terrain form, int x, int z) {
        double f = 1 / massstab;
        double relief = basisRelief(x, z);
        double h;
        switch (form) {
            case TERRACED -> {
                double roh = amplitude * 0.9 * glatt(fbm(nTafel, x * f * 1.1, z * f * 1.1, 3) * 1.6 + 0.35);
                double unten = Math.floor(roh / stufe) * stufe, t = (roh - unten) / stufe;
                h = grund - 4 + unten + stufe * glatt((t - 0.65) * (4 + 6 * steil));
            }
            case CANYON -> h = grund + 14 + amplitude * 0.45 * (relief * 0.5 + 0.5);
            case SPIKES -> h = grund - 2 + amplitude * 0.3 * relief;
            case ARCHIPELAGO -> h = grund - 9 + amplitude * 0.55 * (relief + 0.15);
            case CRATERED -> h = grund + amplitude * 0.35 * relief + krater(x, z);
            case HALDEN -> {
                // Müllberge: runde Kuppen, mit der Berghöhe höher, aber nie steiler als ein Schutthang
                double m = glatt(fbm(nHalde, x * f * 1.2, z * f * 1.2, 3) * 1.3 + 0.2);
                h = grund + amplitude * 0.2 * relief + m * (14 + 50 * genom.w(Merkmal.BERGHOEHE));
            }
            case PLATTGEDRUECKT -> h = grund + Math.round(amplitude * 0.5 * fbm(n1, x * f * 0.6, z * f * 0.6, 3));
            case SCHWEBEINSELN -> h = Double.NaN;
            case GRASLAND -> {
                return plan.ebnen(x, z, grasland(x, z));
            }
            case DUENEN -> {
                double fels = plan.felsOben(x, z), sand = duenen(x, z);
                return fels > sand ? fels : sand;
            }
            default -> h = grund + 2 + amplitude * relief;
        }
        if (!Double.isNaN(h)) {
            // Grate: scharfe Kämme über allen Formen außer der Plattgedrückten Ebene
            if (grate > 0 && form != Terrain.PLATTGEDRUECKT) {
                // lange Kämme, vor allem im Hochland (nicht als Spitzenwald über allem)
                double g = grat(nGrat, x * f * 0.7 + 13.1, z * f * 0.7, 3);
                double hochland = glatt(relief * 0.8 + 0.45);
                h += amplitude * 0.4 * grate * g * g * g * hochland;
            }
            // Wunder, die das Relief ändern (Riesenkrater)
            if (wunderRaster > 0) h += wunderKrater(x, z);
        }
        return h;
    }

    /**
     * Höhe einer Regionsart. Im Prismenfeld der Spiegelwelt (M11c-15, bewusst leicht) wird das Gelände zur Hälfte zu
     * ebenen Facetten geschliffen: jede Zelle eines verzerrten Rasters bekommt die Tangentialebene an ihrem Mittelpunkt.
     */
    private double hoeheArt(int art, int x, int z) {
        double h = hoehe(formen[art], x, z);
        if (unterarten[art] != Unterart.PRISMENFELD || Double.isNaN(h)) return h;
        final double zelle = 14;
        int gx = (int) Math.floor(x / zelle), gz = (int) Math.floor(z / zelle);
        double best = Double.MAX_VALUE, cx = 0, cz = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hs = hash(gx + dx, gz + dz, 0x5052494DL);
                double px = (gx + dx + einheit(hs, 0)) * zelle, pz = (gz + dz + einheit(hs, 16)) * zelle;
                double d = (x - px) * (x - px) + (z - pz) * (z - pz);
                if (d < best) {
                    best = d;
                    cx = px;
                    cz = pz;
                }
            }
        }
        int ix = (int) Math.round(cx), iz = (int) Math.round(cz);
        double h0 = hoehe(formen[art], ix, iz);
        double ebene = h0 + (hoehe(formen[art], ix + 3, iz) - h0) / 3 * (x - ix) + (hoehe(formen[art], ix, iz + 3) - h0) / 3 * (z - iz);
        return h + (ebene - h) * 0.5;
    }

    /** Krater des Kraterfelds; Schluchten & Krater bestimmt, wie viele es gibt. */
    private double krater(int x, int z) {
        final double raster = 40 + 40 * genom.w(Merkmal.WEITE);
        double dichte = 0.15 + 0.5 * schlucht;
        int gx = (int) Math.floor(x / raster), gz = (int) Math.floor(z / raster);
        double h = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hs = hash(gx + dx, gz + dz, 0x4B524154L);
                if (einheit(hs, 0) > dichte) continue;
                double px = (gx + dx + einheit(hs, 16)) * raster, pz = (gz + dz + einheit(hs, 32)) * raster;
                double radius = 6 + einheit(hs, 48) * raster * 0.45;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz)) / radius;
                double tiefe = radius * 0.45;
                if (d < 1) h -= tiefe * (1 - d * d);
                else if (d < 1.5) h += tiefe * 0.35 * (1 - (d - 1) / 0.5);
            }
        }
        return h;
    }

    // ------------------------------------------------------------------ Wunder

    /** Ein Wunder im Wunder-Raster, oder null. */
    private record Wunder(int art, double x, double z, double groesse, double winkel) {
        static final int BOGEN = 0, NADEL = 1, MONOLITH = 2, KRATER = 3, BRUECKE = 4;
    }

    @Nullable
    private Wunder wunderIn(int gx, int gz) {
        long h = hash(gx, gz, 0x57554E44L);
        double x = (gx + 0.2 + 0.6 * einheit(h, 0)) * wunderRaster, z = (gz + 0.2 + 0.6 * einheit(h, 16)) * wunderRaster;
        // nicht über der Ankunft, damit niemand in einem Wunder landet
        double ax = x - mitteX, az = z - mitteZ;
        if (ax * ax + az * az < 120 * 120) return null;
        if (Multiverse.inBorder((int) x, (int) z)) return null;
        int art = (int) ((h >>> 32) % 5);
        if (look == UniverseType.NIEDRIGGRAVITATION && (art == Wunder.KRATER || art == Wunder.NADEL)) art = Wunder.MONOLITH;
        if (look == UniverseType.HOCHGRAVITATION && art != Wunder.KRATER) art = Wunder.KRATER;   // die Schwerkraft duldet keine Türme
        return new Wunder(art, x, z, 0.8 + 0.5 * einheit(h, 40), einheit(h, 48) * Math.PI);
    }

    /** Namen der Wunderarten, für Anzeigen und Tests. */
    public static final String[] WUNDER_NAMEN = {"Riesenbogen", "Riesennadel", "Schwebender Monolith", "Riesenkrater", "Naturbrücke"};

    /** Alle Wunder im Umkreis: je {x, z, Art}. */
    public List<int[]> wunderNahe(int x, int z, int radius) {
        List<int[]> out = new java.util.ArrayList<>();
        if (wunderRaster <= 0) return out;
        int g0x = (int) Math.floor((x - radius) / wunderRaster), g1x = (int) Math.floor((x + radius) / wunderRaster);
        int g0z = (int) Math.floor((z - radius) / wunderRaster), g1z = (int) Math.floor((z + radius) / wunderRaster);
        for (int gx = g0x; gx <= g1x; gx++) {
            for (int gz = g0z; gz <= g1z; gz++) {
                Wunder w = wunderIn(gx, gz);
                if (w != null && Math.abs(w.x() - x) <= radius && Math.abs(w.z() - z) <= radius) out.add(new int[]{(int) w.x(), (int) w.z(), w.art()});
            }
        }
        return out;
    }

    /** Senke eines Riesenkraters (ins Relief eingerechnet). */
    private double wunderKrater(int x, int z) {
        int gx = (int) Math.floor(x / wunderRaster), gz = (int) Math.floor(z / wunderRaster);
        double h = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Wunder wd = wunderIn(gx + dx, gz + dz);
                if (wd == null || wd.art() != Wunder.KRATER) continue;
                double r = 90 * wd.groesse();
                double d = Math.sqrt((x - wd.x()) * (x - wd.x()) + (z - wd.z()) * (z - wd.z())) / r;
                if (d < 1) h -= r * 0.4 * (1 - d * d);
                else if (d < 1.4) h += r * 0.12 * (1 - (d - 1) / 0.4);
            }
        }
        return h;
    }

    /** 3D-Teile der Wunder in dieser Spalte (alles außer dem Krater). */
    private Spalte wunderSpalte(int x, int z) {
        if (wunderRaster <= 0) return null;
        int gx = (int) Math.floor(x / wunderRaster), gz = (int) Math.floor(z / wunderRaster);
        Spalte ergebnis = null;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Wunder wd = wunderIn(gx + dx, gz + dz);
                if (wd == null || wd.art() == Wunder.KRATER) continue;
                double ox = x - wd.x(), oz = z - wd.z();
                if (ox * ox + oz * oz > 150 * 150 * wd.groesse() * wd.groesse()) continue;
                double fuss = bodenHoeheOhneWunder((int) wd.x(), (int) wd.z());
                if (Double.isNaN(fuss)) fuss = grund + 40;
                Spalte s = wunderForm(wd, ox, oz, fuss);
                if (s == null) continue;
                Spalte vorher = ergebnis;
                ergebnis = vorher == null ? s : y -> Math.max(vorher.dichte(y), s.dichte(y));
            }
        }
        return ergebnis;
    }

    private double bodenHoeheOhneWunder(int x, int z) {
        Regionskarte.Region reg = regionen.bei(x, z);
        Terrain form = formen[reg.art()];
        double f = 1 / massstab;
        return switch (form) {
            case SCHWEBEINSELN -> Double.NaN;
            default -> grund + 2 + amplitude * 0.5 * fbm(n1, x * f, z * f, 3);
        };
    }

    @Nullable
    private Spalte wunderForm(Wunder wd, double ox, double oz, double fuss) {
        double g = wd.groesse();
        double ca = Math.cos(wd.winkel()), sa = Math.sin(wd.winkel());
        double u = ox * ca + oz * sa, v = -ox * sa + oz * ca;   // u entlang, v quer
        switch (wd.art()) {
            case Wunder.BOGEN -> {
                double rad = 60 * g, dicke = 11 * g;
                if (Math.abs(v) > dicke + 4 || Math.abs(u) > rad + dicke + 4) return null;
                return y -> {
                    double ry = y - (fuss - 6);
                    if (ry < -14) return -1;
                    double ring = Math.sqrt(u * u + ry * ry) - rad;
                    double rohr = dicke + 2 * r3Rauh.noise(ox / 7.0, y / 7.0, oz / 7.0) - Math.sqrt(ring * ring + v * v * 1.6);
                    return rohr / 2.5;
                };
            }
            case Wunder.NADEL -> {
                double hoch = 150 * g, r0 = 17 * g;
                double a = Math.sqrt(ox * ox + oz * oz);
                if (a > r0 * 1.6 + 4) return null;
                return y -> {
                    double t = (y - fuss + 8) / hoch;
                    if (t < 0 || t > 0.97) return -1;
                    double r = Math.max(3.8, r0 * Math.pow(1 - t, 0.7)) * (1 + 0.15 * r3Wand.noise(ox / 8.0, y / 9.0, oz / 8.0));
                    return Math.min((r - a) / 2.0, (0.97 - t) * hoch / 3.0);
                };
            }
            case Wunder.MONOLITH -> {
                double halb = 40 * g, r0 = 13 * g;
                double a = Math.max(Math.abs(u), Math.abs(v) * 1.6);
                if (a > r0 + 6) return null;
                double mitte = fuss + 95 + 30 * g;
                return y -> {
                    double dy = Math.abs(y - mitte);
                    if (dy > halb + 6) return -1;
                    double spitz = 1 - Math.pow(dy / (halb + 6), 3);
                    return Math.min((r0 * spitz - a) / 2.0, (halb - dy) / 3.0) + 0.2 * r3Rauh.noise(ox / 6.0, y / 6.0, oz / 6.0);
                };
            }
            case Wunder.BRUECKE -> {
                double laenge = 70 * g, dicke = 7 * g, hoehe = 45 * g;
                if (Math.abs(v) > 20 * g || Math.abs(u) > laenge + 20 * g) return null;
                return y -> {
                    double d = -1;
                    // zwei Pfeiler
                    for (int seite = -1; seite <= 1; seite += 2) {
                        double pu = u - seite * laenge, pa = Math.sqrt(pu * pu + v * v);
                        double rp = 11 * g * (1 - 0.3 * Mth.clamp((y - fuss) / hoehe, 0, 1));
                        if (y < fuss + hoehe + dicke && y > fuss - 12) d = Math.max(d, (rp - pa) / 2.0);
                    }
                    // Bogen zwischen den Pfeilern, in der Mitte etwas höher
                    double span = fuss + hoehe + 6 * (1 - (u / laenge) * (u / laenge));
                    double dy = y - span;
                    if (Math.abs(u) < laenge + 4) d = Math.max(d, (dicke - Math.sqrt(dy * dy + v * v * 2.2)) / 2.0);
                    return d + 0.15 * r3Rauh.noise(ox / 6.0, y / 6.0, oz / 6.0);
                };
            }
            default -> {
                return null;
            }
        }
    }

    // ------------------------------------------------------------------ 3D-Dichte

    @Override
    public Spalte spalte(int xEcht, int z) {
        int x = spiegel(xEcht);
        Regionskarte.Region reg = regionen.bei(x, z);
        int artA = reg.art(), artB = reg.nachbar();
        Terrain formA = formen[artA];
        double w = uebergang(reg);
        Terrain formB = w > 0.001 ? formen[artB] : null;

        Spalte a = formDichte(artA, x, z);
        Spalte b = formB != null && (formB != formA || unterarten[artB] != unterarten[artA]) ? formDichte(artB, x, z) : null;
        final double wb = w;
        boolean inselwelt = formA == Terrain.SCHWEBEINSELN || formB == Terrain.SCHWEBEINSELN;
        Spalte inseln = inselwelt ? inselwelt(x, z) : schwebendes(x, z, false);
        Spalte wunderTeil = wunderSpalte(x, z);
        Spalte extra = inselwelt ? inselExtras(x, z) : null;
        Geode[] geoden = look == UniverseType.KRISTALL ? geodenNahe(x, z) : null;
        // Spiegelnaht (M11c-14): eine Kluft genau auf der Spiegelachse, nicht an der Ankunft
        double naht = look == UniverseType.SPIEGEL && Math.abs(z - mitteZ) > NAHT_FREI ? Math.abs(xEcht - mitteX) : Double.MAX_VALUE;

        return y -> {
            if (y > DECKE + 8) return -1;
            double d = a.dichte(y);
            if (b != null) d += (b.dichte(y) - d) * wb;
            if (inseln != null) d = Math.max(d, inseln.dichte(y));
            if (wunderTeil != null) d = Math.max(d, wunderTeil.dichte(y));
            if (extra != null) d = Math.max(d, extra.dichte(y));
            if (geoden != null) for (Geode g : geoden) d = g.dichte(x, y, z, d);
            if (naht < 10 && y > grund - 28) {
                double breite = 1.5 + 6 * glatt((y - (grund - 28)) / 40.0);
                if (naht < breite) d = Math.min(d, -(breite - naht) / 1.5 - 0.2);
            }
            if (y > DECKE) d = Math.min(d, (DECKE - y) / 2.0);
            return d;
        };
    }

    /** Halbe Länge des Stücks der Spiegelachse an der Ankunft, das keine Kluft bekommt. */
    public static final int NAHT_FREI = 70;

    /** Dichte einer Grundform in der Spalte: Höhe, Steilheit, Überhänge, Nadeln, Schluchten, Fenster. */
    private Spalte formDichte(int art, int x, int z) {
        Terrain form = formen[art];
        if (form == Terrain.SCHWEBEINSELN) return y -> -1;   // nur Inseln, darunter das Nichts
        double h = hoeheArt(art, x, z);
        double gefaelle = form == Terrain.PLATTGEDRUECKT ? 1.0 : 10 - 7 * steil;
        // Schleimgrotten (M11c-22): überall Überhänge und Felsfenster, unter denen der Schleim hängt
        double uebLokal = unterarten[art] == Unterart.SCHLEIMGROTTEN ? Math.max(ueber, 0.8) : ueber;
        boolean weich = form == Terrain.GRASLAND || form == Terrain.DUENEN;
        if (weich) return y -> (h - y) / 8;
        double ueberhang = form == Terrain.PLATTGEDRUECKT ? 0 : uebLokal * 1.25;
        boolean fenster = uebLokal > 0.4 && form != Terrain.PLATTGEDRUECKT;
        double fensterBreite = 0.02 + 0.07 * (uebLokal - 0.4) / 0.6;

        // Schluchtennetz: in Schluchtenland immer, sonst je nach Schluchten & Krater
        double sk = form == Terrain.CANYON ? Math.max(0.55, schlucht) : form == Terrain.CRATERED || form == Terrain.PLATTGEDRUECKT ? 0 : schlucht * 0.8;
        double sohle = h - 12 - 40 * sk;

        // Nadelfelsen: in Nadelfelsen viele, sonst je nach Grate & Nadeln
        double nd = form == Terrain.SPIKES ? Math.max(0.6, grate) : form == Terrain.PLATTGEDRUECKT ? 0 : grate * grate * 0.35;
        Spalte nadeln = nd > 0.05 ? nadeln(x, z, h, nd, form == Terrain.SPIKES ? nadelZelle * 0.7 : nadelZelle) : null;

        return y -> {
            double d = (h - y) / gefaelle;
            double band = Math.abs(y - h);
            if (ueberhang > 0 && band < 34) d += (1 - band / 34.0) * ueberhang * r3Ueber.noise(x / 26.0, y / 15.0, z / 26.0);
            if (form == Terrain.TERRACED && y > h - 40 && y < h + 6) d += 0.35 * (0.5 + steil) * r3Wand.noise(x / 60.0, y / 2.6, z / 60.0);
            if (sk > 0.05 && y > sohle && y < h + 6) {
                double wx = x + 14 * r3Wand.noise(x / 70.0, y / 26.0, z / 70.0);
                double wz = z + 14 * r3Wand.noise(z / 70.0 + 31.7, y / 26.0, x / 70.0);
                double fs = 1 / (massstab * 1.6);
                double n = Math.min(Math.abs(nSchlucht.getValue(wx * fs, wz * fs)), 1.4 * Math.abs(nSchlucht.getValue(wz * fs * 1.6 + 17.3, wx * fs * 1.6)));
                double breite = (0.03 + 0.11 * sk) * (0.7 + 0.5 * (y - sohle) / Math.max(1, h - sohle));
                double luft = (breite - n) * 60;
                if (luft > 0) d = Math.min(d, -luft);
            }
            if (fenster && y > h - 50 && y < h - 3) {
                double n = Math.abs(r3Fenster.noise(x / 44.0, y / 30.0, z / 44.0));
                double loch = (fensterBreite - n) * 30;
                if (loch > 0) d = Math.min(d, -loch);
            }
            if (nadeln != null) d = Math.max(d, nadeln.dichte(y));
            return d;
        };
    }

    /** Nadelfelsen im Raster: die Türme der Nachbarzellen zählen mit, damit geneigte Spitzen nicht abbrechen. */
    @Nullable
    private Spalte nadeln(int x, int z, double h, double nd, double zelle) {
        int gx = (int) Math.floor(x / zelle), gz = (int) Math.floor(z / zelle);
        double[] tx = new double[9], tz = new double[9], tr = new double[9], th = new double[9], nx = new double[9], nz = new double[9], te = new double[9];
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hs = hash(gx + dx, gz + dz, 0x4E4144454CL);
                if (einheit(hs, 0) > nd * 0.85) continue;
                tx[n] = (gx + dx + 0.2 + 0.6 * einheit(hs, 16)) * zelle;
                tz[n] = (gz + dz + 0.2 + 0.6 * einheit(hs, 32)) * zelle;
                tr[n] = 5 + 6 * einheit(hs, 48);
                long h2 = UniverseId.mix(hs);
                th[n] = 20 + (30 + 90 * nd) * (0.55 + 0.45 * genom.w(Merkmal.BERGHOEHE)) * (0.35 + 0.65 * einheit(h2, 0));
                nx[n] = 0.25 * (einheit(h2, 16) * 2 - 1);
                nz[n] = 0.25 * (einheit(h2, 32) * 2 - 1);
                te[n] = 1 - Math.pow(Math.min(1, 3.8 / tr[n]), 1 / 0.55);
                double weit = tr[n] * 1.6 + Math.hypot(nx[n], nz[n]) * th[n] + 4;
                if (Math.hypot(x - tx[n], z - tz[n]) < weit) n++;
            }
        }
        if (n == 0) return null;
        final int anzahl = n;
        return y -> {
            double d = -1;
            for (int i = 0; i < anzahl; i++) {
                double t = (y - h) / th[i];
                if (t <= -0.3 || t >= te[i]) continue;
                double s = Math.max(0, t);
                double qx = x - (tx[i] + nx[i] * s * s * th[i]), qz = z - (tz[i] + nz[i] * s * s * th[i]);
                double abstand = Math.sqrt(qx * qx + qz * qz);
                double rKern = tr[i] * (t < 0 ? 1.5 - t : Math.pow(1 - t, 0.55));
                double r = rKern + 0.3 * rKern * r3Wand.noise(x / 9.0, y / 7.0, z / 9.0);
                d = Math.max(d, Math.min((r - abstand) / 2.0, (te[i] - t) * th[i] / 3.0));
            }
            return d;
        };
    }

    /**
     * Schwebende Inseln: Schwebendes bestimmt, wie viel vom Himmel Insel ist; ab „stark“ eine zweite Etage. In der
     * Niedriggravitation (Grundform Schwebeinseln) sind die Inseln das ganze Land, mit einer Heimatinsel in der Mitte.
     */
    @Nullable
    private Spalte schwebendes(int x, int z, boolean inselwelt) {
        double menge = inselwelt ? Math.max(0.55, schweb) : schweb;
        double heim = 0;
        if (inselwelt) {
            double hx = x - mitteX, hz = z - mitteZ;
            heim = Math.max(0, 1 - Math.sqrt(hx * hx + hz * hz) / HEIMATINSEL_R);
        }
        if (menge <= 0.02 && heim <= 0) return null;
        double fi = 1 / (massstab * 1.1 + 60);
        double[] oben = new double[2], unten = new double[2];
        int etagen = 0;
        for (int e = 0; e < (menge > 0.62 ? 2 : 1); e++) {
            double m = fbm(nInsel, x * fi + e * 41.7, z * fi, 3);
            if (e == 0) m = Math.max(m, heim * 1.4 - 0.3);
            double schwelle = 0.62 - 0.55 * menge;
            if (m <= schwelle) continue;
            double k = Math.min(1, (m - schwelle) / 0.5);
            double rand = glatt(k * 6);
            double mitte;
            if (inselwelt) {
                mitte = 100 + 18 * fbm(nInselHoehe, x / 400.0, z / 400.0, 2) * (1 - heim) + e * 55;
            } else {
                mitte = Math.min(DECKE - 40, Math.max(150, grund + amplitude * 0.85 + 55)) + 25 * fbm(nInselHoehe, x / 500.0, z / 500.0, 2) + e * 50;
            }
            double zk = grat(nZacken, x / 11.0, z / 11.0, 2);
            oben[etagen] = mitte + rand * (4 + k * (10 + 10 * genom.w(Merkmal.BERGHOEHE)) + 3 * fbm(nDetail, x / 24.0, z / 24.0, 2));
            unten[etagen] = mitte - rand * (3 + Math.pow(k, 1.4) * (20 + 30 * genom.w(Merkmal.BERGHOEHE)) * (0.55 + 0.6 * zk));
            etagen++;
        }
        if (etagen == 0) return null;
        final int n = etagen;
        return y -> {
            double d = -1;
            for (int i = 0; i < n; i++) {
                if (y < unten[i] - 9 || y > oben[i] + 9) continue;
                double v = Math.min(oben[i] - y, y - unten[i]) / 5.0 + 0.3 * Math.max(-0.15, r3Rauh.noise(x / 14.0, y / 12.0, z / 14.0));
                d = Math.max(d, v);
            }
            return d;
        };
    }


    // ------------------------------------------------------------------ Schwebeinseln (Meilenstein 11c)

    /** Die Inseletagen einer Spalte: Ober- und Unterkante, Mittelhöhe und wie tief innen die Spalte liegt. */
    private record Etagen(int n, double[] oben, double[] unten, double[] mitte, double[] k) {
    }

    /** Untere Etage: Kontinente, mittlere Etage: Inseln, obere Etage: kleine Inseln (M11c-07). */
    private static final double[] ETAGE_SKALA = {0.5, 1.0, 2.1}, ETAGE_Y = {95, 160, 222}, ETAGE_DICKE = {1.0, 0.65, 0.4},
            ETAGE_SCHWELLE = {0.70, 0.62, 0.68};

    private Etagen etagen(int x, int z) {
        double hx = x - mitteX, hz = z - mitteZ;
        double heim = Math.max(0, 1 - Math.sqrt(hx * hx + hz * hz) / HEIMATINSEL_R);
        double menge = Math.max(0.55, schweb), b = genom.w(Merkmal.BERGHOEHE);
        Unterart ua = unterarten[regionen.bei(x, z).art()];
        double fi = 1 / (massstab * 1.1 + 60);
        double[] oben = new double[3], unten = new double[3], mitte = new double[3], kk = new double[3];
        int n = 0;
        for (int e = 0; e < 3; e++) {
            if (e == 2 && menge < 0.6) continue;   // die oberste Etage erst ab etwas mehr Schwebendem
            double s = ETAGE_SKALA[e];
            double m = fbm(nInsel, x * fi * s + e * 41.7, z * fi * s - e * 13.3, 3);
            if (e == 0) m = Math.max(m, heim * 1.4 - 0.3);
            double schwelle = ETAGE_SCHWELLE[e] - 0.55 * menge;
            if (m <= schwelle) continue;
            double k = Math.min(1, (m - schwelle) / 0.5);
            double rand = glatt(k * 6), dicke = ETAGE_DICKE[e];
            double mi = ETAGE_Y[e] + 18 * fbm(nInselHoehe, x / 400.0 + e * 7.1, z / 400.0, 2) * (e == 0 ? 1 - heim : 1);
            double zk = grat(nZacken, x / 11.0, z / 11.0, 2);
            // Hügel, Gipfel und Mulden auf großen Inseln (M11c-09), nicht am Rand
            double relief = glatt(k * 1.6 - 0.4) * (4 + 30 * b) * dicke * fbm(nRelief, x / 55.0 + e * 3.3, z / 55.0, 3);
            double o = mi + rand * (4 + k * (10 + 10 * b) * dicke + 3 * fbm(nDetail, x / 24.0, z / 24.0, 2)) + Math.max(-6, relief) * (1 - heim);
            if (ua == Unterart.SEEINSEL) o -= 9 * glatt((k - 0.45) / 0.3);   // Teich in der Inselmitte
            double u = mi - rand * (3 + Math.pow(k, 1.4) * (20 + 30 * b) * dicke * (0.55 + 0.6 * zk));
            if (ua == Unterart.FELSINSEL || ua == Unterart.KRISTALLINSEL) u -= zapfen(x, z, e) * rand;
            oben[n] = o;
            unten[n] = u;
            mitte[n] = mi;
            kk[n] = k;
            n++;
        }
        return new Etagen(n, oben, unten, mitte, kk);
    }

    /** Felszapfen unter Fels- und Kristallinseln (M11c-10): Länge an dieser Stelle. */
    private double zapfen(int x, int z, int etage) {
        final double zelle = 11;
        int gx = (int) Math.floor(x / zelle), gz = (int) Math.floor(z / zelle);
        double tief = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hs = hash(gx + dx, gz + dz, 0x5A41504FL + etage);
                if (einheit(hs, 0) > 0.55) continue;
                double px = (gx + dx + einheit(hs, 16)) * zelle, pz = (gz + dz + einheit(hs, 32)) * zelle;
                double r = 3.5 + 3 * einheit(hs, 48);
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d >= r) continue;
                double laenge = 8 + 26 * einheit(UniverseId.mix(hs), 0);
                tief = Math.max(tief, laenge * Math.pow(1 - d / r, 1.3));
            }
        }
        return tief;
    }

    /** Die Inselwelt der Niedriggravitation: drei Etagen, Zapfen, Teiche. */
    private Spalte inselwelt(int x, int z) {
        Etagen et = etagen(x, z);
        if (et.n() == 0) return null;
        return y -> {
            double d = -1;
            for (int i = 0; i < et.n(); i++) {
                if (y < et.unten()[i] - 9 || y > et.oben()[i] + 9) continue;
                double v = Math.min(et.oben()[i] - y, y - et.unten()[i]) / 5.0 + 0.3 * Math.max(-0.15, r3Rauh.noise(x / 14.0, y / 12.0, z / 14.0));
                d = Math.max(d, v);
            }
            return d;
        };
    }

    /**
     * Höhe des Teichs auf einer Seeinsel, wenn die oberste feste Stelle {@code top} in der Inselmitte liegt, sonst
     * Integer.MIN_VALUE.
     */
    public int teichSpiegel(int x, int z, int top) {
        if (unterartBei(x, z) != Unterart.SEEINSEL) return Integer.MIN_VALUE;
        Etagen et = etagen(x, z);
        for (int i = 0; i < et.n(); i++) {
            if (Math.abs(et.oben()[i] - top) > 4 || et.k()[i] < 0.5) continue;
            int spiegel = (int) Math.floor(et.mitte()[i] + 6);
            return top < spiegel ? spiegel : Integer.MIN_VALUE;
        }
        return Integer.MIN_VALUE;
    }

    /** Brücke aus Fels zwischen zwei Inseln: Endpunkte, Höhen, Bogenhöhe, Dicke. */
    private record Bruecke(double ax, double az, double ay, double bx, double bz, double by, double bogen, double r) {
        static final Bruecke KEINE = new Bruecke(0, 0, 0, 0, 0, 0, 0, 0);
    }

    private static final double BRUECKEN_ZELLE = 240;

    private Bruecke brueckeIn(int gx, int gz) {
        long key = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
        Bruecke b = bruecken.get(key);
        if (b != null) return b;
        if (bruecken.size() > 4096) bruecken.clear();
        b = Bruecke.KEINE;
        long hs = hash(gx, gz, 0x42525543L);
        // „manchmal“ (M11c-11): mit den Überhängen & Bögen etwas öfter
        if (einheit(hs, 0) < 0.22 + 0.2 * ueber) {
            double ax = (gx + 0.2 + 0.6 * einheit(hs, 16)) * BRUECKEN_ZELLE, az = (gz + 0.2 + 0.6 * einheit(hs, 32)) * BRUECKEN_ZELLE;
            double winkel = einheit(hs, 48) * Math.PI * 2, laenge = 50 + 70 * einheit(UniverseId.mix(hs), 0);
            double bx = ax + Math.cos(winkel) * laenge, bz = az + Math.sin(winkel) * laenge;
            double ya = inselOben((int) ax, (int) az), yb = inselOben((int) bx, (int) bz);
            if (!Double.isNaN(ya) && !Double.isNaN(yb) && Math.abs(ya - yb) < 45) {
                b = new Bruecke(ax, az, ya - 4, bx, bz, yb - 4, 6 + 14 * einheit(UniverseId.mix(hs), 16), 3.2 + 1.2 * einheit(UniverseId.mix(hs), 32));
            }
        }
        bruecken.put(key, b);
        return b;
    }

    /** Für Tests: Anzahl der Brücken in den Rasterzellen um eine Stelle. */
    public int brueckenNahe(int x, int z, int zellen) {
        int gx = (int) Math.floor(x / BRUECKEN_ZELLE), gz = (int) Math.floor(z / BRUECKEN_ZELLE), n = 0;
        for (int dx = -zellen; dx <= zellen; dx++) for (int dz = -zellen; dz <= zellen; dz++) if (brueckeIn(gx + dx, gz + dz) != Bruecke.KEINE) n++;
        return n;
    }

    /** Für Tests: Zahl der Inseletagen über dieser Stelle. */
    public int etagenZahl(int x, int z) {
        return etagen(x, z).n();
    }

    /** Oberkante der höchsten Inseletage, die tief genug innen liegt, oder NaN. */
    private double inselOben(int x, int z) {
        Etagen et = etagen(x, z);
        double best = Double.NaN;
        for (int i = 0; i < et.n(); i++) if (et.k()[i] > 0.35 && (Double.isNaN(best) || et.oben()[i] > best)) best = et.oben()[i];
        return best;
    }

    /** Brücken und Brockenschwärme in der Spalte (M11c-07, M11c-11). */
    @Nullable
    private Spalte inselExtras(int x, int z) {
        java.util.List<double[]> boegen = new java.util.ArrayList<>(2);
        int gx = (int) Math.floor(x / BRUECKEN_ZELLE), gz = (int) Math.floor(z / BRUECKEN_ZELLE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Bruecke b = brueckeIn(gx + dx, gz + dz);
                if (b == Bruecke.KEINE) continue;
                double vx = b.bx() - b.ax(), vz = b.bz() - b.az(), l2 = vx * vx + vz * vz;
                double t = Mth.clamp(((x - b.ax()) * vx + (z - b.az()) * vz) / l2, 0, 1);
                double qx = x - (b.ax() + vx * t), qz = z - (b.az() + vz * t), q = Math.sqrt(qx * qx + qz * qz);
                double r = b.r() * (1 + 0.5 * (1 - 4 * t * (1 - t)));
                if (q > r + 2) continue;
                double mitteY = b.ay() + (b.by() - b.ay()) * t + b.bogen() * 4 * t * (1 - t);
                boegen.add(new double[]{q, mitteY, r});
            }
        }
        // Brockenschwärme zwischen den Inseln
        final double zelle = 30;
        double menge = Math.max(0.55, schweb);
        int cx = (int) Math.floor(x / zelle), cz = (int) Math.floor(z / zelle);
        java.util.List<double[]> brocken = new java.util.ArrayList<>(2);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hs = hash(cx + dx, cz + dz, 0x42524F43L);
                // in Schwärmen: ein grobes Rauschen sagt, wo welche fliegen
                double schwarm = fbm(nRelief, (cx + dx) * zelle / 300.0 + 51.3, (cz + dz) * zelle / 300.0, 2);
                if (einheit(hs, 0) > (menge - 0.35) * 1.2 * glatt(schwarm * 2 + 0.6)) continue;
                double px = (cx + dx + einheit(hs, 16)) * zelle, pz = (cz + dz + einheit(hs, 32)) * zelle;
                double py = 85 + 165 * einheit(hs, 48), r = 3.5 + 3.5 * einheit(UniverseId.mix(hs), 0);
                double ddx = x - px, ddz = z - pz;
                if (ddx * ddx + ddz * ddz < (r + 2) * (r + 2)) brocken.add(new double[]{ddx * ddx + ddz * ddz, py, r});
            }
        }
        if (boegen.isEmpty() && brocken.isEmpty()) return null;
        return y -> {
            double d = -1;
            for (double[] bg : boegen) {
                double dy = y - bg[1];
                d = Math.max(d, (bg[2] - Math.sqrt(bg[0] * bg[0] + dy * dy)) / 1.5);
            }
            for (double[] br : brocken) {
                double dy = y - br[1];
                d = Math.max(d, (br[2] - Math.sqrt(br[0] + dy * dy * 1.4)) / 1.5 + 0.15 * r3Rauh.noise(x / 5.0, y / 5.0, z / 5.0));
            }
            return d;
        };
    }

    // ------------------------------------------------------------------ Geoden (Meilenstein 11c, M11c-03)

    /** Eine aufgebrochene Riesengeode: Mitte, Radius, Richtung der offenen Seite, Kristallfarbe. */
    public record Geode(double cx, double cy, double cz, double r, double nx, double ny, double nz, Kristallfarbe farbe) {
        /** Wie weit ein Punkt innen liegt (0 Mitte, 1 Rand), oder &gt; 1 außerhalb. */
        double anteil(double x, double y, double z) {
            double dx = x - cx, dy = y - cy, dz = z - cz;
            return Math.sqrt(dx * dx + dy * dy + dz * dz) / r;
        }

        /** Liegt der Punkt auf der aufgebrochenen Seite? */
        boolean offen(double x, double y, double z) {
            double dx = x - cx, dy = y - cy, dz = z - cz, l = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
            return (dx * nx + dy * ny + dz * nz) / l > 0.42;
        }

        /** Hohl innen, Schale außen, offene Seite weg. */
        double dichte(double x, double y, double z, double d) {
            double a = anteil(x, y, z);
            if (a > 1.15) return d;
            if (a < 1 && offen(x, y, z)) return Math.min(d, (a - 1) * r / 1.5);
            double innen = 1 - 4.2 / r;
            if (a < innen) return Math.min(d, (a - innen) * r / 1.5);
            return Math.max(d, (1 - a) * r / 1.5);
        }

        /** Schicht der Geode an einem festen Punkt: 0 innen (Kristall), 1 Mitte (Calcit), 2 außen (Basalt), -1 keine. */
        public int schicht(double x, double y, double z) {
            double a = anteil(x, y, z);
            if (a > 1.05 || offen(x, y, z)) return -1;
            double tief = (1 - a) * r;   // Blöcke von der Außenseite
            return tief < 1.3 ? 2 : tief < 2.6 ? 1 : 0;
        }

        public boolean innen(double x, double y, double z) {
            return anteil(x, y, z) < 1 - 4.2 / r && !offen(x, y, z);
        }
    }

    private static final Geode[] KEINE_GEODEN = new Geode[0];
    private static final Geode KEINE_GEODE = new Geode(0, 0, 0, 0, 0, 0, 0, Kristallfarbe.VIOLETT);
    private final java.util.concurrent.ConcurrentHashMap<Long, Geode> geoden = new java.util.concurrent.ConcurrentHashMap<>();

    /** Geoden, deren Kugel die Spalte berührt. */
    public Geode[] geodenNahe(int x, int z) {
        if (look != UniverseType.KRISTALL) return KEINE_GEODEN;
        double zelle = 260 - 150 * ueber;
        int gx = (int) Math.floor(x / zelle), gz = (int) Math.floor(z / zelle);
        Geode[] out = null;
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hs = hash(gx + dx, gz + dz, 0x47454F44L);
                if (einheit(hs, 0) > 0.75) continue;
                double cx = (gx + dx + 0.15 + 0.7 * einheit(hs, 16)) * zelle, cz = (gz + dz + 0.15 + 0.7 * einheit(hs, 32)) * zelle;
                double r = 11 + 9 * einheit(hs, 48);
                if (Math.abs(x - cx) > r + 2 || Math.abs(z - cz) > r + 2) continue;
                Geode g = geodeIn(gx + dx, gz + dz, hs, cx, cz, r);
                if (g == KEINE_GEODE) continue;
                if (out == null) out = new Geode[9];
                out[n++] = g;
            }
        }
        return out == null ? KEINE_GEODEN : java.util.Arrays.copyOf(out, n);
    }

    /** Die Geode einer Rasterzelle, einmal berechnet (die Bodenhöhe ist teuer). */
    private Geode geodeIn(int gx, int gz, long hs, double cx, double cz, double r) {
        long key = ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
        Geode g = geoden.get(key);
        if (g != null) return g;
        if (geoden.size() > 4096) geoden.clear();
        g = KEINE_GEODE;
        double ax = cx - mitteX, az = cz - mitteZ;
        double boden = ax * ax + az * az < 90 * 90 ? Double.NaN : bodenHoehe((int) cx, (int) cz);   // nicht an der Ankunft
        if (!Double.isNaN(boden)) {
            double w = einheit(UniverseId.mix(hs), 0) * Math.PI * 2;
            double ny = 0.35, nh = Math.sqrt(1 - ny * ny);
            g = new Geode(cx, boden - r * 0.25, cz, r, Math.cos(w) * nh, ny, Math.sin(w) * nh, farbeBei((int) cx, (int) cz));
        }
        geoden.put(key, g);
        return g;
    }

    // ------------------------------------------------------------------ Blöcke

    /** Farbige Bänder für Gesteinsschichten, passend zum Typ. */
    private static Block[] baender(UniverseType look) {
        return switch (look) {
            case SCHROTT -> new Block[]{Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.TUFF};
            // M11c-04: dazu Kristalladern aus Amethyst und leuchtendem Froschlicht
            case KRISTALL -> new Block[]{Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.TUFF, Blocks.DRIPSTONE_BLOCK, Blocks.LIGHT_BLUE_TERRACOTTA,
                    Blocks.AMETHYST_BLOCK, Blocks.AMETHYST_BLOCK};
            case TOXISCH -> new Block[]{Blocks.GREEN_TERRACOTTA, Blocks.LIME_TERRACOTTA, Blocks.PACKED_MUD, Blocks.MUD};
            case NIEDRIGGRAVITATION -> new Block[]{Blocks.CALCITE, Blocks.ANDESITE, Blocks.DIORITE, Blocks.WHITE_TERRACOTTA};
            case ZEITDILATATION -> new Block[]{Blocks.YELLOW_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.PURPLE_TERRACOTTA, Blocks.SANDSTONE};
            case ORGANISCH -> new Block[]{Blocks.RED_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.NETHER_WART_BLOCK};
            case HOCHGRAVITATION -> new Block[]{Blocks.BLACKSTONE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.BASALT};
            case SPIEGEL -> new Block[]{Blocks.CALCITE, Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.DIORITE};
            default -> new Block[]{Blocks.TERRACOTTA, Blocks.TUFF};
        };
    }

    /** Spiegelwelt: die dunkle Hälfte jenseits der Achse (M11c-13). */
    private static Block dunkel(Block b) {
        if (b == Blocks.QUARTZ_BLOCK) return Blocks.POLISHED_BLACKSTONE;
        if (b == Blocks.CALCITE) return Blocks.BLACKSTONE;
        if (b == Blocks.SMOOTH_STONE) return Blocks.POLISHED_DEEPSLATE;
        if (b == Blocks.STONE) return Blocks.DEEPSLATE;
        if (b == Blocks.DIORITE) return Blocks.POLISHED_BASALT;
        if (b == Blocks.SAND) return Blocks.BLACK_CONCRETE_POWDER;
        if (b == Blocks.GRAVEL) return Blocks.COBBLED_DEEPSLATE;
        if (b == Blocks.SNOW_BLOCK) return Blocks.BLACK_CONCRETE;
        if (b == Blocks.PACKED_ICE) return Blocks.OBSIDIAN;
        if (b == Blocks.ICE) return Blocks.TINTED_GLASS;
        if (b == Blocks.GRASS_BLOCK) return Blocks.MYCELIUM;
        if (b == Blocks.WHITE_TERRACOTTA) return Blocks.BLACK_TERRACOTTA;
        if (b == Blocks.LIGHT_GRAY_TERRACOTTA) return Blocks.GRAY_TERRACOTTA;
        return b;
    }

    /** Liegt diese Stelle auf der dunklen Seite der Spiegelwelt? */
    public boolean dunkleSeite(int xEcht) {
        return look == UniverseType.SPIEGEL && xEcht > mitteX;
    }

    @Override
    public Bloecke bloecke(int xEcht, int z) {
        int x = spiegel(xEcht);
        Regionskarte.Region reg = regionen.bei(x, z);
        int art = reg.gestreut(x, z, regionen.seed());
        Palette pal = paletten[art];
        boolean dunkel = dunkleSeite(xEcht);
        BlockState oben = (dunkel ? dunkel(pal.surface()) : pal.surface()).defaultBlockState();
        BlockState unter = (dunkel ? dunkel(pal.under()) : pal.under()).defaultBlockState();
        Block stein = dunkel ? dunkel(pal.stone()) : pal.stone();
        Block seegrund = dunkel ? dunkel(pal.seabed()) : pal.seabed();
        Unterart ua = unterarten[reg.art()];
        Geode[] geoden = look == UniverseType.KRISTALL ? geodenNahe(x, z) : null;
        Kristallfarbe farbe = farben == null ? null : farben[art];
        int ws = wasser;
        // Ufer (M11c-06, M11c-19): Kristallkrusten bzw. Moos und Schlamm um den Wasserspiegel
        double uferRausch = (look == UniverseType.KRISTALL || look == UniverseType.TOXISCH) && ws != Integer.MIN_VALUE
                ? nUfer.getValue(x / 9.0, z / 9.0) : 0;
        BlockState glasSee = ua == Unterart.GLASSEEN
                ? (nUfer.getValue(x / 13.0, z / 13.0) > 0.25 ? Blocks.PACKED_ICE : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState() : null;
        boolean inselwelt = formen[reg.art()] == Terrain.SCHWEBEINSELN;
        BlockState schweb = ModBlocks.SCHWEBSTEIN.get().defaultBlockState();
        // Schrottwelt: die Müllberge tragen eine Kruste aus Schrott und Geröll
        double halde = look == UniverseType.SCHROTT && formen[reg.art()] == Terrain.HALDEN
                ? fbm(nHalde, x / (massstab / 1.2), z / (massstab / 1.2), 3) * 1.3 + 0.2 : -1;
        BlockState schrott = ModBlocks.SCHROTT_HAUFEN.get().defaultBlockState(), kies = Blocks.GRAVEL.defaultBlockState();
        double bandVersatz = 6 * nBand.getValue(x / 90.0, z / 90.0);
        double bandDicke = 3 + 3 * (1 - schichten);
        if (look == UniverseType.DOPPELSONNEN_WUESTE) return wuestenBloecke(x, z, reg, pal);
        return new Bloecke() {
            @Override
            public BlockState oberflaeche(int y) {
                if (halde > 0.15) return (hash(xEcht, z, y) & 0xFF) < 90 ? schrott : kies;
                if (ws != Integer.MIN_VALUE && y >= ws && y <= ws + 2) {
                    if (look == UniverseType.KRISTALL && uferRausch > -0.35) {
                        return (uferRausch > 0.45 && farbe != null ? farbe.koerper : Blocks.CALCITE).defaultBlockState();
                    }
                    if (look == UniverseType.TOXISCH && uferRausch > -0.4) {
                        return (y == ws || uferRausch > 0.35 ? Blocks.MUD : Blocks.MOSS_BLOCK).defaultBlockState();
                    }
                }
                return oben;
            }

            @Nullable
            @Override
            public BlockState seeboden(int y) {
                if (ws != Integer.MIN_VALUE && y >= ws - 3) {
                    if (look == UniverseType.KRISTALL) return Blocks.CALCITE.defaultBlockState();
                    if (look == UniverseType.TOXISCH) return Blocks.MUD.defaultBlockState();
                }
                return seegrund.defaultBlockState();
            }

            @Nullable
            @Override
            public BlockState wasserflaeche(int y) {
                return glasSee;
            }

            @Nullable
            @Override
            public BlockState vorrang(int y) {
                if (geoden == null || geoden.length == 0) return null;
                for (Geode g : geoden) {
                    int sch = g.schicht(x + 0.5, y + 0.5, z + 0.5);
                    if (sch < 0) continue;
                    Block b = sch == 2 ? Blocks.SMOOTH_BASALT : sch == 1 ? g.farbe().fuss : g.farbe().koerper;
                    if (sch == 2 && b == g.farbe().fuss) b = Blocks.CALCITE;
                    return b.defaultBlockState();
                }
                return null;
            }

            @Override
            public BlockState unterschicht(int y) {
                if (halde > 0.3 && (hash(xEcht, z, y + 7) & 0xFF) < 50) return schrott;
                return unter;
            }

            @Nullable
            @Override
            public BlockState unterseite(int y) {
                return inselwelt || y > 140 ? schweb : null;
            }

            @Nullable
            @Override
            public BlockState gestein(int y, int tiefe) {
                if (schichten > 0 && tiefe < 70) {
                    long band = (long) Math.floor((y + bandVersatz) / bandDicke);
                    long hb = hash(band, 0, 0x42414E44L);
                    if (einheit(hb, 0) < schichten * 0.85) {
                        Block bandBlock = baender[(int) ((hb >>> 20) % baender.length)];
                        // Kristalladern: in Amethystbändern glimmen Froschlicht-Funken
                        if (bandBlock == Blocks.AMETHYST_BLOCK && (hash(xEcht, z, y) & 0x3F) == 0) return Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
                        if (bandBlock == Blocks.AMETHYST_BLOCK && farbe != null) bandBlock = farbe.koerper;
                        if (dunkel) bandBlock = dunkel(bandBlock);
                        return bandBlock.defaultBlockState();
                    }
                }
                if (stein == Blocks.STONE && y < 0) return Blocks.DEEPSLATE.defaultBlockState();
                return stein.defaultBlockState();
            }
        };
    }

    /** Wüste: tiefer Sand in den Dünen, gestreifter Fels in Tafelbergen, Canyons und Felsinseln, glatte Wände in den Gängen. */
    private Bloecke wuestenBloecke(int x, int z, Regionskarte.Region reg, Palette pal) {
        boolean duenen = formen[reg.art()] == Terrain.DUENEN;
        double fels = duenen ? plan.felsOben(x, z) : 0, sandHoehe = duenen ? duenen(x, z) : grund + 1.5 + 2.5 * nDetail.getValue(x / 31.0, z / 31.0);
        boolean stein = duenen && fels > sandHoehe - 1;
        double versatz = 2.2 * nBand.getValue(x / 140.0, z / 140.0), oben = duenen ? Math.max(sandHoehe, stein ? fels : sandHoehe) : hoehe(formen[reg.art()], x, z);
        boolean loch = wurmloch(x, z);
        BlockState sand = pal.surface().defaultBlockState(), sandstein = pal.stone().defaultBlockState();
        BlockState wand = dev.riftverse.registry.ModWeite.WURMSTEIN.get().defaultBlockState();
        return new Bloecke() {
            private boolean sandig(int y) {
                return !stein && (duenen ? y > sandHoehe - 40 && y < sandHoehe + 3 : y <= sandHoehe);
            }

            @Override
            public BlockState oberflaeche(int y) {
                return sandig(y) ? sand : streifen(y, versatz).defaultBlockState();
            }

            @Override
            public BlockState unterschicht(int y) {
                return oberflaeche(y);
            }

            @Override
            public BlockState unterseite(int y) {
                // Sand ohne etwas darunter fiele beim ersten Anstoß herunter
                return sandig(y) ? sandstein : streifen(y, versatz).defaultBlockState();
            }

            @Override
            public BlockState gestein(int y, int tiefe) {
                if (sandig(y) && duenen && tiefe < 13) return sand;
                if (y < 0) return Blocks.DEEPSLATE.defaultBlockState();
                // Pfeiler und Felsbrücken stehen über dem Sand und sind gestreift wie die Tafelberge
                if (duenen && !stein && y < sandHoehe + 3) return sandstein;
                return y > grund - 22 ? streifen(y, versatz).defaultBlockState() : sandstein;
            }

            @Nullable
            @Override
            public BlockState vorrang(int y) {
                // knapp unter der Oberfläche nur dort, wo ein Gang ins Freie bricht
                if (y > grund + 26 || y < -40 || y > oben - 6 && !loch) return null;
                return wurmgang(x, y, z) < 1.3 ? wand : null;
            }
        };
    }

    // ------------------------------------------------------------------ Hilfen für das Profil

    /**
     * Wasserspiegel, bei dem etwa der gewünschte Anteil der Fläche unter Wasser liegt: Bodenhöhen um die Zellmitte
     * werden gesammelt und das passende Quantil genommen (Wasser 0 = trocken).
     */
    public int wasserspiegel(double anteil) {
        if (anteil <= 0.001) return Integer.MIN_VALUE;
        double[] h = new double[400];
        int n = 0;
        for (int i = 0; i < 20; i++) {
            for (int k = 0; k < 20; k++) {
                double v = bodenHoehe(mitteX - 900 + i * 95, mitteZ - 900 + k * 95);
                if (!Double.isNaN(v)) h[n++] = v;
            }
        }
        if (n < 20) return Integer.MIN_VALUE;
        java.util.Arrays.sort(h, 0, n);
        int idx = (int) Mth.clamp(Math.round(anteil * (n - 1)), 0, n - 1);
        return (int) Math.round(Math.min(h[idx], grund + amplitude * 0.6));
    }

    /** Die Paletten der Regionen, für Anzeigen. */
    public List<Palette> paletten() {
        return List.of(paletten);
    }
}
