package dev.riftverse.universe.lumora;

import dev.riftverse.registry.ModLumora;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Deko von Lumora (Meilenstein 12a). Alles, was über Chunkgrenzen reicht (Wasserfälle, Lianen, Bäume, Wunderorte),
 * hängt nur an der Stelle in der Welt; jeder Chunk setzt seinen Teil.
 * <ol>
 *     <li>Wasserfälle (M12-05): Quellteich auf dem Berg, Rinne zum Rand, eine Säule aus Fallwasser bis
 *     {@link LumoraGelaende#GISCHT_Y}, dort eine Gischtwolke; unten am Boden das Becken mit feiner Gischt.</li>
 *     <li>Unter den Bergen (M12-04): Wurzeln, Lichtlianen bis 80 Blöcke lang, Luftknollen.</li>
 *     <li>Die Lichtliane am Aussichtsfelsen, an der man von der Ankunft hinunterklettert.</li>
 * </ol>
 */
public final class LumoraBau {
    private LumoraBau() {
    }

    public static void gestalten(ChunkAccess chunk, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos) {
        if (!(p.gelaende instanceof LumoraGelaende g)) return;
        ChunkPos cp = chunk.getPos();
        RandomSource r = RandomSource.create(UniverseId.mix(p.seed ^ cp.toLong() ^ 0x4C554D4FL));
        for (LumoraGelaende.Fall f : g.faelle()) wasserfall(chunk, g, f, pos);
        unterseiten(chunk, g, pos);
        felsLiane(chunk, g, pos);
        LumoraPflanzen.pflanzen(chunk, p, g, tops, pos, r);
    }

    // ------------------------------------------------------------------ Hilfen

    static boolean drin(ChunkAccess c, int x, int z) {
        ChunkPos cp = c.getPos();
        return x >= cp.getMinBlockX() && x <= cp.getMaxBlockX() && z >= cp.getMinBlockZ() && z <= cp.getMaxBlockZ();
    }

    static void setzen(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, BlockState s) {
        if (!drin(c, x, z) || y <= c.getMinBuildHeight() || y >= c.getMaxBuildHeight()) return;
        c.setBlockState(pos.set(x, y, z), s, false);
    }

    static boolean frei(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        if (!drin(c, x, z) || y <= c.getMinBuildHeight() || y >= c.getMaxBuildHeight()) return false;
        BlockState s = c.getBlockState(pos.set(x, y, z));
        return s.isAir() || s.canBeReplaced();
    }

    static BlockState zustand(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        return c.getBlockState(pos.set(x, y, z));
    }

    // ------------------------------------------------------------------ Wasserfälle

    private static void wasserfall(ChunkAccess c, LumoraGelaende g, LumoraGelaende.Fall f, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        int reich = (int) LumoraGelaende.GISCHT_R + 8;
        if (f.x() + reich < cp.getMinBlockX() || f.x() - reich > cp.getMaxBlockX()
                || f.z() + reich < cp.getMinBlockZ() || f.z() - reich > cp.getMaxBlockZ()) {
            // Quellteich und Rinne liegen nahe der Säule, die Gischt am Boden im Gischt-Halbmesser: alles weiter weg
            return;
        }
        BlockState wasser = Blocks.WATER.defaultBlockState(), fall = ModLumora.FALLWASSER.get().defaultBlockState();
        BlockState gischt = ModLumora.GISCHT.get().defaultBlockState(), rand = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        int spiegel = f.oben() - 1;
        double breite = f.gross() ? 1.5 : 0.8;
        int b = (int) Math.ceil(breite);

        // Quellteich: Halbmesser 3,5 um die Quelle, mit einem festen Rand bis zum Wasserspiegel
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                int x = f.ix() + dx, z = f.iz() + dz;
                if (!drin(c, x, z)) continue;
                double d = Math.hypot(dx, dz);
                if (d <= 3.6) {
                    for (int y = spiegel + 1; y <= spiegel + 12; y++) setzen(c, pos, x, y, z, Blocks.AIR.defaultBlockState());
                    setzen(c, pos, x, spiegel, z, wasser);
                    setzen(c, pos, x, spiegel - 1, z, d < 2 ? wasser : rand);
                    setzen(c, pos, x, spiegel - 2, z, Blocks.GRAVEL.defaultBlockState());
                } else if (d <= 5.8) {
                    for (int y = spiegel - 2; y <= spiegel; y++) {
                        if (frei(c, pos, x, y, z) || zustand(c, pos, x, y, z).is(Blocks.WATER)) setzen(c, pos, x, y, z, rand);
                    }
                }
            }
        }
        // Rinne vom Teich bis über die Säule, eine Lage Fallwasser auf Höhe des Wasserspiegels
        double ex = f.x() - f.ix(), ez = f.z() - f.iz(), len = Math.hypot(ex, ez);
        for (double s = 2.5; s <= len; s += 0.5) {
            int x = (int) Math.round(f.ix() + ex / len * s), z = (int) Math.round(f.iz() + ez / len * s);
            for (int dx = -b; dx <= b; dx++) {
                for (int dz = -b; dz <= b; dz++) {
                    if (dx * dx + dz * dz > breite * breite) continue;
                    setzen(c, pos, x + dx, spiegel, z + dz, fall);
                    for (int y = spiegel + 1; y <= spiegel + 6; y++) {
                        if (!zustand(c, pos, x + dx, y, z + dz).is(fall.getBlock())) setzen(c, pos, x + dx, y, z + dz, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Die fallende Säule
        for (int dx = -b; dx <= b; dx++) {
            for (int dz = -b; dz <= b; dz++) {
                if (dx * dx + dz * dz > breite * breite) continue;
                int x = f.x() + dx, z = f.z() + dz;
                if (!drin(c, x, z)) continue;
                for (int y = spiegel; y >= LumoraGelaende.GISCHT_Y; y--) {
                    if (frei(c, pos, x, y, z)) setzen(c, pos, x, y, z, fall);
                }
            }
        }
        // Gischtwolke am Ende der Säule (ein lockeres Raster, damit die Partikel aus jeder Richtung kommen)
        int gr = f.gross() ? 5 : 3;
        for (int dx = -gr; dx <= gr; dx += 2) {
            for (int dz = -gr; dz <= gr; dz += 2) {
                if (dx * dx + dz * dz > gr * gr + 1) continue;
                for (int y = LumoraGelaende.GISCHT_Y - 3; y <= LumoraGelaende.GISCHT_Y + 4; y += 2) {
                    int x = f.x() + dx, z = f.z() + dz;
                    if (frei(c, pos, x, y, z) && !zustand(c, pos, x, y, z).is(fall.getBlock())) setzen(c, pos, x, y, z, gischt);
                }
            }
        }
        // Feine Gischt über dem Becken am Boden
        if (f.gross()) {
            for (int dx = -8; dx <= 8; dx += 4) {
                for (int dz = -8; dz <= 8; dz += 4) {
                    int x = f.x() + dx, z = f.z() + dz;
                    if (!drin(c, x, z)) continue;
                    int boden = (int) Math.floor(Math.max(g.bodenHoehe(x, z), LumoraGelaende.WASSER));
                    for (int y = boden + 2; y <= boden + 5; y += 3) {
                        if (frei(c, pos, x, y, z)) setzen(c, pos, x, y, z, gischt);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ Unterseiten der Berge

    private static void unterseiten(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        if (!g.bergNahe(cp.getMinBlockX() + 8, cp.getMinBlockZ() + 8, 24)) return;
        BlockState liane = ModLumora.LICHTLIANE.get().defaultBlockState(), spitze = ModLumora.LICHTLIANE_SPITZE.get().defaultBlockState();
        BlockState wurzel = Blocks.MANGROVE_ROOTS.defaultBlockState(), haar = Blocks.HANGING_ROOTS.defaultBlockState();
        BlockState knolle = ModLumora.LUFTKNOLLE.get().defaultBlockState();
        int oben = Math.min(c.getMaxBuildHeight() - 1, 470);
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
                boolean festOben = false;
                for (int y = oben; y >= LumoraGelaende.BERG_Y - 30; y--) {
                    BlockState s = zustand(c, pos, x, y, z);
                    boolean fest = !s.isAir() && !s.is(ModLumora.FALLWASSER.get()) && !s.is(ModLumora.GISCHT.get()) && !s.is(Blocks.WATER);
                    if (festOben && !fest && s.isAir()) {
                        // Unterseite bei y + 1
                        long h = LumoraGelaende.hash(x, z, 0x554E5445L + y);
                        double w = LumoraGelaende.einheit(h, 0);
                        if (w < 0.045) {
                            // Lichtliane: meist 6 bis 30 Blöcke, selten bis 80
                            double u = LumoraGelaende.einheit(h, 16);
                            int laenge = 6 + (int) (u * u * u * 74);
                            int wur = LumoraGelaende.einheit(h, 32) < 0.4 ? 1 + (int) (LumoraGelaende.einheit(h, 40) * 4) : 0;
                            haengen(c, pos, x, y, z, wur, wurzel, laenge, liane, spitze);
                        } else if (w < 0.075) {
                            haengen(c, pos, x, y, z, 1 + (int) (LumoraGelaende.einheit(h, 16) * 9), wurzel, 0, liane, spitze);
                            int u = y - 1 - (int) (LumoraGelaende.einheit(h, 16) * 9);
                            if (frei(c, pos, x, u, z)) setzen(c, pos, x, u, z, haar);
                        } else if (w < 0.12) {
                            setzen(c, pos, x, y, z, haar);
                        } else if (w < 0.128) {
                            setzen(c, pos, x, y, z, knolle);
                        }
                    }
                    festOben = fest;
                }
            }
        }
    }

    /** Hängt erst {@code wurzeln} Wurzelblöcke, dann eine Liane der Länge {@code laenge} an die Unterseite über y. */
    private static void haengen(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, int wurzeln, BlockState wurzel,
                                int laenge, BlockState liane, BlockState spitze) {
        int yy = y;
        for (int i = 0; i < wurzeln && frei(c, pos, x, yy, z); i++, yy--) setzen(c, pos, x, yy, z, wurzel);
        int gesetzt = 0;
        for (int i = 0; i < laenge && frei(c, pos, x, yy, z); i++, yy--) {
            setzen(c, pos, x, yy, z, liane);
            gesetzt++;
        }
        if (gesetzt > 0) setzen(c, pos, x, yy + 1, z, spitze);
    }

    // ------------------------------------------------------------------ Aussichtsfelsen

    private static void felsLiane(ChunkAccess c, LumoraGelaende g, BlockPos.MutableBlockPos pos) {
        int ax = g.ankunftX(), az = g.ankunftZ();
        int lx = ax + LumoraGelaende.LIANE_DX;
        if (!drin(c, lx, az) && !drin(c, ax, az) && !drin(c, lx + 4, az)) return;
        BlockState lippe = Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        // Überhang von der Felskante bis über die Liane
        for (int x = ax - 7; x >= lx; x--) {
            if (frei(c, pos, x, LumoraGelaende.FELS_Y, az)) setzen(c, pos, x, LumoraGelaende.FELS_Y, az, lippe);
        }
        if (!drin(c, lx, az)) return;
        int boden = (int) Math.floor(g.bodenHoehe(lx, az));
        BlockState liane = ModLumora.LICHTLIANE.get().defaultBlockState(), spitze = ModLumora.LICHTLIANE_SPITZE.get().defaultBlockState();
        for (int y = LumoraGelaende.FELS_Y - 1; y > boden + 1; y--) {
            if (!frei(c, pos, lx, y, az)) break;
            setzen(c, pos, lx, y, az, y == boden + 2 ? spitze : liane);
        }
    }
}
