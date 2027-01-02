package dev.riftverse.universe.weite;

import dev.riftverse.Riftverse;
import dev.riftverse.land.Schicht;
import dev.riftverse.registry.ModKlippen;
import dev.riftverse.registry.ModLand;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.KlippenPlan.Abtei;
import dev.riftverse.universe.weite.KlippenPlan.Art;
import dev.riftverse.universe.weite.KlippenPlan.Bruecke;
import dev.riftverse.universe.weite.KlippenPlan.Haus;
import dev.riftverse.universe.weite.KlippenPlan.Kante;
import dev.riftverse.universe.weite.KlippenPlan.Leuchtturm;
import dev.riftverse.universe.weite.KlippenPlan.Turm;
import dev.riftverse.universe.weite.KlippenPlan.Weiler;
import dev.riftverse.universe.weite.Landschaft.Ort;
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
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;

/**
 * Gestaltet die Klippenwelt (Meilenstein 14d-1) nach Davids Bildern: Wiesen, Heide und Hecken, Gassen zwischen Trockenmauern,
 * Weiler mit weißen Häusern, Abteiruinen, Leuchttürme, Mönchsinseln mit Bienenkorbhütten, Steinbrücken und Wachtürme.
 */
public final class KlippenBau {
    public static final ResourceKey<LootTable> KISTE_HAUS = kiste("klippenhaus"), KISTE_ABTEI = kiste("abtei"), KISTE_TURM = kiste("leuchtturm"), KISTE_MOENCH = kiste("moenchsinsel");

    private KlippenBau() {
    }

    private static ResourceKey<LootTable> kiste(String n) {
        return ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/" + n));
    }

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    private static long wurf(long seed, int x, int y, int z) {
        return UniverseId.mix(seed ^ x * 73856093L ^ y * 19349663L ^ z * 83492791L);
    }

