package dev.riftverse.lumora;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bodenpflanze von Lumora, ein Block hoch (Meilenstein 12a). Tagsüber normal, nachts leuchtend, beim Durchlaufen
 * aufstrahlend wie die Pflanzen in Bridge's Inn; die Besonderheiten jeder Art stehen in {@link LumoraVerhalten}.
 */
public class LumoraPflanze extends BushBlock {
    public static final MapCodec<LumoraPflanze> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            propertiesCodec()
    ).apply(i, LumoraPflanze::new));

    private static final VoxelShape KLEIN = Block.box(3, 0, 3, 13, 8, 13);
    private static final VoxelShape MITTEL = Block.box(2, 0, 2, 14, 13, 14);

    protected final LumoraArt art;

    public LumoraPflanze(LumoraArt art, Properties properties) {
        super(properties);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false));
    }

    public LumoraArt art() {
        return art;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LeuchtLogik.LEUCHTET, context.getLevel().isNight());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return art == LumoraArt.STERNENKLEE || art == LumoraArt.KUGELPILZ ? KLEIN : MITTEL;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        if (art == LumoraArt.KUGELPILZ || art == LumoraArt.KRISTALLROSE) {
            return state.is(BlockTags.DIRT) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP);
        }
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(net.minecraft.world.level.block.Blocks.FARMLAND);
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
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        LumoraVerhalten.beruehrt(art, state, level, pos, entity, this);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        LeuchtLogik.abklingen(state, level, pos, this);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return LumoraVerhalten.benutzt(art, stack, level, pos, player, hand);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        LumoraVerhalten.abgebaut(art, level, pos);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        LumoraVerhalten.partikel(art, state, level, pos, random);
    }
}
