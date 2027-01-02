package dev.riftverse.universe.weite;

import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.stream.IntStream;

/**
 * Die große Form von Steppe und Doppelsonnen-Wüste: eine Höhenkarte für das ganze Universum (12.288 × 12.288 Blöcke, ein
 * Wert je 4 Blöcke). Sie entsteht in Stücken von 512 Blöcken, jedes erst dann, wenn jemand es braucht.
 * <ul>
 *     <li><b>Orte:</b> jede der beiden Welten ist eine Überkategorie mit eigenen Unterbiomen ({@link Ort}). Die Steppe ist
 *     vor allem Grasland, dazu Hochland am Fuß der Berge und ein Gebirge als Rand, zu dem man hingehen kann.</li>
 *     <li><b>Erosion:</b> Berge heben sich, während Wasser sie abträgt: Jeder Punkt gibt sein Wasser an den tiefsten Nachbarn
 *     weiter, und je mehr durch einen Punkt läuft, desto tiefer gräbt es sich ein. So entstehen verzweigte Täler, Grate
 *     und Schutthänge statt Rauschhügel.</li>
 *     <li><b>Dünen</b> kommen beim Nachschlagen dazu, damit ihr Kamm auf den Block genau scharf ist.</li>
 * </ul>
 * Alles folgt allein aus der Universumsnummer. Deshalb kann auch der Client die ganze Landschaft ausrechnen und die Berge am
 * Horizont zeichnen, ohne dass dort Chunks geladen sind. Rechnet nur mit {@link StrictMath}, damit jeder Rechner auf
 * dasselbe Ergebnis kommt.
 */
public class Landschaft {
    /** Blöcke je Rasterpunkt, nah und für die Fernsicht. */
    public static final int R = 4, FERN = 16;
    /** Seitenlänge eines Stücks der Karte. Stücke entstehen erst, wenn jemand sie braucht. */
    static final int STUECK = 512;
    /** Die Gewichte der Orte stehen in einem gröberen Raster. */
    static final int G = 32;
    /** Höhen sind auf 1/64 Block genau gespeichert. */
    static final float FEIN = 64;

    /** Unterbiome. Die ersten acht gehören zur Steppe, die übrigen zur Wüste. */
    public enum Ort {
        JURTENEBENE("steppe_jurtenebene"), GOLDSTEPPE("steppe_goldsteppe"), GRASMEER("steppe_grasmeer"), GOLDHUEGEL("steppe_goldhuegel"),
        KIESTAL("steppe_kiestal"), FELSGRAS("steppe_felsgras"), BERGWIESE("steppe_bergwiese"), GEBIRGE("steppe_gebirge"),
        DUENENMEER("wueste_duenenmeer"), RIPPELSAND("wueste_rippelsand"), SCHLUCHT("wueste_schlucht"), ROTE_EBENE("wueste_rote_ebene"), WADI("wueste_wadi"),
        /** Kein eigener Platz auf der Karte: liegt selten in einem Trockental (siehe {@link WeitePlan#oasen}). */
        OASE("wueste_oase"),
        // Irische Klippenwelt (siehe Klippenland)
        HOCHKLIPPE("klippen_hochklippe"), WEIDELAND("klippen_weideland"), HECKENLAND("klippen_heckenland"), BACHTAL("klippen_bachtal"),
        NEBELBERGE("klippen_nebelberge"), LEUCHTTURMKAP("klippen_leuchtturmkap"), MOENCHSINSEL("klippen_moenchsinsel"),
        FELSNADELN("klippen_felsnadeln"), KLIPPENMEER("klippen_meer");

        public final String biom;

        Ort(String biom) {
            this.biom = biom;
        }

        public boolean steppe() {
            return ordinal() <= GEBIRGE.ordinal();
        }

        public boolean klippen() {
            return ordinal() >= HOCHKLIPPE.ordinal();
        }

        public boolean tiefland() {
            return ordinal() <= GOLDHUEGEL.ordinal();
        }
    }

    private static final Ort[] ORTE = Ort.values();
    private static final int S0 = 0, S1 = 8, W0 = 8, W1 = 13;

    /** Weder Steppe noch Inselwelt: dann ist es die Wüste. */
    public final boolean steppe, insel;
    /** Grundhöhe der Ebenen und Wasserspiegel der Flüsse. */
    public final double grund, spiegel;
    final int x0, z0;
    /** Seitenlänge des Universums, Punkte je Seite im Raster der Orte, Stücke je Seite. */
    final int groesse, m, stuecke;
    /** Rasterweite dieser Karte: {@link #R} oder {@link #FERN}. */
    private final int r;
    final long seed;
    private final double windC, windS, laenge, hoch;
    /** Anteil jedes Ortes (0 bis 65535) und in der Wüste, wie nah der Rand mit seinen Bergen ist. */
    private final char[][] gewicht;
    private final char[] rand;
    private final AtomicReferenceArray<Stueck> karte;
    private final Object[] schloss = new Object[16];
    private final Gebirge gebirge;
    final SimplexNoise a, b, c, d, e, f, k;

    /** Ein Stück der Karte: Höhe, Anteil Fels und Anteil der Dünen (in der Steppe: des Kiestals). */
    private record Stueck(short[] h, byte[] fels, byte[] duene) {
    }

    /** Die passende Karte für eine der weiten Welten. */
    public static Landschaft neu(UniverseType typ, long seed, int mitteX, int mitteZ, double grund, double wind, double weite, double hoehe) {
        return typ == UniverseType.KLIPPEN ? new Klippenland(seed, mitteX, mitteZ, grund) : new Landschaft(typ, seed, mitteX, mitteZ, grund, wind, weite, hoehe);
    }

    /** Für Inselwelten: nur Lage und Rauschen, alles andere macht die Unterklasse. */
    Landschaft(UniverseType typ, long seed, int mitteX, int mitteZ, double grund, int raster) {
        this.steppe = false;
        this.insel = true;
        this.seed = seed;
        this.grund = grund;
        this.spiegel = grund - 4;
        this.groesse = typ.groesse();
        this.m = groesse / G + 1;
        this.stuecke = groesse / STUECK;
        this.r = raster;
        this.x0 = mitteX - groesse / 2;
        this.z0 = mitteZ - groesse / 2;
        this.windC = this.windS = this.laenge = this.hoch = 0;
        RandomSource z = RandomSource.create(UniverseId.mix(seed ^ 0x4C414E4453434846L));
        a = new SimplexNoise(z);
        b = new SimplexNoise(z);
        c = new SimplexNoise(z);
        d = new SimplexNoise(z);
        e = new SimplexNoise(z);
        f = new SimplexNoise(z);
        k = new SimplexNoise(z);
        this.rand = null;
        this.gewicht = null;
        this.karte = null;
        this.gebirge = null;
    }

