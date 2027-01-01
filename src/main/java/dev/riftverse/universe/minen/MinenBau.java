package dev.riftverse.universe.minen;

import dev.riftverse.registry.ModMinen;
import dev.riftverse.universe.UniverseProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayList;
import java.util.List;

/**
 * Alles, was in den Verlassenen Minen über dem nackten Gestein steht (Meilenstein 13a): Wasser in den Gruben, Stollen
 * mit Ausbau und Gleisen, Maschinen, Siedlung, tote Bäume und Schrott. Die Lage aller Bauwerke steht fest, siehe
 * {@link #werke}.
 */
public final class MinenBau {
    private MinenBau() {
    }

    /** Ein Bauwerk der Karte. */
    public record Werk(String art, int x, int y, int z, int dreh, int r, int a, int b) {
    }

    // ------------------------------------------------------------------ Lage der Bauwerke

    /** Alle Bauwerke der Welt; wird einmal je Gelände berechnet. */
    public static List<Werk> werke(MinenGelaende g) {
        return g.werke();
    }

    static List<Werk> planen(MinenGelaende g) {
        List<Werk> out = new ArrayList<>();
        RandomSource r = RandomSource.create(0x5745524B45L);
        int oben = MinenGelaende.RAND_Y + 1;
        out.add(new Werk("bagger", g.baggerX(), oben, g.baggerZ(), 0, 74, 0, 0));
        for (MinenGelaende.Schacht s : g.schaechte()) {
            MinenGelaende.Grube gr = g.gruben().get(s.grube());
            // Die Fördermaschine steht auf der Seite, die von der Grube wegzeigt
            int dreh = s.x() == gr.x() ? 1 : 0;
            out.add(new Werk("foerderturm", s.x(), oben, s.z(), dreh, 52, s.oben() - s.unten(), g.schaechte().indexOf(s)));
        }
        for (MinenGelaende.Platz p : g.plaetze()) {
            MinenGelaende.Grube gr = g.netz(p.x(), p.z());
            int zu = richtungZu(p.x(), p.z(), gr.x(), gr.z());
            switch (p.art()) {
                case "kraftwerk" -> out.add(new Werk("kraftwerk", p.x(), p.y() + 1, p.z(), zu + 3, 36, 0, 0));
                case "brecher" -> out.add(new Werk("brecher", p.x(), p.y() + 1, p.z(), zu + 2, 42, 0, 0));
                case "siedlung", "lager" -> siedlung(out, p, r);
                default -> {
                }
            }
        }
        for (MinenGelaende.Grube gr : g.gruben()) {
            if (gr.riese()) {
                // Bandbrücken: vom Rand weit in die Grube hinein, am Ende abgebrochen
                int n = 0;
                for (int k = 0; k < 4; k++) {
                    double w = k * Math.PI / 2;
                    if (gr.nummer() == 0 && k == 2) continue;   // Westen gehört dem Bagger
                    int seite = (k % 2 == 0 ? 1 : -1) * (58 + r.nextInt(50));
                    int[] a = randPunkt(g, gr, k, seite, 14);
                    int lang = (int) (gr.r() * (n == 0 ? 1.05 : 0.45 + r.nextDouble() * 0.3));
                    out.add(new Werk("bandbruecke", a[0], oben, a[1], k + 2, lang + 8, lang, 4 + r.nextInt(14)));
                    n++;
                }
                // Kräne: zwei am Rand, einer auf halber Höhe
                for (int k = 0; k < 3; k++) {
                    double w = r.nextDouble() * 6.28;
                    if (gr.nummer() == 0) w = new double[]{2.45, -2.3, 0.9}[k];
                    double d = k == 2 ? g.rand(gr, w) * 0.72 : g.rand(gr, w) + 9;
                    int x = gr.x() + (int) (Math.cos(w) * d), z = gr.z() + (int) (Math.sin(w) * d);
                    out.add(new Werk("kran", x, boden(g, x, z), z, richtungZu(x, z, gr.x(), gr.z()), 46, 34 + r.nextInt(14), 30 + r.nextInt(12)));
                }
            } else {
                double w = r.nextDouble() * 6.28, d = g.rand(gr, w) + 7;
                int x = gr.x() + (int) (Math.cos(w) * d), z = gr.z() + (int) (Math.sin(w) * d);
                out.add(new Werk("kran", x, boden(g, x, z), z, richtungZu(x, z, gr.x(), gr.z()), 40, 24 + r.nextInt(8), 24 + r.nextInt(8)));
            }
            strasse(out, g, gr, r);
        }
        // Riesenbohrer im Bohrtunnel: Der Tunnel zeigt nach Westen, der Bohrkopf auch
        double[] b = g.bohrer();
        out.add(new Werk("bohrer", (int) b[0], (int) b[1], (int) b[2], 2, 40, 0, 0));
        int[] loch = g.bohrloch();
        out.add(new Werk("bohrloch", loch[0], loch[2], loch[1], 0, MinenGelaende.KUGEL_R + 6, loch[2] - loch[3], 0));
        int[] nest = g.nest();
        out.add(new Werk("gerippe", nest[0], nest[2], nest[1], 0, 42, 0, 0));
        return out;
    }

