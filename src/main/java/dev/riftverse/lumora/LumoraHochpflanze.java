package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jetbrains.annotations.Nullable;

/**
 * Lumora-Pflanze, zwei Blöcke hoch (Fächerfarn, Laternengras, Leuchtschilf, Atemblatt, Sonnenkelch, Mondlilie).
 * Beide Hälften wechseln gemeinsam zwischen Tag und Nacht. Beim Fächerfarn heißt „angeregt“ eingerollt (P07).
 */
public class LumoraHochpflanze extends DoublePlantBlock {
    public static final MapCodec<LumoraHochpflanze> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            propertiesCodec()
    ).apply(i, LumoraHochpflanze::new));

    private final LumoraArt art;

    public LumoraHochpflanze(LumoraArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false));
    }

    public LumoraArt art() {
        return art;
    }

    @Override
    public MapCodec<? extends DoublePlantBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState s = super.getStateForPlacement(context);
        return s == null ? null : s.setValue(LeuchtLogik.LEUCHTET, context.getLevel().isNight());
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(net.minecraft.world.level.block.Blocks.MUD);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    /** Beide Hälften auf einmal umstellen. */
    private void setzen(Level level, BlockPos unten, boolean leuchtet, boolean angeregt) {
        for (BlockPos p : new BlockPos[]{unten, unten.above()}) {
            BlockState s = level.getBlockState(p);
            if (s.is(this)) level.setBlock(p, s.setValue(LeuchtLogik.LEUCHTET, leuchtet).setValue(LeuchtLogik.ANGEREGT, angeregt), Block.UPDATE_CLIENTS);
        }
    }

    private static BlockPos unten(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean nacht = level.isNight();
        if (state.getValue(LeuchtLogik.LEUCHTET) != nacht) setzen(level, pos, nacht, state.getValue(LeuchtLogik.ANGEREGT));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || state.getValue(LeuchtLogik.ANGEREGT) || !(entity instanceof net.minecraft.world.entity.LivingEntity)) return;
        BlockPos u = unten(state, pos);
        setzen(level, u, state.getValue(LeuchtLogik.LEUCHTET), true);
        level.scheduleTick(u, this, LeuchtLogik.ANGEREGT_TICKS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LeuchtLogik.ANGEREGT)) return;
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(pos).expandTowards(0, 1, 0)).isEmpty()) {
            level.scheduleTick(pos, this, LeuchtLogik.ANGEREGT_TICKS);
            return;
        }
        setzen(level, pos, state.getValue(LeuchtLogik.LEUCHTET), false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) == DoubleBlockHalf.LOWER) LumoraVerhalten.partikel(art, state, level, pos, random);
    }
}
