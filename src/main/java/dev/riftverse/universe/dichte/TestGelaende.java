package dev.riftverse.universe.dichte;

import dev.riftverse.registry.ModBlocks;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

/**
 * Gelände der Dichte-Testwelt (Meilenstein 11, Entscheidungen M11-12 und M11-13). Die Welt zeigt alles, was die
 * 3D-Dichte kann: Jede Region hat ihre eigene Landschaftsform, an den Grenzen gehen sie weich ineinander über.
 * <ol start="0">
 *     <li>Hügelland mit Überhängen</li>
 *     <li>Tafelberge mit vorstehenden Gesteinsschichten</li>
 *     <li>Nadelfelsen</li>
 *     <li>Schlucht mit überhängenden Wänden und Felsbrücken</li>
 *     <li>Dünen</li>
 *     <li>Bogenfeld: Felsrippen mit Fenstern und Bögen</li>
 * </ol>
 * Darüber schweben Inseln mit zerklüfteten Unterseiten. In der Nähe der Ankunft stehen immer ein großer
 * schwebender Testberg mit kleinen Trabanten (Osten) und ein großer Felsbogen (Westen). Jede Region hat ihre eigene
 * Bodenfarbe (Beton, darunter Terrakotta), im Saum sieht man die Mischung; die Unterseiten der schwebenden Berge
 * sind aus Schwebstein, damit Löcher sofort auffallen.
 */
public final class TestGelaende implements Gelaende {

    /** Bodenhöhe ungefähr; alles über {@link #SCHWEBE_Y} gehört zu schwebenden Bergen. */
    public static final int BODEN = 72, SCHWEBE_Y = 130;
    /** Der feste Testberg schwebt östlich der Ankunft, der Bogen steht westlich davon. */
    public static final int BERG_DX = 72, BERG_DZ = 0, BERG_Y = 240, BERG_R = 52;
    public static final int BOGEN_DX = -64, BOGEN_DZ = 24, BOGEN_R = 26, BOGEN_DICKE = 6;
    /** Ankunft (muss zu {@code Einzigartig} passen): auf einem kleinen Aussichtsplateau. */
    public static final int ANKUNFT_DX = 0, ANKUNFT_DZ = -30;
    private static final double PLATEAU_R = 10, PLATEAU_RAND = 32;
    /** Halbe Breite, über die zwei Landschaftsformen an einer Regionsgrenze ineinander übergehen. */
    private static final double UEBERGANG = 28;

    private static final Block[] BETON = {Blocks.LIME_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE,
            Blocks.MAGENTA_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.WHITE_CONCRETE};
    private static final Block[] TERRAKOTTA = {Blocks.LIME_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA,
            Blocks.MAGENTA_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.WHITE_TERRACOTTA};
    /** „Pflanzen“ der Regionen: Kerzen überleben auf Beton und zeigen die Mischung im Saum. */
    public static final Block[] KERZEN = {Blocks.LIME_CANDLE, Blocks.ORANGE_CANDLE, Blocks.LIGHT_BLUE_CANDLE,
            Blocks.MAGENTA_CANDLE, Blocks.YELLOW_CANDLE, Blocks.WHITE_CANDLE};
    public static final int ARTEN = BETON.length;

    private final Regionskarte regionen;
    private final long seed;
    private final int mitteX, mitteZ;
    private final SimplexNoise grund, huegel, detail, tafel, schlucht, duene, rippe, schwebeMaske, schwebeHoehe, zacken;
    private final ImprovedNoise ueberhang, schicht, wand, fenster, rauh;
    /** Bodenhöhe unter der Mitte des Bogens, damit er nie ganz vergraben ist oder in der Luft hängt. */
    private final double bogenBoden;
    /** Höhe des Aussichtsplateaus an der Ankunft. */
    private final double plateauHoehe;

