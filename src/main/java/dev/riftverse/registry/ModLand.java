package dev.riftverse.registry;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import dev.riftverse.land.Duenensand;
import dev.riftverse.land.Landpflanze;
import dev.riftverse.land.Sandwehe;
import dev.riftverse.land.Schicht;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

/** Blöcke der großen Landschaften: Sand, der mit dem Biom die Farbe wechselt, Canyonfels, Palmen und Sträucher. */
public final class ModLand {
    public static final DeferredBlock<Duenensand> DUENENSAND = baustein("duenensand", () -> new Duenensand(sand()));
    public static final DeferredBlock<Sandwehe> SANDWEHE = baustein("sandwehe", () -> new Sandwehe(sand().strength(0.2f).noOcclusion()
            .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));

    /** Oberste Grasschicht, in der Farbe des Bioms. */
    public static final DeferredBlock<Schicht> GRASNARBE = baustein("grasnarbe", () -> new Schicht(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS)
            .strength(0.3f).sound(SoundType.GRASS).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));

    /** Kahle Stellen in der Jurtenebene, so dünn wie die Grasnarbe daneben. */
    public static final DeferredBlock<Schicht> ERDSCHICHT = baustein("erdschicht", () -> new Schicht(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT)
            .strength(0.3f).sound(SoundType.GRAVEL).noOcclusion().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)) {
        @Override
        protected BlockState voll(BlockPos p) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }
    });

    public static final DeferredBlock<Block> CANYONFELS = baustein("canyonfels", () -> new Block(fels(MapColor.TERRACOTTA_ORANGE)));
    public static final DeferredBlock<Block> CANYONFELS_HELL = baustein("canyonfels_hell", () -> new Block(fels(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<Block> CANYONFELS_DUNKEL = baustein("canyonfels_dunkel", () -> new Block(fels(MapColor.TERRACOTTA_BROWN)));
    public static final DeferredBlock<Block> ROTFELS = baustein("rotfels", () -> new Block(fels(MapColor.TERRACOTTA_RED)));
    public static final DeferredBlock<Block> FLECHTENFELS = baustein("flechtenfels", () -> new Block(fels(MapColor.STONE)));

    public static final DeferredBlock<RotatedPillarBlock> DATTELSTAMM = baustein("dattelstamm", () -> new RotatedPillarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(1.6f).sound(SoundType.WOOD).ignitedByLava()));
    public static final DeferredBlock<LeavesBlock> DATTELLAUB = baustein("dattellaub", () -> new LeavesBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PLANT).strength(0.2f).sound(SoundType.GRASS).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)
            .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));

    public static final DeferredBlock<Landpflanze> AGAVE = baustein("agave", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> SILBERSTRAUCH = baustein("silberstrauch", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> SALBEI = baustein("salbei", () -> new Landpflanze(pflanze()));
    public static final DeferredBlock<Landpflanze> HORSTGRAS = baustein("horstgras", () -> new Landpflanze(pflanze()));

    /** Kurzes Gras, das auch auf dünnen Schichten richtig steht. */
    public static final DeferredBlock<Landpflanze> KURZGRAS = baustein("kurzgras", () -> new Landpflanze(pflanze()));

    private ModLand() {
    }

    /** Lädt die Klasse, damit sich alles rechtzeitig einträgt. */
    public static void init() {
    }

    private static BlockBehaviour.Properties sand() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5f).sound(SoundType.SAND);
    }

    private static BlockBehaviour.Properties fels(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).requiresCorrectToolForDrops().strength(1.2f, 5f).sound(SoundType.STONE);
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
