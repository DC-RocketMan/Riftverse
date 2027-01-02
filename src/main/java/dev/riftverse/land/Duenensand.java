package dev.riftverse.land;

import com.mojang.serialization.MapCodec;
import dev.riftverse.registry.ModLand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Feiner Sand mit Windrippeln. Die Rippeln laufen über 4 × 4 Blöcke durch, deshalb merkt sich jeder Block, welches Stück des
 * großen Musters er zeigt. Die Farbe kommt vom Biom, so gehen zwei Wüsten weich ineinander über.
 */
public class Duenensand extends FallingBlock {
    public static final MapCodec<Duenensand> CODEC = simpleCodec(Duenensand::new);
    public static final IntegerProperty TEIL = IntegerProperty.create("teil", 0, 15);

    public Duenensand(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(TEIL, 0));
    }

    public static int teil(int x, int z) {
        return (x & 3) + (z & 3) * 4;
    }

    /** Der passende Zustand für diese Stelle der Welt. */
    public static BlockState an(int x, int z) {
        return ModLand.DUENENSAND.get().defaultBlockState().setValue(TEIL, teil(x, z));
    }

    @Override
    protected MapCodec<? extends FallingBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(TEIL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return an(c.getClickedPos().getX(), c.getClickedPos().getZ());
    }

    @Override
    public void onLand(net.minecraft.world.level.Level level, BlockPos pos, BlockState s, BlockState ersetzt, net.minecraft.world.entity.item.FallingBlockEntity f) {
        if (s.getValue(TEIL) != teil(pos.getX(), pos.getZ())) level.setBlock(pos, s.setValue(TEIL, teil(pos.getX(), pos.getZ())), 2);
    }

    @Override
    public int getDustColor(BlockState s, BlockGetter level, BlockPos pos) {
        return 0xD9A25C;
    }
}