    /** Fahrzeuge und Flutlichter an der Fahrstraße einer Grube. */
    private static void strasse(List<Werk> out, MinenGelaende g, MinenGelaende.Grube gr, RandomSource r) {
        double n = Math.abs(gr.runden());
        int lampen = gr.riese() ? 34 : 8;
        for (int i = 1; i < lampen; i++) {
            double t = (i + 0.2 * r.nextDouble()) / lampen;
            double w = gr.start() + Math.signum(gr.runden()) * t * n * 2 * Math.PI;
            double d = g.rand(gr, w) - (t * (gr.r() - gr.rBoden())) * g.rand(gr, w) / gr.r() - 3;
            int x = gr.x() + (int) (Math.cos(w) * (d + 7)), z = gr.z() + (int) (Math.sin(w) * (d + 7));
            out.add(new Werk("flutmast", x, boden(g, x, z), z, richtungZu(x, z, gr.x(), gr.z()), 4, 6 + r.nextInt(3), 0));
            if (gr.riese() && i % 9 == 4) {
                int kx = gr.x() + (int) (Math.cos(w) * d), kz = gr.z() + (int) (Math.sin(w) * d);
                // Kipper längs zur Straße, also quer zur Richtung zur Mitte
                out.add(new Werk("kipper", kx, boden(g, kx, kz), kz, richtungZu(kx, kz, gr.x(), gr.z()) + 1 + (r.nextBoolean() ? 2 : 0), 13, r.nextInt(3), 0));
            }
        }
        // Flutlichter rund um den Rand
        for (int i = 0; i < (gr.riese() ? 26 : 7); i++) {
            double w = i * 2 * Math.PI / (gr.riese() ? 26 : 7) + 0.1;
            if (gr.nummer() == 0 && Math.cos(w) < -0.95) continue;
            double d = g.rand(gr, w) + 5;
            int x = gr.x() + (int) (Math.cos(w) * d), z = gr.z() + (int) (Math.sin(w) * d);
            out.add(new Werk("flutmast", x, boden(g, x, z), z, richtungZu(x, z, gr.x(), gr.z()), 4, 10 + r.nextInt(4), 0));
        }
        if (gr.riese()) for (int i = 0; i < 3; i++) {
            double w = r.nextDouble() * 6.28, d = g.rand(gr, w) * (0.35 + 0.5 * r.nextDouble());
            int x = gr.x() + (int) (Math.cos(w) * d), z = gr.z() + (int) (Math.sin(w) * d);
            out.add(new Werk("zug", x, boden(g, x, z), z, r.nextInt(4), 26, 2 + r.nextInt(3), 0));
        }
    }

    private static void siedlung(List<Werk> out, MinenGelaende.Platz p, RandomSource r) {
        int y = p.y() + 1;
        boolean gross = p.art().equals("siedlung");
        // Zwei Straßen im Kreuz, die Häuser stehen mit der Tür (+z) zur Straße
        int reihen = gross ? 3 : 1;
        int n = 0;
        for (int reihe = -reihen; reihe <= reihen; reihe += reihen == 1 ? 2 : 1) {
            if (reihe == 0) continue;
            for (int k = -2; k <= 2; k++) {
                int x = p.x() + k * 22 + (reihe & 1) * 5, z = p.z() + reihe * 22 + (reihe > 0 ? -6 : 6);
                if (Math.hypot(x - p.x(), z - p.z()) > p.r() - 9 || k == 0 && Math.abs(reihe) == 1) continue;
                int art = n == 1 ? 1 : n == 4 || !gross && n == 2 ? 2 : r.nextFloat() < 0.18f ? 3 : 0;
                out.add(new Werk("baracke", x, y, z, reihe > 0 ? 2 : 0, 14, art, 0));
                n++;
            }
        }
        out.add(new Werk("wasserturm", p.x() + (gross ? 6 : 14), y, p.z() - (gross ? 16 : 4), 0, 8, 0, 0));
        if (gross) out.add(new Werk("kapelle", p.x() - 74, y, p.z() + 4, 0, 24, 0, 0));
        for (int k = -4; k <= 4; k++) if (Math.abs(k * 15) < p.r() - 10) {
            out.add(new Werk("strommast", p.x() + k * 15 + 7, y, p.z() + 5, 0, 4, 6, k < 4 && Math.abs((k + 1) * 15) < p.r() - 10 ? 15 : 0));
        }
    }

