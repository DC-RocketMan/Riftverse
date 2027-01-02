import dev.riftverse.universe.*;
import java.util.*;
import java.util.stream.IntStream;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Ein generierter Ausschnitt als Voxelfeld. Koordinaten im Feld beginnen bei 0, siehe x0/minY/z0. */
final class Welt {
    final int x0, z0, minY, sx, sz, h;
    final short[] v;
    final byte[] brick;
    final int bx, by, bz;
    final List<BlockState> palette = new ArrayList<>();
    Material[] mat;
    byte[] licht;
    double msProChunk;
    /** Gras- und Laubfarbe je Spalte, nur in Steppe und Wüste mit ihren Unterbiomen. */
    int[] gras, laub;

    void farben(dev.riftverse.universe.weite.Landschaft l, java.util.function.Function<String, int[]> biom) {
        var orte = dev.riftverse.universe.weite.Landschaft.Ort.values();
        int[][] f = new int[orte.length][];
        for (var o : orte) f[o.ordinal()] = biom.apply(o.biom);
        gras = new int[sx * sz];
        laub = new int[sx * sz];
        IntStream.range(0, sz).parallel().forEach(z -> {
            for (int x = 0; x < sx; x++) {
                int[] s = new int[6];
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    int[] q = f[l.ort(x0 + x + dx * 4, z0 + z + dz * 4).ordinal()];
                    for (int k = 0; k < 2; k++) for (int c = 0; c < 3; c++) s[k * 3 + c] += q[2 + k] >> 16 - 8 * c & 255;
                }
                float q = l.relief(x0 + x + .5, z0 + z + .5) / 9;
                gras[z * sx + x] = (int) Math.min(255, s[0] * q) << 16 | (int) Math.min(255, s[1] * q) << 8 | (int) Math.min(255, s[2] * q);
                laub[z * sx + x] = s[3] / 9 << 16 | s[4] / 9 << 8 | s[5] / 9;
            }
        });
    }

    Welt(UniverseType typ, int mx, int mz, int radius) {
        int c0 = Math.floorDiv(mx - radius, 16), c1 = Math.floorDiv(mx + radius - 1, 16);
        int d0 = Math.floorDiv(mz - radius, 16), d1 = Math.floorDiv(mz + radius - 1, 16);
        x0 = c0 * 16; z0 = d0 * 16; minY = typ.minY(); h = typ.height();
        sx = (c1 - c0 + 1) * 16; sz = (d1 - d0 + 1) * 16;
        v = new short[sx * sz * h];
        bx = sx / 8; by = h / 8; bz = sz / 8;
        brick = new byte[bx * by * bz];
        MultiverseChunkGenerator gen = new MultiverseChunkGenerator(new BiomeSource(), typ);
        Map<BlockState, Short> idx = new IdentityHashMap<>();
        palette.add(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        idx.put(palette.get(0), (short) 0);
        int nx = c1 - c0 + 1, nz = d1 - d0 + 1;
        long[] zeit = new long[nx * nz];
        IntStream.range(0, nx * nz).parallel().forEach(i -> {
            int cx = i % nx, cz = i / nx;
            ChunkAccess ch = new ChunkAccess(new ChunkPos(c0 + cx, d0 + cz), minY, h);
            long t = System.nanoTime();
            gen.fillFromNoise(null, null, null, ch).join();
            zeit[i] = System.nanoTime() - t;
            LevelChunkSection[] sec = ch.getSections();
            BlockState letzter = null;
            short li = 0;
            for (int y = 0; y < h; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                BlockState s = sec[y >> 4].getBlockState(x, y & 15, z);
                if (s != letzter) {
                    synchronized (idx) {
                        Short k = idx.get(s);
                        if (k == null) { k = (short) palette.size(); palette.add(s); idx.put(s, k); }
                        li = k;
                    }
                    letzter = s;
                }
                if (li != 0) {
                    int X = cx * 16 + x, Z = cz * 16 + z;
                    v[(y * sz + Z) * sx + X] = li;
                    brick[((y >> 3) * bz + (Z >> 3)) * bx + (X >> 3)] = 1;
                }
            }
        });
        Arrays.sort(zeit);
        msProChunk = zeit[zeit.length / 2] / 1e6;
    }

    void materialien(boolean nacht) {
        mat = new Material[palette.size()];
        for (int i = 0; i < mat.length; i++) mat[i] = new Material(palette.get(i), nacht);
    }

    int bei(int x, int y, int z) {
        return x < 0 || y < 0 || z < 0 || x >= sx || y >= h || z >= sz ? 0 : v[(y * sz + z) * sx + x] & 0xFFFF;
    }

    Material m(int x, int y, int z) { return mat[bei(x, y, z)]; }

    /** Verdeckt die Nachbarn (für Umgebungsschatten und die Suche nach dem Boden). */
    boolean fest(int x, int y, int z) {
        Material.Art a = m(x, y, z).art;
        return a == Material.Art.VOLL || a == Material.Art.LAUB;
    }

    /** Oberster fester Block (Feldkoordinate) oder -1. */
    int oben(int x, int z) {
        if (x < 0 || z < 0 || x >= sx || z >= sz) return -1;
        for (int y = h - 1; y >= 0; y--) if (m(x, y, z).art == Material.Art.VOLL) return y;
        return -1;
    }

    /** Blocklicht wie im Spiel: je Block eine Stufe weniger. */
    void beleuchten() {
        licht = new byte[v.length];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int y = 0; y < h; y++) for (int z = 0; z < sz; z++) for (int x = 0; x < sx; x++) {
            int l = m(x, y, z).licht;
            if (l > 1) { licht[(y * sz + z) * sx + x] = (byte) l; q.add(new int[]{x, y, z}); }
        }
        int[][] d = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty()) {
            int[] p = q.poll();
            int l = licht[(p[1] * sz + p[2]) * sx + p[0]];
            if (l <= 1) continue;
            for (int[] e : d) {
                int x = p[0] + e[0], y = p[1] + e[1], z = p[2] + e[2];
                if (x < 0 || y < 0 || z < 0 || x >= sx || y >= h || z >= sz || m(x, y, z).art == Material.Art.VOLL) continue;
                int i = (y * sz + z) * sx + x;
                if (licht[i] < l - 1) { licht[i] = (byte) (l - 1); q.add(new int[]{x, y, z}); }
            }
        }
    }
}