    /** Legt nur fest, wo welcher Ort liegt (unter einer halben Sekunde). Die Höhen rechnet jedes Stück bei Bedarf. */
    public Landschaft(UniverseType typ, long seed, int mitteX, int mitteZ, double grund, double wind, double weite, double hoehe) {
        this.steppe = typ == UniverseType.STEPPE;
        this.insel = false;
        this.seed = seed;
        this.grund = grund;
        this.spiegel = grund - 4;
        this.groesse = typ.groesse();
        this.m = groesse / G + 1;
        this.stuecke = groesse / STUECK;
        this.r = R;
        this.x0 = mitteX - groesse / 2;
        this.z0 = mitteZ - groesse / 2;
        this.windC = StrictMath.cos(wind);
        this.windS = StrictMath.sin(wind);
        this.laenge = 152 + 40 * weite;
        this.hoch = this.laenge * 0.232 * (0.85 + 0.15 * hoehe);
        RandomSource z = RandomSource.create(UniverseId.mix(seed ^ 0x4C414E4453434846L));
        a = new SimplexNoise(z);
        b = new SimplexNoise(z);
        c = new SimplexNoise(z);
        d = new SimplexNoise(z);
        e = new SimplexNoise(z);
        f = new SimplexNoise(z);
        k = new SimplexNoise(z);
        this.rand = steppe ? null : new char[m * m];
        this.gewicht = orte();
        this.karte = new AtomicReferenceArray<>(stuecke * stuecke);
        Arrays.setAll(schloss, i -> new Object());
        this.gebirge = new Gebirge(Punkt::new, steppe ? GEBIRGE_STEPPE : GEBIRGE_WUESTE);
    }

    /** Dieselbe Landschaft in einem groben Raster, für die Ferne. */
    private Landschaft(Landschaft l) {
        this.steppe = l.steppe;
        this.insel = false;
        this.seed = l.seed;
        this.grund = l.grund;
        this.spiegel = l.spiegel;
        this.groesse = l.groesse;
        this.m = l.m;
        this.stuecke = l.stuecke;
        this.r = FERN;
        this.x0 = l.x0;
        this.z0 = l.z0;
        this.windC = l.windC;
        this.windS = l.windS;
        this.laenge = l.laenge;
        this.hoch = l.hoch;
        a = l.a;
        b = l.b;
        c = l.c;
        d = l.d;
        e = l.e;
        f = l.f;
        k = l.k;
        this.rand = l.rand;
        this.gewicht = l.gewicht;
        this.karte = new AtomicReferenceArray<>(stuecke * stuecke);
        Arrays.setAll(schloss, i -> new Object());
        this.gebirge = l.gebirge;
        this.grob = this;
    }

    private volatile Landschaft grob;

    /** Für alles, was weit weg ist: gröber, dafür ist das ganze Universum in wenigen Sekunden da. */
    public Landschaft fern() {
        Landschaft g = grob;
        if (g == null) synchronized (this) {
            g = grob;
            if (g == null) grob = g = new Landschaft(this);
        }
        return g;
    }

    // ------------------------------------------------------------------ Hilfen

