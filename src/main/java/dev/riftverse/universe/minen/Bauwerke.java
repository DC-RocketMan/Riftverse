package dev.riftverse.universe.minen;

import dev.riftverse.registry.ModMinen;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Die Bauwerke der Verlassenen Minen (M13-08 bis M13-15), alle per Code gezeichnet. Koordinaten wie in {@link Zeichner}:
 * x nach vorne, z nach rechts, y = 0 ist der erste Luftblock über dem Boden. Zufall kommt nur aus der Stelle in der Welt,
 * damit jeder Chunk dasselbe Bauwerk zeichnet.
 */
final class Bauwerke {
    private static final Block ROST = ModMinen.ROSTBLECH.get(), GELB = ModMinen.MASCHINENBLECH.get(), STAHL = ModMinen.STAHLBLECH.get(),
            TRAEGER = ModMinen.STAHLTRAEGER.get(), GITTER = ModMinen.ROSTGITTER.get(), ROSTB = ModMinen.GITTERROST.get(), WARN = ModMinen.WARNSTREIFEN.get(),
            LAMPE = ModMinen.GRUBENLAMPE.get(), FLUT = ModMinen.FLUTLICHT.get(), WARNL = ModMinen.WARNLEUCHTE.get(), BAND = ModMinen.FOERDERBAND.get();

    private Bauwerke() {
    }

    private static double w(Zeichner q, int x, int y, int z, long salz) {
        return MinenGelaende.einheit(MinenGelaende.hash(q.weltX(x, z) * 31L + y, q.weltZ(x, z), salz), 0);
    }

    // ------------------------------------------------------------------ Schaufelradbagger (M13-08)

    /** Nabe des Schaufelrads im Bauwerk und Halbmesser des Rads. */
    static final int RAD_X = 62, RAD_Y = 6, RAD_R = 10;

