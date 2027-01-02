package dev.riftverse.universe.weite;

import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Was in den weiten Welten wo steht (Meilenstein 14b): in der Steppe Lager, Steinkreise und einzelne Bäume, in der Wüste
 * Felsinseln, Wurmgerippe und vom Blitz verglaster Sand. Alles folgt aus dem Seed, deshalb kennen Gelände, Deko und die
 * Regler für Tiere und Bewohner dieselben Stellen, ohne dass etwas gespeichert wird.
 */
public final class WeitePlan {
    /** Abstand der Raster. */
    public static final int LAGER_RASTER = 560, KREIS_RASTER = 840, BAUM_RASTER = 88, FELS_RASTER = 116, GERIPPE_RASTER = 400, GLAS_RASTER = 260;
    /** So weit um die Mitte ist ein Platz ganz eben, und so breit ist der Übergang. */
    private static final int SAUM = 30;

    /** Lager mit Jurten oder Steinkreis: eine ebene Fläche, Oberfläche auf {@code y}. */
    public record Platz(boolean lager, int x, int y, int z, int r, boolean bewohnt, List<Jurte> jurten, long seed) {
    }

    /**
     * @param r     halbe Breite (3 oder 5)
     * @param dx,dz Richtung der Tür, zum Feuer hin
     */
    public record Jurte(int x, int z, int r, int dx, int dz) {
    }

    /** Teich mit Palmen in einem Trockental, Wasserspiegel auf {@code y}. */
    public record Oase(int x, int y, int z, double r) {
    }

    /** Runder Felsbrocken, zum Teil in der Erde. */
    public record Brocken(int x, double y, int z, double r, double flach, long seed) {
    }

    public record Baum(int x, int y, int z, int hoehe, double krone, long seed) {
    }

    /** Felsinsel im Sand: Auf ihr ist man vor dem Wurm sicher. */
    public record Fels(int x, int z, double r, double fuss, double hoehe, double winkel, double streckung) {
    }

    /** Gerippe eines Wurms, halb im Sand. */
    public record Gerippe(int x, int z, double winkel, int rippen, double radius, long seed) {
    }

    private final GenomGelaende g;
    private final long seed;
    private final int mitteX, mitteZ;
    private final boolean steppe, wueste;
    private final SimplexNoise rand;
    private final Map<Long, Optional<Platz>> plaetze = new ConcurrentHashMap<>();
    private static final int OASEN_RASTER = 760, BROCKEN_RASTER = 30;
    private final Map<Long, Optional<Oase>> oasen = new ConcurrentHashMap<>();
    private final Map<Long, Optional<Fels>> felsen = new ConcurrentHashMap<>();

    public WeitePlan(GenomGelaende g, UniverseType typ, long seed, int mitteX, int mitteZ) {
        this.g = g;
        this.seed = seed;
        this.mitteX = mitteX;
        this.mitteZ = mitteZ;
        this.steppe = typ == UniverseType.STEPPE;
        this.klippen = typ == UniverseType.KLIPPEN ? new KlippenPlan(g, seed, mitteX, mitteZ) : null;
        this.wueste = typ == UniverseType.DOPPELSONNEN_WUESTE;
        this.rand = new SimplexNoise(RandomSource.create(UniverseId.mix(seed ^ 0x5745495445L)));
    }

    @Nullable
    private final KlippenPlan klippen;

    /** Bauplätze der Irischen Klippenwelt; nur dort aufrufen. */
    public KlippenPlan klippen() {
        return klippen;
    }

    private long hash(long a, long b, long salz) {
        return UniverseId.mix(seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ salz);
    }

    private static double e(long h, int verschiebung) {
        return ((h >>> verschiebung) & 0xFFFF) / 65535.0;
    }

    private static long schluessel(int gx, int gz, int art) {
        return (gx & 0xFFFFFFFL) << 32 | (gz & 0xFFFFFFFL) << 2 | art;
    }

