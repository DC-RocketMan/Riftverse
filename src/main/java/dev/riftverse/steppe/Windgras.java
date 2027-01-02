package dev.riftverse.steppe;

import com.mojang.serialization.MapCodec;
import dev.riftverse.land.Schicht;
import dev.riftverse.registry.ModWeite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Windgras (M14-14): Durch das kniehohe Gras läuft sichtbar der Wind, auch ohne Shader. Jeder Block kennt seine Stelle in der
 * Welle ({@link #PHASE}); alle acht Phasen spielen dieselbe Animation, nur zeitversetzt. So wandert die Welle quer durch die
 * Steppe, und es kostet nicht mehr als eine animierte Textur.
 */
public class Windgras extends BushBlock {
    public static final MapCodec<Windgras> CODEC = simpleCodec(Windgras::new);
    public static final int PHASEN = 8;
    public static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, PHASEN - 1);
    /** Blöcke von einem Wellenkamm zum nächsten. */
    private static final double WELLE = 26;
    private static final VoxelShape FORM = Block.box(1, 0, 1, 15, 13, 15);

    public Windgras(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(PHASE, 0).setValue(Schicht.TIEF, 0));
    }

    /** Welcher Teil der Welle hier ist: Die Kämme sind leicht gebogen, damit es nicht wie ein Lineal aussieht. */
    public static int phase(int x, int z) {
        double u = 0.83 * x + 0.56 * z, v = -0.56 * x + 0.83 * z;
        double w = u + 5.5 * Math.sin(v / 17.0) + 3.5 * Math.sin(v / 41.0 + u / 63.0);
        return (int) Math.floorMod((long) Math.floor(w / WELLE * PHASEN), (long) PHASEN);
    }

    public static BlockState an(int x, int z) {
        return ModWeite.WINDGRAS.get().defaultBlockState().setValue(PHASE, phase(x, z));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PHASE, Schicht.TIEF);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockPos p = c.getClickedPos();
        return an(p.getX(), p.getZ()).setValue(Schicht.TIEF, Schicht.tief(c.getLevel().getBlockState(p.below())));
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORM.move(0, s.getValue(Schicht.TIEF) / -8.0, 0);
    }

    @Override
    protected boolean canBeReplaced(BlockState s, BlockPlaceContext c) {
        return !c.getItemInHand().is(asItem());
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction r, BlockState n, LevelAccessor level, BlockPos pos, BlockPos np) {
        BlockState neu = super.updateShape(s, r, n, level, pos, np);
        return r == Direction.DOWN && neu.is(this) ? neu.setValue(Schicht.TIEF, Schicht.tief(n)) : neu;
    }
}
