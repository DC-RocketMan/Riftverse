package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Pulsmoos (P12): ein Moosteppich, der dort aufglüht, wo man hintritt, und einige Sekunden nachleuchtet.
 */
public class LumoraTeppich extends Block {
    public static final MapCodec<LumoraTeppich> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            propertiesCodec()
    ).apply(i, LumoraTeppich::new));
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1, 16);
    /** So lange glühen die Fußspuren nach. */
    private static final int NACHGLUEHEN = 80;

    private final LumoraArt art;

    public LumoraTeppich(LumoraArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LeuchtLogik.LEUCHTET, context.getLevel().isNight());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && entity instanceof LivingEntity && !state.getValue(LeuchtLogik.ANGEREGT)) {
            level.setBlock(pos, state.setValue(LeuchtLogik.ANGEREGT, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, NACHGLUEHEN);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        stepOn(level, pos, state, entity);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LeuchtLogik.ANGEREGT)) level.setBlock(pos, state.setValue(LeuchtLogik.ANGEREGT, false), Block.UPDATE_ALL);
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
        if (state.getValue(LeuchtLogik.ANGEREGT) && random.nextInt(2) == 0) {
            level.addParticle(new net.minecraft.core.particles.DustParticleOptions(LumoraVerhalten.farbe(art.farbe), 0.7f),
                    pos.getX() + random.nextDouble(), pos.getY() + 0.15, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        }
    }
}
