package dev.riftverse.universe.weite;

import dev.riftverse.Riftverse;
import dev.riftverse.land.Schicht;
import dev.riftverse.registry.ModLand;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.steppe.Windgras;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.WeitePlan.Baum;
import dev.riftverse.universe.weite.WeitePlan.Jurte;
import dev.riftverse.universe.weite.WeitePlan.Platz;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.loot.LootTable;

/** Gestaltet die Steppe (Meilenstein 14b): Windgras, Blumen, Schilf, einzelne Bäume, Steinkreise und Lager aus Jurten. */
public final class SteppenBau {
    public static final ResourceKey<LootTable> KISTE_JURTE = ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/jurte"));
    public static final ResourceKey<LootTable> KISTE_VERLASSEN = ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/jurte_verlassen"));
    public static final ResourceKey<LootTable> KISTE_KREIS = ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/steinkreis"));

    private static final Block[] BLUMEN = {Blocks.CORNFLOWER, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.ALLIUM, Blocks.DANDELION, Blocks.AZURE_BLUET};
    private static final Block[] TEPPICHE = {Blocks.RED_CARPET, Blocks.ORANGE_CARPET, Blocks.BLUE_CARPET, Blocks.CYAN_CARPET};

    private SteppenBau() {
    }

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    public static void gestalten(ChunkAccess chunk, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos) {
        if (!(p.gelaende instanceof GenomGelaende g) || g.plan() == null) return;
        WeitePlan plan = g.plan();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        RandomSource rnd = RandomSource.create(UniverseId.mix(p.seed ^ chunk.getPos().toLong() ^ 0x535445505045L));
        Setzer z = new Setzer(chunk, pos, rnd);
        int cx = x0 + 8, cz = z0 + 8;
        var lager = plan.plaetzeNahe(cx, cz, 60, true);
        var kreise = plan.plaetzeNahe(cx, cz, 40, false);
        bewuchs(p, g, tops, rnd, z, x0, z0, lager, kreise);
        for (int[] b : plan.baue(x0, z0, x0 + 15, z0 + 15)) {
            int top = tops[b[0] - x0][b[1] - z0];
            if (top > p.fluidLevel) {
                z.set(b[0], top, b[1], Blocks.GRASS_BLOCK);
                z.set(b[0], top + 1, b[1], ModWeite.MURMELBAU.get());
            }
        }
        for (WeitePlan.Brocken b : plan.brocken(x0, z0, x0 + 15, z0 + 15)) brocken(z, b, ModLand.FLECHTENFELS.get().defaultBlockState(), s(Blocks.ANDESITE));
        for (Baum b : plan.baeume(x0, z0, x0 + 15, z0 + 15)) baum(z, b);
        for (Platz k : kreise) steinkreis(z, k);
        for (Platz l : lager) lager(z, l);
    }

    // ------------------------------------------------------------------ Bewuchs

