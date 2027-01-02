package dev.riftverse.universe.weite;

import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.Arrays;

/**
 * Die große Form von Steppe und Doppelsonnen-Wüste: eine Höhenkarte für das ganze Universum (4096 × 4096 Blöcke, ein Wert
 * je 4 Blöcke), einmal berechnet und dann nur noch nachgeschlagen.
 * <ul>
 *     <li><b>Orte:</b> jede der beiden Welten ist eine Überkategorie mit eigenen Unterbiomen ({@link Ort}). Die Steppe hat
 *     Tiefland in der Mitte, Hochland darum und echte Berge am Rand, zu denen man hingehen kann.</li>
 *     <li><b>Erosion:</b> Berge heben sich, während Wasser sie abträgt: Jeder Punkt gibt sein Wasser an den tiefsten Nachbarn
 *     weiter, und je mehr durch einen Punkt läuft, desto tiefer gräbt es sich ein. So entstehen verzweigte Täler, Grate
 *     und Schutthänge statt Rauschhügel.</li>
 *     <li><b>Dünen</b> kommen beim Nachschlagen dazu, damit ihr Kamm auf den Block genau scharf ist.</li>
 * </ul>
 * Alles folgt allein aus der Universumsnummer. Deshalb kann auch der Client die ganze Landschaft ausrechnen und die Berge am
 * Horizont zeichnen, ohne dass dort Chunks geladen sind. Rechnet nur mit {@link StrictMath}, damit jeder Rechner auf
 * dasselbe Ergebnis kommt.
 */
public final class Landschaft {
    /** Blöcke je Rasterpunkt und Punkte je Seite. */
    public static final int R = 4, N = Multiverse.CELL / R + 1;
    /** Orte stehen in einem gröberen Raster. */
    private static final int G = 16, M = Multiverse.CELL / G + 1;

    /** Unterbiome. Die ersten acht gehören zur Steppe, die übrigen zur Wüste. */
    public enum Ort {
        JURTENEBENE("steppe_jurtenebene"), GOLDSTEPPE("steppe_goldsteppe"), GRASMEER("steppe_grasmeer"), GOLDHUEGEL("steppe_goldhuegel"),
        KIESTAL("steppe_kiestal"), FELSGRAS("steppe_felsgras"), BERGWIESE("steppe_bergwiese"), GEBIRGE("steppe_gebirge"),
        DUENENMEER("wueste_duenenmeer"), RIPPELSAND("wueste_rippelsand"), SCHLUCHT("wueste_schlucht"), ROTE_EBENE("wueste_rote_ebene"), WADI("wueste_wadi"),
        /** Kein eigener Platz auf der Karte: liegt selten in einem Trockental (siehe {@link WeitePlan#oasen}). */
        OASE("wueste_oase");

        public final String biom;

        Ort(String biom) {
            this.biom = biom;
        }

        public boolean steppe() {
            return ordinal() <= GEBIRGE.ordinal();
        }

        public boolean tiefland() {
            return ordinal() <= GOLDHUEGEL.ordinal();
        }
    }

    private static final Ort[] ORTE = Ort.values();
    private static final int S0 = 0, S1 = 8, W0 = 8, W1 = 13;

    public final boolean steppe;
    /** Grundhöhe der Ebenen und Wasserspiegel der Flüsse. */
    public final double grund, spiegel;
    private final int x0, z0;
    private final long seed;
    private final double windC, windS, laenge, hoch;
    private final float[] h = new float[N * N];
    /** Anteil Fels (0 bis 1) und Anteil der Dünen, je Rasterpunkt als Byte. */
    private final byte[] fels = new byte[N * N], duene = new byte[N * N];
    private final byte[] ort = new byte[M * M];
    private final SimplexNoise a, b, c, d, e, f, k;

    /** Dauert ein bis zwei Sekunden und braucht danach rund 7 MB. */
    public Landschaft(UniverseType typ, long seed, int mitteX, int mitteZ, double grund, double wind, double weite, double hoehe) {
        this.steppe = typ == UniverseType.STEPPE;
        this.seed = seed;
        this.grund = grund;
        this.spiegel = grund - 4;
        this.x0 = mitteX - Multiverse.CELL / 2;
        this.z0 = mitteZ - Multiverse.CELL / 2;
        this.windC = StrictMath.cos(wind);
        this.windS = StrictMath.sin(wind);
        this.laenge = 152 + 40 * weite;
        this.hoch = this.laenge * 0.232 * (0.85 + 0.15 * hoehe);
        RandomSource r = RandomSource.create(UniverseId.mix(seed ^ 0x4C414E4453434846L));
        a = new SimplexNoise(r);
        b = new SimplexNoise(r);
        c = new SimplexNoise(r);
        d = new SimplexNoise(r);
        e = new SimplexNoise(r);
        f = new SimplexNoise(r);
        k = new SimplexNoise(r);
        bauen();
    }