    private static int boden(MinenGelaende g, int x, int z) {
        return (int) Math.floor(g.hoehe(x, z)) + 1;
    }

    /** Vierteldrehung, mit der +x im Bauwerk am ehesten zum Ziel zeigt. */
    private static int richtungZu(int x, int z, int zx, int zz) {
        int dx = zx - x, dz = zz - z;
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 0 : 2) : (dz > 0 ? 1 : 3);
    }

    /** Punkt am Rand auf der Seite k (0 Osten, 1 Süden …), um {@code seite} versetzt und {@code ab} Blöcke außerhalb. */
    private static int[] randPunkt(MinenGelaende g, MinenGelaende.Grube gr, int k, int seite, int ab) {
        int cx = (int) Math.round(Math.cos(k * Math.PI / 2)), cz = (int) Math.round(Math.sin(k * Math.PI / 2));
        for (int d = (int) (gr.r() * 1.3); d > 20; d--) {
            int x = gr.x() + cx * d + (cx == 0 ? seite : 0), z = gr.z() + cz * d + (cz == 0 ? seite : 0);
            if (g.innen(gr, x, z) > 0) return new int[]{x + cx * ab, z + cz * ab};
        }
        return new int[]{gr.x(), gr.z()};
    }

    // ------------------------------------------------------------------ Chunk gestalten

    public static void gestalten(ChunkAccess chunk, UniverseProfile p, int[][] tops, BlockPos.MutableBlockPos pos) {
        if (!(p.gelaende instanceof MinenGelaende g)) return;
        ChunkPos cp = chunk.getPos();
        Zeichner q = new Zeichner(chunk);
        wasser(chunk, g, pos);
        siedlungsBoden(chunk, g, tops, pos);
        streuen(q, g, tops, cp);
        for (MinenGelaende.Stollen s : g.stollen()) {
            int mx = (s.x0() + s.x1()) / 2, mz = (s.z0() + s.z1()) / 2;
            if (q.trifft(mx, mz, s.laenge() / 2 + 8)) stollen(q, g, s);
        }
        schlund(chunk, g, pos);
        for (Werk w : g.werke()) if (q.trifft(w.x(), w.z(), w.r())) bauen(q.bei(w.x(), w.y(), w.z(), w.dreh()), g, w);
    }

    private static void bauen(Zeichner q, MinenGelaende g, Werk w) {
        switch (w.art()) {
            case "bagger" -> Bauwerke.bagger(q, true);
            case "foerderturm" -> Bauwerke.foerderturm(q, w.a(), g.schaechte().get(w.b()).halte());
            case "kraftwerk" -> Bauwerke.kraftwerk(q);
            case "brecher" -> Bauwerke.brecherwerk(q);
            case "bandbruecke" -> Bauwerke.bandbruecke(q, g, w.a(), w.b(), true);
            case "kran" -> Bauwerke.kran(q, w.a(), w.b(), w.b() * 3 / 4, 12 + w.a() / 3);
            case "flutmast" -> Bauwerke.flutmast(q, w.a());
            case "kipper" -> Bauwerke.kipper(q, w.a() > 0);
            case "zug" -> Bauwerke.zug(q, w.a());
            case "baracke" -> Bauwerke.baracke(q, w.a());
            case "wasserturm" -> Bauwerke.wasserturm(q);
            case "kapelle" -> Bauwerke.kapelle(q);
            case "strommast" -> Bauwerke.strommast(q, 0, 0, 0, w.a(), w.b());
            case "bohrer" -> Bauwerke.bohrer(q);
            case "bohrloch" -> Bohrloch.bauen(q, w.a());
            case "gerippe" -> Bauwerke.gerippe(q);
            default -> {
            }
        }
    }

    /** Wasser auf den Sohlen und im Rostsee. */
    private static void wasser(ChunkAccess c, MinenGelaende g, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        BlockState w = Blocks.WATER.defaultBlockState();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            int spiegel = g.wasser(x, z);
            // Nur wo der Boden offen liegt: Tunnel, die unter dem Wasserspiegel weiterlaufen, bleiben trocken
            if (spiegel == Integer.MIN_VALUE || g.hoehe(x, z) >= spiegel) continue;
            for (int y = spiegel; y > c.getMinBuildHeight() + 1; y--) {
                if (!c.getBlockState(pos.set(x, y, z)).isAir()) break;
                c.setBlockState(pos, w, false);
            }
        }
    }

    // ------------------------------------------------------------------ Boden: Stümpfe, Schrott, Wege

    private static void siedlungsBoden(ChunkAccess c, MinenGelaende g, int[][] tops, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        for (MinenGelaende.Platz p : g.plaetze()) {
            if (!p.art().equals("siedlung") && !p.art().equals("lager")) continue;
            if (Math.hypot(cp.getMinBlockX() + 8 - p.x(), cp.getMinBlockZ() + 8 - p.z()) > p.r() + 16) continue;
            for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
                int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz, dx = x - p.x(), dz = z - p.z();
                if (Math.hypot(dx, dz) > p.r() || tops[lx][lz] < 0) continue;
                boolean weg = Math.abs(dz) <= 3 || Math.abs(dx) <= 2 || Math.floorMod(dz + 33, 44) < 3 && Math.abs(dz) > 20;
                double w = MinenGelaende.einheit(MinenGelaende.hash(x, z, 0x574547L), 0);
                if (weg) c.setBlockState(pos.set(x, tops[lx][lz], z), (w < 0.5 ? Blocks.GRAVEL : w < 0.8 ? Blocks.COBBLESTONE : Blocks.PACKED_MUD).defaultBlockState(), false);
            }
        }
    }

    private static void streuen(Zeichner q, MinenGelaende g, int[][] tops, ChunkPos cp) {
        // Einzelne Blöcke und Büsche
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int top = tops[lx][lz];
            if (top == Integer.MIN_VALUE || top < -80) continue;
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            if (top < g.wasser(x, z)) continue;
            long h = MinenGelaende.hash(x, z, 0x53545245L);
            double w = MinenGelaende.einheit(h, 0);
            q.bei(x, top + 1, z, (int) (h >>> 60));
            MinenGelaende.Region reg = g.region(x, top, z);
            if (reg == MinenGelaende.Region.SIEDLUNG) continue;
            double busch = reg == MinenGelaende.Region.STUMPFWALD ? 0.05 : reg == MinenGelaende.Region.ROSTSEE ? 0.03 : 0.012;
            if (w < busch) {
                q.dazu(0, 0, 0, Blocks.DEAD_BUSH);
            } else if (w < busch + 0.0016) {
                q.dazu(0, 0, 0, ModMinen.ROSTBLECH_STUFE.get());
            } else if (w < busch + 0.0024) {
                q.dazu(0, 0, 0, Blocks.BARREL);
            }
        }
        // Größere Stücke, die über Chunkgrenzen reichen: ein Raster von 11 Blöcken
        final int zelle = 11;
        for (int gx = Math.floorDiv(cp.getMinBlockX() - 8, zelle); gx <= Math.floorDiv(cp.getMaxBlockX() + 8, zelle); gx++) {
            for (int gz = Math.floorDiv(cp.getMinBlockZ() - 8, zelle); gz <= Math.floorDiv(cp.getMaxBlockZ() + 8, zelle); gz++) {
                long h = MinenGelaende.hash(gx, gz, 0x475253L);
                int x = gx * zelle + (int) (MinenGelaende.einheit(h, 0) * 9), z = gz * zelle + (int) (MinenGelaende.einheit(h, 16) * 9);
                double w = MinenGelaende.einheit(h, 32);
                MinenGelaende.Region reg = g.region(x, 127, z);
                boolean wald = reg == MinenGelaende.Region.STUMPFWALD;
                if (w > (wald ? 0.75 : reg == MinenGelaende.Region.ROSTSEE ? 0.12 : reg == MinenGelaende.Region.HALDEN ? 0.06 : 0.10)) continue;
                if (g.grubeBei(x, z) != null && g.innen(g.grubeBei(x, z), x, z) > -8) continue;
                boolean platz = false;
                for (MinenGelaende.Platz p : g.plaetze()) if (Math.hypot(x - p.x(), z - p.z()) < p.r() + 6) platz = true;
                if (platz) continue;
                int y = boden(g, x, z);
                if (y <= g.wasser(x, z) - 2) continue;
                q.bei(x, y, z, (int) (h >>> 62));
                double art = MinenGelaende.einheit(h, 40);
                if (wald) {
                    if (art < 0.52) stumpf(q, art < 0.12);
                    else if (art < 0.86) baum(q, 6 + (int) (art * 100) % 9, h);
                    else gefallen(q, 5 + (int) (art * 100) % 6);
                } else if (reg == MinenGelaende.Region.ROSTSEE) {
                    if (art < 0.5) baum(q, 5 + (int) (art * 100) % 6, h);
                    else rohr(q, 8 + (int) (art * 100) % 7);
                } else {
                    if (art < 0.4) felsen(q, h);
                    else if (art < 0.65) rohr(q, 6 + (int) (art * 100) % 9);
                    else if (art < 0.8) schrott(q);
                    else stumpf(q, false);
                }
            }
        }
    }

    private static void stumpf(Zeichner q, boolean dick) {
        int n = dick ? 1 : 0;
        for (int x = 0; x <= n; x++) for (int z = 0; z <= n; z++) for (int y = -2; y <= (x + z == 1 ? 1 : 0); y++) q.set(x, y, z, q.saeule(Blocks.DARK_OAK_LOG, 1));
        q.dazu(-1, 0, 0, Blocks.AIR);
        q.set(-1, -1, 0, Blocks.PODZOL);
        q.set(n + 1, -1, n, Blocks.PODZOL);
        q.set(0, -1, -1, Blocks.PODZOL);
    }

    /** Toter Baum ohne Laub, der Wipfel ist abgebrochen. */
    private static void baum(Zeichner q, int hoch, long h) {
        for (int y = -2; y <= hoch; y++) q.set(0, y, 0, q.saeule(y > hoch * 0.6 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_LOG, 1));
        for (int k = 0; k < 3; k++) {
            int y = hoch - 1 - k * 2 - (int) (MinenGelaende.einheit(h, k * 9) * 2);
            if (y < 2) break;
            int dx = k == 0 ? 1 : k == 1 ? -1 : 0, dz = k == 2 ? 1 : 0, l = 1 + (int) (MinenGelaende.einheit(h, 8 + k * 7) * 2.9);
            for (int i = 1; i <= l; i++) q.dazu(dx * i, y + (i > 1 ? 1 : 0), dz * i, q.saeule(Blocks.STRIPPED_DARK_OAK_LOG, dx != 0 ? 0 : 2));
        }
    }

    private static void gefallen(Zeichner q, int lang) {
        for (int x = 0; x < lang; x++) q.dazu(x, 0, 0, q.saeule(x > lang - 3 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_LOG, 0));
        for (int y = -1; y <= 1; y++) q.set(-2, y, 0, q.saeule(Blocks.DARK_OAK_LOG, 1));
    }

    private static void rohr(Zeichner q, int lang) {
        for (int x = 0; x < lang; x++) for (int y = 0; y <= 2; y++) for (int z = 0; z <= 2; z++) {
            if (y == 1 && z == 1 || (y != 1 && z != 1)) continue;
            q.dazu(x, y - (x > lang - 4 ? 1 : 0), z, x % 5 == 0 ? ModMinen.STAHLBLECH.get() : ModMinen.ROSTBLECH.get());
        }
    }

    private static void schrott(Zeichner q) {
        q.set(0, 0, 0, ModMinen.ROSTBLECH.get());
        q.set(1, 0, 0, q.saeule(ModMinen.STAHLTRAEGER.get(), 0));
        q.set(2, 0, 0, q.saeule(ModMinen.STAHLTRAEGER.get(), 0));
        q.set(0, 1, 0, q.treppe(ModMinen.ROSTBLECH_TREPPE.get(), 0));
        q.set(0, 0, 1, ModMinen.ROSTGITTER.get());
        q.set(1, 0, 1, Blocks.BARREL);
        q.set(-1, 0, 1, ModMinen.MASCHINENBLECH_STUFE.get());
    }

    private static void felsen(Zeichner q, long h) {
        double r = 1.3 + 1.5 * MinenGelaende.einheit(h, 4);
        for (int x = -3; x <= 3; x++) for (int y = -2; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            if (Math.hypot(Math.hypot(x, y * 1.2), z * 0.9) < r) q.set(x, y, z, ((x + y * 2 + z) & 3) == 0 ? Blocks.TERRACOTTA : Blocks.GRANITE);
        }
    }

    // ------------------------------------------------------------------ Stollen

    /**
     * Ein Stollen: 5 breit, 4 hoch, Holzausbau alle 5 Blöcke, Gleis in der Mitte. Hauptstollen haben Grubengleis und
     * mehr Lampen, Nebenstollen sind dunkler und manchmal verschüttet.
     */
    private static void stollen(Zeichner q, MinenGelaende g, MinenGelaende.Stollen s) {
        int lang = s.laenge();
        int dreh = s.laengsX() ? (s.x1() > s.x0() ? 0 : 2) : (s.z1() > s.z0() ? 1 : 3);
        q.bei(s.x0(), s.y(), s.z0(), dreh);
        long hs = zahl(s);
        boolean verschuettet = !s.haupt() && MinenGelaende.einheit(hs, 0) < 0.35;
        int bruch = verschuettet ? (int) (lang * (0.35 + 0.4 * MinenGelaende.einheit(hs, 16))) : -99;
        for (int x = s.haupt() ? -2 : 0; x <= lang; x++) {
            double w = zuf(q, x, 0, 1);
            for (int z = -3; z <= 3; z++) {
                int hoch = Math.abs(z) == 3 ? (zuf(q, x, z, 2) < 0.35 ? 2 : 0) : 4 + (Math.abs(z) < 2 && zuf(q, x, z, 3) < 0.25 ? 1 : 0);
                for (int y = 1; y <= hoch; y++) if (!q.hole(x, y, z).is(ModMinen.GRUBENLAMPE.get())) q.set(x, y, z, Blocks.AIR);
                if (Math.abs(z) < 3) {
                    double b = zuf(q, x, z, 4);
                    q.set(x, 0, z, b < 0.4 ? Blocks.GRAVEL : b < 0.62 ? Blocks.COBBLED_DEEPSLATE : b < 0.72 ? ModMinen.ROSTSCHOTTER.get() : Blocks.TUFF);
                }
            }
            // Gleis: im Hauptstollen Grubengleis mit Strom, mit Lücken
            boolean gleis = s.haupt() ? w > 0.04 : zuf(q, x / 6, 0, 5) > 0.35;
            if (gleis && Math.abs(x - bruch) > 3) {
                RailShape form = s.laengsX() ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH;
                q.set(x, 1, 0, s.haupt() ? ModMinen.GRUBENGLEIS.get().defaultBlockState().setValue(PoweredRailBlock.SHAPE, form)
                        : Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, form));
                if (x % 2 == 0) q.set(x, 0, 0, Blocks.SPRUCE_PLANKS);
            }
            // Ausbau
            if (x % 5 == 0) {
                boolean kaputt = zuf(q, x, 0, 6) < 0.12;
                for (int z = -2; z <= 2; z += 4) for (int y = 1; y <= 3; y++) if (!(kaputt && z > 0 && y > 1)) q.set(x, y, z, q.saeule(Blocks.STRIPPED_SPRUCE_LOG, 1));
                for (int z = -2; z <= (kaputt ? 0 : 2); z++) q.set(x, 4, z, q.saeule(Blocks.SPRUCE_LOG, 2));
                if (x % (s.haupt() ? 10 : 20) == 0) q.set(x, 3, 0, q.an(ModMinen.GRUBENLAMPE.get(), 5));
                if (!s.haupt() && zuf(q, x, 1, 7) < 0.3) q.set(x + 1, 3, 2, Blocks.COBWEB);
            }
            // Dinge am Rand
            double d = zuf(q, x, 2, 8);
            if (x % 5 == 2 && x > 6) {
                if (d < 0.07) q.set(x, 1, 2, Blocks.BARREL);
                else if (d < 0.10) q.set(x, 1, -2, q.waag(Blocks.CHEST, 1));
                else if (d < 0.22) q.set(x, 1, 2, Blocks.GRAVEL);
                else if (d < 0.27) q.set(x, 1, -2, ModMinen.TIEFENERZ.get());
            }
            // Angeschnittene Adern in den Wänden: Deshalb wurde hier gegraben
            for (int seite = -1; seite <= 1; seite += 2) {
                double a = zuf(q, x / 4, seite, 14);
                if (x % 5 == 0 || a > 0.23) continue;
                for (int y = 1; y <= 3; y++) {
                    if (zuf(q, x, y * 5 + seite, 15) > 0.62) continue;
                    int z = seite * (q.hole(x, y, seite * 3).isAir() ? 4 : 3);
                    if (!q.hole(x, y, z).isAir()) q.set(x, y, z, stollenErz(s.y(), a / 0.23));
                }
            }
            // Einsturz
            if (Math.abs(x - bruch) <= 3) for (int z = -2; z <= 2; z++) for (int y = 1; y <= 4; y++) {
                if (zuf(q, x, y * 7 + z, 9) < 1.15 - Math.abs(x - bruch) * 0.2 - y * 0.06) q.set(x, y, z, zuf(q, x, y + z * 3, 10) < 0.6 ? Blocks.GRAVEL : Blocks.COBBLED_DEEPSLATE);
            }
        }
        // Eingang an der Grubenwand: Betonportal mit Nummer
        if (s.haupt() && !schachtNahe(g, s)) {
            for (int x = -2; x <= 0; x++) {
                for (int y = 1; y <= 6; y++) for (int z = -4; z <= 4; z++) {
                    if (Math.abs(z) <= 2 && y <= 4) continue;
                    q.set(x, y, z, y == 6 ? ModMinen.WARNSTREIFEN.get() : Blocks.STONE_BRICKS);
                }
            }
            q.set(-3, 5, 0, q.an(ModMinen.GRUBENLAMPE.get(), 2));
            q.set(-3, 3, 3, q.an(ModMinen.WARNPLAKAT.get(), 2));
        }
        // Bunker: Ende eines Nebenstollens auf der mittleren Sohle
        if (hatBunker(s)) bunker(q, lang);
    }

    /** Je tiefer die Sohle, desto wertvoller. */
    private static BlockState stollenErz(int y, double w) {
        Block b = y > 40 ? w < 0.3 ? Blocks.COAL_ORE : w < 0.6 ? Blocks.IRON_ORE : w < 0.85 ? Blocks.COPPER_ORE : ModMinen.TIEFENERZ.get()
                : y > 0 ? w < 0.3 ? Blocks.IRON_ORE : w < 0.6 ? ModMinen.TIEFENERZ.get() : w < 0.8 ? Blocks.REDSTONE_ORE : Blocks.GOLD_ORE
                : w < 0.45 ? ModMinen.TIEFENERZ.get() : w < 0.65 ? Blocks.DEEPSLATE_GOLD_ORE : w < 0.82 ? Blocks.DEEPSLATE_REDSTONE_ORE
                : w < 0.92 ? Blocks.DEEPSLATE_LAPIS_ORE : Blocks.DEEPSLATE_DIAMOND_ORE;
        return b.defaultBlockState();
    }

    private static long zahl(MinenGelaende.Stollen s) {
        return MinenGelaende.hash(s.x0() * 7L + s.y(), s.z0() * 7L + s.x1(), 0x5354L);
    }

    /** Endet dieser Nebenstollen an einem Schutzbunker? */
    public static boolean hatBunker(MinenGelaende.Stollen s) {
        long hs = zahl(s);
        return !s.haupt() && MinenGelaende.einheit(hs, 0) >= 0.35 && MinenGelaende.einheit(hs, 24) < 0.22;
    }

    private static boolean schachtNahe(MinenGelaende g, MinenGelaende.Stollen s) {
        for (MinenGelaende.Schacht k : g.schaechte()) if (Math.hypot(k.x() - s.x0(), k.z() - s.z0()) < 8) return true;
        return false;
    }

    private static double zuf(Zeichner q, int x, int z, long salz) {
        return MinenGelaende.einheit(MinenGelaende.hash(q.weltX(x, z) * 13L + q.weltY(0), q.weltZ(x, z), 0x5A55L + salz), 8);
    }

    /** Schutzbunker (M13-14): Stahltür, Vorräte, und Kratzspuren auf der Innenseite. */
    private static void bunker(Zeichner q, int lang) {
        int a = lang + 1, e = lang + 9;
        BlockState beton = ModMinen.STAHLBLECH.get().defaultBlockState();
        q.huelle(a, 0, -4, e, 5, 4, beton);
        q.leer(a + 1, 1, -3, e - 1, 4, 3);
        for (int x = a - 2; x <= a; x++) for (int z = -2; z <= 2; z++) for (int y = 1; y <= 4; y++) if (x == a || Math.abs(z) > 0 && y > 0 && x > a - 1) q.set(x, y, z, beton);
        BlockState tuer = ModMinen.BUNKERTUER.get().defaultBlockState();
        q.set(a, 1, 0, q.tuer(tuer, false));
        q.set(a, 2, 0, q.tuer(tuer, true));
        q.set(a - 1, 4, 0, q.an(ModMinen.WARNLEUCHTE.get(), 2));
        q.set(a - 1, 2, 1, q.an(ModMinen.WARNPLAKAT.get(), 2));
        // Kratzspuren von innen, an Tür und Wänden
        for (int z = -2; z <= 2; z++) for (int y = 1; y <= 3; y++) if (z != 0 && zuf(q, a, y * 5 + z, 20) < 0.7) q.set(a + 1, y, z, q.an(ModMinen.KRATZSPUREN.get(), 0));
        for (int x = a + 1; x < e; x++) for (int s = -1; s <= 1; s += 2) if (zuf(q, x, s, 21) < 0.35) q.set(x, 2, s * 3, q.an(ModMinen.KRATZSPUREN.get(), s > 0 ? 3 : 1));
        q.set(e - 1, 1, -3, Blocks.CHEST.defaultBlockState());
        q.set(e - 1, 1, -2, Blocks.BARREL);
        q.set(e - 2, 1, 3, Blocks.GRAY_WOOL);
        q.set(e - 3, 1, 3, Blocks.GRAY_CARPET);
        q.set(e - 1, 1, 2, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.HAS_BOOK, true));
        q.set(a + 4, 1, 0, Blocks.BONE_BLOCK);
        q.set(e - 4, 4, 0, q.an(ModMinen.GRUBENLAMPE.get(), 5));
        q.set(e - 1, 3, 0, q.an(ModMinen.STEMPELUHR.get(), 2));
    }

    // ------------------------------------------------------------------ Schlund

    /** Tropfsteine, Kratzspuren, Knochen und bleiche Kristalle im Schlund. */
    private static void schlund(ChunkAccess c, MinenGelaende g, BlockPos.MutableBlockPos pos) {
        ChunkPos cp = c.getPos();
        MinenGelaende.Grube b = g.gruben().get(0);
        if (Math.hypot(cp.getMinBlockX() + 8 - b.x(), cp.getMinBlockZ() + 8 - b.z()) > 430) return;
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = cp.getMinBlockX() + lx, z = cp.getMinBlockZ() + lz;
            boolean festDrueber = true;
            for (int y = MinenGelaende.SCHLUND_Y; y > c.getMinBuildHeight() + 3; y--) {
                boolean luft = c.getBlockState(pos.set(x, y, z)).isAir();
                long h = MinenGelaende.hash(x * 31L + y, z, 0x5A41L);
                double w = MinenGelaende.einheit(h, 0);
                double nest = g.klumpen(3, x, z);
                if (luft && festDrueber && w < (nest > 0.2 ? 0.05 : 0.012)) {
                    // hängende Steinnadel
                    int l = 1 + (int) (MinenGelaende.einheit(h, 16) * MinenGelaende.einheit(h, 16) * 11);
                    for (int k = 0; k < l; k++) {
                        if (!c.getBlockState(pos.set(x, y - k, z)).isAir()) break;
                        c.setBlockState(pos, (k > l - 2 ? Blocks.COBBLED_DEEPSLATE_WALL : Blocks.DEEPSLATE).defaultBlockState(), false);
                    }
                } else if (!luft && !festDrueber) {
                    if (w < (nest > 0.2 ? 0.012 : 0.003)) saeule(c, pos, x, y + 1, z, 2 + (int) (MinenGelaende.einheit(h, 16) * 5));
                    else if (w < 0.0142) c.setBlockState(pos.set(x, y + 1, z), Blocks.BONE_BLOCK.defaultBlockState(), false);
                    else if (w > 0.80 && g.klumpen(4, x, z) > 0.52 || w > 0.9985) c.setBlockState(pos.set(x, y + 1, z), ModMinen.BLINDSCHIRM.get().defaultBlockState(), false);
                    else if (w < 0.0155) c.setBlockState(pos.set(x, y + 1, z), ModMinen.TIEFENERZ.get().defaultBlockState(), false);
                }
                // Wände: Adern nur dort, wo der Fels offen liegt
                if (!luft && (lx > 0 && c.getBlockState(pos.set(x - 1, y, z)).isAir() || lx < 15 && c.getBlockState(pos.set(x + 1, y, z)).isAir()
                        || lz > 0 && c.getBlockState(pos.set(x, y, z - 1)).isAir() || lz < 15 && c.getBlockState(pos.set(x, y, z + 1)).isAir())
                        && c.getBlockState(pos.set(x, y, z)).is(Blocks.DEEPSLATE) | c.getBlockState(pos).is(Blocks.SMOOTH_BASALT)
                        | c.getBlockState(pos).is(Blocks.BLACKSTONE) | c.getBlockState(pos).is(Blocks.COBBLED_DEEPSLATE)) {
                    BlockState erz = g.ader(x, y, z);
                    if (erz != null) c.setBlockState(pos, erz, false);
                }
                festDrueber = !luft;
            }
        }
    }

    private static void saeule(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int y, int z, int hoch) {
        for (int k = 0; k < hoch; k++) {
            if (!c.getBlockState(pos.set(x, y + k, z)).isAir()) return;
            Block b = k == hoch - 1 ? Blocks.COBBLED_DEEPSLATE_WALL : Blocks.DEEPSLATE;
            c.setBlockState(pos, b.defaultBlockState(), false);
        }
    }

    /** Förderkörbe und Tiere, sobald der Chunk fertig ist. */
    public static void beleben(WorldGenRegion region, UniverseProfile p) {
        if (p.gelaende instanceof MinenGelaende g) dev.riftverse.minen.MinenLeben.beleben(region, g);
    }
}
