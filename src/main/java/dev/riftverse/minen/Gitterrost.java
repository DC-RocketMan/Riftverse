package dev.riftverse.minen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Laufsteg aus Gitterrost: dünne Platte oben im Block, man sieht hindurch. */
public class Gitterrost extends Block {
    private static final VoxelShape FORM = box(0, 14, 0, 16, 16, 16);

    public Gitterrost(Properties p) {
        super(p);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return FORM;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s, BlockGetter level, BlockPos pos) {
        return true;
    }
}
