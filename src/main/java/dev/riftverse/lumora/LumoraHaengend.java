package dev.riftverse.lumora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.dorf.LeuchtLogik;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hängt von Fels, Ästen und Laub (Meilenstein 12a): Seufzerblüte, Luftknolle, Perlenranke, Tränenranke und die
 * Lichtliane. Lässt sich zu langen Ranken aneinanderhängen; die Spitze ist ein eigener Block mit eigenem Aussehen.
 * Lichtlianen sind kletterbar (Block-Tag {@code minecraft:climbable}). Die Perlenranke trägt Beeren, die man pflückt
 * und die langsam nachwachsen.
 */
public class LumoraHaengend extends Block {
    public static final MapCodec<LumoraHaengend> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            LumoraArt.CODEC.fieldOf("art").forGetter(b -> b.art),
            Codec.BOOL.fieldOf("spitze").forGetter(b -> b.spitze),
            propertiesCodec()
    ).apply(i, LumoraHaengend::new));
    private static final VoxelShape SCHMAL = Block.box(4, 0, 4, 12, 16, 12);

    private final LumoraArt art;
    /** Unterstes Stück einer Ranke. */
    private final boolean spitze;

    public LumoraHaengend(LumoraArt art, boolean spitze, Properties properties) {
        super(properties);
        this.art = art;
        this.spitze = spitze;
        BlockState s = stateDefinition.any().setValue(LeuchtLogik.LEUCHTET, false).setValue(LeuchtLogik.ANGEREGT, false);
        if (art == LumoraArt.PERLENRANKE) s = s.setValue(CaveVines.BERRIES, false);
        registerDefaultState(s);
    }

    public LumoraArt art() {
        return art;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LeuchtLogik.LEUCHTET, LeuchtLogik.ANGEREGT);
        // Hinweis: art ist im Konstruktor noch nicht gesetzt; die Beeren gibt es deshalb an allen hängenden Blöcken,
        // genutzt werden sie nur von der Perlenranke
        builder.add(CaveVines.BERRIES);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LeuchtLogik.LEUCHTET, context.getLevel().isNight());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SCHMAL;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos oben = pos.above();
        BlockState o = level.getBlockState(oben);
        return (o.getBlock() instanceof LumoraHaengend h && h.art == art) || o.is(BlockTags.LEAVES) || o.is(BlockTags.LOGS)
                || o.isFaceSturdy(level, oben, Direction.DOWN) || o.is(Blocks.MANGROVE_ROOTS);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (art == LumoraArt.PERLENRANKE && !state.getValue(CaveVines.BERRIES) && random.nextInt(6) == 0) {
            level.setBlock(pos, state.setValue(CaveVines.BERRIES, true), Block.UPDATE_CLIENTS);
            return;
        }
        LeuchtLogik.tageszeit(state, level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (art != LumoraArt.PERLENRANKE || !state.getValue(CaveVines.BERRIES)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Block.popResource(level, pos, new ItemStack(dev.riftverse.registry.ModLumora.PERLENBEERE.get(), 1 + level.random.nextInt(2)));
            level.setBlock(pos, state.setValue(CaveVines.BERRIES, false), Block.UPDATE_ALL);
        }
        level.playSound(player, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0f, 0.9f + level.random.nextFloat() * 0.2f);
        return InteractionResult.sidedSuccess(level.isClientSide);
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
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        LumoraVerhalten.partikel(art, state, level, pos, random);
    }
}
