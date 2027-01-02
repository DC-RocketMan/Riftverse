package dev.riftverse.land;

import com.mojang.serialization.MapCodec;
import dev.riftverse.registry.ModLand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Dünne Sandschicht. Sie zeigt dasselbe große Rippelmuster wie der {@link Duenensand}. */
public class Sandwehe extends Schicht {
    public static final MapCodec<Sandwehe> CODEC = simpleCodec(Sandwehe::new);

    public Sandwehe(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(SCHICHT, 4).setValue(Duenensand.TEIL, 0));
    }

    public static BlockState an(int x, int z, int schicht) {
        return ModLand.SANDWEHE.get().defaultBlockState().setValue(SCHICHT, schicht).setValue(Duenensand.TEIL, Duenensand.teil(x, z));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SCHICHT, Duenensand.TEIL);
    }

    @Override
    protected BlockState voll(BlockPos p) {
        return Duenensand.an(p.getX(), p.getZ());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState s = super.getStateForPlacement(c);
        return s.is(this) ? s.setValue(Duenensand.TEIL, Duenensand.teil(c.getClickedPos().getX(), c.getClickedPos().getZ())) : s;
    }
}