    static double glatt(double t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    static double quadrat(double v) {
        return v * v;
    }

    static double fbm(SimplexNoise n, double x, double z, int oktaven) {
        double s = 0, amp = 1, norm = 0;
        for (int i = 0; i < oktaven; i++) {
            s += n.getValue(x, z) * amp;
            norm += amp;
            amp *= 0.5;
            x = x * 2.03 + 11.7;
            z = z * 2.03 - 5.3;
        }
        return s / norm;
    }

    static double grat(SimplexNoise n, double x, double z, int oktaven) {
        double s = 0, amp = 1, norm = 0, vor = 1;
        for (int i = 0; i < oktaven; i++) {
            double v = 1 - Math.abs(n.getValue(x, z));
            v *= v;
            s += v * amp * vor;
            norm += amp;
            vor = v;
            amp *= 0.5;
            x = x * 2.07 + 3.1;
            z = z * 2.07 + 7.9;
        }
        return s / norm;
    }

    final long hash(long p, long q, long salz) {
        return UniverseId.mix(seed ^ (p * 0x9E3779B97F4A7C15L) ^ (q * 0xC2B2AE3D27D4EB4FL) ^ salz);
    }

    static double eins(long h, int v) {
        return ((h >>> v) & 0xFFFF) / 65535.0;
    }

    // ------------------------------------------------------------------ Aufbau

    /** Was an einer Stelle der Karte steht, bevor Wasser und Schwerkraft daran arbeiten. Je Thread einer. */
    private final class Punkt implements Stelle {
        final double[] w = new double[ORTE.length];
        double y, hebung, fels, duene;

        @Override
        public double y() {
            return y;
        }

        @Override
        public double hebung() {
            return hebung;
        }

        @Override
        public void rechne(double x, double z) {
            int von = steppe ? S0 : W0, bis = steppe ? S1 : W1;
            double summe = 0;
            for (int o = von; o < bis; o++) w[o] = glattLesen(gewicht[o], x, z);
            if (!steppe) {
                // Die Hochfläche bricht an ihrem Rand steil ab
                int s = Ort.SCHLUCHT.ordinal();
                w[s] = glatt((w[s] + 0.06 * b.getValue(x / 60, z / 60) - 0.43) / 0.12);
            }
            for (int o = von; o < bis; o++) summe += w[o];
            y = 0;
            for (int o = von; o < bis; o++) {
                w[o] /= summe;
                if (w[o] > 0.004) y += w[o] * form(ORTE[o], x, z);
            }
            if (steppe) {
                double berg = w[Ort.GEBIRGE.ordinal()];
                double fl = flussAbstand(x, z), fb = flussBreite(x, z), kies = w[Ort.KIESTAL.ordinal()];
                // je höher das Land, desto weiter laufen die Hänge zum Fluss hin aus
                double u = glatt((fl - fb - 20 * kies) / (58 + 30 * kies + 110 * berg + 2.4 * Math.max(0, y - spiegel - 9)));
                double ufer = spiegel + 0.5 + Math.min(1.5, Math.max(0, fl - fb) * (0.3 - 0.24 * kies));
                y = ufer + (Math.max(y, spiegel + 2.5) - ufer) * u;
                if (fl < fb) y = spiegel - 0.6 - (2.6 - 1.4 * kies) * (1 - (fl / fb) * (fl / fb)) + kies * 1.5 * glatt(b.getValue(x / 17, z / 17) * 2 - 0.1);
                hebung = glatt((berg - 0.12) / 0.8) * (0.42 + 0.58 * glatt(0.5 + 0.75 * fbm(a, x / 620 + 9, z / 620, 2))) * (0.25 + 0.75 * u);
                fels = berg;
                duene = kies;
            } else {
                double nah = glattLesen(rand, x, z);
                double s = w[Ort.SCHLUCHT.ordinal()], rot = w[Ort.ROTE_EBENE.ordinal()], wadi = w[Ort.WADI.ordinal()];
                double massiv = rot > 0.02 ? massiv(x, z, 0.62) * glatt(rot * 1.6 - 0.3) : 0;
                double rip = w[Ort.RIPPELSAND.ordinal()];
                if (rip > 0.02) massiv = Math.max(massiv, massiv(x, z, 0.3) * glatt(rip * 1.6 - 0.3));
                y += massiv;
                hebung = nah <= 0 ? 0 : nah * (0.35 + 0.65 * glatt(0.5 + 0.9 * fbm(a, x / 520 + 9, z / 520, 2)));
                double stein = Math.max(Math.max(glatt(s * 2.5), glatt(massiv / 5)), glatt(nah * 3));
                fels = stein;
                double du = w[Ort.DUENENMEER.ordinal()] + 0.24 * rip + 0.2 * wadi * glatt((trockenAbstand(x, z) - 26) / 60);
                duene = Math.min(1, du * (1 - glatt(stein * 1.5)) * (1 - glatt(nah * 4)));
            }
        }

        /** Könnte sich hier überhaupt ein Berg heben? */
        @Override
        public boolean berg(double x, double z) {
            return glattLesen(steppe ? gewicht[Ort.GEBIRGE.ordinal()] : rand, x, z) > (steppe ? 0.04 : 0);
        }
    }

    final double glattLesen(char[] feld, double x, double z) {
        double gx = Math.max(0, Math.min(m - 1.001, x / G)), gz = Math.max(0, Math.min(m - 1.001, z / G));
        int qx = (int) gx, qz = (int) gz, i = qz * m + qx;
        double tx = gx - qx, tz = gz - qz;
        return ((feld[i] * (1 - tx) + feld[i + 1] * tx) * (1 - tz) + (feld[i + m] * (1 - tx) + feld[i + m + 1] * tx) * tz) / 65535;
    }

    private Stueck stueck(int nr) {
        Stueck s = karte.get(nr);
        if (s != null) return s;
        synchronized (schloss[nr % schloss.length]) {
            s = karte.get(nr);
            if (s == null) karte.set(nr, s = bauen(nr));
            return s;
        }
    }

    private Stueck bauen(int nr) {
        int n = STUECK / r + 1, sx = nr % stuecke * STUECK, sz = nr / stuecke * STUECK;
        short[] h = new short[n * n];
        byte[] fels = new byte[n * n], duene = new byte[n * n];
        Punkt p = new Punkt();
        for (int iz = 0; iz < n; iz++) for (int ix = 0; ix < n; ix++) {
            int i = iz * n + ix;
            double x = sx + ix * r, z = sz + iz * r;
            p.rechne(x, z);
            double y = p.y;
            if (p.hebung > 0) {
                // Was Hebung und Erosion verändert haben, dazu Rippen und Rinnen im Fels
                double delta = gebirge.unterschied(x, z), t = glatt(delta / 60);
                y += delta + t * (steppe ? 9 : 5) * (grat(e, x / 74, z / 74, 3) - 0.45);
            }
            h[i] = (short) Math.round(y * FEIN);
            fels[i] = (byte) (255 * p.fels);
            duene[i] = (byte) (255 * p.duene);
        }
        return new Stueck(h, fels, duene);
    }

    // ------------------------------------------------------------------ Verteilung der Orte

    /** Mitte einer Landschaft; {@code flaeche} in Rasterpunkten. */
    private static final class Kern {
        double x, z, rand;
        int flaeche;
        Ort ort;
    }

    /**
     * Anteile an der ganzen Welt. Die Steppe ist vor allem Grasland (Davids Wunsch vom 2. 1. 2027), das Hochland liegt meist am
     * Fuß der Berge. Was übrig bleibt, ist der Gebirgsrand.
     */
    private static final double TIEFLAND = 0.60, HOCHLAND = 0.18;
    private static final Ort[] TIEF = {Ort.GOLDSTEPPE, Ort.GRASMEER, Ort.JURTENEBENE, Ort.GOLDHUEGEL}, HOCH = {Ort.BERGWIESE, Ort.FELSGRAS, Ort.KIESTAL},
            WUESTE = {Ort.DUENENMEER, Ort.RIPPELSAND, Ort.ROTE_EBENE, Ort.SCHLUCHT, Ort.WADI};
    private static final double[] TIEF_ANTEIL = {0.20, 0.165, 0.14, 0.095}, HOCH_ANTEIL = {0.075, 0.06, 0.045}, WUESTE_ANTEIL = {0.33, 0.17, 0.14, 0.12, 0.10};

    /** Breite des Gebirgsrands in der Steppe, im Mittel. */
    private static final double GEBIRGE = 690;

    /** Abstand zum Rand des Universums, unregelmäßig verbogen. Die Ecken sind leicht gerundet. */
    private double randAbstand(double x, double z) {
        double h = groesse / 2.0, dx = Math.abs(x - h), dz = Math.abs(z - h);
        double p = dx * dx, q = dz * dz;
        p *= p;
        q *= q;
        return h - Math.sqrt(Math.sqrt(Math.sqrt(p * p + q * q))) + 420 * fbm(d, x / 1500, z / 1500, 3);
    }

    /** Verteilt die Orte und verwischt ihre Grenzen zu Gewichten. */
    private char[][] orte() {
        // Kerne in einem gestörten Raster, die Ankunft genau in der Mitte
        final double weit = steppe ? 1700 : 1850;
        int seite = (int) Math.ceil(groesse / 2.0 / weit) + 1, breit = 2 * seite + 1;
        Kern[] kerne = new Kern[breit * breit];
        for (int gz = 0; gz < breit; gz++) for (int gx = 0; gx < breit; gx++) {
            long q = hash(gx - seite, gz - seite, 0x4B45524EL);
            boolean heim = gx == seite && gz == seite;
            Kern n = kerne[gz * breit + gx] = new Kern();
            n.x = groesse / 2.0 + (gx - seite + (heim ? 0 : 0.72 * (eins(q, 0) - 0.5))) * weit;
            n.z = groesse / 2.0 + (gz - seite + (heim ? 0 : 0.72 * (eins(q, 16) - 0.5))) * weit;
            n.rand = randAbstand(n.x, n.z);
        }
        short[] wem = new short[m * m];
        for (int iz = 0; iz < m; iz++) for (int ix = 0; ix < m; ix++) {
            double x = ix * G, z = iz * G, ab = randAbstand(x, z);
            int i = iz * m + ix;
            if (!steppe) rand[i] = (char) (65535 * glatt((780 - ab) / 430));
            if (steppe && ab < GEBIRGE) {
                wem[i] = -1;
                continue;
            }
            double wx = x + weit * 0.30 * fbm(c, x / weit, z / weit, 3), wz = z + weit * 0.30 * fbm(c, x / weit + 40, z / weit - 17, 3);
            int gx = (int) Math.floor((wx - groesse / 2.0) / weit + 0.5) + seite, gz = (int) Math.floor((wz - groesse / 2.0) / weit + 0.5) + seite;
            double best = Double.MAX_VALUE;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int q = Math.max(0, Math.min(breit - 1, gz + dz)) * breit + Math.max(0, Math.min(breit - 1, gx + dx));
                double w = (wx - kerne[q].x) * (wx - kerne[q].x) + (wz - kerne[q].z) * (wz - kerne[q].z);
                if (w < best) {
                    best = w;
                    wem[i] = (short) q;
                }
            }
            kerne[wem[i]].flaeche++;
        }
        verteilen(kerne, kerne[seite * breit + seite], weit);

        float[][] g = new float[ORTE.length][];
        int von = steppe ? S0 : W0, bis = steppe ? S1 : W1;
        for (int o = von; o < bis; o++) g[o] = new float[m * m];
        for (int i = 0; i < wem.length; i++) g[wem[i] < 0 ? Ort.GEBIRGE.ordinal() : kerne[wem[i]].ort.ordinal()][i] = 1;
        char[][] aus = new char[ORTE.length][];
        for (int o = von; o < bis; o++) {
            // Canyons brechen steil ab, alles andere geht über gut hundert Blöcke ineinander über
            for (int i = 0; i < 2; i++) g[o] = weich(g[o], steppe ? 2 : 1);
            aus[o] = new char[m * m];
            for (int i = 0; i < wem.length; i++) aus[o][i] = (char) (65535 * Math.min(1, g[o][i]) + 0.5);
        }
        return aus;
    }

