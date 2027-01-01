package dev.riftverse.minen.ding;

import dev.riftverse.registry.ModMinen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Steigerhacke (P-02): Gräber und Klopfer hören sie nicht. Der Steiger hört sie immer. */
public class Steigerhacke extends PickaxeItem {
    private static final Tier STUFE = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1900, 10f, 4f, 16, () -> Ingredient.of(ModMinen.KERNSTEIN.get()));

    private Steigerhacke(Properties p) {
        super(STUFE, p);
    }

    public static Steigerhacke neu() {
        return new Steigerhacke(new Properties().rarity(Rarity.RARE).fireResistant().attributes(PickaxeItem.createAttributes(STUFE, 1f, -2.8f)));
    }

    public static boolean traegt(@Nullable Entity e) {
        return e instanceof LivingEntity l && l.getMainHandItem().is(ModMinen.STEIGERHACKE.get());
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("item.riftverse.steigerhacke.info").withStyle(ChatFormatting.GRAY));
        t.add(Component.translatable("item.riftverse.steigerhacke.info2").withStyle(ChatFormatting.DARK_RED));
    }
}
