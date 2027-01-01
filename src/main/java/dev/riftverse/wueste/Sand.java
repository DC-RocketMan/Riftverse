package dev.riftverse.wueste;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Was der Sandwurm über den Sand wissen muss: wo er tief genug ist, und wie er zur Seite fliegt. */
public final class Sand {
    /** So tief muss der Sand sein, damit der Wurm darunter passt. Auf Fels kommt er nicht (M14-27). */
    public static final int TIEF = 5;

    private Sand() {
    }

    /** Erster freier Block über dem Boden. */
    public static int oben(Level level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    public static boolean tief(Level level, double x, double z) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        if (!level.hasChunkAt(p)) return false;
        int y = oben(level, x, z) - 1;
        for (int i = 0; i < TIEF; i++) if (!level.getBlockState(p.setY(y - i)).is(BlockTags.SAND)) return false;
        return true;
    }

    /** Steht jemand an dieser Stelle auf Sand? */
    public static boolean unter(Level level, double x, double y, double z) {
        BlockPos p = BlockPos.containing(x, y - 0.2, z);
        return level.getBlockState(p).is(BlockTags.SAND) || level.getBlockState(p.below()).is(BlockTags.SAND) && !level.getBlockState(p).isSolid();
    }

    /**
     * Der Sand spritzt zur Seite: Ein Trichter bleibt, und ein Teil der Blöcke fliegt in hohem Bogen davon. Was liegen bleibt,
     * bildet den Rand.
     *
     * @return Zahl der verdrängten Blöcke
     */
    public static int krater(ServerLevel level, double x, double z, double radius, double tiefe) {
        RandomSource r = level.random;
        int oben = oben(level, x, z);
        BlockState art = level.getBlockState(BlockPos.containing(x, oben - 1, z));
        if (!art.is(BlockTags.SAND)) art = Blocks.SAND.defaultBlockState();
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, art), x, oben + 1.5, z, 420, radius * 0.5, 2.2, radius * 0.5, 0.35);
        level.sendParticles(new BlockParticleOption(ParticleTypes.DUST_PILLAR, art), x, oben, z, 160, radius * 0.55, 0.2, radius * 0.55, 0.7);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, oben + 1, z, 30, radius * 0.5, 0.8, radius * 0.5, 0.03);
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return 0;
        int weg = 0, geflogen = 0, rr = Mth.ceil(radius);
        for (int dx = -rr; dx <= rr; dx++) {
            for (int dz = -rr; dz <= rr; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz) / radius;
                if (d > 1) continue;
                int bx = Mth.floor(x) + dx, bz = Mth.floor(z) + dz, y = oben(level, bx, bz) - 1;
                int n = (int) Math.round(tiefe * (1 - d * d) + r.nextDouble() * 0.5);
                for (int i = 0; i < n; i++) {
                    BlockPos p = new BlockPos(bx, y - i, bz);
                    BlockState s = level.getBlockState(p);
                    if (!s.is(BlockTags.SAND)) break;
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    weg++;
                    if (geflogen < 46 && r.nextInt(3) == 0) {
                        FallingBlockEntity f = FallingBlockEntity.fall(level, p.above(2), s);
                        double w = Math.atan2(dz + r.nextDouble() - 0.5, dx + r.nextDouble() - 0.5), v = 0.22 + 0.34 * r.nextDouble();
                        f.setDeltaMovement(Math.cos(w) * v, 0.45 + 0.55 * r.nextDouble(), Math.sin(w) * v);
                        f.dropItem = false;
                        f.hurtMarked = true;
                        geflogen++;
                    }
                }
            }
        }
        return weg;
    }
}
