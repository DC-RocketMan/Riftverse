package dev.riftverse.universe.lumora;

import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.dichte.Gelaende;
import dev.riftverse.universe.dichte.Regionskarte;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gelände von Lumora (Meilenstein 12a): ein Regenwald am Boden (Y 55 bis 95) und darüber schwebende Berge, deren
 * Spitzen bei Y 220 bis 300 nach unten hängen und deren Gipfelflächen bei Y 330 bis 460 liegen.
 * <p>
 * Die Karte ist fest (M12-03): Lage, Größe und Form aller Berge hängen nur an einem festen Seed, Lumora sieht also in
 * jeder Welt gleich aus. Die Berge sind nicht alle Kegel. Jeder Berg hat einen Wandanteil: 0 ist ein umgedrehter
 * Kegel, 1 ein Block mit senkrechten Wänden, der oben nicht breiter ist als in der Mitte (Davids Verbesserung zu
 * M12-03). Rauschen macht die Kanten zerklüftet, unten hängen Grate und Zapfen.
 * <p>
 * Der Boden gehört zu sechs Regionen auf einer Voronoi-Karte (M12-12); dazu kommen die Gischtgärten unter den großen
 * Wasserfällen und der Berggarten auf den Bergen. Jede Region hat ihre eigene Bodenform, an den Grenzen gehen die
 * Formen weich ineinander über.
 */
public final class LumoraGelaende implements Gelaende {

    /** Wasserspiegel von Flüssen, Seen und Sumpf. */
    public static final int WASSER = 63;
    /** Ankunft (muss zu {@code Einzigartig} passen): oben auf dem Aussichtsfelsen im Kronenwald (M12-07). */
    public static final int ANKUNFT_DX = -60, ANKUNFT_DZ = 80, FELS_Y = 134;
    /** Ab dieser Höhe gehört alles Feste zu einem schwebenden Berg. */
    public static final int BERG_Y = 160;
    /** Unter dieser Höhe löst sich ein Wasserfall in Gischt auf (M12-05). */
    public static final int GISCHT_Y = 100;
    /** Halbmesser der Gischtgärten um den Fuß eines großen Wasserfalls. */
    public static final double GISCHT_R = 48;
    /** Halbe Breite, über die zwei Bodenformen ineinander übergehen. */
    private static final double UEBERGANG = 70;
    /** Fester Seed der Karte. */
    private static final long KARTE = 0x4C554D4F5241L;

    /** Die acht Regionen (M12-12); die ersten sechs teilen sich die Bodenkarte. */
    public enum Region {
        KRONENWALD("lumora_kronenwald"), FARNSCHLUCHTEN("lumora_farnschluchten"), SPORENTAL("lumora_sporental"),
        BLUETENLICHTUNGEN("lumora_bluetenlichtungen"), LEUCHTSUMPF("lumora_leuchtsumpf"),
        WURZELKATHEDRALE("lumora_wurzelkathedrale"), GISCHTGAERTEN("lumora_gischtgaerten"), BERGGARTEN("lumora_berggarten");

        public final String biom;

        Region(String biom) {
            this.biom = biom;
        }

        /** Regionen der Bodenkarte. */
        public static final int BODEN = 6;
    }

    /**
     * Ein schwebender Berg.
     *
     * @param r      Halbmesser der Gipfelfläche
     * @param spitze unterste Höhe der Spitze
     * @param gipfel mittlere Höhe der Gipfelfläche
     * @param wand   0 = umgedrehter Kegel, 1 = senkrechte Wände
     * @param riese  einer der drei Riesenberge
     */
    public record Berg(int x, int z, double r, int spitze, int gipfel, double wand, boolean riese, int nummer) {
        double reichweite() {
            return r * 1.45 + 6;
        }
    }

    /** Ein kleiner Felsbrocken, der neben einem Berg schwebt (Trabant). */
    public record Trabant(int x, int y, int z, double r) {
    }

    /**
     * Ein Wasserfall: fällt am Rand eines Bergs von {@code oben} bis {@link #GISCHT_Y} (M12-05).
     *
     * @param x,z   Spalte der fallenden Wassersäule (gleich neben der Felswand)
     * @param ix,iz ein Punkt auf der Gipfelfläche, an dem die Quelle liegt
     * @param gross große Fälle (an Riesen und großen Bergen) bekommen Gischtgärten am Boden
     */
    public record Fall(int x, int z, int oben, int ix, int iz, Berg berg, boolean gross) {
    }

    /**
     * Ein Wunderort (M12-14), einer je Region. Die Namen ({@code lumora.riftverse.wunder.<id>}) sind feste Platzhalter
     * für spätere Storylines (M12-21).
     */
    public record Wunderort(String id, int x, int z, Region region) {
    }

    private final Regionskarte regionen;
    private final int mitteX, mitteZ;
    private final List<Wunderort> wunder;
    private final List<Berg> berge;
    private final List<Trabant> trabanten;
    private final List<Fall> faelle;
    /** Berge und Trabanten nach einem groben Raster, damit eine Spalte nur ihre Nachbarn fragt. */
    private final Map<Long, List<Object>> raster = new HashMap<>();
    private static final int RASTER = 128;

