package dev.riftverse.universe.weite;

import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.dichte.Gelaende;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Klippenland.Kap;
import dev.riftverse.universe.weite.Landschaft.Ort;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Was in der Klippenwelt wo steht (Meilenstein 14d-1): Gassen zwischen Trockenmauern, Felder, Weiler, Abteiruinen, Hütten,
 * Brücken, Wachtürme und Leuchttürme. Alles folgt aus dem Seed, deshalb kennen Gelände, Deko und der Bestand der Tiere und
 * Bewohner dieselben Stellen, ohne dass etwas gespeichert wird.
 * <p>
 * Gassen und Feldgrenzen sind die Kanten zweier Voronoi-Netze. Das gibt gerade Mauern, die sich in Ecken treffen, wie auf den
 * Weiden am Atlantik.
 */
public final class KlippenPlan {
    private static final int GASSE = 470, FELD = 60, WEILER = 640, ABTEI = 1080, HUETTE = 470, TURM = 900, BRUECKE = 420, KACHEL = 64;
    /** So breit ist der Übergang zwischen eingeebnetem Platz und Gelände. */
    private static final int SAUM = 12;

    /** Lage zur nächsten Kante eines Netzes: Abstand, Richtung zur Kante hin und Nummer der Zelle. */
    public record Kante(double abstand, double nx, double nz, long zelle) {
        /** Liegt genau dieser Block auf der Linie im Abstand {@code a}? Die Linie hängt auch schräg Kante an Kante zusammen. */
        public boolean linie(double a) {
            return Math.abs(abstand - a) < 0.5 * (Math.abs(nx) + Math.abs(nz));
        }

        public boolean mitte() {
            return abstand < 0.5 * (Math.abs(nx) + Math.abs(nz));
        }
    }

    public enum Art { WOHNHAUS, SCHEUNE, HUETTE }

    /**
     * @param x,y,z Mitte, {@code y} ist der Boden unter den Füßen
     * @param a,b   halbe Länge entlang des Firsts und halbe Breite
     * @param laengsX First entlang der x-Achse
     * @param tuer  -1 oder 1: auf welcher Längsseite die Tür ist
     */
    public record Haus(Art art, int x, int y, int z, int a, int b, boolean laengsX, int tuer, boolean bewohnt, long seed) {
        public int r() {
            return Math.max(a, b);
        }

        /** Platz vor der Tür. */
        public int[] davor(int weit) {
            return laengsX ? new int[]{x, z + tuer * (b + weit)} : new int[]{x + tuer * (b + weit), z};
        }
    }

    public record Weiler(int x, int y, int z, double tx, double tz, List<Haus> haeuser, long seed) {
    }

    /** Ruine mit Friedhof, umgeben von einer Mauer. */
    public record Abtei(int x, int y, int z, boolean laengsX, long seed) {
        public static final int R = 27;
    }

    public record Turm(int x, int y, int z, long seed) {
    }

    /** Steinbrücke; {@code ux, uz} zeigt entlang der Gasse, {@code y} ist das Ufer. */
    public record Bruecke(int x, int y, int z, double ux, double uz, double halb) {
    }

    public record Leuchtturm(int x, int y, int z, double nx, double nz, int hoehe, long seed) {
        /** Höhe des Lichts. */
        public int licht() {
            return y + hoehe + 2;
        }
    }

    /** Eine Fläche, die das Gelände glatt zieht: {@code y} ist die Höhe des obersten Blocks. */
    private record Platz(int x, int y, int z, double r) {
    }

    private final GenomGelaende g;
    private final long seed;
    private final int mitteX, mitteZ;
    private final Map<Long, Optional<Weiler>> weiler = new ConcurrentHashMap<>();
    private final Map<Long, Optional<Abtei>> abteien = new ConcurrentHashMap<>();
    private final Map<Long, Optional<Haus>> huetten = new ConcurrentHashMap<>();
    private final Map<Long, Optional<Turm>> tuerme = new ConcurrentHashMap<>();
    private final Map<Long, Optional<Bruecke>> bruecken = new ConcurrentHashMap<>();
    private final Map<Long, Platz[]> plaetze = new ConcurrentHashMap<>();
    private volatile List<Leuchtturm> lichter;

