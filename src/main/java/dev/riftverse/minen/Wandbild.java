package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Flaches Bild an einer Wand (M13-14, M13-17): Kratzspuren, die stehen gebliebene Stempeluhr, Dienstpläne, Zettel und
 * Warnplakate. Klickt man es an, liest man einen kurzen Satz; welcher, hängt an der Stelle.
 */
public class Wandbild extends Block {
    /** Art und Anzahl der Sätze in der Sprachdatei ({@code minen.riftverse.<art>.<n>}). */
    public enum Art {
        KRATZER("kratzer", 3), UHR("uhr", 1), DIENSTPLAN("dienstplan", 4), ZETTEL("zettel", 6), WARNPLAKAT("warnplakat", 3);

        public final String id;
        public final int saetze;

        Art(String id, int saetze) {
            this.id = id;
            this.saetze = saetze;
        }
    }

    private static final VoxelShape S = box(1, 1, 0, 15, 15, 1), N = box(1, 1, 15, 15, 15, 16), O = box(0, 1, 1, 1, 15, 15), W = box(15, 1, 1, 16, 15, 15);
    private final Art art;

    public Wandbild(Art art, Properties p) {
        super(p);
        this.art = art;
        registerDefaultState(stateDefinition.any().setValue(DirectionalBlock.FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new Wandbild(art, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DirectionalBlock.FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        if (f.getAxis().isVertical()) f = c.getHorizontalDirection().getOpposite();
        BlockState s = defaultBlockState().setValue(DirectionalBlock.FACING, f);
        return s.canSurvive(c.getLevel(), c.getClickedPos()) ? s : null;
    }

    @Override
    protected boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        Direction f = s.getValue(DirectionalBlock.FACING);
        return f.getAxis().isHorizontal() && level.getBlockState(pos.relative(f.getOpposite())).isFaceSturdy(level, pos.relative(f.getOpposite()), f);
    }

    @Override
    protected BlockState updateShape(BlockState s, Direction d, BlockState n, LevelAccessor level, BlockPos pos, BlockPos np) {
        return d == s.getValue(DirectionalBlock.FACING).getOpposite() && !canSurvive(s, level, pos) ? Blocks.AIR.defaultBlockState() : s;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext c) {
        return switch (s.getValue(DirectionalBlock.FACING)) {
            case SOUTH -> S;
            case EAST -> O;
            case WEST -> W;
            default -> N;
        };
    }

    /** Nummer des Satzes an dieser Stelle, ab 1. */
    public int satz(BlockPos pos) {
        return 1 + (int) (MinenGelaende.einheit(MinenGelaende.hash(pos.getX() * 31L + pos.getY(), pos.getZ(), 0x534154L), 0) * (art.saetze - 0.001));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("minen.riftverse." + art.id + "." + satz(pos)).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC),
                    art == Art.UHR || art == Art.KRATZER);
            level.playSound(null, pos, art == Art.UHR ? SoundEvents.COPPER_BULB_HIT : art == Art.KRATZER ? SoundEvents.DEEPSLATE_HIT : SoundEvents.BOOK_PAGE_TURN,
                    SoundSource.BLOCKS, 0.8f, 0.8f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
