package dev.riftverse.klippen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lampe eines Leuchtturms. Die Strahlen zeichnet {@code KlippenLicht} auf dem Client. */
public class Leuchtfeuer extends Block {
    private static final VoxelShape FORM = box(3, 0, 3, 13, 16, 13);

    public Leuchtfeuer(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return FORM;
    }
}