    // ------------------------------------------------------------------ Hilfen

    static double glatt(double t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return t * t * (3 - 2 * t);
    }

    private static double quadrat(double v) {
        return v * v;
    }

    private static double fbm(SimplexNoise n, double x, double z, int oktaven) {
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

    private static double grat(SimplexNoise n, double x, double z, int oktaven) {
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

    private long hash(long p, long q, long salz) {
        return UniverseId.mix(seed ^ (p * 0x9E3779B97F4A7C15L) ^ (q * 0xC2B2AE3D27D4EB4FL) ^ salz);
    }

    private static double eins(long h, int v) {
        return ((h >>> v) & 0xFFFF) / 65535.0;
    }

    // ------------------------------------------------------------------ Aufbau

    private void bauen() {
        float[][] gewicht = orte();
        int von = steppe ? S0 : W0, bis = steppe ? S1 : W1;
        float[] hebung = new float[N * N];
        double[] w = new double[ORTE.length];
        for (int iz = 0; iz < N; iz++) {
            for (int ix = 0; ix < N; ix++) {
                int i = iz * N + ix;
                double x = ix * R, z = iz * R;
                double gx = Math.min(x / G, M - 1.001), gz = Math.min(z / G, M - 1.001);
                int qx = (int) gx, qz = (int) gz;
                double tx = gx - qx, tz = gz - qz, summe = 0;
                for (int o = von; o < bis; o++) {
                    float[] g = gewicht[o];
                    int j = qz * M + qx;
                    w[o] = (g[j] * (1 - tx) + g[j + 1] * tx) * (1 - tz) + (g[j + M] * (1 - tx) + g[j + M + 1] * tx) * tz;
                }
                if (!steppe) {
                    // Die Hochfläche bricht an ihrem Rand steil ab
                    int s = Ort.SCHLUCHT.ordinal();
                    w[s] = glatt((w[s] + 0.10 * b.getValue(x / 60, z / 60) - 0.36) / 0.24);
                }
                for (int o = von; o < bis; o++) summe += w[o];
                double y = 0;
                for (int o = von; o < bis; o++) {
                    w[o] /= summe;
                    if (w[o] > 0.004) y += w[o] * form(ORTE[o], x, z);
                }
                double rand = randnaehe(x, z);
                if (steppe) {
                    double berg = w[Ort.GEBIRGE.ordinal()];
                    double fl = flussAbstand(x, z), fb = flussBreite(x, z), kies = w[Ort.KIESTAL.ordinal()];
                    // je höher das Land, desto weiter laufen die Hänge zum Fluss hin aus
                    double u = glatt((fl - fb - 20 * kies) / (58 + 30 * kies + 110 * berg + 2.4 * Math.max(0, y - spiegel - 9)));
                    double ufer = spiegel + 0.5 + Math.min(1.5, Math.max(0, fl - fb) * (0.3 - 0.24 * kies));
                    y = ufer + (Math.max(y, spiegel + 2.5) - ufer) * u;
                    if (fl < fb) y = spiegel - 0.6 - (2.6 - 1.4 * kies) * (1 - (fl / fb) * (fl / fb)) + kies * 1.5 * glatt(b.getValue(x / 17, z / 17) * 2 - 0.1);
                    hebung[i] = (float) (glatt((berg - 0.12) / 0.8) * (0.42 + 0.58 * glatt(0.5 + 0.75 * fbm(a, x / 620 + 9, z / 620, 2))) * (0.25 + 0.75 * u));
                    fels[i] = (byte) (255 * berg);
                    duene[i] = (byte) (255 * kies);
                } else {
                    double s = w[Ort.SCHLUCHT.ordinal()], rot = w[Ort.ROTE_EBENE.ordinal()], wadi = w[Ort.WADI.ordinal()];
                    double massiv = rot > 0.02 ? massiv(x, z, 0.62) * glatt(rot * 1.6 - 0.3) : 0;
                    double rip = w[Ort.RIPPELSAND.ordinal()];
                    if (rip > 0.02) massiv = Math.max(massiv, massiv(x, z, 0.3) * glatt(rip * 1.6 - 0.3));
                    y += massiv;
                    hebung[i] = (float) (rand * (0.35 + 0.65 * glatt(0.5 + 0.9 * fbm(a, x / 520 + 9, z / 520, 2))));
                    double stein = Math.max(Math.max(glatt(s * 2.5), glatt(massiv / 5)), glatt(rand * 3));
                    fels[i] = (byte) (255 * stein);
                    double du = w[Ort.DUENENMEER.ordinal()] + 0.24 * w[Ort.RIPPELSAND.ordinal()] + 0.2 * wadi * glatt((trockenAbstand(x, z) - 26) / 60);
                    duene[i] = (byte) (255 * Math.min(1, du * (1 - glatt(stein * 1.5)) * (1 - glatt(rand * 4))));
                }
                h[i] = (float) y;
            }
        }
        erosion(hebung);
    }

    /** Verteilt die Orte und verwischt ihre Grenzen zu Gewichten. */
    private float[][] orte() {
        int von = steppe ? S0 : W0, bis = steppe ? S1 : W1;
        float[][] g = new float[ORTE.length][];
        for (int o = von; o < bis; o++) g[o] = new float[M * M];
        for (int iz = 0; iz < M; iz++) {
            for (int ix = 0; ix < M; ix++) {
                double x = ix * G, z = iz * G;
                Ort o = steppe ? steppenOrt(x, z) : wuestenOrt(x, z);
                ort[iz * M + ix] = (byte) o.ordinal();
                g[o.ordinal()][iz * M + ix] = 1;
            }
        }
        for (int o = von; o < bis; o++) for (int i = 0; i < 3; i++) g[o] = weich(g[o], 3);
        return g;
    }

    private static float[] weich(float[] q, int r) {
        float[] t = new float[q.length], z = new float[q.length];
        for (int lauf = 0; lauf < 2; lauf++) {
            float[] aus = lauf == 0 ? q : t, in = lauf == 0 ? t : z;
            int s = lauf == 0 ? 1 : M, q2 = lauf == 0 ? M : 1;
            for (int i = 0; i < M; i++) {
                float sum = 0;
                for (int j = -r; j <= r; j++) sum += aus[i * q2 + Math.max(0, j) * s];
                for (int j = 0; j < M; j++) {
                    in[i * q2 + j * s] = sum / (2 * r + 1);
                    sum += aus[i * q2 + Math.min(M - 1, j + r + 1) * s] - aus[i * q2 + Math.max(0, j - r) * s];
                }
            }
        }
        return z;
    }

    private double mitte(double x, double z) {
        double dx = x - Multiverse.CELL / 2.0, dz = z - Multiverse.CELL / 2.0;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Nächster Kern einer verbogenen Zellkarte, als Nummer seiner Zelle: 0 ist die Ankunft. Die Nummern sind so verteilt, dass
     * benachbarte Zellen modulo 3, 4 und 5 verschieden sind. So liegen nie zwei gleiche Orte nebeneinander, und jeder kommt vor.
     */
    private int kern(double x, double z, double groesse) {
        double wx = x + groesse * 0.28 * fbm(c, x / groesse, z / groesse, 2), wz = z + groesse * 0.28 * fbm(c, x / groesse + 40, z / groesse - 17, 2);
        double m = Multiverse.CELL / 2.0;
        int gx = (int) Math.floor((wx - m) / groesse + 0.5), gz = (int) Math.floor((wz - m) / groesse + 0.5);
        double best = Double.MAX_VALUE;
        int aus = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            int qx = gx + dx, qz = gz + dz;
            long q = hash(qx, qz, 0x4B45524EL);
            boolean heim = qx == 0 && qz == 0;
            double px = m + (qx + (heim ? 0 : 0.7 * (eins(q, 0) - 0.5))) * groesse, pz = m + (qz + (heim ? 0 : 0.7 * (eins(q, 16) - 0.5))) * groesse;
            double w = (wx - px) * (wx - px) + (wz - pz) * (wz - pz);
            if (w < best) {
                best = w;
                aus = qx + 2 * qz;
            }
        }
        return aus;
    }

    private Ort steppenOrt(double x, double z) {
        double r = mitte(x, z) + 300 * fbm(d, x / 900, z / 900, 2);
        if (r > 1290) return Ort.GEBIRGE;
        int q = kern(x, z, 540), dreh = (int) Math.floorMod(hash(1, 2, 0x4F5254L), 6L);
        if (r > 760) return new Ort[]{Ort.KIESTAL, Ort.FELSGRAS, Ort.BERGWIESE}[Math.floorMod(q + dreh, 3)];
        // Die Ankunft liegt immer im Gras, in Sichtweite eines Lagers
        boolean gold = (seed & 1) == 0;
        Ort[] tief = {gold ? Ort.GOLDSTEPPE : Ort.JURTENEBENE, Ort.GRASMEER, gold ? Ort.JURTENEBENE : Ort.GOLDSTEPPE, Ort.GOLDHUEGEL};
        return tief[Math.floorMod((dreh & 1) == 0 ? q : -q, 4)];
    }

    private Ort wuestenOrt(double x, double z) {
        // Rund um das Dünenmeer der Ankunft liegen die vier anderen Landschaften
        int q = kern(x, z, 640), dreh = (int) Math.floorMod(hash(1, 2, 0x4F5254L), 4L);
        int k = Math.floorMod(q, 5);
        return k == 0 ? Ort.DUENENMEER : new Ort[]{Ort.RIPPELSAND, Ort.SCHLUCHT, Ort.ROTE_EBENE, Ort.WADI}[(k - 1 + dreh) % 4];
    }

    /** 0 im Inneren, 1 am Rand des Universums: Dort heben sich in beiden Welten Berge. */
    private double randnaehe(double x, double z) {
        double r = mitte(x, z) + 230 * fbm(d, x / 800, z / 800, 2);
        return glatt((r - 1480) / 420);
    }

    /** Die Form eines Ortes, noch ohne Flüsse, Dünen und Erosion. */
    private double form(Ort o, double x, double z) {
        return switch (o) {
            case JURTENEBENE -> spiegel + 5 + 3.2 * fbm(a, x / 300, z / 300, 2) + 0.5 * b.getValue(x / 40, z / 40);
            case GOLDSTEPPE -> spiegel + 8 + 9 * fbm(a, x / 360, z / 360, 3) + 0.6 * b.getValue(x / 44, z / 44);
            case GRASMEER -> spiegel + 6 + 5 * fbm(a, x / 420, z / 420, 2);
            case GOLDHUEGEL -> {
                double v = glatt(0.5 + 0.8 * fbm(a, x / 300 + 3, z / 300, 2));
                yield spiegel + 7 + 40 * v * v + 3.5 * v * grat(e, x / 90, z / 90, 2);
            }
            case KIESTAL -> spiegel + 4 + 92 * quadrat(0.15 + 0.85 * grat(a, x / 620 + 5, z / 620, 3)) + 2 * b.getValue(x / 50, z / 50);
            case FELSGRAS -> spiegel + 24 + 17 * fbm(a, x / 330 + 8, z / 330, 3) + 1.5 * b.getValue(x / 30, z / 30);
            case BERGWIESE -> {
                double v = glatt(0.5 + 0.75 * fbm(a, x / 470 - 4, z / 470, 2));
                yield spiegel + 9 + 74 * v;
            }
            case GEBIRGE -> spiegel + 34 + 26 * fbm(a, x / 380 - 9, z / 380, 3);
            case DUENENMEER -> grund + 1 + 5 * fbm(a, x / 640, z / 640, 2);
            case RIPPELSAND -> grund + 1 + 6 * fbm(a, x / 420 + 4, z / 420, 2);
            case SCHLUCHT -> schlucht(x, z);
            case ROTE_EBENE -> grund + 1 + 1.6 * fbm(a, x / 300 - 6, z / 300, 2);
            case WADI, OASE -> {
                double v = trockenAbstand(x, z), tief = grund - 2.5 + 0.8 * b.getValue(x / 30, z / 30);
                double ufer = grund + 7 + 9 * fbm(a, x / 210 + 7, z / 210, 2);
                yield tief + Math.max(0, ufer - tief) * glatt((v - 9) / (17 + 12 * (0.5 + 0.5 * b.getValue(x / 70, z / 70))));
            }
        };
    }

    // ------------------------------------------------------------------ Flüsse, Schluchten, Felsen

    private static double abstand(SimplexNoise n, SimplexNoise warp, double x, double z, double weit, double biegen, double bw) {
        double v = linie(n, warp, x, z, weit, biegen, bw);
        double gx = (linie(n, warp, x + 6, z, weit, biegen, bw) - v) / 6, gz = (linie(n, warp, x, z + 6, weit, biegen, bw) - v) / 6;
        // wo das Feld flach ist, käme sonst ein viel zu großer Abstand heraus, und mitten im Tal stünde ein Hügel
        return Math.abs(v) / Math.max(Math.sqrt(gx * gx + gz * gz), 1.15 / weit);
    }

    private static double linie(SimplexNoise n, SimplexNoise warp, double x, double z, double weit, double biegen, double bw) {
        double wx = x + biegen * warp.getValue(x / bw, z / bw), wz = z + biegen * warp.getValue(z / bw + 9.3, x / bw);
        return n.getValue(wx / weit, wz / weit);
    }

    /** Abstand zur Flussmitte (Steppe), im Koordinatensystem der Karte. */
    private double flussAbstand(double x, double z) {
        return abstand(k, b, x, z, 980, 84, 270);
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

    private static final int E = N / 2 + 1;

    /** Hebung gegen Wasser: das Verfahren von Braun und Willett (2013), auf halber Auflösung. */
    private void erosion(float[] hebung) {
        int n = E * E;
        float[] y = new float[n], u = new float[n], start = new float[n];
        boolean[] fest = new boolean[n];
        for (int iz = 0; iz < E; iz++) for (int ix = 0; ix < E; ix++) {
            int i = iz * E + ix, q = iz * 2 * N + ix * 2;
            start[i] = y[i] = h[q];
            u[i] = hebung[q];
            fest[i] = u[i] < 0.004f || ix == 0 || iz == 0 || ix == E - 1 || iz == E - 1;
        }
        // Jeder Punkt hat seine eigene leichte Vorliebe für eine Richtung, sonst laufen Täler und Grate im Achtermuster
        float[] laune = new float[n * 8];
        RandomSource zufall = RandomSource.create(UniverseId.mix(seed ^ 0x4C41554EL));
        for (int i = 0; i < laune.length; i++) laune[i] = 0.72f + 0.56f * zufall.nextFloat();
        int[] ziel = new int[n], stapel = new int[n], kopf = new int[n], naechster = new int[n];
        float[] flaeche = new float[n];
        final int runden = steppe ? 64 : 34;
        final double schub = steppe ? 11.5 : 3.3, graben = steppe ? 0.078 : 0.05, weit = R * 2;
        final double[] dist = {weit * StrictMath.sqrt(2), weit, weit * StrictMath.sqrt(2), weit, weit, weit * StrictMath.sqrt(2), weit, weit * StrictMath.sqrt(2)};
        final int[] nb = {-E - 1, -E, -E + 1, -1, 1, E - 1, E, E + 1};
        for (int runde = 0; runde < runden; runde++) {
            Arrays.fill(kopf, -1);
            for (int iz = 0; iz < E; iz++) for (int ix = 0; ix < E; ix++) {
                int i = iz * E + ix, best = i;
                if (!fest[i] && ix > 0 && iz > 0 && ix < E - 1 && iz < E - 1) {
                    double steil = 0;
                    for (int j = 0; j < 8; j++) {
                        double s = (y[i] - y[i + nb[j]]) / dist[j] * laune[i * 8 + j];
                        if (s > steil) {
                            steil = s;
                            best = i + nb[j];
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
            for (int i = 0; i < n; i++) if (ziel[i] == i) stapel[sp++] = i;
            for (int lesen = 0; lesen < sp; lesen++) for (int q = kopf[stapel[lesen]]; q >= 0; q = naechster[q]) stapel[sp++] = q;
            Arrays.fill(flaeche, 1);
            for (int i = sp - 1; i >= 0; i--) if (ziel[stapel[i]] != stapel[i]) flaeche[ziel[stapel[i]]] += flaeche[stapel[i]];
            for (int i = 0; i < sp; i++) {
                int q = stapel[i], zi = ziel[q];
                if (fest[q]) continue;
                double neu = y[q] + schub * u[q];
                if (zi != q) {
                    int ab = Math.abs(zi - q);
                    double l = ab == 1 || ab == E ? weit : weit * 1.41421356, k0 = graben * Math.sqrt(flaeche[q]) * weit / l;
                    neu = (neu + k0 * y[zi]) / (1 + k0);
                    // Schutthang: steiler hält der Fels nicht, in hartem Gestein etwas steiler
                    double max = (steppe ? 1.02 : 1.5) + 0.35 * b.getValue((q % E) / 22.0, (q / E) / 22.0);
                    if (neu > y[zi] + max * l) neu = y[zi] + max * l;
                }
                y[q] = (float) neu;
            }
        }
        // Zwei Runden Hangkriechen runden die Kanten, die das Raster hinterlässt
        for (int runde = 0; runde < 2; runde++) {
            float[] v = y.clone();
            for (int iz = 1; iz < E - 1; iz++) for (int ix = 1; ix < E - 1; ix++) {
                int i = iz * E + ix;
                if (!fest[i]) y[i] = 0.44f * v[i] + 0.10f * (v[i - 1] + v[i + 1] + v[i - E] + v[i + E]) + 0.04f * (v[i - E - 1] + v[i - E + 1] + v[i + E - 1] + v[i + E + 1]);
            }
        }
        // Unterschied zurück auf das feine Raster, dazu Rippen und Rinnen im Fels
        for (int iz = 0; iz < N; iz++) for (int ix = 0; ix < N; ix++) {
            int q = iz * N + ix;
            if (hebung[q] <= 0) continue;
            double gx = ix / 2.0, gz = iz / 2.0;
            double delta = kubisch(y, start, gx, gz);
            double x = ix * R, z = iz * R, t = glatt(delta / 60);
            h[q] += delta + t * (steppe ? 9 : 5) * (grat(e, x / 74, z / 74, 3) - 0.45);
        }
    }

    private static double kubisch(float[] y, float[] s, double gx, double gz) {
        int qx = Math.max(1, Math.min(E - 3, (int) gx)), qz = Math.max(1, Math.min(E - 3, (int) gz));
        double tx = gx - qx, tz = gz - qz, v = 0;
        double[] wx = gewichte(tx), wz = gewichte(tz);
        for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i++) {
            int q = (qz + j - 1) * E + qx + i - 1;
            v += (y[q] - s[q]) * wx[i] * wz[j];
        }
        return v;
    }

    /** Kubische B-Splines: glatt, ohne Überschwingen. */
    private static double[] gewichte(double t) {
        double q = 1 - t;
        return new double[]{q * q * q / 6, (3 * t * t * t - 6 * t * t + 4) / 6, (3 * q * q * q - 6 * q * q + 4) / 6, t * t * t / 6};
    }

    // ------------------------------------------------------------------ Nachschlagen (Weltkoordinaten)

    private double lesen(float[] feld, double wx, double wz) {
        double gx = Math.max(0, Math.min(N - 1.001, (wx - x0) / R)), gz = Math.max(0, Math.min(N - 1.001, (wz - z0) / R));
        int qx = (int) gx, qz = (int) gz, i = qz * N + qx;
        double tx = gx - qx, tz = gz - qz;
        return (feld[i] * (1 - tx) + feld[i + 1] * tx) * (1 - tz) + (feld[i + N] * (1 - tx) + feld[i + N + 1] * tx) * tz;
    }

    private double lesen(byte[] feld, double wx, double wz) {
        double gx = Math.max(0, Math.min(N - 1.001, (wx - x0) / R)), gz = Math.max(0, Math.min(N - 1.001, (wz - z0) / R));
        int qx = (int) gx, qz = (int) gz, i = qz * N + qx;
        double tx = gx - qx, tz = gz - qz;
        return (((feld[i] & 255) * (1 - tx) + (feld[i + 1] & 255) * tx) * (1 - tz) + ((feld[i + N] & 255) * (1 - tx) + (feld[i + N + 1] & 255) * tx) * tz) / 255;
    }

    /** Höhe der Oberfläche, mit Dünen. */
    public double hoehe(double x, double z) {
        double y = lesen(h, x, z);
        if (steppe) return y;
        double w = lesen(duene, x, z);
        return w < 0.01 ? y : y + w * duenen(x, z);
    }

    /** Anteil Fels: 1 im Gebirge, in Schluchtwänden und Felsmassiven, 0 in Gras und Sand. */
    public double fels(double x, double z) {
        return lesen(fels, x, z);
    }

    /** Anteil der Dünen an dieser Stelle (in der Steppe: des Kiestals). */
    public double duenenAnteil(double x, double z) {
        return lesen(duene, x, z);
    }

    public Ort ort(double x, double z) {
        // Die Grenze leicht ausfransen, damit sie nicht im Raster verläuft
        double qx = (x - x0 + 9 * b.getValue(x / 19, z / 19)) / G + 0.5, qz = (z - z0 + 9 * b.getValue(z / 19 + 33, x / 19)) / G + 0.5;
        int gx = (int) Math.max(0, Math.min(M - 1, qx)), gz = (int) Math.max(0, Math.min(M - 1, qz));
        return ORTE[ort[gz * M + gx]];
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
    public enum Boden { GRAS, ERDE, KIES, GEROELL, FELS, SCHNEE, SAND, WASSER }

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
