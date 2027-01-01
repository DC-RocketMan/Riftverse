package dev.riftverse.universe.weite;

import dev.riftverse.registry.ModWeite;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.WeitePlan.Gerippe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Gestaltet die Doppelsonnen-Wüste (Meilenstein 14b): Wurmgerippe, verglaster Sand, trockene Büsche und einzelne Knochen. */
public final class WuestenBau {
    private WuestenBau() {
    }

    public static void gestalten(ChunkAccess chunk, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos) {
        if (!(p.gelaende instanceof GenomGelaende g) || g.plan() == null) return;
        WeitePlan plan = g.plan();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        RandomSource rnd = RandomSource.create(UniverseId.mix(p.seed ^ chunk.getPos().toLong() ^ 0x5755455354L));
        Setzer z = new Setzer(chunk, pos, rnd);
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int top = tops[lx][lz];
                float w = rnd.nextFloat();
                if (top == Integer.MIN_VALUE || w > 0.006f) continue;
                int x = x0 + lx, zz = z0 + lz;
                BlockState b = z.bei(x, top, zz);
                boolean sand = b.is(Blocks.SAND) || b.is(Blocks.RED_SAND);
                if (sand && w < 0.0026f) z.frei(x, top + 1, zz, Blocks.DEAD_BUSH.defaultBlockState());
                else if (sand && w < 0.003f) z.frei(x, top + 1, zz, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, rnd.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
        for (int[] b : plan.blitzglas(x0, z0, x0 + 15, z0 + 15)) blitzglas(z, g, b[0], b[1]);
        for (Gerippe k : plan.gerippe(x0, z0, x0 + 15, z0 + 15)) gerippe(z, g, k);
    }

    private static int oben(GenomGelaende g, int x, int z) {
        return (int) Math.ceil(g.bodenHoehe(x, z)) - 1;
    }

    /** Wo ein Blitz in den Sand geschlagen hat: eine krumme Röhre aus Sonnenglas, die zum Teil herausschaut. */
    private static void blitzglas(Setzer z, GenomGelaende g, int x, int zz) {
        int y = oben(g, x, zz);
        if (!Double.isNaN(g.felsOben(x, zz))) return;
        BlockState glas = ModWeite.SONNENGLAS.get().defaultBlockState();
        long h = UniverseId.mix(x * 341873128712L ^ zz * 132897987541L);
        int qx = x, qz = zz;
        for (int i = 2; i >= -5; i--) {
            z.set(qx, y + i, qz, glas);
            int r = (int) (h & 7);
            h = UniverseId.mix(h);
            if (r < 2) qx += r * 2 - 1;
            else if (r < 4) qz += r * 2 - 5;
            z.set(qx, y + i, qz, glas);
            // Zweige
            if (i == 0 || i == -3) {
                int dx = (int) (h & 1) * 2 - 1, dz = (int) (h >>> 1 & 1) * 2 - 1;
                z.set(qx + dx, y + i, qz, glas);
                z.set(qx + dx, y + i - 1, qz + dz, glas);
            }
        }
    }

    /** Rippenbögen in einer Reihe, das Maul vorn als Ring mit Zähnen; die Hälfte steckt im Sand. */
    private static void gerippe(Setzer z, GenomGelaende g, Gerippe k) {
        double c = Math.cos(k.winkel()), s = Math.sin(k.winkel());
        int n = k.rippen();
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n, lang = (i - n / 2.0) * 4.6;
            // leicht gebogen und nach hinten dünner
            double bogen = 5 * Math.sin(t * Math.PI);
            double mx = k.x() + c * lang - s * bogen, mz = k.z() + s * lang + c * bogen;
            double r = k.radius() * (i == n ? 1.25 : 0.45 + 0.6 * Math.sin(Math.min(1, t * 1.15 + 0.1) * Math.PI * 0.62));
            int fuss = oben(g, (int) Math.round(mx), (int) Math.round(mz)) - (int) Math.round(r * 0.35);
            long h = UniverseId.mix(k.seed() ^ i * 77L);
            boolean kopf = i == n;
            double von = kopf ? 0 : (h & 7) == 0 ? 0.35 * Math.PI : 0, bis = kopf ? Math.PI * 2 : (h >>> 3 & 7) == 0 ? 0.6 * Math.PI : Math.PI;
            for (double w = von; w <= bis; w += 0.5 / r) {
                double q = Math.cos(w) * r, hoch = Math.sin(w) * r * (kopf ? 1 : 1.25);
                int x = (int) Math.round(mx - s * q), y = fuss + (int) Math.round(hoch + (kopf ? r * 0.55 : 0)), zz = (int) Math.round(mz + c * q);
                Direction.Axis a = Math.abs(Math.cos(w)) > 0.72 ? Direction.Axis.Y : Math.abs(s) > Math.abs(c) ? Direction.Axis.X : Direction.Axis.Z;
                z.set(x, y, zz, knochen(a));
                if (kopf) {
                    // zweiter Ring dahinter und Zähne nach innen
                    z.set((int) Math.round(mx - s * q - c), y, (int) Math.round(mz + c * q - s), knochen(a));
                    if (Math.floorMod((int) Math.round(w / (Math.PI / 7)), 2) == 0) {
                        double f = 0.72;
                        z.set((int) Math.round(mx - s * q * f + c), fuss + (int) Math.round(hoch * f + r * 0.55), (int) Math.round(mz + c * q * f + s), knochen(a));
                    }
                }
            }
            // Wirbel zwischen den Rippen
            if (i < n && (h >>> 6 & 7) != 0) for (int q = 0; q < 5; q++) {
                int y = fuss + (int) Math.round(r * 1.25);
                z.set((int) Math.round(mx + c * q), y, (int) Math.round(mz + s * q), knochen(Math.abs(c) > Math.abs(s) ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
    }

    private static BlockState knochen(Direction.Axis a) {
        return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }
}
