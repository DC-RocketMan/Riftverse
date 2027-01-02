package dev.riftverse.registry;

import dev.riftverse.steppe.Windgras;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

/**
 * Blöcke und Items der weiten Welten (Meilenstein 14b): Steppe und Doppelsonnen-Wüste. {@link #init()} lädt die Klasse
 * rechtzeitig.
 */
public final class ModWeite {

    // ------------------------------------------------------------------ Steppe

    public static final DeferredBlock<Windgras> WINDGRAS = baustein("windgras", () -> new Windgras(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD)
            .noCollission().instabreak().sound(SoundType.GRASS).ignitedByLava().pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));
    public static final DeferredBlock<RotatedPillarBlock> WINDGRASBALLEN = baustein("windgrasballen", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.GOLD).strength(0.5f).sound(SoundType.GRASS).ignitedByLava()));
    public static final DeferredBlock<Block> JURTENFILZ = baustein("jurtenfilz", () -> new Block(filz()));
    public static final DeferredBlock<SlabBlock> JURTENFILZ_STUFE = baustein("jurtenfilz_stufe", () -> new SlabBlock(filz()));
    public static final DeferredBlock<Block> JURTENBORTE = baustein("jurtenborte", () -> new Block(filz()));

    /** Eingang zum Bau der Murmeltiere. */
    public static final DeferredBlock<dev.riftverse.steppe.Murmelbau> MURMELBAU = baustein("murmelbau", () -> new dev.riftverse.steppe.Murmelbau(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIRT).strength(0.5f).sound(SoundType.ROOTED_DIRT).noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final net.neoforged.neoforge.registries.DeferredItem<Item> WILDPFERD_EI = ei("wildpferd", ModEntities.WILDPFERD, 0xC49A62, 0x33251D);
    public static final net.neoforged.neoforge.registries.DeferredItem<Item> BISON_EI = ei("bison", ModEntities.BISON, 0x5C3B24, 0x9A8F80);
    public static final net.neoforged.neoforge.registries.DeferredItem<Item> STEPPENWOLF_EI = ei("steppenwolf", ModEntities.STEPPENWOLF, 0x9A8D78, 0xE9B23C);
    public static final net.neoforged.neoforge.registries.DeferredItem<Item> STEPPENADLER_EI = ei("steppenadler", ModEntities.STEPPENADLER, 0x7A5632, 0xE2AE3A);
    public static final net.neoforged.neoforge.registries.DeferredItem<Item> MURMELTIER_EI = ei("murmeltier", ModEntities.MURMELTIER, 0xB58A50, 0x6E4E2E);
    public static final net.neoforged.neoforge.registries.DeferredItem<Item> STEPPENBEWOHNER_EI = ei("steppenbewohner", ModEntities.STEPPENBEWOHNER, 0x2F5F8F, 0xD9A83F);

    private static net.neoforged.neoforge.registries.DeferredItem<Item> ei(String name, Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> typ, int a, int b) {
        return ModItems.ITEMS.register(name + "_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(typ, a, b, new Item.Properties()));
    }

    // ------------------------------------------------------------------ Doppelsonnen-Wüste

    /** Von Blitzen geschmolzener Sand, golden und durchscheinend (M14-29). */
    public static final DeferredBlock<TransparentBlock> SONNENGLAS = baustein("sonnenglas", () -> new TransparentBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW).strength(0.6f).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 7)
            .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    /** Glatt geschliffene Wand der Wurmgänge. */
    public static final DeferredBlock<Block> WURMSTEIN = baustein("wurmstein", () -> new Block(BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_ORANGE).requiresCorrectToolForDrops().strength(1.4f, 4f).sound(SoundType.CALCITE)));

    // ------------------------------------------------------------------ Solarpanels (M14-30)

    public static final java.util.Map<dev.riftverse.tech.Solarart, DeferredBlock<dev.riftverse.tech.TechBlock>> SOLAR = new java.util.EnumMap<>(dev.riftverse.tech.Solarart.class);

    static {
        for (dev.riftverse.tech.Solarart a : dev.riftverse.tech.Solarart.values()) {
            SOLAR.put(a, baustein(a.id, () -> new dev.riftverse.tech.TechBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).requiresCorrectToolForDrops()
                    .strength(2.5f, 5f).sound(SoundType.METAL), () -> ModBlockEntities.SOLARPANEL.get(), true)));
        }
    }

    private ModWeite() {
    }

    /** Lädt die Klasse, damit sich alles rechtzeitig einträgt. */
    public static void init() {
    }

    private static BlockBehaviour.Properties filz() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOL).strength(0.8f).sound(SoundType.WOOL).ignitedByLava();
    }

    private static <B extends Block> DeferredBlock<B> baustein(String name, Supplier<B> s) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, s);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