    /** Gibt jedem Kern einen Ort, sodass die Anteile stimmen und gleiche Orte nicht nebeneinander liegen. */
    private void verteilen(Kern[] kerne, Kern heim, double weit) {
        List<Kern> offen = new ArrayList<>();
        for (Kern n : kerne) if (n.flaeche > 0 && n != heim) offen.add(n);
        final double alles = m * m;
        if (!steppe) {
            double[] rest = WUESTE_ANTEIL.clone();
            vergeben(List.of(heim), offen, WUESTE, rest, alles, weit, 0);
            return;
        }
        // Hochland: meist nah am Gebirge, hier und da eine Insel mitten im Gras
        List<Kern> hoch = new ArrayList<>(offen);
        Map<Kern, Double> rang = new HashMap<>();
        for (Kern n : hoch) {
            long q = hash((long) n.x, (long) n.z, 0x484F4348L);
            double fern = Math.sqrt((n.x - heim.x) * (n.x - heim.x) + (n.z - heim.z) * (n.z - heim.z));
            rang.put(n, fern < weit * 1.7 ? 1e9 : n.rand + 1500 * eins(q, 0) - (eins(q, 16) < 0.13 ? 2600 : 0));
        }
        hoch.sort(Comparator.comparingDouble(rang::get));
        double flaeche = 0;
        int zahl = 0;
        while (zahl < hoch.size() && (flaeche + hoch.get(zahl).flaeche * 0.5) / alles < HOCHLAND) flaeche += hoch.get(zahl++).flaeche;
        hoch = hoch.subList(0, zahl);
        offen.removeAll(hoch);
        vergeben(List.of(), hoch, HOCH, HOCH_ANTEIL.clone(), alles, weit, 0);
        vergeben(List.of(heim), offen, TIEF, TIEF_ANTEIL.clone(), alles, weit, (seed & 1) == 0 ? 0 : 2);
    }

    private static void vergeben(List<Kern> zuerst, List<Kern> kerne, Ort[] orte, double[] rest, double alles, double weit, int ersterOrt) {
        List<Kern> fertig = new ArrayList<>();
        for (Kern n : zuerst) {
            n.ort = orte[ersterOrt];
            rest[ersterOrt] -= n.flaeche / alles;
            fertig.add(n);
        }
        // große Flächen zuerst, dann gleicht sich am Ende alles aus
        List<Kern> reihe = new ArrayList<>(kerne);
        reihe.sort(Comparator.comparingInt((Kern n) -> -n.flaeche).thenComparingDouble(n -> n.x));
        for (Kern n : reihe) {
            int best = 0;
            double bw = -1e9;
            for (int o = 0; o < orte.length; o++) {
                double w = rest[o];
                for (Kern f : fertig) {
                    double q = (f.x - n.x) * (f.x - n.x) + (f.z - n.z) * (f.z - n.z);
                    if (f.ort == orte[o] && q < weit * weit * 1.9) w -= 0.02;
                }
                if (w > bw) {
                    bw = w;
                    best = o;
                }
            }
            n.ort = orte[best];
            rest[best] -= n.flaeche / alles;
            fertig.add(n);
        }
    }

