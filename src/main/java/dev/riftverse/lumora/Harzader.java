package dev.riftverse.lumora;

import dev.riftverse.registry.ModLumora;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * Harzader im Lumenholz (M12b-16): Rechtsklick mit einer Axt zapft 1 bis 3 Lumenharz ab, die Ader wird dunkel und füllt
 * sich nach etwa 20 Minuten wieder. Der Baum bleibt stehen.
 */
public class Harzader extends RotatedPillarBlock {
    public static final BooleanProperty VOLL = BooleanProperty.create("voll");
    /** Ein Block bekommt im Mittel alle 68 Sekunden einen Zufallstick; 18 davon sind gut 20 Minuten. */
    static final int NACHWACHSEN = 18;

    public Harzader(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(VOLL, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(VOLL));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(VOLL) || !stack.canPerformAction(ItemAbilities.AXE_STRIP)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        level.playSound(player, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1, 0.8f);
        if (level instanceof ServerLevel sl) {
            zapfen(state, sl, pos, hit.getDirection());
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Zapft die Ader an und wirft das Harz aus der angeklickten Seite. */
    public static void zapfen(BlockState state, ServerLevel level, BlockPos pos, Direction seite) {
        popResourceFromFace(level, pos, seite, new ItemStack(ModLumora.LUMENHARZ.get(), 1 + level.random.nextInt(3)));
        level.setBlock(pos, state.setValue(VOLL, false), Block.UPDATE_ALL);
        level.sendParticles(new DustParticleOptions(LumoraVerhalten.farbe(0x40F0E0), 1.1f), pos.getX() + 0.5 + seite.getStepX() * 0.6,
                pos.getY() + 0.5, pos.getZ() + 0.5 + seite.getStepZ() * 0.6, 14, 0.2, 0.3, 0.2, 0);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(VOLL);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(VOLL) && random.nextInt(NACHWACHSEN) == 0) level.setBlock(pos, state.setValue(VOLL, true), Block.UPDATE_ALL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(VOLL) || r.nextInt(14) != 0) return;
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        if (level.getBlockState(pos.relative(d)).isAir()) {
            level.addParticle(new DustParticleOptions(LumoraVerhalten.farbe(0x40F0E0), 0.6f), pos.getX() + 0.5 + d.getStepX() * 0.55,
                    pos.getY() + r.nextDouble(), pos.getZ() + 0.5 + d.getStepZ() * 0.55, 0, -0.03, 0);
        }
    }
}