    private final SimplexNoise grund, huegel, detail, schlucht, sumpf, fluss, flussWarp, knolle, kathedrale, gipfelN, boden;
    private final ImprovedNoise lappen, rippe, rauh, wandN, schicht;

    public LumoraGelaende(int cellX, int cellZ, Regionskarte regionen) {
        this.regionen = regionen;
        this.mitteX = Multiverse.cellCenter(dev.riftverse.universe.UniverseType.LUMORA, cellX);
        this.mitteZ = Multiverse.cellCenter(dev.riftverse.universe.UniverseType.LUMORA, cellZ);
        RandomSource r = RandomSource.create(KARTE);
        this.grund = new SimplexNoise(r);
        this.huegel = new SimplexNoise(r);
        this.detail = new SimplexNoise(r);
        this.schlucht = new SimplexNoise(r);
        this.sumpf = new SimplexNoise(r);
        this.fluss = new SimplexNoise(r);
        this.flussWarp = new SimplexNoise(r);
        this.knolle = new SimplexNoise(r);
        this.kathedrale = new SimplexNoise(r);
        this.gipfelN = new SimplexNoise(r);
        this.boden = new SimplexNoise(r);
        this.lappen = new ImprovedNoise(r);
        this.rippe = new ImprovedNoise(r);
        this.rauh = new ImprovedNoise(r);
        this.wandN = new ImprovedNoise(r);
        this.schicht = new ImprovedNoise(r);

        this.berge = Collections.unmodifiableList(bergeLegen(RandomSource.create(KARTE ^ 0x4245524745L)));
        this.trabanten = Collections.unmodifiableList(trabantenLegen(RandomSource.create(KARTE ^ 0x5452414BL)));
        for (Berg b : berge) eintragen(b, b.x(), b.z(), b.reichweite());
        for (Trabant t : trabanten) eintragen(t, t.x(), t.z(), t.r() * 1.6 + 4);
        this.faelle = Collections.unmodifiableList(faelleLegen(RandomSource.create(KARTE ^ 0x46414C4CL)));
        this.wunder = Collections.unmodifiableList(wunderLegen());
    }

    /** Sucht für jede Region einen Wunderort, möglichst nahe der Mitte. */
    private List<Wunderort> wunderLegen() {
        List<Wunderort> out = new ArrayList<>();
        int ax = ankunftX(), az = ankunftZ();
        // Mutterbaum: im Kronenwald in Sichtweite der Ankunft
        out.add(suchen("mutterbaum", Region.KRONENWALD, ax + 110, az + 40, 34));
        out.add(suchen("tausend_tropfen", Region.FARNSCHLUCHTEN, mitteX, mitteZ, 30));
        out.add(suchen("hexenring", Region.SPORENTAL, mitteX, mitteZ, 26));
        out.add(suchen("schwebsamen", Region.BLUETENLICHTUNGEN, mitteX, mitteZ, 34));
        out.add(suchen("spiegelteich", Region.LEUCHTSUMPF, mitteX, mitteZ, 34));
        out.add(suchen("kathedralenwurzel", Region.WURZELKATHEDRALE, mitteX, mitteZ, 34));
        // Fall der sieben Bögen: der erste Fall des ersten Riesenbergs, der zur Ankunft zeigt
        Fall erster = null;
        for (Fall f : faelle) if (f.berg().nummer() == 0 && f.gross() && erster == null) erster = f;
        if (erster != null) out.add(new Wunderort("sieben_boegen", erster.x(), erster.z(), Region.GISCHTGAERTEN));
        // Gipfelhain: oben auf dem ersten Riesenberg
        Berg g = berge.get(0);
        out.add(new Wunderort("gipfelhain", g.x(), g.z(), Region.BERGGARTEN));
        return out;
    }

    private Wunderort suchen(String id, Region r, int sx, int sz, int rand) {
        for (int rad = 0; rad < 1800; rad += 24) {
            for (int k = 0; k < Math.max(1, rad / 12); k++) {
                double w = k * Math.PI * 2 / Math.max(1, rad / 12);
                int x = sx + (int) (rad * Math.cos(w)), z = sz + (int) (rad * Math.sin(w));
                if (passt(r, x, z, rand)) return new Wunderort(id, x, z, r);
            }
        }
        return new Wunderort(id, sx, sz, r);
    }

    private boolean passt(Region r, int x, int z, int rand) {
        if (Math.hypot(x - ankunftX(), z - ankunftZ()) < rand + 40) return false;
        for (int[] d : new int[][]{{0, 0}, {rand, 0}, {-rand, 0}, {0, rand}, {0, -rand}}) {
            int px = x + d[0], pz = z + d[1];
            if (Region.values()[regionen.bei(px, pz).art()] != r || regionen.bei(px, pz).abstand() < 20) return false;
            if (gischtNahe(px, pz) < GISCHT_R + 10) return false;
            double h = bodenHoehe(px, pz);
            if (r != Region.LEUCHTSUMPF && h < WASSER + 1) return false;
        }
        return true;
    }