    public TestGelaende(long seed, int cellX, int cellZ, Regionskarte regionen) {
        this.regionen = regionen;
        this.seed = seed;
        this.mitteX = Multiverse.cellCenter(dev.riftverse.universe.UniverseType.TEST_DICHTE, cellX);
        this.mitteZ = Multiverse.cellCenter(dev.riftverse.universe.UniverseType.TEST_DICHTE, cellZ);
        RandomSource r = RandomSource.create(seed ^ 0x44494348544EL);
        this.grund = new SimplexNoise(r);
        this.huegel = new SimplexNoise(r);
        this.detail = new SimplexNoise(r);
        this.tafel = new SimplexNoise(r);
        this.schlucht = new SimplexNoise(r);
        this.duene = new SimplexNoise(r);
        this.rippe = new SimplexNoise(r);
        this.schwebeMaske = new SimplexNoise(r);
        this.schwebeHoehe = new SimplexNoise(r);
        this.zacken = new SimplexNoise(r);
        this.ueberhang = new ImprovedNoise(r);
        this.schicht = new ImprovedNoise(r);
        this.wand = new ImprovedNoise(r);
        this.fenster = new ImprovedNoise(r);
        this.rauh = new ImprovedNoise(r);
        this.bogenBoden = grundHoehe(mitteX + BOGEN_DX, mitteZ + BOGEN_DZ) + 4;
        this.plateauHoehe = grundHoehe(mitteX + ANKUNFT_DX, mitteZ + ANKUNFT_DZ) + 20;
    }

    public Regionskarte regionen() {
        return regionen;
    }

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

    /** Grate statt Hügel: 1 auf dem Kamm, 0 im Tal. */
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

    /** Gemeinsame Grundhöhe aller Landschaftsformen, damit die Übergänge nie riesige Stufen haben. */
    private double grundHoehe(double x, double z) {
        return BODEN + 9 * fbm(grund, x / 400.0, z / 400.0, 2);
    }

    // ------------------------------------------------------------------ Landschaftsformen

    /** Eine Landschaftsform für eine Rasterspalte. */
    private Spalte form(int art, int x, int z) {
        double g = grundHoehe(x, z);
        return switch (art) {
            case 0 -> huegelland(x, z, g);
            case 1 -> tafelberge(x, z, g);
            case 2 -> nadelfelsen(x, z, g);
            case 3 -> schlucht(x, z, g);
            case 4 -> duenen(x, z, g);
            default -> bogenfeld(x, z, g);
        };
    }

    /** Sanfte Hügel, deren Hänge das 3D-Rauschen zu Überhängen und Höhlenmäulern verbiegt. */
    private Spalte huegelland(int x, int z, double g) {
        double h = g + 2 + 26 * fbm(huegel, x / 160.0, z / 160.0, 4) + 4 * fbm(detail, x / 34.0, z / 34.0, 2);
        // Kliffkanten: lange Linien, an denen das Land um eine Stufe springt; die obere Kante hängt über
        double kn = tafel.getValue(x / 210.0 + 51.3, z / 210.0);
        double stufe = 16 * glatt(kn * 7 + 0.5);
        double kante = 1 - Math.min(1, Math.abs(kn) * 9);               // 1 direkt an der Kante
        // Mulden: hier und da tiefer als der Wasserspiegel, das gibt kleine Seen
        double mulde = 14 * glatt((fbm(duene, x / 70.0, z / 70.0, 2) - 0.35) * 4);
        double boden = h + stufe - mulde;
        double steil = Math.max(0.5, kante * 1.6);
        return y -> {
            double d = (boden - y) / 9.0;
            if (kante > 0 && y > h - 2 && y < h + stufe + 2) d = (boden - y) / 3.0;   // senkrechte Kliffwand
            double band = Math.abs(y - boden);
            if (band < 36) d += (1 - band / 36.0) * steil * ueberhang.noise(x / 22.0, y / 12.0, z / 22.0);
            return d;
        };
    }

