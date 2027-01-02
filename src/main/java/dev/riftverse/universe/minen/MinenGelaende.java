package dev.riftverse.universe.minen;

import dev.riftverse.registry.ModMinen;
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
import java.util.List;

/**
 * Gelände der Verlassenen Minen (Meilenstein 13a): eine trockene, verrostete Bergbauwelt mit fünf riesigen und
 * mehreren kleineren Tagebaugruben (M13-02). Die Karte ist fest, sie sieht in jeder Welt gleich aus.
 * <ul>
 *     <li><b>Gruben:</b> von oben nach unten in Stufen von 8 Blöcken, mit einer Fahrstraße, die sich an der Wand
 *     hinunterwindet, und abgerutschten Stellen. Die riesigen Gruben sind 170 bis 200 Blöcke tief.</li>
 *     <li><b>Gegenden</b> (M13-04): Grubenrand, Abraumhalden, Arbeitersiedlung, Stumpfwald, Rostsee.</li>
 *     <li><b>Vier Ebenen</b> (M13-03): Terrassen, Stollen ({@link Stollen}), geflutete Sohle und unter der Großen Grube
 *     der Schlund, ein Höhlenreich zwischen Y −186 und −96.</li>
 * </ul>
 */
public final class MinenGelaende implements Gelaende {
    /** Höhe des Geländes am Rand jeder Grube. */
    public static final int RAND_Y = 128;
    /** Höhe einer Grubenstufe. */
    public static final int STUFE = 8;
    /** Wasserspiegel am Rostsee. */
    public static final int ROSTSEE_Y = 113;
    /** Ab hier abwärts beginnt der Schlund. */
    public static final int SCHLUND_Y = -92;
    /** Die Große Grube Barbara liegt so weit neben der Weltmitte. */
    public static final int BARBARA_DX = 120, BARBARA_DZ = 0, BARBARA_R = 330;
    /** Der große Bagger steht am Westrand der Großen Grube, sein Ausleger zeigt nach Osten über die Grube. */
    public static final int BAGGER_DX = BARBARA_DX - BARBARA_R - 34, BAGGER_DZ = 0;
    /** Ankunft (muss zu {@code Einzigartig} passen): auf dem Ausleger des großen Baggers (M13-06). */
    public static final int ANKUNFT_DX = BAGGER_DX + 48, ANKUNFT_DZ = 5;
    private static final long KARTE = 0x4D494E454EL;

    /** Gegenden und Ebenen, je eine hat ihr eigenes Biom. */
    public enum Region {
        GRUBENRAND("minen_grubenrand"), HALDEN("minen_halden"), STUMPFWALD("minen_stumpfwald"), ROSTSEE("minen_rostsee"),
        SIEDLUNG("minen_siedlung"), TERRASSEN("minen_terrassen"), SOHLE("minen_sohle"), SCHLUND("minen_schlund");

        public final String biom;

        Region(String biom) {
            this.biom = biom;
        }

        /** Gegenden der Voronoi-Karte. */
        public static final int KARTE = 4;
    }

    /**
     * Eine Tagebaugrube.
     *
     * @param r       mittlerer Halbmesser am Rand
     * @param rBoden  Halbmesser der Sohle
     * @param boden   Höhe der Sohle
     * @param wasser  Wasserspiegel auf der Sohle
     * @param start   Winkel, an dem die Fahrstraße oben beginnt
     * @param runden  Umrundungen der Fahrstraße (Vorzeichen: Drehsinn)
     */
    public record Grube(int nummer, String name, int x, int z, double r, double rBoden, int boden, int wasser, double start,
                        double runden, boolean riese) {
        public int tiefe() {
            return RAND_Y - boden;
        }

        double reichweite() {
            return r * 1.25 + 90;
        }
    }

    /** Ebener Platz, etwa für eine Siedlung oder ein großes Bauwerk. */
    public record Platz(String art, int x, int z, double r, int y) {
    }

    /** Ein Stollen entlang der x- oder z-Achse; y ist der Boden. */
    public record Stollen(int x0, int z0, int x1, int z1, int y, int grube, boolean haupt) {
        public boolean laengsX() {
            return z0 == z1;
        }

        public int laenge() {
            return Math.abs(x1 - x0) + Math.abs(z1 - z0);
        }
    }

    /** Senkrechter Förderschacht mit Turm; die Haltestellen sind die Böden der Stollen. */
    public record Schacht(int x, int z, int grube, int oben, int unten, List<Integer> halte) {
    }

    /** Hohlraum des Schlunds: eine Kapsel (Gang) oder, wenn beide Enden gleich sind, ein Ellipsoid. */
    record Hohl(double x0, double y0, double z0, double x1, double y1, double z1, double r, double flach) {
    }

    private final Regionskarte regionen;
    private final int mitteX, mitteZ;
    private final List<Grube> gruben;
    private final List<Platz> plaetze;
    private final List<Stollen> stollen;
    private final List<Schacht> schaechte;
    private final List<Hohl> schlund;
    private final SimplexNoise grund, huegel, detail, umriss, rutsch, fleck, warp;
    private final ImprovedNoise fels, schluff;