    final float[] weich(float[] q, int r) {
        float[] t = new float[q.length], z = new float[q.length];
        for (int lauf = 0; lauf < 2; lauf++) {
            float[] aus = lauf == 0 ? q : t, in = lauf == 0 ? t : z;
            int s = lauf == 0 ? 1 : m, q2 = lauf == 0 ? m : 1;
            for (int i = 0; i < m; i++) for (int j = 0; j < m; j++) {
                float sum = 0;
                for (int k = -r; k <= r; k++) sum += aus[i * q2 + Math.max(0, Math.min(m - 1, j + k)) * s];
                in[i * q2 + j * s] = sum / (2 * r + 1);
            }
        }
        return z;
    }

    /** Die Form eines Ortes, noch ohne Flüsse, Dünen und Erosion. */
    private double form(Ort o, double x, double z) {
        return switch (o) {
            case JURTENEBENE -> spiegel + 5 + 3.2 * fbm(a, x / 300, z / 300, 2) + 0.5 * b.getValue(x / 40, z / 40);
            case GOLDSTEPPE -> spiegel + 8 + 8 * fbm(a, x / 360, z / 360, 3) + 7 * glatt(0.5 + d.getValue(x / 1400, z / 1400)) + 0.6 * b.getValue(x / 44, z / 44);
            case GRASMEER -> spiegel + 6 + 5 * fbm(a, x / 420, z / 420, 2) + 6 * glatt(0.5 + d.getValue(x / 1200 + 5, z / 1200));
            case GOLDHUEGEL -> {
                double v = glatt(0.5 + 0.8 * fbm(a, x / 300 + 3, z / 300, 2));
                yield spiegel + 7 + 40 * v * v + 3.5 * v * grat(e, x / 90, z / 90, 2);
            }
            case KIESTAL -> spiegel + 4 + 92 * quadrat(0.15 + 0.85 * grat(a, x / 620 + 5, z / 620, 3)) + 2 * b.getValue(x / 50, z / 50);
            case FELSGRAS -> spiegel + 24 + 17 * fbm(a, x / 330 + 8, z / 330, 3) + 1.5 * b.getValue(x / 30, z / 30);
            case BERGWIESE -> {
                double v = glatt(0.5 + 0.75 * fbm(a, x / 640 - 4, z / 640, 2));
                yield spiegel + 9 + 80 * v;
            }
            case GEBIRGE -> spiegel + 34 + 26 * fbm(a, x / 380 - 9, z / 380, 3);
            case DUENENMEER -> grund + 1 + 5 * fbm(a, x / 640, z / 640, 2);
            case RIPPELSAND -> grund + 1 + 6 * fbm(a, x / 420 + 4, z / 420, 2);
            case SCHLUCHT -> schlucht(x, z);
            case ROTE_EBENE -> grund + 1 + 1.6 * fbm(a, x / 300 - 6, z / 300, 2);
            case WADI, OASE, HOCHKLIPPE, WEIDELAND, HECKENLAND, BACHTAL, NEBELBERGE, LEUCHTTURMKAP, MOENCHSINSEL, FELSNADELN, KLIPPENMEER -> {
                double v = trockenAbstand(x, z), tief = grund - 2.5 + 0.8 * b.getValue(x / 30, z / 30);
                double ufer = grund + 7 + 9 * fbm(a, x / 210 + 7, z / 210, 2);
                yield tief + Math.max(0, ufer - tief) * glatt((v - 9) / (17 + 12 * (0.5 + 0.5 * b.getValue(x / 70, z / 70))));
            }
        };
    }

    // ------------------------------------------------------------------ Flüsse, Schluchten, Felsen

    static double abstand(SimplexNoise n, SimplexNoise warp, double x, double z, double weit, double biegen, double bw) {
        double v = linie(n, warp, x, z, weit, biegen, bw);
        double gx = (linie(n, warp, x + 6, z, weit, biegen, bw) - v) / 6, gz = (linie(n, warp, x, z + 6, weit, biegen, bw) - v) / 6;
        // wo das Feld flach ist, käme sonst ein viel zu großer Abstand heraus, und mitten im Tal stünde ein Hügel
        return Math.abs(v) / Math.max(Math.sqrt(gx * gx + gz * gz), 1.15 / weit);
    }

    static double linie(SimplexNoise n, SimplexNoise warp, double x, double z, double weit, double biegen, double bw) {
        double wx = x + biegen * warp.getValue(x / bw, z / bw), wz = z + biegen * warp.getValue(z / bw + 9.3, x / bw);
        return n.getValue(wx / weit, wz / weit);
    }

    /** Abstand zur Flussmitte (Steppe), im Koordinatensystem der Karte. */
    private double flussAbstand(double x, double z) {
        return abstand(k, b, x, z, 1250, 92, 290);
    }

    private double flussBreite(double x, double z) {
        return 8 + 4 * b.getValue(x / 210, z / 210);
    }

    /** Abstand zur Mitte des trockenen Flussbetts (Wüste). */
    private double trockenAbstand(double x, double z) {
        return abstand(k, b, x, z, 620, 74, 170);
    }

    private double schlucht(double x, double z) {
        double v = abstand(f, b, x, z, 460, 46, 130);
        double oben = grund + 74 + 16 * fbm(a, x / 300 + 2, z / 300, 2), sohle = grund + 1 + 2.5 * b.getValue(x / 40, z / 40);
        double breit = 11 + 9 * (0.5 + 0.5 * e.getValue(x / 190, z / 190));
        v += 5 * b.getValue(x / 24, z / 24) + 2.4 * e.getValue(x / 10, z / 10);
        // Schutt am Fuß, dann steile Wände mit zwei Absätzen
        double t = (v - breit) / 34, w;
        if (t <= 0) w = 0;
        else if (t < 0.22) w = 0.10 * t / 0.22;
        else if (t < 0.40) w = 0.10 + 0.42 * glatt((t - 0.22) / 0.18);
        else if (t < 0.58) w = 0.52 + 0.06 * (t - 0.40) / 0.18;
        else if (t < 0.76) w = 0.58 + 0.34 * glatt((t - 0.58) / 0.18);
        else w = 0.92 + 0.08 * glatt((t - 0.76) / 1.4);
        return sohle + (oben - sohle) * w;
    }

