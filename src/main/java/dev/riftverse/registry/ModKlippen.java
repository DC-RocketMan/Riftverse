package dev.riftverse.registry;

import dev.riftverse.klippen.Torfblock;
import dev.riftverse.land.Landpflanze;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

/** Blöcke und Items der Irischen Klippenwelt (Meilenstein 14d). {@link #init()} lädt die Klasse rechtzeitig. */
public final class ModKlippen {
    public static final DeferredBlock<Block> KLIPPENFELS = baustein("klippenfels", () -> new Block(fels(MapColor.COLOR_GRAY)));
    public static final DeferredBlock<Block> KLIPPENFELS_HELL = baustein("klippenfels_hell", () -> new Block(fels(MapColor.STONE)));
    public static final DeferredBlock<Block> KLIPPENFELS_DUNKEL = baustein("klippenfels_dunkel", () -> new Block(fels(MapColor.COLOR_BLACK)));
    public static final DeferredBlock<Block> KLIPPENFELS_MOOS = baustein("klippenfels_moos", () -> new Block(fels(MapColor.PLANT)));
    public static final DeferredBlock<WallBlock> TROCKENMAUER = baustein("trockenmauer", () -> new WallBlock(fels(MapColor.STONE)));
    public static final DeferredBlock<Block> BRUCHSTEIN = baustein("bruchstein", () -> new Block(fels(MapColor.STONE)));
    public static final DeferredBlock<StairBlock> BRUCHSTEIN_TREPPE = baustein("bruchstein_treppe", () -> new StairBlock(BRUCHSTEIN.get().defaultBlockState(), fels(MapColor.STONE)));
    public static final DeferredBlock<SlabBlock> BRUCHSTEIN_STUFE = baustein("bruchstein_stufe", () -> new SlabBlock(fels(MapColor.STONE)));
    public static final DeferredBlock<Block> KALKPUTZ = baustein("kalkputz", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops().strength(1.2f, 4f).sound(SoundType.CALCITE)));
    public static final DeferredBlock<Block> REET = baustein("reet", () -> new Block(reet()));
    public static final DeferredBlock<StairBlock> REET_TREPPE = baustein("reet_treppe", () -> new StairBlock(REET.get().defaultBlockState(), reet()));
    public static final DeferredBlock<SlabBlock> REET_STUFE = baustein("reet_stufe", () -> new SlabBlock(reet()));

    /** Nasser Torf, wie er im Moor liegt. Gibt Torfziegel. */
    public static final DeferredBlock<Torfblock> TORF = baustein("torf", () -> new Torfblock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(0.7f).speedFactor(0.8f).sound(SoundType.MUD)));
    /** Neun Torfziegel, zum Trocknen gestapelt. */
    public static final DeferredBlock<RotatedPillarBlock> TORFSTAPEL = baustein("torfstapel", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(0.8f).sound(SoundType.ROOTED_DIRT).ignitedByLava()));

    public static final DeferredBlock<Landpflanze> BINSEN = baustein("binsen", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> HEIDEKRAUT = baustein("heidekraut", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> KLIPPENGOLD = baustein("klippengold", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> SCHAFGARBE = baustein("schafgarbe", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> ROTKLEE = baustein("rotklee", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> STECHGINSTER = baustein("stechginster", () -> new Landpflanze(pflanze()));

    /** Das Licht im Leuchtturm; nachts zieht es zwei Strahlen über das Meer. */
    public static final DeferredBlock<dev.riftverse.klippen.Leuchtfeuer> LEUCHTFEUER = baustein("leuchtfeuer", () -> new dev.riftverse.klippen.Leuchtfeuer(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
            .strength(1.5f).sound(SoundType.GLASS).lightLevel(s -> 15).noOcclusion()));

    /** Windrad nach dem Vorbild von IndustrialCraft 2. */
    public static final DeferredBlock<dev.riftverse.tech.TechBlock> WINDRAD = baustein("windrad", () -> new dev.riftverse.tech.TechBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
            .requiresCorrectToolForDrops().strength(2.5f, 5f).sound(SoundType.METAL), () -> ModBlockEntities.WINDRAD.get(), true));

    /** Brennt fünfmal so lange wie Kohle (Datenliste {@code neoforge:furnace_fuels}). */
    public static final DeferredItem<Item> TORFZIEGEL = ModItems.ITEMS.register("torfziegel", () -> new Item(new Item.Properties()));
    public static final DeferredItem<dev.riftverse.klippen.RuderbootItem> RUDERBOOT = ModItems.ITEMS.register("ruderboot", () -> new dev.riftverse.klippen.RuderbootItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> PAPAGEITAUCHER_EI = ei("papageitaucher", ModEntities.PAPAGEITAUCHER, 0x22242A, 0xEE7A22);
    public static final DeferredItem<Item> KLIPPENRIND_EI = ei("klippenrind", ModEntities.KLIPPENRIND, 0x1F1C1C, 0xD8CFB8);
    public static final DeferredItem<Item> HIRTENHUND_EI = ei("hirtenhund", ModEntities.HIRTENHUND, 0x1E1D1F, 0xEEEAE2);
    public static final DeferredItem<Item> KLIPPENBEWOHNER_EI = ei("klippenbewohner", ModEntities.KLIPPENBEWOHNER, 0xE4DCC4, 0x5C5138);
    public static final DeferredItem<Item> BANSHEE_EI = ei("banshee", ModEntities.BANSHEE, 0x8C9CA0, 0xA8F0E0);

    private static DeferredItem<Item> ei(String name, Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> typ, int a, int b) {
        return ModItems.ITEMS.register(name + "_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(typ, a, b, new Item.Properties()));
    }

    private ModKlippen() {
    }

    /** Lädt die Klasse, damit sich alles rechtzeitig einträgt. */
    public static void init() {
    }

    private static BlockBehaviour.Properties fels(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).requiresCorrectToolForDrops().strength(1.5f, 6f).sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties reet() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_YELLOW).strength(0.6f).sound(SoundType.GRASS).ignitedByLava();
    }

    private static BlockBehaviour.Properties pflanze() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS).ignitedByLava()
                .replaceable().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ);
    }

    private static <B extends Block> DeferredBlock<B> baustein(String name, Supplier<B> s) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, s);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