    public MinenGelaende(int cellX, int cellZ, Regionskarte regionen) {
        this.regionen = regionen;
        this.mitteX = Multiverse.cellCenter(dev.riftverse.universe.UniverseType.VERLASSENE_MINEN, cellX);
        this.mitteZ = Multiverse.cellCenter(dev.riftverse.universe.UniverseType.VERLASSENE_MINEN, cellZ);
        RandomSource r = RandomSource.create(KARTE);
        this.grund = new SimplexNoise(r);
        this.huegel = new SimplexNoise(r);
        this.detail = new SimplexNoise(r);
        this.umriss = new SimplexNoise(r);
        this.rutsch = new SimplexNoise(r);
        this.fleck = new SimplexNoise(r);
        this.warp = new SimplexNoise(r);
        this.fels = new ImprovedNoise(r);
        this.schluff = new ImprovedNoise(r);
        this.gruben = Collections.unmodifiableList(grubenLegen(RandomSource.create(KARTE ^ 0x47525542454EL)));
        this.plaetze = Collections.unmodifiableList(plaetzeLegen());
        List<Schacht> sch = new ArrayList<>();
        this.stollen = Collections.unmodifiableList(stollenLegen(RandomSource.create(KARTE ^ 0x53544F4CL), sch));
        this.schaechte = Collections.unmodifiableList(sch);
        this.schlund = Collections.unmodifiableList(schlundLegen(RandomSource.create(KARTE ^ 0x5343484CL)));
    }

    // ------------------------------------------------------------------ Karte

    private List<Grube> grubenLegen(RandomSource r) {
        List<Grube> out = new ArrayList<>();
        // Bergwerke bekamen früher oft Frauennamen; Barbara ist die Schutzheilige der Bergleute
        out.add(new Grube(0, "barbara", mitteX + BARBARA_DX, mitteZ + BARBARA_DZ, BARBARA_R, 84, -72, -67, 2.55, 1.75, true));
        out.add(new Grube(1, "frieda", mitteX - 1150, mitteZ - 850, 270, 62, -44, -39, 0.6, -1.7, true));
        out.add(new Grube(2, "hermine", mitteX + 1180, mitteZ - 960, 300, 74, -60, -54, 4.0, 1.75, true));
        out.add(new Grube(3, "walburga", mitteX + 1020, mitteZ + 1130, 255, 56, -40, -33, 5.4, -1.8, true));
        out.add(new Grube(4, "irmgard", mitteX - 1040, mitteZ + 1010, 310, 80, -66, -60, 1.2, 1.7, true));
        String[] klein = {"agnes", "berta", "clara", "dora", "else", "gerda", "ida", "lotte", "minna"};
        int versuche = 0;
        while (out.size() < 5 + klein.length && versuche++ < 5000) {
            int x = mitteX + r.nextInt(3300) - 1650, z = mitteZ + r.nextInt(3300) - 1650;
            double rad = 62 + r.nextInt(70);
            boolean frei = Math.hypot(x - mitteX - BAGGER_DX, z - mitteZ) > rad + 260;
            for (Grube g : out) if (Math.hypot(x - g.x(), z - g.z()) < (rad + g.r()) * 1.2 + (g.riese() ? 210 : 120)) frei = false;
            if (!frei) continue;
            int tief = RAND_Y - (int) (rad * (0.62 + r.nextDouble() * 0.3)) / STUFE * STUFE;
            // Manche kleine Grube ist bis zur halben Höhe vollgelaufen
            int wasser = r.nextFloat() < 0.45f ? tief + 10 + r.nextInt(18) : tief + 3;
            out.add(new Grube(out.size(), klein[out.size() - 5], x, z, rad, rad * 0.3, tief, wasser, r.nextDouble() * 6.28,
                    (r.nextBoolean() ? 1 : -1) * (1.1 + r.nextDouble() * 0.5), false));
        }
        return out;
    }

    private List<Platz> plaetzeLegen() {
        List<Platz> out = new ArrayList<>();
        out.add(new Platz("bagger", baggerX(), baggerZ(), 40, RAND_Y));
        // Die Arbeitersiedlung liegt nordwestlich der Ankunft in Sichtweite, zwei Außenlager an anderen Gruben
        out.add(new Platz("siedlung", mitteX - 330, mitteZ - 210, 92, RAND_Y + 2));
        Grube h = gruben.get(2), i = gruben.get(4);
        out.add(new Platz("lager", h.x() - 420, h.z() + 40, 52, RAND_Y + 3));
        out.add(new Platz("lager", i.x() + 60, i.z() - 430, 52, RAND_Y + 1));
        for (int n = 0; n < 5; n++) {
            Grube g = gruben.get(n);
            int[] w = kraftwerkOrt(g);
            out.add(new Platz("kraftwerk", w[0], w[1], 26, RAND_Y));
            int[] t = schachtOrt(g);
            boolean sued = suedschacht(g);
            out.add(new Platz("turm", t[0] + (sued ? 0 : 18), t[1] + (sued ? 18 : 0), 36, RAND_Y));
            int[] b = brecherOrt(g);
            out.add(new Platz("brecher", b[0], b[1], 30, RAND_Y));
        }
        return out;
    }

    /** Kraftwerk mit dem Generator: südwestlich der Grube, bei Barbara nahe an Bagger und Siedlung. */
    public int[] kraftwerkOrt(Grube g) {
        return ort(g, g.nummer() == 0 ? Math.PI * 0.80 : Math.PI * 0.62, 62);
    }

    /** Brecherwerk: dort, wo die Fahrstraße oben ankommt. */
    public int[] brecherOrt(Grube g) {
        return ort(g, g.nummer() == 0 ? -Math.PI * 0.72 : g.start() + 0.35, 58);
    }