    public List<Wunderort> wunder() {
        return wunder;
    }

    // ------------------------------------------------------------------ Karte

    public int ankunftX() {
        return mitteX + ANKUNFT_DX;
    }

    public int ankunftZ() {
        return mitteZ + ANKUNFT_DZ;
    }

    private List<Berg> bergeLegen(RandomSource r) {
        List<Berg> out = new ArrayList<>();
        int ax = ankunftX(), az = ankunftZ();
        // Die drei Riesenberge: einer gleich in Sichtweite der Ankunft, mit dem Wasserfall zur Ankunft hin
        int[][] riesen = {{140, -125, 118}, {-760, -520, 112}, {700, 720, 124}};
        for (int[] g : riesen) {
            int spitze = 214 + r.nextInt(14);
            out.add(new Berg(mitteX + g[0], mitteZ + g[1], g[2], spitze, 430 + r.nextInt(25), 0.2 + r.nextDouble() * 0.5,
                    true, out.size()));
        }
        // 32 weitere: dicht in der Mitte, locker nach außen; kein Berg direkt über der Ankunft
        int versuche = 0;
        while (out.size() < 35 && versuche++ < 4000) {
            double weite = out.size() < 25 ? 1150 : 1650;
            int x = mitteX + (int) ((r.nextDouble() * 2 - 1) * weite);
            int z = mitteZ + (int) ((r.nextDouble() * 2 - 1) * weite);
            double u = r.nextDouble();
            double rad = 28 + 70 * u * u;
            boolean frei = Math.hypot(x - ax, z - az) > rad * 1.5 + 40;
            for (Berg b : out) {
                if (Math.hypot(x - b.x(), z - b.z()) < (rad + b.r()) * 1.25 + 50) {
                    frei = false;
                    break;
                }
            }
            if (!frei) continue;
            // Form: etwa 40 % Kegel, 35 % gemischt, 25 % senkrechte Wände
            double f = r.nextDouble();
            double wand = f < 0.4 ? r.nextDouble() * 0.25 : f < 0.75 ? 0.35 + r.nextDouble() * 0.35 : 0.85 + r.nextDouble() * 0.15;
            int spitze = 222 + r.nextInt(78);
            int koerper = (int) Mth.clamp(rad * 1.35 + 20 + r.nextInt(40), 55, 200);
            int gipfel = Math.min(455, Math.max(330, spitze + koerper));
            out.add(new Berg(x, z, rad, Math.min(spitze, gipfel - 50), gipfel, wand, false, out.size()));
        }
        return out;
    }

    private List<Trabant> trabantenLegen(RandomSource r) {
        List<Trabant> out = new ArrayList<>();
        for (Berg b : berge) {
            int n = (b.riese() ? 4 : 1) + r.nextInt(b.riese() ? 4 : 3);
            for (int i = 0; i < n; i++) {
                double w = r.nextDouble() * Math.PI * 2;
                double ab = b.r() * (1.25 + r.nextDouble() * 0.6) + 12;
                double rad = 5 + r.nextDouble() * (b.riese() ? 13 : 8);
                int y = b.spitze() + (int) ((b.gipfel() - b.spitze()) * (0.35 + r.nextDouble() * 0.55));
                out.add(new Trabant(b.x() + (int) (Math.cos(w) * ab), y, b.z() + (int) (Math.sin(w) * ab), rad));
            }
        }
        return out;
    }

    /** Wasserfälle am Rand: Riesen 3, große Berge 1 bis 2, kleine manchmal einen. */
    private List<Fall> faelleLegen(RandomSource r) {
        List<Fall> out = new ArrayList<>();
        int ax = ankunftX(), az = ankunftZ();
        for (Berg b : berge) {
            int n = b.riese() ? 3 : b.r() > 60 ? 1 + r.nextInt(2) : r.nextFloat() < 0.45f ? 1 : 0;
            double start = r.nextDouble() * Math.PI * 2;
            // Der erste Riese zeigt seinen ersten Fall zur Ankunft
            if (b.nummer() == 0) start = Math.atan2(az - b.z(), ax - b.x());
            for (int i = 0; i < n; i++) {
                double w = start + i * (Math.PI * 2 / n) + (i == 0 ? 0 : (r.nextDouble() - 0.5) * 0.8);
                Fall f = fall(b, w, b.riese() || b.r() > 60);
                if (f != null) out.add(f);
            }
        }
        return out;
    }

