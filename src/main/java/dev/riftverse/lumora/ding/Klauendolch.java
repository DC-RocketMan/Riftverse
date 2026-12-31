package dev.riftverse.lumora.ding;

import dev.riftverse.lumora.LumoraVerhalten;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Dolch aus Leuchtklauen (M12b-18): schnell, am Tag schwächer als ein Eisenschwert, nachts deutlich stärker. */
public class Klauendolch extends SwordItem {
    public static final float NACHT_SCHADEN = 4;

    public Klauendolch(Properties p) {
        super(Tiers.IRON, p.attributes(SwordItem.createAttributes(Tiers.IRON, 2, -1.8f)));
    }

    @Override
    public float getAttackDamageBonus(Entity ziel, float schaden, DamageSource quelle) {
        return super.getAttackDamageBonus(ziel, schaden, quelle) + (LumoraVerhalten.istNacht(ziel.level()) ? NACHT_SCHADEN : 0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("item.riftverse.klauendolch.info", (int) NACHT_SCHADEN).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
