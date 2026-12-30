package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Fallwasser (M12-05): sieht aus wie fallendes Wasser, ist aber ein Block. Er fließt nicht und flutet nichts, deshalb
 * kann er von den schwebenden Bergen bis {@code LumoraGelaende.GISCHT_Y} stürzen, ohne den Dschungel zu überschwemmen.
 * Man fällt darin langsam und kann mit Springen darin hochschwimmen (Block-Tag {@code minecraft:climbable}); Feuer
 * geht aus. Ringsum sprühen Tropfen.
 */
public class Fallwasser extends Block {
    public static final MapCodec<Fallwasser> CODEC = simpleCodec(Fallwasser::new);

    public Fallwasser(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    /** Kein Wasser darf hineinfließen, sonst stürzt echtes Wasser in den Dschungel. */
    @Override
    protected boolean canBeReplaced(BlockState state, net.minecraft.world.level.material.Fluid fluid) {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
        return neighbor.is(this) || super.skipRendering(state, neighbor, direction);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.resetFallDistance();
        if (entity.isOnFire()) entity.clearFire();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        // Tropfen und Spritzer rund um die Wassersäule (Davids Wunsch zu M12-05)
        if (r.nextInt(3) == 0) {
            Direction d = Direction.from2DDataValue(r.nextInt(4));
            if (!level.getBlockState(pos.relative(d)).is(this)) {
                double x = pos.getX() + 0.5 + d.getStepX() * 0.6 + (r.nextDouble() - 0.5) * (d.getStepX() == 0 ? 1 : 0.2);
                double z = pos.getZ() + 0.5 + d.getStepZ() * 0.6 + (r.nextDouble() - 0.5) * (d.getStepZ() == 0 ? 1 : 0.2);
                level.addParticle(r.nextBoolean() ? ParticleTypes.SPLASH : ParticleTypes.FALLING_WATER, x, pos.getY() + r.nextDouble(), z,
                        d.getStepX() * 0.05, -0.1, d.getStepZ() * 0.05);
            }
        }
        if (r.nextInt(18) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS,
                    0.6f + r.nextFloat() * 0.4f, 0.8f + r.nextFloat() * 0.3f, false);
        }
    }
}
