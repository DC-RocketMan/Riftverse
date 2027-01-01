package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Die Lichter der Minen: Grubenlampe (brennt mit Strom immer), Flutlicht (mit Strom, sobald es dunkel wird) und
 * Warnleuchte (blinkt). {@code FACING} zeigt vom Träger weg, beim Flutlicht in Strahlrichtung.
 * Außerhalb der Minen schaltet Redstone.
 */
public class StromLicht extends Block implements StromBlock {
    public static final BooleanProperty AN = BooleanProperty.create("an");

    public enum Art {LAMPE, FLUTLICHT, WARNLEUCHTE}

    private static final VoxelShape[] LAMPE = formen(5, 9), KLEIN = formen(5, 7);
    private final Art art;

    public StromLicht(Art art, Properties p) {
        super(p);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(DirectionalBlock.FACING, Direction.DOWN).setValue(AN, false));
    }

    /** Kasten der halben Breite {@code b} und Höhe {@code h}, auf jeder der sechs Seiten angesetzt. */
    private static VoxelShape[] formen(int b, int h) {
        VoxelShape[] f = new VoxelShape[6];
        f[Direction.UP.ordinal()] = box(8 - b, 0, 8 - b, 8 + b, h, 8 + b);
        f[Direction.DOWN.ordinal()] = box(8 - b, 16 - h, 8 - b, 8 + b, 16, 8 + b);
        f[Direction.SOUTH.ordinal()] = box(8 - b, 8 - b, 0, 8 + b, 8 + b, h);
        f[Direction.NORTH.ordinal()] = box(8 - b, 8 - b, 16 - h, 8 + b, 8 + b, 16);
        f[Direction.EAST.ordinal()] = box(0, 8 - b, 8 - b, h, 8 + b, 8 + b);
        f[Direction.WEST.ordinal()] = box(16 - h, 8 - b, 8 - b, 16, 8 + b, 8 + b);
        return f;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new StromLicht(art, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DirectionalBlock.FACING, AN);
    }

    @Override
    public BlockState mitStrom(BlockState s, boolean strom, boolean nacht) {
        return s.setValue(AN, strom && (art != Art.FLUTLICHT || nacht));
    }

    @Override
    public boolean folgtDerNacht() {
        return art == Art.FLUTLICHT;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = art == Art.FLUTLICHT ? c.getHorizontalDirection().getOpposite() : c.getClickedFace();
        return defaultBlockState().setValue(DirectionalBlock.FACING, f);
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
        boolean dunkel = !MinenStrom.istMine(level) || dev.riftverse.lumora.LumoraVerhalten.istNacht(level);
        BlockState neu = mitStrom(s, MinenStrom.an(level, pos), dunkel);
        if (neu != s) level.setBlock(pos, neu, Block.UPDATE_CLIENTS);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        int f = s.getValue(DirectionalBlock.FACING).ordinal();
        return switch (art) {
            case LAMPE -> LAMPE[f];
            case WARNLEUCHTE -> KLEIN[f];
            case FLUTLICHT -> super.getShape(s, level, pos, c);
        };
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        // Tote Lampen spucken ab und zu einen letzten Funken
        if (art == Art.LAMPE && !s.getValue(AN) && MinenStrom.istMine(level) && r.nextInt(700) == 0) {
            for (int i = 0; i < 4; i++) level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    (r.nextDouble() - 0.5) * 0.4, (r.nextDouble() - 0.5) * 0.4, (r.nextDouble() - 0.5) * 0.4);
        }
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(DirectionalBlock.FACING, r.rotate(s.getValue(DirectionalBlock.FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.rotate(m.getRotation(s.getValue(DirectionalBlock.FACING)));
    }
}
