package dev.riftverse.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;

/**
 * Notizen der Bergleute (M13-17, M13-18): sechzehn kurze Entwürfe (13 bis 16 gehören zum Steiger) als beschriebene Bücher. Titel und Text stehen in der
 * Sprachdatei ({@code notiz.riftverse.minen.<n>.titel} und {@code .text}), David ändert sie dort.
 */
public final class MinenNotizen {
    public static final int ANZAHL = 16, ALLGEMEIN = 12;
    public static final ResourceKey<LootTable> KISTE = ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/minen_kiste"));
    public static final ResourceKey<LootTable> FASS = ResourceKey.create(Registries.LOOT_TABLE, Riftverse.id("chests/minen_fass"));

    private MinenNotizen() {
    }

    /** Notiz Nummer {@code n} (1 bis {@link #ANZAHL}) als Buch. */
    public static ItemStack buch(int n) {
        ItemStack b = new ItemStack(Items.WRITTEN_BOOK);
        b.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Notiz " + n), "?", 0,
                List.of(Filterable.passThrough(Component.translatable("notiz.riftverse.minen." + n + ".text"))), true));
        b.set(DataComponents.ITEM_NAME, Component.translatable("notiz.riftverse.minen." + n + ".titel"));
        return b;
    }

    /** Legt eine bestimmte Notiz auf ein Lesepult. */
    public static void legen(BlockEntity be, int n) {
        if (be instanceof LecternBlockEntity l) l.setBook(buch(n));
    }

    /** Beim Erzeugen der Welt: Kisten und Fässer bekommen ihre Beute, Lesepulte eine Notiz. */
    public static void einrichten(BlockEntity be, long hash) {
        if (be instanceof RandomizableContainerBlockEntity k) {
            k.setLootTable(be.getBlockState().is(net.minecraft.world.level.block.Blocks.BARREL) ? FASS : KISTE, hash);
        } else if (be instanceof LecternBlockEntity l) {
            l.setBook(buch(1 + (int) (MinenGelaende.einheit(hash, 0) * (ALLGEMEIN - 0.001))));
        }
    }
}
