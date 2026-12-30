package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Schleiertang (P32): türkis leuchtende Unterwasserpflanze im Leuchtsumpf und in den Gischtgärten. */
public class LumoraTang extends BushBlock implements LiquidBlockContainer {
    public static final MapCodec<LumoraTang> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            propertiesCodec()
    ).apply(i, LumoraTang::new));
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);

    private final LumoraArt art;

    public LumoraTang(LumoraArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.isFaceSturdy(level, pos, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState f = context.getLevel().getFluidState(context.getClickedPos());
        return f.is(net.minecraft.tags.FluidTags.WATER) && f.getAmount() == 8
                ? defaultBlockState().setValue(LeuchtLogik.LEUCHTET, context.getLevel().isNight()) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return super.canSurvive(state, level, pos) && level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        BlockState s = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        if (!s.isAir()) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return s;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
        return false;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LeuchtLogik.tageszeit(state, level, pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LeuchtLogik.LEUCHTET) && random.nextInt(6) == 0) {
            level.addParticle(net.minecraft.core.particles.ParticleTypes.BUBBLE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 0, 0.04, 0);
        }
    }
}
