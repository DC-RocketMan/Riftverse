package dev.riftverse.universe.lumora;

import dev.riftverse.registry.ModLumora;
import dev.riftverse.universe.UniverseProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;

import static dev.riftverse.universe.lumora.LumoraBau.drin;
import static dev.riftverse.universe.lumora.LumoraBau.frei;
import static dev.riftverse.universe.lumora.LumoraBau.setzen;
import static dev.riftverse.universe.lumora.LumoraBau.zustand;

/**
 * Pflanzen, Bäume und Wunderorte von Lumora (Meilenstein 12a).
 * <ul>
 *     <li>Bäume und Riesenpilze stehen in einem festen Raster je Region (P01 bis P08, P23, P24). Jeder Chunk baut alle
 *     Bäume, die in ihn hineinragen, und setzt nur seine eigenen Blöcke.</li>
 *     <li>Bodenpflanzen: ein Grundmix überall (etwa 35 %) und ein Regionsmix (etwa 65 %, M12-13). Jede Sorte hat ihr
 *     eigenes Klumpenfeld, dazu gibt es Lichtungen und Dickicht; im Saum zwischen zwei Regionen mischen sie sich.</li>
 *     <li>Am Wasser: Seerosen, Schilf, Tang. An Stämmen: Orchideen und Würgranken. Unter Laub: Lianen und Ranken.</li>
 *     <li>Die acht Wunderorte (M12-14).</li>
 * </ul>
 */
final class LumoraPflanzen {
    private LumoraPflanzen() {
    }

    /** Größte Ausdehnung eines Baums vom Stamm aus (für die Suche nach Bäumen, die in den Chunk ragen). */
    private static final int RAND = 18;

    private enum Baum { LUMENBAUM, SCHIRMRIESE, WURZELTURM, TRAENENWEIDE, SPIRALPALME, HOEHENBIRKE, RIESENFARN, SCHIRMLING, SPORENTURM }

    static void pflanzen(ChunkAccess c, UniverseProfile p, LumoraGelaende g, int[][] tops, BlockPos.MutableBlockPos pos, RandomSource r) {
        ChunkPos cp = c.getPos();
        int x0 = cp.getMinBlockX(), z0 = cp.getMinBlockZ();
        baeume(c, g, pos);
        wunder(c, g, pos);
        boden(c, g, pos, r, x0, z0);
        berggarten(c, g, tops, pos, r, x0, z0);
    }

    // ================================================================== Bäume

    /** Rasterweite und Anteil besetzter Zellen je Region. */
    private static int zelle(LumoraGelaende.Region reg) {
        return switch (reg) {
            case KRONENWALD -> 11;
            case FARNSCHLUCHTEN -> 10;
            case SPORENTAL -> 13;
            case BLUETENLICHTUNGEN -> 24;
            case LEUCHTSUMPF -> 12;
            case WURZELKATHEDRALE -> 17;
            case GISCHTGAERTEN -> 10;
            case BERGGARTEN -> 9;
        };
    }

    private static Baum baumart(LumoraGelaende.Region reg, double w) {
        return switch (reg) {
            case KRONENWALD -> w < 0.45 ? Baum.LUMENBAUM : w < 0.8 ? Baum.SCHIRMRIESE : Baum.RIESENFARN;
            case FARNSCHLUCHTEN -> w < 0.85 ? Baum.RIESENFARN : Baum.LUMENBAUM;
            case SPORENTAL -> w < 0.55 ? Baum.SCHIRMLING : Baum.SPORENTURM;
            case BLUETENLICHTUNGEN -> w < 0.6 ? Baum.SCHIRMRIESE : Baum.LUMENBAUM;
            case LEUCHTSUMPF -> Baum.TRAENENWEIDE;
            case WURZELKATHEDRALE -> w < 0.7 ? Baum.WURZELTURM : Baum.LUMENBAUM;
            case GISCHTGAERTEN -> w < 0.8 ? Baum.SPIRALPALME : Baum.RIESENFARN;
            case BERGGARTEN -> Baum.HOEHENBIRKE;
        };
    }

    private static double anteil(LumoraGelaende.Region reg) {
        return switch (reg) {
            case KRONENWALD -> 0.72;
            case FARNSCHLUCHTEN -> 0.45;
            case SPORENTAL -> 0.5;
            case BLUETENLICHTUNGEN -> 0.3;
            case LEUCHTSUMPF -> 0.4;
            case WURZELKATHEDRALE -> 0.7;
            case GISCHTGAERTEN -> 0.45;
            case BERGGARTEN -> 0.32;
        };
    }

    private static void baeume(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        // Raster mit der kleinsten Zellweite durchsuchen; jede Zelle fragt die Region an ihrem Baumplatz
        for (int raster : new int[]{9, 10, 11, 12, 13, 17, 24}) {
            int gx0 = Math.floorDiv(cp.getMinBlockX() - RAND, raster), gx1 = Math.floorDiv(cp.getMaxBlockX() + RAND, raster);
            int gz0 = Math.floorDiv(cp.getMinBlockZ() - RAND, raster), gz1 = Math.floorDiv(cp.getMaxBlockZ() + RAND, raster);
            for (int gx = gx0; gx <= gx1; gx++) {
                for (int gz = gz0; gz <= gz1; gz++) {
                    long h = LumoraGelaende.hash(gx, gz, 0x4241554DL + raster);
                    int x = gx * raster + 1 + (int) (LumoraGelaende.einheit(h, 0) * (raster - 2));
                    int z = gz * raster + 1 + (int) (LumoraGelaende.einheit(h, 16) * (raster - 2));
                    double oben = g.bergOben(x, z);
                    boolean berg = !Double.isNaN(oben);
                    LumoraGelaende.Region reg = berg ? LumoraGelaende.Region.BERGGARTEN : g.region(x, 70, z);
                    if (zelle(reg) != raster) continue;
                    if (LumoraGelaende.einheit(h, 32) > anteil(reg) * Math.min(1.2, g.bewuchs(x, z))) continue;
                    Baum art = baumart(reg, LumoraGelaende.einheit(h, 48));
                    int y;
                    if (berg) {
                        y = (int) Math.floor(oben);
                    } else {
                        double boden = g.bodenHoehe(x, z);
                        if (boden < LumoraGelaende.WASSER + 0.6 && art != Baum.TRAENENWEIDE) continue;
                        if (boden < LumoraGelaende.WASSER - 1.5) continue;
                        if (Math.hypot(x - g.ankunftX(), z - g.ankunftZ()) < 30) continue;
                        if (art != Baum.SPIRALPALME && g.gischtNahe(x, z) < 16) continue;
                        if (g.gischtNahe(x, z) < 11) continue;
                        if (nahWunder(g, x, z)) continue;
                        y = (int) Math.floor(Math.max(boden, LumoraGelaende.WASSER));
                    }
                    RandomSource r = RandomSource.create(h);
                    bauen(c, pos, art, x, y, z, r, 1.0);
                }
            }
        }
    }

    private static boolean nahWunder(LumoraGelaende g, int x, int z) {
        for (LumoraGelaende.Wunderort w : g.wunder()) {
            double r = switch (w.id()) {
                case "mutterbaum" -> 40;
                case "hexenring", "spiegelteich", "schwebsamen", "kathedralenwurzel" -> 30;
                default -> 0;
            };
            if (r > 0 && Math.hypot(x - w.x(), z - w.z()) < r) return true;
        }
        return false;
    }

