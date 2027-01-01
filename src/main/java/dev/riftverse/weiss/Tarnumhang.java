package dev.riftverse.weiss;

import dev.riftverse.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Tarnumhang (M14-12): Wer ihn trägt, wird von Mobs erst aus einem Viertel der Entfernung bemerkt. */
public class Tarnumhang extends ArmorItem {
    /** So viel von der normalen Sichtweite bleibt den Mobs. */
    public static final double SICHT = 0.25;

    public Tarnumhang(Properties p) {
        super(ModArmorMaterials.TARNUMHANG, Type.CHESTPLATE, p);
    }

    public static boolean traegt(LivingEntity e) {
        return e.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Tarnumhang;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> t, TooltipFlag f) {
        t.add(Component.translatable("item.riftverse.tarnumhang.info").withStyle(ChatFormatting.GRAY));
    }
}
