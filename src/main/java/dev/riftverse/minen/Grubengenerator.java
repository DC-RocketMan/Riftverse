package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModItems;
import dev.riftverse.registry.ModMinen;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Der Generator im Kraftwerk einer Grube (M13-16). Vier Dinge fehlen ihm, man gibt sie nacheinander hinein; danach legt
 * ein Klick mit leerer Hand den Schalter um. Der Strom gilt für alle Spieler und bleibt an.
 */
public class Grubengenerator extends HorizontalDirectionalBlock {
    public static final int FERTIG = 5;
    /** 0 bis 3: es fehlt noch etwas, 4: bereit zum Einschalten, 5: läuft. */
    public static final IntegerProperty STUFE = IntegerProperty.create("stufe", 0, FERTIG);
    private static final int[] MENGE = {4, 8, 1, 16};
    private static final String[] NAME = {"platten", "draht", "riemen", "kohle"};

    public Grubengenerator(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STUFE, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(Grubengenerator::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, STUFE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    /** Passt das Teil in dieser Stufe? */
    public static boolean passt(int stufe, ItemStack s) {
        return switch (stufe) {
            case 0 -> s.is(ModItems.EISEN_PLATTE.get());
            case 1 -> s.is(ModItems.KUPFERDRAHT.get());
            case 2 -> s.is(ModMinen.KEILRIEMEN.get());
            case 3 -> s.is(ItemTags.COALS);
            default -> false;
        };
    }

    public static int menge(int stufe) {
        return MENGE[stufe];
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int stufe = s.getValue(STUFE);
        if (!passt(stufe, stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        if (stack.getCount() < MENGE[stufe] && !player.hasInfiniteMaterials()) {
            sagen(player, stufe);
            return ItemInteractionResult.CONSUME;
        }
        stack.consume(MENGE[stufe], player);
        level.setBlock(pos, s.setValue(STUFE, stufe + 1), 3);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 0.7f + stufe * 0.12f);
        sagen(player, stufe + 1);
        return ItemInteractionResult.CONSUME;
    }

    private static void sagen(Player player, int stufe) {
        Component c = stufe < 4 ? Component.translatable("meldung.riftverse.generator." + NAME[stufe], MENGE[stufe])
                : Component.translatable("meldung.riftverse.generator." + (stufe == 4 ? "bereit" : "laeuft"));
        player.displayClientMessage(c.copy().withStyle(stufe < 4 ? ChatFormatting.YELLOW : ChatFormatting.GREEN), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        int stufe = s.getValue(STUFE);
        if (stufe == 4 && level instanceof ServerLevel sl) einschalten(sl, pos);
        else {
            sagen(player, stufe);
            if (stufe < 4) level.playSound(null, pos, SoundEvents.COPPER_BULB_TURN_OFF, SoundSource.BLOCKS, 1f, 0.5f);
        }
        return InteractionResult.CONSUME;
    }

    /** Legt den Schalter um: Der Strom läuft als Welle durch die Grube. */
    public static void einschalten(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (s.getBlock() instanceof Grubengenerator) level.setBlock(pos, s.setValue(STUFE, FERTIG), 3);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3f, 0.5f);
        level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 2f, 0.5f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 60, 0.8, 0.8, 0.8, 0.3);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5, 20, 1.5, 0.5, 1.5, 0.02);
        if (!MinenStrom.istMine(level)) return;
        MinenTakt.schalten(level, pos, true);
        int netz = MinenStrom.netz(pos);
        AdvancementHolder erfolg = level.getServer().getAdvancements().get(Riftverse.id("strom_wieder_an"));
        for (ServerPlayer p : level.players()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(20, 80, 30));
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("meldung.riftverse.strom.untertitel").withStyle(ChatFormatting.WHITE)));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("grube.riftverse." + netz).withStyle(ChatFormatting.GOLD)));
            if (erfolg != null) p.getAdvancements().award(erfolg, "strom");
        }
    }

    @Override
    public void animateTick(BlockState s, Level level, BlockPos pos, RandomSource r) {
        if (s.getValue(STUFE) != FERTIG) return;
        if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.SMOKE, pos.getX() + r.nextDouble(), pos.getY() + 1.1, pos.getZ() + r.nextDouble(), 0, 0.04, 0);
        if (r.nextInt(12) == 0) level.playLocalSound(pos, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.35f, 0.5f, false);
    }
}
