package dev.riftverse.universe.weite;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.loot.LootTable;

/** Schreibt Bauwerke der weiten Welten in einen Chunk; alles, was daneben läge, überspringt er (der Nachbar baut es). */
final class Setzer {
    private final ChunkAccess chunk;
    private final BlockPos.MutableBlockPos pos;
    private final int x0, z0;
    /** Inhalt der nächsten Kisten und Fässer. */
    ResourceKey<LootTable> beute;
    final RandomSource zufall;

    Setzer(ChunkAccess chunk, BlockPos.MutableBlockPos pos, RandomSource zufall) {
        this.chunk = chunk;
        this.pos = pos;
        this.zufall = zufall;
        this.x0 = chunk.getPos().getMinBlockX();
        this.z0 = chunk.getPos().getMinBlockZ();
    }

    boolean drin(int x, int z) {
        return x >= x0 && x <= x0 + 15 && z >= z0 && z <= z0 + 15;
    }

    void set(int x, int y, int z, Block b) {
        set(x, y, z, b.defaultBlockState());
    }

    void set(int x, int y, int z, BlockState st) {
        if (!drin(x, z) || y <= chunk.getMinBuildHeight() || y >= chunk.getMinBuildHeight() + chunk.getHeight()) return;
        pos.set(x, y, z);
        BlockState alt = chunk.setBlockState(pos, st, false);
        if (st.hasBlockEntity() && st.getBlock() instanceof EntityBlock eb) {
            BlockEntity be = eb.newBlockEntity(pos.immutable(), st);
            if (be == null) return;
            if (be instanceof RandomizableContainerBlockEntity k && beute != null) k.setLootTable(beute, zufall.nextLong());
            chunk.setBlockEntity(be);
        } else if (alt != null && alt.hasBlockEntity()) {
            chunk.removeBlockEntity(pos);
        }
    }

    BlockState bei(int x, int y, int z) {
        return drin(x, z) ? chunk.getBlockState(pos.set(x, y, z)) : null;
    }

    /** Nur in Luft und Pflanzen. */
    void frei(int x, int y, int z, BlockState st) {
        BlockState alt = bei(x, y, z);
        if (alt != null && (alt.isAir() || alt.canBeReplaced())) set(x, y, z, st);
    }
}