    /**
     * Der große Bagger, etwa 110 Blöcke lang: Raupen, Drehkranz, Maschinenhaus, zwei Masten, vorne der Ausleger mit dem
     * Schaufelrad, hinten der Ballastarm, seitlich der Abwurfausleger. Die Ankunft liegt auf dem Laufsteg des Auslegers.
     */
    static void bagger(Zeichner q, boolean mitRad) {
        BlockState gelb = GELB.defaultBlockState(), rost = ROST.defaultBlockState(), stahl = STAHL.defaultBlockState();
        // Raupen: vier Fahrwerke mit Laufrollen und Kettenplatten
        for (int s = -1; s <= 1; s += 2) {
            for (int f = -1; f <= 1; f += 2) {
                int cx = f * 9, cz = s * 9;
                for (int x = cx - 7; x <= cx + 7; x++) {
                    for (int z = cz - 2; z <= cz + 2; z++) {
                        for (int y = 0; y <= 4; y++) {
                            int ende = Math.abs(x - cx);
                            if (ende == 7 && (y == 0 || y == 4)) continue;
                            boolean rand = y == 0 || y == 4 || ende == 7;
                            if (rand) q.set(x, y, z, (x & 1) == 0 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : stahl);
                            else if (Math.abs(z - cz) < 2) q.set(x, y, z, stahl);
                            else if ((x - cx + 20) % 4 == 0 && y == 2) q.set(x, y, z, TRAEGER);
                            else if (ende < 6) q.set(x, y, z, rost);
                        }
                    }
                }
                q.box(cx - 2, 5, cz - 1, cx + 2, 6, cz + 1, TRAEGER);
            }
        }
        // Unterwagen und Drehkranz
        q.box(-12, 6, -10, 12, 7, 10, gelb);
        for (int x = -12; x <= 12; x++) for (int s = -1; s <= 1; s += 2) q.set(x, 7, s * 10, WARN);
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) {
            double d = Math.hypot(x, z);
            if (d <= 8.3) q.set(x, 8, z, d > 7 ? stahl : rost);
            if (d <= 7.2) q.set(x, 9, z, stahl);
        }
        // Oberwagen: Plattform mit Geländer
        q.box(-20, 10, -8, 14, 10, 8, rost);
        for (int x = -20; x <= 14; x++) for (int s = -1; s <= 1; s += 2) q.set(x, 11, s * 8, GITTER);
        for (int z = -8; z <= 8; z++) if (Math.abs(z) > 3) {
            q.set(14, 11, z, GITTER);
            q.set(-20, 11, z, GITTER);
        }
        // Treppe vom Boden zur Plattform (rechts)
        for (int i = 0; i <= 10; i++) {
            q.set(-3 + i, i, 11, q.treppe(ModMinen.ROSTBLECH_TREPPE.get(), 0));
            q.set(-3 + i, i, 12, q.treppe(ModMinen.ROSTBLECH_TREPPE.get(), 0));
            if (i > 1) q.linie(-3 + i, i - 1, 12, -3 + i, i - 1, 12, TRAEGER);
            for (int k = 1; k <= 3; k++) for (int z = 11; z <= 12; z++) q.set(-3 + i, i + k, z, Blocks.AIR);
            q.set(-3 + i, i + 1, 13, GITTER);
        }
        q.box(8, 10, 9, 11, 10, 12, ROSTB);
        q.leer(8, 11, 8, 10, 13, 8);
        for (int z = 9; z <= 12; z++) q.set(12, 11, z, GITTER);
        // Maschinenhaus
        q.huelle(-18, 11, -6, -2, 18, 6, gelb);
        q.leer(-17, 11, -5, -3, 17, 5);
        for (int x = -16; x <= -4; x += 3) for (int s = -1; s <= 1; s += 2) q.box(x, 14, s * 6, x + 1, 15, s * 6, Blocks.GRAY_STAINED_GLASS);
        for (int x = -18; x <= -2; x++) for (int s = -1; s <= 1; s += 2) q.set(x, 11, s * 6, WARN);
        q.leer(-2, 11, 3, -2, 13, 4);
        q.box(-15, 11, -3, -8, 13, 0, stahl);
        q.box(-14, 14, -2, -12, 16, -1, TRAEGER);
        q.set(-6, 11, -4, Blocks.BARREL);
        q.set(-5, 11, -4, Blocks.BARREL);
        q.set(-9, 17, 2, q.an(LAMPE, 5));
        q.set(-15, 17, 3, q.an(LAMPE, 5));
        // Abgasrohre auf dem Dach
        for (int z = -4; z <= 0; z += 2) q.box(-15, 19, z, -15, 22 + (z & 2), z, Blocks.POLISHED_BASALT);
        // Führerhaus vorne rechts, ragt über die Kante
        q.huelle(13, 12, 5, 20, 17, 10, gelb);
        q.leer(14, 13, 6, 19, 16, 9);
        q.box(20, 13, 6, 20, 16, 9, Blocks.GRAY_STAINED_GLASS);
        q.box(15, 14, 10, 19, 16, 10, Blocks.GRAY_STAINED_GLASS);
        q.leer(13, 13, 7, 13, 14, 7);
        q.box(10, 12, 6, 12, 12, 8, ROSTB);
        q.set(18, 13, 7, q.treppe(Blocks.SPRUCE_STAIRS, 2));
        q.set(19, 13, 6, Blocks.LEVER.defaultBlockState());
        q.set(19, 13, 8, STAHL);
        q.set(16, 16, 8, q.an(LAMPE, 5));
        q.linie(13, 11, 6, 19, 11, 6, TRAEGER);
        q.linie(13, 11, 9, 19, 11, 9, TRAEGER);
        // Mast: zwei A-Böcke
        for (int s = -1; s <= 1; s += 2) {
            q.linie(8, 11, s * 6, -1, 44, s * 2, TRAEGER);
            q.linie(-12, 19, s * 6, -2, 44, s * 2, TRAEGER);
            q.linie(-9, 26, s * 5, 4, 26, s * 5, TRAEGER);
            q.linie(-6, 34, s * 4, 2, 34, s * 4, TRAEGER);
        }
        for (int y : new int[]{26, 34}) q.linie(4 - (y - 26) / 4, y, -5 + (y - 26) / 8, 4 - (y - 26) / 4, y, 5 - (y - 26) / 8, TRAEGER);
        q.box(-4, 44, -3, 1, 45, 3, gelb);
        q.set(-1, 46, 0, q.an(WARNL, 4));
        q.set(1, 46, 2, q.waag(FLUT, 0));
        q.set(1, 46, -2, q.waag(FLUT, 0));
        q.set(-4, 46, 0, q.waag(FLUT, 2));
        // Arbeitslicht rundum: Maschinenhaus, Ausleger, Radkopf
        for (int x = -16; x <= -4; x += 6) for (int k = -1; k <= 1; k += 2) q.set(x, 18, k * 7, q.waag(FLUT, k > 0 ? 1 : 3));
        q.set(21, 17, 6, q.waag(FLUT, 0));
        q.set(21, 17, 9, q.waag(FLUT, 0));
        for (int x : new int[]{22, 36, 54}) for (int k = -1; k <= 1; k += 2) q.set(x, auslegerY(x) - 5, k * 4, q.waag(FLUT, k > 0 ? 1 : 3));
        // Ausleger: Fachwerk mit Laufsteg oben und Förderband im Innern
        for (int x = 6; x <= 58; x++) {
            int y = auslegerY(x);
            boolean stufe = auslegerY(x - 1) != y;
            for (int s = -1; s <= 1; s += 2) {
                q.set(x, y, s * 3, q.saeule(TRAEGER, 0));
                q.set(x, y - 5, s * 3, q.saeule(TRAEGER, 0));
                int k = Math.floorMod(x, 10);
                int d = k < 5 ? k : 10 - k;
                q.set(x, y - 5 + d, s * 3, TRAEGER);
                if (k == 0) for (int yy = y - 4; yy < y; yy++) q.set(x, yy, s * 3, TRAEGER);
                q.set(x, y + 1, s * 3, GITTER);
            }
            for (int z = -2; z <= 2; z++) {
                q.set(x, y, z, w(q, x, 0, z, 77) < 0.05 && Math.abs(x - 47) > 5 ? Blocks.AIR.defaultBlockState() : ROSTB.defaultBlockState());
                for (int yy = y + 1; yy <= y + 4; yy++) if (q.hole(x, yy, z).is(GITTER)) q.set(x, yy, z, Blocks.AIR);
            }
            if (stufe) for (int z = -1; z <= 1; z++) q.set(x, y + 1, z, q.stufe(ModMinen.ROSTBLECH_STUFE.get(), false));
            q.set(x, y - 5, 0, q.waag(BAND, 2));
            q.set(x, y - 5, 1, stahl);
            q.set(x, y - 5, -1, stahl);
            if (x % 12 == 0) {
                q.set(x, y + 2, 3, q.an(LAMPE, 4));
                q.set(x, y + 2, -3, q.an(LAMPE, 4));
            }
        }
        q.leer(6, 15, -1, 14, 18, 1);
        // Aussichtskanzel an der Ankunft
        int ky = auslegerY(47);
        q.box(44, ky, 3, 50, ky, 6, ROSTB);
        q.box(44, ky, -6, 50, ky, -3, ROSTB);
        for (int s = -1; s <= 1; s += 2) {
            for (int x = 44; x <= 50; x++) {
                q.set(x, ky + 1, s * 3, Blocks.AIR);
                q.set(x, ky + 1, s * 6, GITTER);
            }
            for (int z = 4; z <= 5; z++) {
                q.set(44, ky + 1, s * z, GITTER);
                q.set(50, ky + 1, s * z, GITTER);
            }
            q.linie(44, ky - 1, s * 3, 44, ky - 1, s * 6, TRAEGER);
            q.linie(50, ky - 1, s * 3, 50, ky - 1, s * 6, TRAEGER);
        }
        // Radkopf: Gabel um die Nabe
        int ey = auslegerY(58);
        for (int s = -1; s <= 1; s += 2) {
            q.linie(56, ey - 3, s * 3, RAD_X, RAD_Y, s * 3, TRAEGER);
            q.linie(58, ey, s * 3, RAD_X + 1, RAD_Y + 1, s * 3, TRAEGER);
            q.box(RAD_X - 1, RAD_Y - 1, s * 3, RAD_X + 1, RAD_Y + 1, s * 3, gelb);
            q.set(RAD_X, RAD_Y, s * 2, stahl);
        }
        for (int z = -2; z <= 2; z++) for (int y = ey + 1; y <= ey + 1; y++) q.set(59, y, z, GITTER);
        q.box(59, ey, -3, 59, ey, 3, stahl);
        q.set(59, ey + 2, 0, q.an(WARNL, 4));
        q.box(RAD_X, RAD_Y, -1, RAD_X, RAD_Y, 1, q.saeule(TRAEGER, 2));
        if (mitRad) q.set(RAD_X, RAD_Y, 0, q.waag(ModMinen.SCHAUFELRAD.get(), 0));
        // Ballastarm nach hinten
        for (int x = -44; x <= -20; x++) {
            for (int s = -1; s <= 1; s += 2) {
                q.set(x, 17, s * 4, q.saeule(TRAEGER, 0));
                q.set(x, 12 + (x + 44) / 12, s * 4, q.saeule(TRAEGER, 0));
                int k = Math.floorMod(x, 8);
                q.set(x, 13 + (k < 4 ? k : 8 - k), s * 4, TRAEGER);
                q.set(x, 18, s * 4, GITTER);
            }
            for (int z = -3; z <= 3; z++) q.set(x, 17, z, Math.abs(z) < 3 ? ROSTB : ROST);
        }
        q.box(-20, 11, -4, -19, 17, 4, TRAEGER);
        q.leer(-20, 11, -2, -19, 16, 2);
        for (int i = 0; i <= 6; i++) q.set(-19, 11 + i, 5, q.leiter(1));
        q.box(-46, 8, -6, -38, 16, 6, stahl);
        q.box(-46, 12, -6, -38, 13, 6, WARN);
        q.set(-46, 17, 0, q.an(WARNL, 4));
        // Seile vom Mast zu Ausleger und Ballast
        for (int s = -1; s <= 1; s += 2) {
            q.seil(1, 45, s * 2, 54, auslegerY(54) + 2, s * 3);
            q.seil(1, 44, s * 3, 30, auslegerY(30) + 2, s * 3);
            q.seil(-4, 45, s * 2, -42, 18, s * 4);
        }
        // Abwurfausleger nach links: Band auf einem Träger, gestützt auf einem Bock
        for (int i = 9; i <= 46; i++) {
            int y = 11 + i / 6;
            q.set(-6, y, -i, q.waag(BAND, 3));
            q.set(-7, y, -i, q.saeule(TRAEGER, 2));
            q.set(-5, y, -i, q.saeule(TRAEGER, 2));
            q.set(-7, y + 1, -i, GITTER);
            q.set(-5, y + 1, -i, GITTER);
            if (i % 6 == 0) q.linie(-7, y - 2, -i, -5, y - 2, -i, TRAEGER);
            q.set(-6, y - 2, -i, q.saeule(TRAEGER, 2));
        }
        for (int s = -1; s <= 1; s += 2) q.linie(-6 + s * 5, 0, -34, -6 + s, 16, -34, TRAEGER);
        q.box(-9, 0, -36, -3, 0, -32, stahl);
        // Ketten und Lappen, die vom Ausleger hängen
        for (int x = 10; x < 56; x += 5) {
            int l = 2 + (int) (w(q, x, 1, 0, 78) * 9);
            for (int k = 1; k <= l; k++) q.dazu(x, auslegerY(x) - 5 - k, w(q, x, 2, 0, 79) < 0.5 ? 3 : -3, q.kette(1));
        }
    }

    static int auslegerY(int x) {
        return 15 - Math.max(0, x - 6) / 9;
    }

    // ------------------------------------------------------------------ Förderbandbrücke (M13-09)

    /** Lange Bandbrücke von x = 0 bis {@code lang}, fällt um {@code fall} Blöcke; am Ende abgebrochen. */
    static void bandbruecke(Zeichner q, MinenGelaende g, int lang, int fall, boolean bruch) {
        for (int x = 0; x <= lang; x++) {
            int y = 6 - fall * x / Math.max(1, lang);
            boolean ende = bruch && x > lang - 9;
            double kaputt = ende ? (x - lang + 9) / 9.0 : 0.02;
            if (ende) y -= (x - lang + 9) * (x - lang + 9) / 14;
            for (int s = -1; s <= 1; s += 2) {
                if (w(q, x, 0, s, 11) > kaputt) q.set(x, y, s * 2, q.saeule(TRAEGER, 0));
                if (w(q, x, 1, s, 11) > kaputt) q.set(x, y + 4, s * 2, q.saeule(TRAEGER, 0));
                int k = Math.floorMod(x, 8), d = k < 4 ? k : 8 - k;
                if (w(q, x, 2, s, 11) > kaputt && d > 0) q.set(x, y + d, s * 2, q.saeule(TRAEGER, 1));
            }
            q.set(x, y, 0, q.waag(BAND, 2));
            for (int z = -1; z <= 1; z += 2) if (w(q, x, 3, z, 11) > kaputt + 0.03) q.set(x, y, z, ROSTB);
            // Wellblechdach mit Löchern
            for (int z = -2; z <= 2; z++) if (w(q, x / 3, 4, z / 2, 11) > 0.3 + kaputt) q.set(x, y + 5, z, q.stufe(ModMinen.ROSTBLECH_STUFE.get(), false));
            if (x % 12 == 6) q.set(x, y + 4, 0, q.an(LAMPE, 5));
            if (x % 12 == 6) q.set(x, y + 4, -1, q.saeule(TRAEGER, 2));
            if (x % 12 == 6) q.set(x, y + 4, 1, q.saeule(TRAEGER, 2));
            // Warnlichter an den Kanten, Scheinwerfer an den Stützen
            if (x % 15 == 7 && !ende) for (int s = -1; s <= 1; s += 2) q.set(x, y + 5, s * 2, q.an(WARNL, 4));
            if (x % 30 == 14 && !ende) for (int s = -1; s <= 1; s += 2) q.set(x, y, s * 3, q.waag(FLUT, s > 0 ? 1 : 3));
            // Stützen bis zum Boden
            if (x % 30 == 14 && !ende) {
                int boden = (int) Math.floor(g.hoehe(q.weltX(x, 0), q.weltZ(x, 0))) - q.weltY(0) - 2;
                for (int s = -1; s <= 1; s += 2) {
                    for (int yy = y - 1; yy >= boden; yy--) {
                        int auf = Math.min(3, (y - yy) / 14);
                        q.set(x - 1, yy, s * (2 + auf), TRAEGER);
                        q.set(x + 1, yy, s * (2 + auf), TRAEGER);
                        if ((y - yy) % 7 == 0) {
                            for (int z = -2 - auf; z <= 2 + auf; z++) q.set(x, yy, z, q.saeule(TRAEGER, 2));
                        }
                        int kk = (y - yy) % 14, dd = kk < 7 ? kk : 14 - kk;
                        q.set(x, yy, s * Math.max(0, dd * (2 + auf) / 7), GITTER);
                    }
                    q.box(x - 2, boden - 2, s * 5 - 1, x + 2, boden + 1, s * 2, Blocks.STONE_BRICKS);
                }
            }
        }
        if (bruch) for (int k = 0; k < 14; k++) {
            q.dazu(lang + 1 - k % 3, 6 - fall - 6 - k, k % 2 == 0 ? 2 : -2, q.kette(1));
        }
    }

    // ------------------------------------------------------------------ Turmdrehkran (M13-10)

    static void kran(Zeichner q, int hoch, int lang, int last, int haken) {
        q.box(-3, -2, -3, 3, 0, 3, Blocks.STONE_BRICKS);
        for (int y = 1; y <= hoch; y++) {
            for (int[] e : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) q.set(e[0], y, e[1], TRAEGER);
            int k = y % 4;
            q.set(-1, y, 0, k % 2 == 0 ? q.saeule(TRAEGER, 2) : Blocks.AIR.defaultBlockState());
            q.set(1, y, 0, k % 2 == 1 ? q.saeule(TRAEGER, 2) : Blocks.AIR.defaultBlockState());
            q.set(0, y, -1, q.leiter(1));
            q.set(0, y, 1, k == 0 ? q.saeule(TRAEGER, 0) : Blocks.AIR.defaultBlockState());
            // Die Leiter braucht eine Wand
            q.set(0, y, -2, ROST);
        }
        // Kanzel
        q.huelle(1, hoch + 1, -2, 5, hoch + 4, 2, GELB.defaultBlockState());
        q.leer(2, hoch + 2, -1, 4, hoch + 3, 1);
        q.box(5, hoch + 2, -1, 5, hoch + 3, 1, Blocks.GRAY_STAINED_GLASS);
        q.box(-2, hoch + 1, -2, 0, hoch + 1, 2, ROST);
        // Ausleger und Gegenausleger
        for (int x = -14; x <= lang; x++) {
            int y = hoch + 6;
            q.set(x, y, -1, q.saeule(TRAEGER, 0));
            q.set(x, y, 1, q.saeule(TRAEGER, 0));
            if (x > 0) q.set(x, y + 2, 0, q.saeule(TRAEGER, 0));
            if (Math.floorMod(x, 2) == 0) q.set(x, y + (x > 0 ? 1 : 0), 0, GITTER);
            if (x < 0) q.set(x, y, 0, ROSTB);
        }
        q.box(0, hoch + 5, -1, 0, hoch + 12, 1, TRAEGER);
        q.box(-14, hoch + 3, -1, -10, hoch + 5, 1, STAHL);
        q.box(-14, hoch + 4, -1, -10, hoch + 4, 1, WARN);
        q.seil(0, hoch + 12, 0, lang * 2 / 3, hoch + 9, 0);
        q.seil(0, hoch + 12, 0, -12, hoch + 7, 0);
        q.set(0, hoch + 13, 0, q.an(WARNL, 4));
        q.set(lang, hoch + 7, 0, q.an(WARNL, 4));
        q.set(6, hoch + 5, 0, q.waag(FLUT, 0));
        // Laufkatze, Seil und Last
        q.box(last - 1, hoch + 5, -1, last + 1, hoch + 5, 1, GELB);
        int ly = hoch + 4 - haken;
        for (int s = -1; s <= 1; s += 2) q.seil(last + s, hoch + 4, 0, last + s, ly, 0, 0);
        for (int s = -1; s <= 1; s += 2) q.set(last + s, ly, 0, q.kette(0));
        q.box(last - 2, ly - 3, -1, last + 2, ly - 1, 1, ROST);
        q.box(last - 1, ly - 2, 0, last + 1, ly - 1, 0, Blocks.GRAVEL);
    }

    // ------------------------------------------------------------------ Förderturm und Schacht (M13-10)

    /** Fördergerüst über dem Schacht mit Seilscheiben, daneben die Schachthalle. */
    static void foerderturm(Zeichner q, int tief, java.util.List<Integer> halte) {
        // Schachtröhre 5 × 5, ausgemauert
        for (int y = -1; y >= -tief; y--) {
            q.waende(-3, y, -3, 3, y, 3, (Math.floorMod(y, 6) == 0 ? STAHL : Blocks.BRICKS).defaultBlockState());
            q.leer(-2, y, -2, 2, y, 2);
            for (int s = -1; s <= 1; s += 2) q.set(s * 2, y, -2, q.saeule(TRAEGER, 1));
            q.set(2, y, 2, q.leiter(3));
        }
        q.box(-3, -tief - 1, -3, 3, -tief - 1, 3, STAHL);
        // Haltestellen: Türöffnungen zu beiden Seiten des Stollens, Tritte aus Gitterrost neben dem Korb
        for (int h : halte) {
            int y = h - q.weltY(0);
            for (int s = -1; s <= 1; s += 2) for (int z = -1; z <= 1; z++) {
                q.set(s * 2, y, z, ROSTB);
                if (h == halte.get(0)) continue;
                q.set(s * 3, y, z, WARN);
                for (int k = 1; k <= 3; k++) q.set(s * 3, y + k, z, Blocks.AIR);
            }
            if (h != halte.get(0)) for (int s = -1; s <= 1; s += 2) q.set(s * 2, y + 4, 0, q.an(LAMPE, s > 0 ? 2 : 0));
        }
        // Rasenhängebank: Halle aus Wellblech, vorne offen
        q.waende(-7, 0, -8, 9, 7, 8, ROST.defaultBlockState());
        q.leer(-6, 0, -7, 8, 7, 7);
        for (int x = -7; x <= 9; x++) for (int z = -8; z <= 8; z++) {
            if (Math.abs(x) <= 3 && Math.abs(z) <= 3) continue;
            q.set(x, -1, z, Blocks.STONE_BRICKS);
            if (w(q, x / 2, 9, z / 3, 21) > 0.12) q.set(x, 8, z, q.stufe(ModMinen.ROSTBLECH_STUFE.get(), false));
        }
        q.leer(9, 0, -3, 9, 4, 3);
        q.leer(-7, 0, -2, -7, 3, 2);
        q.leer(-3, 8, -3, 3, 8, 3);
        for (int z = -3; z <= 3; z++) if (Math.abs(z) > 1) for (int s = -1; s <= 1; s += 2) q.set(s * 3, 0, z, GITTER);
        for (int x = -3; x <= 3; x++) for (int s = -1; s <= 1; s += 2) q.set(x, 0, s * 3, GITTER);
        for (int x = -5; x <= 7; x += 4) for (int s = -1; s <= 1; s += 2) q.set(x, 6, s * 7, q.an(LAMPE, s > 0 ? 3 : 1));
        q.set(-6, 0, 6, Blocks.BARREL);
        q.set(-6, 0, 5, Blocks.BARREL);
        q.set(-6, 2, 0, q.an(ModMinen.STEMPELUHR.get(), 0));
        // Gerüst: vier Beine, vorne eine lange Strebe
        for (int s = -1; s <= 1; s += 2) {
            q.linie(-4, 0, s * 4, -2, 30, s * 2, TRAEGER);
            q.linie(4, 0, s * 4, 2, 30, s * 2, TRAEGER);
            q.linie(22, 0, s * 5, 3, 28, s * 2, TRAEGER);
            q.box(20, -1, s * 5 - 1, 24, 1, s * 5 + 1, Blocks.STONE_BRICKS);
            for (int y = 9; y < 30; y += 7) {
                q.linie(-3, y, s * 3, 3, y, s * 3, TRAEGER);
                q.linie(-3, y, s * 3, 3, Math.min(30, y + 6), s * 3, GITTER);
            }
        }
        for (int y = 9; y < 30; y += 7) for (int s = -1; s <= 1; s += 2) q.linie(s * 3, y, -3, s * 3, y, 3, TRAEGER);
        q.box(-4, 30, -4, 4, 30, 4, ROSTB);
        for (int k = -4; k <= 4; k++) for (int s = -1; s <= 1; s += 2) {
            q.set(k, 31, s * 4, GITTER);
            q.set(s * 4, 31, k, GITTER);
        }
        q.leer(0, 30, -1, 0, 30, 1);
        for (int s = -1; s <= 1; s += 2) for (int k = -2; k <= 2; k += 4) {
            q.set(s * 5, 30, k, q.waag(FLUT, s > 0 ? 0 : 2));
            q.set(k, 30, s * 5, q.waag(FLUT, s > 0 ? 1 : 3));
        }
        q.set(10, 6, 0, q.waag(FLUT, 0));
        // Zwei Seilscheiben
        for (int s = -1; s <= 1; s += 2) q.rad(1, 34, s, 3.6, STAHL.defaultBlockState(), GITTER.defaultBlockState(), 4);
        q.linie(1, 34, -3, 1, 34, 3, TRAEGER);
        for (int s = -1; s <= 1; s += 2) q.linie(1, 31, s * 3, 1, 33, s * 3, TRAEGER);
        q.set(0, 38, 0, q.an(WARNL, 5));
        q.set(1, 38, 0, STAHL);
        q.set(1, 39, 0, q.an(WARNL, 4));
        q.set(0, 38, 0, Blocks.AIR);
        q.seil(0, 33, 0, 0, 4, 0, 0);
        // Seil zur Fördermaschine und das Maschinenhaus dahinter
        q.seil(4, 35, 0, 34, 6, 0);
        q.huelle(33, -1, -6, 46, 7, 6, Blocks.BRICKS.defaultBlockState());
        q.leer(34, 0, -5, 45, 6, 5);
        for (int x = 36; x <= 43; x += 3) for (int s = -1; s <= 1; s += 2) q.box(x, 2, s * 6, x + 1, 4, s * 6, Blocks.GRAY_STAINED_GLASS);
        q.leer(33, 5, 0, 33, 6, 0);
        q.leer(46, 0, -1, 46, 2, 0);
        q.rad(39, 3, -2, 3.2, ROST.defaultBlockState(), TRAEGER.defaultBlockState(), 6);
        q.rad(39, 3, 2, 3.2, ROST.defaultBlockState(), TRAEGER.defaultBlockState(), 6);
        q.box(39, 3, -1, 39, 3, 1, q.saeule(TRAEGER, 2));
        for (int x = 33; x <= 46; x++) for (int z = -6; z <= 6; z++) q.set(x, 8, z, q.stufe(ModMinen.ROSTBLECH_STUFE.get(), false));
        q.set(41, 6, 0, q.an(LAMPE, 5));
    }

    // ------------------------------------------------------------------ Brecherwerk (M13-12)

    static void brecherwerk(Zeichner q) {
        BlockState rost = ROST.defaultBlockState(), ziegel = Blocks.BRICKS.defaultBlockState();
        q.box(-14, -1, -9, 14, -1, 9, Blocks.STONE_BRICKS);
        // Sockel aus Ziegeln, darüber Wellblech mit Fensterband
        q.waende(-13, 0, -8, 13, 4, 8, ziegel);
        q.waende(-13, 5, -8, 13, 16, 8, rost);
        q.leer(-12, 0, -7, 12, 16, 7);
        for (int x = -11; x <= 11; x++) if (Math.floorMod(x, 4) != 0) for (int s = -1; s <= 1; s += 2) {
            for (int y = 9; y <= 11; y++) if (w(q, x, y, s, 31) > 0.3) q.set(x, y, s * 8, Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState());
            else q.set(x, y, s * 8, Blocks.AIR);
        }
        // Satteldach
        for (int k = 0; k <= 9; k++) for (int x = -14; x <= 14; x++) for (int s = -1; s <= 1; s += 2) {
            if (w(q, x / 3, k / 2, s, 32) < 0.13) continue;
            q.set(x, 17 + k / 2, s * (9 - k), q.stufe(ModMinen.ROSTBLECH_STUFE.get(), k % 2 == 1));
            if (Math.abs(x) == 13 && k > 1) for (int y = 17; y < 17 + k / 2; y++) q.set(x, y, s * (9 - k), rost);
        }
        for (int x = -12; x <= 12; x += 6) {
            q.linie(x, 0, -7, x, 16, -7, TRAEGER);
            q.linie(x, 0, 7, x, 16, 7, TRAEGER);
            q.linie(x, 16, -7, x, 16, 7, TRAEGER);
            q.set(x, 15, 0, q.an(LAMPE, 5));
        }
        // Zwei Trichter, darunter die Brecher
        for (int s = -1; s <= 1; s += 2) {
            int cx = s * 6;
            for (int k = 0; k <= 4; k++) q.waende(cx - 1 - k, 7 + k, -1 - k, cx + 1 + k, 7 + k, 1 + k, (k == 4 ? WARN : STAHL).defaultBlockState());
            q.box(cx - 1, 1, -1, cx + 1, 6, 1, STAHL);
            for (int[] e : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) q.linie(cx + e[0], 0, e[1], cx + e[0], 8, e[1], TRAEGER);
            q.set(cx, 1, 2, q.waag(ModMinen.BRECHER.get(), 1));
            for (int x = cx - 1; x <= cx + 1; x++) q.set(x, 8, 0, Blocks.COBBLED_DEEPSLATE);
            q.box(cx, 0, 2, cx, 0, 2, STAHL);
        }
        for (int x = -8; x <= 8; x += 8) for (int s = -1; s <= 1; s += 2) q.set(x, 14, s * 9, q.waag(FLUT, s > 0 ? 1 : 3));
        q.set(-14, 9, 0, q.waag(FLUT, 2));
        // Umlaufende Bühne und Treppe
        for (int x = -12; x <= 12; x++) for (int s = -1; s <= 1; s += 2) {
            for (int z = 5; z <= 6; z++) q.set(x, 6, s * z, ROSTB);
            q.set(x, 7, s * 4, x % 5 == 0 ? TRAEGER : GITTER);
        }
        for (int i = 0; i <= 6; i++) {
            q.set(-4 + i, i, 6, q.treppe(ModMinen.ROSTBLECH_TREPPE.get(), 0));
            for (int k = 1; k <= 3; k++) q.set(-4 + i, i + k, 6, Blocks.AIR);
        }
        for (int x = -4; x <= 1; x++) q.set(x, 6, 5, w(q, x, 6, 5, 33) < 0.3 ? GITTER : ROSTB);
        // Tore und schräges Band in die Halle
        q.leer(13, 0, -3, 13, 5, 3);
        q.leer(-13, 0, -2, -13, 4, 2);
        for (int x = 14; x <= 36; x++) {
            int y = 14 - (x - 14) * 14 / 22;
            q.set(x, y, 5, q.waag(BAND, 2));
            q.set(x, y, 4, q.saeule(TRAEGER, 0));
            q.set(x, y, 6, q.saeule(TRAEGER, 0));
            q.set(x, y + 1, 4, GITTER);
            q.set(x, y + 1, 6, GITTER);
            if (x % 7 == 0) for (int yy = y - 1; yy >= -1; yy--) for (int z = 4; z <= 6; z += 2) q.set(x, yy, z, TRAEGER);
        }
        q.leer(13, 14, 4, 13, 16, 6);
        for (int x = 6; x <= 13; x++) q.set(x, 14, 5, q.waag(BAND, 2));
        // Silos daneben
        for (int s = 0; s < 2; s++) {
            int cz = -15, cx = -7 + s * 11;
            for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                double d = Math.hypot(x, z);
                if (d > 4.4) continue;
                for (int y = 5; y <= 18; y++) if (d > 3.3 || y == 5) q.set(cx + x, y, cz + z, y % 6 == 0 ? STAHL.defaultBlockState() : rost);
                q.set(cx + x, 19, cz + z, q.stufe(ModMinen.STAHLBLECH_STUFE.get(), false));
            }
            for (int[] e : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) q.linie(cx + e[0], -1, cz + e[1], cx + e[0], 5, cz + e[1], TRAEGER);
        }
        q.set(12, 0, 6, Blocks.CHEST.defaultBlockState());
        q.set(-12, 0, -6, Blocks.BARREL);
        q.set(-12, 1, -6, Blocks.BARREL);
        q.set(-11, 0, -6, Blocks.BARREL);
        q.set(14, 7, 0, q.waag(FLUT, 0));
        q.set(-12, 2, 5, q.an(ModMinen.STEMPELUHR.get(), 0));
        q.set(-12, 2, 4, q.an(ModMinen.DIENSTPLAN.get(), 0));
    }

    // ------------------------------------------------------------------ Kraftwerk (M13-16)

    static void kraftwerk(Zeichner q) {
        BlockState ziegel = Blocks.BRICKS.defaultBlockState(), stein = Blocks.STONE_BRICKS.defaultBlockState();
        q.box(-12, -1, -9, 12, -1, 9, stein);
        q.waende(-11, 0, -8, 11, 10, 8, ziegel);
        q.leer(-10, 0, -7, 10, 10, 7);
        for (int x = -11; x <= 11; x++) for (int s = -1; s <= 1; s += 2) {
            q.set(x, 0, s * 8, stein);
            q.set(x, 10, s * 8, stein);
            if (Math.floorMod(x, 4) == 0) q.box(x, 0, s * 9, x, 9, s * 9, stein);
        }
        // Hohe Bogenfenster
        for (int x = -9; x <= 9; x += 4) for (int s = -1; s <= 1; s += 2) for (int y = 3; y <= 7; y++) for (int k = 0; k <= 1; k++) {
            q.set(x + k, y, s * 8, w(q, x + k, y, s, 41) < 0.3 ? Blocks.AIR : Blocks.GRAY_STAINED_GLASS);
        }
        // Dach mit Oberlicht
        for (int k = 0; k <= 9; k++) for (int x = -12; x <= 12; x++) for (int s = -1; s <= 1; s += 2) {
            if (k >= 7 && Math.abs(x) < 9) continue;
            if (w(q, x / 3, k / 2, s, 42) < 0.08) continue;
            q.set(x, 11 + k / 2, s * (9 - k), q.stufe(ModMinen.STAHLBLECH_STUFE.get(), k % 2 == 1));
            if (Math.abs(x) == 11 && k > 1) for (int y = 11; y < 11 + k / 2; y++) q.set(x, y, s * (9 - k), ziegel);
        }
        for (int x = -8; x <= 8; x++) for (int s = -2; s <= 2; s++) if (w(q, x, 0, s, 43) > 0.35) q.set(x, 15, s, Blocks.GRAY_STAINED_GLASS);
        // Zwei Schornsteine
        for (int s = -1; s <= 1; s += 2) {
            int cx = -8, cz = s * 13, hoch = s > 0 ? 34 : 25;
            for (int y = -1; y <= hoch; y++) {
                double r = 2.9 - y * 0.03;
                for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) {
                    double d = Math.hypot(x, z);
                    if (d <= r && d > r - 1.3) q.set(cx + x, y, cz + z, y % 9 == 8 ? Blocks.WHITE_TERRACOTTA : y > hoch - 3 && w(q, cx + x, y, cz + z, 44) < 0.4 ? Blocks.AIR : Blocks.BRICKS);
                }
            }
            q.set(cx, hoch - 1, cz + 3 * s, q.an(WARNL, s > 0 ? 1 : 3));
            q.box(cx, 3, s * 9, cx, 5, s * 10, stein);
        }
        for (int x = -4; x <= 8; x += 6) for (int s = -1; s <= 1; s += 2) q.set(x + 1, 9, s * 9, q.waag(FLUT, s > 0 ? 1 : 3));
        q.set(12, 8, 0, q.waag(FLUT, 0));
        // Kessel und Turbine
        for (int x = -9; x <= -4; x++) for (int y = 0; y <= 5; y++) for (int z = -5; z <= 5; z++) {
            double d = Math.hypot(y - 2.5, Math.abs(z) - 3);
            if (d < 2.6) q.set(x, y, z, x == -4 && d < 1.2 ? Blocks.BLAST_FURNACE : d > 1.5 ? ROST : STAHL);
        }
        q.linie(-6, 6, 3, -6, 9, 3, TRAEGER);
        q.linie(-6, 6, -3, -6, 9, -3, TRAEGER);
        // Der Generator in der Mitte, auf einem Podest
        q.box(1, 0, -3, 8, 0, 3, stein);
        q.box(1, 0, -3, 8, 0, -3, WARN);
        q.box(1, 0, 3, 8, 0, 3, WARN);
        for (int x = 4; x <= 7; x++) for (int y = 1; y <= 4; y++) for (int z = -2; z <= 2; z++) if (Math.hypot(y - 2.2, z) < 2.4) q.set(x, y, z, (x & 1) == 0 ? STAHL : ROST);
        q.set(3, 2, 0, STAHL);
        q.set(3, 1, 0, STAHL);
        q.set(3, 3, 0, STAHL);
        q.set(2, 2, 0, q.waag(ModMinen.GRUBENGENERATOR.get(), 2));
        q.set(2, 1, 0, STAHL);
        q.set(2, 1, 1, q.treppe(ModMinen.STAHLBLECH_TREPPE.get(), 0));
        q.set(2, 1, -1, q.treppe(ModMinen.STAHLBLECH_TREPPE.get(), 0));
        q.set(8, 5, 0, q.saeule(TRAEGER, 1));
        // Schaltschränke mit Warnplakat, Tür, Lampen
        for (int z = -6; z <= 6; z += 2) if (z != 0) q.box(10, 0, z, 10, 2, z, STAHL);
        q.set(9, 1, 2, q.an(ModMinen.WARNPLAKAT.get(), 2));
        q.set(9, 1, -4, q.an(ModMinen.ZETTEL.get(), 2));
        q.leer(-1, 0, 8, 1, 3, 8);
        q.box(-1, -1, 9, 1, -1, 11, stein);
        q.box(-2, 0, 9, -2, 4, 9, stein);
        q.box(2, 0, 9, 2, 4, 9, stein);
        for (int x = -8; x <= 8; x += 8) for (int s = -1; s <= 1; s += 2) q.set(x, 9, s * 7, q.an(LAMPE, s > 0 ? 3 : 1));
        q.set(0, 6, 9, q.waag(FLUT, 1));
        q.set(9, 0, 6, Blocks.CHEST.defaultBlockState());
        // Umspannplatz: Maste mit Leitungen
        for (int i = 0; i < 3; i++) strommast(q, 16 + i * 5, 0, 0, 7, i < 2 ? 5 : 0);
    }

    /** Holzmast; {@code weiter}: Abstand zum nächsten Mast, zu dem drei Leitungen laufen (0: keiner). */
    static void strommast(Zeichner q, int x, int y, int z, int hoch, int weiter) {
        for (int k = 0; k <= hoch; k++) q.set(x, y + k, z, k == 0 ? Blocks.STONE_BRICKS.defaultBlockState() : q.saeule(Blocks.STRIPPED_SPRUCE_LOG, 1));
        for (int s = -2; s <= 2; s++) q.set(x, y + hoch - 1, z + s, q.saeule(Blocks.STRIPPED_SPRUCE_LOG, 2));
        for (int s = -2; s <= 2; s += 2) q.set(x, y + hoch, z + s, s == 0 ? q.an(LAMPE, 4) : Blocks.LIGHTNING_ROD.defaultBlockState());
        for (int s = -2; s <= 2; s += 4) {
            q.set(x, y + hoch, z + s, ModMinen.SEILROLLE.get());
            if (weiter > 0) q.seil(x, y + hoch, z + s, x + weiter, y + hoch, z + s, 0.3f + weiter * 0.05f);
        }
    }

    // ------------------------------------------------------------------ Siedlung (M13-13)

    /** Baracke: 13 × 7, Wellblech auf Holz, innen Betten, Tisch, Spinde. */
    static void baracke(Zeichner q, int art) {
        boolean kantine = art == 1, buero = art == 2;
        int lx = kantine ? 9 : 6, lz = kantine ? 5 : 3;
        Block wand = buero ? Blocks.BRICKS : art == 3 ? Blocks.WHITE_TERRACOTTA : Blocks.SPRUCE_PLANKS;
        q.box(-lx, -2, -lz, lx, -1, lz, Blocks.STONE_BRICKS);
        q.waende(-lx, 0, -lz, lx, 3, lz, wand.defaultBlockState());
        q.leer(-lx + 1, 0, -lz + 1, lx - 1, 6, lz - 1);
        for (int x = -lx; x <= lx; x++) for (int z = -lz; z <= lz; z++) if (Math.abs(x) < lx && Math.abs(z) < lz) q.set(x, -1, z, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{-lx, lx}) for (int z : new int[]{-lz, lz}) q.box(x, 0, z, x, 3, z, q.saeule(Blocks.SPRUCE_LOG, 1));
        // Dach: Wellblech, mit Löchern
        for (int k = 0; k <= lz + 1; k++) for (int x = -lx - 1; x <= lx + 1; x++) for (int s = -1; s <= 1; s += 2) {
            if (w(q, x / 2, k, s, 51) < 0.10) continue;
            q.set(x, 4 + k / 2, s * (lz + 1 - k), q.stufe((w(q, x / 3, 7, s, 52) < 0.3 ? ModMinen.STAHLBLECH_STUFE : ModMinen.ROSTBLECH_STUFE).get(), k % 2 == 1));
        }
        for (int s = -1; s <= 1; s += 2) for (int k = 1; k <= lz; k++) for (int z = -(lz - k); z <= lz - k; z++) if (4 + (k + 1) / 2 - 1 >= 4 && k % 2 == 1) q.set(s * lx, 4 + k / 2, z, wand);
        // Fenster, teils zerbrochen, teils vernagelt
        for (int x = -lx + 2; x <= lx - 2; x += 3) for (int s = -1; s <= 1; s += 2) {
            double u = w(q, x, 1, s, 53);
            q.set(x, 1, s * lz, u < 0.25 ? Blocks.AIR : u < 0.45 ? Blocks.SPRUCE_TRAPDOOR : Blocks.GLASS_PANE);
        }
        q.leer(0, 0, lz, 0, 1, lz);
        q.set(0, 0, lz + 1, Blocks.AIR);
        q.set(0, -1, lz + 1, Blocks.STONE_BRICKS);
        q.set(1, 2, lz + 1, q.an(LAMPE, 1));
        q.set(0, 3, 0, q.an(LAMPE, 5));
        q.set(0, 4, 0, q.saeule(Blocks.SPRUCE_LOG, 0));
        for (int x = -lx + 1; x < lx; x++) q.set(x, 4, 0, q.saeule(Blocks.SPRUCE_LOG, 0));
        q.set(-lx + 1, 1, 0, q.an(ModMinen.STEMPELUHR.get(), 0));
        if (kantine) {
            // Die Teller stehen noch da
            for (int x = -6; x <= 4; x += 5) for (int s = -1; s <= 1; s += 2) {
                q.box(x, 0, s * 2, x + 2, 0, s * 2, Blocks.SPRUCE_FENCE);
                for (int k = 0; k <= 2; k++) {
                    q.set(x + k, 1, s * 2, k == 1 ? Blocks.FLOWER_POT.defaultBlockState() : Blocks.SPRUCE_PRESSURE_PLATE.defaultBlockState());
                    q.set(x + k, 0, s * 3, q.treppe(Blocks.SPRUCE_STAIRS, s > 0 ? 1 : 3));
                    if (w(q, x + k, 3, s, 54) > 0.3) q.set(x + k, 0, s, q.treppe(Blocks.SPRUCE_STAIRS, s > 0 ? 3 : 1));
                }
            }
            q.box(7, 0, -3, 7, 0, 2, Blocks.SMOOTH_STONE);
            q.set(8, 0, -2, Blocks.SMOKER);
            q.set(8, 0, -1, Blocks.CAULDRON);
            q.set(8, 0, 0, Blocks.BARREL);
            q.set(8, 0, 1, Blocks.BARREL);
        } else if (buero) {
            q.set(-4, 0, -1, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.HAS_BOOK, true));
            q.box(-3, 0, -2, -1, 0, -2, Blocks.SPRUCE_SLAB);
            q.set(-2, 0, -1, q.treppe(Blocks.SPRUCE_STAIRS, 1));
            q.box(3, 0, -2, 5, 2, -2, Blocks.BOOKSHELF);
            q.set(5, 0, 1, Blocks.CHEST.defaultBlockState());
            q.set(2, 1, -2, q.an(ModMinen.DIENSTPLAN.get(), 1));
            q.set(1, 1, -2, q.an(ModMinen.DIENSTPLAN.get(), 1));
            q.set(0, 1, -2, q.an(ModMinen.WARNPLAKAT.get(), 1));
        } else {
            for (int x = -4; x <= 4; x += 2) {
                if (x == 0) continue;
                q.set(x, 0, -2, Blocks.GRAY_WOOL);
                q.set(x, 0, -1, Blocks.GRAY_CARPET);
                if (Math.abs(x) == 4) q.set(x, 0, 2, Blocks.BARREL);
            }
            q.set(2, 0, 2, Blocks.CRAFTING_TABLE);
            q.set(-2, 1, 2, q.an(ModMinen.ZETTEL.get(), 3));
        }
        // Ofenrohr
        q.box(lx - 2, 5, -1, lx - 2, 8, -1, Blocks.POLISHED_BASALT);
    }

    static void wasserturm(Zeichner q) {
        for (int[] e : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            q.linie(e[0], -1, e[1], e[0] * 2 / 3, 12, e[1] * 2 / 3, TRAEGER);
        }
        for (int y = 4; y <= 10; y += 4) q.waende(-3, y, -3, 3, y, 3, GITTER.defaultBlockState());
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            double d = Math.hypot(x, z);
            if (d > 4.4) continue;
            for (int y = 13; y <= 19; y++) if (d > 3.4 || y == 13) q.set(x, y, z, y == 16 ? WARN : ROST);
            q.set(x, 20, z, d < 2.5 ? ROST.defaultBlockState() : q.stufe(ModMinen.ROSTBLECH_STUFE.get(), false));
        }
        q.set(0, 21, 0, q.an(WARNL, 4));
        for (int y = 0; y <= 12; y++) q.set(0, y, 0, Blocks.POLISHED_BASALT);
    }

    /** Kleine Kapelle der heiligen Barbara am Rand der Siedlung. */
    static void kapelle(Zeichner q) {
        q.box(-5, -2, -3, 6, -1, 3, Blocks.STONE_BRICKS);
        q.waende(-4, 0, -3, 5, 4, 3, Blocks.WHITE_TERRACOTTA.defaultBlockState());
        q.leer(-3, 0, -2, 4, 7, 2);
        for (int k = 0; k <= 4; k++) for (int x = -5; x <= 6; x++) for (int s = -1; s <= 1; s += 2) {
            q.set(x, 4 + k, s * (4 - k), q.treppe(Blocks.DEEPSLATE_TILE_STAIRS, s > 0 ? 3 : 1));
            if ((x == -4 || x == 5) && k > 0) q.box(x, 4, s * (4 - k), x, 3 + k, s * (4 - k), Blocks.WHITE_TERRACOTTA);
        }
        q.box(5, 4, -1, 7, 11, 1, Blocks.WHITE_TERRACOTTA);
        q.leer(6, 8, -1, 6, 10, 1);
        q.set(6, 10, 0, Blocks.BELL.defaultBlockState());
        q.leer(6, 10, 0, 6, 10, 0);
        q.set(6, 9, 0, q.kette(1));
        q.box(5, 12, -1, 7, 12, 1, Blocks.DEEPSLATE_TILES);
        q.set(6, 13, 0, Blocks.DEEPSLATE_TILES);
        q.leer(5, 0, 0, 7, 1, 0);
        q.box(5, 0, -1, 7, 3, -1, Blocks.WHITE_TERRACOTTA);
        q.box(5, 0, 1, 7, 3, 1, Blocks.WHITE_TERRACOTTA);
        for (int x = -2; x <= 2; x += 2) for (int s = -1; s <= 1; s += 2) q.set(x, 0, s, q.treppe(Blocks.DARK_OAK_STAIRS, 2));
        q.set(-3, 0, 0, Blocks.POLISHED_DEEPSLATE);
        for (int s = -1; s <= 1; s++) q.set(-3, s == 0 ? 1 : 0, s, Blocks.CANDLE);
        for (int s = -1; s <= 1; s += 2) q.set(0, 2, s * 3, Blocks.ORANGE_STAINED_GLASS);
        // Grabkreuze daneben
        for (int i = 0; i < 9; i++) {
            int x = -9 - (i % 3) * 3, z = -4 + (i / 3) * 4;
            q.set(x, 0, z, Blocks.DARK_OAK_FENCE);
            q.set(x, 1, z, Blocks.DARK_OAK_FENCE);
            q.set(x, 1, z - 1, Blocks.DARK_OAK_FENCE);
            q.set(x, 1, z + 1, Blocks.DARK_OAK_FENCE);
            q.set(x, 2, z, Blocks.DARK_OAK_FENCE);
            q.set(x + 1, -1, z, Blocks.PODZOL);
        }
    }

    // ------------------------------------------------------------------ Fahrzeuge

    /** Riesiger Muldenkipper, 16 Blöcke lang. */
    static void kipper(Zeichner q, boolean voll) {
        for (int x : new int[]{-5, 5}) for (int s = -1; s <= 1; s += 2) {
            for (int dx = -2; dx <= 2; dx++) for (int y = 0; y <= 4; y++) {
                double d = Math.hypot(dx, y - 2);
                if (d <= 2.3) for (int k = 4; k <= 5; k++) q.set(x + dx, y, s * k, d < 1.1 ? GELB : Blocks.BLACK_CONCRETE);
            }
        }
        q.box(-7, 2, -3, 7, 4, 3, STAHL);
        q.box(5, 4, -5, 8, 5, 5, GELB);
        q.box(8, 2, -4, 8, 4, 4, GELB);
        for (int z = -3; z <= 3; z += 2) q.set(9, 3, z, z == -3 || z == 3 ? q.waag(FLUT, 0) : GITTER.defaultBlockState());
        q.huelle(5, 6, 0, 8, 9, 4, GELB.defaultBlockState());
        q.leer(6, 6, 1, 7, 8, 3);
        q.box(8, 7, 1, 8, 8, 3, Blocks.GRAY_STAINED_GLASS);
        q.set(6, 6, 2, q.treppe(Blocks.SPRUCE_STAIRS, 2));
        for (int z = -5; z <= 5; z++) q.set(8, 6, z, z < 0 || z > 4 ? GITTER.defaultBlockState() : q.hole(8, 6, z));
        // Mulde
        for (int x = -9; x <= 4; x++) {
            int b = 5 + Math.max(0, (-x - 3)) / 3;
            q.box(x, b, -5, x, b, 5, ROST);
            for (int s = -1; s <= 1; s += 2) q.box(x, b + 1, s * 6, x, 9, s * 6, (x & 3) == 0 ? STAHL : GELB);
            if (voll) for (int z = -5; z <= 5; z++) {
                int h = 9 - Math.abs(z) / 2 - (x < -6 ? 1 : 0) + (w(q, x, 0, z, 61) < 0.3 ? 1 : 0);
                for (int y = b + 1; y <= h; y++) q.set(x, y, z, w(q, x, y, z, 62) < 0.12 ? ModMinen.TIEFENERZ.get() : Blocks.GRAVEL);
            }
        }
        q.box(4, 6, -6, 4, 11, 6, GELB);
        q.box(5, 11, -6, 8, 11, 6, GELB);
        for (int i = 0; i <= 4; i++) q.set(7, i + 1, -6, q.leiter(3));
    }

    /** Entgleister Zug: Lok und Wagen neben dem Gleis, der letzte Wagen liegt auf der Seite. */
    static void zug(Zeichner q, int wagen) {
        // Lok
        q.box(0, 0, -1, 6, 0, 1, Blocks.POLISHED_BLACKSTONE);
        q.box(0, 1, -1, 6, 2, 1, GELB);
        q.box(0, 3, -1, 2, 4, 1, GELB);
        q.set(1, 3, -1, Blocks.GRAY_STAINED_GLASS);
        q.set(1, 3, 1, Blocks.GRAY_STAINED_GLASS);
        q.set(1, 3, 0, Blocks.AIR);
        q.set(7, 2, 0, q.waag(FLUT, 0));
        q.set(7, 1, 0, WARN);
        q.set(4, 3, 0, Blocks.POLISHED_BASALT);
        for (int n = 1; n <= wagen; n++) {
            int x = -n * 6, z = n == wagen ? 2 : (n & 1), dy = 0;
            q.box(x, dy, z - 1, x + 4, dy, z + 1, Blocks.POLISHED_BLACKSTONE);
            if (n == wagen) {
                q.waende(x, 1, z, x + 4, 3, z + 2, ROST.defaultBlockState());
                for (int k = 0; k < 10; k++) q.dazu(x + k % 6, 0, z + 3 + k % 3, k % 3 == 0 ? ModMinen.TIEFENERZ.get() : Blocks.GRAVEL);
            } else {
                q.waende(x, 1, z - 1, x + 4, 2, z + 1, ROST.defaultBlockState());
                q.box(x + 1, 1, z, x + 3, 2, z, n % 2 == 0 ? Blocks.COAL_BLOCK : Blocks.GRAVEL);
                q.set(x + 5, 0, z, q.kette(0));
            }
        }
    }

    static void flutmast(Zeichner q, int hoch) {
        q.box(-1, -2, -1, 1, -1, 1, Blocks.STONE_BRICKS);
        for (int y = 0; y <= hoch; y++) q.set(0, y, 0, TRAEGER);
        q.box(0, hoch + 1, -2, 0, hoch + 1, 2, STAHL);
        for (int z = -2; z <= 2; z += 2) q.set(1, hoch + 1, z, q.waag(FLUT, 0));
        q.set(0, hoch + 2, 0, q.an(WARNL, 4));
    }

    // ------------------------------------------------------------------ Riesenbohrer (M13-15)

    /** Tunnelbohrer: 34 Blöcke lang, der Bohrkopf (vorne) steckt im Fels. Die Achse liegt auf y = 0. */
    static void bohrer(Zeichner q) {
        double r = 6.4;
        for (int x = -30; x <= 6; x++) {
            for (int y = -7; y <= 7; y++) for (int z = -7; z <= 7; z++) {
                double d = Math.hypot(y, z);
                if (x > 1) {
                    // Bohrkopf: gewölbt, mit Meißeln in Spiralen
                    double rk = r + 0.6 - (x - 1) * (x - 1) * 0.16;
                    if (d > rk) continue;
                    double winkel = Math.atan2(y, z) + d * 0.35;
                    boolean arm = Math.floorMod((int) Math.floor(winkel * 6 / (2 * Math.PI) * 2), 2) == 0;
                    q.set(x, y, z, arm ? (w(q, x, y, z, 71) < 0.35 ? Blocks.IRON_BLOCK : STAHL) : ROST);
                } else if (x > -12) {
                    if (d <= r && d > r - 1.2) q.set(x, y, z, x == 1 ? WARN : Math.floorMod(x, 5) == 0 ? STAHL : GELB);
                    else if (d <= r - 1.2) q.set(x, y, z, y == -4 ? ROSTB : Blocks.AIR);
                } else {
                    // Nachläufer: Gerüst mit Schläuchen und Band
                    boolean rahmen = Math.floorMod(x, 6) == 0 && (Math.abs(y) == 4 && Math.abs(z) <= 4 || Math.abs(z) == 4 && Math.abs(y) <= 4);
                    if (rahmen) q.set(x, y, z, TRAEGER);
                    else if (y == -4 && Math.abs(z) <= 4) q.set(x, y, z, z == 0 ? q.waag(BAND, 2) : ROSTB.defaultBlockState());
                    else if (y == 3 && z == 3) q.set(x, y, z, q.saeule(Blocks.POLISHED_BASALT, 0));
                    else if (Math.abs(y) < 4 && Math.abs(z) < 4) q.set(x, y, z, Blocks.AIR);
                }
            }
        }
        // Steuerstand
        q.box(-8, -3, 2, -5, -1, 4, STAHL);
        q.set(-8, -2, 1, q.an(ModMinen.WARNPLAKAT.get(), 3));
        q.set(-6, -2, 1, q.an(ModMinen.ZETTEL.get(), 3));
        for (int x = -28; x <= 0; x += 7) q.set(x, 3, 0, q.an(LAMPE, 5));
        // Aufgerissener Mantel: hier kam etwas heraus
        for (int x = -4; x <= 0; x++) for (int y = -3; y <= 3; y++) if (Math.hypot((x + 2) * 1.2, y * 0.8) < 2.6) for (int z = -7; z <= -5; z++) q.set(x, y, z, Blocks.AIR);
        q.set(-1, -3, -4, Blocks.BONE_BLOCK);
    }

    // ------------------------------------------------------------------ Gerippe im Schlund

    /** Das Gerippe von etwas sehr Großem in der größten Halle: Wirbelsäule, Rippenbögen, Schädel ohne Augen. */
    static void gerippe(Zeichner q) {
        BlockState laengs = q.saeule(Blocks.BONE_BLOCK, 0), hoch = q.saeule(Blocks.BONE_BLOCK, 1), quer = q.saeule(Blocks.BONE_BLOCK, 2);
        for (int x = -34; x <= 20; x++) {
            int y = 17 - Math.abs(x + 4) * Math.abs(x + 4) / 70;
            q.set(x, y, 0, laengs);
            q.set(x, y - 1, 0, laengs);
            if (Math.floorMod(x, 3) == 0) {
                q.set(x, y + 1, 0, hoch);
                q.set(x, y + 2, 0, hoch);
                q.set(x, y, 1, quer);
                q.set(x, y, -1, quer);
            }
            // Rippen, zum Schwanz hin kürzer
            if (Math.floorMod(x, 5) == 0 && x > -26 && x < 16) {
                double weit = 11 - Math.abs(x + 2) * 0.22;
                for (int s = -1; s <= 1; s += 2) {
                    boolean gebrochen = w(q, x, 1, s, 91) < 0.25;
                    for (double t = 0; t < (gebrochen ? 0.55 : 1); t += 0.03) {
                        double a = t * Math.PI * 0.86;
                        int ry = (int) Math.round(y - (1 - Math.cos(a)) * (y + 1) / 1.9), rz = (int) Math.round(Math.sin(a) * weit);
                        q.set(x, ry, s * rz, t < 0.3 ? quer : hoch);
                    }
                }
            }
        }
        // Schädel: lang, flach, vorne die Kiefer, keine Augenhöhlen
        for (int x = 21; x <= 36; x++) {
            double t = (x - 21) / 15.0, br = 4.6 - 2.6 * t, h = 4.4 - 2.4 * t;
            int my = 11 - (int) (t * 5);
            for (int z = -5; z <= 5; z++) for (int y = -5; y <= 5; y++) {
                double d = Math.hypot(z / br, y / h);
                if (d < 1.05 && d > 0.62) q.set(x, my + y, z, laengs);
            }
            if (x > 26) {
                int ky = my - 5 - (x - 26) / 4;
                for (int s = -1; s <= 1; s += 2) {
                    q.set(x, ky, s * (int) Math.round(br), laengs);
                    if (x % 2 == 0) {
                        q.set(x, ky + 1, s * (int) Math.round(br), Blocks.CALCITE);
                        q.set(x, my - (int) Math.round(h) - 1, s * (int) Math.round(br), Blocks.CALCITE);
                    }
                }
            }
        }
    }
}
