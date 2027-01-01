package dev.riftverse.registry;

import dev.riftverse.weiss.SchwarzerWuerfel;
import dev.riftverse.weiss.Tarnumhang;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

/** Blöcke und Items der ruhigen Welten (Meilenstein 14). {@link #init()} lädt die Klasse rechtzeitig. */
public final class ModHimmel {
    /** Der Boden der Weißen Ebene: reines Weiß ohne Licht und Schatten, auch anderswo. */
    public static final DeferredBlock<Block> LEERGRUND = baustein("leergrund", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
            .strength(0.8f).sound(SoundType.POWDER_SNOW)));
    /** Woraus die Würfel in der Ebene bestehen. */
    public static final DeferredBlock<SchwarzerWuerfel> SCHWARZER_WUERFEL = baustein("schwarzer_wuerfel", () -> new SchwarzerWuerfel(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK).strength(2f, 1200f).sound(SoundType.POWDER_SNOW)));
    public static final DeferredItem<Item> LEERFASER = ModItems.ITEMS.register("leerfaser", () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Tarnumhang> TARNUMHANG = ModItems.ITEMS.register("tarnumhang",
            () -> new Tarnumhang(new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(20)).rarity(Rarity.RARE)));

    private ModHimmel() {
    }

    /** Lädt die Klasse, damit sich alles rechtzeitig einträgt. */
    public static void init() {
    }

    private static <B extends Block> DeferredBlock<B> baustein(String name, Supplier<B> s) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, s);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
