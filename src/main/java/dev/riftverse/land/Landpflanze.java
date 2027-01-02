package dev.riftverse.land;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Strauch oder Grasbüschel der weiten Landschaften: wächst auf Erde, Sand und Kies und steht auch auf dünnen Schichten richtig. */
public class Landpflanze extends BushBlock {
    public static final MapCodec<Landpflanze> CODEC = simpleCodec(Landpflanze::new);
    private static final VoxelShape FORM = box(2, 0, 2, 14, 13, 14);

    public Landpflanze(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(Schicht.TIEF, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(Schicht.TIEF);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return FORM.move(0, s.getValue(Schicht.TIEF) / -8.0, 0);
    }

    @Override
    protected boolean mayPlaceOn(BlockState s, BlockGetter level, BlockPos pos) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(Schicht.TIEF, Schicht.tief(c.getLevel().getBlockState(c.getClickedPos().below())));
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction r, BlockState n, LevelAccessor level, BlockPos pos, BlockPos np) {
        BlockState neu = super.updateShape(s, r, n, level, pos, np);
        return r == Direction.DOWN && neu.is(this) ? neu.setValue(Schicht.TIEF, Schicht.tief(n)) : neu;
    }
}
