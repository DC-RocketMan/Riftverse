package dev.riftverse.land;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Oberste Bodenschicht, ein bis sieben Achtel hoch. Mit ihr laufen Dünen und Wiesen glatt statt in ganzen Blöcken. Pflanzen
 * darauf sinken um {@link #TIEF} Achtel ab. Beim Bauen stört sie nicht: Ein Block, den man hineinsetzt, ersetzt sie.
 */
public class Schicht extends Block {
    public static final MapCodec<Schicht> CODEC = simpleCodec(Schicht::new);
    public static final IntegerProperty SCHICHT = IntegerProperty.create("schicht", 1, 7);
    /** Um wie viele Achtel eine Pflanze tiefer steht, weil der Boden unter ihr nicht voll ist. */
    public static final IntegerProperty TIEF = IntegerProperty.create("tief", 0, 7);
    private static final VoxelShape[] FORM = new VoxelShape[8];

    static {
        for (int i = 1; i < 8; i++) FORM[i] = Block.box(0, 0, 0, 16, i * 2, 16);
    }

    public Schicht(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(SCHICHT, 4));
    }

    /** Absenkung für eine Pflanze, die auf diesem Boden steht. */
    public static int tief(BlockState boden) {
        if (boden.getBlock() instanceof Schicht) return 8 - boden.getValue(SCHICHT);
        return boden.is(Blocks.SNOW) ? Math.min(7, 8 - boden.getValue(SnowLayerBlock.LAYERS)) : 0;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SCHICHT);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return FORM[s.getValue(SCHICHT)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState s) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState s, PathComputationType art) {
        return art == PathComputationType.LAND && s.getValue(SCHICHT) < 5;
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        return Block.isFaceFull(level.getBlockState(pos.below()).getCollisionShape(level, pos.below()), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction r, BlockState n, LevelAccessor level, BlockPos pos, BlockPos np) {
        return s.canSurvive(level, pos) ? super.updateShape(s, r, n, level, pos, np) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) {
        return !c.getItemInHand().is(asItem()) || !c.replacingClickedOnBlock() || c.getClickedFace() == Direction.UP;
    }

    /** Der volle Block, zu dem acht Schichten werden. */
    protected BlockState voll(BlockPos p) {
        return Blocks.GRASS_BLOCK.defaultBlockState();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockPos p = c.getClickedPos();
        BlockState s = c.getLevel().getBlockState(p);
        int n = s.is(this) ? s.getValue(SCHICHT) + 1 : 1;
        return n > 7 ? voll(p) : defaultBlockState().setValue(SCHICHT, n);
    }
}
