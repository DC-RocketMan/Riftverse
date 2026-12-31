package dev.riftverse.registry;

import dev.riftverse.dorf.LeuchtLogik;
import dev.riftverse.lumora.Fallwasser;
import dev.riftverse.lumora.Gischt;
import dev.riftverse.lumora.LumoraArt;
import dev.riftverse.lumora.LumoraAufsitzer;
import dev.riftverse.lumora.LumoraHaengend;
import dev.riftverse.lumora.LumoraHochpflanze;
import dev.riftverse.lumora.LumoraLeuchtblock;
import dev.riftverse.lumora.LumoraPflanze;
import dev.riftverse.lumora.LumoraSeerose;
import dev.riftverse.lumora.LumoraTang;
import dev.riftverse.lumora.LumoraTeppich;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Blöcke und Items von Lumora (Meilenstein 12a): die Pflanzen P01 bis P36, die Bausteine der Bäume und Pilze und
 * das Fallwasser mit seiner Gischt. Sie hängen an den Registern von {@link ModBlocks} und {@link ModItems};
 * {@link #init()} lädt die Klasse rechtzeitig.
 */
public final class ModLumora {

    /** Alle Pflanzen nach Name, in Handbuch-Reihenfolge (für Herbarium und Handbuch). */
    public static final Map<String, DeferredBlock<? extends Block>> PFLANZEN = new LinkedHashMap<>();

    // ------------------------------------------------------------------ Bodenpflanzen (ein Block)

    public static final DeferredBlock<LumoraPflanze> GLOCKENBUSCH = pflanze("glockenbusch", LumoraArt.GLOCKENBUSCH);
    public static final DeferredBlock<LumoraPflanze> DORNENLICHT = pflanze("dornenlicht", LumoraArt.DORNENLICHT);
    public static final DeferredBlock<LumoraPflanze> FEDERBUSCH = pflanze("federbusch", LumoraArt.FEDERBUSCH);
    public static final DeferredBlock<LumoraPflanze> STERNENKLEE = pflanze("sternenklee", LumoraArt.STERNENKLEE);
    public static final DeferredBlock<LumoraPflanze> KUGELPILZ = pflanze("kugelpilz", LumoraArt.KUGELPILZ);
    public static final DeferredBlock<LumoraPflanze> WIRBELBLUETE = pflanze("wirbelbluete", LumoraArt.WIRBELBLUETE);
    public static final DeferredBlock<LumoraPflanze> KRISTALLROSE = pflanze("kristallrose", LumoraArt.KRISTALLROSE);
    public static final DeferredBlock<LumoraPflanze> TAUGLOCKE = pflanze("tauglocke", LumoraArt.TAUGLOCKE);
    public static final DeferredBlock<LumoraPflanze> SCHWEBSAMEN = pflanze("schwebsamen", LumoraArt.SCHWEBSAMEN);
    public static final DeferredBlock<LumoraPflanze> FANGKELCH = pflanze("fangkelch", LumoraArt.FANGKELCH);

    // ------------------------------------------------------------------ zwei Blöcke hoch

    public static final DeferredBlock<LumoraHochpflanze> FAECHERFARN = hochpflanze("faecherfarn", LumoraArt.FAECHERFARN);
    public static final DeferredBlock<LumoraHochpflanze> LATERNENGRAS = hochpflanze("laternengras", LumoraArt.LATERNENGRAS);
    public static final DeferredBlock<LumoraHochpflanze> LEUCHTSCHILF = hochpflanze("leuchtschilf", LumoraArt.LEUCHTSCHILF);
    public static final DeferredBlock<LumoraHochpflanze> ATEMBLATT = hochpflanze("atemblatt", LumoraArt.ATEMBLATT);
    public static final DeferredBlock<LumoraHochpflanze> SONNENKELCH = hochpflanze("sonnenkelch", LumoraArt.SONNENKELCH);
    public static final DeferredBlock<LumoraHochpflanze> MONDLILIE = hochpflanze("mondlilie", LumoraArt.MONDLILIE);

    // ------------------------------------------------------------------ hängend

    public static final DeferredBlock<LumoraHaengend> SEUFZERBLUETE = haengend("seufzerbluete", LumoraArt.SEUFZERBLUETE, true);
    public static final DeferredBlock<LumoraHaengend> LUFTKNOLLE = haengend("luftknolle", LumoraArt.LUFTKNOLLE, true);
    public static final DeferredBlock<LumoraHaengend> PERLENRANKE = haengend("perlenranke", LumoraArt.PERLENRANKE, false);
    public static final DeferredBlock<LumoraHaengend> PERLENRANKE_SPITZE = haengend("perlenranke_spitze", LumoraArt.PERLENRANKE, true);
    public static final DeferredBlock<LumoraHaengend> TRAENENRANKE = haengend("traenenranke", LumoraArt.TRAENENRANKE, false);
    public static final DeferredBlock<LumoraHaengend> TRAENENRANKE_SPITZE = haengend("traenenranke_spitze", LumoraArt.TRAENENRANKE, true);
    public static final DeferredBlock<LumoraHaengend> LICHTLIANE = haengend("lichtliane", LumoraArt.LICHTLIANE, false);
    public static final DeferredBlock<LumoraHaengend> LICHTLIANE_SPITZE = haengend("lichtliane_spitze", LumoraArt.LICHTLIANE, true);

    // ------------------------------------------------------------------ flach auf Boden und Wänden

    public static final DeferredBlock<LumoraTeppich> PULSMOOS = mitItem("pulsmoos",
            () -> new LumoraTeppich(LumoraArt.PULSMOOS, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.1f)
                    .sound(SoundType.MOSS_CARPET).pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> s.getValue(LeuchtLogik.ANGEREGT) ? 12 : s.getValue(LeuchtLogik.LEUCHTET) ? LumoraArt.PULSMOOS.nacht : 0)));
    public static final DeferredBlock<LumoraAufsitzer> TEPPICHFLECHTE = aufsitzer("teppichflechte", LumoraArt.TEPPICHFLECHTE);
    public static final DeferredBlock<LumoraAufsitzer> FUNKENORCHIDEE = aufsitzer("funkenorchidee", LumoraArt.FUNKENORCHIDEE);
    public static final DeferredBlock<LumoraAufsitzer> WUERGRANKE = aufsitzer("wuergranke", LumoraArt.WUERGRANKE);

    // ------------------------------------------------------------------ Wasser

    public static final DeferredBlock<LumoraSeerose> SPIEGELSEEROSE = mitItem("spiegelseerose",
            () -> new LumoraSeerose(LumoraArt.SPIEGELSEEROSE, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).instabreak()
                    .sound(SoundType.LILY_PAD).noOcclusion().pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> LeuchtLogik.licht(s, LumoraArt.SPIEGELSEEROSE.nacht, 0))));
    public static final DeferredBlock<LumoraTang> SCHLEIERTANG = mitItem("schleiertang",
            () -> new LumoraTang(LumoraArt.SCHLEIERTANG, BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollission()
                    .instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY)
                    .lightLevel(s -> LeuchtLogik.licht(s, LumoraArt.SCHLEIERTANG.nacht, LumoraArt.SCHLEIERTANG.tag))));

    // ------------------------------------------------------------------ Bäume (P01 bis P06, P08)

    public static final DeferredBlock<RotatedPillarBlock> LUMENHOLZ = holz("lumenholz", MapColor.COLOR_CYAN, 0);
    /** Harzader im Lumenbaum: leuchtet türkis; in Meilenstein 12b liefert sie Lumenharz. */
    public static final DeferredBlock<RotatedPillarBlock> LUMENHOLZ_ADER = holz("lumenholz_ader", MapColor.DIAMOND, 11);
    public static final DeferredBlock<LeavesBlock> LUMENLAUB = laub("lumenlaub", MapColor.COLOR_GREEN, 2);
    public static final DeferredBlock<RotatedPillarBlock> SCHIRMHOLZ = holz("schirmholz", MapColor.TERRACOTTA_BROWN, 0);
    public static final DeferredBlock<LeavesBlock> SCHIRMLAUB = laub("schirmlaub", MapColor.COLOR_GREEN, 0);
    public static final DeferredBlock<LeavesBlock> SCHIRMLAUB_UNTERSEITE = laub("schirmlaub_unterseite", MapColor.COLOR_PURPLE, 8);
    public static final DeferredBlock<RotatedPillarBlock> WURZELHOLZ = holz("wurzelholz", MapColor.TERRACOTTA_GRAY, 0);
    public static final DeferredBlock<RotatedPillarBlock> WURZELHOLZ_ADER = holz("wurzelholz_ader", MapColor.COLOR_ORANGE, 9);
    public static final DeferredBlock<RotatedPillarBlock> WEIDENHOLZ = holz("weidenholz", MapColor.TERRACOTTA_LIGHT_GRAY, 0);
    public static final DeferredBlock<LeavesBlock> TRAENENLAUB = laub("traenenlaub", MapColor.COLOR_LIGHT_GREEN, 3);
    public static final DeferredBlock<RotatedPillarBlock> PALMHOLZ = holz("palmholz", MapColor.TERRACOTTA_YELLOW, 5);
    public static final DeferredBlock<LeavesBlock> PALMWEDEL = laub("palmwedel", MapColor.COLOR_GREEN, 0);
    public static final DeferredBlock<RotatedPillarBlock> HOEHENBIRKE_HOLZ = holz("hoehenbirke_holz", MapColor.COLOR_LIGHT_BLUE, 5);
    public static final DeferredBlock<LeavesBlock> HOEHENBIRKE_LAUB = laub("hoehenbirke_laub", MapColor.COLOR_LIGHT_GREEN, 0);
    public static final DeferredBlock<RotatedPillarBlock> RIESENFARN_STAMM = holz("riesenfarn_stamm", MapColor.TERRACOTTA_GREEN, 0);
    public static final DeferredBlock<LeavesBlock> FARNWEDEL = laub("farnwedel", MapColor.COLOR_GREEN, 2);

    // ------------------------------------------------------------------ Pilze (P23, P24)

    public static final DeferredBlock<Block> SCHIRMLING_HUT = baustein("schirmling_hut",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.2f).sound(SoundType.WOOD).lightLevel(s -> 3)));
    public static final DeferredBlock<LumoraLeuchtblock> SCHIRMLING_LAMELLEN = baustein("schirmling_lamellen",
            () -> new LumoraLeuchtblock(0x7AF0FF, false, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.2f).sound(SoundType.WOOD).lightLevel(s -> 11)));
    public static final DeferredBlock<RotatedPillarBlock> SCHIRMLING_STIEL = holz("schirmling_stiel", MapColor.WOOL, 0);
    public static final DeferredBlock<RotatedPillarBlock> SPORENTURM_STIEL = holz("sporenturm_stiel", MapColor.TERRACOTTA_PURPLE, 0);
    public static final DeferredBlock<LumoraLeuchtblock> SPORENTURM_KAPPE = baustein("sporenturm_kappe",
            () -> new LumoraLeuchtblock(0xB060FF, true, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA)
                    .strength(0.2f).sound(SoundType.WOOD).lightLevel(s -> 9)));

    // ------------------------------------------------------------------ Wasserfälle (M12-05)

    public static final DeferredBlock<Fallwasser> FALLWASSER = ModBlocks.BLOCKS.register("fallwasser",
            () -> new Fallwasser(BlockBehaviour.Properties.of().mapColor(MapColor.WATER).strength(100f).noCollission().noOcclusion()
                    .noLootTable().sound(SoundType.EMPTY).pushReaction(PushReaction.BLOCK).lightLevel(s -> 2)
                    .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    public static final DeferredBlock<Gischt> GISCHT = ModBlocks.BLOCKS.register("gischt",
            () -> new Gischt(BlockBehaviour.Properties.of().strength(100f).noCollission().noOcclusion().noLootTable()
                    .sound(SoundType.EMPTY).replaceable().pushReaction(PushReaction.DESTROY)));

    /** Glühwürmchenschwarm an den Wunderorten (Hexenring, P26). */
    public static final DeferredBlock<dev.riftverse.lumora.Schwarm> SCHWARM = ModBlocks.BLOCKS.register("gluehwuermchen",
            () -> new dev.riftverse.lumora.Schwarm(BlockBehaviour.Properties.of().strength(100f).noCollission().noOcclusion()
                    .noLootTable().sound(SoundType.EMPTY).replaceable().pushReaction(PushReaction.DESTROY)));

    // ------------------------------------------------------------------ Items

    /** Beere der Perlenranke (P29): essbar, leuchtet ein wenig wie Leuchtbeeren. */
    public static final DeferredItem<Item> PERLENBEERE = ModItems.ITEMS.register("perlenbeere",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3f).build())));

    // Tierbeute und Spawn-Eier (Meilenstein 12b)
    public static final DeferredItem<Item> LUMBOK_HAUT = ModItems.ITEMS.register("lumbok_haut", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> LUMBOK_FLEISCH = ModItems.ITEMS.register("lumbok_fleisch",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3f).build())));
    public static final DeferredItem<Item> LUMBOK_BRATEN = ModItems.ITEMS.register("lumbok_braten",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8f).build())));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LUMBOK_SPAWN_EGG = ModItems.ITEMS.register(
            "lumbok_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.LUMBOK, 0x3B2752, 0x38F0D8, new Item.Properties()));
    /** Kralle des Nachtpirschers; daraus wird in Teil 2 ein Dolch. */
    public static final DeferredItem<Item> LEUCHTKLAUE = ModItems.ITEMS.register("leuchtklaue", () -> new Item(new Item.Properties()));
    /** Stachel des Stachelrollers; er wirft auch von selbst ab und zu einen ab. */
    public static final DeferredItem<Item> STACHEL = ModItems.ITEMS.register("leuchtstachel", () -> new Item(new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLEITROCHEN_SPAWN_EGG = ei("gleitrochen", ModEntities.GLEITROCHEN, 0x2C6A94, 0xE88AB8);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> NACHTPIRSCHER_SPAWN_EGG = ei("nachtpirscher", ModEntities.NACHTPIRSCHER, 0x3F2468, 0xFF5AD0);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SCHLEIERQUALLE_SPAWN_EGG = ei("schleierqualle", ModEntities.SCHLEIERQUALLE, 0xC890F0, 0xFF9AD8);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> SUMPFLAUERER_SPAWN_EGG = ei("sumpflauerer", ModEntities.SUMPFLAUERER, 0x1F5A52, 0xFFC24A);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KLIPPENSCHWINGE_SPAWN_EGG = ei("klippenschwinge", ModEntities.KLIPPENSCHWINGE, 0x2C3A4E, 0xF0803A);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> STACHELROLLER_SPAWN_EGG = ei("stachelroller", ModEntities.STACHELROLLER, 0x3F8A5A, 0x38F0D8);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLIMMHUEPFER_SPAWN_EGG = ei("glimmhuepfer", ModEntities.GLIMMHUEPFER, 0x9AC84A, 0xFFC24A);

    private ModLumora() {
    }

    /** Lädt die Klasse, damit sich alles rechtzeitig einträgt. */
    public static void init() {
    }

    // ------------------------------------------------------------------ Helfer

    private static DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ei(
            String tier, Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> typ, int grund, int flecken) {
        return ModItems.ITEMS.register(tier + "_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(typ, grund, flecken, new Item.Properties()));
    }

    private static BlockBehaviour.Properties pflanzenProps(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).noCollission().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    /** Pflanze mit eigenem Item (die Seerose legt man aufs Wasser). */
    @SuppressWarnings("unchecked")
    private static <B extends Block> DeferredBlock<B> mitItem(String name, Supplier<B> s) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, s);
        PFLANZEN.put(name, b);
        if (name.equals("spiegelseerose")) {
            ModItems.ITEMS.register(name, () -> new PlaceOnWaterBlockItem(b.get(), new Item.Properties()));
        } else {
            ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        }
        return b;
    }

    private static DeferredBlock<LumoraPflanze> pflanze(String name, LumoraArt art) {
        Supplier<LumoraPflanze> s = () -> new LumoraPflanze(art, pflanzenProps(MapColor.PLANT)
                .lightLevel(st -> LeuchtLogik.licht(st, art.nacht, art.tag)));
        DeferredBlock<LumoraPflanze> b = ModBlocks.BLOCKS.register(name, s);
        PFLANZEN.put(name, b);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    private static DeferredBlock<LumoraHochpflanze> hochpflanze(String name, LumoraArt art) {
        Supplier<LumoraHochpflanze> s = () -> new LumoraHochpflanze(art, pflanzenProps(MapColor.PLANT)
                .lightLevel(st -> LeuchtLogik.licht(st, art.nacht, art.tag)));
        DeferredBlock<LumoraHochpflanze> b = ModBlocks.BLOCKS.register(name, s);
        PFLANZEN.put(name, b);
        ModItems.ITEMS.register(name, () -> new DoubleHighBlockItem(b.get(), new Item.Properties()));
        return b;
    }

    private static DeferredBlock<LumoraHaengend> haengend(String name, LumoraArt art, boolean spitze) {
        Supplier<LumoraHaengend> s = () -> new LumoraHaengend(art, spitze, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                .noCollission().instabreak().sound(art == LumoraArt.LICHTLIANE ? SoundType.CAVE_VINES : SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY).lightLevel(st -> LeuchtLogik.licht(st, art.nacht, art.tag)));
        DeferredBlock<LumoraHaengend> b = ModBlocks.BLOCKS.register(name, s);
        // Die Spitzen haben kein eigenes Item; die Ranke selbst schon
        if (!name.endsWith("_spitze")) {
            PFLANZEN.put(name, b);
            ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        }
        return b;
    }

    private static DeferredBlock<LumoraAufsitzer> aufsitzer(String name, LumoraArt art) {
        Supplier<LumoraAufsitzer> s = () -> new LumoraAufsitzer(art, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                .noCollission().instabreak().sound(art == LumoraArt.TEPPICHFLECHTE ? SoundType.GLOW_LICHEN : SoundType.VINE)
                .pushReaction(PushReaction.DESTROY).lightLevel(st -> LeuchtLogik.licht(st, art.nacht, art.tag)));
        DeferredBlock<LumoraAufsitzer> b = ModBlocks.BLOCKS.register(name, s);
        PFLANZEN.put(name, b);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    /** Baustein mit Item (Pilzhüte, Lamellen, Kappen). */
    private static <B extends Block> DeferredBlock<B> baustein(String name, Supplier<B> s) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, s);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    private static DeferredBlock<RotatedPillarBlock> holz(String name, MapColor color, int licht) {
        DeferredBlock<RotatedPillarBlock> b = ModBlocks.BLOCKS.register(name, () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
                .mapColor(color).strength(2.0f).sound(SoundType.WOOD).ignitedByLava().lightLevel(s -> licht)));
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }

    private static DeferredBlock<LeavesBlock> laub(String name, MapColor color, int licht) {
        DeferredBlock<LeavesBlock> b = ModBlocks.BLOCKS.register(name, () -> new LeavesBlock(BlockBehaviour.Properties.of()
                .mapColor(color).strength(0.2f).randomTicks().sound(SoundType.AZALEA_LEAVES).noOcclusion().lightLevel(s -> licht)
                .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)
                .ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((s, l, p) -> false)));
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