    private int[] ort(Grube g, double w, double ab) {
        double d = rand(g, w) + ab;
        return new int[]{g.x() + (int) Math.round(Math.cos(w) * d), g.z() + (int) Math.round(Math.sin(w) * d)};
    }

    /**
     * Stollen: Jede große Grube hat drei Sohlen. Auf jeder läuft ein Hauptstollen vom Förderschacht (östlich, bei Barbara
     * südlich der Grube) bis an die Grubenwand und dahinter weiter, dazu gehen von anderen Seiten Stollen in den Berg.
     */
    private List<Stollen> stollenLegen(RandomSource r, List<Schacht> sch) {
        List<Stollen> out = new ArrayList<>();
        for (Grube g : gruben) {
            if (!g.riese()) continue;
            int[] tief = {8, 15, (g.tiefe() - 8) / STUFE};
            boolean sued = suedschacht(g);
            double wSch = sued ? Math.PI / 2 : 0;
            int[] ort = schachtOrt(g);
            int sx = ort[0], sz = ort[1];
            List<Integer> halte = new ArrayList<>();
            halte.add(RAND_Y);
            for (int stufe : tief) {
                int y = RAND_Y - stufe * STUFE;
                halte.add(y);
                // Hauptstollen vom Schacht zur Grube und 90 Blöcke in die andere Richtung
                int wand = wandAb(g, wSch, y);
                if (sued) {
                    out.add(new Stollen(sx, g.z() + wand, sx, sz + 90, y, g.nummer(), true));
                    quer(out, r, g, sx, g.z() + wand, sz + 90, y, false);
                } else {
                    out.add(new Stollen(g.x() + wand, sz, sx + 90, sz, y, g.nummer(), true));
                    quer(out, r, g, sz, g.x() + wand, sx + 90, y, true);
                }
                // Zwei bis drei weitere Eingänge auf anderen Seiten
                for (int k = 1; k <= 3; k++) {
                    double w = wSch + k * Math.PI / 2;
                    if (r.nextFloat() < 0.2f) continue;
                    // Bei Barbara steht im Westen der Bagger: Der Stollen darunter ist erlaubt, er liegt tief genug
                    int wa = wandAb(g, w, y), lang = 90 + r.nextInt(110);
                    int cx = (int) Math.round(Math.cos(w)), cz = (int) Math.round(Math.sin(w));
                    int x0 = g.x() + cx * wa, z0 = g.z() + cz * wa, x1 = g.x() + cx * (wa + lang), z1 = g.z() + cz * (wa + lang);
                    out.add(new Stollen(x0, z0, x1, z1, y, g.nummer(), true));
                    if (cx != 0) quer(out, r, g, z0, x0, x1, y, true);
                    else quer(out, r, g, x0, z0, z1, y, false);
                }
            }
            sch.add(new Schacht(sx, sz, g.nummer(), RAND_Y, halte.get(halte.size() - 1), List.copyOf(halte)));
        }
        return out;
    }

    /** Bei Barbara und Walburga steht der Förderturm südlich der Grube, sonst östlich. */
    private static boolean suedschacht(Grube g) {
        return g.nummer() == 0 || g.nummer() == 3;
    }

    private int[] schachtOrt(Grube g) {
        boolean sued = suedschacht(g);
        int ab = (int) rand(g, sued ? Math.PI / 2 : 0) + 54;
        return new int[]{g.x() + (sued ? 0 : ab), g.z() + (sued ? ab : 0)};
    }

    /** Querstollen alle 40 bis 60 Blöcke. */
    private void quer(List<Stollen> out, RandomSource r, Grube g, int fest, int von, int bis, int y, boolean laengsX) {
        int dir = bis > von ? 1 : -1;
        for (int s = von + dir * (34 + r.nextInt(14)); dir * (bis - s) > 6; s += dir * (40 + r.nextInt(22))) {
            int a = r.nextFloat() < 0.75f ? 26 + r.nextInt(50) : 0, b = r.nextFloat() < 0.75f ? 26 + r.nextInt(50) : 0;
            if (a + b == 0) continue;
            out.add(laengsX ? new Stollen(s, fest - a, s, fest + b, y, g.nummer(), false)
                    : new Stollen(fest - a, s, fest + b, s, y, g.nummer(), false));
        }
    }

    /** Abstand von der Grubenmitte, an dem in Richtung w die Wand hinter der Stufe mit Boden y beginnt. */
    private int wandAb(Grube g, double w, int y) {
        int letzte = (int) g.rBoden();
        for (int d = (int) g.rBoden() - 20; d < g.r() * 1.3; d++) {
            int x = g.x() + (int) Math.round(Math.cos(w) * d), z = g.z() + (int) Math.round(Math.sin(w) * d);
            if (hoehe(x, z) <= y + 0.7) letzte = d;
        }
        return letzte - 1;
    }