    /** Runde Felsmassive in der Roten Ebene: steile, zerfurchte Flanken, oben gewölbt. */
    private double massiv(double x, double z, double menge) {
        final double raster = 250;
        int gx = (int) Math.floor(x / raster), gz = (int) Math.floor(z / raster);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            long q = hash(gx + dx, gz + dz, 0x4D415353L);
            if (eins(q, 0) > menge) continue;
            double px = (gx + dx + 0.2 + 0.6 * eins(q, 16)) * raster, pz = (gz + dz + 0.2 + 0.6 * eins(q, 32)) * raster, gr = eins(q, 48);
            double rad = 26 + 88 * gr * gr, ho = 22 + 78 * gr;
            long p = UniverseId.mix(q);
            double wi = eins(p, 0) * StrictMath.PI, cw = StrictMath.cos(wi), sw = StrictMath.sin(wi), st = 1 + 0.8 * eins(p, 16);
            double u = ((x - px) * cw + (z - pz) * sw) / st, v = -(x - px) * sw + (z - pz) * cw;
            double w = Math.sqrt(u * u + v * v) / rad;
            if (w > 1.7) continue;
            w += 0.20 * fbm(b, x / 58, z / 58, 2) + 0.05 * e.getValue(x / 13, z / 13);
            if (w >= 1) {
                // Geröllfuß
                best = Math.max(best, 5 * glatt((1.22 - w) / 0.22));
                continue;
            }
            double kuppe = Math.sqrt(1 - w * w), flanke = glatt((1 - w) / 0.16);
            double furche = grat(e, x / 46 + 2, z / 46, 2);
            best = Math.max(best, 5 + ho * (0.5 * flanke + 0.5 * kuppe) * (1 - 0.42 * furche * furche * furche * glatt((1 - w) / 0.1)));
        }
        return best;
    }

    // ------------------------------------------------------------------ Erosion

    /**
     * Hebung gegen Wasser: das Verfahren von Braun und Willett (2013) auf einem Raster von 8 Blöcken. Gerechnet wird nur, wo
     * sich Berge heben, und erst, wenn jemand sie sieht oder betritt (zwei bis vier Sekunden).
     */
    interface Stelle {
        void rechne(double x, double z);

        double y();

        double hebung();

        boolean berg(double x, double z);
    }

    /**
     * @param halt    steiler als das wird kein Hang
     * @param kriechen Runden Hangkriechen am Ende: je mehr, desto runder
     */
    record Gestein(double halt, double haltRauh, int runden, double schub, double graben, int kriechen) {
    }

    private static final Gestein GEBIRGE_STEPPE = new Gestein(1.02, 0.35, 64, 11.8, 0.078, 2), GEBIRGE_WUESTE = new Gestein(1.5, 0.35, 34, 3.3, 0.05, 2);

    final class Gebirge {
        private final java.util.function.Supplier<Stelle> stelle;
        private final Gestein art;

        Gebirge(java.util.function.Supplier<Stelle> stelle, Gestein art) {
            this.stelle = stelle;
            this.art = art;
        }

        static final int W = 2 * R;
        final int n = groesse / W + 1;
        private volatile short[] delta;

        /** Um so viel liegt das Land hier höher als ohne Gebirge. */
        double unterschied(double x, double z) {
            short[] y = delta;
            if (y == null) synchronized (this) {
                if (delta == null) delta = rechnen();
                y = delta;
            }
            double gx = x / W, gz = z / W;
            int qx = Math.max(1, Math.min(n - 3, (int) gx)), qz = Math.max(1, Math.min(n - 3, (int) gz));
            double[] wx = gewichte(gx - qx), wz = gewichte(gz - qz);
            double v = 0;
            for (int j = 0; j < 4; j++) {
                int q = (qz + j - 1) * n + qx - 1;
                v += (y[q] * wx[0] + y[q + 1] * wx[1] + y[q + 2] * wx[2] + y[q + 3] * wx[3]) * wz[j];
            }
            return v / FEIN;
        }

        private short[] rechnen() {
            Stelle p = stelle.get();
            int[] nummer = new int[n * n];
            int zahl = 0;
            for (int iz = 0; iz < n; iz++) for (int ix = 0; ix < n; ix++) {
                int q = iz * n + ix;
                nummer[q] = p.berg(ix * W, iz * W) ? zahl++ : -1;
            }
            final int z = zahl;
            int[] wo = new int[z];
            for (int q = 0; q < nummer.length; q++) if (nummer[q] >= 0) wo[nummer[q]] = q;
            float[] start = new float[z], u = new float[z], halt = new float[z];
            // jede Zeile für sich: Auf mehreren Kernen geht das schneller und gibt trotzdem immer dasselbe
            IntStream.range(0, n).parallel().forEach(iz -> {
                Stelle k = stelle.get();
                for (int ix = 0; ix < n; ix++) {
                    int i = nummer[iz * n + ix];
                    if (i < 0) continue;
                    k.rechne(ix * W, iz * W);
                    start[i] = (float) k.y();
                    u[i] = (float) k.hebung();
                    // steiler hält der Fels nicht, in hartem Gestein etwas steiler
                    halt[i] = (float) (art.halt + art.haltRauh * b.getValue(ix / 22.0, iz / 22.0));
                }
            });
            final int[] nb = {-n - 1, -n, -n + 1, -1, 1, n - 1, n, n + 1};
            final double schraeg = W * StrictMath.sqrt(2);
            final double[] dist = {schraeg, W, schraeg, W, W, schraeg, W, schraeg};
            boolean[] fest = new boolean[z];
            int[] nachbar = new int[z * 8];
            // Jeder Punkt hat seine eigene leichte Vorliebe für eine Richtung, sonst laufen Täler und Grate im Achtermuster
            float[] laune = new float[z * 8];
            RandomSource zufall = RandomSource.create(UniverseId.mix(seed ^ 0x4C41554EL));
            for (int i = 0; i < z; i++) {
                int ix = wo[i] % n, iz = wo[i] / n;
                fest[i] = u[i] < 0.004f || ix == 0 || iz == 0 || ix == n - 1 || iz == n - 1;
                for (int j = 0; j < 8; j++) {
                    laune[i * 8 + j] = 0.72f + 0.56f * zufall.nextFloat();
                    nachbar[i * 8 + j] = fest[i] ? i : nummer[wo[i] + nb[j]];
                }
                if (!fest[i]) for (int j = 0; j < 8; j++) if (nachbar[i * 8 + j] < 0) nachbar[i * 8 + j] = i;
            }
            float[] y = start.clone(), flaeche = new float[z];
            int[] ziel = new int[z], stapel = new int[z], kopf = new int[z], naechster = new int[z];
            byte[] richtung = new byte[z];
            final int runden = art.runden;
            final double schub = art.schub, graben = art.graben;
            for (int runde = 0; runde < runden; runde++) {
                Arrays.fill(kopf, -1);
                for (int i = 0; i < z; i++) {
                    int best = i;
                    if (!fest[i]) {
                        double steil = 0;
                        for (int j = 0; j < 8; j++) {
                            int o = nachbar[i * 8 + j];
                            double s = (y[i] - y[o]) / dist[j] * laune[i * 8 + j];
                            if (s > steil) {
                                steil = s;
                                best = o;
                                richtung[i] = (byte) j;
                            }
                        }
                    }
                    ziel[i] = best;
                    if (best != i) {
                        naechster[i] = kopf[best];
                        kopf[best] = i;
                    }
                }
                // Reihenfolge: jeder Punkt nach seinem Abfluss
                int sp = 0;
                for (int i = 0; i < z; i++) if (ziel[i] == i) stapel[sp++] = i;
                for (int lesen = 0; lesen < sp; lesen++) for (int q = kopf[stapel[lesen]]; q >= 0; q = naechster[q]) stapel[sp++] = q;
                Arrays.fill(flaeche, 1);
                for (int i = sp - 1; i >= 0; i--) if (ziel[stapel[i]] != stapel[i]) flaeche[ziel[stapel[i]]] += flaeche[stapel[i]];
                for (int i = 0; i < sp; i++) {
                    int q = stapel[i], zi = ziel[q];
                    if (fest[q]) continue;
                    double neu = y[q] + schub * u[q];
                    if (zi != q) {
                        double l = dist[richtung[q]], k0 = graben * Math.sqrt(flaeche[q]) * W / l;
                        neu = (neu + k0 * y[zi]) / (1 + k0);
                        if (neu > y[zi] + halt[q] * l) neu = y[zi] + halt[q] * l;
                    }
                    y[q] = (float) neu;
                }
            }
            // Zwei Runden Hangkriechen runden die Kanten, die das Raster hinterlässt
            for (int runde = 0; runde < art.kriechen; runde++) {
                float[] v = y.clone();
                for (int i = 0; i < z; i++) {
                    if (fest[i]) continue;
                    int q = i * 8;
                    y[i] = 0.44f * v[i] + 0.10f * (v[nachbar[q + 1]] + v[nachbar[q + 3]] + v[nachbar[q + 4]] + v[nachbar[q + 6]])
                            + 0.04f * (v[nachbar[q]] + v[nachbar[q + 2]] + v[nachbar[q + 5]] + v[nachbar[q + 7]]);
                }
            }
            short[] aus = new short[n * n];
            for (int i = 0; i < z; i++) aus[wo[i]] = (short) Math.round((y[i] - start[i]) * FEIN);
            return aus;
        }
    }

    /** Kubische B-Splines: glatt, ohne Überschwingen. */
    private static double[] gewichte(double t) {
        double q = 1 - t;
        return new double[]{q * q * q / 6, (3 * t * t * t - 6 * t * t + 4) / 6, (3 * q * q * q - 6 * q * q + 4) / 6, t * t * t / 6};
    }

    // ------------------------------------------------------------------ Nachschlagen (Weltkoordinaten)

    static double misch(double a, double b, double c, double d, double tx, double tz) {
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    /** Liest Höhe (0), Fels (1) oder Dünen (2). */
    private double lesen(int was, double wx, double wz) {
        double x = Math.max(0, Math.min(groesse - 0.001, wx - x0)), z = Math.max(0, Math.min(groesse - 0.001, wz - z0));
        int sx = (int) x / STUECK, sz = (int) z / STUECK, n = STUECK / r + 1;
        Stueck s = stueck(sz * stuecke + sx);
        double gx = (x - sx * STUECK) / r, gz = (z - sz * STUECK) / r;
        int qx = (int) gx, qz = (int) gz, i = qz * n + qx;
        double tx = gx - qx, tz = gz - qz;
        if (was == 0) return misch(s.h[i], s.h[i + 1], s.h[i + n], s.h[i + n + 1], tx, tz) / FEIN;
        byte[] f = was == 1 ? s.fels : s.duene;
        return misch(f[i] & 255, f[i + 1] & 255, f[i + n] & 255, f[i + n + 1] & 255, tx, tz) / 255;
    }

    /** Höhe der Oberfläche, mit Dünen. */
    public double hoehe(double x, double z) {
        double y = lesen(0, x, z);
        if (steppe) return y;
        double w = lesen(2, x, z);
        return w < 0.01 ? y : y + w * duenen(x, z);
    }

    /** Anteil Fels: 1 im Gebirge, in Schluchtwänden und Felsmassiven, 0 in Gras und Sand. */
    public double fels(double x, double z) {
        return lesen(1, x, z);
    }

    /** Anteil der Dünen an dieser Stelle (in der Steppe: des Kiestals). */
    public double duenenAnteil(double x, double z) {
        return lesen(2, x, z);
    }

    public Ort ort(double x, double z) {
        // Die Grenze leicht ausfransen, damit man keinen Strich in der Landschaft sieht
        double px = x - x0 + 10 * b.getValue(x / 19, z / 19), pz = z - z0 + 10 * b.getValue(z / 19 + 33, x / 19), best = -1;
        Ort aus = null;
        for (int o = steppe ? S0 : W0, bis = steppe ? S1 : W1; o < bis; o++) {
            double w = glattLesen(gewicht[o], px, pz);
            if (w > best) {
                best = w;
                aus = ORTE[o];
                if (w > 0.5) break;
            }
        }
        return aus;
    }

    /** Abstand zur Mitte des Flusses (Steppe) oder des Trockentals (Wüste). */
    public double bettAbstand(double x, double z) {
        return steppe ? flussAbstand(x - x0, z - z0) : trockenAbstand(x - x0, z - z0);
    }

    public double bettBreite(double x, double z) {
        return steppe ? flussBreite(x - x0, z - z0) : 9;
    }

    /** Gefälle in Blöcken je Block. */
    public double steil(double x, double z) {
        double dx = hoehe(x + 3, z) - hoehe(x - 3, z), dz = hoehe(x, z + 3) - hoehe(x, z - 3);
        return Math.sqrt(dx * dx + dz * dz) / 6;
    }

    /**
     * Licht und Schatten der großen Formen, als Faktor auf die Farbe des Bodens (0,68 bis 1,14). Minecraft beleuchtet jede
     * waagrechte Fläche gleich hell, eine Düne aus dünnen Schichten sähe ohne das flach aus. In der Wüste kommt das Licht von
     * der Windseite, so liegt der steile Hang hinter dem Kamm im Schatten.
     */
    public float relief(double x, double z) {
        double dx = (hoehe(x + 2.5, z) - hoehe(x - 2.5, z)) / 5, dz = (hoehe(x, z + 2.5) - hoehe(x, z - 2.5)) / 5;
        double lx = steppe ? -0.62 : -windC * 0.8, lz = steppe ? 0.38 : -windS * 0.8, ly = 0.55;
        double v = (ly - dx * lx - dz * lz) / Math.sqrt(1 + dx * dx + dz * dz) / ly, k = steppe ? 0.34 : 0.45;
        return (float) Math.max(0.68, Math.min(1.14, 1 + k * (v - 1)));
    }

    /**
     * Dünen: lange Rücken quer zum Wind. Auf der Windseite steigen sie sanft und immer steiler bis zu einem scharfen Kamm,
     * dahinter rutscht der Sand in seinem natürlichen Winkel von gut 30 Grad ab.
     */
    private double duenen(double x, double z) {
        double u = x * windC + z * windS, v = -x * windS + z * windC;
        double q = (u + 74 * a.getValue(u / 760, v / 250) + 20 * b.getValue(u / 300, v / 88) + 3 * e.getValue(v / 27, u / 90)) / laenge;
        double i = Math.floor(q), t = q - i;
        double kamm = 0.34 + 0.66 * glatt(0.5 + 0.72 * c.getValue(v / 190, i * 3.71)), gross = 0.62 + 0.38 * glatt(0.5 + 0.8 * d.getValue(u / 620, v / 620));
        double hh = hoch * kamm * gross, lee = Math.max(0.12, hh / 0.64 / laenge), y;
        double p = t < 1 - lee ? t / (1 - lee) : (1 - t) / lee;
        if (t < 1 - lee) y = p * p * (1.55 - 0.55 * p);
        else y = p < 0.15 ? p * p / 0.3 : p - 0.075 + 0.075 * (p - 0.15) / 0.85;
        y *= hh;
        // kleine Dünen laufen schräg über die Windseite der großen
        double q2 = (u * 0.83 + v * 0.56 + 9 * b.getValue(u / 70, v / 70)) / 39, t2 = q2 - Math.floor(q2);
        double klein = t2 < 0.76 ? StrictMath.pow(t2 / 0.76, 1.4) : (1 - t2) / 0.24;
        double frei = t < 1 - lee ? glatt((1 - p) * 3) : 0;
        return y + 3.0 * klein * frei * (0.4 + 0.6 * glatt(0.5 + 0.8 * e.getValue(u / 160, v / 160)));
    }

    // ------------------------------------------------------------------ Boden

    /** Woraus die Oberfläche besteht. Generator und Fernsicht fragen dieselbe Regel, damit beide gleich aussehen. */
    public enum Boden { GRAS, ERDE, KIES, GEROELL, FELS, SCHNEE, SAND, WASSER, MOOR }

    /** @param y Höhe der Oberfläche, {@code s} Gefälle ({@link #steil}) */
    public Boden boden(double x, double z, double y, double s, Ort o) {
        double n = b.getValue(x / 15, z / 15), g = d.getValue(x / 85, z / 85), berg = fels(x, z);
        if (!steppe) {
            if (berg < 0.3) return Boden.SAND;
            // Auf flachen Stellen liegt Flugsand, Wände und Stufen sind blanker Fels
            return s > 0.5 + 0.2 * n || g + 0.5 * n > 0.25 ? Boden.FELS : Boden.SAND;
        }
        if (y < spiegel - 0.05) return Boden.WASSER;
        double kies = duenenAnteil(x, z), bett = bettAbstand(x, z) - bettBreite(x, z);
        if (y < spiegel + 3.4 && bett < 1.5 + 2 * n + 30 * kies * (0.8 + 0.3 * g)) return Boden.KIES;
        if (berg > 0.25 && s < 1.3 + 0.2 * n && y > spiegel + 132 + 30 * g + 8 * n + 34 * Math.max(0, s - 0.55)) return Boden.SCHNEE;
        if (s > 0.92 + 0.2 * n) return Boden.FELS;
        if (berg > 0.3 && s > 0.7 + 0.16 * n) return Boden.GEROELL;
        switch (o) {
            case KIESTAL -> {
                // Schneereste in Streifen, vor allem oben und im Windschatten
                double u = x * windC + z * windS, v = -x * windS + z * windC;
                double r = b.getValue(u / 58, v / 17) + 0.5 * e.getValue(u / 21, v / 9) + 0.5 * g;
                if (r > 1.02 - 0.55 * glatt((y - spiegel - 12) / 70)) return Boden.SCHNEE;
            }
            case JURTENEBENE -> {
                if (b.getValue(x / 120, z / 17) + 0.35 * n > 0.72) return Boden.ERDE;
            }
            case FELSGRAS -> {
                if (g * 0.5 + n > 1.02) return Boden.FELS;
            }
            default -> {
            }
        }
        return Boden.GRAS;
    }

    /** Langsames Rauschen für Flecken im Bewuchs, von -1 bis 1. */
    public double flecken(double x, double z, double weit) {
        return e.getValue(x / weit + 71, z / weit - 13);
    }
}