    KlippenPlan(GenomGelaende g, long seed, int mitteX, int mitteZ) {
        this.g = g;
        this.seed = seed;
        this.mitteX = mitteX;
        this.mitteZ = mitteZ;
    }

    public Klippenland land() {
        return (Klippenland) g.landschaft();
    }

    long hash(long a, long b, long salz) {
        return UniverseId.mix(seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ salz);
    }

    static double e(long h, int v) {
        return ((h >>> v) & 0xFFFF) / 65535.0;
    }

    private static double glatt(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static long schluessel(int gx, int gz) {
        return (long) gx << 32 | gz & 0xFFFFFFFFL;
    }

    // ------------------------------------------------------------------ Gelände mit Bauplätzen

    /** Höhe der Oberfläche samt eingeebneten Bauplätzen. */
    public double hoehe(double x, double z) {
        return land().oberkante(x, z, boden(x, z));
    }

    /** Das Land mit Bauplätzen, ohne Klippenkante und Meer. */
    public double boden(double x, double z) {
        return ebnen(x, z, land().land(x, z));
    }

    public Gelaende.Spalte spalte(int x, int z) {
        return land().spalte(x, z, boden(x, z));
    }

    private double ebnen(double x, double z, double h) {
        for (Platz p : plaetzeIn(Math.floorDiv((int) Math.floor(x), KACHEL), Math.floorDiv((int) Math.floor(z), KACHEL))) {
            double d = Math.sqrt((p.x - x) * (p.x - x) + (p.z - z) * (p.z - z)) - p.r;
            if (d < SAUM) h += (p.y + 0.98 - h) * (1 - glatt(d / SAUM));
        }
        return h;
    }

    /** Steht hier ein Gebäude oder dessen Hof? */
    public boolean platz(int x, int z, double rand) {
        for (Platz p : plaetzeIn(Math.floorDiv(x, KACHEL), Math.floorDiv(z, KACHEL))) if (Math.hypot(p.x - x, p.z - z) < p.r + rand) return true;
        return false;
    }

    private Platz[] plaetzeIn(int kx, int kz) {
        long k = schluessel(kx, kz);
        Platz[] p = plaetze.get(k);
        if (p != null) return p;
        int x = kx * KACHEL + KACHEL / 2, z = kz * KACHEL + KACHEL / 2, weit = 46 + SAUM;
        List<Platz> out = new ArrayList<>();
        for (Weiler w : weilerNahe(x, z, weit + 110)) for (Haus h : w.haeuser) dazu(out, h.x, h.y - 1, h.z, h.r() + 2.5, x, z, weit);
        for (Abtei a : abteienNahe(x, z, weit + Abtei.R)) dazu(out, a.x, a.y - 1, a.z, Abtei.R + 1, x, z, weit + Abtei.R);
        for (Haus h : huettenNahe(x, z, weit + 10)) dazu(out, h.x, h.y - 1, h.z, h.r() + 2, x, z, weit);
        for (Turm t : tuermeNahe(x, z, weit + 10)) dazu(out, t.x, t.y - 1, t.z, 6, x, z, weit);
        for (Leuchtturm t : leuchttuerme()) dazu(out, t.x, t.y - 1, t.z, 11, x, z, weit + 12);
        plaetze.put(k, p = out.toArray(new Platz[0]));
        return p;
    }

    private static void dazu(List<Platz> out, int px, int py, int pz, double r, int x, int z, int weit) {
        if (Math.abs(px - x) <= weit + r && Math.abs(pz - z) <= weit + r) out.add(new Platz(px, py, pz, r));
    }

    // ------------------------------------------------------------------ Gassen und Felder

    private Kante netz(double x, double z, double raster, double streckung, long salz) {
        x /= streckung;
        int gx = (int) Math.floor(x / raster), gz = (int) Math.floor(z / raster);
        double d1 = 1e18, d2 = 1e18, x1 = 0, z1 = 0, x2 = 0, z2 = 0;
        long zelle = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            long h = hash(gx + dx, gz + dz, salz);
            double px = (gx + dx + 0.12 + 0.76 * e(h, 0)) * raster, pz = (gz + dz + 0.12 + 0.76 * e(h, 16)) * raster, q = (x - px) * (x - px) + (z - pz) * (z - pz);
            if (q < d1) {
                d2 = d1;
                x2 = x1;
                z2 = z1;
                d1 = q;
                x1 = px;
                z1 = pz;
                zelle = h;
            } else if (q < d2) {
                d2 = q;
                x2 = px;
                z2 = pz;
            }
        }
        double nx = (x2 - x1) / streckung, nz = z2 - z1, l = Math.sqrt(nx * nx + nz * nz);
        return new Kante((d2 - d1) / (2 * l), nx / l, nz / l, zelle);
    }

