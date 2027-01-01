package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import dev.riftverse.Riftverse;
import dev.riftverse.minen.ding.Marke;
import dev.riftverse.minen.steiger.SteigerStand;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Tresor des Steigers (P-04). Jede der zwölf Marken hat eine Mulde. Sind alle belegt, geht er auf und gibt seinen Inhalt
 * heraus, einmal für die ganze Welt.
 */
public class Tresor extends HorizontalDirectionalBlock {
    public static final int OFFEN = SteigerStand.MARKEN + 1;
    /** Eingelegte Marken, {@link #OFFEN}: aufgeschlossen. */
    public static final IntegerProperty STUFE = IntegerProperty.create("stufe", 0, OFFEN);
    public static final ResourceKey<LootTable> SCHATZ = ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/steiger_tresor"));

    public Tresor(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STUFE, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(Tresor::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, STUFE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int n = Marke.nummer(stack);
        if (n < 1 || n > SteigerStand.MARKEN) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level instanceof ServerLevel sl)) return ItemInteractionResult.SUCCESS;
        if (einlegen(sl, pos, n)) stack.consume(1, player);
        else player.displayClientMessage(Component.translatable("meldung.riftverse.tresor.schon", n).withStyle(ChatFormatting.YELLOW), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel sl)) return InteractionResult.SUCCESS;
        SteigerStand stand = SteigerStand.von(sl.getServer());
        if (stand == null) return InteractionResult.PASS;
        angleichen(sl, pos, stand);
        if (stand.offen()) {
            player.displayClientMessage(Component.translatable("meldung.riftverse.tresor.leer").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        List<String> fehlt = new ArrayList<>();
        for (int k = 1; k <= SteigerStand.MARKEN; k++) if (!stand.drin(k)) fehlt.add(Integer.toString(k));
        player.displayClientMessage(Component.translatable("meldung.riftverse.tresor.fehlt", String.join(", ", fehlt)).withStyle(ChatFormatting.YELLOW), true);
        level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1f, 0.6f);
        return InteractionResult.CONSUME;
    }

    /** Legt die Marke ein; false, wenn sie schon drin liegt. */
    public static boolean einlegen(ServerLevel level, BlockPos pos, int n) {
        SteigerStand stand = SteigerStand.von(level.getServer());
        if (stand == null || stand.offen() || stand.drin(n)) return false;
        stand.einlegen(n);
        level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 1.2f, 0.6f + stand.anzahl() * 0.05f);
        if (stand.anzahl() == SteigerStand.MARKEN) oeffnen(level, pos, stand);
        angleichen(level, pos, stand);
        return true;
    }

    private static void angleichen(ServerLevel level, BlockPos pos, SteigerStand stand) {
        BlockState s = level.getBlockState(pos);
        int soll = stand.offen() ? OFFEN : stand.anzahl();
        if (s.getBlock() instanceof Tresor && s.getValue(STUFE) != soll) level.setBlock(pos, s.setValue(STUFE, soll), 3);
    }

    private static void oeffnen(ServerLevel level, BlockPos pos, SteigerStand stand) {
        stand.oeffnen();
        BlockState s = level.getBlockState(pos);
        Direction d = s.getBlock() instanceof Tresor ? s.getValue(FACING) : Direction.UP;
        for (ItemStack i : schatz(level, pos)) popResourceFromFace(level, pos, d, i);
        level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 2f, 0.5f);
        level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2f, 0.5f);
        Vec3 v = Vec3.atCenterOf(pos).relative(d, 0.7);
        level.sendParticles(ParticleTypes.WAX_ON, v.x, v.y, v.z, 40, 0.4, 0.4, 0.4, 2);
        AdvancementHolder erfolg = level.getServer().getAdvancements().get(Riftverse.id("steiger_tresor"));
        for (ServerPlayer p : level.players()) {
            if (erfolg != null && p.distanceToSqr(v) < 32 * 32) p.getAdvancements().award(erfolg, "offen");
            p.sendSystemMessage(Component.translatable("meldung.riftverse.tresor.auf").withStyle(ChatFormatting.GOLD));
        }
    }

    public static List<ItemStack> schatz(ServerLevel level, BlockPos pos) {
        LootParams p = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
        return level.getServer().reloadableRegistries().getLootTable(SCHATZ).getRandomItems(p);
    }
}
