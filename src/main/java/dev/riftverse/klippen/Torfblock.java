package dev.riftverse.klippen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Torf im Moor: schwer, nass und weich. Man sinkt ein wenig ein und kommt langsamer voran. */
public class Torfblock extends Block {
    public Torfblock(Properties p) {
        super(p);
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        // ab und zu steigt eine Blase auf
        if (r.nextInt(90) == 0 && level.isEmptyBlock(pos.above())) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + r.nextDouble(), pos.getY() + 1.05, pos.getZ() + r.nextDouble(), 0, 0.02, 0);
        }
    }
}
