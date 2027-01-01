package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import dev.riftverse.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jetbrains.annotations.Nullable;

/** Nabe des Schaufelrads (M13-08). Das Rad zeichnet der Client; mit Strom dreht es sich langsam. {@code FACING}: Ausleger. */
public class Schaufelrad extends BaseEntityBlock implements StromBlock {
    /** Grad je Tick bei voller Fahrt. */
    public static final float TEMPO = 0.85f;

    public Schaufelrad(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST).setValue(StromLicht.AN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(Schaufelrad::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(HorizontalDirectionalBlock.FACING, StromLicht.AN);
    }

    @Override
    public BlockState mitStrom(BlockState s, boolean strom, boolean nacht) {
        return s.setValue(StromLicht.AN, strom);
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new Nabe(pos, s);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState s, BlockEntityType<T> typ) {
        return level.isClientSide ? createTickerHelper(typ, ModBlockEntities.SCHAUFELRAD.get(), (l, p, st, be) -> be.tick(st)) : null;
    }

    /** Merkt sich auf dem Client den Winkel; das Rad läuft weich an und aus. */
    public static class Nabe extends BlockEntity {
        private float winkel, vorher, tempo;

        public Nabe(BlockPos pos, BlockState s) {
            super(ModBlockEntities.SCHAUFELRAD.get(), pos, s);
        }

        void tick(BlockState s) {
            vorher = winkel;
            float ziel = s.getValue(StromLicht.AN) ? TEMPO : 0;
            tempo += Math.clamp(ziel - tempo, -0.01f, 0.01f);
            winkel += tempo;
            if (winkel > 360) {
                winkel -= 360;
                vorher -= 360;
            }
        }

        public float winkel(float teil) {
            return vorher + (winkel - vorher) * teil;
        }
    }
}
