package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;

/** Förderband (M13-09, M13-16): mit Strom trägt es alles, was darauf steht, in Laufrichtung. Wer schleicht, bleibt stehen. */
public class Foerderband extends HorizontalDirectionalBlock implements StromBlock {
    private static final double TEMPO = 0.16;

    public Foerderband(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(StromLicht.AN, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(Foerderband::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, StromLicht.AN);
    }

    @Override
    public BlockState mitStrom(BlockState s, boolean strom, boolean nacht) {
        return s.setValue(StromLicht.AN, strom);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection());
    }

    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState alt, boolean schub) {
        super.onPlace(s, level, pos, alt, schub);
        if (!level.isClientSide && !alt.is(this)) nachsehen(s, level, pos);
    }

    @Override
    protected void neighborChanged(BlockState s, Level level, BlockPos pos, Block nachbar, BlockPos von, boolean schub) {
        if (!level.isClientSide && !MinenStrom.istMine(level)) nachsehen(s, level, pos);
    }

    private void nachsehen(BlockState s, Level level, BlockPos pos) {
        BlockState neu = mitStrom(s, MinenStrom.an(level, pos), false);
        if (neu != s) level.setBlock(pos, neu, Block.UPDATE_CLIENTS);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState s, Entity e) {
        if (s.getValue(StromLicht.AN) && !e.isSteppingCarefully()) {
            Vec3 zug = Vec3.atLowerCornerOf(s.getValue(FACING).getNormal());
            Vec3 v = e.getDeltaMovement();
            double lauf = v.dot(zug);
            if (lauf < TEMPO) e.setDeltaMovement(v.add(zug.scale(Math.min(0.09, TEMPO - lauf))));
            e.hasImpulse = true;
        }
        super.stepOn(level, pos, s, e);
    }
}
