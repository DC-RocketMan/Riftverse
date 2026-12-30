package dev.riftverse.item;

import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.MultiverseData;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.dichte.Genom;
import dev.riftverse.universe.dichte.Merkmal;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Genom-Analysator (Meilenstein 11b, Entscheidung M11b-17): zeigt im Universum die Stärke aller 15 Merkmale als
 * Balken. Fest gezüchtete Merkmale sind markiert, eine Mutation auch.
 */
public class GenomAnalysatorItem extends Item {
    private static final int BALKEN = 12;

    public GenomAnalysatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl)) return InteractionResultHolder.success(stack);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 1.3f);

        UniverseId id = Multiverse.at(level, player.blockPosition());
        if (id == null) {
            player.sendSystemMessage(Component.translatable("message.riftverse.genom.heimat").withStyle(ChatFormatting.AQUA));
            return InteractionResultHolder.success(stack);
        }
        UniverseProfile p = UniverseProfile.get(id);
        Genom g = p.genom;
        if (g == null) {
            player.sendSystemMessage(Component.translatable("message.riftverse.genom.kein").withStyle(ChatFormatting.GOLD));
            return InteractionResultHolder.success(stack);
        }
        int[] plan = p.zucht != null ? MultiverseData.get(sl.getServer()).bauplan(id) : null;
        player.sendSystemMessage(Component.literal("━━ ").append(Component.translatable("message.riftverse.genom.kopf", p.name))
                .append(" ━━").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        for (Merkmal m : Merkmal.ALLE) {
            double w = g.w(m);
            int voll = (int) Math.round(w * BALKEN);
            MutableComponent zeile = Component.literal(" ")
                    .append(Component.literal("█".repeat(voll)).withStyle(farbe(w)))
                    .append(Component.literal("█".repeat(BALKEN - voll)).withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(" "))
                    .append(Component.translatable("merkmal.riftverse." + m.id).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal(" " + Math.round(w * 100) + " %").withStyle(ChatFormatting.WHITE));
            if (plan != null && plan[m.ordinal()] != Genom.ZUFAELLIG) {
                zeile.append(Component.translatable("message.riftverse.genom.fest").withStyle(ChatFormatting.AQUA));
            }
            if (g.mutation() == m) zeile.append(Component.translatable("message.riftverse.genom.mutation").withStyle(ChatFormatting.RED));
            player.sendSystemMessage(zeile);
        }
        return InteractionResultHolder.success(stack);
    }

    private static ChatFormatting farbe(double w) {
        if (w < 0.2) return ChatFormatting.BLUE;
        if (w < 0.45) return ChatFormatting.GREEN;
        if (w < 0.7) return ChatFormatting.YELLOW;
        if (w < 0.9) return ChatFormatting.GOLD;
        return ChatFormatting.RED;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.riftverse.genom_analysator.lore").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }
}
