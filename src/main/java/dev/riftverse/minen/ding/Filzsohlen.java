package dev.riftverse.minen.ding;

import dev.riftverse.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Filzsohlen (M13-30): kommen unter die getragenen Stiefel, egal welche, und machen Schritte viel leiser. */
public class Filzsohlen extends Item {
    public Filzsohlen(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand), schuhe = player.getItemBySlot(EquipmentSlot.FEET);
        if (schuhe.isEmpty() || schuhe.has(ModDataComponents.FILZ.get())) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable("item.riftverse.filzsohlen." + (schuhe.isEmpty() ? "barfuss" : "schon")).withStyle(ChatFormatting.GRAY), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            anbringen(schuhe);
            level.playSound(null, player.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1f, 0.8f);
            player.displayClientMessage(Component.translatable("item.riftverse.filzsohlen.dran", schuhe.getHoverName()).withStyle(ChatFormatting.GREEN), true);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void anbringen(ItemStack schuhe) {
        schuhe.set(ModDataComponents.FILZ.get(), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("item.riftverse.filzsohlen.info").withStyle(ChatFormatting.GRAY));
    }
}