    /** Sucht entlang eines Strahls den Rand der Gipfelfläche und setzt die Wassersäule gleich davor. */
    @Nullable
    private Fall fall(Berg b, double w, boolean gross) {
        double cos = Math.cos(w), sin = Math.sin(w);
        int letzte = -1;
        for (int s = (int) (b.r() * 0.4); s < b.r() * 1.6; s++) {
            int x = b.x() + (int) Math.round(cos * s), z = b.z() + (int) Math.round(sin * s);
            int oben = (int) Math.floor(gipfelFlaeche(b, x, z, s));
            if (bergDichte(b, x, oben - 2, z) > 0 && bergDichte(b, x, oben - 10, z) > 0) letzte = s;
            else if (letzte > 0 && s > letzte + 3) break;
        }
        if (letzte < 0) return null;
        // Gleich vor dem Rand eine Spalte suchen, unter der bis zur Spitze kein Fels liegt
        for (int aus = 2; aus < 16; aus++) {
            int fx = b.x() + (int) Math.round(cos * (letzte + aus)), fz = b.z() + (int) Math.round(sin * (letzte + aus));
            boolean frei = true;
            for (int y = (int) b.gipfel() + 20; y > b.spitze() - 85 && frei; y -= 4) {
                if (bergDichte(b, fx, y, fz) > -0.2) frei = false;
            }
            for (Trabant t : trabanten) {
                if (Math.hypot(fx - t.x(), fz - t.z()) < t.r() + 3) frei = false;
            }
            if (!frei) continue;
            int ix = b.x() + (int) Math.round(cos * (letzte - 5)), iz = b.z() + (int) Math.round(sin * (letzte - 5));
            int obenFall = (int) Math.floor(gipfelFlaeche(b, ix, iz, Math.hypot(ix - b.x(), iz - b.z())));
            return new Fall(fx, fz, obenFall, ix, iz, b, gross);
        }
        return null;
    }

    private void eintragen(Object o, int x, int z, double weite) {
        int x0 = Math.floorDiv((int) (x - weite), RASTER), x1 = Math.floorDiv((int) (x + weite), RASTER);
        int z0 = Math.floorDiv((int) (z - weite), RASTER), z1 = Math.floorDiv((int) (z + weite), RASTER);
        for (int gx = x0; gx <= x1; gx++) {
            for (int gz = z0; gz <= z1; gz++) {
                raster.computeIfAbsent(schluessel(gx, gz), k -> new ArrayList<>()).add(o);
            }
        }
    }

    private static long schluessel(int gx, int gz) {
        return ((long) gx << 32) ^ (gz & 0xFFFFFFFFL);
    }

    private List<Object> nahe(int x, int z) {
        List<Object> l = raster.get(schluessel(Math.floorDiv(x, RASTER), Math.floorDiv(z, RASTER)));
        return l == null ? List.of() : l;
    }

    /** Liegt ein Berg oder Trabant höchstens {@code rand} Blöcke weiter als seine Reichweite? */
    public boolean bergNahe(int x, int z, int rand) {
        for (Object o : nahe(x, z)) {
            if (o instanceof Berg b && Math.hypot(x - b.x(), z - b.z()) < b.reichweite() + rand) return true;
            if (o instanceof Trabant t && Math.hypot(x - t.x(), z - t.z()) < t.r() * 1.6 + rand) return true;
        }
        return false;
    }

    public List<Berg> berge() {
        return berge;
    }

    public List<Fall> faelle() {
        return faelle;
    }

    public List<Trabant> trabanten() {
        return trabanten;
    }

    public Regionskarte regionen() {
        return regionen;
    }

    // ------------------------------------------------------------------ Hilfen

    private static double fbm(SimplexNoise n, double x, double z, int oktaven) {
        double sum = 0, amp = 1, freq = 1, norm = 0;
        for (int i = 0; i < oktaven; i++) {
            sum += n.getValue(x * freq, z * freq) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.0;
        }
        return sum / norm;
    }

