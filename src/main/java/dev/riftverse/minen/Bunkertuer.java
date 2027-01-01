package dev.riftverse.minen;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/** Schwere Tür der Schutzbunker (M13-14): geht nur auf, wenn die Grube wieder Strom hat. */
public class Bunkertuer extends DoorBlock {
    public Bunkertuer(Properties p) {
        super(BlockSetType.IRON, p);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (MinenStrom.istMine(level) && !MinenStrom.an(level, pos)) {
            player.displayClientMessage(Component.translatable("meldung.riftverse.minen.tuer").withStyle(ChatFormatting.GRAY), true);
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1f, 0.5f);
            return InteractionResult.CONSUME;
        }
        BlockState neu = s.cycle(OPEN);
        level.setBlock(pos, neu, 10);
        level.playSound(null, pos, neu.getValue(OPEN) ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.4f, 0.55f);
        level.gameEvent(player, neu.getValue(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
        return InteractionResult.CONSUME;
    }
}
