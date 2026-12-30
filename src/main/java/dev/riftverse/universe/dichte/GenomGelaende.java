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

    // Aus dem Genom abgeleitete Größen
    private final double massstab, amplitude, grund, steil, ueber, grate, schweb, schlucht, wunder, schichten;
    private final double stufe, nadelZelle, wunderRaster;

    private final SimplexNoise n1, n2, nDetail, nGrat, nTafel, nSchlucht, nInsel, nInselHoehe, nZacken, nHalde, nBand;
    private final ImprovedNoise r3Ueber, r3Wand, r3Fenster, r3Rauh;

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
        this.paletten = paletten;
        this.baender = baender(look);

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
        double h = hoehe(formen[reg.art()], x, z);
        double w = uebergang(reg);
        if (w > 0.001) {
            double h2 = hoehe(formen[reg.nachbar()], x, z);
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
        Terrain formA = formen[reg.art()];
        double w = uebergang(reg);
        Terrain formB = w > 0.001 ? formen[reg.nachbar()] : null;

        Spalte a = formDichte(formA, x, z);
        Spalte b = formB != null && formB != formA ? formDichte(formB, x, z) : null;
        final double wb = w;
        Spalte inseln = schwebendes(x, z, formA == Terrain.SCHWEBEINSELN || formB == Terrain.SCHWEBEINSELN);
        Spalte wunderTeil = wunderSpalte(x, z);

        return y -> {
            if (y > DECKE + 8) return -1;
            double d = a.dichte(y);
            if (b != null) d += (b.dichte(y) - d) * wb;
            if (inseln != null) d = Math.max(d, inseln.dichte(y));
            if (wunderTeil != null) d = Math.max(d, wunderTeil.dichte(y));
            if (y > DECKE) d = Math.min(d, (DECKE - y) / 2.0);
            return d;
        };
    }

    /** Dichte einer Grundform in der Spalte: Höhe, Steilheit, Überhänge, Nadeln, Schluchten, Fenster. */
    private Spalte formDichte(Terrain form, int x, int z) {
        if (form == Terrain.SCHWEBEINSELN) return y -> -1;   // nur Inseln, darunter das Nichts
        double h = hoehe(form, x, z);
        double gefaelle = form == Terrain.PLATTGEDRUECKT ? 1.0 : 10 - 7 * steil;
        double ueberhang = form == Terrain.PLATTGEDRUECKT ? 0 : ueber * 1.25;
        boolean fenster = ueber > 0.4 && form != Terrain.PLATTGEDRUECKT;
        double fensterBreite = 0.02 + 0.07 * (ueber - 0.4) / 0.6;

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

    // ------------------------------------------------------------------ Blöcke

    /** Farbige Bänder für Gesteinsschichten, passend zum Typ. */
    private static Block[] baender(UniverseType look) {
        return switch (look) {
            case SCHROTT -> new Block[]{Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.TUFF};
            case KRISTALL -> new Block[]{Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.TUFF, Blocks.DRIPSTONE_BLOCK, Blocks.LIGHT_BLUE_TERRACOTTA};
            case TOXISCH -> new Block[]{Blocks.GREEN_TERRACOTTA, Blocks.LIME_TERRACOTTA, Blocks.PACKED_MUD, Blocks.MUD};
            case NIEDRIGGRAVITATION -> new Block[]{Blocks.CALCITE, Blocks.ANDESITE, Blocks.DIORITE, Blocks.WHITE_TERRACOTTA};
            case ZEITDILATATION -> new Block[]{Blocks.YELLOW_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.PURPLE_TERRACOTTA, Blocks.SANDSTONE};
            case ORGANISCH -> new Block[]{Blocks.RED_TERRACOTTA, Blocks.PINK_TERRACOTTA, Blocks.BROWN_TERRACOTTA, Blocks.NETHER_WART_BLOCK};
            case HOCHGRAVITATION -> new Block[]{Blocks.BLACKSTONE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.BASALT};
            case SPIEGEL -> new Block[]{Blocks.CALCITE, Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.DIORITE};
            default -> new Block[]{Blocks.TERRACOTTA, Blocks.TUFF};
        };
    }

    @Override
    public Bloecke bloecke(int xEcht, int z) {
        int x = spiegel(xEcht);
        Regionskarte.Region reg = regionen.bei(x, z);
        int art = reg.gestreut(x, z, regionen.seed());
        Palette pal = paletten[art];
        BlockState oben = pal.surface().defaultBlockState();
        BlockState unter = pal.under().defaultBlockState();
        Block stein = pal.stone();
        boolean inselwelt = formen[reg.art()] == Terrain.SCHWEBEINSELN;
        BlockState schweb = ModBlocks.SCHWEBSTEIN.get().defaultBlockState();
        // Schrottwelt: die Müllberge tragen eine Kruste aus Schrott und Geröll
        double halde = look == UniverseType.SCHROTT && formen[reg.art()] == Terrain.HALDEN
                ? fbm(nHalde, x / (massstab / 1.2), z / (massstab / 1.2), 3) * 1.3 + 0.2 : -1;
        BlockState schrott = ModBlocks.SCHROTT_HAUFEN.get().defaultBlockState(), kies = Blocks.GRAVEL.defaultBlockState();
        double bandVersatz = 6 * nBand.getValue(x / 90.0, z / 90.0);
        double bandDicke = 3 + 3 * (1 - schichten);
        return new Bloecke() {
            @Override
            public BlockState oberflaeche(int y) {
                if (halde > 0.15) return (hash(xEcht, z, y) & 0xFF) < 90 ? schrott : kies;
                return oben;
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
                    if (einheit(hb, 0) < schichten * 0.85) return baender[(int) ((hb >>> 20) % baender.length)].defaultBlockState();
                }
                if (stein == Blocks.STONE && y < 0) return Blocks.DEEPSLATE.defaultBlockState();
                return stein.defaultBlockState();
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
