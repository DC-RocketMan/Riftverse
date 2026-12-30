package dev.riftverse.universe.dichte;

import dev.riftverse.registry.ModBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Kristallfarbe einer Region der Kristallwelt (Meilenstein 11c, M11c-05): Säulen, Geoden und Bodenkristalle nehmen die
 * Farbe ihrer Region an. Große Mengen bestehen nur aus Vanilla-Blöcken, damit niemand die Welt nach Fluxkristall
 * abbauen kann; Fluxkristall gibt es weiter nur als Cluster und als leuchtende Spitze.
 */
public enum Kristallfarbe {
    VIOLETT(Blocks.AMETHYST_BLOCK, Blocks.PURPLE_STAINED_GLASS, Blocks.CALCITE, true),
    TUERKIS(Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PRISMARINE, Blocks.CALCITE, false),
    WEISS(Blocks.QUARTZ_BLOCK, Blocks.WHITE_STAINED_GLASS, Blocks.SMOOTH_BASALT, false),
    ROSA(Blocks.PINK_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS, Blocks.CALCITE, true),
    GRUEN(Blocks.LIME_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS, Blocks.CALCITE, false);

    /** Hauptblock der Säulen und der Geodenwand innen. */
    public final Block koerper;
    /** Zweiter Block für Streifen und Spitzen. */
    public final Block akzent;
    /** Fuß der Säulen und mittlere Geodenschicht. */
    public final Block fuss;
    /** Amethyst-Cluster (true) oder Fluxkristall-Cluster (false) als kleine Kristalle. */
    private final boolean amethyst;

    Kristallfarbe(Block koerper, Block akzent, Block fuss, boolean amethyst) {
        this.koerper = koerper;
        this.akzent = akzent;
        this.fuss = fuss;
        this.amethyst = amethyst;
    }

    /** Der kleine Kristall (mit Ausrichtung FACING) für Boden und Geodeninneres. */
    public Block cluster() {
        return amethyst ? Blocks.AMETHYST_CLUSTER : ModBlocks.FLUXKRISTALL_CLUSTER.get();
    }
}
