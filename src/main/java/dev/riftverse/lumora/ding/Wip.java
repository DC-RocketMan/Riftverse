package dev.riftverse.lumora.ding;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Gegenstände aus Lumenharz, die als „Work in Progress“ markiert sind (M12b-17): benutzbar, aber noch nicht endgültig. */
public final class Wip {
    private Wip() {
    }

    static void zeile(Item item, List<Component> text) {
        text.add(Component.translatable(item.getDescriptionId() + ".info").withStyle(ChatFormatting.GRAY));
        text.add(Component.translatable("tooltip.riftverse.wip").withStyle(ChatFormatting.GOLD));
    }

    public static class Ding extends Item {
        public Ding(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
            zeile(this, text);
        }
    }

    public static class BlockDing extends BlockItem {
        public BlockDing(Block block, Properties p) {
            super(block, p);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
            zeile(this, text);
        }
    }

    public static class Fackel extends StandingAndWallBlockItem {
        public Fackel(Block stehend, Block wand, Properties p) {
            super(stehend, wand, p, net.minecraft.core.Direction.DOWN);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
            zeile(this, text);
        }
    }
}
