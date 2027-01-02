package dev.riftverse.universe.weite;

import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.Gelaende;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Die Irische Klippenwelt (Meilenstein 14d): große und kleine grüne Inseln in einem kalten Meer, gut 40 % Wasser.
 * <p>
 * Grundlage ist der <b>Abstand zur Küste</b> ({@link #kueste}): positiv an Land, negativ im Meer. Eine Klippe ist der Ort, an dem
 * dieser Abstand null wird und das Land dahinter hoch liegt. So stehen die Wände wirklich senkrecht, und Gesteinslagen,
 * Überhänge und Brandungshöhlen lassen sich im Abstand ausdrücken statt in der Höhe ({@link #spalte}).
 * <p>
 * Dazu kommen Einzelformen, die aus Formeln bestehen: Leuchtturmkaps, Mönchsinseln, Tafelberge und Felsnadeln mit Bögen.
 * Alles folgt aus der Universumsnummer und wird nur mit {@link StrictMath} und Rauschen gerechnet.
 */
public final class Klippenland extends Landschaft {
    /** Anteil Land an der ganzen Welt. */
    private static final double LAND = 0.52;
    /** Raster der Küstenentfernung. */
    private static final int C = 8;
    private static final int KL = 0, WE = 1, HE = 2, BA = 3, NE = 4;
    private static final Ort[] ORTE = {Ort.HOCHKLIPPE, Ort.WEIDELAND, Ort.HECKENLAND, Ort.BACHTAL, Ort.NEBELBERGE};
    private static final double[] ANTEIL = {0.27, 0.22, 0.20, 0.14, 0.17};
    /** Grasige Rücken statt Felszacken: Erosion mit sanften Hängen und viel Hangkriechen. */
    private static final Gestein GRASBERGE = new Gestein(0.82, 0.22, 46, 7.4, 0.062, 7);

    /** Landzunge mit Leuchtturm; {@code nx, nz} zeigt aufs Meer hinaus, {@code x, z} ist die Wurzel an der Küste (Weltkoordinaten). */
    public record Kap(double x, double z, double nx, double nz, double laenge, double hoehe, long seed) {
        public double spitzeX() {
            return x + nx * (laenge - 24);
        }

        public double spitzeZ() {
            return z + nz * (laenge - 24);
        }
    }

    /** Steile Insel mit Bienenkorbhütten auf einer Terrasse und einer Treppe vom Ufer hinauf. */
    public record Moenchsinsel(double x, double z, double r, double hoehe, double tx, double tz, double terrasse, double[] wegX, double[] wegZ, double[] wegY, long seed) {
    }

    /** Tafelberg im Heckenland. */
    public record Tafelberg(double x, double z, double rx, double rz, double cos, double sin, double hoehe, long seed) {
    }

    /**
     * Fels im Meer.
     *
     * @param art 0 Keil mit Zacken, 1 Nadel, 2 Bogen, 3 flache Schäre
     */
    public record Nadel(int art, double x, double z, double rx, double rz, double cos, double sin, double hoehe, double bogen, long seed) {
    }

    private final float[] abstand;
    private final int cn;
    private final char[][] gewichte = new char[5][];
    private final Gebirge berge;
    public final List<Kap> kaps = new ArrayList<>();
    public final List<Moenchsinsel> inseln = new ArrayList<>();
    public final List<Tafelberg> tafeln = new ArrayList<>();
    private final Map<Long, Optional<Nadel>> nadeln;
    private final ImprovedNoise r1, r2;
    private final AtomicReferenceArray<Stueck> karte;
    private final Object[] schloss = new Object[16];
    private final int raster;
    private volatile Klippenland grob;

    private record Stueck(short[] kueste, short[] land) {
    }

    Klippenland(long seed, int mitteX, int mitteZ, double grund) {
        super(UniverseType.KLIPPEN, seed, mitteX, mitteZ, grund, R);
        this.raster = R;
        RandomSource z = RandomSource.create(UniverseId.mix(seed ^ 0x4B4C4950L));
        r1 = new ImprovedNoise(z);
        r2 = new ImprovedNoise(z);
        karte = new AtomicReferenceArray<>(stuecke * stuecke);
        Arrays.setAll(schloss, i -> new Object());
        nadeln = new ConcurrentHashMap<>();
        cn = groesse / C + 1;
        abstand = kuestenKarte();
        orte();
        moenchsinselnSetzen();
        berge = new Gebirge(Hang::new, GRASBERGE);
    }

    private Klippenland(Klippenland l, int mitteX, int mitteZ) {
        super(UniverseType.KLIPPEN, l.seed, mitteX, mitteZ, l.grund, FERN);
        this.raster = FERN;
        r1 = l.r1;
        r2 = l.r2;
        karte = new AtomicReferenceArray<>(stuecke * stuecke);
        Arrays.setAll(schloss, i -> new Object());
        nadeln = l.nadeln;
        cn = l.cn;
        abstand = l.abstand;
        for (int i = 0; i < 5; i++) gewichte[i] = l.gewichte[i];
        kaps.addAll(l.kaps);
        inseln.addAll(l.inseln);
        tafeln.addAll(l.tafeln);
        berge = l.berge;
        grob = this;
    }

    @Override
    public Landschaft fern() {
        Klippenland g = grob;
        if (g == null) synchronized (this) {
            g = grob;
            if (g == null) grob = g = new Klippenland(this, x0 + groesse / 2, z0 + groesse / 2);
        }
        return g;
    }

    /** Ecke des Universums in Weltkoordinaten. Tafelberge stehen in Kartenkoordinaten, alles andere in denen der Welt. */
    public int minX() {
        return x0;
    }

    public int minZ() {
        return z0;
    }

    // ------------------------------------------------------------------ Land und Meer

    /** Eine Insel, bevor Buchten hineingeschnitten werden: eine verbogene Ellipse. {@code sund} ist ihr halber Abstand zu Nachbarn. */
    private record Umriss(double x, double z, double r, double cos, double sin, double streck, double sund) {
    }

    /**
     * Verteilt die Inseln (Davids Wunsch: wirklich Inseln, kein zerschnittenes Festland): eine große in der Mitte, auf der man
     * ankommt, ringsum sechs bis acht weitere und in den Lücken viele kleine.
     */
    private List<Umriss> umrisse() {
        List<Umriss> out = new ArrayList<>();
        double h = groesse / 2.0;
        long q = hash(1, 2, 0x554D524953L);
        out.add(umriss(h + 300 * (eins(q, 0) - 0.5), h + 300 * (eins(q, 16) - 0.5), 1500 + 350 * eins(q, 32), 210, UniverseId.mix(q)));
        for (int i = 0; i < 900; i++) {
            long p = hash(i, 9, 0x494E53L), w = UniverseId.mix(p);
            boolean gross = i < 420;
            double x = (0.13 + 0.74 * eins(p, 0)) * groesse, z = (0.13 + 0.74 * eins(p, 16)) * groesse;
            double r = gross ? (i < 200 ? 1250 : 850) + 400 * eins(p, 32) : 170 + 330 * eins(p, 32) * eins(p, 32);
            boolean frei = true;
            for (Umriss u : out) frei &= Math.hypot(u.x - x, u.z - z) > (gross ? 0.86 : 1.06) * (u.r + r) + (gross ? 330 : 240);
            if (frei) out.add(umriss(x, z, r, gross ? 170 + 130 * eins(p, 48) : 120, w));
        }
        return out;
    }

    private static Umriss umriss(double x, double z, double r, double sund, long q) {
        double w = eins(q, 0) * StrictMath.PI;
        return new Umriss(x, z, r, StrictMath.cos(w), StrictMath.sin(w), 1 + 0.55 * eins(q, 16), sund);
    }

    /** Ungefährer Abstand zur Küste: über null ist Land. {@code mehr} macht alle Inseln größer. */
    private double potential(List<Umriss> alle, double x, double z, double mehr) {
        double wx = x + 620 * fbm(c, x / 2100, z / 2100, 4), wz = z + 620 * fbm(c, x / 2100 + 31, z / 2100 - 8, 4);
        double d1 = 1e9, d2 = 1e9, sund = 0;
        for (Umriss u : alle) {
            double dx = wx - u.x, dz = wz - u.z, a = (dx * u.cos + dz * u.sin) / u.streck, b = (-dx * u.sin + dz * u.cos) * Math.sqrt(u.streck);
            double v = Math.sqrt(a * a + b * b) - u.r - mehr * Math.min(1, u.r / 900);
            if (v < d1) {
                d2 = d1;
                d1 = v;
                sund = u.sund;
            } else if (v < d2) d2 = v;
        }
        double v = Math.min(-d1, (d2 - d1) / 2 - sund);
        // tiefe Buchten und Meeresarme
        v += 260 * fbm(a, x / 1100, z / 1100, 3) + 60 * b.getValue(x / 330, z / 330);
        double rand = Math.min(Math.min(x, groesse - x), Math.min(z, groesse - z));
        return Math.min(v, rand - 620 + 330 * fbm(d, x / 1300, z / 1300, 2));
    }

    private float[] kuestenKarte() {
        // Das Feld ist weich, ein grobes Raster genügt
        final int U = 32, un = groesse / U + 1;
        List<Umriss> alle = umrisse();
        // erst grob suchen, wie groß die Inseln sein müssen, damit der Anteil Land stimmt
        double lo = -400, hi = 900;
        for (int lauf = 0; lauf < 9; lauf++) {
            double mi = (lo + hi) / 2;
            int land = 0;
            for (int j = 0; j < 96; j++) for (int i = 0; i < 96; i++) if (potential(alle, (i + 0.5) * groesse / 96, (j + 0.5) * groesse / 96, mi) > 0) land++;
            if (land < LAND * 96 * 96) lo = mi;
            else hi = mi;
        }
        final double mehr = (lo + hi) / 2;
        float[] p = new float[un * un];
        java.util.stream.IntStream.range(0, un).parallel().forEach(j -> {
            for (int i = 0; i < un; i++) p[j * un + i] = (float) potential(alle, i * U, j * U, mehr);
        });
        boolean[] land = new boolean[cn * cn];
        for (int j = 0; j < cn; j++) for (int i = 0; i < cn; i++) {
            double gx = Math.min(un - 1.001, i * C / (double) U), gz = Math.min(un - 1.001, j * C / (double) U);
            int qx = (int) gx, qz = (int) gz, o = qz * un + qx;
            land[j * cn + i] = misch(p[o], p[o + 1], p[o + un], p[o + un + 1], gx - qx, gz - qz) > 0;
        }
        float[] innen = entfernung(land, false), aussen = entfernung(land, true), aus = new float[cn * cn];
        for (int i = 0; i < aus.length; i++) aus[i] = (float) (C * (land[i] ? Math.sqrt(innen[i]) - 0.5 : 0.5 - Math.sqrt(aussen[i])));
        return weichC(aus, 3);
    }

    /** Quadrat der Entfernung (in Rasterpunkten) zum nächsten Punkt mit dem Wert {@code ziel}, nach Felzenszwalb und Huttenlocher. */
    private float[] entfernung(boolean[] feld, boolean ziel) {
        int n = cn;
        float[] f = new float[n * n];
        for (int i = 0; i < f.length; i++) f[i] = feld[i] == ziel ? 0 : 1e9f;
        for (int lauf = 0; lauf < 2; lauf++) {
            final int schritt = lauf == 0 ? 1 : n, reihe = lauf == 0 ? n : 1;
            java.util.stream.IntStream.range(0, n).parallel().forEach(q -> {
                int[] v = new int[n];
                double[] z = new double[n + 1];
                float[] g = new float[n];
                for (int i = 0; i < n; i++) g[i] = f[q * reihe + i * schritt];
                int k = 0;
                z[0] = -1e18;
                z[1] = 1e18;
                for (int i = 1; i < n; i++) {
                    double s = schnitt(g, i, v[k]);
                    while (s <= z[k]) s = schnitt(g, i, v[--k]);
                    v[++k] = i;
                    z[k] = s;
                    z[k + 1] = 1e18;
                }
                k = 0;
                for (int i = 0; i < n; i++) {
                    while (z[k + 1] < i) k++;
                    f[q * reihe + i * schritt] = (i - v[k]) * (float) (i - v[k]) + g[v[k]];
                }
            });
        }
        return f;
    }

    private static double schnitt(float[] g, int i, int v) {
        return ((g[i] + (double) i * i) - (g[v] + (double) v * v)) / (2.0 * i - 2.0 * v);
    }

    private float[] weichC(float[] q, int r) {
        float[] t = new float[q.length], z = new float[q.length];
        for (int lauf = 0; lauf < 2; lauf++) {
            float[] aus = lauf == 0 ? q : t, in = lauf == 0 ? t : z;
            int s = lauf == 0 ? 1 : cn, o = lauf == 0 ? cn : 1;
            for (int i = 0; i < cn; i++) for (int j = 0; j < cn; j++) {
                float sum = 0;
                for (int k = -r; k <= r; k++) sum += aus[i * o + Math.max(0, Math.min(cn - 1, j + k)) * s];
                in[i * o + j * s] = sum / (2 * r + 1);
            }
        }
        return z;
    }

    /** Glatter Abstand zur Küste in Kartenkoordinaten, ohne Buchten und Kaps. */
    private double roh(double x, double z) {
        double gx = Math.max(0, Math.min(cn - 1.001, x / C)), gz = Math.max(0, Math.min(cn - 1.001, z / C));
        int qx = (int) gx, qz = (int) gz, i = qz * cn + qx;
        return misch(abstand[i], abstand[i + 1], abstand[i + cn], abstand[i + cn + 1], gx - qx, gz - qz);
    }

    // ------------------------------------------------------------------ Verteilung der Orte

    private static final class Kern {
        double x, z, kueste;
        int flaeche, land, ufer, ort = -1;
    }

    private void orte() {
        final double weit = 1500;
        int seite = (int) Math.ceil(groesse / 2.0 / weit) + 1, breit = 2 * seite + 1;
        Kern[] kerne = new Kern[breit * breit];
        for (int gz = 0; gz < breit; gz++) for (int gx = 0; gx < breit; gx++) {
            long q = hash(gx - seite, gz - seite, 0x494E53454CL);
            boolean heim = gx == seite && gz == seite;
            Kern n = kerne[gz * breit + gx] = new Kern();
            n.x = groesse / 2.0 + (gx - seite + (heim ? 0 : 0.7 * (eins(q, 0) - 0.5))) * weit;
            n.z = groesse / 2.0 + (gz - seite + (heim ? 0 : 0.7 * (eins(q, 16) - 0.5))) * weit;
        }
        short[] wem = new short[m * m];
        int alles = 0;
        for (int iz = 0; iz < m; iz++) for (int ix = 0; ix < m; ix++) {
            double x = ix * G, z = iz * G, s = roh(x, z);
            double wx = x + weit * 0.28 * fbm(c, x / weit, z / weit, 3), wz = z + weit * 0.28 * fbm(c, x / weit + 40, z / weit - 17, 3);
            int gx = (int) Math.floor((wx - groesse / 2.0) / weit + 0.5) + seite, gz = (int) Math.floor((wz - groesse / 2.0) / weit + 0.5) + seite;
            double best = Double.MAX_VALUE;
            int i = iz * m + ix;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int q = Math.max(0, Math.min(breit - 1, gz + dz)) * breit + Math.max(0, Math.min(breit - 1, gx + dx));
                double w = quadrat(wx - kerne[q].x) + quadrat(wz - kerne[q].z);
                if (w < best) {
                    best = w;
                    wem[i] = (short) q;
                }
            }
            Kern n = kerne[wem[i]];
            n.flaeche++;
            if (s > 0) {
                n.land++;
                alles++;
                if (s < 260) n.ufer++;
            }
        }
        // Die Ankunft liegt im Weideland. Hohe Klippen brauchen viel Küste, Heckenland und Berge liegen eher im Inneren
        double[] rest = ANTEIL.clone();
        List<Kern> fertig = new ArrayList<>();
        Kern heim = kerne[seite * breit + seite];
        heim.ort = WE;
        rest[WE] -= heim.land / (double) alles;
        fertig.add(heim);
        List<Kern> reihe = new ArrayList<>();
        for (Kern n : kerne) if (n != heim && n.flaeche > 0) reihe.add(n);
        reihe.sort(java.util.Comparator.comparingInt((Kern n) -> -n.land).thenComparingDouble(n -> n.x));
        for (Kern n : reihe) {
            double ufer = n.land == 0 ? 1 : n.ufer / (double) n.land, bw = -1e9;
            double[] hang = {0.16 * (ufer - 0.45), 0.02, 0.17 * (0.42 - ufer), 0, 0.13 * (0.42 - ufer)};
            for (int o = 0; o < 5; o++) {
                double w = (n.land == 0 ? 0 : rest[o]) + hang[o];
                for (Kern f : fertig) if (f.ort == o && quadrat(f.x - n.x) + quadrat(f.z - n.z) < weit * weit * 1.9) w -= 0.035;
                if (w > bw) {
                    bw = w;
                    n.ort = o;
                }
            }
            rest[n.ort] -= n.land / (double) alles;
            fertig.add(n);
        }
        for (int o = 0; o < 5; o++) {
            float[] g = new float[m * m];
            for (int i = 0; i < g.length; i++) g[i] = kerne[wem[i]].ort == o ? 1 : 0;
            for (int i = 0; i < 2; i++) g = weich(g, 3);
            gewichte[o] = new char[m * m];
            for (int i = 0; i < g.length; i++) gewichte[o][i] = (char) (65535 * Math.min(1, g[i]) + 0.5);
        }
        for (int nr = 0; nr < kerne.length; nr++) {
            Kern n = kerne[nr];
            long q = hash((long) n.x, (long) n.z, 0x464F524DL);
            if (n.ort == HE && n.land > 0) tafelberg(n, q);
            if ((n.ort == KL || n.ort == WE && eins(q, 48) < 0.3) && n.ufer > 12) kap(wem, nr, q);
        }
    }

    private void tafelberg(Kern n, long q) {
        // in der Nähe der Mitte, wo am meisten Platz bis zum Meer ist
        double bx = 0, bz = 0, best = -1e9;
        for (int i = 0; i < 40; i++) {
            long h = UniverseId.mix(q + i);
            double x = n.x + 700 * (eins(h, 0) - 0.5), z = n.z + 700 * (eins(h, 16) - 0.5), s = Math.min(900, roh(x, z)) + 400 * glattLesen(gewichte[HE], x, z);
            if (s > best) {
                best = s;
                bx = x;
                bz = z;
            }
        }
        double w = eins(q, 0) * StrictMath.PI, rx = 300 + 130 * eins(q, 16), rz = rx * (0.52 + 0.3 * eins(q, 32));
        if (roh(bx, bz) < rx + 210 || Math.hypot(bx - groesse / 2.0, bz - groesse / 2.0) < rx + 420) return;
        tafeln.add(new Tafelberg(bx, bz, rx, rz, StrictMath.cos(w), StrictMath.sin(w), 165 + 50 * eins(q, 48), UniverseId.mix(q)));
    }

    /** Sucht an der Küste dieses Kerns eine Stelle, vor der viel offenes Meer liegt. */
    private void kap(short[] wem, int nr, long q) {
        double bw = -1e9, bx = 0, bz = 0, bnx = 0, bnz = 0;
        for (int iz = 2; iz < m - 2; iz++) for (int ix = 2; ix < m - 2; ix++) {
            if (wem[iz * m + ix] != nr) continue;
            double x = ix * G, z = iz * G, s = roh(x, z);
            if (Math.abs(s) > 24) continue;
            double nx = roh(x - 60, z) - roh(x + 60, z), nz = roh(x, z - 60) - roh(x, z + 60), l = Math.sqrt(nx * nx + nz * nz);
            if (l < 40) continue;
            nx /= l;
            nz /= l;
            double meer = Math.max(-700, roh(x + nx * 560, z + nz * 560)), hinten = Math.min(260, roh(x - nx * 240, z - nz * 240));
            double w = -meer + hinten + 220 * eins(hash(ix, iz, q), 0);
            if (meer < -330 && hinten > 110 && w > bw) {
                bw = w;
                bx = x;
                bz = z;
                bnx = nx;
                bnz = nz;
            }
        }
        if (bw < 0) return;
        for (Kap k : kaps) if (Math.hypot(k.x - x0 - bx, k.z - z0 - bz) < 900) return;
        kaps.add(new Kap(x0 + bx, z0 + bz, bnx, bnz, 150 + 70 * eins(q, 8), 96 + 48 * eins(q, 24), UniverseId.mix(q ^ 77)));
    }

    private void moenchsinselnSetzen() {
        for (int i = 0; i < 900 && inseln.size() < 6; i++) {
            long q = hash(i, 5, 0x4D4F454E4348L);
            double x = (0.1 + 0.8 * eins(q, 0)) * groesse, z = (0.1 + 0.8 * eins(q, 16)) * groesse, s = roh(x, z), r = 125 + 45 * eins(q, 32);
            if (s > -r - 90 || s < -900) continue;
            boolean frei = true;
            for (Moenchsinsel n : inseln) frei &= Math.hypot(n.x - x0 - x, n.z - z0 - z) > 1300;
            for (Kap k : kaps) frei &= Math.hypot(k.spitzeX() - x0 - x, k.spitzeZ() - z0 - z) > r + 200;
            if (!frei) continue;
            long h = UniverseId.mix(q);
            double hoch = 150 + 45 * eins(h, 0), tw = eins(h, 16) * StrictMath.PI * 2, tr = r * 0.44, ty = Math.rint(hoch * 0.44);
            double tx = x0 + x + StrictMath.cos(tw) * tr, tz = z0 + z + StrictMath.sin(tw) * tr;
            // Die Treppe beginnt am Ufer und windet sich um den Berg zur Terrasse
            int n = 90;
            double dreh = (eins(h, 32) < 0.5 ? -1 : 1) * (2.3 + 0.7 * eins(h, 40));
            double[] wx = new double[n + 1], wz = new double[n + 1], wy = new double[n + 1];
            for (int k = 0; k <= n; k++) {
                double t = k / (double) n, w = tw + dreh * (1 - t), rad = (r - 9) + (tr + 15 - r + 9) * StrictMath.pow(t, 0.9);
                wx[k] = x0 + x + StrictMath.cos(w) * rad + 3 * StrictMath.sin(t * 31);
                wz[k] = z0 + z + StrictMath.sin(w) * rad + 3 * StrictMath.cos(t * 27);
                wy[k] = spiegel + 1.5 + (ty - 1.5) * t;
            }
            inseln.add(new Moenchsinsel(x0 + x, z0 + z, r, hoch, tx, tz, spiegel + ty, wx, wz, wy, h));
        }
    }

    // ------------------------------------------------------------------ Karte: Küste und Land

    /** Form einer Stelle, bevor die Berge sich heben. Kartenkoordinaten. */
    private final class Hang implements Stelle {
        final double[] w = new double[5];
        double kueste, y, hebung;

        @Override
        public void rechne(double x, double z) {
            double summe = 0;
            for (int o = 0; o < 5; o++) summe += w[o] = glattLesen(gewichte[o], x, z);
            for (int o = 0; o < 5; o++) w[o] /= summe;
            double kl = glatt(w[KL] * 1.25 - 0.1), s = roh(x, z);
            // Buchten und Vorsprünge: an den Klippen große Pfeiler nebeneinander, sonst sanfte Bögen
            double zug = s > 420 || s < -420 ? 0 : 1;
            kueste = s;
            if (zug > 0) {
                double pfeiler = grat(f, x / 330, z / 330, 2) - 0.52;
                kueste += (20 + 12 * kl) * fbm(b, x / 170, z / 170, 2) + (kl * 62) * pfeiler + (4 + 5 * kl) * fbm(e, x / 41, z / 41, 2);
            }
            double ruecken = 0;
            for (Kap k : kaps) {
                double dx = x + x0 - k.x, dz = z + z0 - k.z;
                if (dx * dx + dz * dz > 420 * 420) continue;
                double u = dx * k.nx + dz * k.nz, v = -dx * k.nz + dz * k.nx, t = Math.max(-90, Math.min(k.laenge - 34, u));
                double ab = Math.sqrt((u - t) * (u - t) + v * v), breite = 62 - 28 * glatt(t / k.laenge);
                double in = breite - ab + 7 * fbm(b, x / 60, z / 60, 2);
                if (in > kueste) kueste = in;
                ruecken = Math.max(ruecken, glatt((in + 40) / 70) * glatt((u + 130) / 120));
            }
            double c = Math.max(0, kueste);
            double innen = glatt((c - 120) / 620);
            double klippe = 124 + 72 * glatt(0.5 + 0.9 * fbm(a, x / 760 + 7, z / 760, 2)) + 7 * fbm(b, x / 110, z / 110, 2);
            klippe += (62 + 26 * fbm(a, x / 420, z / 420, 2) - klippe) * innen * 0.8;
            double huegel = glatt(0.5 + 0.85 * fbm(a, x / 290 + 3, z / 290, 2));
            double weide = 7 + 27 * huegel + 5 * fbm(b, x / 74, z / 74, 2) * huegel;
            weide = 3.5 + (weide - 3.5) * (0.12 + 0.88 * glatt((c - 8) / 150));
            double see = glatt((-0.34 - fbm(d, x / 560 + 11, z / 560, 2)) / 0.16) * glatt((s - 170) / 160);
            double hecken = 15 + 13 * fbm(a, x / 430 - 5, z / 430, 3);
            hecken = 3.5 + (Math.max(5, hecken) - 3.5) * (0.12 + 0.88 * glatt((c - 8) / 150));
            hecken += (-7 - hecken) * see;
            double bach = 34 + 84 * glatt(0.5 + 0.8 * fbm(a, x / 470 + 2, z / 470, 2)) + 5 * fbm(b, x / 90, z / 90, 2);
            bach = 4 + (bach - 4) * (0.15 + 0.85 * glatt((c - 8) / 190));
            double nebel = 30 + 36 * glatt(0.5 + 0.8 * fbm(a, x / 520 - 7, z / 520, 2));
            nebel = 4 + (nebel - 4) * (0.15 + 0.85 * glatt((c - 8) / 190));
            y = w[KL] * klippe + w[WE] * weide + w[HE] * hecken + w[BA] * bach + w[NE] * nebel;
            if (ruecken > 0) y += (kapHoehe(x, z) - y) * ruecken;
            // Bäche: tief im Bachtal, kaum an den hohen Klippen
            double fl = fluss(x, z), fb = flussB(x, z), fa = glatt(1.15 - 1.6 * kl) * (1 - ruecken);
            double u = glatt((fl - fb) / (46 + 34 * w[BA] + 70 * w[NE] + 1.15 * Math.max(0, y - 9)));
            double ufer = 0.7 + Math.min(1.6, Math.max(0, fl - fb) * 0.22), ty = ufer + (Math.max(y, 2.5) - ufer) * u;
            if (fl < fb) ty = -0.6 - 1.9 * (1 - (fl / fb) * (fl / fb));
            if (y > -1) y += (ty - y) * fa;
            hebung = glatt((w[NE] - 0.12) / 0.7) * (0.45 + 0.55 * glatt(0.5 + 0.8 * fbm(a, x / 560 + 9, z / 560, 2))) * (1 - fa + fa * (0.15 + 0.85 * u)) * glatt((c - 30) / 190)
                    + 0.30 * glatt((w[BA] - 0.2) / 0.7) * u * glatt((c - 40) / 170);
            for (Tafelberg t : tafeln) y += tafel(t, x, z);
            y += spiegel;
        }

        private double kapHoehe(double x, double z) {
            double best = 1e9, h = 0;
            for (Kap k : kaps) {
                double dx = x + x0 - k.x, dz = z + z0 - k.z, q = dx * dx + dz * dz;
                if (q >= best) continue;
                best = q;
                double u = dx * k.nx + dz * k.nz, v = -dx * k.nz + dz * k.nx, t = glatt((u + 60) / (k.laenge + 20));
                // ein grasiger Rücken, der zur Spitze hin abfällt und dort noch einmal flach wird
                h = k.hoehe * (1.28 - 0.38 * t) - 0.62 * Math.max(0, Math.abs(v) - 9) + 4 * fbm(b, x / 50, z / 50, 2);
            }
            return Math.max(30, h);
        }

        @Override
        public double y() {
            return y;
        }

        @Override
        public double hebung() {
            return hebung;
        }

        @Override
        public boolean berg(double x, double z) {
            return glattLesen(gewichte[NE], x, z) > 0.1 || glattLesen(gewichte[BA], x, z) > 0.18;
        }
    }

    /** Höhe eines Tafelbergs über dem Land: ein langer grüner Hangfuß, darüber die zerfurchte Wand, oben flach. */
    private double tafel(Tafelberg t, double x, double z) {
        double dx = x - t.x, dz = z - t.z;
        if (dx * dx + dz * dz > 780 * 780) return 0;
        double u = (dx * t.cos + dz * t.sin) / t.rx, v = (-dx * t.sin + dz * t.cos) / t.rz, rho = Math.sqrt(u * u + v * v);
        double in = (1 - rho) * t.rz * (1 + 0.5 * Math.min(1, rho)) + 34 * fbm(a, x / 210 + 5, z / 210, 2);
        if (in < -230) return 0;
        // Rinnen zwischen den Pfeilern der Wand
        double rinne = grat(e, x / 62 + 9, z / 62, 2);
        in -= 20 * rinne * rinne * glatt((in + 90) / 80) * (1 - glatt((in - 30) / 40));
        double fuss = Math.max(0, Math.min(1, (in + 230) / 230));
        double h = 0.60 * StrictMath.pow(fuss, 2.1) + 0.34 * glatt(in / 15) + 0.06 * glatt((in - 10) / 110);
        return t.hoehe * h;
    }

    private double fluss(double x, double z) {
        return abstand(k, b, x, z, 1050, 80, 260);
    }

    private double flussB(double x, double z) {
        return 5 + 2.5 * b.getValue(x / 180, z / 180);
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
        int n = STUECK / raster + 1, sx = nr % stuecke * STUECK, sz = nr / stuecke * STUECK;
        short[] ku = new short[n * n], la = new short[n * n];
        Hang h = new Hang();
        for (int iz = 0; iz < n; iz++) for (int ix = 0; ix < n; ix++) {
            double x = sx + ix * raster, z = sz + iz * raster;
            h.rechne(x, z);
            double y = h.y;
            if (h.hebung > 0) y += berge.unterschied(x, z);
            ku[iz * n + ix] = (short) Math.max(-32000, Math.min(32000, Math.round(h.kueste * 32)));
            la[iz * n + ix] = (short) Math.round(y * FEIN);
        }
        return new Stueck(ku, la);
    }

    private double lesen(boolean kueste, double wx, double wz) {
        double x = Math.max(0, Math.min(groesse - 0.001, wx - x0)), z = Math.max(0, Math.min(groesse - 0.001, wz - z0));
        int sx = (int) x / STUECK, sz = (int) z / STUECK, n = STUECK / raster + 1;
        Stueck s = stueck(sz * stuecke + sx);
        double gx = (x - sx * STUECK) / raster, gz = (z - sz * STUECK) / raster;
        int qx = (int) gx, qz = (int) gz, i = qz * n + qx;
        short[] f = kueste ? s.kueste : s.land;
        return misch(f[i], f[i + 1], f[i + n], f[i + n + 1], gx - qx, gz - qz) / (kueste ? 32 : FEIN);
    }

    // ------------------------------------------------------------------ Nachschlagen (Weltkoordinaten)

    /** Abstand zur Küste, in Blöcken: positiv an Land, negativ im Meer. Kaps zählen mit, Nadeln und Mönchsinseln nicht. */
    public double kueste(double x, double z) {
        return lesen(true, x, z) + 1.3 * b.getValue(x / 11, z / 11);
    }

    /** Oberkante des Landes, auch dort, wo die Klippe schon abgebrochen ist. */
    public double land(double x, double z) {
        return lesen(false, x, z);
    }

    /** Meeresgrund. */
    public double grundHoehe(double x, double z, double kueste) {
        double rand = Math.min(Math.min(x - x0, x0 + groesse - x), Math.min(z - z0, z0 + groesse - z)) - dev.riftverse.universe.Multiverse.BORDER;
        double y = spiegel - 2.5 - 25 * glatt(-kueste / 210) + 2.6 * fbm(b, x / 47, z / 47, 2);
        // Ein Riff schließt das Meer zum leeren Rand hin ab
        return rand < 9 ? Math.max(y, spiegel + 0.9 - Math.max(0, rand - 3) * 4) : y;
    }

    /** Wie weit die Wand in dieser Höhe über dem Meer zurückliegt: Leisten im Gestein, darunter ein Felssockel. */
    private double lehne(double h, double x, double z) {
        if (h < 0) return h * 1.4;
        double q = h / 17 + 0.9 * c.getValue(x / 130, z / 130), q0 = 0.9 * c.getValue(x / 130, z / 130);
        return 0.055 * h + 2.3 * (stufe(q) - stufe(q0)) + 2.2 * glatt(1 - h / 3.5) * -1 + 2.2;
    }

    private static double stufe(double q) {
        double i = Math.floor(q);
        return i + glatt((q - i - 0.74) / 0.26);
    }

    private double wandHoehe(double kueste, double oben, double x, double z) {
        if (lehne(oben, x, z) <= kueste) return oben;
        double lo = 0, hi = oben;
        for (int i = 0; i < 11; i++) {
            double mi = (lo + hi) / 2;
            if (lehne(mi, x, z) <= kueste) lo = mi;
            else hi = mi;
        }
        return lo;
    }

    @Override
    public double hoehe(double x, double z) {
        return oberkante(x, z, land(x, z));
    }

    /** Oberfläche, wenn das Land hier bis {@code land} reicht (Bauplätze ebnen es ein). */
    public double oberkante(double x, double z, double land) {
        double k = kueste(x, z), y = k <= 0 ? grundHoehe(x, z, k) : land;
        if (k > 0 && k < 60) y = spiegel + Math.min(land - spiegel, wandHoehe(k, kante(land - spiegel, k), x, z));
        if (k < -20) {
            for (Nadel n : nadelnNahe(x, z)) y = Math.max(y, nadelHoehe(n, x, z));
            Moenchsinsel i = inselBei(x, z, 12);
            if (i != null) y = Math.max(y, inselHoehe(i, x, z));
        }
        return y;
    }

    /** Das Gras rollt über die Kante, statt mit einem Strich zu enden. */
    private static double kante(double h, double kueste) {
        double t = Math.max(0, 1 - kueste / 26);
        return h - Math.min(h * 0.12, 7) * t * t;
    }

    @Override
    public double fels(double x, double z) {
        return glatt((steil(x, z) - 0.9) / 0.9);
    }

    @Override
    public double duenenAnteil(double x, double z) {
        return 0;
    }

    @Override
    public double bettAbstand(double x, double z) {
        return fluss(x - x0, z - z0);
    }

    @Override
    public double bettBreite(double x, double z) {
        return flussB(x - x0, z - z0);
    }

    /** Anteil eines der fünf Landbiome, 0 bis 1. */
    public double anteil(Ort o, double x, double z) {
        for (int i = 0; i < 5; i++) if (ORTE[i] == o) return glattLesen(gewichte[i], x - x0, z - z0);
        return 0;
    }

    @Override
    public Ort ort(double x, double z) {
        double k = kueste(x, z);
        if (k < 260) {
            if (inselBei(x, z, 14) != null) return Ort.MOENCHSINSEL;
            for (Kap q : kaps) {
                double u = (x - q.x) * q.nx + (z - q.z) * q.nz, v = -(x - q.x) * q.nz + (z - q.z) * q.nx;
                if (u > -110 && u < q.laenge + 30 && Math.abs(v) < 96 && k > -12) return Ort.LEUCHTTURMKAP;
            }
        }
        double px = x - x0 + 12 * b.getValue(x / 21, z / 21), pz = z - z0 + 12 * b.getValue(z / 21 + 33, x / 21), best = -1;
        int o = 0;
        for (int i = 0; i < 5; i++) {
            double w = glattLesen(gewichte[i], px, pz);
            if (w > best) {
                best = w;
                o = i;
            }
        }
        if (k < -8) return o == KL && k > -430 ? Ort.FELSNADELN : Ort.KLIPPENMEER;
        return ORTE[o];
    }

    @Override
    public float relief(double x, double z) {
        double dx = (hoehe(x + 2.5, z) - hoehe(x - 2.5, z)) / 5, dz = (hoehe(x, z + 2.5) - hoehe(x, z - 2.5)) / 5;
        double v = (0.55 + dx * 0.62 - dz * 0.38) / Math.sqrt(1 + dx * dx + dz * dz) / 0.55;
        return (float) Math.max(0.66, Math.min(1.14, 1 + 0.34 * (v - 1)));
    }

    @Override
    public Boden boden(double x, double z, double y, double s, Ort o) {
        double n = b.getValue(x / 15, z / 15), g = d.getValue(x / 85, z / 85);
        if (y < spiegel - 0.05) return Boden.WASSER;
        if (s > 1.45 + 0.35 * n + (o == Ort.MOENCHSINSEL || o == Ort.LEUCHTTURMKAP ? 0.35 : 0)) return Boden.FELS;
        double k = kueste(x, z);
        if (y < spiegel + 2.4 + n && k > -4 && k < 20 + 8 * g) return n > 0.35 ? Boden.FELS : g > 0.1 ? Boden.SAND : Boden.KIES;
        if (k < -8 && o != Ort.MOENCHSINSEL && y < spiegel + 7 + 3 * n) return Boden.FELS;
        if (y < spiegel + 1.9 && bettAbstand(x, z) - bettBreite(x, z) < 1.5 + 2 * n) return Boden.KIES;
        if (s > 1.02 + 0.3 * n && (o == Ort.NEBELBERGE || o == Ort.HECKENLAND)) return n > 0.1 ? Boden.FELS : Boden.GEROELL;
        if (moor(x, z, y, s, o)) return Boden.MOOR;
        return Boden.GRAS;
    }

    /** Torfmoor: nasse Senken und flache Rücken in Bachtal und Nebelbergen, kleine Flecken auf der Weide. */
    public boolean moor(double x, double z, double y, double s, Ort o) {
        if (s > 0.32 || y < spiegel + 2.5) return false;
        double v = fbm(f, x / 120 + 50, z / 120, 2) + 0.12 * b.getValue(x / 9, z / 9);
        return v > switch (o) {
            case BACHTAL -> 0.34;
            case NEBELBERGE -> 0.24;
            case WEIDELAND -> 0.60;
            case HOCHKLIPPE -> 0.66;
            default -> 9;
        };
    }

    // ------------------------------------------------------------------ Felsnadeln

    private static final int NADEL_RASTER = 250;

    /** Alle Felsen im Meer, die an diese Stelle reichen können. */
    public List<Nadel> nadelnNahe(double x, double z) {
        int gx = (int) Math.floor((x - x0) / NADEL_RASTER), gz = (int) Math.floor((z - z0) / NADEL_RASTER);
        List<Nadel> out = List.of();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            final int qx = gx + dx, qz = gz + dz;
            Optional<Nadel> n = nadeln.computeIfAbsent((long) qx << 32 | qz & 0xFFFFFFFFL, i -> Optional.ofNullable(nadel(qx, qz)));
            if (n.isEmpty()) continue;
            Nadel v = n.get();
            double weit = Math.max(v.rx, v.rz) + 14;
            if ((v.x - x) * (v.x - x) + (v.z - z) * (v.z - z) > weit * weit) continue;
            if (out.isEmpty()) out = new ArrayList<>(2);
            out.add(v);
        }
        return out;
    }

    @Nullable
    private Nadel nadel(int gx, int gz) {
        long q = hash(gx, gz, 0x4E4144454CL), h = UniverseId.mix(q);
        double x = (gx + 0.2 + 0.6 * eins(q, 0)) * NADEL_RASTER, z = (gz + 0.2 + 0.6 * eins(q, 16)) * NADEL_RASTER;
        if (x < 600 || z < 600 || x > groesse - 600 || z > groesse - 600) return null;
        double s = roh(x, z), kl = glattLesen(gewichte[KL], x, z), zug = eins(q, 32);
        if (s > -44 || s < -520) return null;
        if (inselBei(x + x0, z + z0, 120) != null) return null;
        for (Kap k : kaps) {
            double u = (x + x0 - k.x) * k.nx + (z + z0 - k.z) * k.nz, v = -(x + x0 - k.x) * k.nz + (z + z0 - k.z) * k.nx;
            if (u > -60 && u < k.laenge + 70 && Math.abs(v) < 140) return null;
        }
        double wi = eins(h, 0) * StrictMath.PI * 2, gr = eins(h, 16), c = StrictMath.cos(wi), si = StrictMath.sin(wi);
        int art;
        if (kl > 0.45) art = zug < 0.24 && s < -150 ? 0 : zug < 0.42 && s < -85 ? 2 : zug < 0.72 ? 1 : zug < 0.9 ? 3 : -1;
        else art = zug < 0.10 ? 1 : zug < 0.34 ? 3 : -1;
        return switch (art) {
            case 0 -> new Nadel(0, x + x0, z + z0, 74 + 52 * gr, 30 + 20 * gr, c, si, 86 + 84 * gr, 0, h);
            case 1 -> new Nadel(1, x + x0, z + z0, 9 + 9 * gr, 8 + 7 * gr, c, si, 36 + 66 * gr, 0, h);
            case 2 -> new Nadel(2, x + x0, z + z0, 40 + 20 * gr, 15 + 5 * gr, c, si, 48 + 30 * gr, 11 + 7 * gr, h);
            case 3 -> new Nadel(3, x + x0, z + z0, 10 + 16 * gr, 7 + 9 * gr, c, si, 3 + 9 * gr, 0, h);
            default -> null;
        };
    }

    /** Wie weit man vom Rand des Felsens nach innen steht (auf Meereshöhe). */
    private double nadelInnen(Nadel n, double x, double z) {
        double dx = x - n.x, dz = z - n.z, u = (dx * n.cos + dz * n.sin) / n.rx, v = (-dx * n.sin + dz * n.cos) / n.rz;
        double rho = Math.sqrt(Math.sqrt(u * u * u * u + v * v * v * v));
        return (1 - rho) * n.rz * (1 + 0.4 * Math.min(1, rho)) + Math.min(6, n.rz * 0.3) * fbm(b, x / 21, z / 21, 2);
    }

    /** Oberkante des Felsens über dem Meer. */
    private double nadelOben(Nadel n, double x, double z) {
        double dx = x - n.x, dz = z - n.z, u = (dx * n.cos + dz * n.sin) / n.rx, rau = fbm(e, x / 17, z / 17, 2);
        return switch (n.art) {
            case 0 -> {
                // hoch aufragende Zacken an einem Ende, dahinter fällt ein grüner Rücken ins Meer
                double t = Math.max(0, (u + 0.72) / 1.72);
                double h = n.hoehe * (u < -0.72 ? 1 - 0.35 * (-0.72 - u) / 0.28 : StrictMath.pow(Math.max(0, 1 - t), 1.15) * 0.97 + 0.03);
                double zack = glatt((-0.35 - u) / 0.25);
                yield h + zack * 20 * (grat(f, x / 15, z / 15, 2) - 0.62) + 2.5 * rau;
            }
            case 2 -> n.hoehe * (0.86 + 0.24 * u) + 3 * rau;
            case 3 -> n.hoehe * (0.6 + 0.6 * rau);
            default -> n.hoehe * (0.9 + 0.3 * rau);
        };
    }

    private double nadelLehne(Nadel n, double h, double x, double z) {
        return n.art == 1 ? Math.min(1, h / n.hoehe) * n.rz * 0.55 - 1.5 * glatt(1 - h / 4) + 1.5 : 0.06 * h + 1.6 * (stufe(h / 15.0 + eins(n.seed, 3)) - stufe(eins(n.seed, 3)));
    }

    private double nadelHoehe(Nadel n, double x, double z) {
        double in = nadelInnen(n, x, z), oben = nadelOben(n, x, z);
        if (in < -3) return -1e9;
        if (in < 0) return spiegel + in * 3;
        if (nadelLehne(n, oben, x, z) <= in) return spiegel + oben;
        double lo = 0, hi = oben;
        for (int i = 0; i < 9; i++) {
            double mi = (lo + hi) / 2;
            if (nadelLehne(n, mi, x, z) <= in) lo = mi;
            else hi = mi;
        }
        return spiegel + lo;
    }

    // ------------------------------------------------------------------ Mönchsinseln

    @Nullable
    public Moenchsinsel inselBei(double x, double z, double rand) {
        for (Moenchsinsel i : inseln) {
            double dx = x - i.x, dz = z - i.z, r = i.r + rand;
            if (dx * dx + dz * dz < r * r) return i;
        }
        return null;
    }

    private double inselHoehe(Moenchsinsel i, double x, double z) {
        double dx = x - i.x, dz = z - i.z, d = Math.sqrt(dx * dx + dz * dz);
        double in = i.r * (0.94 + 0.10 * fbm(a, x / 90 + i.r, z / 90, 2)) - d + 5 * fbm(b, x / 24, z / 24, 2) - 6;
        if (in < 0) return spiegel + Math.max(-20, in * 2.4);
        // zwei Gipfel: der hohe gegenüber der Terrasse
        double w = StrictMath.atan2(i.tz - i.z, i.tx - i.x), c = StrictMath.cos(w), s = StrictMath.sin(w);
        double p1 = Math.sqrt(quadrat(dx + 0.20 * i.r * c) + quadrat(dz + 0.20 * i.r * s)), p2 = Math.sqrt(quadrat(dx + 0.10 * i.r * c - 0.42 * i.r * s) + quadrat(dz + 0.10 * i.r * s + 0.42 * i.r * c));
        double fern = i.r * 0.98;
        // Felstürme: verbogene Kegel, aus denen schmale Grate mit tiefen Rinnen dazwischen ragen
        double bieg = 26 * fbm(a, x / 74 + 3, z / 74, 2), gr = Math.min(0.80, grat(f, x / 62, z / 62, 3)), fein = grat(e, x / 25, z / 25, 2);
        double h1 = i.hoehe * StrictMath.pow(Math.max(0, 1 - Math.max(0, p1 + bieg) / fern), 1.35), h2 = 0.80 * i.hoehe * StrictMath.pow(Math.max(0, 1 - Math.max(0, p2 - bieg) / (0.74 * i.r)), 1.35);
        double h = Math.max(h1, h2) + 0.25 * Math.min(h1, h2);
        h += (74 * (gr - 0.50) + 8 * (fein - 0.55)) * glatt(h / 80);
        h = Math.min(h + 14, 5 + in * 3.4);
        double y = spiegel + Math.max(1, h);
        // Terrasse für die Hütten
        double t = Math.sqrt(quadrat(x - i.tx) + quadrat(z - i.tz));
        y += (i.terrasse + 0.98 - y) * (1 - glatt((t - 21) / 13));
        // Treppe
        double best = 1e9, wy = 0;
        for (int q = 0; q < i.wegX.length - 1; q++) {
            double ax = i.wegX[q], az = i.wegZ[q], bx = i.wegX[q + 1] - ax, bz = i.wegZ[q + 1] - az;
            double l = Math.max(0, Math.min(1, ((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz)));
            double e2 = quadrat(x - ax - bx * l) + quadrat(z - az - bz * l);
            if (e2 < best) {
                best = e2;
                wy = i.wegY[q] + (i.wegY[q + 1] - i.wegY[q]) * l;
            }
        }
        best = Math.sqrt(best);
        if (best < 8) y += (wy - y) * (1 - glatt((best - 2.2) / 4.5));
        return y;
    }

    // ------------------------------------------------------------------ 3D-Dichte

    /** Die Spalte an dieser Stelle; {@code land} ist die Oberkante des Landes samt eingeebneten Bauplätzen. */
    public Gelaende.Spalte spalte(int x, int z, double land) {
        double k = kueste(x, z), see = k < 40 ? grundHoehe(x, z, k) : -1e9;
        List<Nadel> nah = k < -20 ? nadelnNahe(x, z) : List.of();
        Moenchsinsel i = k < -20 ? inselBei(x, z, 20) : null;
        double ih = i == null ? -1e9 : inselHoehe(i, x, z);
        if (k > 60) {
            double rau = glatt((steil(x, z) - 1.0) / 0.8);
            if (rau < 0.02) return y -> (land - y) / 8;
            return y -> (land - y) / 8 + (Math.abs(land - y) > 24 ? 0 : rau * (1 - Math.abs(land - y) / 24.0) * (0.8 * r1.noise(x / 15.0, y / 5.0, z / 15.0) + 0.7 * r2.noise(x / 33.0, y / 21.0, z / 33.0)));
        }
        double oben = spiegel + kante(land - spiegel, Math.max(0, k)), hoch = land - spiegel;
        // Brandungshöhlen: schmale Spalten in der Wand, auf Höhe der Wellen am breitesten
        double spalt = hoch > 45 ? Math.abs(fbm(e, x / 58.0 + 90, z / 58.0, 1)) : 1, decke = 9 + 13 * (0.5 + 0.5 * c.getValue(x / 90.0, z / 90.0));
        boolean hoehle = spalt < 0.16 && k < 46;
        double rauK = Math.min(1, hoch / 30);
        int n = nah.size();
        double[] in = new double[n], ob = new double[n], bogen = new double[n];
        for (int j = 0; j < n; j++) {
            Nadel v = nah.get(j);
            in[j] = nadelInnen(v, x, z);
            ob[j] = spiegel + nadelOben(v, x, z);
            bogen[j] = (x - v.x) * v.cos + (z - v.z) * v.sin + v.rx * 0.1;
        }
        return y -> {
            double d = (see - y) / 4, h = y - spiegel;
            double wand = rauK * (2.6 * r1.noise(x / 17.0, y / 8.0, z / 17.0) + 3.2 * r2.noise(x / 44.0, y / 30.0, z / 44.0));
            if (k > -14) {
                double v = Math.min((oben - y) / 4, (k - lehne(h, x, z) + wand) / 4);
                if (hoehle && h < decke && h > -5) {
                    double loch = Math.min(Math.min((0.16 * (1 - h / decke * 0.7) - spalt) * 58, (decke - h) * 0.8), 46 - k);
                    v = Math.min(v, -loch / 4);
                }
                d = Math.max(d, v);
            }
            for (int j = 0; j < n; j++) {
                Nadel v = nah.get(j);
                double q = Math.min((ob[j] - y) / 4, (in[j] - (h < 0 ? h * 0.9 : nadelLehne(v, h, x, z)) + 0.45 * (2.6 * r1.noise(x / 13.0, y / 9.0, z / 13.0))) / 4);
                if (v.bogen > 0) {
                    double dy = (h - v.bogen * 0.35) * 0.62;
                    q = Math.min(q, -(v.bogen - Math.sqrt(bogen[j] * bogen[j] + dy * dy)) / 4);
                }
                d = Math.max(d, q);
            }
            if (i != null) d = Math.max(d, (ih - y) / 8);
            return d;
        };
    }
}
