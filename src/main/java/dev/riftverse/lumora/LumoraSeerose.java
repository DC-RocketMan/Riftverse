package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Spiegelseerose (P30): ein Blatt aus 3 × 3 Blöcken auf stillem Wasser, begehbar, mit leuchtendem Rand. Welcher
 * Teil des Blatts ein Block ist (0 bis 8, Zeile mal drei plus Spalte), steht in {@link ComposterBlock#LEVEL}; Teil 4
 * ist die Mitte. Einzeln gesetzt ist sie ein Mittelstück.
 */
public class LumoraSeerose extends BushBlock {
    public static final MapCodec<LumoraSeerose> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            propertiesCodec()
    ).apply(i, LumoraSeerose::new));
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 1.5, 16);

    private final LumoraArt art;

    public LumoraSeerose(LumoraArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(ComposterBlock.LEVEL, 4)
                .setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ComposterBlock.LEVEL, LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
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
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        FluidState unten = level.getFluidState(pos);
        FluidState oben = level.getFluidState(pos.above());
        return (unten.getType() == Fluids.WATER || state.getBlock() instanceof IceBlock) && oben.getType() == Fluids.EMPTY;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof Boat) level.destroyBlock(pos, true, entity);
        else LumoraVerhalten.beruehrt(art, state, level, pos, entity, this);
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
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LeuchtLogik.abklingen(state, level, pos, this);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(ComposterBlock.LEVEL) != 4) LumoraVerhalten.partikel(art, state, level, pos, random);
    }
}
