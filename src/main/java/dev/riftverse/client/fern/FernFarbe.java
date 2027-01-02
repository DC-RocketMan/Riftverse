package dev.riftverse.client.fern;

import dev.riftverse.registry.ModLand;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Landschaft;
import dev.riftverse.universe.weite.WeiteBoden;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.Map;

/** Mittlere Farbe der Oberfläche, wie sie aus der Ferne aussieht. Fragt dieselben Regeln wie der Weltgenerator. */
final class FernFarbe {
    /** Mittlere Helligkeit der Texturen, die das Spiel mit der Biomfarbe malt: Gras samt Halmen, Sand mit Rippeln. */
    private static final double SAND = 0.84;
    private final GenomGelaende g;
    private final Landschaft l;
    private final int[] gras = new int[Landschaft.Ort.values().length], wasser = new int[gras.length];
    private final Map<Block, Integer> fels;

    FernFarbe(GenomGelaende g, Registry<Biome> biome) {
        this.g = g;
        this.l = g.landschaft();
        for (Landschaft.Ort o : Landschaft.Ort.values()) {
            Biome b = biome.get(ResourceKey.create(Registries.BIOME, dev.riftverse.Riftverse.id(o.biom)));
            gras[o.ordinal()] = b == null ? 0x9AA050 : b.getSpecialEffects().getGrassColorOverride().orElse(0x9AA050);
            wasser[o.ordinal()] = b == null ? 0x3F76E4 : b.getWaterColor();
        }
        fels = Map.ofEntries(Map.entry(ModLand.CANYONFELS.get(), 0xAE7042), Map.entry(ModLand.CANYONFELS_HELL.get(), 0xBE8A58), Map.entry(ModLand.CANYONFELS_DUNKEL.get(), 0x946038),
                Map.entry(ModLand.ROTFELS.get(), 0xAC6246), Map.entry(ModLand.FLECHTENFELS.get(), 0x5E605A), Map.entry(Blocks.STONE, 0x7D7D7D), Map.entry(Blocks.ANDESITE, 0x888888),
                Map.entry(Blocks.TUFF, 0x6C6D66), Map.entry(Blocks.COBBLED_DEEPSLATE, 0x4D4D50), Map.entry(Blocks.RED_TERRACOTTA, 0x8F3D2E), Map.entry(Blocks.ORANGE_TERRACOTTA, 0xA25426));
    }

    private int mischen(int[] feld, int x, int z, double k) {
        int r = 0, gr = 0, b = 0;
        for (int i = 0; i < 4; i++) {
            int c = feld[l.ort(x + (i & 1) * 14 - 7, z + (i >> 1) * 14 - 7).ordinal()];
            r += c >> 16 & 255;
            gr += c >> 8 & 255;
            b += c & 255;
        }
        return farbe(r / 4.0 * k, gr / 4.0 * k, b / 4.0 * k);
    }

    private static int farbe(double r, double g, double b) {
        return (int) Math.min(255, r) << 16 | (int) Math.min(255, g) << 8 | (int) Math.min(255, b);
    }

    /** Farbe im Format 0xAARRGGBB; Alpha ist der Anteil Fels, der Gesteinslagen zeigt. */
    int bei(WeiteBoden b, int x, int z, double steil) {
        return switch (b.boden()) {
            case GRAS -> {
                // Windgras ist heller als der Boden darunter; je dichter es steht, desto heller die Ferne
                double dicht = switch (b.ort()) {
                    case GOLDSTEPPE, GRASMEER -> 0.82;
                    case GOLDHUEGEL -> 0.79;
                    case FELSGRAS -> 0.74;
                    case JURTENEBENE -> 0.72;
                    default -> 0.68;
                };
                int c = mischen(gras, x, z, dicht * l.relief(x, z));
                // an steilen Hängen schaut zwischen den Halmen Erde und Stein durch
                yield steil > 0.55 ? mix(c, 0x6E6450, Math.min(0.5, (steil - 0.55) * 0.9)) : c;
            }
            case SAND -> mischen(gras, x, z, SAND * l.relief(x, z));
            case WASSER -> mix(wasser[b.ort().ordinal()], 0x2C4A58, 0.45);
            case KIES -> 0x8B8683;
            case GEROELL -> 0x40000000 | 0x7E7C7A;
            case ERDE -> 0x6A4F35;
            case SCHNEE -> 0xF2F8FA;
            case FELS -> 0xFF000000 | mix(fels.getOrDefault(b.fels((int) b.hoehe()), 0x7D7D7D), fels.getOrDefault(b.fels((int) b.hoehe() - 9), 0x7D7D7D), 0.5);
        };
    }

    private static int mix(int a, int b, double t) {
        return farbe((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t, (a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t, (a & 255) * (1 - t) + (b & 255) * t);
    }
}
