package dev.riftverse.registry;

import dev.riftverse.minen.Brecher;
import dev.riftverse.minen.Bunkertuer;
import dev.riftverse.minen.Flutlicht;
import dev.riftverse.minen.Foerderband;
import dev.riftverse.minen.Gitterrost;
import dev.riftverse.minen.Grubengenerator;
import dev.riftverse.minen.Grubengleis;
import dev.riftverse.minen.Schaufelrad;
import dev.riftverse.minen.StromLicht;
import dev.riftverse.minen.Wandbild;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.util.valueproviders.UniformInt;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.function.Supplier;

/**
 * Blöcke und Items der Verlassenen Minen (Meilenstein 13a): Rost und Maschinenlack, Lampen und Maschinen, die auf den
 * Strom ihrer Grube hören (M13-16), Grubengleis, Tiefenerz. {@link #init()} lädt die Klasse rechtzeitig.
 */
public final class ModMinen {

    // ------------------------------------------------------------------ Bausteine

    public static final DeferredBlock<Block> ROSTBLECH = baustein("rostblech", () -> new Block(metall(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<StairBlock> ROSTBLECH_TREPPE = baustein("rostblech_treppe", () -> new StairBlock(ROSTBLECH.get().defaultBlockState(), metall(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<SlabBlock> ROSTBLECH_STUFE = baustein("rostblech_stufe", () -> new SlabBlock(metall(MapColor.COLOR_ORANGE)));
    /** Vergilbter Maschinenlack: die Farbe der großen Bagger. */
    public static final DeferredBlock<Block> MASCHINENBLECH = baustein("maschinenblech", () -> new Block(metall(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<StairBlock> MASCHINENBLECH_TREPPE = baustein("maschinenblech_treppe", () -> new StairBlock(MASCHINENBLECH.get().defaultBlockState(), metall(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<SlabBlock> MASCHINENBLECH_STUFE = baustein("maschinenblech_stufe", () -> new SlabBlock(metall(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<Block> STAHLBLECH = baustein("stahlblech", () -> new Block(metall(MapColor.STONE)));
    public static final DeferredBlock<StairBlock> STAHLBLECH_TREPPE = baustein("stahlblech_treppe", () -> new StairBlock(STAHLBLECH.get().defaultBlockState(), metall(MapColor.STONE)));
    public static final DeferredBlock<SlabBlock> STAHLBLECH_STUFE = baustein("stahlblech_stufe", () -> new SlabBlock(metall(MapColor.STONE)));
    public static final DeferredBlock<RotatedPillarBlock> STAHLTRAEGER = baustein("stahltraeger", () -> new RotatedPillarBlock(metall(MapColor.STONE)));
    public static final DeferredBlock<Block> WARNSTREIFEN = baustein("warnstreifen", () -> new Block(metall(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<Gitterrost> GITTERROST = baustein("gitterrost", () -> new Gitterrost(metall(MapColor.STONE).noOcclusion().forceSolidOn()));
    public static final DeferredBlock<IronBarsBlock> ROSTGITTER = baustein("rostgitter", () -> new IronBarsBlock(metall(MapColor.NONE).noOcclusion()));
    /** Hier sind Stahlseile und Stromleitungen festgemacht. */
    public static final DeferredBlock<dev.riftverse.minen.Seilrolle> SEILROLLE = fest("seilrolle", () -> new dev.riftverse.minen.Seilrolle(metall(MapColor.STONE).noOcclusion()));
    public static final DeferredBlock<Block> ROSTSCHOTTER = baustein("rostschotter",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.6f).sound(SoundType.GRAVEL)));

    // ------------------------------------------------------------------ Tiefenerz (M13-28)

    public static final DeferredBlock<DropExperienceBlock> TIEFENERZ = baustein("tiefenerz",
            () -> new DropExperienceBlock(UniformInt.of(0, 2), BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops().strength(3.5f, 3.0f).sound(SoundType.DEEPSLATE)));
    public static final DeferredItem<Item> ROHES_TIEFENERZ = ModItems.ITEMS.register("rohes_tiefenerz", () -> new Item(new Item.Properties()));

    /** Bleicher Pilz aus dem Schlund, das einzige Licht dort unten. */
    public static final DeferredBlock<dev.riftverse.minen.Blindschirm> BLINDSCHIRM = baustein("blindschirm",
            () -> new dev.riftverse.minen.Blindschirm(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().instabreak()
                    .sound(SoundType.FUNGUS).lightLevel(s -> 7).pushReaction(PushReaction.DESTROY).offsetType(BlockBehaviour.OffsetType.XZ)));

    // ------------------------------------------------------------------ hört auf den Strom der Grube (M13-16)

    /** Lampe in einem Drahtkorb, an Decke, Wand oder Boden. Brennt mit Strom immer. */
    public static final DeferredBlock<StromLicht> GRUBENLAMPE = baustein("grubenlampe", () -> new StromLicht(StromLicht.Art.LAMPE, licht(15)));
    /** Großer Scheinwerfer: brennt mit Strom, sobald es dunkel wird. */
    public static final DeferredBlock<Flutlicht> FLUTLICHT = baustein("flutlicht", () -> new Flutlicht(licht(15)));
    public static final DeferredBlock<StromLicht> WARNLEUCHTE = baustein("warnleuchte", () -> new StromLicht(StromLicht.Art.WARNLEUCHTE, licht(9)));
    public static final DeferredBlock<Foerderband> FOERDERBAND = baustein("foerderband", () -> new Foerderband(metall(MapColor.COLOR_BLACK)));
    public static final DeferredBlock<Grubengleis> GRUBENGLEIS = baustein("grubengleis",
            () -> new Grubengleis(BlockBehaviour.Properties.of().noCollission().strength(0.7f).sound(SoundType.METAL)));
    public static final DeferredBlock<Brecher> BRECHER = baustein("brecher", () -> new Brecher(metall(MapColor.COLOR_YELLOW)));
    public static final DeferredBlock<Bunkertuer> BUNKERTUER = ModBlocks.BLOCKS.register("bunkertuer", () -> new Bunkertuer(metall(MapColor.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<Item> BUNKERTUER_ITEM = ModItems.ITEMS.register("bunkertuer", () -> new DoubleHighBlockItem(BUNKERTUER.get(), new Item.Properties()));
    /** Der Generator einer Grube: repariert schaltet er alles für alle Spieler wieder ein. Lässt sich nicht abbauen. */
    public static final DeferredBlock<Grubengenerator> GRUBENGENERATOR = fest("grubengenerator", () -> new Grubengenerator(unzerstoerbar()
            .lightLevel(s -> s.getValue(Grubengenerator.STUFE) == Grubengenerator.FERTIG ? 12 : 0)));
    /** Nabe des Schaufelrads am großen Bagger; das Rad selbst zeichnet {@code SchaufelradRenderer}. */
    public static final DeferredBlock<Schaufelrad> SCHAUFELRAD = fest("schaufelrad", () -> new Schaufelrad(unzerstoerbar().noOcclusion()));

    // ------------------------------------------------------------------ Story-Spuren (M13-14, M13-17)

    public static final DeferredBlock<Wandbild> KRATZSPUREN = baustein("kratzspuren", () -> new Wandbild(Wandbild.Art.KRATZER, wand(SoundType.STONE)));
    public static final DeferredBlock<Wandbild> STEMPELUHR = baustein("stempeluhr", () -> new Wandbild(Wandbild.Art.UHR, wand(SoundType.METAL)));
    public static final DeferredBlock<Wandbild> DIENSTPLAN = baustein("dienstplan", () -> new Wandbild(Wandbild.Art.DIENSTPLAN, wand(SoundType.WOOL)));
    public static final DeferredBlock<Wandbild> ZETTEL = baustein("zettel", () -> new Wandbild(Wandbild.Art.ZETTEL, wand(SoundType.WOOL)));
    public static final DeferredBlock<Wandbild> WARNPLAKAT = baustein("warnplakat", () -> new Wandbild(Wandbild.Art.WARNPLAKAT, wand(SoundType.WOOL)));

    /** Ersatzteil für den Generator; liegt in den Brecherwerken oder wird aus Leder gebaut. */
    public static final DeferredItem<Item> KEILRIEMEN = ModItems.ITEMS.register("keilriemen", () -> new Item(new Item.Properties().stacksTo(16)));

    // ------------------------------------------------------------------ Meilenstein 13b: Leben und Ausrüstung

    /** Helm mit Lampe (M13-29): macht hell, wohin man schaut. */
    public static final DeferredItem<net.minecraft.world.item.ArmorItem> GRUBENHELM = ModItems.ITEMS.register("grubenhelm",
            () -> new net.minecraft.world.item.ArmorItem(ModArmorMaterials.GRUBENHELM, net.minecraft.world.item.ArmorItem.Type.HELMET,
                    new Item.Properties().durability(net.minecraft.world.item.ArmorItem.Type.HELMET.getDurability(15))) {
                @Override
                public void appendHoverText(net.minecraft.world.item.ItemStack s, TooltipContext c, java.util.List<net.minecraft.network.chat.Component> t,
                                            net.minecraft.world.item.TooltipFlag f) {
                    t.add(net.minecraft.network.chat.Component.translatable("item.riftverse.grubenhelm.info").withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
    /** Unsichtbares Licht des Grubenhelms, löscht sich selbst. */
    public static final DeferredBlock<dev.riftverse.minen.ding.Helmlicht> HELMLICHT = fest("helmlicht",
            () -> new dev.riftverse.minen.ding.Helmlicht(BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().noLootTable().air()
                    .strength(-1f, 3_600_000f).lightLevel(s -> 14).pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<dev.riftverse.minen.ding.Filzsohlen> FILZSOHLEN = ModItems.ITEMS.register("filzsohlen",
            () -> new dev.riftverse.minen.ding.Filzsohlen(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<dev.riftverse.minen.ding.Klopfstein> KLOPFSTEIN = ModItems.ITEMS.register("klopfstein",
            () -> new dev.riftverse.minen.ding.Klopfstein(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GRAEBER_SPAWN_EGG = ei("graeber", ModEntities.GRAEBER, 0xDDD3C8, 0x4A0F18);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> KLOPFER_SPAWN_EGG = ei("klopfer", ModEntities.KLOPFER, 0x8F8794, 0xB0606A);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ROSTKAEFER_SPAWN_EGG = ei("rostkaefer", ModEntities.ROSTKAEFER, 0xA8522A, 0xD8A828);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LAMPENMOTTE_SPAWN_EGG = ei("lampenmotte", ModEntities.LAMPENMOTTE, 0x8A7C6C, 0xFFCF6A);

    // ------------------------------------------------------------------ Meilenstein 13c: der Steiger

    /** Der glatte schwarze Stein der Kugelhöhle. */
    public static final DeferredBlock<Block> HOHLSTEIN = baustein("hohlstein", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
            .requiresCorrectToolForDrops().strength(9f, 1200f).sound(SoundType.POLISHED_DEEPSLATE)));
    public static final DeferredBlock<DropExperienceBlock> KERNSTEIN_ADER = baustein("kernstein_ader",
            () -> new DropExperienceBlock(UniformInt.of(4, 9), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .requiresCorrectToolForDrops().strength(8f, 1200f).sound(SoundType.AMETHYST).lightLevel(s -> 9)));
    /** Was am Ende des Gestänges steckt. */
    public static final DeferredBlock<Block> KERNHERZ = fest("kernherz", () -> new Block(unzerstoerbar().mapColor(MapColor.COLOR_RED).sound(SoundType.SCULK).lightLevel(s -> 14)));
    /** Tresor des Steigers (P-04): zwölf Marken öffnen ihn. */
    public static final DeferredBlock<dev.riftverse.minen.Tresor> TRESOR = fest("tresor", () -> new dev.riftverse.minen.Tresor(unzerstoerbar()));
    public static final DeferredItem<Item> KERNSTEIN = ModItems.ITEMS.register("kernstein", () -> new Item(new Item.Properties().rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<dev.riftverse.minen.ding.Marke> MARKE = ModItems.ITEMS.register("marke",
            () -> new dev.riftverse.minen.ding.Marke(new Item.Properties().stacksTo(1).fireResistant().rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<dev.riftverse.minen.ding.Steigerhacke> STEIGERHACKE = ModItems.ITEMS.register("steigerhacke", dev.riftverse.minen.ding.Steigerhacke::neu);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> STEIGER_SPAWN_EGG = ei("steiger", ModEntities.STEIGER, 0x1B1819, 0xECE9E2);

    private static DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> ei(String name, Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> typ, int a, int b) {
        return ModItems.ITEMS.register(name + "_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(typ, a, b, new Item.Properties()));
    }

    private ModMinen() {
    }

    /** Lädt die Klasse, damit sich alles rechtzeitig einträgt. */
    public static void init() {
    }

    // ------------------------------------------------------------------ Helfer

    private static BlockBehaviour.Properties metall(MapColor farbe) {
        return BlockBehaviour.Properties.of().mapColor(farbe).strength(2.5f, 6f).sound(SoundType.COPPER);
    }

    private static BlockBehaviour.Properties unzerstoerbar() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1f, 3_600_000f).sound(SoundType.NETHERITE_BLOCK).noLootTable()
                .pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties licht(int staerke) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1f).sound(SoundType.LANTERN).noOcclusion()
                .lightLevel(s -> s.getValue(StromLicht.AN) ? staerke : 0);
    }

    private static BlockBehaviour.Properties wand(SoundType klang) {
        return BlockBehaviour.Properties.of().noCollission().instabreak().sound(klang).pushReaction(PushReaction.DESTROY);
    }

    private static <B extends Block> DeferredBlock<B> fest(String name, Supplier<B> s) {
        return ModBlocks.BLOCKS.register(name, s);
    }

    private static <B extends Block> DeferredBlock<B> baustein(String name, Supplier<B> s) {
        DeferredBlock<B> b = ModBlocks.BLOCKS.register(name, s);
        ModItems.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties()));
        return b;
    }
}
