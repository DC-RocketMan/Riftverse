package dev.riftverse.universe;

import dev.riftverse.registry.ModBlocks;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.dichte.Kristallfarbe;
import dev.riftverse.universe.dichte.Unterart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.function.IntBinaryOperator;

/**
 * Meilenstein 11c: Details für Kristallwelt, Niedriggravitation, Spiegelwelt und Toxische Welt. Läuft nach der Deko
 * des Typs. Große Bauten (Kristallsäulen, Riesenpilze, Schlote, Skelette, Spiegelsäulen) liegen in einem festen Raster
 * der Welt; jeder Chunk setzt nur seinen Teil, so passen sie über Chunkgrenzen.
 */
final class WeltDetails {
    private WeltDetails() {
    }

    private static final int KEIN = Integer.MIN_VALUE;

    // ------------------------------------------------------------------ Hilfen

    private static long hash(long seed, long a, long b, long salz) {
        return UniverseId.mix(seed ^ (a * 0x9E3779B97F4A7C15L) ^ (b * 0xC2B2AE3D27D4EB4FL) ^ salz);
    }

    private static double einheit(long h, int verschiebung) {
        return ((h >>> verschiebung) & 0xFFFF) / 65535.0;
    }

    /** Ein Bauteil setzen, wenn die Stelle in diesem Chunk liegt; {@code ersetzen} auch über festen Blöcken. */
    private static void setzen(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState s, boolean ersetzen) {
        ChunkPos cp = c.getPos();
        if (x >> 4 != cp.x || z >> 4 != cp.z) return;
        if (y < c.getMinBuildHeight() || y >= c.getMinBuildHeight() + c.getHeight()) return;
        pos.set(x, y, z);
        if (!ersetzen) {
            BlockState alt = c.getBlockState(pos);
            if (!alt.isAir() && !alt.canBeReplaced()) return;
        }
        c.setBlockState(pos, s, false);
    }

    private static boolean luft(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        return c.getBlockState(pos.set(x, y, z)).isAir();
    }

    private static boolean fest(BlockState s) {
        return !s.isAir() && !s.canBeReplaced() && !s.is(Blocks.WATER) && !s.is(ModBlocks.SAEURE.get());
    }

    /** Ein Raster von Bauplätzen: für jede Zelle, die den Chunk (mit Rand) berührt, einmal {@code bauen}. */
    private interface Bauplatz {
        void bauen(long h, int cx, int cz);
    }

    private static void raster(ChunkAccess c, int zelle, int rand, Bauplatz b, long seed, long salz) {
        ChunkPos cp = c.getPos();
        int x0 = Math.floorDiv(cp.getMinBlockX() - rand, zelle), x1 = Math.floorDiv(cp.getMaxBlockX() + rand, zelle);
        int z0 = Math.floorDiv(cp.getMinBlockZ() - rand, zelle), z1 = Math.floorDiv(cp.getMaxBlockZ() + rand, zelle);
        for (int gx = x0; gx <= x1; gx++) {
            for (int gz = z0; gz <= z1; gz++) {
                long h = hash(seed, gx, gz, salz);
                int cx = gx * zelle + (int) (einheit(h, 16) * zelle), cz = gz * zelle + (int) (einheit(h, 32) * zelle);
                b.bauen(h, cx, cz);
            }
        }
    }

    private static GenomGelaende gg(UniverseProfile p) {
        return p.gelaende instanceof GenomGelaende g ? g : null;
    }

    // ------------------------------------------------------------------ Kristallwelt