    private static void bewuchs(UniverseProfile p, GenomGelaende g, int[][] tops, RandomSource rnd, Setzer z, int x0, int z0,
                                java.util.List<Platz> lager, java.util.List<Platz> kreise) {
        Landschaft l = g.landschaft();
        BlockState kurz = ModLand.KURZGRAS.get().defaultBlockState(), horst = ModLand.HORSTGRAS.get().defaultBlockState(), salbei = ModLand.SALBEI.get().defaultBlockState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int top = tops[lx][lz], x = x0 + lx, zz = z0 + lz;
                float w = rnd.nextFloat(), q = rnd.nextFloat();
                int blume = rnd.nextInt(3);
                if (top < p.fluidLevel || top == Integer.MIN_VALUE) continue;
                BlockState boden = z.bei(x, top, zz), luft = z.bei(x, top + 1, zz);
                boolean narbe = boden.is(ModLand.GRASNARBE.get());
                if (!boden.is(Blocks.GRASS_BLOCK) && !narbe || !luft.isAir()) continue;
                if (top == p.fluidLevel && nass(z, x, top, zz)) {
                    // Ufer: Kies und Sand, dazwischen Schilf
                    if (q < 0.3f) {
                        int hoch = 1 + (int) (w * 3);
                        z.set(x, top, zz, Blocks.GRASS_BLOCK);
                        for (int i = 1; i <= hoch; i++) z.set(x, top + i, zz, Blocks.SUGAR_CANE);
                        continue;
                    }
                    if (q < 0.62f) {
                        z.set(x, top, zz, q < 0.45f ? Blocks.SAND : Blocks.GRAVEL);
                        continue;
                    }
                }
                // Anteile von Windgras, kurzem Gras, Horstgras und Salbei, dazu Blumen
                double wind, kg, ho = 0, sa = 0, bl = 0.02, f = l.flecken(x, zz, 48);
                switch (l.ort(x, zz)) {
                    case JURTENEBENE -> { wind = 0.16 + 0.3 * Math.max(0, f); kg = 0.42; bl = 0.05; }
                    case GOLDSTEPPE -> { wind = 0.82; kg = 0.06; }
                    case GRASMEER -> { wind = 0.985; kg = 0; bl = 0.012; }
                    case GOLDHUEGEL -> { wind = 0.6; kg = 0.08; ho = 0.05; sa = f > 0.1 ? 0.11 : 0.02; }
                    case KIESTAL -> { wind = 0.06; kg = 0.34; ho = 0.05; bl = 0; }
                    case FELSGRAS -> { wind = 0.12; kg = 0.12; ho = 0.56 + 0.2 * f; bl = 0.006; }
                    case BERGWIESE -> { wind = 0.12 + 0.3 * Math.max(0, f); kg = 0.48; bl = 0.06; }
                    default -> { wind = 0.03; kg = 0.24; ho = 0.03; bl = 0.015; }
                }
                double dicht = 1;
                for (Platz pl : lager) {
                    double d = Math.hypot(x - pl.x(), zz - pl.z());
                    if (d < 9) {
                        // festgetretene Erde ums Feuer
                        if (d < 5.5 + 2.5 * q) z.set(x, top, zz, w < 0.55f ? Blocks.DIRT_PATH : Blocks.COARSE_DIRT);
                        dicht = 0.05;
                    } else if (d < 27) dicht = Math.min(dicht, 0.12 + 0.03 * (d - 9));
                }
                for (Platz k : kreise) if (Math.hypot(x - k.x(), zz - k.z()) < k.r() - 1) dicht = 0.3;
                float deko = g.dekoFeld(x, zz);
                // Blumen stehen auf vollem Boden. Wo dafür ein ganzer Buckel nötig wäre, wächst keine
                if (deko > 1.1f && q < bl * deko && Schicht.tief(boden) < 3) {
                    if (narbe) z.set(x, top, zz, Blocks.GRASS_BLOCK);
                    z.set(x, top + 1, zz, BLUMEN[(int) Math.floorMod(UniverseId.mix(p.seed ^ (x >> 6) * 31L ^ (zz >> 6) * 17L) + blume, (long) BLUMEN.length)]);
                    continue;
                }
                double t = w / dicht;
                BlockState was = t < wind ? Windgras.an(x, zz) : t < wind + ho ? horst : t < wind + ho + sa ? salbei : t < wind + ho + sa + kg ? kurz : null;
                if (was != null) z.set(x, top + 1, zz, was.setValue(Schicht.TIEF, Schicht.tief(boden)));
            }
        }
    }

    /** Runde, dunkle Brocken voller Flechten. */
    static void brocken(Setzer z, WeitePlan.Brocken b, BlockState stein, BlockState fleck) {
        int weit = (int) Math.ceil(b.r()) + 1;
        for (int dx = -weit; dx <= weit; dx++) for (int dz = -weit; dz <= weit; dz++) {
            for (int y = (int) Math.floor(b.y() - b.r()); y <= b.y() + b.r() * b.flach() + 1; y++) {
                double dy = (y + 0.5 - b.y() + b.r() * 0.12) / b.flach();
                long h = UniverseId.mix(b.seed() ^ (b.x() + dx >> 1) * 73856093L ^ (y >> 1) * 19349663L ^ (b.z() + dz >> 1) * 83492791L);
                if (dx * dx + dz * dz + dy * dy < b.r() * b.r() * (0.86 + 0.34 * ((h & 255) / 255.0))) z.set(b.x() + dx, y, b.z() + dz, (h >>> 9 & 7) == 0 ? fleck : stein);
            }
        }
    }

    private static boolean nass(Setzer z, int x, int y, int zz) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState n = z.bei(x + d.getStepX(), y, zz + d.getStepZ());
            if (n != null && n.is(Blocks.WATER)) return true;
        }
        return false;
    }

    /** Ein einzelner Baum mit breiter, vom Wind gedrückter Krone. */
    private static void baum(Setzer z, Baum b) {
        RandomSource r = RandomSource.create(b.seed());
        BlockState stamm = s(Blocks.OAK_LOG), laub = s(Blocks.OAK_LEAVES).setValue(LeavesBlock.PERSISTENT, true);
        int y = b.y() + 1, oben = y + b.hoehe();
        double k = b.krone();
        // zwei Laubwolken: die große sitzt auf dem Stamm, die kleine hängt im Windschatten
        double[][] wolken = {{0.6, oben, 0.4, k, 2.1}, {k * 0.55 + 0.6, oben - 1.2, 1.2 - r.nextInt(3), k * 0.62, 1.5}, {-k * 0.4, oben + 0.9, -0.6, k * 0.55, 1.3}};
        for (double[] w : wolken) {
            int weit = (int) Math.ceil(w[3]) + 1;
            for (int dx = -weit; dx <= weit; dx++) for (int dz = -weit; dz <= weit; dz++) for (int dy = -3; dy <= 3; dy++) {
                int x = b.x() + (int) Math.round(w[0]) + dx, yy = (int) Math.round(w[1]) + dy, zz = b.z() + (int) Math.round(w[2]) + dz;
                double d = (dx * dx + dz * dz) / (w[3] * w[3]) + dy * dy / (w[4] * w[4]);
                long h = UniverseId.mix(b.seed() ^ x * 73856093L ^ yy * 19349663L ^ zz * 83492791L);
                if (d < 0.75 + 0.3 * ((h & 0xFF) / 255.0)) z.frei(x, yy, zz, laub);
            }
        }
        for (int i = 0; i < b.hoehe(); i++) z.set(b.x(), y + i, b.z(), stamm);
        z.set(b.x() + 1, oben - 2, b.z(), stamm.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        z.set(b.x() + 2, oben - 1, b.z(), stamm.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    // ------------------------------------------------------------------ Steinkreis (M14-21)

    private static final Block[] STEINE = {Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.MOSSY_COBBLESTONE, Blocks.COBBLESTONE};

    private static void steinkreis(Setzer z, Platz k) {
        int zahl = 8 + (int) ((k.seed() >>> 5) & 3) + (k.r() > 10 ? 2 : 0);
        double start = ((k.seed() >>> 9) & 255) / 255.0;
        int[][] fuss = new int[zahl][];
        int[] hoch = new int[zahl];
        for (int i = 0; i < zahl; i++) {
            long h = UniverseId.mix(k.seed() ^ i * 0x9E3779B9L);
            double w = (i + start) * Math.PI * 2 / zahl;
            int x = k.x() + (int) Math.round(Math.cos(w) * k.r()), zz = k.z() + (int) Math.round(Math.sin(w) * k.r());
            fuss[i] = new int[]{x, zz};
            boolean quer = Math.abs(Math.cos(w)) < 0.71;
            if ((h & 7) == 0) {
                // umgefallen: liegt nach außen im Gras
                hoch[i] = 0;
                int dx = (int) Math.signum(Math.round(Math.cos(w) * 1.4)), dz = (int) Math.signum(Math.round(Math.sin(w) * 1.4));
                for (int l = 0; l < 4; l++) stein(z, x + dx * l, k.y() + 1, zz + dz * l, h + l);
                continue;
            }
            hoch[i] = 4 + (int) ((h >>> 8) % 3);
            for (int y = 0; y <= hoch[i]; y++) {
                stein(z, x, k.y() + y, zz, h + y);
                // zwei Blöcke breit, oben schmaler
                if (y < hoch[i] - ((h >>> 12) & 1)) stein(z, x + (quer ? 1 : 0), k.y() + y, zz + (quer ? 0 : 1), h + y * 7);
            }
        }
        // zwei Steine tragen noch ihren Deckstein
        for (int i = 0; i < zahl; i += 3) {
            int j = (i + 1) % zahl;
            if (hoch[i] == 0 || hoch[j] == 0) continue;
            int y = k.y() + Math.min(hoch[i], hoch[j]) + 1, schritte = Math.max(Math.abs(fuss[i][0] - fuss[j][0]), Math.abs(fuss[i][1] - fuss[j][1]));
            for (int q = 0; q <= schritte; q++) {
                double t = (double) q / schritte;
                int x = (int) Math.round(fuss[i][0] + (fuss[j][0] - fuss[i][0]) * t), zz = (int) Math.round(fuss[i][1] + (fuss[j][1] - fuss[i][1]) * t);
                stein(z, x, y, zz, k.seed() + q);
                for (int a : new int[]{i, j}) for (int yy = k.y() + hoch[a] + 1; yy < y; yy++) stein(z, fuss[a][0], yy, fuss[a][1], yy);
            }
        }
        // Opferstein in der Mitte, darunter liegt etwas
        z.beute = KISTE_KREIS;
        z.set(k.x(), k.y() - 1, k.z(), Blocks.CHEST);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            z.set(k.x() + dx, k.y(), k.z() + dz, dx == 0 && dz == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.MOSSY_COBBLESTONE);
        }
        z.set(k.x(), k.y() + 1, k.z(), Blocks.POLISHED_ANDESITE);
        z.set(k.x() + 1, k.y() + 1, k.z(), Blocks.POLISHED_ANDESITE);
    }

    private static void stein(Setzer z, int x, int y, int zz, long h) {
        z.set(x, y, zz, STEINE[(int) Math.floorMod(UniverseId.mix(h ^ x * 31L ^ zz * 17L), (long) STEINE.length)]);
    }

    // ------------------------------------------------------------------ Lager (M14-21)

    private static void lager(Setzer z, Platz l) {
        int y = l.y();
        boolean lebt = l.bewohnt();
        RandomSource r = RandomSource.create(l.seed() ^ 0x4C4147L);
        // Feuer in der Mitte, Sitzbalken rundherum
        z.set(l.x(), y, l.z(), Blocks.COBBLESTONE);
        z.set(l.x(), y + 1, l.z(), s(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, lebt).setValue(CampfireBlock.SIGNAL_FIRE, false));
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if ((dx == 0) != (dz == 0)) z.set(l.x() + dx, y, l.z() + dz, Blocks.COBBLESTONE);
        BlockState balken = s(Blocks.STRIPPED_SPRUCE_LOG);
        for (int i = -1; i <= 1; i++) {
            z.set(l.x() + i, y + 1, l.z() + 4, balken.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            z.set(l.x() - 4, y + 1, l.z() + i, balken.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            if (lebt) z.set(l.x() + 4, y + 1, l.z() + i, balken.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        for (Jurte j : l.jurten()) jurte(z, l, j, r.nextLong());
        // Ballen und ein Pferch in der Lücke, die der Kreis der Jurten lässt
        double w = Math.atan2(l.jurten().getFirst().z() - l.z(), l.jurten().getFirst().x() - l.x()) - 0.55 * Math.PI * 2 / (l.jurten().size() + 0.6);
        int px = l.x() + (int) Math.round(Math.cos(w) * 21), pz = l.z() + (int) Math.round(Math.sin(w) * 21);
        pferch(z, px, y, pz, lebt, r.nextLong());
        int bx = l.x() + (int) Math.round(Math.cos(w) * 10), bz = l.z() + (int) Math.round(Math.sin(w) * 10);
        BlockState ballen = s(ModWeite.WINDGRASBALLEN.get());
        z.set(bx, y + 1, bz, ballen.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        z.set(bx, y + 1, bz + 1, ballen.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        if (lebt) z.set(bx, y + 2, bz, ballen);
    }

    private static void pferch(Setzer z, int px, int y, int pz, boolean lebt, long seed) {
        int w = 3;
        for (int dx = -w; dx <= w; dx++) for (int dz = -w; dz <= w; dz++) {
            if (Math.abs(dx) != w && Math.abs(dz) != w) continue;
            if (!lebt && (UniverseId.mix(seed ^ dx * 31L ^ dz * 7L) & 7) < 3) continue;
            boolean ecke = Math.abs(dx) == w && Math.abs(dz) == w;
            if (dx == 0 && dz == w) {
                z.set(px, y + 1, pz + w, s(Blocks.SPRUCE_FENCE_GATE).setValue(FenceGateBlock.FACING, Direction.SOUTH));
                continue;
            }
            boolean laengs = Math.abs(dz) == w;
            BlockState zaun = s(Blocks.SPRUCE_FENCE)
                    .setValue(FenceBlock.EAST, laengs && dx < w).setValue(FenceBlock.WEST, laengs && dx > -w)
                    .setValue(FenceBlock.SOUTH, (Math.abs(dx) == w) && dz < w).setValue(FenceBlock.NORTH, (Math.abs(dx) == w) && dz > -w);
            z.set(px + dx, y + 1, pz + dz, zaun);
            if (ecke && lebt) z.set(px + dx, y + 2, pz + dz, s(Blocks.LANTERN).setValue(LanternBlock.HANGING, false));
        }
    }

    /** Runde Jurte aus Filz mit gemusterter Borte, Kegeldach und offenem Dachkranz. */
    private static void jurte(Setzer z, Platz l, Jurte j, long seed) {
        int y = l.y(), wand = j.r() == 5 ? 3 : 2;
        double r = j.r() + 0.45;
        boolean lebt = l.bewohnt();
        BlockState filz = s(ModWeite.JURTENFILZ.get()), borte = s(ModWeite.JURTENBORTE.get()), stufe = s(ModWeite.JURTENFILZ_STUFE.get());
        Block muster = TEPPICHE[(int) Math.floorMod(seed >>> 7, (long) TEPPICHE.length)];
        for (int dx = -j.r() - 1; dx <= j.r() + 1; dx++) {
            for (int dz = -j.r() - 1; dz <= j.r() + 1; dz++) {
                int x = j.x() + dx, zz = j.z() + dz;
                if (!z.drin(x, zz)) continue;
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > r) continue;
                long h = UniverseId.mix(seed ^ dx * 73L ^ dz * 151L);
                boolean loch = !lebt && (h & 15) < 4;
                boolean aussen = d > r - 1;
                z.set(x, y, zz, lebt ? Blocks.SPRUCE_PLANKS : (h & 3) == 0 ? Blocks.COARSE_DIRT : Blocks.SPRUCE_PLANKS);
                for (int i = 1; i <= wand + 4; i++) z.set(x, y + i, zz, Blocks.AIR);
                if (aussen) {
                    for (int i = 1; i <= wand; i++) if (!loch || i == 1) z.set(x, y + i, zz, i == wand ? borte : filz);
                } else if (lebt && d < r - 1.2) {
                    double q = Math.max(Math.abs(dx), Math.abs(dz));
                    z.set(x, y + 1, zz, q % 2 == 0 ? muster : Blocks.WHITE_CARPET);
                }
                // Dach: ein flacher Kegel aus ganzen und halben Blöcken
                double hoch = (r - d) * (j.r() == 5 ? 0.62 : 0.66);
                int voll = (int) Math.floor(hoch);
                boolean halb = hoch - voll < 0.5;
                if (dx == 0 && dz == 0) {
                    if (lebt) z.set(x, y + wand + 1 + voll, zz, s(Blocks.SPRUCE_FENCE));
                    continue;
                }
                if (loch) continue;
                z.set(x, y + wand + 1 + voll, zz, halb ? stufe : filz);
                if (aussen && voll > 0) z.set(x, y + wand + 1, zz, filz);
            }
        }
        // Tür zum Feuer
        Direction zu = j.dx() > 0 ? Direction.EAST : j.dx() < 0 ? Direction.WEST : j.dz() > 0 ? Direction.SOUTH : Direction.NORTH;
        int tx = j.x() + j.dx() * j.r(), tz = j.z() + j.dz() * j.r();
        BlockState tuer = s(Blocks.SPRUCE_DOOR).setValue(DoorBlock.FACING, zu.getOpposite());
        z.set(tx, y + 1, tz, lebt ? tuer.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER) : s(Blocks.AIR));
        z.set(tx, y + 2, tz, lebt ? tuer.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER) : s(Blocks.AIR));
        // innen: Kiste hinten, Betten an den Seiten
        int qx = j.dz() == 0 ? 0 : 1, qz = j.dx() == 0 ? 0 : 1;
        z.beute = lebt ? KISTE_JURTE : KISTE_VERLASSEN;
        int hx = j.x() - j.dx() * (j.r() - 1), hz = j.z() - j.dz() * (j.r() - 1);
        z.set(hx, y + 1, hz, s(Blocks.CHEST).setValue(ChestBlock.FACING, zu));
        if (!lebt) {
            z.set(j.x() + qx, y + wand + 1, j.z() + qz, Blocks.COBWEB);
            return;
        }
        BlockState bett = s(muster == Blocks.RED_CARPET ? Blocks.ORANGE_BED : Blocks.RED_BED).setValue(BedBlock.FACING, zu.getOpposite());
        for (int seite = -1; seite <= 1; seite += 2) {
            int sx = j.x() + qx * seite * (j.r() - 1), sz = j.z() + qz * seite * (j.r() - 1);
            z.set(sx, y + 1, sz, bett.setValue(BedBlock.PART, BedPart.FOOT));
            z.set(sx - j.dx(), y + 1, sz - j.dz(), bett.setValue(BedBlock.PART, BedPart.HEAD));
        }
        if (j.r() == 5) {
            z.set(j.x(), y + 1, j.z(), s(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, false));
            z.set(hx + qx * 2, y + 1, hz + qz * 2, Blocks.BARREL);
            z.set(hx - qx * 2, y + 1, hz - qz * 2, Blocks.LOOM);
        } else {
            z.set(j.x() + qx, y + wand + 1, j.z() + qz, s(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
        }
    }
}
