package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Blindschirm: ein bleicher Pilz, der nur in völliger Dunkelheit wächst und selbst schwach leuchtet. */
public class Blindschirm extends BushBlock {
    public Blindschirm(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return simpleCodec(Blindschirm::new);
    }

    @Override
    protected boolean mayPlaceOn(BlockState s, BlockGetter level, BlockPos pos) {
        return s.isFaceSturdy(level, pos, Direction.UP);
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(14) == 0) level.addParticle(ParticleTypes.GLOW, pos.getX() + r.nextDouble(), pos.getY() + 0.5 + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.01, 0);
    }
}
