package dev.riftverse.minen.ding;

import dev.riftverse.registry.ModDataComponents;
import dev.riftverse.registry.ModMinen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Messingmarke eines Bergmanns der Nachtschicht (P-04). Elf liegen in Kisten, die zwölfte trägt der Steiger. */
public class Marke extends Item {
    public Marke(Properties p) {
        super(p);
    }

    public static ItemStack stapel(int nummer) {
        ItemStack s = new ItemStack(ModMinen.MARKE.get());
        s.set(ModDataComponents.MARKE.get(), nummer);
        return s;
    }

    /** 1 bis 12, oder 0 ohne Nummer. */
    public static int nummer(ItemStack s) {
        return s.getOrDefault(ModDataComponents.MARKE.get(), 0);
    }

    @Override
    public Component getName(ItemStack s) {
        int n = nummer(s);
        return n == 0 ? super.getName(s) : Component.translatable("item.riftverse.marke.nummer", n);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        int n = nummer(s);
        if (n > 0) t.add(Component.translatable("item.riftverse.marke." + n).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        t.add(Component.translatable("item.riftverse.marke.info").withStyle(ChatFormatting.DARK_GRAY));
    }
}