    /** Die nächste Gasse. */
    public Kante gasse(double x, double z) {
        return netz(x, z, GASSE, 1, 0x4741535345L);
    }

    /** Die nächste Feldgrenze; die Nummer der Zelle steht für das Feld. */
    public Kante feld(double x, double z) {
        return netz(x, z, FELD, 1.55, 0x46454C44L);
    }

    /** Gibt es hier überhaupt Gassen und Felder? */
    public boolean bewirtschaftet(Ort o) {
        return o == Ort.WEIDELAND || o == Ort.HECKENLAND || o == Ort.BACHTAL;
    }

    /** Rückt einen Punkt auf die Mitte der nächsten Gasse. {x, z, Richtung x, Richtung z} oder null, wenn dort drei Gassen zusammenlaufen. */
    @Nullable
    private double[] aufGasse(double x, double z) {
        Kante k = null;
        for (int i = 0; i < 4; i++) {
            k = gasse(x, z);
            x += k.nx * k.abstand;
            z += k.nz * k.abstand;
        }
        return k.abstand > 2 ? null : new double[]{x, z, -k.nz, k.nx};
    }

    /** Größter Höhenunterschied im Umkreis. */
    private double uneben(double x, double z, double r) {
        Klippenland l = land();
        double lo = 1e9, hi = -1e9;
        for (int i = 0; i < 9; i++) {
            double w = i * Math.PI / 4, q = i == 8 ? 0 : r, h = l.land(x + Math.cos(w) * q, z + Math.sin(w) * q);
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        return hi - lo;
    }

    private boolean trocken(double x, double z, double rand) {
        Klippenland l = land();
        return l.kueste(x, z) > rand && l.land(x, z) > l.spiegel + 2.6 && l.bettAbstand(x, z) > l.bettBreite(x, z) + rand * 0.5;
    }

    // ------------------------------------------------------------------ Weiler

    private <T> Optional<T> merken(Map<Long, Optional<T>> karte, int gx, int gz, java.util.function.BiFunction<Integer, Integer, T> bauen) {
        long k = schluessel(gx, gz);
        Optional<T> t = karte.get(k);
        // Kein computeIfAbsent: Manche Plätze fragen beim Berechnen nach ihren Nachbarn
        if (t == null) karte.put(k, t = Optional.ofNullable(bauen.apply(gx, gz)));
        return t;
    }

    @Nullable
    private Weiler weilerBauen(int gx, int gz) {
        long h = hash(gx, gz, 0x5745494C4552L);
        boolean heim = gx == Math.floorDiv(mitteX + 90, WEILER) && gz == Math.floorDiv(mitteZ + 90, WEILER);
        if (!heim && e(h, 0) > 0.8) return null;
        Klippenland l = land();
        for (int v = 0; v < (heim ? 40 : 7); v++) {
            long q = hash(h, v, 0x4F5254L);
            double x = (gx + 0.14 + 0.72 * e(q, 0)) * WEILER, z = (gz + 0.14 + 0.72 * e(q, 16)) * WEILER;
            if (heim) {
                // In der Nähe der Ankunft liegt immer ein Weiler
                double w = e(q, 0) * Math.PI * 2, s = 90 + 5 * v;
                x = mitteX + Math.cos(w) * s;
                z = mitteZ + Math.sin(w) * s;
            }
            double[] p = aufGasse(x, z);
            if (p == null || Math.hypot(p[0] - mitteX, p[1] - mitteZ) < 62 || !trocken(p[0], p[1], 64)) continue;
            Ort o = l.ort(p[0], p[1]);
            if (!bewirtschaftet(o) || o == Ort.BACHTAL && e(h, 8) > 0.55 || uneben(p[0], p[1], 34) > (heim ? 16 : 11)) continue;
            List<Haus> haeuser = new ArrayList<>();
            int zahl = (heim ? 6 : 3) + (int) (e(h, 24) * 4.99);
            for (int i = 0; i < zahl * 3 && haeuser.size() < zahl; i++) {
                long s = hash(h, i, 0x48415553L);
                int seite = (i & 1) == 0 ? 1 : -1;
                double t = ((i >> 1) + 0.5) * 15 * ((i >> 1 & 1) == 0 ? 1 : -1) + 5 * (e(s, 0) - 0.5), ab = seite * (10.5 + 5 * e(s, 16));
                double hx = p[0] + p[2] * t - p[3] * ab, hz = p[1] + p[3] * t + p[2] * ab;
                Art art = i == 0 || e(s, 32) < 0.66 ? Art.WOHNHAUS : Art.SCHEUNE;
                boolean laengsX = Math.abs(p[2]) > Math.abs(p[3]);
                int a = art == Art.WOHNHAUS ? 5 + (int) (e(s, 40) * 1.99) : 5, b = 3;
                int ix = (int) Math.round(hx), iz = (int) Math.round(hz);
                Kante k = gasse(ix, iz);
                if (k.abstand < b + 4.5 || uneben(ix, iz, 7) > 5 || !trocken(ix, iz, 26)) continue;
                boolean frei = true;
                for (Haus n : haeuser) frei &= Math.max(Math.abs(n.x - ix) - (n.laengsX ? n.a : n.b) - (laengsX ? a : b), Math.abs(n.z - iz) - (n.laengsX ? n.b : n.a) - (laengsX ? b : a)) > 3;
                if (!frei) continue;
                // die Tür zeigt zur Gasse
                int tuer = laengsX ? (k.nz > 0 ? 1 : -1) : k.nx > 0 ? 1 : -1;
                haeuser.add(new Haus(art, ix, (int) Math.round(l.land(ix, iz)) + 1, iz, a, b, laengsX, tuer, art == Art.WOHNHAUS, s));
            }
            if (haeuser.size() < 2) continue;
            return new Weiler((int) p[0], (int) Math.round(l.land(p[0], p[1])) + 1, (int) p[1], p[2], p[3], List.copyOf(haeuser), h);
        }
        return null;
    }

    private interface Raster<T> {
        @Nullable
        T in(int gx, int gz);
    }

    private static <T> List<T> nahe(int x, int z, int weit, int raster, Raster<T> r, java.util.function.ToIntFunction<T> px, java.util.function.ToIntFunction<T> pz) {
        List<T> out = new ArrayList<>();
        for (int gx = Math.floorDiv(x - weit, raster) - 1; gx <= Math.floorDiv(x + weit, raster) + 1; gx++) {
            for (int gz = Math.floorDiv(z - weit, raster) - 1; gz <= Math.floorDiv(z + weit, raster) + 1; gz++) {
                // Auf die Gasse gerückt liegt ein Platz manchmal in der Nachbarzelle
                if (Math.abs((gx + 0.5) * raster - x) > raster * 1.2 + weit || Math.abs((gz + 0.5) * raster - z) > raster * 1.2 + weit) continue;
                T t = r.in(gx, gz);
                if (t != null && Math.abs(px.applyAsInt(t) - x) <= weit && Math.abs(pz.applyAsInt(t) - z) <= weit) out.add(t);
            }
        }
        return out;
    }

    public List<Weiler> weilerNahe(int x, int z, int weit) {
        return nahe(x, z, weit, WEILER, (gx, gz) -> merken(weiler, gx, gz, this::weilerBauen).orElse(null), Weiler::x, Weiler::z);
    }

    // ------------------------------------------------------------------ Abteien, Hütten, Türme

    @Nullable
    private Abtei abteiBauen(int gx, int gz) {
        long h = hash(gx, gz, 0x4142544549L);
        boolean heim = gx == Math.floorDiv(mitteX, ABTEI) && gz == Math.floorDiv(mitteZ, ABTEI);
        if (!heim && e(h, 0) > 0.72) return null;
        Klippenland l = land();
        for (int v = 0; v < (heim ? 60 : 9); v++) {
            long q = hash(h, v, 0x4F5254L);
            double x = (gx + 0.15 + 0.7 * e(q, 0)) * ABTEI, z = (gz + 0.15 + 0.7 * e(q, 16)) * ABTEI;
            if (heim) {
                // Eine liegt immer einen Spaziergang von der Ankunft entfernt
                double w = e(q, 0) * Math.PI * 2, s = 250 + 6 * v;
                x = mitteX + Math.cos(w) * s;
                z = mitteZ + Math.sin(w) * s;
            }
            double[] p = aufGasse(x, z);
            if (p == null || Math.hypot(p[0] - mitteX, p[1] - mitteZ) < 190 || !trocken(p[0], p[1], 60)) continue;
            Ort o = l.ort(p[0], p[1]);
            if (!bewirtschaftet(o) || uneben(p[0], p[1], 28) > 12 || !weilerNahe((int) p[0], (int) p[1], 120).isEmpty()) continue;
            return new Abtei((int) Math.round(p[0]), (int) Math.round(l.land(p[0], p[1])) + 1, (int) Math.round(p[1]), Math.abs(p[2]) < Math.abs(p[3]), h);
        }
        return null;
    }

    public List<Abtei> abteienNahe(int x, int z, int weit) {
        return nahe(x, z, weit, ABTEI, (gx, gz) -> merken(abteien, gx, gz, this::abteiBauen).orElse(null), Abtei::x, Abtei::z);
    }

    @Nullable
    private Haus huetteBauen(int gx, int gz) {
        long h = hash(gx, gz, 0x4855455454L);
        if (e(h, 0) > 0.6) return null;
        Klippenland l = land();
        for (int v = 0; v < 8; v++) {
            long q = hash(h, v, 0x4F5254L);
            int x = (int) ((gx + 0.1 + 0.8 * e(q, 0)) * HUETTE), z = (int) ((gz + 0.1 + 0.8 * e(q, 16)) * HUETTE);
            Ort o = l.ort(x, z);
            if (o != Ort.NEBELBERGE && o != Ort.BACHTAL && o != Ort.HOCHKLIPPE || !trocken(x, z, 40) || uneben(x, z, 9) > 5.5) continue;
            if (gasse(x, z).abstand < 16 || !weilerNahe(x, z, 130).isEmpty() || !abteienNahe(x, z, 60).isEmpty()) continue;
            return new Haus(Art.HUETTE, x, (int) Math.round(l.land(x, z)) + 1, z, 4, 3, e(q, 32) < 0.5, e(q, 40) < 0.5 ? 1 : -1, e(h, 32) < 0.6, h);
        }
        return null;
    }

    /** Einzelne Hirtenhütten in den Bergen und auf den Klippen. */
    public List<Haus> huettenNahe(int x, int z, int weit) {
        return nahe(x, z, weit, HUETTE, (gx, gz) -> merken(huetten, gx, gz, this::huetteBauen).orElse(null), Haus::x, Haus::z);
    }

    @Nullable
    private Turm turmBauen(int gx, int gz) {
        long h = hash(gx, gz, 0x5455524DL);
        if (e(h, 0) > 0.7) return null;
        Klippenland l = land();
        for (int v = 0; v < 60; v++) {
            long q = hash(h, v, 0x4F5254L);
            int x = (int) ((gx + e(q, 0)) * TURM), z = (int) ((gz + e(q, 16)) * TURM);
            double k = l.kueste(x, z);
            if (k < 30 || k > 62 || l.ort(x, z) != Ort.HOCHKLIPPE || l.land(x, z) < l.spiegel + 90 || uneben(x, z, 8) > 6) continue;
            return new Turm(x, (int) Math.round(l.land(x, z)) + 1, z, h);
        }
        return null;
    }

    /** Alte Wachtürme nah an der Klippenkante. */
    public List<Turm> tuermeNahe(int x, int z, int weit) {
        return nahe(x, z, weit, TURM, (gx, gz) -> merken(tuerme, gx, gz, this::turmBauen).orElse(null), Turm::x, Turm::z);
    }

    // ------------------------------------------------------------------ Brücken und Leuchttürme

    @Nullable
    private Bruecke brueckeBauen(int gx, int gz) {
        long h = hash(gx, gz, 0x42525545L);
        Klippenland l = land();
        for (int v = 0; v < 4; v++) {
            long q = hash(h, v, 0x4F5254L);
            double[] p = aufGasse((gx + e(q, 0)) * BRUECKE, (gz + e(q, 16)) * BRUECKE);
            if (p == null) continue;
            for (int i = 0; i < 90; i++) {
                double t = (i >> 1) * 5 * ((i & 1) == 0 ? 1 : -1), x = p[0] + p[2] * t, z = p[1] + p[3] * t;
                if (l.bettAbstand(x, z) > 3) continue;
                if (gasse(x, z).abstand > 1.2 || l.kueste(x, z) < 40) break;
                Ort o = l.ort(x, z);
                if (!bewirtschaftet(o)) break;
                double halb = l.bettBreite(x, z) + 2.5;
                // zu schräg über den Bach, das gäbe eine endlose Brücke
                if (l.bettAbstand(x + p[2] * halb * 1.5, z + p[3] * halb * 1.5) < l.bettBreite(x, z) || l.bettAbstand(x - p[2] * halb * 1.5, z - p[3] * halb * 1.5) < l.bettBreite(x, z)) break;
                if (!weilerNahe((int) x, (int) z, 50).isEmpty() || !abteienNahe((int) x, (int) z, 45).isEmpty()) break;
                return new Bruecke((int) Math.round(x), (int) Math.floor(l.spiegel) + 2, (int) Math.round(z), p[2], p[3], halb * 1.35);
            }
        }
        return null;
    }

    public List<Bruecke> brueckenNahe(int x, int z, int weit) {
        List<Bruecke> alle = nahe(x, z, weit + 24, BRUECKE, (gx, gz) -> merken(bruecken, gx, gz, this::brueckeBauen).orElse(null), Bruecke::x, Bruecke::z), out = new ArrayList<>();
        // Dieselbe Stelle lässt sich aus mehreren Zellen finden: Es gilt die westlichste, das wissen auch die Nachbarchunks
        for (Bruecke b : alle) {
            boolean erste = Math.abs(b.x - x) <= weit && Math.abs(b.z - z) <= weit && !out.contains(b);
            for (Bruecke c : alle) erste &= c.equals(b) || Math.hypot(c.x - b.x, c.z - b.z) > 20 || c.x > b.x || c.x == b.x && c.z > b.z;
            if (erste) out.add(b);
        }
        return out;
    }

    /** Alle Leuchttürme dieses Universums: einer auf jedem Kap. */
    public List<Leuchtturm> leuchttuerme() {
        List<Leuchtturm> l = lichter;
        if (l != null) return l;
        Klippenland k = land();
        List<Leuchtturm> out = new ArrayList<>();
        for (Kap c : k.kaps) {
            int x = (int) Math.round(c.spitzeX()), z = (int) Math.round(c.spitzeZ());
            if (k.kueste(x, z) < 13) continue;
            out.add(new Leuchtturm(x, (int) Math.round(k.land(x, z)) + 1, z, c.nx(), c.nz(), 15 + (int) (e(c.seed(), 0) * 5.99), c.seed()));
        }
        return lichter = List.copyOf(out);
    }
}
