package dev.riftverse.universe.weite;

import dev.riftverse.land.Duenensand;
import dev.riftverse.land.Landpflanze;
import dev.riftverse.land.Schicht;
import dev.riftverse.registry.ModLand;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.WeitePlan.Gerippe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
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
        Landschaft l = g.landschaft();
        WeitePlan.Oase oase = plan.oaseBei(x0 + 8, z0 + 8, 34);
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int top = tops[lx][lz];
                float w = rnd.nextFloat(), q = rnd.nextFloat();
                if (top == Integer.MIN_VALUE) continue;
                int x = x0 + lx, zz = z0 + lz;
                BlockState b = z.bei(x, top, zz);
                boolean sand = b.is(ModLand.DUENENSAND.get()) || b.is(ModLand.SANDWEHE.get());
                if (!sand) continue;
                if (oase != null) {
                    double d = Math.hypot(x - oase.x(), zz - oase.z()) - oase.r();
                    if (top < oase.y() && d < 4) {
                        // Teich: Lehm am Grund, Wasser bis zum Spiegel
                        z.set(x, top, zz, q < 0.3f ? Blocks.CLAY.defaultBlockState() : Blocks.SAND.defaultBlockState());
                        for (int y = top + 1; y <= oase.y(); y++) z.set(x, y, zz, Blocks.WATER.defaultBlockState());
                        if (top + 1 == oase.y() && q > 0.9f) z.frei(x, oase.y() + 1, zz, Blocks.LILY_PAD.defaultBlockState());
                        continue;
                    }
                    if (d < 7 + 5 * l.flecken(x, zz, 15)) {
                        z.set(x, top, zz, Blocks.GRASS_BLOCK.defaultBlockState());
                        if (d < 3 && q < 0.28f && top == oase.y()) for (int i = 1; i <= 1 + (int) (w * 3); i++) z.set(x, top + i, zz, Blocks.SUGAR_CANE.defaultBlockState());
                        else if (w < 0.55f) z.set(x, top + 1, zz, ModLand.KURZGRAS.get().defaultBlockState());
                        else if (w < 0.68f) z.set(x, top + 1, zz, ModLand.AGAVE.get().defaultBlockState());
                        continue;
                    }
                }
                double agave = 0, strauch = 0.0006, tot = 0.0012;
                switch (l.ort(x, zz)) {
                    case WADI -> {
                        double bett = l.bettAbstand(x, zz), ufer = bett > 9 && bett < 46 ? 1 : 0.15, f = Math.max(0, l.flecken(x, zz, 27) + 0.25);
                        agave = 0.085 * ufer * f;
                        strauch = 0.075 * ufer * f + 0.004;
                    }
                    case SCHLUCHT -> strauch = 0.006;
                    case ROTE_EBENE -> strauch = 0.0025;
                    default -> {
                    }
                }
                Landpflanze was = w < agave ? ModLand.AGAVE.get() : w < agave + strauch ? ModLand.SILBERSTRAUCH.get() : null;
                if (was != null) z.frei(x, top + 1, zz, was.defaultBlockState().setValue(Schicht.TIEF, Schicht.tief(b)));
                else if (w < agave + strauch + tot) {
                    z.set(x, top, zz, Duenensand.an(x, zz));
                    z.frei(x, top + 1, zz, q < 0.97f ? Blocks.DEAD_BUSH.defaultBlockState()
                            : Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, rnd.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z));
                }
            }
        }
        for (WeitePlan.Brocken b : plan.brocken(x0, z0, x0 + 15, z0 + 15))
            SteppenBau.brocken(z, b, ModLand.CANYONFELS_HELL.get().defaultBlockState(), ModLand.CANYONFELS.get().defaultBlockState());
        for (int[] b : plan.palmen(x0, z0, x0 + 15, z0 + 15)) palme(z, b[0], (int) Math.ceil(plan.sand(b[0], b[1])) - 1, b[1], b[2]);
        for (int[] b : plan.blitzglas(x0, z0, x0 + 15, z0 + 15)) blitzglas(z, g, b[0], b[1]);
        for (Gerippe k : plan.gerippe(x0, z0, x0 + 15, z0 + 15)) gerippe(z, g, k);
    }

    /** Dattelpalme: schlanker, leicht geneigter Stamm, darüber ein Kranz aus überhängenden Wedeln. */
    private static void palme(Setzer z, int x, int y, int zz, int hoch) {
        long h = UniverseId.mix(x * 341873128712L ^ zz * 132897987541L);
        BlockState stamm = ModLand.DATTELSTAMM.get().defaultBlockState(), laub = ModLand.DATTELLAUB.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        double nx = ((h & 255) / 255.0 - 0.5) * 3.4, nz = ((h >>> 8 & 255) / 255.0 - 0.5) * 3.4;
        z.set(x, y, zz, Duenensand.an(x, zz));
        int ox = x, oz = zz;
        for (int i = 1; i <= hoch; i++) {
            double t = (double) i / hoch;
            ox = x + (int) Math.round(nx * t * t);
            oz = zz + (int) Math.round(nz * t * t);
            z.set(ox, y + i, oz, stamm);
        }
        int o = y + hoch + 1;
        z.set(ox, o, oz, laub);
        int wedel = 8;
        for (int i = 0; i < wedel; i++) {
            double w = (i + (h >>> 16 & 255) / 255.0) * Math.PI * 2 / wedel;
            int lang = 3 + (int) (h >>> 24 + i & 1);
            for (int k = 1; k <= lang; k++) {
                int yy = o + (k == 1 ? 0 : k == 2 ? 0 : k == 3 ? -1 : -2);
                z.frei(ox + (int) Math.round(Math.cos(w) * k), yy, oz + (int) Math.round(Math.sin(w) * k), laub);
            }
        }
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