    private static double grat(SimplexNoise n, double x, double z, int oktaven) {
        double sum = 0, amp = 1, freq = 1, norm = 0;
        for (int i = 0; i < oktaven; i++) {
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

    // ------------------------------------------------------------------ Boden

    /** Bodenhöhe einer Region (ohne Flüsse). */
    private double formHoehe(int art, double x, double z) {
        double basis = 72 + 6 * fbm(grund, x / 520.0, z / 520.0, 2);
        return switch (art) {
            // Kronenwald: hügeliger Regenwald, in den Senken Seen
            case 0 -> basis + 13 * fbm(huegel, x / 190.0, z / 190.0, 3) + 3 * fbm(detail, x / 38.0, z / 38.0, 2);
            // Farnschluchten: Hochfläche, in die enge, tiefe Täler geschnitten sind
            case 1 -> {
                double hoch = basis + 18 + 5 * fbm(huegel, x / 150.0, z / 150.0, 2);
                // zwei Talsysteme, schmal und tief, mit steilen Wänden
                double v1 = 1 - Math.abs(schlucht.getValue(x / 210.0, z / 210.0));
                double v2 = 1 - Math.abs(schlucht.getValue(x / 140.0 + 31.7, z / 140.0 - 12.3));
                double tal = Math.max(glatt((v1 - 0.9) / 0.06), 0.85 * glatt((v2 - 0.93) / 0.05));
                yield hoch - tal * (hoch - 59) + 1.5 * fbm(detail, x / 20.0, z / 20.0, 1);
            }
            // Sporental: flache Mulde mit runden Kuppen
            case 2 -> {
                double k = Math.max(0, knolle.getValue(x / 55.0, z / 55.0));
                yield basis - 3 + 4 * fbm(huegel, x / 210.0, z / 210.0, 2) + 9 * k * k;
            }
            // Blütenlichtungen: offene, sanfte Wiesen
            case 3 -> basis + 1 + 3 * fbm(huegel, x / 260.0, z / 260.0, 2) + 1.5 * fbm(detail, x / 70.0, z / 70.0, 2);
            // Leuchtsumpf: flach am Wasserspiegel, voller kleiner Tümpel
            case 4 -> WASSER + 0.7 + 1.6 * fbm(sumpf, x / 46.0, z / 46.0, 3) + 0.7 * fbm(detail, x / 11.0, z / 11.0, 1);
            // Wurzelkathedrale: bewegte Hügel mit Felsrücken
            default -> basis + 4 + 10 * fbm(huegel, x / 160.0, z / 160.0, 3) + 6 * grat(kathedrale, x / 95.0, z / 95.0, 2);
        };
    }

    /** Bodenhöhe mit weichen Übergängen, Flüssen, den Becken unter den Wasserfällen und dem Aussichtsfelsen. */
    public double bodenHoehe(int x, int z) {
        Regionskarte.Region reg = regionen.bei(x, z);
        double h = formHoehe(reg.art(), x, z);
        if (reg.nachbar() != reg.art() && reg.abstand() < UEBERGANG) {
            double w = 0.5 * (1 - reg.abstand() / UEBERGANG);
            h = h * (1 - w) + formHoehe(reg.nachbar(), x, z) * w;
        }
        // Flüsse: schmale, gewundene Rinnen bis knapp unter den Wasserspiegel
        double wx = x + 60 * flussWarp.getValue(x / 300.0, z / 300.0), wz = z + 60 * flussWarp.getValue(z / 300.0 + 40, x / 300.0);
        double f = Math.abs(fluss.getValue(wx / 760.0, wz / 760.0));
        if (f < 0.05 && h > WASSER - 3.5) {
            double t = glatt(1 - f / 0.05);
            h = h + (WASSER - 3.5 - h) * t;
        }
        // Becken unter den großen Wasserfällen
        for (Fall fa : faelle) {
            if (!fa.gross()) continue;
            double d = Math.hypot(x - fa.x(), z - fa.z());
            if (d < 18) h = h + (WASSER - 2 - h) * glatt(1 - (d - 7) / 11) * 0.95;
        }
        return h;
    }

    /** Region an einer Stelle, gestreut im Saum (für Pflanzen und Böden). */
    public Region region(int x, int y, int z) {
        if (y >= BERG_Y) {
            for (Object o : nahe(x, z)) {
                if (o instanceof Berg b && Math.hypot(x - b.x(), z - b.z()) < b.r() * 1.3 + 8) return Region.BERGGARTEN;
                if (o instanceof Trabant t && Math.hypot(x - t.x(), z - t.z()) < t.r() * 1.6) return Region.BERGGARTEN;
            }
        }
        if (gischtNahe(x, z) < GISCHT_R) return Region.GISCHTGAERTEN;
        Regionskarte.Region reg = regionen.bei(x, z);
        return Region.values()[reg.gestreut(x, z, regionen.seed())];
    }

    /** Region ohne Streuung (für Biome). */
    public Region biomRegion(int x, int y, int z) {
        if (y >= BERG_Y) {
            for (Object o : nahe(x, z)) {
                if (o instanceof Berg b && Math.hypot(x - b.x(), z - b.z()) < b.r() * 1.3 + 8) return Region.BERGGARTEN;
            }
        }
        if (gischtNahe(x, z) < GISCHT_R) return Region.GISCHTGAERTEN;
        return Region.values()[regionen.bei(x, z).art()];
    }

    /** Abstand zum Fuß des nächsten großen Wasserfalls (mit etwas Rauschen am Rand). */
    public double gischtNahe(int x, int z) {
        double best = Double.MAX_VALUE;
        for (Fall f : faelle) {
            if (!f.gross()) continue;
            double d = Math.hypot(x - f.x(), z - f.z());
            if (d < best) best = d;
        }
        if (best > GISCHT_R + 20) return best;
        return best + 10 * detail.getValue(x / 25.0 + 7.7, z / 25.0);
    }

    // ------------------------------------------------------------------ Berge

    /** Gipfelfläche: sanfte Hügel, zum Rand hin abgerundet. */
    private double gipfelFlaeche(Berg b, int x, int z, double d) {
        double h = b.gipfel() + (b.riese() ? 12 : 7) * fbm(gipfelN, x / 70.0, z / 70.0, 3);
        double rand = glatt((d / b.r() - 0.78) / 0.4);
        return h - rand * (b.wand() > 0.7 ? 3 : 10);
    }

    /** Halbmesser des Bergs in der Höhe t (0 = Spitze, 1 = Gipfel), als Anteil von {@link Berg#r()}. */
    private static double profil(Berg b, double t) {
        t = Mth.clamp(t, 0, 1);
        double kegel = Math.pow(t, 0.82);
        // Wände: schnell auf volle Breite, dann senkrecht, oben eher etwas schmaler als in der Mitte
        double wand = Math.sqrt(glatt(t / 0.32)) * (1 - 0.07 * glatt((t - 0.72) / 0.28));
        return kegel + (wand - kegel) * b.wand();
    }

    /**
     * Wie weit die Unterseite an dieser Stelle nach unten gezogen ist: In einem Raster von etwa 16 Blöcken hängt in
     * manchen Zellen ein Zapfen, spitz zulaufend und unterschiedlich lang.
     */
    private double zapfen(Berg b, int x, int z) {
        final double zelle = b.riese() ? 19 : 15;
        int gx = (int) Math.floor(x / zelle), gz = (int) Math.floor(z / zelle);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(gx + dx, gz + dz, 0x5A4150L + b.nummer());
                if (einheit(h, 48) > 0.55) continue;
                double px = (gx + dx + 0.2 + 0.6 * einheit(h, 0)) * zelle, pz = (gz + dz + 0.2 + 0.6 * einheit(h, 16)) * zelle;
                double rad = zelle * (0.35 + 0.3 * einheit(h, 32));
                double d = Math.hypot(x - px, z - pz);
                if (d >= rad) continue;
                double laenge = (12 + 46 * einheit(h, 40)) * Math.min(1.3, b.r() / 55.0);
                double k = 1 - d / rad;
                best = Math.max(best, laenge * k * Math.sqrt(k));
            }
        }
        return best;
    }

