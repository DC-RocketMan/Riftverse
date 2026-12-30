package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Wächst flach auf einer Fläche (Meilenstein 12a): die Teppichflechte (P14) auf Steinen, am Boden und an Wänden, die
 * Funkenorchidee (P20) und die Würgranke (P28) seitlich an Baumstämmen. {@code FACING} zeigt vom Träger weg. Die
 * Würgranke wächst langsam am Stamm nach unten weiter.
 */
public class LumoraAufsitzer extends Block {
    public static final MapCodec<LumoraAufsitzer> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            propertiesCodec()
    ).apply(i, LumoraAufsitzer::new));
    private static final Map<Direction, VoxelShape> FORMEN = new EnumMap<>(Direction.class);

    static {
        FORMEN.put(Direction.UP, Block.box(0, 0, 0, 16, 1, 16));
        FORMEN.put(Direction.DOWN, Block.box(0, 15, 0, 16, 16, 16));
        FORMEN.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 1));
        FORMEN.put(Direction.NORTH, Block.box(0, 0, 15, 16, 16, 16));
        FORMEN.put(Direction.EAST, Block.box(0, 0, 0, 1, 16, 16));
        FORMEN.put(Direction.WEST, Block.box(15, 0, 0, 16, 16, 16));
    }

    private final LumoraArt art;

    public LumoraAufsitzer(LumoraArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(DirectionalBlock.FACING, Direction.UP)
                .setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DirectionalBlock.FACING, LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
    }

    /** Nur an Stämmen (Orchidee, Würgranke) oder überall auf festem Grund (Flechte)? */
    private boolean nurStamm() {
        return art != LumoraArt.TEPPICHFLECHTE;
    }

    private boolean traeger(LevelReader level, BlockPos pos, Direction facing) {
        if (nurStamm() && facing.getAxis().isVertical()) return false;
        BlockPos t = pos.relative(facing.getOpposite());
        BlockState s = level.getBlockState(t);
        if (nurStamm()) return s.is(BlockTags.LOGS);
        return s.isFaceSturdy(level, t, facing);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction f = context.getClickedFace();
        if (!traeger(context.getLevel(), context.getClickedPos(), f)) return null;
        return defaultBlockState().setValue(DirectionalBlock.FACING, f).setValue(LeuchtLogik.LEUCHTET, context.getLevel().isNight());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FORMEN.get(state.getValue(DirectionalBlock.FACING));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return traeger(level, pos, state.getValue(DirectionalBlock.FACING));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == state.getValue(DirectionalBlock.FACING).getOpposite() && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // P28: Die Würgranke wächst langsam am Stamm nach unten
        if (art == LumoraArt.WUERGRANKE && random.nextInt(8) == 0) {
            BlockPos u = pos.below();
            if (level.getBlockState(u).isAir() && canSurvive(state, level, u)) {
                level.setBlock(u, state, Block.UPDATE_ALL);
                return;
            }
        }
        LeuchtLogik.tageszeit(state, level, pos);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        LumoraVerhalten.beruehrt(art, state, level, pos, entity, this);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LeuchtLogik.abklingen(state, level, pos, this);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        LumoraVerhalten.partikel(art, state, level, pos, random);
    }
}