    /** Der Schlund unter der Großen Grube: Bohrtunnel, fünf Hallen, verbindende Gänge (M13-03, M13-15). */
    private List<Hohl> schlundLegen(RandomSource r) {
        List<Hohl> out = new ArrayList<>();
        Grube g = gruben.get(0);
        double bx = g.x() - 74, bz = g.z() + 18;
        // Bohrtunnel: beginnt auf der trockenen Westseite der Sohle und führt nach Westen hinunter
        out.add(new Hohl(bx, -56.5, bz, bx - 96, -104, bz + 6, 8.5, 1));
        double[][] hallen = {{bx - 150, -122, bz + 10, 46, 0.55}, {bx - 60, -146, bz + 150, 58, 0.52}, {g.x() + 120, -138, g.z() + 120, 52, 0.6},
                {g.x() + 60, -150, g.z() - 120, 72, 0.44}, {bx - 170, -154, bz - 150, 50, 0.5}};
        for (double[] h : hallen) out.add(new Hohl(h[0], h[1], h[2], h[0], h[1], h[2], h[3], h[4]));
        int[][] wege = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 0}, {0, 3}};
        out.add(new Hohl(bx - 96, -104, bz + 6, hallen[0][0] + 20, -118, hallen[0][2], 9.5, 1));
        for (int[] w : wege) {
            double[] a = hallen[w[0]], b = hallen[w[1]];
            double mx = (a[0] + b[0]) / 2 + r.nextInt(60) - 30, mz = (a[2] + b[2]) / 2 + r.nextInt(60) - 30, my = (a[1] + b[1]) / 2 - 8 + r.nextInt(12);
            double rad = 7 + r.nextDouble() * 3;
            out.add(new Hohl(a[0], a[1] - a[3] * a[4] * 0.55, a[2], mx, my, mz, rad, 1));
            out.add(new Hohl(mx, my, mz, b[0], b[1] - b[3] * b[4] * 0.55, b[2], rad, 1));
        }
        // Gänge, die im Fels enden: Hier bricht der Gräber hervor
        for (int k = 0; k < 9; k++) {
            double[] a = hallen[k % 5];
            double w = r.nextDouble() * 6.28, l = a[3] + 30 + r.nextInt(50);
            out.add(new Hohl(a[0], a[1] - a[3] * a[4] * 0.4, a[2], a[0] + Math.cos(w) * l, a[1] - 6 + r.nextInt(16), a[2] + Math.sin(w) * l, 5.5, 1));
        }
        return out;
    }

    private volatile List<MinenBau.Werk> werke;

    /** Alle Bauwerke der Karte (einmal berechnet). */
    public List<MinenBau.Werk> werke() {
        List<MinenBau.Werk> w = werke;
        if (w == null) {
            synchronized (this) {
                if (werke == null) werke = List.copyOf(MinenBau.planen(this));
                w = werke;
            }
        }
        return w;
    }

    /** Mitte und Bodenhöhe der größten Halle: Dort liegt das Gerippe, das Nest des Gräbers. */
    public int[] nest() {
        Grube g = gruben.get(0);
        return new int[]{g.x() + 60, g.z() - 120, -180};
    }

    /** Mitte des Riesenbohrers im Bohrtunnel. */
    double[] bohrer() {
        Hohl t = schlund.get(0);
        double k = 0.93;
        return new double[]{t.x0() + (t.x1() - t.x0()) * k, t.y0() + (t.y1() - t.y0()) * k, t.z0() + (t.z1() - t.z0()) * k};
    }

    /** Bohrloch in Grube Irmgard (S-05, S-06): Mitte x, z, Boden der Bohrkammer, Mitte und Halbmesser der schwarzen Kugelhöhle. */
    public static final int KAMMER_AB = 104, KUGEL_Y = -166, KUGEL_R = 18;

    public int[] bohrloch() {
        Schacht s = schaechte.get(4);
        return new int[]{s.x() + KAMMER_AB, s.z(), s.unten(), KUGEL_Y, KUGEL_R};
    }

    /** Ist die Stelle im Bohrschacht oder in der Kugelhöhle darunter? */
    public boolean imBohrloch(double x, double y, double z) {
        int[] b = bohrloch();
        return y < b[2] - 30 && Math.hypot(x - b[0], z - b[1]) < KUGEL_R + 2;
    }

    public int baggerX() {
        return mitteX + BAGGER_DX;
    }

    public int baggerZ() {
        return mitteZ + BAGGER_DZ;
    }

    public int ankunftX() {
        return mitteX + ANKUNFT_DX;
    }

    public int ankunftZ() {
        return mitteZ + ANKUNFT_DZ;
    }

    public List<Grube> gruben() {
        return gruben;
    }

    public List<Platz> plaetze() {
        return plaetze;
    }

    public List<Stollen> stollen() {
        return stollen;
    }

    public List<Schacht> schaechte() {
        return schaechte;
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

    static double glatt(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static double einheit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535.0;
    }

    public static long hash(long a, long b, long salz) {
        return UniverseId.mix(KARTE ^ salz ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL));
    }

    // ------------------------------------------------------------------ Gruben

    /** Rand der Grube in Richtung w: kein Kreis, sondern Buchten und Vorsprünge. Beim großen Bagger genau r. */
    public double rand(Grube g, double w) {
        double c = Math.cos(w), s = Math.sin(w);
        double n = 0.17 * umriss.getValue(c * 1.15 + g.nummer() * 9.7, s * 1.15) + 0.05 * umriss.getValue(c * 3.6 + g.nummer() * 5.1, s * 3.6 + 40);
        if (g.nummer() == 0) n *= 1 - glatt((-c - 0.90) / 0.08);
        return g.r() * (1 + n);
    }

    /** Wie weit man innerhalb der Grube ist: 0 am Rand, positiv nach innen, negativ außerhalb (in Blöcken). */
    public double innen(Grube g, int x, int z) {
        double dx = x - g.x(), dz = z - g.z();
        return rand(g, Math.atan2(dz, dx)) - Math.sqrt(dx * dx + dz * dz);
    }

    /** Die Grube, in deren Einzugsgebiet die Stelle liegt, oder null. */
    @Nullable
    public Grube grubeBei(int x, int z) {
        for (Grube g : gruben) if (Math.hypot(x - g.x(), z - g.z()) < g.reichweite()) return g;
        return null;
    }

    /** Die nächste der fünf großen Gruben: Zu ihrem Stromnetz gehört die Stelle (M13-16). */
    public Grube netz(int x, int z) {
        Grube best = gruben.get(0);
        double d = Double.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            Grube g = gruben.get(i);
            double e = Math.hypot(x - g.x(), z - g.z()) - g.r();
            if (e < d) {
                d = e;
                best = g;
            }
        }
        return best;
    }

    /** Liegt die Stelle auf der Fahrstraße? Liefert ihre Höhe oder NaN. */
    public double strasse(Grube g, int x, int z, double u) {
        double hang = g.r() - g.rBoden();
        double w = Math.atan2(z - g.z(), x - g.x()) - g.start();
        if (g.runden() < 0) w = -w;
        double runde = Math.floorMod((long) Math.floor(w / (2 * Math.PI) * 1e6), 1_000_000L) / 1e6;
        double n = Math.abs(g.runden());
        double breite = g.riese() ? 6.0 : 3.6;
        for (int k = 0; k <= (int) n; k++) {
            double t = (runde + k) / n;
            if (t > 1) break;
            double mitte = t * hang * rand(g, Math.atan2(z - g.z(), x - g.x())) / g.r();
            if (Math.abs(u - mitte - 3) < breite) return RAND_Y - t * g.tiefe();
        }
        return Double.NaN;
    }

    /** Höhe in der Grube bei Abstand u nach innen. */
    private double grubenHoehe(Grube g, int x, int z, double u) {
        double hang = (g.r() - g.rBoden()) * (u + Math.hypot(x - g.x(), z - g.z())) / g.r();
        double kante = u + 1.6 * detail.getValue(x / 17.0, z / 17.0) + 0.7 * detail.getValue(x / 5.0, z / 5.0);
        double t = Mth.clamp(kante / hang, 0, 1);
        double tief = t * g.tiefe();
        double h = RAND_Y - Math.floor(tief / STUFE) * STUFE;
        // Abgerutschte Stellen: Geröllhang statt Stufen
        double rut = rutsch(g, x, z);
        if (rut > 0) {
            double hang2 = RAND_Y - tief + 1.4 * detail.getValue(x / 9.0, z / 9.0) - 3 * rut * detail.getValue(x / 26.0, z / 26.0);
            h = h + (hang2 - h) * rut;
        }
        double s = strasse(g, x, z, u);
        if (!Double.isNaN(s)) h = s;
        if (t >= 1) {
            // Sohle: auf der Westseite trocken, sonst flach unter Wasser
            double seite = (x - g.x()) / g.rBoden();
            h = Math.min(h, g.boden() + 7.4 - 11 * glatt(0.55 + seite * 0.95) + 1.6 * fbm(huegel, x / 34.0, z / 34.0, 2));
            h = Math.max(h, g.boden() - 6);
        }
        return h;
    }

    /** 0 bis 1: wie stark der Hang hier abgerutscht ist. */
    public double rutsch(Grube g, int x, int z) {
        double w = Math.atan2(z - g.z(), x - g.x());
        if (g.nummer() == 0 && Math.cos(w) < -0.85) return 0;
        double n = rutsch.getValue(Math.cos(w) * 2.1 + g.nummer() * 3.3, Math.sin(w) * 2.1);
        // Der Rutsch beginnt mitten in der Wand und wird nach unten breiter
        double t = innen(g, x, z) / (g.r() - g.rBoden());
        double m = 0.7 * n + 0.45 * rutsch.getValue(x / 95.0 + 50, z / 95.0) + 0.35 * (t - 0.6);
        return glatt((m - 0.44) / 0.10) * glatt((t - 0.12) / 0.1);
    }

    // ------------------------------------------------------------------ Oberfläche

    /** Bodenform einer Gegend. */
    private double formHoehe(int art, int x, int z) {
        double basis = 127 + 9 * fbm(grund, x / 560.0, z / 560.0, 2);
        return switch (art) {
            // Grubenrand: zerfahrenes, welliges Ödland
            case 0 -> basis + 4 * fbm(huegel, x / 130.0, z / 130.0, 3);
            // Abraumhalden: Kegel mit flacher Kuppe, wie von einem Förderband geschüttet
            case 1 -> basis - 3 + 3 * fbm(huegel, x / 150.0, z / 150.0, 2) + halde(x, z);
            // Stumpfwald: Hügel mit Rinnen
            case 2 -> basis + 11 * fbm(huegel, x / 170.0, z / 170.0, 3) - 5 * glatt((0.09 - Math.abs(warp.getValue(x / 190.0, z / 190.0))) / 0.09);
            // Rostsee: flaches Becken mit Inseln und Schlammbänken
            default -> ROSTSEE_Y + 1.5 + 9 * fbm(huegel, x / 160.0 + 70, z / 160.0, 3) + 1.2 * fbm(detail, x / 24.0, z / 24.0, 2);
        };
    }

    /** Höhe der Abraumhalde an dieser Stelle (0 dazwischen). */
    public double halde(int x, int z) {
        return haldeMitFarbe(x, z)[0];
    }

    /** Höhe und Farbe (0 bis 1). Die Farbe gehört zur Halde, nicht zum Raster: Jeder Hügel besteht ganz aus einem Material. */
    private double[] haldeMitFarbe(int x, int z) {
        final int zelle = 118;
        double farbe = 0, vorn = -1e9;
        int gx = Math.floorDiv(x, zelle), gz = Math.floorDiv(z, zelle);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(gx + dx, gz + dz, 0x48414C44L);
                if (einheit(h, 48) > 0.82) continue;
                double px = (gx + dx + 0.25 + 0.5 * einheit(h, 0)) * zelle, pz = (gz + dz + 0.25 + 0.5 * einheit(h, 16)) * zelle;
                double hoch = 24 + 34 * einheit(h, 32), rad = hoch * 1.45;
                double lang = 1 + 0.6 * einheit(h, 40);   // Halden sind oft länglich
                double w = einheit(h, 8) * Math.PI;
                double a = (x - px) * Math.cos(w) + (z - pz) * Math.sin(w), b = -(x - px) * Math.sin(w) + (z - pz) * Math.cos(w);
                double d = Math.hypot(a / lang, b);
                double k = Math.min(hoch * 0.86, hoch * (1 - d / rad) + 1.6 * detail.getValue(x / 14.0, z / 14.0));
                best = Math.max(best, k);
                // Ohne die Kappe oben vergleichen, sonst wäre der Rand zwischen zwei gleich hohen Hügeln zufällig
                double vergleich = hoch * (1 - d / rad) + 2.5 * detail.getValue(x / 14.0, z / 14.0 + 40 * einheit(h, 24));
                if (vergleich > vorn) {
                    vorn = vergleich;
                    farbe = einheit(hash(gx + dx, gz + dz, 0x46415242L), 0);
                }
            }
        }
        return new double[]{best, farbe};
    }

    private double oberflaeche(int x, int z) {
        Regionskarte.Region reg = regionen.bei(x, z);
        double h = formHoehe(reg.art(), x, z);
        if (reg.nachbar() != reg.art() && reg.abstand() < 60) {
            double w = 0.5 * (1 - glatt(reg.abstand() / 60));
            h = h * (1 - w) + formHoehe(reg.nachbar(), x, z) * w;
        }
        // Ebene Plätze
        for (Platz p : plaetze) {
            double d = Math.hypot(x - p.x(), z - p.z());
            if (d < p.r() + 40) h += (p.y() - h) * glatt((p.r() + 40 - d) / 34);
        }
        return h;
    }

    /** Geländehöhe an einer Stelle (ohne Stollen und Schlund). */
    public double hoehe(int x, int z) {
        for (Grube g : gruben) {
            if (Math.hypot(x - g.x(), z - g.z()) >= g.reichweite()) continue;
            double u = innen(g, x, z);
            if (u >= 0) return grubenHoehe(g, x, z, u);
            if (u > -90) {
                double h = oberflaeche(x, z);
                if (plaetzeHaben(x, z)) return h;
                return h + (RAND_Y + 0.5 - h) * glatt(1 + (u + 16) / 74);
            }
        }
        return oberflaeche(x, z);
    }

    private boolean plaetzeHaben(int x, int z) {
        if (plaetze == null) return false;
        for (Platz p : plaetze) if (Math.hypot(x - p.x(), z - p.z()) < p.r()) return true;
        return false;
    }

    /** Wasserspiegel über dieser Stelle oder {@link Integer#MIN_VALUE}. */
    public int wasser(int x, int z) {
        Grube g = grubeBei(x, z);
        if (g != null && innen(g, x, z) > 0) return g.wasser();
        Regionskarte.Region reg = regionen.bei(x, z);
        if (reg.art() == 3 || reg.nachbar() == 3 && reg.abstand() < 60) return ROSTSEE_Y;
        return Integer.MIN_VALUE;
    }

    /** Gegend oder Ebene an einer Stelle (für Biome und Deko). */
    public Region region(int x, int y, int z) {
        if (y < SCHLUND_Y && Math.hypot(x - gruben.get(0).x(), z - gruben.get(0).z()) < 420) return Region.SCHLUND;
        Grube g = grubeBei(x, z);
        if (g != null) {
            double u = innen(g, x, z);
            if (u > 4 && y < RAND_Y - 6) return y < g.boden() + 60 ? Region.SOHLE : Region.TERRASSEN;
        }
        if (y < 40) return Region.SOHLE;
        if (y < 96) return Region.TERRASSEN;
        for (Platz p : plaetze) if ((p.art().equals("siedlung") || p.art().equals("lager")) && Math.hypot(x - p.x(), z - p.z()) < p.r() + 20) return Region.SIEDLUNG;
        if (g != null && innen(g, x, z) > -60) return Region.GRUBENRAND;
        return Region.values()[regionen.bei(x, z).art()];
    }

    // ------------------------------------------------------------------ Dichte

    /** Abstand zum Schlund: positiv im Hohlraum. */
    private double schlundInnen(int x, int y, int z) {
        double best = -1e9;
        for (Hohl h : schlund) {
            double d;
            if (h.x0() == h.x1() && h.z0() == h.z1()) {
                double dx = x - h.x0(), dy = (y - h.y0()) / h.flach(), dz = z - h.z0();
                d = (h.r() - Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.75;
            } else {
                double ax = h.x1() - h.x0(), ay = h.y1() - h.y0(), az = h.z1() - h.z0();
                double t = Mth.clamp(((x - h.x0()) * ax + (y - h.y0()) * ay + (z - h.z0()) * az) / (ax * ax + ay * ay + az * az), 0, 1);
                double dx = x - h.x0() - ax * t, dy = y - h.y0() - ay * t, dz = z - h.z0() - az * t;
                d = h.r() - Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
            best = Math.max(best, d);
        }
        return best;
    }

    @Override
    public Spalte spalte(int x, int z) {
        final double h = hoehe(x, z);
        Grube b = gruben.get(0);
        final boolean unten = Math.hypot(x - b.x(), z - b.z()) < 430;
        // Felssäulen, die in den Hallen stehen geblieben sind
        final double pfeiler = unten ? 22 * glatt((fleck.getValue(x / 21.0 + 60, z / 21.0) - 0.60) / 0.16) : 0;
        return y -> {
            double d = (h - y) / 4.0 + 0.001;
            if (unten && y < -50 && d > 0) {
                double s = schlundInnen(x, y, z);
                if (s > -14) {
                    double rau = y > -102 ? 0.4 : 2.6 * fels.noise(x / 15.0, y / 11.0, z / 15.0) + 1.4 * fels.noise(x / 6.0, y / 5.0, z / 6.0);
                    if (y < -112 && s > 0) rau += pfeiler * (0.8 + 0.35 * fels.noise(x / 9.0, y / 14.0, z / 9.0));
                    d = Math.min(d, (-s + rau) / 3.0);
                }
            }
            return y <= -190 ? 1 : d;
        };
    }

    /** Fein genug für scharfe Stufenkanten. */
    @Override
    public int rasterXZ() {
        return 2;
    }

    @Override
    public int rasterY() {
        return 8;
    }

    // ------------------------------------------------------------------ Blöcke

    private static BlockState s(net.minecraft.world.level.block.Block b) {
        return b.defaultBlockState();
    }

    private static final BlockState GROB = s(Blocks.COARSE_DIRT), LEHM = s(Blocks.PACKED_MUD), KIES = s(Blocks.GRAVEL), SCHLAMM = s(Blocks.MUD),
            PODSOL = s(Blocks.PODZOL), ROTSAND = s(Blocks.RED_SAND), TON = s(Blocks.TERRACOTTA), ORANGE = s(Blocks.ORANGE_TERRACOTTA),
            BRAUN = s(Blocks.BROWN_TERRACOTTA), ROT = s(Blocks.RED_TERRACOTTA), GELB = s(Blocks.YELLOW_TERRACOTTA), WEISS = s(Blocks.WHITE_TERRACOTTA),
            HELLGRAU = s(Blocks.LIGHT_GRAY_TERRACOTTA), ZYAN = s(Blocks.CYAN_TERRACOTTA), GRANIT = s(Blocks.GRANITE), STEIN = s(Blocks.STONE),
            ANDESIT = s(Blocks.ANDESITE), TUFF = s(Blocks.TUFF), SCHIEFER = s(Blocks.DEEPSLATE), BASALT = s(Blocks.SMOOTH_BASALT),
            BRUCH = s(Blocks.COBBLED_DEEPSLATE), SCHWARZ = s(Blocks.BLACKSTONE), KALK = s(Blocks.CALCITE), GERAEUMT = s(Blocks.COBBLESTONE);
    private static final BlockState[] BAND_OBEN = {LEHM, TON, ORANGE, BRAUN, TON, ORANGE, HELLGRAU, LEHM, ROT};
    private static final BlockState[] BAND_MITTE = {ORANGE, ROT, GRANIT, TON, WEISS, ORANGE, GELB, GRANIT, BRAUN, TON};
    private static final BlockState[] BAND_STEIN = {GRANIT, STEIN, ANDESIT, HELLGRAU, STEIN, TUFF, STEIN, ANDESIT};
    private static final BlockState[] BAND_TIEF = {TUFF, SCHIEFER, ZYAN, SCHIEFER, BASALT, TUFF, SCHIEFER, SCHIEFER};
    private static final BlockState[] BAND_SCHLUND = {SCHIEFER, BASALT, SCHIEFER, SCHWARZ, BASALT, BRUCH};

    /**
     * Offene Adern im Schlund: Hier liegt das Erz in Boden, Decke und Wänden frei, in Nestern, die man im Licht des Helms
     * sieht. Dafür lohnt sich der Weg nach unten. Die Wände übernimmt {@code MinenBau.schlund}.
     */
    @org.jetbrains.annotations.Nullable
    BlockState ader(int x, int y, int z) {
        double n = fels.noise(x / 6.5 + 400, y / 5.0, z / 6.5 - 400);
        if (n < 0.43) return null;
        double w = einheit(hash(Math.floorDiv(x + 3, 13) * 31L + Math.floorDiv(y, 12), Math.floorDiv(z + 5, 13), 0x41444552L), 0);
        return w < 0.50 ? ModMinen.TIEFENERZ.get().defaultBlockState() : w < 0.68 ? s(Blocks.DEEPSLATE_GOLD_ORE) : w < 0.82 ? s(Blocks.DEEPSLATE_REDSTONE_ORE)
                : w < 0.90 ? s(Blocks.DEEPSLATE_LAPIS_ORE) : s(Blocks.DEEPSLATE_DIAMOND_ORE);
    }

    /** Gesteinsschicht in dieser Höhe: waagrechte Bänder, die sich über die ganze Welt leicht wellen. */
    public BlockState schicht(int x, int y, int z) {
        double yy = y + 5 * warp.getValue(x / 260.0, z / 260.0) + 1.3 * detail.getValue(x / 40.0, z / 40.0);
        int band = (int) Math.floor(yy / 2.0);
        // Bänder verschieden dick: manche Nummern übernehmen den Wert des Nachbarn
        long hh = hash(band, 0, 0x42414E44L);
        while (einheit(hh, 32) < 0.52) hh = hash(--band, 0, 0x42414E44L);
        BlockState[] satz = yy > 92 ? BAND_OBEN : yy > 34 ? BAND_MITTE : yy > -18 ? BAND_STEIN : yy > -90 ? BAND_TIEF : BAND_SCHLUND;
        return satz[(int) (einheit(hh, 0) * (satz.length - 0.001))];
    }

    @Override
    public Bloecke bloecke(int x, int z) {
        Grube g = grubeBei(x, z);
        final double u = g == null ? -1e9 : innen(g, x, z);
        final boolean drin = u > 0;
        final double str = drin ? strasse(g, x, z, u) : Double.NaN;
        final double rut = drin ? rutsch(g, x, z) : 0;
        final double fl = fleck.getValue(x / 26.0, z / 26.0), fein = 0.8 * detail.getValue(x / 21.0, z / 21.0) + 0.25 * detail.getValue(x / 5.0, z / 5.0);
        final long zuf = hash(x, z, 0x4F424552L);
        // Flecken statt Einzelpunkte: ein mittelfeines Rauschen mit nur wenig Streuung, sonst wirkt der Boden gesprenkelt
        final double w = Mth.clamp(0.5 + 0.55 * detail.getValue(x / 8.5 + 90, z / 8.5) + 0.16 * (einheit(zuf, 0) - 0.5), 0, 1);
        final Region reg = drin ? Region.TERRASSEN : region(x, 120, z);
        final double[] hh = reg == Region.HALDEN ? haldeMitFarbe(x, z) : new double[]{0, 0};
        final double hoch = hh[0], hf = hoch > 1 ? hh[1] : 0;
        final BlockState rost = ModMinen.ROSTSCHOTTER.get().defaultBlockState();
        final int nass = wasser(x, z);
        return new Bloecke() {
            @Override
            public BlockState oberflaeche(int y) {
                if (y < SCHLUND_Y && ader(x, y, z) instanceof BlockState erz) return erz;
                if (y < SCHLUND_Y) return fl > 0.45 ? KIES : fein > 0.3 ? BRUCH : schicht(x, y, z);
                if (y < nass) return drin ? (fein > 0.2 ? KIES : y < 0 ? BRUCH : ROTSAND) : fein > 0.35 ? KIES : fl > 0 ? ROTSAND : SCHLAMM;
                if (drin) {
                    if (!Double.isNaN(str)) return w < 0.62 ? KIES : LEHM;
                    if (rut > 0.4) return w < 0.5 ? KIES : w < 0.72 ? (y > 30 ? GROB : GERAEUMT) : schicht(x, y, z);
                    // Trittflächen sind staubig und ruhig, die Farbe steckt in den Wänden
                    if (y > 34) return fl > 0.4 ? rost : w > 0.86 ? KIES : fl < -0.35 ? LEHM : GROB;
                    if (y > -18) return fl > 0.45 ? rost : w > 0.6 ? KIES : fl < -0.2 ? GROB : GERAEUMT;
                    return w > 0.7 ? KIES : fl > 0.1 ? BRUCH : TUFF;
                }
                return switch (reg) {
                    case HALDEN -> hoch > 2 ? (hf < 0.3 ? (w < 0.75 ? KIES : GERAEUMT) : hf < 0.6 ? (w < 0.8 ? rost : KIES) : hf < 0.82 ? (w < 0.8 ? ROTSAND : rost)
                            : (w < 0.7 ? BASALT : KIES)) : fl > 0.2 ? KIES : GROB;
                    case STUMPFWALD -> fl > 0.35 ? PODSOL : fl < -0.45 ? LEHM : GROB;
                    case ROSTSEE -> y <= ROSTSEE_Y + 1 ? (fein > 0 ? ROTSAND : rost) : fl > 0.3 ? rost : fein > 0.4 ? LEHM : ROTSAND;
                    case SIEDLUNG -> fein > 0.5 ? KIES : fl > 0.3 ? LEHM : GROB;
                    default -> fl > 0.5 ? rost : fein > 0.55 ? KIES : fl < -0.45 ? LEHM : GROB;
                };
            }

            @Override
            public BlockState unterschicht(int y) {
                if (y < SCHLUND_Y && ader(x, y, z) instanceof BlockState erz) return erz;
                if (y < SCHLUND_Y || drin) return schicht(x, y, z);
                if (hoch > 6) return hf < 0.3 ? KIES : hf < 0.6 ? rost : hf < 0.82 ? s(Blocks.RED_SANDSTONE) : BASALT;
                return y > 92 && w < 0.5 ? GROB : LEHM;
            }

            @Override
            public BlockState unterseite(int y) {
                if (y < SCHLUND_Y && ader(x, y, z) instanceof BlockState erz) return erz;
                return schicht(x, y, z);
            }

            @Override
            public BlockState gestein(int y, int tiefe) {
                if (hoch > 8 && tiefe < hoch - 4) return w < 0.5 ? KIES : LEHM;
                return schicht(x, y, z);
            }
        };
    }

    public double fleck(int x, int z) {
        return fleck.getValue(x / 26.0, z / 26.0);
    }

    public double klumpen(int sorte, int x, int z) {
        return fleck.getValue(x / 15.0 + sorte * 31.7, z / 15.0 - sorte * 12.3);
    }
}