    /** Dichte eines Bergs an einer Stelle. */
    private double bergDichte(Berg b, int x, int y, int z) {
        return bergDichte(b, x, y, z, zapfen(b, x, z));
    }

    private double bergDichte(Berg b, int x, int y, int z, double zapfen) {
        double dx = x - b.x(), dz = z - b.z();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > b.reichweite() || y < b.spitze() - 80 || y > b.gipfel() + 30) return -1;
        double hoehe = b.gipfel() - b.spitze();
        double t0 = (y - b.spitze()) / hoehe;
        // Zapfen ziehen die untere Hälfte nach unten
        double zug = zapfen * (1 - glatt(t0 / 0.55));
        double t = (y + zug - b.spitze()) / hoehe;
        double ux = d > 0.01 ? dx / d : 1, uz = d > 0.01 ? dz / d : 0;
        double unten = 1 - Mth.clamp(t, 0, 1);
        // Lappen: unregelmäßiger Umriss; Rippen: senkrechte Grate, vor allem unten
        double lap = lappen.noise(x / (b.r() * 0.55), y / 45.0, z / (b.r() * 0.55));
        double rip = rippe.noise(ux * 2.6 + b.nummer() * 3.1, y / 70.0, uz * 2.6);
        double fein = rauh.noise(x / 9.0, y / 7.0, z / 9.0);
        double rr = b.r() * profil(b, t) * (1 + 0.17 * lap + (0.06 + 0.2 * unten) * rip) + 3 * fein;
        double seite = (rr - d) / 3.0;
        // Wände der Wandberge bekommen Gesimse und Nischen
        if (b.wand() > 0.5) seite += 0.9 * b.wand() * wandN.noise(x / 14.0, y / 6.0, z / 14.0);
        double oben = (gipfelFlaeche(b, x, z, d) - y) / 3.0;
        return Math.min(seite, oben);
    }

    private static double trabantDichte(Trabant t, int x, int y, int z) {
        double dx = x - t.x(), dz = z - t.z(), dy = y - t.y();
        if (dy > t.r() * 0.45) return (t.r() * 0.45 - dy) / 2.0;
        double sy = dy < 0 ? dy * 0.55 : dy * 1.6;
        double d = Math.sqrt(dx * dx + dz * dz + sy * sy);
        return Math.min((t.r() - d) / 2.0, (t.r() * 0.45 - dy) / 2.0);
    }

    // ------------------------------------------------------------------ Dichte

    @Override
    public Spalte spalte(int x, int z) {
        double h = bodenHoehe(x, z);
        Regionskarte.Region reg = regionen.bei(x, z);
        // Überhänge an den Wänden der Farnschluchten und in der Wurzelkathedrale
        double ueber = reg.art() == 1 ? 1.8 : reg.art() == 5 ? 0.8 : 0;
        if (reg.nachbar() != reg.art() && reg.abstand() < UEBERGANG) ueber *= 0.5 + 0.5 * reg.abstand() / UEBERGANG;
        final double fUeber = ueber;
        // Aussichtsfelsen
        double fd = Math.hypot(x - ankunftX(), z - ankunftZ());
        final boolean fels = fd < 34;
        List<Object> n = nahe(x, z);
        List<Berg> bs = new ArrayList<>(2);
        List<Trabant> ts = new ArrayList<>(2);
        double[] zap = new double[4];
        for (Object o : n) {
            if (o instanceof Berg b && Math.hypot(x - b.x(), z - b.z()) <= b.reichweite()) {
                if (bs.size() < zap.length) zap[bs.size()] = zapfen(b, x, z);
                bs.add(b);
            }
            else if (o instanceof Trabant t && Math.hypot(x - t.x(), z - t.z()) <= t.r() * 1.6 + 4) ts.add(t);
        }
        return y -> {
            double d;
            if (y < 140) {
                d = (h - y) / 4.0;
                if (fUeber > 0 && y > WASSER && y < h + 4) d += fUeber * schicht.noise(x / 22.0, y / 9.0, z / 22.0);
                if (fels) d = Math.max(d, felsDichte(x, y, z, fd));
                return d;
            }
            d = -1;
            for (int i = 0; i < bs.size(); i++) {
                Berg b = bs.get(i);
                d = Math.max(d, bergDichte(b, x, y, z, i < zap.length ? zap[i] : zapfen(b, x, z)));
            }
            for (Trabant t : ts) d = Math.max(d, trabantDichte(t, x, y, z));
            return d;
        };
    }

    /** Spalte, an der die Lichtliane vom Aussichtsfelsen bis zum Boden hängt (westlich, an der Steilwand). */
    public static final int LIANE_DX = -10;

    /**
     * Der Aussichtsfelsen: oben flach (Halbmesser 8), unten breiter, mit zerklüfteten Seiten. Nach Westen fällt er als
     * senkrechte Wand ab; dort setzt {@code LumoraBau} oben einen kleinen Überhang, von dem eine Lichtliane bis zum
     * Boden hängt, an der man hinunterklettert.
     */
    private double felsDichte(int x, int y, int z, double d) {
        if (y > FELS_Y + 2) return -1;
        double dx = x - ankunftX(), dz = z - ankunftZ();
        // Westwand: Winkel um 180 Grad
        double w = Math.abs(Math.atan2(dz, dx));
        double wand = glatt((w - Math.PI * 0.80) / (Math.PI * 0.08));
        double t = glatt((FELS_Y - y) / 70.0);
        double rr = 8 + (14 * t * t + 2.5 * rauh.noise(x / 6.0, y / 5.0, z / 6.0) + 2 * wandN.noise(x / 12.0, y / 14.0, z / 12.0)) * (1 - wand)
                + 0.5 * wand * rauh.noise(x / 4.0, y / 4.0, z / 4.0);
        return Math.min((rr - d) / 2.0, (FELS_Y - y) / 2.0);
    }

    @Override
    public int rasterXZ() {
        return 4;
    }

    @Override
    public int rasterY() {
        return 8;
    }

    // ------------------------------------------------------------------ Blöcke

    private static final BlockState GRAS = Blocks.GRASS_BLOCK.defaultBlockState(), MOOS = Blocks.MOSS_BLOCK.defaultBlockState(),
            ERDE = Blocks.DIRT.defaultBlockState(), PODSOL = Blocks.PODZOL.defaultBlockState(),
            MYZEL = Blocks.MYCELIUM.defaultBlockState(), WURZELERDE = Blocks.ROOTED_DIRT.defaultBlockState(),
            SCHLAMM = Blocks.MUD.defaultBlockState(), TON = Blocks.CLAY.defaultBlockState(), SAND = Blocks.SAND.defaultBlockState(),
            KIES = Blocks.GRAVEL.defaultBlockState(), MOOSSTEIN = Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
            STEIN = Blocks.STONE.defaultBlockState(), ANDESIT = Blocks.ANDESITE.defaultBlockState(),
            TUFF = Blocks.TUFF.defaultBlockState(), CALCIT = Blocks.CALCITE.defaultBlockState(),
            TROPF = Blocks.DRIPSTONE_BLOCK.defaultBlockState(), SCHIEFER = Blocks.DEEPSLATE.defaultBlockState(),
            GRUENSTEIN = Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), GRAUWACKE = Blocks.COBBLESTONE.defaultBlockState(),
            GROBERDE = Blocks.COARSE_DIRT.defaultBlockState();

    @Override
    public Bloecke bloecke(int x, int z) {
        Region boden = region(x, 70, z);
        boolean berg = false;
        for (Object o : nahe(x, z)) {
            if (o instanceof Berg || o instanceof Trabant) {
                berg = true;
                break;
            }
        }
        final boolean hatBerg = berg;
        // Gipfelhöhe des Bergs über dieser Spalte: tiefer liegende Oberseiten sind Gesimse in der Wand
        double gipfelHier = -1;
        for (Object o : nahe(x, z)) {
            if (o instanceof Berg b) {
                double d = Math.hypot(x - b.x(), z - b.z());
                if (d < b.reichweite()) gipfelHier = Math.max(gipfelHier, gipfelFlaeche(b, x, z, d));
            }
        }
        final double gipfel = gipfelHier;
        double fleck = boden(x, z);
        double fein = detail.getValue(x / 6.0, z / 6.0);
        // Am Aussichtsfelsen ist alles über dem Boden Fels mit Moos
        double felsAb = Math.hypot(x - ankunftX(), z - ankunftZ()) < 36 ? bodenHoehe(x, z) + 5 : 100;
        return new Bloecke() {
            @Override
            public BlockState oberflaeche(int y) {
                if (y >= BERG_Y) {
                    if (y < gipfel - 7) return fein > 0.45 ? MOOS : fein > 0.1 ? MOOSSTEIN : fein > -0.5 ? STEIN : ANDESIT;
                    return hatBerg ? (fleck > 0.55 ? MOOS : fein > 0.75 ? ANDESIT : GRAS) : GRAS;
                }
                if (y > felsAb) return fein > 0.35 ? MOOS : fein > -0.3 ? MOOSSTEIN : STEIN;   // Aussichtsfelsen
                return switch (boden) {
                    case KRONENWALD -> fleck > 0.45 ? PODSOL : fleck < -0.5 ? MOOS : GRAS;
                    case FARNSCHLUCHTEN -> fleck > 0.6 ? GRAS : MOOS;
                    case SPORENTAL -> fleck > 0.5 ? PODSOL : MYZEL;
                    case BLUETENLICHTUNGEN -> GRAS;
                    case LEUCHTSUMPF -> y <= WASSER + 1 && fein > 0.2 ? SCHLAMM : fleck > 0.2 ? MOOS : GRAS;
                    case WURZELKATHEDRALE -> fleck > 0.55 ? WURZELERDE : fleck > 0.0 ? PODSOL : fein > 0.5 ? GROBERDE : MOOS;
                    case GISCHTGAERTEN -> fein > 0.55 ? MOOSSTEIN : MOOS;
                    case BERGGARTEN -> GRAS;
                };
            }

            @Override
            public BlockState unterschicht(int y) {
                if (y >= BERG_Y) return y < gipfel - 7 ? STEIN : ERDE;
                if (y > felsAb) return STEIN;
                return switch (boden) {
                    case LEUCHTSUMPF -> SCHLAMM;
                    case WURZELKATHEDRALE -> WURZELERDE;
                    default -> ERDE;
                };
            }

            @Override
            public BlockState seeboden(int y) {
                return switch (boden) {
                    case LEUCHTSUMPF -> fein > 0 ? SCHLAMM : TON;
                    case GISCHTGAERTEN -> fein > 0.2 ? MOOSSTEIN : KIES;
                    case FARNSCHLUCHTEN -> fein > -0.2 ? KIES : MOOSSTEIN;
                    default -> fleck > 0.2 ? TON : fein > 0 ? SAND : KIES;
                };
            }

            @Override
            public BlockState unterseite(int y) {
                if (y >= BERG_Y) return fein > 0.35 ? TROPF : TUFF;
                return boden == Region.FARNSCHLUCHTEN || boden == Region.GISCHTGAERTEN ? MOOSSTEIN : null;
            }

            @Override
            public BlockState gestein(int y, int tiefe) {
                if (y >= BERG_Y) {
                    // Gesteinsbänder in den Bergwänden
                    double s = schicht.noise(x / 80.0, y / 5.0, z / 80.0);
                    if (s > 0.35) return CALCIT;
                    if (s > 0.18) return ANDESIT;
                    if (s < -0.4) return TUFF;
                    return STEIN;
                }
                if (y > 100) return fein > 0.5 ? GRAUWACKE : STEIN;
                if (boden == Region.FARNSCHLUCHTEN && tiefe < 9) return fein > 0.4 ? GRUENSTEIN : MOOSSTEIN;
                return y < 0 ? SCHIEFER : null;
            }
        };
    }

    /** Klumpenfeld einer Pflanzensorte (−1 bis 1): Pflanzen wachsen in Gruppen statt gleichmäßig (M12-13). */
    public double klumpen(int sorte, int x, int z) {
        return boden.getValue(x / 13.0 + sorte * 37.13, z / 13.0 - sorte * 11.71);
    }

    /** Dichte des Bewuchses (0 in Lichtungen bis etwa 1,4 im Dickicht). */
    public double bewuchs(int x, int z) {
        double n = 0.6 * huegel.getValue(x / 70.0 + 300, z / 70.0 - 200) + 0.4 * detail.getValue(x / 23.0 - 50, z / 23.0 + 80);
        return Mth.clamp(0.8 + 0.9 * n, 0, 1.4);
    }

    /**
     * Höhe der Gipfelfläche eines Bergs an dieser Stelle, oder {@link Double#NaN}, wenn hier keine sichere Gipfelfläche
     * liegt (nicht am Rand).
     */
    public double bergOben(int x, int z) {
        for (Object o : nahe(x, z)) {
            if (o instanceof Berg b) {
                double d = Math.hypot(x - b.x(), z - b.z());
                if (d < b.r() * 0.72) return gipfelFlaeche(b, x, z, d);
            }
        }
        return Double.NaN;
    }

    /** Großes Fleckenrauschen für Bodenmischungen (−1 bis 1). */
    public double boden(int x, int z) {
        return boden.getValue(x / 34.0, z / 34.0);
    }

    /** Eine Zufallszahl 0 bis 1 aus der Stelle (für Deko, die mehrere Chunks überspannt). */
    public static double einheit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535.0;
    }

    public static long hash(long a, long b, long salz) {
        return UniverseId.mix(KARTE ^ salz ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL));
    }
}
