package dev.riftverse.steppe;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Erdhügel mit Loch: der Eingang zum Bau der Murmeltiere (M14-18). */
public class Murmelbau extends Block {
    public static final MapCodec<Murmelbau> CODEC = simpleCodec(Murmelbau::new);
    private static final VoxelShape FORM = Block.box(1, 0, 1, 15, 4, 15);

    public Murmelbau(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORM;
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        return l.getBlockState(p.below()).isFaceSturdy(l, p.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor l, BlockPos p, BlockPos q) {
        return d == Direction.DOWN && !canSurvive(s, l, p) ? Blocks.AIR.defaultBlockState() : super.updateShape(s, d, n, l, p, q);
    }
}
