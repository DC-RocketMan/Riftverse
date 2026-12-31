package dev.riftverse.lumora.tier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.WorldgenRandom;

/** Wo die Tiere von Lumora erscheinen dürfen (Meilenstein 12b). */
public final class LumoraSpawn {
    private LumoraSpawn() {
    }

    /** Setzt beim Erzeugen eines Chunks manchmal gleich eine Herde hinein, wie Minecraft in der Oberwelt. */
    public static void ersteHerden(WorldGenRegion level) {
        ChunkPos cp = level.getCenter();
        WorldgenRandom r = new WorldgenRandom(new LegacyRandomSource(RandomSupport.generateUniqueSeed()));
        r.setDecorationSeed(level.getSeed(), cp.getMinBlockX(), cp.getMinBlockZ());
        NaturalSpawner.spawnMobsForChunkGeneration(level, level.getBiome(cp.getWorldPosition().atY(level.getMaxBuildHeight() - 1)), cp, r);
    }

    /** Auf Erde aller Art (Gras, Moos, Podsol, Myzel, Schlamm), bei jedem Licht: der Waldboden ist dunkel. */
    public static boolean boden(EntityType<? extends Mob> typ, LevelAccessor level, MobSpawnType grund, BlockPos pos, RandomSource random) {
        return grund == MobSpawnType.SPAWNER || level.getBlockState(pos.below()).is(BlockTags.DIRT);
    }
}
