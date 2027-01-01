package dev.riftverse.steppe;

import dev.riftverse.registry.ModMinen;
import dev.riftverse.registry.ModWeite;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

/** Berufe und Angebote der Steppenbewohner (M14-21). Gehandelt wird wie im Dorf mit Smaragden. */
public final class SteppenHandel {
    public enum Beruf {
        HIRTE, REITER, SCHMIED, SCHAMANIN;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public static Beruf von(int i) {
            return values()[Math.floorMod(i, values().length)];
        }
    }

    private SteppenHandel() {
    }

    private static MerchantOffer kauf(ItemLike ware, int anzahl, int smaragde) {
        return new MerchantOffer(new ItemCost(ware, anzahl), new ItemStack(Items.EMERALD, smaragde), 14, 3, 0.05f);
    }

    private static MerchantOffer verkauf(int smaragde, ItemStack ware, int max) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, smaragde), ware, max, 2, 0.05f);
    }

    private static MerchantOffer verkauf(int smaragde, ItemLike ware, int anzahl, int max) {
        return verkauf(smaragde, new ItemStack(ware, anzahl), max);
    }

    public static MerchantOffers angebote(Beruf b, RandomSource r) {
        MerchantOffers o = new MerchantOffers();
        switch (b) {
            case HIRTE -> {
                o.add(kauf(ModWeite.WINDGRAS.get(), 24, 1));
                o.add(kauf(Items.WHITE_WOOL, 14, 1));
                o.add(verkauf(1, ModWeite.JURTENFILZ.get(), 8, 16));
                o.add(verkauf(1, ModWeite.JURTENBORTE.get(), 4, 16));
                o.add(verkauf(1, Items.COOKED_MUTTON, 5, 14));
                o.add(verkauf(2, Items.LEAD, 2, 10));
            }
            case REITER -> {
                o.add(kauf(Items.LEATHER, 6, 1));
                o.add(kauf(Items.APPLE, 8, 1));
                o.add(verkauf(6, Items.SADDLE, 1, 4));
                o.add(verkauf(3, Items.GOLDEN_CARROT, 4, 10));
                o.add(verkauf(7, r.nextBoolean() ? Items.IRON_HORSE_ARMOR : Items.GOLDEN_HORSE_ARMOR, 1, 3));
                o.add(verkauf(8, Items.NAME_TAG, 1, 3));
            }
            case SCHMIED -> {
                o.add(kauf(Items.COAL, 14, 1));
                o.add(kauf(Items.IRON_INGOT, 4, 1));
                o.add(verkauf(1, Items.ARROW, 16, 16));
                o.add(verkauf(3, Items.BOW, 1, 6));
                o.add(verkauf(2, Items.SHEARS, 1, 6));
                o.add(verkauf(1, Items.LANTERN, 2, 14));
            }
            case SCHAMANIN -> {
                o.add(kauf(Items.BONE, 10, 1));
                o.add(kauf(ModWeite.SONNENGLAS.get(), 2, 1));
                // Sie kennt die Wüste mit den zwei Sonnen und weiß, was dort lauscht
                o.add(verkauf(3, ModMinen.KLOPFSTEIN.get(), 2, 8));
                o.add(verkauf(5, ModMinen.FILZSOHLEN.get(), 1, 4));
                o.add(verkauf(4, PotionContents.createItemStack(Items.POTION, Potions.NIGHT_VISION), 6));
                o.add(verkauf(5, PotionContents.createItemStack(Items.POTION, Potions.HEALING), 6));
                o.add(verkauf(2, Items.HONEY_BOTTLE, 2, 10));
            }
        }
        return o;
    }
}