    static void kristall(ChunkAccess c, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos, IntBinaryOperator boden) {
        GenomGelaende g = gg(p);
        if (g == null) return;
        // Kristallsäulen in Bündeln (M11c-02), im Wasser als kleine Kristallinseln (M11c-06)
        raster(c, 44, 16, (h, cx, cz) -> {
            int y = boden.applyAsInt(cx, cz);
            if (y == KEIN) return;
            boolean nass = p.hasFluid() && y < p.fluidLevel;
            int tiefe = nass ? p.fluidLevel - y : 0;
            if (nass && tiefe > 10) return;
            double chance = nass ? 0.45 : Math.min(0.9, p.featureDensity * 38 * g.dekoFeld(cx, cz));
            if (einheit(h, 0) > chance) return;
            saeulenBuendel(c, pos, p.seed ^ h, cx, y, cz, g.farbeBei(cx, cz), nass ? tiefe + 3 : 0, nass ? 0.5 : 1.0);
        }, p.seed, 0x5341454CL);

        // Geoden innen mit Kristallen besetzen, Bodenkristalle in der Farbe der Region
        ChunkPos cp = c.getPos();
        RandomSource rnd = RandomSource.create(UniverseId.mix(p.seed ^ cp.toLong() ^ 0x4745L));
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
                GenomGelaende.Geode[] geoden = g.geodenNahe(x, z);
                for (GenomGelaende.Geode geo : geoden) geodeBesetzen(c, pos, rnd, geo, x, z);
            }
        }
    }

    /** 3 bis 7 Säulen, schräg, mit Spitze; Fuß aus Calcit. {@code mindest} hebt sie aus dem Wasser. */
    private static void saeulenBuendel(ChunkAccess c, BlockPos.MutableBlockPos pos, long h, int cx, int y0, int cz,
                                       Kristallfarbe f, int mindest, double groesse) {
        RandomSource r = RandomSource.create(h);
        int n = 3 + r.nextInt(5);
        for (int i = 0; i < n; i++) {
            double px = cx + (r.nextDouble() - 0.5) * 10 * groesse, pz = cz + (r.nextDouble() - 0.5) * 10 * groesse;
            double rad = (1.2 + r.nextDouble() * 1.7) * (i == 0 ? 1.3 : 1) * Math.max(0.7, groesse);
            int hoehe = Math.max(mindest + 2, (int) ((10 + r.nextDouble() * 30) * (i == 0 ? 1.15 : 0.6 + 0.4 * r.nextDouble()) * groesse));
            double tx = (r.nextDouble() - 0.5) * 0.7, tz = (r.nextDouble() - 0.5) * 0.7;
            saeule(c, pos, px, y0 - 2, pz, rad, hoehe + 2, tx, tz, f, r.nextInt(5));
        }
    }

    private static void saeule(ChunkAccess c, BlockPos.MutableBlockPos pos, double px, int y0, double pz, double rad, int hoehe,
                               double tx, double tz, Kristallfarbe f, int streifen) {
        ChunkPos cp = c.getPos();
        int reich = (int) Math.ceil(rad + Math.abs(tx) * hoehe + Math.abs(tz) * hoehe + 1);
        if (px + reich < cp.getMinBlockX() || px - reich > cp.getMaxBlockX() || pz + reich < cp.getMinBlockZ() || pz - reich > cp.getMaxBlockZ()) return;
        BlockState koerper = f.koerper.defaultBlockState(), akzent = f.akzent.defaultBlockState(), fuss = f.fuss.defaultBlockState();
        for (int i = 0; i < hoehe; i++) {
            double t = i / (double) hoehe;
            double r = t < 0.7 ? rad : rad * (1 - (t - 0.7) / 0.3) + 0.45;
            double ax = px + tx * i, az = pz + tz * i;
            int y = y0 + i;
            for (int x = (int) Math.floor(ax - r); x <= (int) Math.ceil(ax + r); x++) {
                for (int z = (int) Math.floor(az - r); z <= (int) Math.ceil(az + r); z++) {
                    double dx = x + 0.5 - ax, dz = z + 0.5 - az;
                    // sechseckiger Querschnitt
                    double sx = Math.abs(dx), sz = Math.abs(dz);
                    if (Math.max(sx * 0.866 + sz * 0.5, sz) > r) continue;
                    BlockState s = i < 2 ? fuss : t > 0.85 || (i + streifen) % 7 == 0 ? akzent : koerper;
                    setzen(c, pos, x, y, z, s, i < 3);
                }
            }
        }
    }

    private static void geodeBesetzen(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource rnd, GenomGelaende.Geode g, int x, int z) {
        int y0 = (int) Math.floor(g.cy() - g.r()), y1 = (int) Math.ceil(g.cy() + g.r());
        Block cluster = g.farbe().cluster();
        for (int y = y0; y <= y1; y++) {
            if (!luft(c, pos, x, y, z) || !g.innen(x + 0.5, y + 0.5, z + 0.5)) continue;
            boolean unten = fest(c.getBlockState(pos.set(x, y - 1, z))), oben = fest(c.getBlockState(pos.set(x, y + 1, z)));
            if (unten && rnd.nextFloat() < 0.4f) {
                c.setBlockState(pos.set(x, y, z), cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), false);
            } else if (oben && rnd.nextFloat() < 0.3f) {
                c.setBlockState(pos.set(x, y, z), cluster.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN), false);
            }
        }
    }

    /** Der kleine Bodenkristall in der Farbe der Region (M11c-05). */
    static Block bodenkristall(UniverseProfile p, int x, int z) {
        GenomGelaende g = gg(p);
        return g == null ? ModBlocks.FLUXKRISTALL_CLUSTER.get() : g.farbeBei(x, z).cluster();
    }

    // ------------------------------------------------------------------ Niedriggravitation

    static void schwebe(ChunkAccess c, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos) {
        GenomGelaende g = gg(p);
        if (g == null) return;
        ChunkPos cp = c.getPos();
        RandomSource rnd = RandomSource.create(UniverseId.mix(p.seed ^ cp.toLong() ^ 0x5357L));
        int minY = c.getMinBuildHeight(), maxY = minY + c.getHeight() - 1;
        double wasser = p.genom == null ? 0.2 : p.genom.w(dev.riftverse.universe.dichte.Merkmal.WASSER);
        boolean wasserfall = rnd.nextFloat() < 0.05 + 0.12 * wasser;
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
                Unterart u = g.unterartBei(x, z);
                int top = tops[lx][lz];
                if (top != MultiverseChunkGenerator.NO_LAND) {
                    // Teich auf der Seeinsel
                    int teich = g.teichSpiegel(x, z, top);
                    if (teich != KEIN) {
                        for (int y = top + 1; y <= teich; y++) if (luft(c, pos, x, y, z)) c.setBlockState(pos.set(x, y, z), Blocks.WATER.defaultBlockState(), false);
                        if (teich - top <= 2 && rnd.nextFloat() < 0.08f) setzen(c, pos, x, teich + 1, z, Blocks.LILY_PAD.defaultBlockState(), false);
                    } else if (luft(c, pos, x, top + 1, z)) {
                        oberseite(c, p, g, pos, rnd, u, lx, lz, x, top, z);
                    }
                    // Wasserfall ins Nichts (M11c-12): eine Quelle an einer offenen Inselkante
                    if (wasserfall && teich == KEIN && lx > 0 && lx < 15 && lz > 0 && lz < 15 && kante(c, pos, x, top, z)) {
                        c.setBlockState(pos.set(x, top, z), Blocks.WATER.defaultBlockState(), false);
                        c.markPosForPostprocessing(pos.set(x, top, z));
                        wasserfall = false;
                    }
                }
                // Unterseiten: Wurzeln, Ranken, Tropfsteine, Kristalle (M11c-10, je nach Inselart)
                for (int y = maxY - 1; y > minY + 1; y--) {
                    BlockState s = c.getBlockState(pos.set(x, y, z));
                    if (!fest(s) || !luft(c, pos, x, y - 1, z)) continue;
                    unterseite(c, pos, rnd, u, x, y - 1, z);
                    y--;   // nicht unter dem eben Gesetzten weitermachen
                }
            }
        }
    }

    /** Offene Kante: neben der Stelle geht es senkrecht ins Leere. */
    private static boolean kante(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        if (!fest(c.getBlockState(pos.set(x, y - 1, z)))) return false;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = x + d.getStepX(), nz = z + d.getStepZ();
            boolean offen = true;
            for (int k = 0; k <= 6 && offen; k++) offen = luft(c, pos, nx, y - k, nz);
            if (offen) {
                // die anderen Seiten halten das Wasser
                int dicht = 0;
                for (Direction e : Direction.Plane.HORIZONTAL) if (e != d && fest(c.getBlockState(pos.set(x + e.getStepX(), y, z + e.getStepZ())))) dicht++;
                return dicht >= 2;
            }
        }
        return false;
    }

    private static void oberseite(ChunkAccess c, UniverseProfile p, GenomGelaende g, BlockPos.MutableBlockPos pos, RandomSource rnd,
                                  Unterart u, int lx, int lz, int x, int top, int z) {
        float feld = g.feld(x, z), veg = p.plantDensity * feld;
        switch (u) {
            case WALDINSEL -> {
                boolean innen = lx >= 3 && lx <= 12 && lz >= 3 && lz <= 12;
                if (innen && rnd.nextFloat() < 0.045f * feld) {
                    baum(c, pos, rnd, x, top + 1, z);
                } else if (rnd.nextFloat() < veg * 1.5f) {
                    setzen(c, pos, x, top + 1, z, (rnd.nextInt(4) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS).defaultBlockState(), false);
                }
            }
            case FELSINSEL -> {
                if (rnd.nextFloat() < 0.012f && lx > 0 && lx < 15 && lz > 0 && lz < 15) {
                    // Felsbrocken
                    BlockState stein = (rnd.nextBoolean() ? Blocks.COBBLESTONE : Blocks.ANDESITE).defaultBlockState();
                    for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 1; dz++) setzen(c, pos, x + dx, top + 1, z + dz, stein, false);
                    if (rnd.nextBoolean()) setzen(c, pos, x, top + 2, z, Blocks.MOSSY_COBBLESTONE.defaultBlockState(), false);
                } else if (rnd.nextFloat() < veg * 0.4f) {
                    setzen(c, pos, x, top + 1, z, Blocks.MOSS_CARPET.defaultBlockState(), false);
                }
            }
            case KRISTALLINSEL -> {
                if (rnd.nextFloat() < 0.01f && lx > 1 && lx < 14 && lz > 1 && lz < 14) {
                    saeule(c, pos, x + 0.5, top, z + 0.5, 1.2 + rnd.nextDouble(), 5 + rnd.nextInt(9), 0, 0, Kristallfarbe.VIOLETT, rnd.nextInt(5));
                } else if (rnd.nextFloat() < veg * 0.8f) {
                    setzen(c, pos, x, top + 1, z, Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.UP), false);
                }
            }
            default -> {   // Wiese und Seeinsel: Blumen in Feldern
                if (rnd.nextFloat() < veg) {
                    Block b = switch (rnd.nextInt(8)) {
                        case 0 -> Blocks.AZURE_BLUET;
                        case 1 -> Blocks.WHITE_TULIP;
                        case 2 -> Blocks.CORNFLOWER;
                        case 3 -> Blocks.OXEYE_DAISY;
                        default -> Blocks.SHORT_GRASS;
                    };
                    BlockState boden = c.getBlockState(pos.set(x, top, z));
                    if (boden.is(Blocks.GRASS_BLOCK) || boden.is(Blocks.MOSS_BLOCK) || boden.is(Blocks.PODZOL)) {
                        setzen(c, pos, x, top + 1, z, b.defaultBlockState(), false);
                    }
                }
            }
        }
    }

    /** Ein kleiner Baum mit runder Krone (Eiche oder Birke), ganz im Chunk. */
    private static void baum(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource rnd, int x, int y, int z) {
        boolean birke = rnd.nextInt(3) == 0;
        BlockState stamm = (birke ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
        BlockState laub = (birke ? Blocks.BIRCH_LEAVES : rnd.nextInt(4) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.OAK_LEAVES).defaultBlockState();
        int h = 4 + rnd.nextInt(4);
        for (int i = 0; i < h; i++) setzen(c, pos, x, y + i, z, stamm, true);
        int kr = 2 + rnd.nextInt(2);
        for (int dx = -kr; dx <= kr; dx++) {
            for (int dy = -kr; dy <= kr; dy++) {
                for (int dz = -kr; dz <= kr; dz++) {
                    if (dx * dx + dy * dy * 2 + dz * dz > kr * kr + 1) continue;
                    setzen(c, pos, x + dx, y + h - 1 + dy, z + dz, laub, false);
                }
            }
        }
    }

    private static void unterseite(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource rnd, Unterart u, int x, int y, int z) {
        switch (u) {
            case FELSINSEL -> {
                if (rnd.nextFloat() < 0.08f) c.setBlockState(pos.set(x, y, z),
                        Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN), false);
            }
            case KRISTALLINSEL -> {
                if (rnd.nextFloat() < 0.07f) c.setBlockState(pos.set(x, y, z),
                        Blocks.AMETHYST_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN), false);
            }
            case WALDINSEL -> {
                if (rnd.nextFloat() < 0.06f) ranke(c, pos, rnd, x, y, z, 2 + rnd.nextInt(7), 0.25f);
                else if (rnd.nextFloat() < 0.05f) c.setBlockState(pos.set(x, y, z), Blocks.HANGING_ROOTS.defaultBlockState(), false);
            }
            default -> {
                if (rnd.nextFloat() < 0.05f) c.setBlockState(pos.set(x, y, z), Blocks.HANGING_ROOTS.defaultBlockState(), false);
                else if (rnd.nextFloat() < 0.012f) ranke(c, pos, rnd, x, y, z, 1 + rnd.nextInt(4), 0.15f);
            }
        }
    }

    /** Leuchtbeeren-Ranke, die von der Decke hängt. */
    private static void ranke(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource rnd, int x, int y, int z, int laenge, float beeren) {
        for (int i = 0; i < laenge; i++) {
            if (!luft(c, pos, x, y - i, z)) return;
            boolean ende = i == laenge - 1 || !luft(c, pos, x, y - i - 1, z);
            BlockState s = (ende ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                    .setValue(CaveVinesBlock.BERRIES, rnd.nextFloat() < beeren);
            c.setBlockState(pos.set(x, y - i, z), s, false);
            if (ende) return;
        }
    }

    // ------------------------------------------------------------------ Spiegelwelt

    /** Glas- und Kristallsäulen in der Spiegelnaht (M11c-14): hell auf der hellen, getönt auf der dunklen Seite. */
    static void spiegel(ChunkAccess c, UniverseProfile p, BlockPos.MutableBlockPos pos, IntBinaryOperator boden) {
        int achse = Multiverse.cellCenter(p.id.cellX()), mz = Multiverse.cellCenter(p.id.cellZ());
        ChunkPos cp = c.getPos();
        if (achse + 4 < cp.getMinBlockX() || achse - 4 > cp.getMaxBlockX()) return;
        int z0 = Math.floorDiv(cp.getMinBlockZ() - 4, 24), z1 = Math.floorDiv(cp.getMaxBlockZ() + 4, 24);
        for (int gz = z0; gz <= z1; gz++) {
            long h = hash(p.seed, 0, gz, 0x4E414854L);
            int zc = gz * 24 + 4 + (int) (einheit(h, 0) * 16);
            if (Math.abs(zc - mz) <= GenomGelaende.NAHT_FREI) continue;
            int sohle = boden.applyAsInt(achse, zc), rand = boden.applyAsInt(achse + 12, zc);
            if (sohle == KEIN || rand == KEIN) continue;
            int oben = Math.min(Math.max(rand, sohle), sohle + 30) + 6 + (int) (einheit(h, 16) * 30);
            double r = 1.4 + einheit(h, 32) * 1.6;
            for (int y = sohle - 1; y <= oben; y++) {
                double t = (y - sohle) / (double) Math.max(1, oben - sohle);
                double rr = t > 0.85 ? r * (1 - (t - 0.85) / 0.15) + 0.4 : r;
                for (int x = achse - 4; x <= achse + 3; x++) {
                    for (int z = zc - 4; z <= zc + 4; z++) {
                        double dx = x + 0.5 - achse, dz = z + 0.5 - zc;
                        if (dx * dx + dz * dz > rr * rr) continue;
                        boolean dunkel = x >= achse;
                        Block b = y == oben || (y - sohle) % 9 == 8 ? (dunkel ? Blocks.CRYING_OBSIDIAN : Blocks.SEA_LANTERN)
                                : dunkel ? Blocks.TINTED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS;
                        setzen(c, pos, x, y, z, b.defaultBlockState(), y < sohle + 2);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Toxische Welt

    static void toxisch(ChunkAccess c, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos, IntBinaryOperator boden) {
        GenomGelaende g = gg(p);
        if (g == null) return;
        // Riesenpilze in Gruppen (M11c-17), nicht im Toten Wald und nicht im Knochenbecken
        raster(c, 52, 20, (h, cx, cz) -> {
            Unterart u = g.unterartBei(cx, cz);
            if (u == Unterart.TOTWALD || u == Unterart.KNOCHENBECKEN) return;
            double chance = Math.min(0.85, p.featureDensity * 50 * g.dekoFeld(cx, cz) * (u == Unterart.SCHLEIMGROTTEN ? 1.6 : 1));
            if (einheit(h, 0) > chance) return;
            RandomSource r = RandomSource.create(p.seed ^ h);
            int n = 2 + r.nextInt(4);
            for (int i = 0; i < n; i++) {
                int px = cx + r.nextInt(17) - 8, pz = cz + r.nextInt(17) - 8;
                int y = boden.applyAsInt(px, pz);
                if (y == KEIN || p.hasFluid() && y < p.fluidLevel) continue;
                riesenpilz(c, pos, r, px, y + 1, pz, i == 0 ? 1.0 : 0.55 + 0.4 * r.nextDouble());
            }
        }, p.seed, 0x50494C5AL);
        // Giftschlote (M11c-18)
        raster(c, 96, 12, (h, cx, cz) -> {
            if (einheit(h, 0) > 0.35 || g.unterartBei(cx, cz) == Unterart.KNOCHENBECKEN) return;
            int y = boden.applyAsInt(cx, cz);
            if (y == KEIN || p.hasFluid() && y < p.fluidLevel) return;
            schlot(c, pos, RandomSource.create(p.seed ^ h), cx, y, cz);
        }, p.seed, 0x53434854L);
        // Riesenskelette im Knochenbecken (M11c-21)
        raster(c, 120, 40, (h, cx, cz) -> {
            if (einheit(h, 0) > 0.6 || g.unterartBei(cx, cz) != Unterart.KNOCHENBECKEN) return;
            int y = boden.applyAsInt(cx, cz);
            if (y == KEIN || p.hasFluid() && y < p.fluidLevel) return;
            skelett(c, pos, RandomSource.create(p.seed ^ h), cx, y, cz);
        }, p.seed, 0x534B454CL);

        // Spaltenweise: Toter Wald, Knochenbecken, Schleimgrotten, leuchtende Seeböden
        ChunkPos cp = c.getPos();
        RandomSource rnd = RandomSource.create(UniverseId.mix(p.seed ^ cp.toLong() ^ 0x544FL));
        int minY = c.getMinBuildHeight();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz, top = tops[lx][lz];
                if (top == MultiverseChunkGenerator.NO_LAND) continue;
                Unterart u = g.unterartBei(x, z);
                boolean nass = p.hasFluid() && top < p.fluidLevel;
                if (nass) {
                    // Leuchtende Stellen im Säuresee (statt Blasen, die es in Säure nicht gibt)
                    if (rnd.nextFloat() < 0.012f) c.setBlockState(pos.set(x, top, z), Blocks.VERDANT_FROGLIGHT.defaultBlockState(), false);
                    continue;
                }
                boolean frei = luft(c, pos, x, top + 1, z);
                switch (u) {
                    case TOTWALD -> {
                        float feld = g.feld(x, z);
                        boolean innen = lx >= 2 && lx <= 13 && lz >= 2 && lz <= 13;
                        if (frei && innen && rnd.nextFloat() < 0.035f * feld) {
                            toterBaum(c, pos, rnd, x, top + 1, z);
                        } else if (frei && rnd.nextFloat() < 0.006f) {
                            stamm(c, pos, rnd, x, top + 1, z);
                        } else if (frei && rnd.nextFloat() < 0.03f * feld) {
                            setzen(c, pos, x, top + 1, z, Blocks.DEAD_BUSH.defaultBlockState(), false);
                        }
                    }
                    case KNOCHENBECKEN -> {
                        if (frei && rnd.nextFloat() < 0.004f) {
                            setzen(c, pos, x, top + 1, z, Blocks.BONE_BLOCK.defaultBlockState()
                                    .setValue(RotatedPillarBlock.AXIS, rnd.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z), false);
                        } else if (frei && rnd.nextFloat() < 0.01f) {
                            setzen(c, pos, x, top + 1, z, Blocks.DEAD_BUSH.defaultBlockState(), false);
                        }
                    }
                    case SCHLEIMGROTTEN -> {
                        if (frei && rnd.nextFloat() < 0.08f) setzen(c, pos, x, top + 1, z, Blocks.MOSS_CARPET.defaultBlockState(), false);
                        // Unterseiten der Überhänge: Ranken, Flechten, Schleim (M11c-22)
                        for (int y = top - 1; y > minY + 4; y--) {
                            BlockState s = c.getBlockState(pos.set(x, y, z));
                            if (!fest(s) || !luft(c, pos, x, y - 1, z)) continue;
                            float w = rnd.nextFloat();
                            if (w < 0.07f) ranke(c, pos, rnd, x, y - 1, z, 1 + rnd.nextInt(6), 0.35f);
                            else if (w < 0.17f) c.setBlockState(pos.set(x, y - 1, z), Blocks.GLOW_LICHEN.defaultBlockState().setValue(PipeBlock.UP, true), false);
                            else if (w < 0.185f) c.setBlockState(pos.set(x, y, z), Blocks.SLIME_BLOCK.defaultBlockState(), false);
                            y--;
                        }
                    }
                    default -> { }
                }
            }
        }
    }

    private static void riesenpilz(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource r, int x, int y, int z, double groesse) {
        int h = (int) ((8 + r.nextInt(18)) * groesse) + 3;
        int kr = (int) Math.round((3.5 + r.nextDouble() * 4.5) * Math.max(0.6, groesse));
        Block hut = switch (r.nextInt(5)) {
            case 0 -> Blocks.RED_MUSHROOM_BLOCK;
            case 1 -> Blocks.BROWN_MUSHROOM_BLOCK;
            default -> Blocks.WARPED_WART_BLOCK;
        };
        BlockState stiel = Blocks.MUSHROOM_STEM.defaultBlockState();
        boolean dick = h > 14;
        double bx = (r.nextDouble() - 0.5) * 0.3, bz = (r.nextDouble() - 0.5) * 0.3;
        int sx = x, sz = z;
        for (int i = 0; i < h; i++) {
            sx = x + (int) Math.round(bx * i);
            sz = z + (int) Math.round(bz * i);
            setzen(c, pos, sx, y + i, sz, stiel, true);
            if (dick) {
                setzen(c, pos, sx + 1, y + i, sz, stiel, true);
                setzen(c, pos, sx, y + i, sz + 1, stiel, true);
                setzen(c, pos, sx + 1, y + i, sz + 1, stiel, true);
            }
        }
        int top = y + h;
        for (int dx = -kr; dx <= kr + 1; dx++) {
            for (int dz = -kr; dz <= kr + 1; dz++) {
                double d = Math.sqrt((dx - 0.5) * (dx - 0.5) + (dz - 0.5) * (dz - 0.5)) / (kr + 0.5);
                if (d > 1) continue;
                int dicke = d < 0.6 ? 2 : 1;
                int yy = top - (int) Math.round(d * d * kr * 0.7);
                for (int k = 0; k < dicke; k++) setzen(c, pos, sx + dx, yy - k, sz + dz, hut.defaultBlockState(), false);
                // Leuchtpunkte unter dem Hut
                if (d > 0.35 && d < 0.85 && ((dx * 7 + dz * 13) & 7) == 0) setzen(c, pos, sx + dx, yy - dicke, sz + dz, Blocks.SHROOMLIGHT.defaultBlockState(), false);
            }
        }
    }

    /** Schlot aus Basalt mit Signalfeuer im Inneren und Säurepfützen drumherum. */
    private static void schlot(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource r, int x, int y, int z) {
        int h = 5 + r.nextInt(7);
        double r0 = 3.2 + r.nextDouble() * 1.5;
        for (int i = -1; i <= h; i++) {
            double rr = r0 * (1 - Math.max(0, i) / (double) (h + 2)) + 0.6;
            for (int dx = -5; dx <= 5; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > rr) continue;
                    boolean kern = d < 1.0 && i >= 0;
                    Block b = kern ? Blocks.AIR : ((dx * 3 + dz * 5 + i) & 3) == 0 ? Blocks.BLACKSTONE : Blocks.BASALT;
                    setzen(c, pos, x + dx, y + i, z + dz, b.defaultBlockState(), true);
                }
            }
        }
        setzen(c, pos, x, y - 1, z, Blocks.HAY_BLOCK.defaultBlockState(), true);
        setzen(c, pos, x, y, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true), true);
        // Säurepfützen im Ring um den Schlot
        BlockState saeure = ModBlocks.SAEURE.get().defaultBlockState();
        for (int k = 0; k < 10; k++) {
            double w = r.nextDouble() * Math.PI * 2, d = 5.5 + r.nextDouble() * 4;
            int px = x + (int) Math.round(Math.cos(w) * d), pz = z + (int) Math.round(Math.sin(w) * d);
            ChunkPos cp = c.getPos();
            if (px >> 4 != cp.x || pz >> 4 != cp.z || (px & 15) == 0 || (px & 15) == 15 || (pz & 15) == 0 || (pz & 15) == 15) continue;
            int top = oberste(c, pos, px, pz, y + 6, y - 6);
            if (top == KEIN) continue;
            boolean dicht = fest(c.getBlockState(pos.set(px, top - 1, pz)));
            for (Direction d2 : Direction.Plane.HORIZONTAL) dicht &= fest(c.getBlockState(pos.set(px + d2.getStepX(), top, pz + d2.getStepZ())));
            if (dicht) {
                c.setBlockState(pos.set(px, top, pz), saeure, false);
                if (luft(c, pos, px, top + 1, pz) || c.getBlockState(pos).canBeReplaced()) c.setBlockState(pos.set(px, top + 1, pz), Blocks.AIR.defaultBlockState(), false);
            }
        }
    }

    private static int oberste(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int z, int von, int bis) {
        for (int y = von; y >= bis; y--) if (fest(c.getBlockState(pos.set(x, y, z)))) return y;
        return KEIN;
    }

    /** Halb vergrabenes Riesenskelett: Wirbelsäule, Rippenbögen, Schädel. */
    private static void skelett(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource r, int x, int y, int z) {
        double w = r.nextDouble() * Math.PI;
        double ux = Math.cos(w), uz = Math.sin(w);
        int laenge = 20 + r.nextInt(17);
        Direction.Axis achse = Math.abs(ux) > Math.abs(uz) ? Direction.Axis.X : Direction.Axis.Z;
        BlockState knochen = Blocks.BONE_BLOCK.defaultBlockState(), laengs = knochen.setValue(RotatedPillarBlock.AXIS, achse);
        double ox = x - ux * laenge / 2.0, oz = z - uz * laenge / 2.0;
        for (int i = 0; i <= laenge; i++) {
            double t = i / (double) laenge;
            double sx = ox + ux * i, sz = oz + uz * i;
            int sy = y - 1 + (int) Math.round(Math.sin(t * Math.PI) * 2);
            setzen(c, pos, (int) Math.floor(sx), sy, (int) Math.floor(sz), laengs, true);
            // Rippen im vorderen Teil, nach hinten kleiner
            if (i % 3 == 0 && t > 0.15 && t < 0.7) {
                double rr = 7 * (1 - (t - 0.15) * 0.9);
                for (int k = 0; k <= 24; k++) {
                    double a = Math.PI * k / 24.0;
                    double q = Math.cos(a) * rr, hy = Math.sin(a) * rr * 0.85;
                    int rx = (int) Math.floor(sx - uz * q), rz = (int) Math.floor(sz + ux * q);
                    setzen(c, pos, rx, sy + (int) Math.round(hy), rz, knochen, true);
                }
            }
        }
        // Schädel am vorderen Ende
        double kx = ox + ux * (laenge + 3), kz = oz + uz * (laenge + 3);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -1; dy <= 3; dy++) {
                for (int dz = -3; dz <= 3; dz++) {
                    double d = dx * dx / 9.0 + (dy - 1) * (dy - 1) / 4.0 + dz * dz / 9.0;
                    if (d > 1) continue;
                    int bx = (int) Math.floor(kx) + dx, bz = (int) Math.floor(kz) + dz;
                    boolean auge = dy == 2 && d > 0.45 && Math.abs(dx * uz - dz * ux) > 1.2 && dx * ux + dz * uz > 1;
                    boolean hohl = d < 0.45;
                    setzen(c, pos, bx, y - 1 + dy, bz, (auge || hohl ? Blocks.AIR : Blocks.BONE_BLOCK).defaultBlockState(), true);
                }
            }
        }
    }

    private static void toterBaum(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource r, int x, int y, int z) {
        BlockState holz = (r.nextBoolean() ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_LOG).defaultBlockState();
        int h = 5 + r.nextInt(7);
        for (int i = 0; i < h; i++) setzen(c, pos, x, y + i, z, holz, true);
        for (int b = 0; b < 2 + r.nextInt(2); b++) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int by = y + h / 2 + r.nextInt(Math.max(1, h / 2));
            BlockState ast = holz.setValue(RotatedPillarBlock.AXIS, d.getAxis());
            for (int k = 1; k <= 1 + r.nextInt(2); k++) setzen(c, pos, x + d.getStepX() * k, by, z + d.getStepZ() * k, ast, false);
        }
    }

    /** Umgestürzter Stamm, ganz im Chunk. */
    private static void stamm(ChunkAccess c, BlockPos.MutableBlockPos pos, RandomSource r, int x, int y, int z) {
        boolean langX = r.nextBoolean();
        int len = 3 + r.nextInt(5);
        BlockState holz = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, langX ? Direction.Axis.X : Direction.Axis.Z);
        ChunkPos cp = c.getPos();
        for (int i = 0; i < len; i++) {
            int px = langX ? x + i : x, pz = langX ? z : z + i;
            if (px > cp.getMaxBlockX() || pz > cp.getMaxBlockZ()) return;
            if (!luft(c, pos, px, y, pz) || luft(c, pos, px, y - 1, pz)) return;
            c.setBlockState(pos.set(px, y, pz), holz, false);
            if (r.nextFloat() < 0.3f) setzen(c, pos, px, y + 1, pz, Blocks.BROWN_MUSHROOM.defaultBlockState(), false);
        }
    }
}
