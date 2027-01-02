package dev.riftverse.klippen;

import dev.riftverse.registry.ModKlippen;
import dev.riftverse.steppe.Steppenbewohner;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

/** Hirten, Torfstecher, Fischer und Weberinnen der Klippenwelt. Leben wie die Steppenbewohner, handeln aber mit anderem. */
public class Klippenbewohner extends Steppenbewohner {
    private static final String[] MAENNER = {"Cian", "Oisín", "Padraig", "Eoin", "Fergal", "Declan", "Ruairí", "Tadhg"}, FRAUEN = {"Aoife", "Niamh", "Siobhán", "Gráinne", "Maeve", "Róisín", "Ciara", "Orla"};
    private static final String[] BERUFE = {"hirte", "torfstecher", "fischer", "weberin"};

    public Klippenbewohner(EntityType<? extends Klippenbewohner> type, Level level) {
        super(type, level);
    }

    public String berufId() {
        return BERUFE[beruf().ordinal()];
    }

    @Override
    protected String namen(RandomSource r) {
        String[] n = (aussehen() & 2) != 0 ? FRAUEN : MAENNER;
        return n[r.nextInt(n.length)];
    }

    @Override
    protected String berufSchluessel() {
        return "beruf.riftverse.klippen." + berufId();
    }

    private static MerchantOffer kauf(ItemLike ware, int anzahl, int smaragde) {
        return new MerchantOffer(new ItemCost(ware, anzahl), new ItemStack(Items.EMERALD, smaragde), 14, 3, 0.05f);
    }

    private static MerchantOffer verkauf(int smaragde, ItemLike ware, int anzahl, int max) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, smaragde), new ItemStack(ware, anzahl), max, 2, 0.05f);
    }

    @Override
    protected MerchantOffers neueAngebote() {
        MerchantOffers o = new MerchantOffers();
        switch (beruf().ordinal()) {
            case 0 -> {
                o.add(kauf(Items.WHITE_WOOL, 14, 1));
                o.add(kauf(Items.WHEAT, 18, 1));
                o.add(verkauf(1, Items.COOKED_MUTTON, 5, 14));
                o.add(verkauf(1, ModKlippen.TROCKENMAUER.get(), 12, 16));
                o.add(verkauf(2, Items.LEAD, 2, 10));
                o.add(verkauf(6, Items.GOAT_HORN, 1, 2));
            }
            case 1 -> {
                o.add(kauf(Items.BREAD, 5, 1));
                o.add(kauf(Items.LEATHER, 6, 1));
                o.add(verkauf(1, ModKlippen.TORFZIEGEL.get(), 8, 16));
                o.add(verkauf(5, Items.IRON_SHOVEL, 1, 4));
                o.add(verkauf(1, Items.LANTERN, 2, 14));
            }
            case 2 -> {
                o.add(kauf(Items.STRING, 14, 1));
                o.add(kauf(Items.IRON_INGOT, 4, 1));
                o.add(verkauf(1, Items.COOKED_COD, 6, 14));
                o.add(verkauf(3, Items.FISHING_ROD, 1, 6));
                o.add(verkauf(6, ModKlippen.RUDERBOOT.get(), 1, 4));
            }
            default -> {
                o.add(kauf(Items.WHITE_WOOL, 12, 1));
                o.add(kauf(ModKlippen.HEIDEKRAUT.get(), 16, 1));
                o.add(verkauf(1, Items.GREEN_CARPET, 6, 16));
                o.add(verkauf(1, ModKlippen.REET.get(), 8, 16));
                o.add(verkauf(2, Items.HONEY_BOTTLE, 2, 10));
                o.add(verkauf(3, Items.LEATHER_BOOTS, 1, 4));
            }
        }
        return o;
    }
}
