package dev.riftverse.minen;

import com.mojang.serialization.MapCodec;
import dev.riftverse.recipe.MachineRecipe;
import dev.riftverse.recipe.MachineRecipeInput;
import dev.riftverse.tech.MachineKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Der Brecher im Brecherwerk (M13-12, M13-16): läuft mit dem Strom der Grube und mahlt wie eine Erzmühle, ohne eigene
 * Energie. Jeder Klick mit Erz in der Hand mahlt ein Stück.
 */
public class Brecher extends HorizontalDirectionalBlock implements StromBlock {
    public Brecher(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(StromLicht.AN, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(Brecher::new);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, StromLicht.AN);
    }

    @Override
    public BlockState mitStrom(BlockState s, boolean strom, boolean nacht) {
        return s.setValue(StromLicht.AN, strom);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void neighborChanged(BlockState s, Level level, BlockPos pos, Block nachbar, BlockPos von, boolean schub) {
        if (level.isClientSide || MinenStrom.istMine(level)) return;
        BlockState neu = mitStrom(s, level.hasNeighborSignal(pos), false);
        if (neu != s) level.setBlock(pos, neu, Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        RecipeHolder<MachineRecipe> r = level.getRecipeManager().getRecipeFor(MachineKind.ERZMUEHLE.recipeType(),
                new MachineRecipeInput(List.of(stack.copyWithCount(1)), ""), level).orElse(null);
        if (r == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level instanceof ServerLevel sl)) return ItemInteractionResult.SUCCESS;
        if (!s.getValue(StromLicht.AN)) {
            keinStrom(player);
            return ItemInteractionResult.CONSUME;
        }
        stack.consume(1, player);
        Direction f = s.getValue(FACING);
        double x = pos.getX() + 0.5 + f.getStepX() * 0.7, y = pos.getY() + 0.3, z = pos.getZ() + 0.5 + f.getStepZ() * 0.7;
        for (ItemStack aus : r.value().roll(level.random)) {
            level.addFreshEntity(new ItemEntity(level, x, y, z, aus, f.getStepX() * 0.08, 0.05, f.getStepZ() * 0.08));
        }
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GRAVEL.defaultBlockState()), x, y + 0.3, z, 14, 0.2, 0.2, 0.2, 0.05);
        level.playSound(null, pos, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.9f, 0.55f + level.random.nextFloat() * 0.15f);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            if (s.getValue(StromLicht.AN)) player.displayClientMessage(Component.translatable("meldung.riftverse.minen.brecher").withStyle(ChatFormatting.GREEN), true);
            else keinStrom(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void keinStrom(Player player) {
        player.displayClientMessage(Component.translatable("meldung.riftverse.minen.kein_strom").withStyle(ChatFormatting.GRAY), true);
    }
}