    /** Tafelberge: Stufen mit steilen Kanten, die harten Gesteinsschichten stehen als Simse vor. */
    private Spalte tafelberge(int x, int z, double g) {
        double roh = 62 * glatt(fbm(tafel, x / 130.0, z / 130.0, 3) * 1.8 + 0.25) + 3 * fbm(detail, x / 30.0, z / 30.0, 2);
        double stufe = 15;
        double unten = Math.floor(roh / stufe) * stufe, f = (roh - unten) / stufe;
        double h = g - 4 + unten + stufe * glatt((f - 0.7) * 8);
        return y -> {
            double d = (h - y) / 3.0;
            // Waagrechte Schichten: dünn gestreckt in y, breit in x/z; harte Bänke stehen als Simse vor
            if (y > g - 10 && y < h + 6) d += 0.8 * schicht.noise(x / 60.0, y / 2.6, z / 60.0);
            return d;
        };
    }

    /** Nadelfelsen: einzelne hohe, nach oben dünner werdende, leicht geneigte Türme auf flachem Grund. */
    private Spalte nadelfelsen(int x, int z, double g) {
        double h = g - 3 + 5 * fbm(detail, x / 50.0, z / 50.0, 2);
        // Alle Türme der Nachbarzellen (Gitter 26 Blöcke, nicht jede Zelle hat einen): ein geneigter Turm ragt
        // auch über Spalten, deren nächster Turm ein anderer ist
        int zelle = 26;
        int gx = Math.floorDiv(x, zelle), gz = Math.floorDiv(z, zelle);
        double[] tx = new double[9], tz = new double[9], tr = new double[9], th = new double[9], nx = new double[9], nz = new double[9], te = new double[9];
        int n = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long hash = UniverseId.mix(seed ^ ((gx + dx) * 0x9E3779B97F4A7C15L) ^ ((gz + dz) * 0xC2B2AE3D27D4EB4FL) ^ 0x4E4144454CL);
                if ((hash & 0xFF) < 70) continue;
                tx[n] = (gx + dx + 0.2 + 0.6 * ((hash >>> 8) & 0xFF) / 255.0) * zelle;
                tz[n] = (gz + dz + 0.2 + 0.6 * ((hash >>> 16) & 0xFF) / 255.0) * zelle;
                tr[n] = 5 + 6 * ((hash >>> 24) & 0xFF) / 255.0;
                th[n] = 40 + 85 * ((hash >>> 32) & 0xFF) / 255.0;
                nx[n] = 0.25 * (((hash >>> 40) & 0xFF) / 127.5 - 1);
                nz[n] = 0.25 * (((hash >>> 48) & 0xFF) / 127.5 - 1);
                // Die Spitze endet stumpf, bevor der Turm dünner als das Raster wird; sonst zerfällt sie
                te[n] = 1 - Math.pow(Math.min(1, 3.8 / tr[n]), 1 / 0.55);
                // Turm, der diese Spalte nie erreicht (auch geneigt nicht), gar nicht erst merken
                double weit = tr[n] * 1.6 + Math.hypot(nx[n], nz[n]) * th[n] + 4;
                if (Math.hypot(x - tx[n], z - tz[n]) < weit) n++;
            }
        }
        final int anzahl = n;
        return y -> {
            double d = (h - y) / 6.0;
            for (int i = 0; i < anzahl; i++) {
                double t = (y - h) / th[i];                       // 0 am Fuß, 1 an der Spitze
                if (t <= -0.3 || t >= te[i]) continue;
                double s = Math.max(0, t);
                double qx = x - (tx[i] + nx[i] * s * s * th[i]), qz = z - (tz[i] + nz[i] * s * s * th[i]);
                double abstand = Math.sqrt(qx * qx + qz * qz);
                double rKern = tr[i] * (t < 0 ? 1.5 - t : Math.pow(1 - t, 0.55));
                double r = rKern + 0.3 * rKern * wand.noise(x / 9.0, y / 7.0, z / 9.0);
                // Oben flach abschließen: die Dichte fällt über die letzten 3 Blöcke auf null
                double deckel = (te[i] - t) * th[i] / 3.0;
                d = Math.max(d, Math.min((r - abstand) / 2.0, deckel));
            }
            return d;
        };
    }

    /** Hochplateau mit einer tiefen, gewundenen Schlucht; die Wände hängen über, hier und da spannt eine Felsbrücke. */
    private Spalte schlucht(int x, int z, double g) {
        double plateau = g + 22 + 10 * glatt(fbm(tafel, x / 90.0, z / 90.0, 2) + 0.5) + 4 * fbm(detail, x / 40.0, z / 40.0, 2);
        double sohle = g - 20;
        return y -> {
            double d = (plateau - y) / 6.0;
            if (y > sohle && y < plateau + 4) {
                // Die Schlucht folgt einer Nulllinie, die mit der Höhe seitlich wandert: überhängende Wände
                double wx = x + 14 * wand.noise(x / 70.0, y / 26.0, z / 70.0);
                double wz = z + 14 * wand.noise(z / 70.0 + 31.7, y / 26.0, x / 70.0);
                double n = Math.min(Math.abs(schlucht.getValue(wx / 150.0, wz / 150.0)),
                        1.4 * Math.abs(schlucht.getValue(wz / 95.0 + 17.3, wx / 95.0)));
                double breite = 0.13 + 0.07 * (y - sohle) / (plateau - sohle);
                double luft = (breite - n) * 60;
                // Felsbrücken: dünne Bänder, in denen die Schlucht geschlossen bleibt
                double bruecke = fenster.noise(x / 40.0, y / 5.0, z / 40.0);
                if (bruecke > 0.42 && y > sohle + 12) luft -= (bruecke - 0.42) * 30;
                if (luft > 0) d = Math.min(d, -luft);
            }
            return d;
        };
    }

    /** Dünen: lange, schief gewellte Kämme mit flachen Mulden. */
    private Spalte duenen(int x, int z, double g) {
        double u = x * 0.8 + z * 0.6, v = -x * 0.6 + z * 0.8;
        // Sägezahn quer zum Wind: sanft hinauf, steil hinab (Leeseite), Kämme leicht geschwungen
        double welle = u / 64.0 + 0.9 * duene.getValue(v / 180.0, u / 400.0);
        double phase = welle - Math.floor(welle);
        double profil = phase < 0.75 ? phase / 0.75 : (1 - phase) / 0.25;
        double hoehe = 8 + 8 * (duene.getValue(v / 120.0 + 40, u / 120.0) + 1);
        double h = g - 7 + hoehe * glatt(profil) + 2 * fbm(detail, x / 80.0, z / 80.0, 2);
        return y -> (h - y) / 8.0;
    }

    /** Bogenfeld: schmale Felsrippen, durch die das 3D-Rauschen Fenster und Bögen schneidet. */
    private Spalte bogenfeld(int x, int z, double g) {
        double r = grat(rippe, x / 130.0, z / 130.0, 1);
        double h = g - 2 + 52 * glatt((r - 0.55) * 2.6) + 2 * fbm(detail, x / 60.0, z / 60.0, 2);
        double boden = g - 2;
        return y -> {
            double d = (h - y) / 4.0;
            if (y > boden + 5 && y < h - 3) {
                // Große Fenster: ein dünnes Blatt im 3D-Rauschen wird ausgeschnitten
                double n = Math.abs(fenster.noise(x / 44.0, y / 30.0, z / 44.0));
                double loch = (0.09 - n) * 30;
                if (loch > 0) d = Math.min(d, -loch);
            }
            return d;
        };
    }

    // ------------------------------------------------------------------ Gelände

    @Override
    public Spalte spalte(int x, int z) {
        // Landschaftsform aus der Region, an der Grenze weich gemischt
        Regionskarte.Region reg = regionen.bei(x, z);
        Spalte a = form(reg.art(), x, z);
        double w = reg.nachbar() == reg.art() ? 0 : 0.5 * (1 - glatt(reg.abstand() / UEBERGANG));
        Spalte b = w > 0.001 ? form(reg.nachbar(), x, z) : null;
        final double wb = w;

        // Aussichtsplateau an der Ankunft: ein flacher Hügel, von dem man Testberg und Bogen sieht
        double px = x - (mitteX + ANKUNFT_DX), pz = z - (mitteZ + ANKUNFT_DZ);
        double ankunft = Math.sqrt(px * px + pz * pz);
        final double wp = 1 - glatt((ankunft - PLATEAU_R) / PLATEAU_RAND);
        // Unter dem Testberg ein ruhiges Tal, damit er frei schwebt
        double tbx = x - (mitteX + BERG_DX), tbz = z - (mitteZ + BERG_DZ);
        final double wt = 1 - glatt((Math.sqrt(tbx * tbx + tbz * tbz) - BERG_R * 0.6) / (BERG_R * 0.9));
        // Um den großen Bogen ebenfalls ein Tal, sonst steckt er in einem Plateau
        double gbx = x - (mitteX + BOGEN_DX), gbz = (z - (mitteZ + BOGEN_DZ)) * 1.8;
        final double wg = 1 - glatt((Math.sqrt(gbx * gbx + gbz * gbz) - BOGEN_R - 10) / 34.0);
        final double talHoehe = grundHoehe(x, z) + 2 + 4 * fbm(detail, x / 30.0, z / 30.0, 2);
        final double bogenTal = bogenBoden - 3 + 3 * fbm(detail, x / 24.0, z / 24.0, 2);

        // Schwebende Inseln: oben wellig, unten zerklüftet mit hängenden Zacken; über der Ankunft frei,
        // sonst landet man auf einer Insel statt auf dem Plateau
        double oben = Double.NaN, unten = Double.NaN;
        double m = fbm(schwebeMaske, x / 210.0, z / 210.0, 3) - 0.5 * (1 - glatt((ankunft - 30) / 40));
        if (m > 0.32) {
            double k = (m - 0.32) / 0.68;
            double mitte = 240 + 40 * fbm(schwebeHoehe, x / 500.0, z / 500.0, 2);
            double zk = grat(zacken, x / 11.0, z / 11.0, 2);
            double rand = glatt(k * 6);                                     // dünn auslaufender Rand
            oben = mitte + rand * (4 + k * 22 + 3 * fbm(detail, x / 24.0, z / 24.0, 2));
            unten = mitte - rand * (3 + Math.pow(k, 1.4) * 52 * (0.55 + 0.6 * zk));   // tiefstens Y 140
        }
        // Der feste Testberg, mit hängenden Felszapfen (eigene Form, damit Inseln ihn nicht anschneiden)
        double bergOben = Double.NaN, bergUnten = Double.NaN;
        double bx = x - (mitteX + BERG_DX), bz = z - (mitteZ + BERG_DZ);
        double bd = Math.sqrt(bx * bx + bz * bz) / (BERG_R * (1 + 0.14 * fbm(detail, bx / 30.0, bz / 30.0, 2)));
        if (bd < 1) {
            double k = 1 - bd * bd;
            double zk = grat(zacken, x / 9.0, z / 9.0, 2);
            // Oben ein zerklüfteter Gipfel statt einer Kuppel
            double gipfel = Math.pow(k, 1.6) * (14 + 40 * Math.pow(grat(rippe, x / 34.0 + 7.1, z / 34.0, 3), 2.5));
            bergOben = BERG_Y + 6 + k * 8 + gipfel + 3 * fbm(huegel, x / 16.0, z / 16.0, 2);
            bergUnten = BERG_Y - 4 - Math.pow(k, 1.2) * 92 * (0.62 + 0.45 * zk);
        }
        // Trabanten: fünf kleine Inseln im Kreis um den Testberg, als eigene Form neben dem Berg
        double trabOben = Double.NaN, trabUnten = Double.NaN;
        for (int i = 0; i < 5; i++) {
            double winkel = i * 1.2566 + 0.4;
            double tx = x - (mitteX + BERG_DX + Math.cos(winkel) * (BERG_R + 26 + 7 * i));
            double tz = z - (mitteZ + BERG_DZ + Math.sin(winkel) * (BERG_R + 26 + 7 * i));
            double tr = 7 + 2.5 * i;
            double td = Math.sqrt(tx * tx + tz * tz) / tr;
            if (td < 1) {
                double k = 1 - td * td;
                double ty = BERG_Y - 30 + 17 * i;
                double rand = glatt(k * 5);
                trabOben = ty + rand * (2 + k * 4);
                trabUnten = ty - rand * (2 + k * tr * 1.6);
            }
        }
        final double schwebOben = oben, schwebUnten = unten, tOben = trabOben, tUnten = trabUnten;
        final double bOben = bergOben, bUnten = bergUnten;
        final double bogenX = x - (mitteX + BOGEN_DX), bogenZ = z - (mitteZ + BOGEN_DZ);
        final boolean bogenNah = Math.abs(bogenX) <= BOGEN_R + BOGEN_DICKE + 6 && Math.abs(bogenZ) <= BOGEN_DICKE + 6;

        return y -> {
            double d = a.dichte(y);
            if (b != null) d += (b.dichte(y) - d) * wb;
            if (wt > 0 && y < SCHWEBE_Y) d += ((talHoehe - y) / 8.0 - d) * wt;
            if (wg > 0 && y < SCHWEBE_Y) d += ((bogenTal - y) / 8.0 - d) * wg;
            if (wp > 0 && y < SCHWEBE_Y) d += ((plateauHoehe - y) / 6.0 - d) * wp;
            // Verwitterung legt nur Fels an (höchstens ein Hauch wird abgetragen), sonst zerschneidet sie dünne
            // Zapfen und die Stücke schweben einzeln
            d = Math.max(d, insel(schwebOben, schwebUnten, 5.0, x, y, z));
            d = Math.max(d, insel(bOben, bUnten, 5.0, x, y, z));
            d = Math.max(d, insel(tOben, tUnten, 4.0, x, y, z));
            if (bogenNah) {
                // Halber Ring in der x-y-Ebene, der Fuß steckt im Boden, die Oberfläche leicht verwittert
                double ry = y - (bogenBoden - 4);
                double ring = Math.sqrt(bogenX * bogenX + ry * ry) - BOGEN_R;
                double rohr = BOGEN_DICKE + 1.2 * rauh.noise(x / 6.0, y / 6.0, z / 6.0) - Math.sqrt(ring * ring + bogenZ * bogenZ);
                if (ry > -12) d = Math.max(d, rohr / 2.0);
            }
            return d;
        };
    }

    /** Dichte einer schwebenden Form zwischen oben und unten; NaN heißt: keine Form in dieser Spalte. */
    private double insel(double oben, double unten, double weich, int x, int y, int z) {
        if (Double.isNaN(oben) || y < unten - 9 || y > oben + 9) return -1;
        double v = Math.min(oben - y, y - unten) / weich;
        return v + 0.3 * Math.max(-0.15, rauh.noise(x / 14.0, y / 12.0, z / 14.0));
    }

    @Override
    public Bloecke bloecke(int x, int z) {
        int art = regionen.bei(x, z).gestreut(x, z, regionen.seed());
        BlockState oben = BETON[art].defaultBlockState();
        BlockState unter = TERRAKOTTA[art].defaultBlockState();
        BlockState schweb = ModBlocks.SCHWEBSTEIN.get().defaultBlockState();
        return new Bloecke() {
            @Override
            public BlockState oberflaeche(int y) {
                return oben;
            }

            @Override
            public BlockState unterschicht(int y) {
                return unter;
            }

            @Nullable
            @Override
            public BlockState unterseite(int y) {
                return y >= SCHWEBE_Y ? schweb : null;
            }
        };
    }

    /** Art der Region an einer Stelle (mit gestreuter Mischung im Saum). */
    public int art(int x, int z) {
        return regionen.bei(x, z).gestreut(x, z, regionen.seed());
    }
}
