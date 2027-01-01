package dev.riftverse.weiss;

import dev.riftverse.registry.ModHimmel;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Die Weiße Ebene (Meilenstein 14a, M14-08 und M14-09): eine Fläche bis zum Ende des Universums, auf der nichts ist. Nur vier
 * schwarze Würfel aus 3 × 3 × 3 Blöcken liegen irgendwo darauf, etwa einer je 2000 × 2000 Blöcke. Hier steht das Gelände, die
 * Suche nach dem nächsten Würfel übernimmt {@link WeissesHerz}.
 */
public final class WeisseEbene {
    /** Oberster weißer Block. */
    public static final int BODEN = 64;
    /** Vier Felder je Universum, 2 × 2. */
    public static final int FELDER = 2, FELD = Multiverse.CELL / FELDER;
    /** So weit bleiben die Würfel vom Rand ihres Felds weg, und damit auch von der Ankunft in der Mitte des Universums. */
    private static final int RAND = 280;

    private WeisseEbene() {
    }

    /** Mitte des Würfels in diesem Feld (0 bis 3). */
    public static BlockPos wuerfel(UniverseId id, int feld) {
        long h = UniverseId.mix(id.seed() ^ (0x57554552L + feld * 0x9E3779B97F4A7C15L));
        int fx = feld % FELDER, fz = feld / FELDER, breit = FELD - 2 * RAND;
        int x = id.cellX() * Multiverse.CELL + fx * FELD + RAND + (int) Math.floorMod(h, (long) breit);
        int z = id.cellZ() * Multiverse.CELL + fz * FELD + RAND + (int) Math.floorMod(h >>> 24, (long) breit);
        return new BlockPos(x, BODEN + 2, z);
    }

    public static int anzahl() {
        return FELDER * FELDER;
    }

    /** Füllt einen Chunk: Grundgestein, Weiß, und falls er hier liegt, ein Stück Würfel. */
    public static void fuellen(ChunkAccess chunk, UniverseId id) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), minY = chunk.getMinBuildHeight();
        BlockState weiss = ModHimmel.LEERGRUND.get().defaultBlockState(), grund = Blocks.BEDROCK.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                if (Multiverse.inBorder(x, z)) continue;
                for (int y = minY; y <= BODEN; y++) chunk.setBlockState(pos.set(x, y, z), y == minY ? grund : weiss, false);
            }
        }
        BlockState schwarz = ModHimmel.SCHWARZER_WUERFEL.get().defaultBlockState();
        for (int feld = 0; feld < anzahl(); feld++) {
            BlockPos m = wuerfel(id, feld);
            if (m.getX() + 1 < x0 || m.getX() - 1 > x0 + 15 || m.getZ() + 1 < z0 || m.getZ() - 1 > z0 + 15) continue;
            for (int x = Math.max(x0, m.getX() - 1); x <= Math.min(x0 + 15, m.getX() + 1); x++) {
                for (int z = Math.max(z0, m.getZ() - 1); z <= Math.min(z0 + 15, m.getZ() + 1); z++) {
                    for (int y = m.getY() - 1; y <= m.getY() + 1; y++) chunk.setBlockState(pos.set(x, y, z), schwarz, false);
                }
            }
        }
    }
}
