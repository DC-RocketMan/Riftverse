package dev.riftverse.lumora.tier;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Wo die Tiere von Lumora stehen dürfen (Meilenstein 12b). Wann und wie viele kommen, regelt {@link LumoraBestand}. */
public final class LumoraSpawn {
    private LumoraSpawn() {
    }

    /** Auf Erde aller Art (Gras, Moos, Podsol, Myzel, Schlamm), bei jedem Licht: der Waldboden ist dunkel. */
    public static boolean boden(EntityType<? extends Mob> typ, LevelAccessor level, MobSpawnType grund, BlockPos pos, RandomSource random) {
        return grund == MobSpawnType.SPAWNER || level.getBlockState(pos.below()).is(BlockTags.DIRT);
    }

    /**
     * Höhe über dem Boden an dieser Stelle, höchstens {@code maxY}. So findet man den Waldboden unter den schwebenden
     * Bergen. Wasser zählt nicht als Boden, Laub auch nicht.
     */
    public static int bodenUnter(Level level, int x, int z, int maxY) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Math.min(maxY, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z)), z);
        while (p.getY() > level.getMinBuildHeight()) {
            BlockState s = level.getBlockState(p);
            if (s.blocksMotion() && !(s.getBlock() instanceof LeavesBlock)) return p.getY() + 1;
            p.move(0, -1, 0);
        }
        return level.getMinBuildHeight();
    }
}