    private static void bauen(ChunkAccess c, BlockPos.MutableBlockPos pos, Baum art, int x, int y, int z, RandomSource r, double gross) {
        switch (art) {
            case LUMENBAUM -> lumenbaum(c, pos, x, y, z, r, (int) ((40 + r.nextInt(21)) * gross), gross > 1.5);
            case SCHIRMRIESE -> schirmriese(c, pos, x, y, z, r);
            case WURZELTURM -> wurzelturm(c, pos, x, y, z, r, gross);
            case TRAENENWEIDE -> traenenweide(c, pos, x, y, z, r);
            case SPIRALPALME -> spiralpalme(c, pos, x, y, z, r);
            case HOEHENBIRKE -> hoehenbirke(c, pos, x, y, z, r);
            case RIESENFARN -> riesenfarn(c, pos, x, y, z, r);
            case SCHIRMLING -> schirmling(c, pos, x, y, z, r);
            case SPORENTURM -> sporenturm(c, pos, x, y, z, r);
        }
    }

    // ------------------------------------------------------------------ Bausteine

    private static BlockState stamm(Block b) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    }

    /** Lumora-Laub (über die Blöcke, nicht die Klasse, damit es auch in der Weltvorschau gilt). */
    private static boolean istLaub(BlockState s) {
        return s.is(ModLumora.LUMENLAUB.get()) || s.is(ModLumora.SCHIRMLAUB.get()) || s.is(ModLumora.SCHIRMLAUB_UNTERSEITE.get())
                || s.is(ModLumora.TRAENENLAUB.get()) || s.is(ModLumora.PALMWEDEL.get()) || s.is(ModLumora.HOEHENBIRKE_LAUB.get())
                || s.is(ModLumora.FARNWEDEL.get());
    }

    private static BlockState laub(Block b) {
        return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    /** Setzt einen Stammblock; Pflanzen, Laub und Luft werden ersetzt, Fels nicht (außer {@code hart}). */
    private static void holz(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState s, boolean hart) {
        if (!drin(c, x, z)) return;
        BlockState alt = zustand(c, pos, x, y, z);
        if (hart || alt.isAir() || alt.canBeReplaced() || istLaub(alt) || alt.is(Blocks.WATER)) {
            setzen(c, pos, x, y, z, s);
        }
    }

    private static void blatt(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState s) {
        if (frei(c, pos, x, y, z)) setzen(c, pos, x, y, z, s);
    }

    private static boolean inKrone(int cx, int cz, int dx, int dy, int dz, double rx, double ry, long salz) {
        double d = (dx * dx + dz * dz) / (rx * rx) + (dy * dy) / (ry * ry);
        return d <= 0.65 || d <= 1 - 0.35 * LumoraGelaende.einheit(LumoraGelaende.hash(cx + dx, cz + dz, salz + dy * 31L), 0);
    }

    /**
     * Setzt einen Block und füllt die Lücke zum vorigen: Schräge Äste und Wedel berühren sich sonst nur an den Kanten und
     * sehen aus, als schwebten sie (M12b-21).
     */
    private static void glied(ChunkAccess c, BlockPos.MutableBlockPos pos, int vx, int vy, int vz, int x, int y, int z, BlockState s, boolean laub) {
        int px = vx, py = vy, pz = vz;
        while (px != x || py != y || pz != z) {
            if (px != x) px += Integer.signum(x - px);
            else if (pz != z) pz += Integer.signum(z - pz);
            else py += Integer.signum(y - py);
            if (laub) blatt(c, pos, px, py, pz, s);
            else holz(c, pos, px, py, pz, s, false);
        }
    }

    /** Krone als abgeflachte, zerzauste Kugel. */
    private static void krone(ChunkAccess c, BlockPos.MutableBlockPos pos, int cx, int cy, int cz, double rx, double ry,
                              BlockState s, RandomSource r, long salz) {
        int ix = (int) Math.ceil(rx), iy = (int) Math.ceil(ry);
        for (int dx = -ix; dx <= ix; dx++) {
            for (int dz = -ix; dz <= ix; dz++) {
                if (!drin(c, cx + dx, cz + dz)) continue;
                for (int dy = -iy; dy <= iy; dy++) {
                    if (!inKrone(cx, cz, dx, dy, dz, rx, ry, salz)) continue;
                    // ein Blatt braucht einen Nachbarn näher an der Mitte, sonst schwebt es einzeln am Rand (M12b-21)
                    int sx = Integer.signum(dx), sy = Integer.signum(dy), sz = Integer.signum(dz);
                    if (dx == 0 && dy == 0 && dz == 0 || sx != 0 && inKrone(cx, cz, dx - sx, dy, dz, rx, ry, salz)
                            || sy != 0 && inKrone(cx, cz, dx, dy - sy, dz, rx, ry, salz)
                            || sz != 0 && inKrone(cx, cz, dx, dy, dz - sz, rx, ry, salz)) blatt(c, pos, cx + dx, cy + dy, cz + dz, s);
                }
            }
        }
    }

    /** Hängt Stränge unter die Krone: Lianen, Ranken. */
    private static void straenge(ChunkAccess c, BlockPos.MutableBlockPos pos, int cx, int cy, int cz, int rad, int anzahl,
                                 int min, int max, BlockState strang, BlockState spitze, RandomSource r) {
        for (int i = 0; i < anzahl; i++) {
            int x = cx + r.nextInt(rad * 2 + 1) - rad, z = cz + r.nextInt(rad * 2 + 1) - rad;
            int laenge = min + r.nextInt(Math.max(1, max - min + 1));
            if (!drin(c, x, z)) continue;
            // unter dem untersten Laub beginnen
            int y = cy + 3;
            while (y > cy - 8 && !(istLaub(zustand(c, pos, x, y, z)) && zustand(c, pos, x, y - 1, z).isAir())) y--;
            if (y <= cy - 8) continue;
            int n = 0;
            for (int yy = y - 1; n < laenge && frei(c, pos, x, yy, z) && frei(c, pos, x, yy - 1, z); yy--, n++) setzen(c, pos, x, yy, z, strang);
            if (n > 0) setzen(c, pos, x, y - n, z, spitze);
        }
    }

    /** Orchideen und Würgranken seitlich an einen Stamm. */
    private static void aufsitzer(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y0, int y1, int z, int breite, Block art,
                                  RandomSource r, int anzahl) {
        for (int i = 0; i < anzahl; i++) {
            Direction d = switch (r.nextInt(4)) {
                case 0 -> Direction.NORTH;
                case 1 -> Direction.SOUTH;
                case 2 -> Direction.EAST;
                default -> Direction.WEST;
            };
            int y = y0 + r.nextInt(Math.max(1, y1 - y0));
            int ax = x + (d.getStepX() > 0 ? breite : d.getStepX() < 0 ? -1 : r.nextInt(breite));
            int az = z + (d.getStepZ() > 0 ? breite : d.getStepZ() < 0 ? -1 : r.nextInt(breite));
            int laenge = art == ModLumora.WUERGRANKE.get() ? 3 + r.nextInt(8) : 1;
            for (int k = 0; k < laenge; k++) {
                if (frei(c, pos, ax, y - k, az)) setzen(c, pos, ax, y - k, az, art.defaultBlockState().setValue(DirectionalBlock.FACING, d));
            }
        }
    }

    // ------------------------------------------------------------------ P01 Lumenbaum

    private static void lumenbaum(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r, int hoehe, boolean mutter) {
        BlockState holz = stamm(ModLumora.LUMENHOLZ.get()), ader = stamm(ModLumora.LUMENHOLZ_ADER.get());
        BlockState laub = laub(ModLumora.LUMENLAUB.get());
        int breite = mutter ? 5 : hoehe > 52 ? 3 : 2;
        double aderPhase = r.nextDouble() * 6;
        // Stamm mit einer spiralig laufenden Harzader
        for (int dy = -3; dy < hoehe; dy++) {
            int w = dy < 4 ? breite + (mutter ? 3 : 1) : breite;
            int off = (w - breite) / 2;
            for (int dx = 0; dx < w; dx++) {
                for (int dz = 0; dz < w; dz++) {
                    if (w > breite && (dx == 0 || dx == w - 1) && (dz == 0 || dz == w - 1)) continue;
                    double win = Math.atan2(dz - w / 2.0 + 0.5, dx - w / 2.0 + 0.5);
                    boolean rand = dx == 0 || dz == 0 || dx == w - 1 || dz == w - 1;
                    double s = Math.sin(win * (mutter ? 3 : 2) + dy * 0.18 + aderPhase);
                    holz(c, pos, x + dx - off, y + dy, z + dz - off, rand && s > 0.82 ? ader : holz, dy < 1);
                }
            }
        }
        int kx = x + breite / 2, kz = z + breite / 2;
        // Äste mit Kronenballen in der oberen Hälfte, oben eine breite Kuppel
        int aeste = mutter ? 14 : 4 + r.nextInt(3);
        for (int i = 0; i < aeste; i++) {
            double w = r.nextDouble() * Math.PI * 2;
            int ay = y + hoehe / 2 + r.nextInt(hoehe / 2 - 4);
            int laenge = (mutter ? 14 : 5) + r.nextInt(mutter ? 14 : 5);
            int ex = kx, ez = kz, ey = ay;
            for (int s = 1; s <= laenge; s++) {
                int vx = ex, vy = ey, vz = ez;
                ex = kx + (int) Math.round(Math.cos(w) * s);
                ez = kz + (int) Math.round(Math.sin(w) * s);
                ey = ay + s / 3;
                BlockState ast = ModLumora.LUMENHOLZ.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                        Math.abs(Math.cos(w)) > Math.abs(Math.sin(w)) ? Direction.Axis.X : Direction.Axis.Z);
                glied(c, pos, vx, vy, vz, ex, ey, ez, ast, false);
                if (mutter && s < laenge / 2) holz(c, pos, ex, ey + 1, ez, ast, false);
            }
            krone(c, pos, ex, ey + 1, ez, mutter ? 9 + r.nextInt(4) : 4 + r.nextInt(3), mutter ? 4 : 2.5, laub, r, 0x4C41L + i);
        }
        krone(c, pos, kx, y + hoehe, kz, mutter ? 22 : 7 + r.nextInt(4), mutter ? 7 : 3.5, laub, r, 0x4B52L);
        // Lichtlianen hängen aus der Krone (Kronenwald)
        BlockState liane = ModLumora.LICHTLIANE.get().defaultBlockState(), spitze = ModLumora.LICHTLIANE_SPITZE.get().defaultBlockState();
        straenge(c, pos, kx, y + hoehe - 2, kz, mutter ? 22 : 8, mutter ? 90 : 7, 4, mutter ? 50 : 22, liane, spitze, r);
        // Funkenorchideen am Stamm
        aufsitzer(c, pos, x, y + 4, y + hoehe - 4, z, breite, ModLumora.FUNKENORCHIDEE.get(), r, mutter ? 40 : 3 + r.nextInt(4));
        // Perlenranken an manchen Bäumen
        if (r.nextInt(3) == 0) {
            BlockState perle = ModLumora.PERLENRANKE.get().defaultBlockState().setValue(CaveVines.BERRIES, r.nextBoolean());
            straenge(c, pos, kx, y + hoehe - 2, kz, 6, 4, 2, 7, perle,
                    ModLumora.PERLENRANKE_SPITZE.get().defaultBlockState().setValue(CaveVines.BERRIES, true), r);
        }
    }

    // ------------------------------------------------------------------ P02 Schirmriese

    private static void schirmriese(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 20 + r.nextInt(11);
        BlockState holz = stamm(ModLumora.SCHIRMHOLZ.get());
        for (int dy = -2; dy < hoehe; dy++) {
            holz(c, pos, x, y + dy, z, holz, dy < 1);
            if (dy < hoehe / 3) {
                holz(c, pos, x + 1, y + dy, z, holz, dy < 1);
                holz(c, pos, x, y + dy, z + 1, holz, dy < 1);
                holz(c, pos, x + 1, y + dy, z + 1, holz, dy < 1);
            }
        }
        double rad = 9 + r.nextInt(5);
        BlockState oben = laub(ModLumora.SCHIRMLAUB.get()), unten = laub(ModLumora.SCHIRMLAUB_UNTERSEITE.get());
        int ir = (int) Math.ceil(rad);
        for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
                double d = Math.hypot(dx, dz);
                long h = LumoraGelaende.hash(x + dx, z + dz, 0x5343L);
                if (d > rad - 1.5 * LumoraGelaende.einheit(h, 0)) continue;
                int dicke = d < rad * 0.5 ? 2 : 1;
                int yy = y + hoehe - (int) (d * d / (rad * rad) * 2.5);
                for (int k = 0; k <= dicke; k++) blatt(c, pos, x + dx, yy + k, z + dz, k == 0 ? unten : oben);
            }
        }
        // Äste zur Krone
        for (int i = 0; i < 5; i++) {
            double w = i * Math.PI * 2 / 5 + r.nextDouble();
            int vx = x, vy = y + hoehe - 2, vz = z;
            BlockState ast = ModLumora.SCHIRMHOLZ.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                    Math.abs(Math.cos(w)) > Math.abs(Math.sin(w)) ? Direction.Axis.X : Direction.Axis.Z);
            for (int s = 1; s < rad * 0.6; s++) {
                int bx = x + (int) Math.round(Math.cos(w) * s), by = y + hoehe - 2 + s / 4, bz = z + (int) Math.round(Math.sin(w) * s);
                glied(c, pos, vx, vy, vz, bx, by, bz, ast, false);
                vx = bx;
                vy = by;
                vz = bz;
            }
        }
        aufsitzer(c, pos, x, y + 3, y + hoehe - 3, z, 1, ModLumora.FUNKENORCHIDEE.get(), r, 2);
    }

    // ------------------------------------------------------------------ P03 Wurzelturm

    private static void wurzelturm(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r, double gross) {
        int hoehe = (int) ((24 + r.nextInt(12)) * gross);
        double rr = 2.6 * gross;
        BlockState holz = stamm(ModLumora.WURZELHOLZ.get()), ader = stamm(ModLumora.WURZELHOLZ_ADER.get());
        int ir = (int) Math.ceil(rr) + 1;
        // hohler Stamm mit einem Eingang nach Süden
        for (int dy = -2; dy < hoehe; dy++) {
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > rr + 0.5) continue;
                    boolean wand = d > rr - 1.2 * gross;
                    boolean tuer = dz > 0 && Math.abs(dx) <= gross && dy >= 0 && dy < 3 * gross;
                    if (wand && !tuer) {
                        long h = LumoraGelaende.hash(x + dx, z + dz, 0x57L + dy);
                        holz(c, pos, x + dx, y + dy, z + dz, LumoraGelaende.einheit(h, 0) < 0.12 ? ader : holz, dy < 1);
                    } else if (dy >= 0 && dy < hoehe - 3 && drin(c, x + dx, z + dz)) {
                        setzen(c, pos, x + dx, y + dy + 1, z + dz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Brettwurzeln: senkrechte Bretter, nach außen niedriger
        int n = 4 + r.nextInt(3);
        for (int i = 0; i < n; i++) {
            double w = i * Math.PI * 2 / n + r.nextDouble() * 0.5;
            int laenge = (int) ((6 + r.nextInt(4)) * gross);
            int hoch = (int) ((14 + r.nextInt(7)) * gross);
            for (int s = 0; s < laenge; s++) {
                int bx = x + (int) Math.round(Math.cos(w) * (rr + s)), bz = z + (int) Math.round(Math.sin(w) * (rr + s));
                int top = (int) (hoch * Math.pow(1 - s / (double) laenge, 1.6));
                for (int dy = -2; dy <= top; dy++) holz(c, pos, bx, y + dy, bz, s % 5 == 3 ? ader : holz, false);
            }
        }
        krone(c, pos, x, y + hoehe + 1, z, 7 * gross, 3 * gross, laub(ModLumora.SCHIRMLAUB.get()), r, 0x5754L);
        aufsitzer(c, pos, x - ir, y + 2, y + hoehe - 2, z - ir, ir * 2, ModLumora.WUERGRANKE.get(), r, (int) (6 * gross));
    }

    // ------------------------------------------------------------------ P04 Tränenweide

    private static void traenenweide(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 9 + r.nextInt(6);
        BlockState holz = stamm(ModLumora.WEIDENHOLZ.get());
        for (int dy = -2; dy < hoehe; dy++) holz(c, pos, x, y + dy, z, holz, dy < 1);
        BlockState laub = laub(ModLumora.TRAENENLAUB.get());
        krone(c, pos, x, y + hoehe, z, 5.5 + r.nextInt(2), 3, laub, r, 0x5457L);
        BlockState ranke = ModLumora.TRAENENRANKE.get().defaultBlockState(), spitze = ModLumora.TRAENENRANKE_SPITZE.get().defaultBlockState();
        // Hängezweige rundum bis fast zum Boden
        for (int i = 0; i < 26; i++) {
            double w = r.nextDouble() * Math.PI * 2, d = 3 + r.nextDouble() * 3;
            int bx = x + (int) Math.round(Math.cos(w) * d), bz = z + (int) Math.round(Math.sin(w) * d);
            if (!drin(c, bx, bz)) continue;
            int yy = y + hoehe + 2;
            while (yy > y + 2 && !(istLaub(zustand(c, pos, bx, yy, bz)) && zustand(c, pos, bx, yy - 1, bz).isAir())) yy--;
            if (yy <= y + 2) continue;
            int laenge = Math.max(2, yy - y - 2 - r.nextInt(3));
            int k = 0;
            for (; k < laenge && frei(c, pos, bx, yy - 1 - k, bz); k++) setzen(c, pos, bx, yy - 1 - k, bz, ranke);
            if (k > 0) setzen(c, pos, bx, yy - k, bz, spitze);
        }
    }

    // ------------------------------------------------------------------ P05 Spiralpalme

    private static void spiralpalme(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 10 + r.nextInt(7);
        BlockState holz = stamm(ModLumora.PALMHOLZ.get());
        double phase = r.nextDouble() * Math.PI * 2;
        int tx = x, tz = z;
        for (int dy = -2; dy < hoehe; dy++) {
            // gedrehter Stamm: läuft in einer engen Spirale nach oben
            double w = phase + dy * 0.45;
            int nx = x + (int) Math.round(Math.cos(w) * 1.2 * Math.min(1, dy / 4.0));
            int nz = z + (int) Math.round(Math.sin(w) * 1.2 * Math.min(1, dy / 4.0));
            // beim Versatz das alte Stück eine Lage weiterführen, damit der Stamm zusammenhängt
            if (nx != tx || nz != tz) holz(c, pos, tx, y + dy, tz, holz, dy < 1);
            if (nx != tx && nz != tz) holz(c, pos, nx, y + dy, tz, holz, dy < 1);
            tx = nx;
            tz = nz;
            holz(c, pos, tx, y + dy, tz, holz, dy < 1);
        }
        BlockState wedel = laub(ModLumora.PALMWEDEL.get());
        int top = y + hoehe;
        blatt(c, pos, tx, top, tz, wedel);
        for (int i = 0; i < 7; i++) {
            double w = i * Math.PI * 2 / 7 + r.nextDouble() * 0.3;
            int vx = tx, vy = top, vz = tz;
            for (int s = 1; s <= 6; s++) {
                int bx = tx + (int) Math.round(Math.cos(w) * s), bz = tz + (int) Math.round(Math.sin(w) * s);
                int by = top + (s < 3 ? 1 : 3 - s / 2 - (s > 4 ? 1 : 0));
                glied(c, pos, vx, vy, vz, bx, by, bz, wedel, true);
                vx = bx;
                vy = by;
                vz = bz;
            }
        }
    }

    // ------------------------------------------------------------------ P06 Höhenbirke

    private static void hoehenbirke(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 5 + r.nextInt(5);
        BlockState holz = stamm(ModLumora.HOEHENBIRKE_HOLZ.get());
        double w = r.nextDouble() * Math.PI * 2;
        int tx = x, tz = z;
        for (int dy = 0; dy < hoehe; dy++) {
            // knorrig: knickt in der Mitte zur Seite
            if (dy == hoehe / 2) {
                int vx = tx, vz = tz;
                tx += (int) Math.round(Math.cos(w));
                tz += (int) Math.round(Math.sin(w));
                glied(c, pos, vx, y + dy - 1, vz, tx, y + dy - 1, tz, holz, false);
            }
            holz(c, pos, tx, y + dy, tz, holz, dy < 1);
        }
        BlockState laub = laub(ModLumora.HOEHENBIRKE_LAUB.get());
        krone(c, pos, tx, y + hoehe, tz, 2.5 + r.nextInt(2), 2, laub, r, 0x4842L);
        krone(c, pos, tx - (int) Math.round(Math.cos(w) * 2), y + hoehe - 2, tz - (int) Math.round(Math.sin(w) * 2), 1.8, 1.4, laub, r, 0x4843L);
    }

    // ------------------------------------------------------------------ P08 Riesenfarn

    private static void riesenfarn(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 6 + r.nextInt(3);
        BlockState holz = stamm(ModLumora.RIESENFARN_STAMM.get());
        for (int dy = -1; dy < hoehe; dy++) holz(c, pos, x, y + dy, z, holz, dy < 1);
        BlockState wedel = laub(ModLumora.FARNWEDEL.get());
        blatt(c, pos, x, y + hoehe, z, wedel);
        for (int i = 0; i < 8; i++) {
            double w = i * Math.PI / 4 + r.nextDouble() * 0.2;
            int vx = x, vy = y + hoehe, vz = z;
            for (int s = 1; s <= 5; s++) {
                int bx = x + (int) Math.round(Math.cos(w) * s), bz = z + (int) Math.round(Math.sin(w) * s);
                int by = y + hoehe + (s <= 2 ? 0 : -(s - 2));
                glied(c, pos, vx, vy, vz, bx, by, bz, wedel, true);
                vx = bx;
                vy = by;
                vz = bz;
            }
        }
    }

    // ------------------------------------------------------------------ P23 Riesenschirmling, P24 Sporenturm

    private static void schirmling(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 8 + r.nextInt(8);
        BlockState stiel = stamm(ModLumora.SCHIRMLING_STIEL.get());
        boolean dick = hoehe > 12;
        for (int dy = -1; dy < hoehe; dy++) {
            holz(c, pos, x, y + dy, z, stiel, dy < 1);
            if (dick) {
                holz(c, pos, x + 1, y + dy, z, stiel, dy < 1);
                holz(c, pos, x, y + dy, z + 1, stiel, dy < 1);
                holz(c, pos, x + 1, y + dy, z + 1, stiel, dy < 1);
            }
        }
        double rad = 4 + r.nextInt(4) + (dick ? 1 : 0);
        BlockState hut = ModLumora.SCHIRMLING_HUT.get().defaultBlockState(), lam = ModLumora.SCHIRMLING_LAMELLEN.get().defaultBlockState();
        int ir = (int) Math.ceil(rad);
        for (int dx = -ir; dx <= ir + 1; dx++) {
            for (int dz = -ir; dz <= ir + 1; dz++) {
                double d = Math.hypot(dx - (dick ? 0.5 : 0), dz - (dick ? 0.5 : 0));
                if (d > rad) continue;
                int dach = y + hoehe + (int) Math.round(2.2 * (1 - d * d / (rad * rad)));
                holz(c, pos, x + dx, dach, z + dz, hut, false);
                if (d > rad - 1.2) holz(c, pos, x + dx, dach - 1, z + dz, hut, false);
                else holz(c, pos, x + dx, y + hoehe - 1, z + dz, lam, false);
            }
        }
    }

    private static void sporenturm(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, RandomSource r) {
        int hoehe = 10 + r.nextInt(9);
        BlockState stiel = stamm(ModLumora.SPORENTURM_STIEL.get()), kappe = ModLumora.SPORENTURM_KAPPE.get().defaultBlockState();
        double w = r.nextDouble() * Math.PI * 2;
        int tx = x, tz = z;
        for (int dy = -1; dy < hoehe; dy++) {
            if (dy > 0 && dy % 6 == 0) {
                int vx = tx, vz = tz;
                tx += (int) Math.round(Math.cos(w));
                tz += (int) Math.round(Math.sin(w));
                glied(c, pos, vx, y + dy - 1, vz, tx, y + dy - 1, tz, stiel, false);
            }
            holz(c, pos, tx, y + dy, tz, stiel, dy < 1);
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                holz(c, pos, tx + dx, y + hoehe, tz + dz, kappe, false);
                if (dx == 0 || dz == 0) holz(c, pos, tx + dx, y + hoehe + 1, tz + dz, kappe, false);
            }
        }
        holz(c, pos, tx, y + hoehe + 2, tz, kappe, false);
    }

    // ================================================================== Wunderorte (M12-14)

    private static void wunder(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        for (LumoraGelaende.Wunderort w : g.wunder()) {
            int reich = w.id().equals("mutterbaum") ? 60 : 40;
            if (w.x() + reich < cp.getMinBlockX() || w.x() - reich > cp.getMaxBlockX()
                    || w.z() + reich < cp.getMinBlockZ() || w.z() - reich > cp.getMaxBlockZ()) continue;
            RandomSource r = RandomSource.create(LumoraGelaende.hash(w.x(), w.z(), 0x57554EL));
            int y = (int) Math.floor(Math.max(g.bodenHoehe(w.x(), w.z()), LumoraGelaende.WASSER));
            switch (w.id()) {
                // Mutterbaum: ein Lumenbaum mit 120 Blöcken Höhe
                case "mutterbaum" -> lumenbaum(c, pos, w.x(), y, w.z(), r, 120, true);
                // Kathedralenwurzel: ein riesiger Wurzelturm, innen eine Halle
                case "kathedralenwurzel" -> wurzelturm(c, pos, w.x(), y, w.z(), r, 2.6);
                case "hexenring" -> hexenring(c, g, pos, w, r);
                case "schwebsamen" -> schwebsamenLichtung(c, g, pos, w, r);
                case "spiegelteich" -> spiegelteich(c, g, pos, w, r);
                case "tausend_tropfen" -> tausendTropfen(c, g, pos, w, r);
                case "sieben_boegen" -> siebenBoegen(c, g, pos, w, r);
                case "gipfelhain" -> gipfelhain(c, g, pos, w, r);
                default -> {
                }
            }
            schwarm(c, g, pos, w.x(), w.z(), y);
        }
    }

    /** Glühwürmchen über einem Wunderort. */
    private static void schwarm(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, int x, int z, int y) {
        BlockState s = ModLumora.SCHWARM.get().defaultBlockState();
        for (int dx = -6; dx <= 6; dx += 6) {
            for (int dz = -6; dz <= 6; dz += 6) {
                int yy = y + 2;
                if (!drin(c, x + dx, z + dz)) continue;
                while (yy < y + 30 && !frei(c, pos, x + dx, yy, z + dz)) yy++;
                if (frei(c, pos, x + dx, yy, z + dz)) setzen(c, pos, x + dx, yy, z + dz, s);
            }
        }
    }

    /** Hexenring (P26): ein Kreis aus Kugelpilzen und Riesenschirmlingen, 30 Blöcke breit, in der Mitte Glühwürmchen. */
    private static void hexenring(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, LumoraGelaende.Wunderort w, RandomSource r) {
        BlockState kugel = ModLumora.KUGELPILZ.get().defaultBlockState(), myzel = Blocks.MYCELIUM.defaultBlockState();
        for (int dx = -17; dx <= 17; dx++) {
            for (int dz = -17; dz <= 17; dz++) {
                double d = Math.hypot(dx, dz);
                int x = w.x() + dx, z = w.z() + dz;
                if (!drin(c, x, z) || d > 16.5) continue;
                int y = oberflaeche(c, pos, x, z);
                if (y < 0) continue;
                if (d < 14) setzen(c, pos, x, y, z, Blocks.MOSS_BLOCK.defaultBlockState());
                if (d > 14 && d < 16.5) {
                    setzen(c, pos, x, y, z, myzel);
                    if (frei(c, pos, x, y + 1, z)) setzen(c, pos, x, y + 1, z, kugel);
                } else if (d < 13 && LumoraGelaende.einheit(LumoraGelaende.hash(x, z, 0x4858L), 0) < 0.05 && frei(c, pos, x, y + 1, z)) {
                    setzen(c, pos, x, y + 1, z, ModLumora.PULSMOOS.get().defaultBlockState());
                }
            }
        }
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9;
            int x = w.x() + (int) Math.round(Math.cos(a) * 15), z = w.z() + (int) Math.round(Math.sin(a) * 15);
            int y = (int) Math.floor(g.bodenHoehe(x, z));
            schirmling(c, pos, x, y, z, RandomSource.create(LumoraGelaende.hash(x, z, 0x4858L + i)));
        }
    }

    /** Lichtung der Schwebsamen: eine runde Wiese voller Schwebsamen, dazwischen Mondlilien. */
    private static void schwebsamenLichtung(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, LumoraGelaende.Wunderort w, RandomSource r) {
        for (int dx = -28; dx <= 28; dx++) {
            for (int dz = -28; dz <= 28; dz++) {
                int x = w.x() + dx, z = w.z() + dz;
                double d = Math.hypot(dx, dz);
                if (!drin(c, x, z) || d > 28) continue;
                int y = oberflaeche(c, pos, x, z);
                if (y < 0 || !frei(c, pos, x, y + 1, z)) continue;
                double u = LumoraGelaende.einheit(LumoraGelaende.hash(x, z, 0x5357L), 0);
                if (u < 0.45 * (1 - d / 30)) setzen(c, pos, x, y + 1, z, ModLumora.SCHWEBSAMEN.get().defaultBlockState());
                else if (u > 0.97) hoch(c, pos, x, y + 1, z, ModLumora.MONDLILIE.get());
            }
        }
    }

    /** Spiegelteich: ein runder, stiller Teich mit großen Seerosen, rundum Tränenweiden. */
    private static void spiegelteich(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, LumoraGelaende.Wunderort w, RandomSource r) {
        int sp = LumoraGelaende.WASSER;
        for (int dx = -24; dx <= 24; dx++) {
            for (int dz = -24; dz <= 24; dz++) {
                int x = w.x() + dx, z = w.z() + dz;
                double d = Math.hypot(dx, dz);
                if (!drin(c, x, z) || d > 22) continue;
                for (int y = sp + 1; y <= sp + 8; y++) setzen(c, pos, x, y, z, Blocks.AIR.defaultBlockState());
                int tiefe = d < 17 ? 3 : 1;
                for (int y = sp - tiefe + 1; y <= sp; y++) setzen(c, pos, x, y, z, Blocks.WATER.defaultBlockState());
                setzen(c, pos, x, sp - tiefe, z, Blocks.MUD.defaultBlockState());
                if (d < 17 && LumoraGelaende.einheit(LumoraGelaende.hash(x, z, 0x5354L), 0) < 0.25) {
                    setzen(c, pos, x, sp - tiefe + 1, z, ModLumora.SCHLEIERTANG.get().defaultBlockState());
                }
            }
        }
        // Seerosen in einem Raster
        for (int gx = -5; gx <= 5; gx++) {
            for (int gz = -5; gz <= 5; gz++) {
                long h = LumoraGelaende.hash(gx, gz, 0x53524FL);
                if (LumoraGelaende.einheit(h, 0) > 0.45) continue;
                int x = w.x() + gx * 4, z = w.z() + gz * 4;
                if (Math.hypot(x - w.x(), z - w.z()) > 15) continue;
                seerose(c, pos, x, sp + 1, z);
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.2;
            int x = w.x() + (int) Math.round(Math.cos(a) * 26), z = w.z() + (int) Math.round(Math.sin(a) * 26);
            traenenweide(c, pos, x, (int) Math.floor(Math.max(g.bodenHoehe(x, z), sp)), z, RandomSource.create(LumoraGelaende.hash(x, z, 0x5457L)));
        }
    }

    /** Schlucht der tausend Tropfen: Seufzerblüten, Luftknollen und Tauglocken überall, dazu kleine Fallwasser-Fäden. */
    private static void tausendTropfen(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, LumoraGelaende.Wunderort w, RandomSource r) {
        for (int dx = -32; dx <= 32; dx++) {
            for (int dz = -32; dz <= 32; dz++) {
                int x = w.x() + dx, z = w.z() + dz;
                if (!drin(c, x, z) || Math.hypot(dx, dz) > 32) continue;
                long h = LumoraGelaende.hash(x, z, 0x5454L);
                double u = LumoraGelaende.einheit(h, 0);
                // Decken (Überhänge) suchen
                for (int y = 120; y > 55; y--) {
                    BlockState s = zustand(c, pos, x, y, z);
                    if (s.isAir() && !zustand(c, pos, x, y + 1, z).isAir() && !zustand(c, pos, x, y + 1, z).is(Blocks.WATER)) {
                        if (u < 0.25) setzen(c, pos, x, y, z, ModLumora.SEUFZERBLUETE.get().defaultBlockState());
                        else if (u < 0.32) setzen(c, pos, x, y, z, ModLumora.LUFTKNOLLE.get().defaultBlockState());
                        else if (u > 0.985) {
                            for (int k = y; k > 55 && frei(c, pos, x, k, z); k--) setzen(c, pos, x, k, z, ModLumora.FALLWASSER.get().defaultBlockState());
                        }
                        break;
                    }
                }
                int y = oberflaeche(c, pos, x, z);
                if (y > 0 && frei(c, pos, x, y + 1, z) && LumoraGelaende.einheit(h, 16) < 0.3) {
                    setzen(c, pos, x, y + 1, z, ModLumora.TAUGLOCKE.get().defaultBlockState());
                }
            }
        }
    }

    /** Fall der sieben Bögen: sieben moosige Felsbögen rund um das Becken des großen Wasserfalls. */
    private static void siebenBoegen(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, LumoraGelaende.Wunderort w, RandomSource r) {
        BlockState fels = Blocks.MOSSY_COBBLESTONE.defaultBlockState(), stein = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7;
            double mx = w.x() + Math.cos(a) * 26, mz = w.z() + Math.sin(a) * 26;
            // Bogen quer zur Richtung zum Becken
            double qx = -Math.sin(a), qz = Math.cos(a);
            double rad = 7 + (i % 3);
            for (double t = 0; t <= Math.PI; t += 0.04) {
                double bx = mx + qx * Math.cos(t) * rad, bz = mz + qz * Math.cos(t) * rad;
                int x = (int) Math.round(bx), z = (int) Math.round(bz);
                int boden = (int) Math.floor(g.bodenHoehe(x, z));
                int y = boden + (int) Math.round(Math.sin(t) * rad * 1.1);
                for (int k = -1; k <= 1; k++) {
                    holz(c, pos, x, y + k, z, (i + k) % 2 == 0 ? fels : stein, false);
                    holz(c, pos, x + (int) Math.round(Math.cos(a)), y + k, z + (int) Math.round(Math.sin(a)), fels, false);
                }
                if (t < 0.3 || t > Math.PI - 0.3) for (int k = boden - 2; k < y; k++) holz(c, pos, x, k, z, fels, false);
            }
        }
        // zusätzliche Gischt im Becken: sieben Regenbögen
        BlockState gischt = ModLumora.GISCHT.get().defaultBlockState();
        for (int i = 0; i < 7; i++) {
            double a = i * Math.PI * 2 / 7 + 0.4;
            int x = w.x() + (int) Math.round(Math.cos(a) * 12), z = w.z() + (int) Math.round(Math.sin(a) * 12);
            int y = (int) Math.floor(Math.max(g.bodenHoehe(x, z), LumoraGelaende.WASSER)) + 3;
            if (frei(c, pos, x, y, z)) setzen(c, pos, x, y, z, gischt);
        }
    }

    /** Gipfelhain: oben auf dem ersten Riesenberg ein Hain aus Höhenbirken um eine Wiese voller Kristallrosen. */
    private static void gipfelhain(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, LumoraGelaende.Wunderort w, RandomSource r) {
        for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14;
            int x = w.x() + (int) Math.round(Math.cos(a) * 22), z = w.z() + (int) Math.round(Math.sin(a) * 22);
            double oben = g.bergOben(x, z);
            if (!Double.isNaN(oben)) hoehenbirke(c, pos, x, (int) Math.floor(oben), z, RandomSource.create(LumoraGelaende.hash(x, z, 0x4748L)));
        }
        for (int dx = -18; dx <= 18; dx++) {
            for (int dz = -18; dz <= 18; dz++) {
                int x = w.x() + dx, z = w.z() + dz;
                if (!drin(c, x, z) || Math.hypot(dx, dz) > 18) continue;
                int y = c.getMaxBuildHeight() - 2;
                while (y > LumoraGelaende.BERG_Y && zustand(c, pos, x, y, z).isAir()) y--;
                if (y <= LumoraGelaende.BERG_Y || !frei(c, pos, x, y + 1, z)) continue;
                double u = LumoraGelaende.einheit(LumoraGelaende.hash(x, z, 0x4752L), 0);
                if (u < 0.35) setzen(c, pos, x, y + 1, z, ModLumora.KRISTALLROSE.get().defaultBlockState());
                else if (u < 0.45) setzen(c, pos, x, y + 1, z, ModLumora.STERNENKLEE.get().defaultBlockState());
            }
        }
    }

    // ================================================================== Bodenpflanzen

    /** Pflanzensorten mit Klumpenfeld (die Nummer wählt das Feld). */
    private enum Sorte {
        LATERNENGRAS, PULSMOOS, STERNENKLEE, GLOCKENBUSCH, KUGELPILZ, FAECHERFARN, TAUGLOCKE, FEDERBUSCH, SONNENKELCH,
        MONDLILIE, WIRBELBLUETE, SCHWEBSAMEN, FANGKELCH, ATEMBLATT, DORNENLICHT, KRISTALLROSE, TEPPICHFLECHTE, FARN, GRAS
    }

    /** Grundmix (überall) und Regionsmix mit Gewichten (M12-13). */
    private static final Sorte[] GRUND = {Sorte.LATERNENGRAS, Sorte.PULSMOOS, Sorte.STERNENKLEE, Sorte.GLOCKENBUSCH, Sorte.KUGELPILZ};

    private static Sorte[] leitpflanzen(LumoraGelaende.Region reg) {
        return switch (reg) {
            case KRONENWALD -> new Sorte[]{Sorte.FARN, Sorte.GRAS, Sorte.FAECHERFARN, Sorte.ATEMBLATT, Sorte.GLOCKENBUSCH};
            case FARNSCHLUCHTEN -> new Sorte[]{Sorte.FAECHERFARN, Sorte.FAECHERFARN, Sorte.TAUGLOCKE, Sorte.TEPPICHFLECHTE, Sorte.FARN};
            case SPORENTAL -> new Sorte[]{Sorte.KUGELPILZ, Sorte.KUGELPILZ, Sorte.FEDERBUSCH, Sorte.PULSMOOS};
            case BLUETENLICHTUNGEN -> new Sorte[]{Sorte.SONNENKELCH, Sorte.MONDLILIE, Sorte.WIRBELBLUETE, Sorte.GLOCKENBUSCH,
                    Sorte.SCHWEBSAMEN, Sorte.GRAS};
            case LEUCHTSUMPF -> new Sorte[]{Sorte.FANGKELCH, Sorte.PULSMOOS, Sorte.FARN, Sorte.ATEMBLATT};
            case WURZELKATHEDRALE -> new Sorte[]{Sorte.ATEMBLATT, Sorte.DORNENLICHT, Sorte.FARN, Sorte.KUGELPILZ};
            case GISCHTGAERTEN -> new Sorte[]{Sorte.TAUGLOCKE, Sorte.TEPPICHFLECHTE, Sorte.FAECHERFARN, Sorte.PULSMOOS};
            case BERGGARTEN -> new Sorte[]{Sorte.KRISTALLROSE, Sorte.STERNENKLEE, Sorte.GRAS};
        };
    }

    /** Wie dicht der Boden einer Region bewachsen ist. */
    private static double dichte(LumoraGelaende.Region reg) {
        return switch (reg) {
            case KRONENWALD -> 0.42;
            case FARNSCHLUCHTEN -> 0.5;
            case SPORENTAL -> 0.18;
            case BLUETENLICHTUNGEN -> 0.55;
            case LEUCHTSUMPF -> 0.35;
            case WURZELKATHEDRALE -> 0.3;
            case GISCHTGAERTEN -> 0.45;
            case BERGGARTEN -> 0.3;
        };
    }

    /** Oberste feste Bodenhöhe unter Y 130 (unter den Bergen), oder −1. */
    private static int oberflaeche(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int z) {
        for (int y = 138; y > 40; y--) {
            BlockState s = zustand(c, pos, x, y, z);
            if (s.isAir() || s.canBeReplaced() || s.is(ModLumora.FALLWASSER.get()) || s.is(ModLumora.GISCHT.get())
                    || s.is(ModLumora.SCHWARM.get()) || istLaub(s)) continue;
            return y;
        }
        return -1;
    }

    private static boolean erde(BlockState s) {
        return s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM)
                || s.is(Blocks.ROOTED_DIRT) || s.is(Blocks.COARSE_DIRT) || s.is(Blocks.MUD);
    }

    private static boolean stein(BlockState s) {
        return s.is(Blocks.STONE) || s.is(Blocks.MOSSY_COBBLESTONE) || s.is(Blocks.COBBLESTONE) || s.is(Blocks.ANDESITE)
                || s.is(Blocks.MOSSY_STONE_BRICKS) || s.is(Blocks.TUFF) || s.is(Blocks.CALCITE);
    }

    private static void hoch(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, Block b) {
        if (!frei(c, pos, x, y, z) || !frei(c, pos, x, y + 1, z)) return;
        setzen(c, pos, x, y, z, b.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER));
        setzen(c, pos, x, y + 1, z, b.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void seerose(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        for (int i = 0; i < 9; i++) {
            int px = x + i % 3 - 1, pz = z + i / 3 - 1;
            if (!drin(c, px, pz)) continue;
            if (!zustand(c, pos, px, y - 1, pz).is(Blocks.WATER) || !zustand(c, pos, px, y, pz).isAir()) continue;
            setzen(c, pos, px, y, pz, ModLumora.SPIEGELSEEROSE.get().defaultBlockState().setValue(ComposterBlock.LEVEL, i));
        }
    }

    /** Liegt Wasser in der Nähe (Ufer)? Nur nach der festen Bodenhöhe, damit es über Chunkgrenzen gleich ist. */
    private static boolean ufer(LumoraGelaende g, int x, int z) {
        for (int[] d : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 3}, {-3, -3}}) {
            if (g.bodenHoehe(x + d[0], z + d[1]) < LumoraGelaende.WASSER - 0.3) return true;
        }
        return false;
    }

    /** Seufzerblüten unter Überhängen, Felskanten und Farnwedeln, überall in den Farnschluchten (M12b-22). */
    private static void seufzer(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int z) {
        for (int y = 128; y > LumoraGelaende.WASSER; y--) {
            if (!zustand(c, pos, x, y, z).isAir()) continue;
            BlockState oben = zustand(c, pos, x, y + 1, z);
            boolean wedel = oben.is(ModLumora.FARNWEDEL.get());
            if (!wedel && !stein(oben) && !erde(oben)) continue;
            double u = LumoraGelaende.einheit(LumoraGelaende.hash(x, z, 0x5355465AL + y), 0);
            if (u < (wedel ? 0.05 : 0.2) && zustand(c, pos, x, y - 1, z).isAir()) setzen(c, pos, x, y, z, ModLumora.SEUFZERBLUETE.get().defaultBlockState());
        }
    }

    private static void boden(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos, RandomSource r, int x0, int z0) {
        BlockState fallwasser = ModLumora.FALLWASSER.get().defaultBlockState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                int y = oberflaeche(c, pos, x, z);
                if (y < 0) continue;
                BlockState unten = zustand(c, pos, x, y, z);
                LumoraGelaende.Region reg = g.region(x, 70, z);
                if (reg == LumoraGelaende.Region.FARNSCHLUCHTEN) seufzer(c, pos, x, z);
                boolean nass = zustand(c, pos, x, y + 1, z).is(Blocks.WATER);
                double u = r.nextDouble();
                if (nass) {
                    // Unter Wasser: Tang im Sumpf und in den Gischtgärten, Seerosen auf stillem Sumpfwasser
                    if ((reg == LumoraGelaende.Region.LEUCHTSUMPF || reg == LumoraGelaende.Region.GISCHTGAERTEN) && u < 0.25
                            && zustand(c, pos, x, y + 2, z).is(Blocks.WATER)) {
                        setzen(c, pos, x, y + 1, z, ModLumora.SCHLEIERTANG.get().defaultBlockState());
                    }
                    if (reg == LumoraGelaende.Region.LEUCHTSUMPF && Math.floorMod(x, 7) == 3 && Math.floorMod(z, 7) == 3) {
                        long h = LumoraGelaende.hash(x, z, 0x53524FL);
                        if (LumoraGelaende.einheit(h, 0) < 0.5) {
                            boolean alle = true;
                            for (int i = 0; i < 9 && alle; i++) alle = g.bodenHoehe(x + i % 3 - 1, z + i / 3 - 1) < LumoraGelaende.WASSER - 0.4;
                            if (alle) seerose(c, pos, x, LumoraGelaende.WASSER + 1, z);
                        }
                    }
                    continue;
                }
                if (!frei(c, pos, x, y + 1, z) || zustand(c, pos, x, y + 1, z).is(fallwasser.getBlock())) continue;
                // Ufer: Leuchtschilf
                if (y <= LumoraGelaende.WASSER + 1 && ufer(g, x, z) && u < 0.35 && erde(unten)) {
                    hoch(c, pos, x, y + 1, z, ModLumora.LEUCHTSCHILF.get());
                    continue;
                }
                if (stein(unten)) {
                    if (u < 0.12 || (reg == LumoraGelaende.Region.GISCHTGAERTEN && u < 0.4)) setzen(c, pos, x, y + 1, z,
                            ModLumora.TEPPICHFLECHTE.get().defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
                    else if (u < 0.16) setzen(c, pos, x, y + 1, z, ModLumora.KUGELPILZ.get().defaultBlockState());
                    continue;
                }
                if (!erde(unten)) continue;
                double dicht = dichte(reg) * g.bewuchs(x, z);
                if (u > dicht) continue;
                Sorte s = waehle(g, reg, x, z, r);
                if (s != null) setzePflanze(c, pos, x, y + 1, z, s);
            }
        }
    }

    /** Wählt eine Sorte: 35 % Grundmix, 65 % Regionsmix, beides nach den Klumpenfeldern gewichtet. */
    private static Sorte waehle(LumoraGelaende g, LumoraGelaende.Region reg, int x, int z, RandomSource r) {
        Sorte[] auswahl = r.nextDouble() < 0.35 ? GRUND : leitpflanzen(reg);
        double summe = 0;
        double[] gew = new double[auswahl.length];
        for (int i = 0; i < auswahl.length; i++) {
            double k = Math.max(0, 0.15 + g.klumpen(auswahl[i].ordinal(), x, z));
            gew[i] = k * k;
            summe += gew[i];
        }
        if (summe <= 0.0001) return null;
        double w = r.nextDouble() * summe;
        for (int i = 0; i < auswahl.length; i++) {
            w -= gew[i];
            if (w <= 0) return auswahl[i];
        }
        return auswahl[auswahl.length - 1];
    }

    private static void setzePflanze(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, Sorte s) {
        switch (s) {
            case LATERNENGRAS -> hoch(c, pos, x, y, z, ModLumora.LATERNENGRAS.get());
            case FAECHERFARN -> hoch(c, pos, x, y, z, ModLumora.FAECHERFARN.get());
            case SONNENKELCH -> hoch(c, pos, x, y, z, ModLumora.SONNENKELCH.get());
            case MONDLILIE -> hoch(c, pos, x, y, z, ModLumora.MONDLILIE.get());
            case ATEMBLATT -> hoch(c, pos, x, y, z, ModLumora.ATEMBLATT.get());
            case PULSMOOS -> setzen(c, pos, x, y, z, ModLumora.PULSMOOS.get().defaultBlockState());
            case STERNENKLEE -> setzen(c, pos, x, y, z, ModLumora.STERNENKLEE.get().defaultBlockState());
            case GLOCKENBUSCH -> setzen(c, pos, x, y, z, ModLumora.GLOCKENBUSCH.get().defaultBlockState());
            case KUGELPILZ -> setzen(c, pos, x, y, z, ModLumora.KUGELPILZ.get().defaultBlockState());
            case TAUGLOCKE -> setzen(c, pos, x, y, z, ModLumora.TAUGLOCKE.get().defaultBlockState());
            case FEDERBUSCH -> setzen(c, pos, x, y, z, ModLumora.FEDERBUSCH.get().defaultBlockState());
            case WIRBELBLUETE -> setzen(c, pos, x, y, z, ModLumora.WIRBELBLUETE.get().defaultBlockState());
            case SCHWEBSAMEN -> setzen(c, pos, x, y, z, ModLumora.SCHWEBSAMEN.get().defaultBlockState());
            case FANGKELCH -> setzen(c, pos, x, y, z, ModLumora.FANGKELCH.get().defaultBlockState());
            case DORNENLICHT -> setzen(c, pos, x, y, z, ModLumora.DORNENLICHT.get().defaultBlockState());
            case KRISTALLROSE -> setzen(c, pos, x, y, z, ModLumora.KRISTALLROSE.get().defaultBlockState());
            case TEPPICHFLECHTE -> setzen(c, pos, x, y, z,
                    ModLumora.TEPPICHFLECHTE.get().defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
            case FARN -> setzen(c, pos, x, y, z, Blocks.FERN.defaultBlockState());
            case GRAS -> setzen(c, pos, x, y, z, Blocks.SHORT_GRASS.defaultBlockState());
        }
    }

    // ================================================================== Berggarten

    private static void berggarten(ChunkAccess c, LumoraGelaende g, int[][] tops, BlockPos.MutableBlockPos pos, RandomSource r, int x0, int z0) {
        if (!g.bergNahe(x0 + 8, z0 + 8, 8)) return;
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                int y = tops[lx][lz];
                if (y < LumoraGelaende.BERG_Y) continue;
                // die oberste Oberseite nach Bäumen und Teichen neu suchen
                while (y < c.getMaxBuildHeight() - 2 && !frei(c, pos, x, y + 1, z)) y++;
                BlockState unten = zustand(c, pos, x, y, z);
                if (!frei(c, pos, x, y + 1, z)) continue;
                double u = r.nextDouble();
                if (stein(unten)) {
                    if (u < 0.2) setzen(c, pos, x, y + 1, z, ModLumora.TEPPICHFLECHTE.get().defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
                    continue;
                }
                if (!erde(unten) || u > dichte(LumoraGelaende.Region.BERGGARTEN) * g.bewuchs(x, z)) continue;
                Sorte s = waehle(g, LumoraGelaende.Region.BERGGARTEN, x, z, r);
                if (s != null) setzePflanze(c, pos, x, y + 1, z, s);
            }
        }
    }
}