    public static void gestalten(ChunkAccess chunk, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos) {
        if (!(p.gelaende instanceof GenomGelaende g) || g.plan() == null || g.plan().klippen() == null) return;
        KlippenPlan plan = g.plan().klippen();
        Klippenland l = plan.land();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), cx = x0 + 8, cz = z0 + 8;
        RandomSource rnd = RandomSource.create(UniverseId.mix(p.seed ^ chunk.getPos().toLong() ^ 0x4B4C495050454EL));
        Setzer z = new Setzer(chunk, pos, rnd);
        bewuchs(p, g, plan, l, tops, rnd, z, x0, z0);
        baeume(p, plan, l, z, tops, x0, z0);
        for (Bruecke b : plan.brueckenNahe(cx, cz, 30)) bruecke(z, l, b);
        for (Weiler w : plan.weilerNahe(cx, cz, 130)) for (Haus h : w.haeuser()) if (Math.abs(h.x() - cx) < 22 && Math.abs(h.z() - cz) < 22) haus(z, h);
        for (Haus h : plan.huettenNahe(cx, cz, 22)) haus(z, h);
        for (Abtei a : plan.abteienNahe(cx, cz, Abtei.R + 10)) abtei(z, a);
        for (Turm t : plan.tuermeNahe(cx, cz, 18)) turm(z, t);
        for (Leuchtturm t : plan.leuchttuerme()) if (Math.abs(t.x() - cx) < 26 && Math.abs(t.z() - cz) < 26) leuchtturm(z, t);
        Klippenland.Moenchsinsel i = l.inselBei(cx, cz, 24);
        if (i != null) moenchsinsel(z, l, i, tops, x0, z0);
    }

    // ------------------------------------------------------------------ Bewuchs, Mauern, Hecken, Gassen

    private static void bewuchs(UniverseProfile p, GenomGelaende g, KlippenPlan plan, Klippenland l, int[][] tops, RandomSource rnd, Setzer z, int x0, int z0) {
        BlockState kurz = s(ModLand.KURZGRAS.get()), horst = s(ModLand.HORSTGRAS.get()), binsen = s(ModKlippen.BINSEN.get()), heide = s(ModKlippen.HEIDEKRAUT.get()),
                gold = s(ModKlippen.KLIPPENGOLD.get()), garbe = s(ModKlippen.SCHAFGARBE.get()), klee = s(ModKlippen.ROTKLEE.get()), ginster = s(ModKlippen.STECHGINSTER.get());
        int spiegel = p.fluidLevel;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int top = tops[lx][lz], x = x0 + lx, zz = z0 + lz;
            float w = rnd.nextFloat(), q = rnd.nextFloat();
            if (top == Integer.MIN_VALUE) continue;
            if (top < spiegel) {
                // Seegras und Tang auf flachem Grund
                int tief = spiegel - top;
                double f = l.flecken(x, zz, 27);
                if (tief > 2 && tief < 24 && f > 0.15 && w < 0.5) {
                    if (q < 0.35 && tief > 5) {
                        int hoch = Math.min(tief - 2, 3 + (int) (q * 40));
                        for (int i = 1; i < hoch; i++) z.set(x, top + i, zz, Blocks.KELP_PLANT);
                        z.set(x, top + hoch, zz, Blocks.KELP);
                    } else z.set(x, top + 1, zz, Blocks.SEAGRASS);
                }
                continue;
            }
            BlockState boden = z.bei(x, top, zz), luft = z.bei(x, top + 1, zz);
            if (!luft.isAir()) continue;
            boolean narbe = boden.is(ModLand.GRASNARBE.get()), gras = boden.is(Blocks.GRASS_BLOCK) || narbe;
            Ort o = l.ort(x, zz);
            double k = l.kueste(x, zz), nutz = 1;
            Kante feld = null;
            boolean hof = plan.platz(x, zz, 3);
            if (plan.bewirtschaftet(o) && k > 10 && top > spiegel + 1) {
                Kante gasse = plan.gasse(x, zz);
                boolean flach = l.steil(x, zz) < 0.95;
                if (gasse.abstand() < 1.7 && flach && !hof) {
                    weg(z, x, top, zz, w, q);
                    continue;
                }
                if (gasse.abstand() < 9 && hof && gasse.abstand() < 1.7) {
                    weg(z, x, top, zz, w, q);
                    continue;
                }
                feld = plan.feld(x, zz);
                if (!hof && flach && gras && grenze(p, plan, l, z, o, gasse, feld, x, top, zz, spiegel)) continue;
                if (gasse.abstand() < 3.2) nutz = 0.6;
            }
            if (!gras) {
                if (boden.is(ModKlippen.TORF.get()) && w < 0.34) z.set(x, top + 1, zz, q < 0.55 ? binsen : q < 0.8 ? heide : horst);
                continue;
            }
            // Was auf dem Feld wächst
            if (feld != null && o == Ort.HECKENLAND && !hof && feld.abstand() > 2.2 && l.steil(x, zz) < 0.35) {
                int art = (int) (feld.zelle() >>> 20 & 15);
                if (art < 2) {
                    // Getreide, in Reihen; ein Streifen am Rand bleibt frei
                    if (feld.abstand() > 3.4) {
                        z.set(x, top, zz, s(Blocks.FARMLAND).setValue(FarmBlock.MOISTURE, 7));
                        z.set(x, top + 1, zz, s(art == 0 ? Blocks.WHEAT : Blocks.POTATOES).setValue(CropBlock.AGE, 7));
                    }
                    continue;
                }
                if (art < 5) {
                    // gemähte Wiese mit Ballen
                    long h = wurf(feld.zelle(), x >> 3, 0, zz >> 3);
                    if ((h & 7) == 0 && (x & 7) == (h >> 8 & 7) && (zz & 7) == (h >> 12 & 7)) {
                        if (narbe) z.set(x, top, zz, Blocks.GRASS_BLOCK);
                        z.set(x, top + 1, zz, s(Blocks.HAY_BLOCK).setValue(RotatedPillarBlock.AXIS, (h >> 16 & 1) == 0 ? Direction.Axis.X : Direction.Axis.Z));
                    }
                    continue;
                }
            }
            double f = l.flecken(x, zz, 44), f2 = l.flecken(x + 500, zz, 23);
            double kg, ho = 0, bi = 0, he = 0, go = 0, ga = 0, kl = 0, gi = 0;
            switch (o) {
                case HOCHKLIPPE -> {
                    kg = 0.30;
                    ho = 0.34 + 0.25 * f;
                    he = f2 > 0.35 ? 0.35 : 0.01;
                    go = k < 46 ? 0.42 * Math.max(0, 0.35 + f2) : 0.01;
                    gi = f < -0.5 ? 0.08 : 0;
                }
                case WEIDELAND -> {
                    kg = 0.34;
                    bi = f > 0.25 ? 0.10 : 0.012;
                    kl = f2 > 0.3 ? 0.06 : 0.004;
                    ga = f2 < -0.45 ? 0.05 : 0.003;
                    gi = f < -0.55 ? 0.05 : 0;
                }
                case HECKENLAND -> {
                    boolean wiese = feld != null && (feld.zelle() >>> 20 & 15) < 9;
                    kg = wiese ? 0.55 : 0.2;
                    ga = wiese ? 0.10 : 0.01;
                    kl = wiese ? 0.10 : 0.02;
                }
                case BACHTAL -> {
                    kg = 0.34;
                    ho = 0.16 + 0.16 * f;
                    bi = l.bettAbstand(x, zz) < 16 ? 0.16 : 0.03;
                    he = f2 > 0.3 ? 0.3 : 0.01;
                    gi = f < -0.45 ? 0.07 : 0;
                }
                case NEBELBERGE -> {
                    kg = 0.30;
                    ho = 0.14 + 0.14 * f;
                    bi = f2 > 0.4 ? 0.10 : 0.02;
                    he = f2 < -0.35 ? 0.34 : 0.01;
                }
                case LEUCHTTURMKAP, MOENCHSINSEL, FELSNADELN -> {
                    kg = 0.34;
                    ho = 0.20 + 0.14 * f;
                    go = 0.05 * Math.max(0, f2);
                }
                default -> kg = 0.25;
            }
            if (hof) {
                kg *= 0.5;
                ho = bi = he = gi = 0;
            }
            double t = w / nutz;
            BlockState was = (t -= ho) < 0 ? horst : (t -= bi) < 0 ? binsen : (t -= he) < 0 ? heide : (t -= go) < 0 ? gold : (t -= ga) < 0 ? garbe : (t -= kl) < 0 ? klee : (t -= gi) < 0 ? ginster : (t -= kg) < 0 ? kurz : null;
            if (was != null) z.set(x, top + 1, zz, was.setValue(Schicht.TIEF, Schicht.tief(boden)));
        }
    }

    private static void weg(Setzer z, int x, int top, int zz, float w, float q) {
        z.set(x, top, zz, w < 0.42 ? Blocks.GRAVEL : w < 0.72 ? Blocks.DIRT_PATH : w < 0.86 ? ModKlippen.BRUCHSTEIN.get() : Blocks.COARSE_DIRT);
        z.set(x, top - 1, zz, Blocks.DIRT);
    }

    /** Steht auf diesem Block eine Trockenmauer? Fragt nur den Plan, deshalb wissen es auch die Nachbarn im nächsten Chunk. */
    private static boolean mauer(KlippenPlan plan, Klippenland l, int x, int z) {
        Ort o = l.ort(x, z);
        if (o != Ort.WEIDELAND && o != Ort.BACHTAL && o != Ort.NEBELBERGE && o != Ort.HOCHKLIPPE && o != Ort.HECKENLAND) return false;
        if (l.kueste(x, z) < 12 || plan.platz(x, z, 1) || l.bettAbstand(x, z) < l.bettBreite(x, z) + 2) return false;
        Kante g = plan.gasse(x, z);
        if (g.linie(3.4)) return true;
        if (g.abstand() < 3.4 || o == Ort.HECKENLAND) return false;
        Kante f = plan.feld(x, z);
        if (!f.mitte()) return false;
        // Nicht jede Grenze hat eine Mauer, im Bachtal ist es nur jede dritte. Alle paar Dutzend Blöcke ist ein Durchgang
        long q = UniverseId.mix(f.zelle() ^ (Math.round(f.nx() * 8) * 31 + Math.round(f.nz() * 8)) * (f.nx() + f.nz() > 0 ? 1 : 1));
        double entlang = x * -f.nz() + z * f.nx();
        return Math.floorMod((int) Math.floor(entlang), 38) > 2 && l.flecken(x, z, 260) > (o == Ort.WEIDELAND ? -0.7 : 0);
    }

    private static boolean grenze(UniverseProfile p, KlippenPlan plan, Klippenland l, Setzer z, Ort o, Kante gasse, Kante feld, int x, int top, int zz, int spiegel) {
        if (top <= spiegel + 1) return false;
        if (mauer(plan, l, x, zz)) {
            boolean n = mauer(plan, l, x, zz - 1), sued = mauer(plan, l, x, zz + 1), ost = mauer(plan, l, x + 1, zz), west = mauer(plan, l, x - 1, zz);
            long h = wurf(p.seed, x, 1, zz);
            z.set(x, top, zz, Blocks.GRASS_BLOCK);
            // hier und da ist ein Stück eingefallen
            if ((h & 63) == 0) {
                z.set(x, top + 1, zz, ModKlippen.BRUCHSTEIN_STUFE.get());
                return true;
            }
            z.set(x, top + 1, zz, mauerblock(n, sued, ost, west));
            return true;
        }
        if (o != Ort.HECKENLAND || feld.abstand() > 1.15 || gasse.abstand() < 4 || l.bettAbstand(x, zz) < l.bettBreite(x, zz) + 3) return false;
        double entlang = x * -feld.nz() + zz * feld.nx();
        if (Math.floorMod((int) Math.floor(entlang), 46) < 3) return false;
        long h = wurf(p.seed, x, 2, zz);
        z.set(x, top, zz, Blocks.GRASS_BLOCK);
        int hoch = 1 + (int) (h & 1) + (l.flecken(x, zz, 15) > 0.1 ? 1 : 0);
        for (int i = 1; i <= hoch; i++) z.set(x, top + i, zz, laub((h >> 8 & 7) == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : (h >> 8 & 3) == 1 ? Blocks.DARK_OAK_LEAVES : Blocks.OAK_LEAVES));
        return true;
    }

    private static BlockState mauerblock(boolean n, boolean s, boolean o, boolean w) {
        boolean gerade = n && s && !o && !w || o && w && !n && !s;
        return s(ModKlippen.TROCKENMAUER.get()).setValue(WallBlock.NORTH_WALL, n ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.SOUTH_WALL, s ? WallSide.LOW : WallSide.NONE)
                .setValue(WallBlock.EAST_WALL, o ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.WEST_WALL, w ? WallSide.LOW : WallSide.NONE).setValue(WallBlock.UP, !gerade);
    }

    private static BlockState laub(Block b) {
        return s(b).setValue(LeavesBlock.PERSISTENT, true);
    }

    // ------------------------------------------------------------------ Bäume

    /** Kleine, vom Wind gebeugte Bäume in den Hecken und an den Bächen, dazu Haine im Heckenland. */
    private static void baeume(UniverseProfile p, KlippenPlan plan, Klippenland l, Setzer z, int[][] tops, int x0, int z0) {
        final int raster = 9, rand = 6;
        for (int gx = Math.floorDiv(x0 - rand, raster); gx <= Math.floorDiv(x0 + 15 + rand, raster); gx++) {
            for (int gz = Math.floorDiv(z0 - rand, raster); gz <= Math.floorDiv(z0 + 15 + rand, raster); gz++) {
                long h = wurf(p.seed ^ 0x4241554DL, gx, 3, gz);
                int x = (int) ((gx + KlippenPlan.e(h, 0)) * raster), zz = (int) ((gz + KlippenPlan.e(h, 16)) * raster);
                if (x + rand < x0 || x - rand > x0 + 15 || zz + rand < z0 || zz - rand > z0 + 15) continue;
                Ort o = l.ort(x, zz);
                double hain = l.flecken(x, zz, 110), menge = switch (o) {
                    case HECKENLAND -> hain > 0.42 ? 0.85 : plan.feld(x, zz).abstand() < 3.5 ? 0.34 : 0.012;
                    case BACHTAL -> l.bettAbstand(x, zz) < 26 ? 0.34 : hain > 0.6 ? 0.5 : 0.02;
                    case WEIDELAND -> hain > 0.66 ? 0.4 : 0.012;
                    default -> 0;
                };
                if (KlippenPlan.e(h, 32) > menge) continue;
                if (l.kueste(x, zz) < 34 || l.steil(x, zz) > 0.7 || l.bettAbstand(x, zz) < l.bettBreite(x, zz) + 2 || plan.platz(x, zz, 4) || plan.gasse(x, zz).abstand() < 5) continue;
                int y = (int) Math.ceil(plan.hoehe(x, zz)) - 1;
                if (y <= l.spiegel + 1) continue;
                baum(z, x, y, zz, UniverseId.mix(h), hain > 0.42);
            }
        }
    }

    private static void baum(Setzer z, int x, int y, int zz, long seed, boolean wald) {
        int hoch = wald ? 5 + (int) (seed & 3) : 3 + (int) (seed & 1);
        boolean dunkel = (seed >> 4 & 3) == 0;
        BlockState stamm = s(dunkel ? Blocks.DARK_OAK_LOG : Blocks.OAK_LOG), laub = laub(dunkel ? Blocks.DARK_OAK_LEAVES : Blocks.OAK_LEAVES);
        // Die Krone hängt im Windschatten, das Meer liegt für alle Bäume einer Insel auf derselben Seite
        int neig = wald ? 0 : 1;
        double r = (wald ? 2.5 : 2.2) + KlippenPlan.e(seed, 16) * 0.9;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = -2; dy <= 3; dy++) {
            double v = dy < 0 ? dy * 1.3 : dy * 0.95, d = Math.sqrt(dx * dx + dz * dz + v * v) + 0.9 * KlippenPlan.e(wurf(seed, dx, dy, dz), 0) - 0.45;
            if (d < r) z.frei(x + dx + neig, y + hoch + dy, zz + dz, laub);
        }
        for (int i = 1; i <= hoch; i++) z.set(x + (i > hoch - 2 ? neig : 0), y + i, zz, stamm);
        if (neig > 0) z.set(x, y + hoch - 1, zz, stamm);
    }

    // ------------------------------------------------------------------ Häuser

    /** Haus in eigenen Koordinaten: {@code u} entlang des Firsts, {@code v} quer, Tür bei v = +b. */
    private record Plan(Setzer z, Haus h) {
        int x(int u, int v) {
            return h.x() + (h.laengsX() ? u : v * h.tuer());
        }

        int zz(int u, int v) {
            return h.z() + (h.laengsX() ? v * h.tuer() : u);
        }

        void set(int u, int y, int v, BlockState b) {
            z.set(x(u, v), h.y() + y, zz(u, v), b);
        }

        void set(int u, int y, int v, Block b) {
            set(u, y, v, b.defaultBlockState());
        }

        /** Richtung quer zum First: +1 ist die Türseite. */
        Direction quer(int v) {
            return h.laengsX() ? v * h.tuer() > 0 ? Direction.SOUTH : Direction.NORTH : v * h.tuer() > 0 ? Direction.EAST : Direction.WEST;
        }

        Direction laengs(int u) {
            return h.laengsX() ? u > 0 ? Direction.EAST : Direction.WEST : u > 0 ? Direction.SOUTH : Direction.NORTH;
        }
    }

    private static void haus(Setzer z, Haus h) {
        Plan p = new Plan(z, h);
        int a = h.a(), b = h.b(), wand = h.art() == Art.SCHEUNE ? 3 : 2;
        boolean holz = h.art() == Art.HUETTE, scheune = h.art() == Art.SCHEUNE;
        Block mauer = holz ? Blocks.SPRUCE_PLANKS : scheune ? ModKlippen.BRUCHSTEIN.get() : ModKlippen.KALKPUTZ.get();
        boolean reet = !holz && (h.seed() >> 3 & 3) != 0;
        Block dachT = reet ? ModKlippen.REET_TREPPE.get() : holz ? Blocks.DARK_OAK_STAIRS : Blocks.DEEPSLATE_TILE_STAIRS, dachB = reet ? ModKlippen.REET.get() : holz ? Blocks.DARK_OAK_PLANKS : Blocks.DEEPSLATE_TILES,
                dachS = reet ? ModKlippen.REET_STUFE.get() : holz ? Blocks.DARK_OAK_SLAB : Blocks.DEEPSLATE_TILE_SLAB;
        for (int u = -a; u <= a; u++) for (int v = -b; v <= b; v++) {
            boolean ecke = Math.abs(u) == a && Math.abs(v) == b, aussen = Math.abs(u) == a || Math.abs(v) == b;
            p.set(u, -1, v, aussen || scheune ? s(ModKlippen.BRUCHSTEIN.get()) : s(holz ? Blocks.SPRUCE_PLANKS : Blocks.OAK_PLANKS));
            for (int y = 0; y <= wand + b + 3; y++) p.set(u, y, v, Blocks.AIR);
            if (aussen) for (int y = 0; y <= wand; y++) p.set(u, y, v, y == 0 && !holz || holz && y == 0 ? s(ModKlippen.BRUCHSTEIN.get()) : ecke && holz ? s(Blocks.SPRUCE_LOG) : s(mauer));
            // Giebel
            if (Math.abs(u) == a) for (int y = wand + 1; y <= wand + b - Math.abs(v); y++) p.set(u, y, v, mauer);
        }
        // Dach: Treppen auf beiden Seiten, oben ein First aus Stufen; es steht ringsum einen Block über
        for (int u = -a - 1; u <= a + 1; u++) {
            for (int v = b + 1; v >= 1; v--) {
                int y = wand + b + 1 - v;
                for (int seite = -1; seite <= 1; seite += 2) {
                    p.set(u, y, v * seite, s(dachT).setValue(StairBlock.FACING, p.quer(-seite)).setValue(StairBlock.HALF, Half.BOTTOM));
                    if (v <= b && Math.abs(u) <= a && Math.abs(u) < a) p.set(u, y - 1, v * seite, v == b ? s(mauer) : s(Blocks.AIR));
                }
            }
            p.set(u, wand + b, 0, dachB);
            p.set(u, wand + b + 1, 0, s(dachS).setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        }
        // Tür
        if (scheune) {
            for (int u = -1; u <= 1; u++) for (int y = 0; y <= 2; y++) p.set(u, y, b, Blocks.AIR);
            RandomSource r = RandomSource.create(h.seed());
            for (int u = -a + 1; u < a; u++) for (int y = 0; y < 2; y++) if (r.nextInt(3) > y) p.set(u, y, -b + 1, s(Blocks.HAY_BLOCK).setValue(RotatedPillarBlock.AXIS, h.laengsX() ? Direction.Axis.X : Direction.Axis.Z));
            for (int y = 0; y < 2; y++) p.set(a - 1, y, 0, s(ModKlippen.TORFSTAPEL.get()));
            p.set(a - 1, 0, 1, s(ModKlippen.TORFSTAPEL.get()));
            p.set(-a + 1, 0, 1, Blocks.COMPOSTER);
            p.set(-a + 1, 0, 0, Blocks.BARREL);
            p.set(0, 2, 0, s(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
            p.set(0, 3, 0, Blocks.SPRUCE_PLANKS);
            return;
        }
        BlockState tuer = s(holz ? Blocks.SPRUCE_DOOR : (h.seed() >> 6 & 1) == 0 ? Blocks.DARK_OAK_DOOR : Blocks.CRIMSON_DOOR).setValue(DoorBlock.FACING, p.quer(-1));
        p.set(0, 0, b, tuer.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        p.set(0, 1, b, tuer.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        p.set(0, -1, b + 1, ModKlippen.BRUCHSTEIN.get());
        // Fenster
        for (int u : new int[]{-3, 3}) {
            if (Math.abs(u) >= a) continue;
            p.set(u, 1, b, scheibe(h.laengsX()));
            p.set(u, 1, -b, scheibe(h.laengsX()));
        }
        p.set(-a, 1, 0, scheibe(!h.laengsX()));
        // Kamin am Giebel, darin glimmt Torf
        for (int y = 0; y <= wand + b + 2; y++) p.set(a, y, 0, ModKlippen.BRUCHSTEIN.get());
        p.set(a, wand + b + 3, 0, h.bewohnt() ? s(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, false) : s(Blocks.AIR));
        p.set(a - 1, 0, 0, h.bewohnt() ? s(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, true).setValue(CampfireBlock.SIGNAL_FIRE, false) : s(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, false));
        p.set(a - 1, 0, -1, ModKlippen.TORFSTAPEL.get());
        // innen
        z.beute = KISTE_HAUS;
        p.set(-a + 1, 0, b - 1, s(Blocks.CHEST).setValue(ChestBlock.FACING, p.quer(-1)));
        BlockState bett = s((h.seed() >> 9 & 1) == 0 ? Blocks.GREEN_BED : Blocks.WHITE_BED).setValue(BedBlock.FACING, p.laengs(-1));
        p.set(-a + 2, 0, -b + 1, bett.setValue(BedBlock.PART, BedPart.FOOT));
        p.set(-a + 1, 0, -b + 1, bett.setValue(BedBlock.PART, BedPart.HEAD));
        p.set(a - 2, 0, -b + 1, Blocks.BARREL);
        if (a > 4) {
            p.set(1, 0, -b + 1, Blocks.SPRUCE_FENCE);
            p.set(1, 1, -b + 1, Blocks.SPRUCE_PRESSURE_PLATE);
            p.set(a - 1, 0, b - 1, (h.seed() >> 12 & 1) == 0 ? Blocks.LOOM : Blocks.SMOKER);
        }
        p.set(0, wand + 1, 0, s(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
        for (int v = -b; v <= b; v++) if (Math.abs(v) < b) p.set(0, wand + 2, v, Math.abs(v) <= b - 2 ? s(Blocks.SPRUCE_LOG).setValue(RotatedPillarBlock.AXIS, h.laengsX() ? Direction.Axis.Z : Direction.Axis.X) : s(Blocks.AIR));
        if (h.bewohnt()) {
            // Blumen und ein Torfstapel an der Hauswand
            p.set(-2, 0, b + 1, Blocks.POTTED_RED_TULIP);
            p.set(2, 0, b + 1, Blocks.POTTED_OXEYE_DAISY);
            for (int u = a - 2; u < a; u++) p.set(u, 0, b + 1, s(ModKlippen.TORFSTAPEL.get()).setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
    }

    private static BlockState scheibe(boolean ostWest) {
        return s(Blocks.GLASS_PANE).setValue(FenceBlock.EAST, ostWest).setValue(FenceBlock.WEST, ostWest).setValue(FenceBlock.NORTH, !ostWest).setValue(FenceBlock.SOUTH, !ostWest);
    }

    // ------------------------------------------------------------------ Abtei

    private static BlockState gemaeuer(long h) {
        int q = (int) (h & 15);
        return s(q < 9 ? ModKlippen.BRUCHSTEIN.get() : q < 12 ? Blocks.MOSSY_COBBLESTONE : q < 14 ? Blocks.COBBLESTONE : Blocks.ANDESITE);
    }

    /** Kirchenschiff ohne Dach mit zwei hohen Giebeln und einem kleinen Anbau, ringsum Gräber und eine ovale Mauer. */
    private static void abtei(Setzer z, Abtei t) {
        final int L = 11, B = 4;
        for (int dx = -Abtei.R; dx <= Abtei.R; dx++) for (int dz = -Abtei.R; dz <= Abtei.R; dz++) {
            int x = t.x() + dx, zz = t.z() + dz;
            if (!z.drin(x, zz)) continue;
            int u = t.laengsX() ? dx : dz, v = t.laengsX() ? dz : dx, y = t.y();
            long h = wurf(t.seed(), dx, 0, dz);
            // Ringmauer mit Tor an beiden Enden der Gasse
            double rho = Math.hypot(dx, dz);
            if (ring(rho) && Math.abs(v) + Math.abs(u) > 4) {
                boolean tor = Math.min(Math.abs(dx), Math.abs(dz)) < 2;
                if (!tor) z.set(x, y, zz, mauerblock(ring(Math.hypot(dx, dz - 1)), ring(Math.hypot(dx, dz + 1)), ring(Math.hypot(dx + 1, dz)), ring(Math.hypot(dx - 1, dz))));
                continue;
            }
            // Pfad vom Tor zur Kirche
            if (rho < Abtei.R - 3 && Math.abs(u) <= 1 && Math.abs(v) > B) z.set(x, y - 1, zz, (h & 3) == 0 ? Blocks.GRASS_BLOCK : ModKlippen.BRUCHSTEIN.get());
            // Schiff
            if (Math.abs(u) <= L && Math.abs(v) <= B) {
                boolean giebel = Math.abs(u) == L || u == -3, wand = Math.abs(v) == B;
                z.set(x, y - 1, zz, (h & 7) < 3 ? s(Blocks.GRASS_BLOCK) : gemaeuer(h >> 4));
                for (int i = 0; i < 16; i++) z.set(x, y + i, zz, Blocks.AIR);
                if (giebel || wand) {
                    double bruch = 1.6 * Math.sin(u * 0.9 + (t.seed() & 7)) + 1.3 * Math.sin(u * 2.3 + v) + KlippenPlan.e(h, 16) * 1.4;
                    int hoch = giebel ? 7 + 2 * (B - Math.abs(v)) - (int) Math.max(0, bruch * (u == -3 ? 1.3 : 0.5)) : (int) Math.round(6.4 - (Math.abs(u) > L - 3 ? 0 : 1.6 * (bruch + 0.8)));
                    for (int i = 0; i < hoch; i++) z.set(x, y + i, zz, gemaeuer(wurf(t.seed(), dx, i, dz)));
                    // Fenster: schmale Spitzbögen in den Wänden, ein großes im Ostgiebel, eine Tür in der Mitte
                    if (wand && !giebel && Math.floorMod(u, 4) == 1) for (int i = 2; i < 5; i++) z.set(x, y + i, zz, Blocks.AIR);
                    if (Math.abs(u) == L && Math.abs(v) <= 1) for (int i = 3; i < 8 - Math.abs(v); i++) z.set(x, y + i, zz, Blocks.AIR);
                    if (u == -3 && Math.abs(v) <= 1) for (int i = 0; i < 4 - Math.abs(v); i++) z.set(x, y + i, zz, Blocks.AIR);
                    if (wand && Math.abs(u) <= 1) for (int i = 0; i < 4 - Math.abs(u); i++) z.set(x, y + i, zz, Blocks.AIR);
                    if (u == L && Math.abs(v) == B || u == -L && Math.abs(v) == B) for (int i = hoch; i < hoch + 2; i++) z.set(x, y + i, zz, gemaeuer(h + i));
                } else if ((h >> 20 & 15) == 0) z.set(x, y, zz, ModLand.HORSTGRAS.get());
                continue;
            }
            // Gräber in lockeren Reihen
            if (rho < Abtei.R - 4 && Math.abs(v) > B + 2 && Math.floorMod(u, 4) == 2 && Math.floorMod(v, 5) == 1 && (h >> 24 & 7) < 5) {
                int art = (int) (h >> 28 & 3);
                BlockState kopf = art == 0 ? s(Blocks.STONE_BRICK_WALL) : art == 1 ? s(ModKlippen.BRUCHSTEIN.get()) : s(Blocks.MOSSY_COBBLESTONE_WALL);
                z.set(x, y, zz, kopf);
                if (art == 2) z.set(x, y + 1, zz, Blocks.STONE_BRICK_SLAB);
                continue;
            }
        }
        // Altar, darunter die Gruft
        int ax = t.x() + (t.laengsX() ? L - 2 : 0), az = t.z() + (t.laengsX() ? 0 : L - 2);
        for (int i = -1; i <= 1; i++) z.set(ax + (t.laengsX() ? 0 : i), t.y(), az + (t.laengsX() ? i : 0), i == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_SLAB);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int i = -6; i <= -2; i++) {
            boolean w = Math.abs(dx) == 2 || Math.abs(dz) == 2 || i == -6 || i == -2;
            z.set(ax + dx, t.y() + i, az + dz, w ? gemaeuer(wurf(t.seed(), dx, i, dz)) : s(Blocks.AIR));
        }
        z.beute = KISTE_ABTEI;
        z.set(ax, t.y() - 5, az, Blocks.CHEST);
        z.set(ax + 1, t.y() - 5, az + 1, Blocks.SOUL_LANTERN);
        z.set(ax - 1, t.y() - 3, az - 1, Blocks.COBWEB);
        // Hochkreuz vor der Kirche
        int kx = t.x() + (t.laengsX() ? -6 : B + 6), kz = t.z() + (t.laengsX() ? B + 6 : -6);
        for (int i = 0; i < 5; i++) z.set(kx, t.y() + i, kz, i == 0 ? Blocks.STONE_BRICKS : i == 3 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_WALL);
        for (int i = -1; i <= 1; i += 2) z.set(kx + (t.laengsX() ? i : 0), t.y() + 3, kz + (t.laengsX() ? 0 : i), Blocks.STONE_BRICK_WALL);
    }

    private static boolean ring(double rho) {
        return Math.abs(rho - (Abtei.R - 2)) < 0.62;
    }

    // ------------------------------------------------------------------ Türme

    /** Runder Wachturm aus Bruchstein, halb verfallen, mit Blick aufs Meer. */
    private static void turm(Setzer z, Turm t) {
        int r = 4, hoch = 11;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > r + 0.4) continue;
            boolean wand = d > r - 0.9;
            int x = t.x() + dx, zz = t.z() + dz;
            z.set(x, t.y() - 1, zz, ModKlippen.BRUCHSTEIN.get());
            for (int i = 0; i < hoch + 3; i++) z.set(x, t.y() + i, zz, Blocks.AIR);
            int oben = hoch + 1 - (int) (2.5 * Math.max(0, Math.sin(dx * 0.7 + dz * 0.5 + (t.seed() & 7))));
            if (wand) for (int i = 0; i < oben; i++) z.set(x, t.y() + i, zz, gemaeuer(wurf(t.seed(), dx, i, dz)));
            else if (!(dx == 0 && dz == -r + 1)) for (int i : new int[]{4, hoch - 2}) z.set(x, t.y() + i, zz, Blocks.SPRUCE_PLANKS);
        }
        for (int i = 0; i < hoch - 1; i++) z.set(t.x(), t.y() + i, t.z() - r + 1, s(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.SOUTH));
        for (int i = 0; i < 3; i++) z.set(t.x(), t.y() + i, t.z() + r, Blocks.AIR);
        for (int[] f : new int[][]{{r, 0}, {-r, 0}, {0, r}}) for (int i = 6; i < 8; i++) z.set(t.x() + f[0], t.y() + i, t.z() + f[1], Blocks.AIR);
        z.beute = KISTE_TURM;
        z.set(t.x() + 2, t.y() + 5, t.z() + 1, Blocks.BARREL);
    }

    /** Weißer Leuchtturm mit roter Haube und Wärterhaus. */
    private static void leuchtturm(Setzer z, Leuchtturm t) {
        int y = t.y(), H = t.hoehe();
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            double d = Math.hypot(dx, dz);
            int x = t.x() + dx, zz = t.z() + dz;
            if (!z.drin(x, zz)) continue;
            if (d < 5.3) {
                z.set(x, y - 1, zz, ModKlippen.BRUCHSTEIN.get());
                for (int i = 0; i < H + 7; i++) if (d < 3.8) z.set(x, y + i, zz, Blocks.AIR);
            }
            for (int i = 0; i < H; i++) {
                double r = 3.45 - 1.0 * i / H;
                if (d > r) continue;
                boolean wand = d > r - 1.05;
                if (wand) z.set(x, y + i, zz, i == 0 ? s(ModKlippen.BRUCHSTEIN.get()) : i >= H - 2 ? s(Blocks.RED_CONCRETE) : s(ModKlippen.KALKPUTZ.get()));
                else if (i % 5 == 4 && !(dx == 0 && dz == -1)) z.set(x, y + i, zz, Blocks.SPRUCE_PLANKS);
            }
            // Galerie, Glaskranz und Haube
            if (d < 3.7) z.set(x, y + H, zz, d < 1.2 && dx == 0 && dz == -1 ? s(Blocks.AIR) : s(Blocks.POLISHED_DEEPSLATE));
            if (d > 2.6 && d < 3.7) z.set(x, y + H + 1, zz, Blocks.IRON_BARS);
            if (d > 1.5 && d < 2.4) for (int i = 1; i <= 3; i++) z.set(x, y + H + i, zz, Blocks.GLASS);
            if (d < 2.9) z.set(x, y + H + 4, zz, Blocks.RED_CONCRETE);
            if (d < 1.5) z.set(x, y + H + 5, zz, Blocks.RED_CONCRETE);
        }
        z.set(t.x(), y + H + 6, t.z(), Blocks.LIGHTNING_ROD);
        z.set(t.x(), y + H + 2, t.z(), ModKlippen.LEUCHTFEUER.get());
        z.set(t.x(), y + H + 1, t.z(), Blocks.POLISHED_DEEPSLATE);
        for (int i = 0; i <= H; i++) {
            z.set(t.x(), y + i, t.z() - 2, i < H ? s(ModKlippen.KALKPUTZ.get()) : s(Blocks.POLISHED_DEEPSLATE));
            z.set(t.x(), y + i, t.z() - 1, s(Blocks.LADDER).setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        for (int i = 3; i < H - 2; i += 5) {
            z.set(t.x() + (i > H / 2 ? 2 : 3), y + i, t.z(), Blocks.GLASS);
            z.set(t.x() - (i > H / 2 ? 2 : 3), y + i, t.z(), Blocks.GLASS);
        }
        BlockState tuer = s(Blocks.CRIMSON_DOOR).setValue(DoorBlock.FACING, Direction.NORTH);
        z.set(t.x(), y, t.z() + 3, tuer.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        z.set(t.x(), y + 1, t.z() + 3, tuer.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        z.beute = KISTE_TURM;
        z.set(t.x() + 1, y, t.z() - 1, Blocks.CHEST);
        z.set(t.x() - 1, y, t.z() - 1, Blocks.BARREL);
        z.set(t.x(), y + 3, t.z() + 1, s(Blocks.LANTERN).setValue(LanternBlock.HANGING, true));
        // Wärterhaus auf der Landseite
        int hx = t.x() - (int) Math.round(t.nx() * 9), hz = t.z() - (int) Math.round(t.nz() * 9);
        boolean laengsX = Math.abs(t.nx()) < Math.abs(t.nz());
        haus(z, new Haus(Art.WOHNHAUS, hx, y, hz, 4, 3, laengsX, laengsX ? (t.nz() > 0 ? 1 : -1) : t.nx() > 0 ? 1 : -1, true, t.seed() & ~0x18L));
    }

    // ------------------------------------------------------------------ Brücke

    private static void bruecke(Setzer z, Klippenland l, Bruecke b) {
        int weit = (int) Math.ceil(b.halb()) + 3;
        int wasser = (int) Math.floor(l.spiegel);
        for (int dx = -weit; dx <= weit; dx++) for (int dz = -weit; dz <= weit; dz++) {
            int x = b.x() + dx, zz = b.z() + dz;
            if (!z.drin(x, zz)) continue;
            double u = dx * b.ux() + dz * b.uz(), v = -dx * b.uz() + dz * b.ux(), t = Math.abs(u) / b.halb();
            if (Math.abs(v) > 2.9 || t > 1) continue;
            // Der Rücken wölbt sich in der Mitte drei Blöcke hoch, in halben Stufen
            double hoch = b.y() - 1 + 3.1 * (1 - t * t);
            int voll = (int) Math.floor(hoch);
            boolean halb = hoch - voll >= 0.5;
            double bogen = (b.halb() - 2.4) * (b.halb() - 2.4) - u * u;
            int unten = bogen > 0 ? (int) Math.min(voll - 1, wasser + 0.55 * Math.sqrt(bogen)) : wasser - 4;
            for (int y = unten + 1; y <= voll; y++) z.set(x, y, zz, (wurf(7, x, y, zz) & 7) == 0 ? Blocks.MOSSY_COBBLESTONE : ModKlippen.BRUCHSTEIN.get());
            for (int y = voll + 1; y < voll + 5; y++) z.set(x, y, zz, Blocks.AIR);
            if (Math.abs(v) > 2.0) z.set(x, voll + 1, zz, ModKlippen.BRUCHSTEIN.get());
            else if (halb) z.set(x, voll + 1, zz, ModKlippen.BRUCHSTEIN_STUFE.get());
        }
    }

    // ------------------------------------------------------------------ Mönchsinsel

    private static void moenchsinsel(Setzer z, Klippenland l, Klippenland.Moenchsinsel i, int[][] tops, int x0, int z0) {
        // Treppe aus groben Platten: ganze und halbe Stufen folgen dem Pfad
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, zz = z0 + lz, top = tops[lx][lz];
            double best = 1e9, wy = 0;
            for (int q = 0; q < i.wegX().length - 1; q++) {
                double ax = i.wegX()[q], az = i.wegZ()[q], bx = i.wegX()[q + 1] - ax, bz = i.wegZ()[q + 1] - az;
                if (Math.abs(ax - x) > 14 || Math.abs(az - zz) > 14) continue;
                double t = Math.max(0, Math.min(1, ((x - ax) * bx + (zz - az) * bz) / (bx * bx + bz * bz))), d = Math.hypot(x - ax - bx * t, zz - az - bz * t);
                if (d < best) {
                    best = d;
                    wy = i.wegY()[q] + (i.wegY()[q + 1] - i.wegY()[q]) * t;
                }
            }
            if (best > 2.1 || top < l.spiegel) continue;
            int voll = (int) Math.floor(wy) - 1;
            boolean halb = wy - Math.floor(wy) >= 0.5;
            for (int y = voll - 3; y <= voll; y++) z.set(x, y, zz, (wurf(i.seed(), x, y, zz) & 7) == 0 ? Blocks.MOSSY_COBBLESTONE : ModKlippen.BRUCHSTEIN.get());
            for (int y = voll + 1; y < voll + 4; y++) z.set(x, y, zz, Blocks.AIR);
            if (halb) z.set(x, voll + 1, zz, ModKlippen.BRUCHSTEIN_STUFE.get());
        }
        int y = (int) Math.round(i.terrasse()) + 1, tx = (int) Math.round(i.tx()), tz = (int) Math.round(i.tz());
        if (Math.abs(tx - x0 - 8) > 40 || Math.abs(tz - z0 - 8) > 40) return;
        for (int n = 0; n < 7; n++) {
            double w = n * Math.PI * 2 / 7 + KlippenPlan.e(i.seed(), 4), d = n == 0 ? 0 : 13.5;
            if (n == 0) continue;
            int r = n % 3 == 0 ? 4 : 3;
            bienenkorb(z, tx + (int) Math.round(Math.cos(w) * d), y, tz + (int) Math.round(Math.sin(w) * d), r, tx, tz, i.seed() + n, n == 1);
        }
        // Steinkreuz und ein paar Gräber in der Mitte
        for (int q = 0; q < 4; q++) z.set(tx, y + q, tz, q == 2 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_WALL);
        z.set(tx + 1, y + 2, tz, Blocks.STONE_BRICK_WALL);
        z.set(tx - 1, y + 2, tz, Blocks.STONE_BRICK_WALL);
        for (int q = 0; q < 4; q++) z.set(tx - 3 + q * 2, y, tz + 4, (i.seed() >> q & 1) == 0 ? Blocks.STONE_BRICK_WALL : ModKlippen.BRUCHSTEIN.get());
    }

    /** Hütte aus vorkragenden Steinringen, ohne Mörtel, oben rund und bemoost. */
    private static void bienenkorb(Setzer z, int x, int y, int zz, int r, int zx, int zz2, long seed, boolean kiste) {
        int hoch = r + 2;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > r + 0.45) continue;
            z.set(x + dx, y - 1, zz + dz, ModKlippen.BRUCHSTEIN.get());
            for (int i = 0; i <= hoch; i++) {
                double rr = (r + 0.45) * Math.sqrt(Math.max(0, 1 - Math.pow(i / (hoch + 0.4), 2.2)));
                if (d > rr) continue;
                boolean wand = d > rr - 1.15 || i >= hoch - 1;
                z.set(x + dx, y + i, zz + dz, wand ? i > 2 && (wurf(seed, dx, i, dz) & 3) < 2 ? s(ModKlippen.KLIPPENFELS_MOOS.get()) : gemaeuer(wurf(seed, dx, i, dz)) : s(Blocks.AIR));
            }
        }
        // niedrige Tür zur Mitte
        boolean quer = Math.abs(zx - x) > Math.abs(zz2 - zz);
        int ux = quer ? Integer.signum(zx - x) : 0, uz = quer ? 0 : Integer.signum(zz2 - zz);
        for (int q = r - 1; q <= r + 1; q++) for (int i = 0; i < 2; i++) z.set(x + ux * q, y + i, zz + uz * q, Blocks.AIR);
        z.set(x, y, zz, kiste ? s(Blocks.CHEST) : s(Blocks.CAMPFIRE).setValue(CampfireBlock.LIT, false));
        if (kiste) {
            z.beute = KISTE_MOENCH;
            z.set(x, y, zz, Blocks.CHEST);
        }
        z.set(x - ux + uz, y, zz - uz + ux, kiste ? Blocks.LECTERN : Blocks.BARREL);
    }
}