    private static double glatt(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** Auf das Raster der Dichte gerundet: Dort stimmt die berechnete Höhe genau. */
    private static int vier(double v) {
        return (int) Math.round(v / 4) * 4;
    }

    // ------------------------------------------------------------------ Steppe

    /** Lager ({@code art} 0) oder Steinkreis (1) in dieser Rasterzelle, oder null. */
    @Nullable
    public Platz platzIn(int gx, int gz, int art) {
        if (!steppe) return null;
        // Kein computeIfAbsent: Ein Steinkreis fragt beim Berechnen nach den Lagern ringsum, also wieder in dieser Karte
        long k = schluessel(gx, gz, art);
        Optional<Platz> p = plaetze.get(k);
        if (p == null) plaetze.put(k, p = Optional.ofNullable(art == 0 ? lager(gx, gz) : kreis(gx, gz)));
        return p.orElse(null);
    }

    @Nullable
    private Platz lager(int gx, int gz) {
        long h = hash(gx, gz, 0x4C41474552L);
        boolean heim = gx == Math.floorDiv(mitteX + 130, LAGER_RASTER) && gz == Math.floorDiv(mitteZ + 130, LAGER_RASTER);
        // In der Nähe der Ankunft liegt immer ein bewohntes Lager
        if (!heim && e(h, 0) > 0.62) return null;
        for (int v = 0; v < 8; v++) {
            long q = hash(h, v, 0x4F5254L);
            int x, z;
            if (heim) {
                double w = e(q, 0) * Math.PI * 2, l = 120 + 14 * v;
                x = vier(mitteX + Math.cos(w) * l);
                z = vier(mitteZ + Math.sin(w) * l);
            } else {
                x = vier((gx + 0.22 + 0.56 * e(q, 0)) * LAGER_RASTER);
                z = vier((gz + 0.22 + 0.56 * e(q, 16)) * LAGER_RASTER);
                if (Math.hypot(x - mitteX, z - mitteZ) < 260) continue;
            }
            if (g.flussAbstand(x, z) < g.flussBreite() + 62 && v < 7) continue;
            if (!heim && !g.landschaft().ort(x, z).tiefland()) return null;
            if (g.flussAbstand(x, z) < g.flussBreite() + 40) return null;
            boolean bewohnt = heim || e(h, 16) < 0.68;
            int zahl = 4 + (int) (e(h, 32) * 3.99);
            List<Jurte> jurten = new ArrayList<>();
            double start = e(h, 48) * Math.PI * 2;
            for (int i = 0; i < zahl; i++) {
                int r = i == 0 ? 5 : 3;
                double w = start + i * Math.PI * 2 / (zahl + 0.6), l = (i == 0 ? 17 : 14.5) + 2.5 * e(hash(h, i, 0x4A55L), 0);
                int jx = x + (int) Math.round(Math.cos(w) * l), jz = z + (int) Math.round(Math.sin(w) * l);
                boolean quer = Math.abs(jx - x) >= Math.abs(jz - z);
                jurten.add(new Jurte(jx, jz, r, quer ? -Integer.signum(jx - x) : 0, quer ? 0 : -Integer.signum(jz - z)));
            }
            return new Platz(true, x, (int) Math.round(g.grasland(x, z)), z, 27, bewohnt, List.copyOf(jurten), h);
        }
        return null;
    }

    @Nullable
    private Platz kreis(int gx, int gz) {
        long h = hash(gx, gz, 0x4B52454953L);
        if (e(h, 0) > 0.7) return null;
        int x = vier((gx + 0.2 + 0.6 * e(h, 16)) * KREIS_RASTER), z = vier((gz + 0.2 + 0.6 * e(h, 32)) * KREIS_RASTER);
        if (g.landschaft().fels(x, z) > 0.02 || Math.hypot(x - mitteX, z - mitteZ) < 90 || g.flussAbstand(x, z) < g.flussBreite() + 45) return null;
        // nicht in ein Lager hinein
        for (Platz l : plaetzeNahe(x, z, 90, true)) if (Math.hypot(l.x - x, l.z - z) < 80) return null;
        return new Platz(false, x, (int) Math.round(g.grasland(x, z)) + 1, z, 9 + (int) (e(h, 48) * 4), false, List.of(), h);
    }

    /** Lager oder Steinkreise, deren Mitte höchstens {@code weit} Blöcke entfernt ist. */
    public List<Platz> plaetzeNahe(int x, int z, int weit, boolean lager) {
        List<Platz> out = new ArrayList<>();
        if (!steppe) return out;
        int raster = lager ? LAGER_RASTER : KREIS_RASTER;
        for (int gx = Math.floorDiv(x - weit, raster); gx <= Math.floorDiv(x + weit, raster); gx++) {
            for (int gz = Math.floorDiv(z - weit, raster); gz <= Math.floorDiv(z + weit, raster); gz++) {
                Platz p = platzIn(gx, gz, lager ? 0 : 1);
                if (p != null && Math.hypot(p.x - x, p.z - z) <= weit) out.add(p);
            }
        }
        return out;
    }

    /** Zieht das Gelände rund um Lager und Steinkreise glatt. */
    public double ebnen(int x, int z, double h) {
        for (int art = 0; art < 2; art++) {
            for (Platz p : plaetzeNahe(x, z, 27 + SAUM, art == 0)) {
                double k = 1 - glatt((Math.hypot(p.x - x, p.z - z) - p.r) / SAUM);
                h += (p.y + 0.98 - h) * k;
            }
        }
        return h;
    }

    /** Einzelne Bäume, deren Krone in dieses Rechteck reichen kann. */
    public List<Baum> baeume(int x0, int z0, int x1, int z1) {
        List<Baum> out = new ArrayList<>();
        int rand = 8;
        for (int gx = Math.floorDiv(x0 - rand, BAUM_RASTER); gx <= Math.floorDiv(x1 + rand, BAUM_RASTER); gx++) {
            for (int gz = Math.floorDiv(z0 - rand, BAUM_RASTER); gz <= Math.floorDiv(z1 + rand, BAUM_RASTER); gz++) {
                long h = hash(gx, gz, 0x4241554DL);
                // ein paar Bäume stehen zu zweit oder zu dritt
                int zahl = e(h, 0) > 0.27 ? 0 : e(h, 8) < 0.2 ? 3 : 1;
                double bx = (gx + 0.15 + 0.7 * e(h, 16)) * BAUM_RASTER, bz = (gz + 0.15 + 0.7 * e(h, 32)) * BAUM_RASTER;
                for (int i = 0; i < zahl; i++) {
                    long q = hash(h, i, 0x4BL);
                    int x = vier(bx + (i == 0 ? 0 : (e(q, 0) - 0.5) * 22)), z = vier(bz + (i == 0 ? 0 : (e(q, 16) - 0.5) * 22));
                    if (x + rand < x0 || x - rand > x1 || z + rand < z0 || z - rand > z1) continue;
                    if (g.flussAbstand(x, z) < g.flussBreite() + 4) continue;
                    Landschaft l = g.landschaft();
                    Landschaft.Ort o = l.ort(x, z);
                    if (!o.tiefland() || o == Landschaft.Ort.GRASMEER && e(q, 40) > 0.25 || l.steil(x, z) > 0.6) continue;
                    if (!plaetzeNahe(x, z, 34, true).isEmpty() || !plaetzeNahe(x, z, 22, false).isEmpty()) continue;
                    out.add(new Baum(x, (int) Math.ceil(ebnen(x, z, g.grasland(x, z))) - 1, z, 5 + (int) (e(q, 32) * 3.99), 3 + 1.9 * e(q, 48), q));
                }
            }
        }
        return out;
    }

    /** Eingänge zu Murmeltierbauen in diesem Rechteck: {x, z}. */
    public List<int[]> baue(int x0, int z0, int x1, int z1) {
        List<int[]> out = new ArrayList<>();
        int raster = 72;
        for (int gx = Math.floorDiv(x0 - 8, raster); gx <= Math.floorDiv(x1 + 8, raster); gx++) {
            for (int gz = Math.floorDiv(z0 - 8, raster); gz <= Math.floorDiv(z1 + 8, raster); gz++) {
                long h = hash(gx, gz, 0x4D55524DL);
                if (e(h, 0) > 0.4) continue;
                double bx = (gx + 0.15 + 0.7 * e(h, 16)) * raster, bz = (gz + 0.15 + 0.7 * e(h, 32)) * raster;
                for (int i = 2 + (int) (e(h, 48) * 2.99); i > 0; i--) {
                    long q = hash(h, i, 0x42L);
                    int x = (int) (bx + (e(q, 0) - 0.5) * 15), z = (int) (bz + (e(q, 16) - 0.5) * 15);
                    if (x < x0 || x > x1 || z < z0 || z > z1 || g.flussAbstand(x, z) < g.flussBreite() + 9 || !plaetzeNahe(x, z, 32, true).isEmpty()
                            || !plaetzeNahe(x, z, 18, false).isEmpty()) continue;
                    out.add(new int[]{x, z});
                }
            }
        }
        return out;
    }

    /** Felsbrocken, die in dieses Rechteck reichen können: dicht im Felsgras, einzeln in Hügeln und im Trockental. */
    public List<Brocken> brocken(int x0, int z0, int x1, int z1) {
        List<Brocken> out = new ArrayList<>();
        int rand = 8;
        Landschaft l = g.landschaft();
        for (int gx = Math.floorDiv(x0 - rand, BROCKEN_RASTER); gx <= Math.floorDiv(x1 + rand, BROCKEN_RASTER); gx++) {
            for (int gz = Math.floorDiv(z0 - rand, BROCKEN_RASTER); gz <= Math.floorDiv(z1 + rand, BROCKEN_RASTER); gz++) {
                long h = hash(gx, gz, 0x42524FL);
                int mx = (int) ((gx + 0.1 + 0.8 * e(h, 16)) * BROCKEN_RASTER), mz = (int) ((gz + 0.1 + 0.8 * e(h, 32)) * BROCKEN_RASTER);
                double menge = switch (l.ort(mx, mz)) {
                    case FELSGRAS -> 0.62;
                    case KIESTAL -> 0.22;
                    case GOLDHUEGEL -> 0.12;
                    case GEBIRGE -> 0.16;
                    case WADI -> 0.42;
                    default -> 0;
                };
                if (e(h, 0) > menge || l.steil(mx, mz) > 0.9) continue;
                int zahl = 1 + (int) (e(h, 48) * 3.4);
                for (int i = 0; i < zahl; i++) {
                    long q = hash(h, i, 0x42L);
                    int x = mx + (i == 0 ? 0 : (int) ((e(q, 0) - 0.5) * 13)), z = mz + (i == 0 ? 0 : (int) ((e(q, 16) - 0.5) * 13));
                    double r = (i == 0 ? 2.2 + 2.9 * e(q, 32) * e(q, 32) : 1.1 + 1.5 * e(q, 32));
                    if (x + rand < x0 || x - rand > x1 || z + rand < z0 || z - rand > z1) continue;
                    if (steppe && (g.flussAbstand(x, z) < g.flussBreite() || !plaetzeNahe(x, z, 40, true).isEmpty() || !plaetzeNahe(x, z, 24, false).isEmpty())) continue;
                    if (!steppe && (l.fels(x, z) > 0.1 || oaseBei(x, z, 6) != null)) continue;
                    out.add(new Brocken(x, steppe ? g.grasland(x, z) : sand(x, z), z, r, 0.62 + 0.3 * e(q, 48), q));
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ Wüste

    /** Höhe des Sandes, an einer Oase zu einer Mulde geformt. */
    public double sand(int x, int z) {
        double h = g.duenen(x, z);
        Oase o = oaseBei(x, z, 24);
        if (o == null) return h;
        double d = Math.hypot(x - o.x, z - o.z) + 2.4 * rand.getValue(x / 11.0, z / 11.0);
        if (d < o.r) return o.y - 0.4 - 3.2 * glatt((o.r - d) / 6);
        double k = glatt((d - o.r - 5) / 17);
        return o.y + 1.1 + 0.03 * (d - o.r) + (h - o.y - 1.1) * k;
    }

    @Nullable
    private Oase oaseIn(int gx, int gz) {
        Optional<Oase> o = oasen.get(schluessel(gx, gz, 0));
        if (o == null) oasen.put(schluessel(gx, gz, 0), o = Optional.ofNullable(oaseBauen(gx, gz)));
        return o.orElse(null);
    }

    /** Selten: nur in Trockentälern, und auch dort nicht in jedem (Davids Wunsch). */
    @Nullable
    private Oase oaseBauen(int gx, int gz) {
        Landschaft l = g.landschaft();
        for (int i = 0; i < 24; i++) {
            long h = hash(gx, gz, 0x4F415345L + i);
            int x = vier((gx + 0.1 + 0.8 * e(h, 0)) * OASEN_RASTER), z = vier((gz + 0.1 + 0.8 * e(h, 16)) * OASEN_RASTER);
            if (l.ort(x, z) != Landschaft.Ort.WADI || l.ort(x + 40, z) != Landschaft.Ort.WADI || l.ort(x - 40, z) != Landschaft.Ort.WADI) continue;
            if (l.bettAbstand(x, z) > 7 || l.fels(x, z) > 0.01 || Math.hypot(x - mitteX, z - mitteZ) < 200) continue;
            return e(h, 32) < 0.07 ? new Oase(x, (int) Math.round(l.hoehe(x, z)) - 1, z, 9 + 5 * e(h, 48)) : null;
        }
        return null;
    }

    /** Oase, deren Ufer höchstens {@code rand} Blöcke entfernt ist. */
    @Nullable
    public Oase oaseBei(int x, int z, int weit) {
        if (!wueste) return null;
        int gx = Math.floorDiv(x, OASEN_RASTER), gz = Math.floorDiv(z, OASEN_RASTER);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            // nur Nachbarzellen, die nah genug sind
            if (Math.abs((gx + dx + 0.5) * OASEN_RASTER - x) > OASEN_RASTER * 0.5 + weit + 16 || Math.abs((gz + dz + 0.5) * OASEN_RASTER - z) > OASEN_RASTER * 0.5 + weit + 16) continue;
            Oase o = oaseIn(gx + dx, gz + dz);
            if (o != null && Math.hypot(x - o.x, z - o.z) < o.r + weit) return o;
        }
        return null;
    }

    /** Dattelpalmen: dicht um Oasen, in Gruppen am Rand der Trockentäler. {x, z, Höhe}. */
    public List<int[]> palmen(int x0, int z0, int x1, int z1) {
        List<int[]> out = new ArrayList<>();
        if (steppe) return out;
        int raster = 9, rand = 7;
        Landschaft l = g.landschaft();
        for (int gx = Math.floorDiv(x0 - rand, raster); gx <= Math.floorDiv(x1 + rand, raster); gx++) {
            for (int gz = Math.floorDiv(z0 - rand, raster); gz <= Math.floorDiv(z1 + rand, raster); gz++) {
                long h = hash(gx, gz, 0x50414C4DL);
                int x = (int) ((gx + 0.1 + 0.8 * e(h, 0)) * raster), z = (int) ((gz + 0.1 + 0.8 * e(h, 16)) * raster);
                if (x + rand < x0 || x - rand > x1 || z + rand < z0 || z - rand > z1 || l.ort(x, z) != Landschaft.Ort.WADI) continue;
                Oase o = oaseBei(x, z, 16);
                double menge;
                if (o != null) {
                    double d = Math.hypot(x - o.x, z - o.z) - o.r;
                    menge = d < 3 ? 0 : 0.75;
                } else {
                    double b = l.bettAbstand(x, z);
                    menge = b < 13 || b > 42 ? 0 : 0.55 * glatt(l.flecken(x, z, 95) * 2.2 - 0.35);
                }
                if (e(h, 32) < menge && l.steil(x, z) < 0.7) out.add(new int[]{x, z, 6 + (int) (e(h, 48) * 7.99)});
            }
        }
        return out;
    }

    @Nullable
    private Fels felsIn(int gx, int gz) {
        return felsen.computeIfAbsent(schluessel(gx, gz, 0), k -> Optional.ofNullable(felsBauen(gx, gz))).orElse(null);
    }

    @Nullable
    private Fels felsBauen(int gx, int gz) {
        // Man kommt immer auf Fels an
        if (gx == Math.floorDiv(mitteX, FELS_RASTER) && gz == Math.floorDiv(mitteZ, FELS_RASTER)) {
            return new Fels(mitteX, mitteZ, 22, g.duenen(mitteX, mitteZ), 3.5, 0, 1);
        }
        long h = hash(gx, gz, 0x46454C53L);
        if (e(h, 0) > 0.66) return null;
        double x = (gx + 0.25 + 0.5 * e(h, 16)) * FELS_RASTER, z = (gz + 0.25 + 0.5 * e(h, 32)) * FELS_RASTER;
        long q = UniverseId.mix(h);
        double gross = e(q, 0);
        Landschaft l = g.landschaft();
        if (l.fels(x, z) > 0.04) return null;
        if (l.ort(x, z) == Landschaft.Ort.RIPPELSAND) {
            // Zwischen den flachen Rippeldünen stehen die großen Massive der Landschaft, dazu ein paar Felsinseln
            if (e(h, 0) > 0.2) return null;
            return new Fels((int) x, (int) z, 10 + 20 * gross * gross, g.duenen(x, z), 7 + 30 * gross * (0.5 + 0.5 * e(q, 16)), e(q, 32) * Math.PI, 1 + 0.9 * e(q, 48));
        }
        // Im Dünenmeer selbst soll vor allem Sand sein
        if (gross > (l.ort(x, z) == Landschaft.Ort.DUENENMEER ? 0.4 : 0.3)) return null;
        gross *= 2.2;
        return new Fels((int) x, (int) z, 7 + 15 * gross * gross, g.duenen(x, z), 4 + 17 * e(q, 16) * (0.35 + 0.65 * gross), e(q, 32) * Math.PI, 1 + 0.9 * e(q, 48));
    }

    /** Oberkante des Felsens an dieser Stelle, oder NaN, wo nur Sand ist. */
    public double felsOben(int x, int z) {
        double best = Double.NaN;
        int gx = Math.floorDiv(x, FELS_RASTER), gz = Math.floorDiv(z, FELS_RASTER);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Fels f = felsIn(gx + dx, gz + dz);
                if (f == null) continue;
                double ox = x - f.x, oz = z - f.z;
                if (ox * ox + oz * oz > 92 * 92) continue;
                double c = Math.cos(f.winkel), s = Math.sin(f.winkel), u = (ox * c + oz * s) / f.streckung, v = -ox * s + oz * c;
                double d = Math.sqrt(u * u + v * v) / f.r * (1 + 0.22 * rand.getValue(x / 9.0, z / 9.0) + 0.16 * rand.getValue(x / 23.0 + 7, z / 23.0));
                if (d >= 1.12) continue;
                // zwei Stufen: ein breiter Sockel und darauf ein steiler Kern
                double oben = f.fuss + f.hoehe * (0.42 * glatt((1.12 - d) / 0.2) + 0.58 * glatt((0.66 - d) / 0.16)) + (f.hoehe < 4 ? 0.3 : 0.7) * rand.getValue(x / 7.0, z / 7.0);
                if (d > 1.05) oben = f.fuss - 2;
                if (Double.isNaN(best) || oben > best) best = oben;
            }
        }
        return best;
    }

    /** Wurmgerippe, die in dieses Rechteck reichen können. */
    public List<Gerippe> gerippe(int x0, int z0, int x1, int z1) {
        List<Gerippe> out = new ArrayList<>();
        int rand = 46;
        for (int gx = Math.floorDiv(x0 - rand, GERIPPE_RASTER); gx <= Math.floorDiv(x1 + rand, GERIPPE_RASTER); gx++) {
            for (int gz = Math.floorDiv(z0 - rand, GERIPPE_RASTER); gz <= Math.floorDiv(z1 + rand, GERIPPE_RASTER); gz++) {
                long h = hash(gx, gz, 0x474552L);
                if (e(h, 0) > 0.72) continue;
                int x = vier((gx + 0.2 + 0.6 * e(h, 16)) * GERIPPE_RASTER), z = vier((gz + 0.2 + 0.6 * e(h, 32)) * GERIPPE_RASTER);
                if (x + rand < x0 || x - rand > x1 || z + rand < z0 || z - rand > z1 || Math.hypot(x - mitteX, z - mitteZ) < 70) continue;
                long q = UniverseId.mix(h);
                double w = e(h, 48) * Math.PI * 2;
                // nur im offenen Sand, nicht auf Fels
                boolean frei = true;
                for (int i = -2; i <= 2 && frei; i++) {
                    int px = (int) (x + Math.cos(w) * i * 14), pz = (int) (z + Math.sin(w) * i * 14);
                    frei = g.formBei(px, pz) == dev.riftverse.universe.UniverseProfile.Terrain.DUENEN && Double.isNaN(felsOben(px, pz)) && g.landschaft().fels(px, pz) < 0.05;
                }
                if (frei) out.add(new Gerippe(x, z, w, 8 + (int) (e(q, 0) * 5.99), 5.4 + 3.4 * e(q, 16), q));
            }
        }
        return out;
    }

    /** Stellen, an denen schon einmal ein Blitz eingeschlagen ist: {x, z}. */
    public List<int[]> blitzglas(int x0, int z0, int x1, int z1) {
        List<int[]> out = new ArrayList<>();
        int rand = 5;
        for (int gx = Math.floorDiv(x0 - rand, GLAS_RASTER); gx <= Math.floorDiv(x1 + rand, GLAS_RASTER); gx++) {
            for (int gz = Math.floorDiv(z0 - rand, GLAS_RASTER); gz <= Math.floorDiv(z1 + rand, GLAS_RASTER); gz++) {
                long h = hash(gx, gz, 0x474C4153L);
                if (e(h, 0) > 0.5) continue;
                int x = vier((gx + 0.1 + 0.8 * e(h, 16)) * GLAS_RASTER), z = vier((gz + 0.1 + 0.8 * e(h, 32)) * GLAS_RASTER);
                if (x + rand < x0 || x - rand > x1 || z + rand < z0 || z - rand > z1 || g.landschaft().fels(x, z) > 0.05) continue;
                out.add(new int[]{x, z});
            }
        }
        return out;
    }
}
