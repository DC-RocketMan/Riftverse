package dev.riftverse.client.fern;

import dev.riftverse.registry.ModKlippen;
import dev.riftverse.registry.ModLand;
import dev.riftverse.universe.weite.KlippenPlan;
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
    private final Landschaft l;
    private final int[] gras = new int[Landschaft.Ort.values().length], wasser = new int[gras.length];
    private final Map<Block, Integer> fels;

    FernFarbe(Landschaft l, Registry<Biome> biome) {
        this.l = l;
        for (Landschaft.Ort o : Landschaft.Ort.values()) {
            Biome b = biome.get(ResourceKey.create(Registries.BIOME, dev.riftverse.Riftverse.id(o.biom)));
            gras[o.ordinal()] = b == null ? 0x9AA050 : b.getSpecialEffects().getGrassColorOverride().orElse(0x9AA050);
            wasser[o.ordinal()] = b == null ? 0x3F76E4 : b.getWaterColor();
        }
        fels = Map.ofEntries(Map.entry(ModLand.CANYONFELS.get(), 0xAE7042), Map.entry(ModLand.CANYONFELS_HELL.get(), 0xBE8A58), Map.entry(ModLand.CANYONFELS_DUNKEL.get(), 0x946038),
                Map.entry(ModLand.ROTFELS.get(), 0xAC6246), Map.entry(ModLand.FLECHTENFELS.get(), 0x5E605A), Map.entry(Blocks.STONE, 0x7D7D7D), Map.entry(Blocks.ANDESITE, 0x888888),
                Map.entry(Blocks.TUFF, 0x6C6D66), Map.entry(Blocks.COBBLED_DEEPSLATE, 0x4D4D50), Map.entry(Blocks.RED_TERRACOTTA, 0x8F3D2E), Map.entry(Blocks.ORANGE_TERRACOTTA, 0xA25426),
                Map.entry(ModKlippen.KLIPPENFELS.get(), 0x5A5C5A), Map.entry(ModKlippen.KLIPPENFELS_HELL.get(), 0x858174), Map.entry(ModKlippen.KLIPPENFELS_DUNKEL.get(), 0x3A3C3E), Map.entry(ModKlippen.KLIPPENFELS_MOOS.get(), 0x5A6C36));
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
                    case HOCHKLIPPE, WEIDELAND, HECKENLAND, BACHTAL, NEBELBERGE, LEUCHTTURMKAP, MOENCHSINSEL, FELSNADELN -> 0.64;
                    default -> 0.68;
                };
                int c = mischen(gras, x, z, dicht * l.relief(x, z));
                if (l.insel) yield insel(c, b, x, z, steil);
                // an steilen Hängen schaut zwischen den Halmen Erde und Stein durch
                yield steil > 0.55 ? mix(c, 0x6E6450, Math.min(0.5, (steil - 0.55) * 0.9)) : c;
            }
            case SAND -> l.insel ? 0xD8CDA0 : mischen(gras, x, z, SAND * l.relief(x, z));
            case WASSER -> l.insel ? see(b, x, z) : mix(wasser[b.ort().ordinal()], 0x2C4A58, 0.45);
            case MOOR -> 0x3E3226;
            case KIES -> 0x8B8683;
            case GEROELL -> 0x40000000 | 0x7E7C7A;
            case ERDE -> 0x775539;
            case SCHNEE -> 0xF2F8FA;
            case FELS -> 0xFF000000 | mix(fels.getOrDefault(b.fels((int) b.hoehe()), 0x7D7D7D), fels.getOrDefault(b.fels((int) b.hoehe() - 9), 0x7D7D7D), 0.5);
        };
    }

    /** Felder in verschiedenem Grün und Gold, dunkle Hecken und helle Mauern dazwischen, Heide in den Bergen. */
    private int insel(int c, WeiteBoden b, int x, int z, double steil) {
        KlippenPlan plan = b.klippen();
        if (plan != null && plan.bewirtschaftet(b.ort()) && steil < 0.9) {
            KlippenPlan.Kante f = plan.feld(x, z);
            int art = (int) (f.zelle() >>> 20 & 15);
            boolean hecke = b.ort() == Landschaft.Ort.HECKENLAND;
            c = mix(c, hecke && art < 2 ? 0xB49A4A : hecke && art < 5 ? 0x9CA84C : (f.zelle() >>> 30 & 1) == 0 ? 0x4E7A2C : 0x86A840, hecke ? 0.55 : 0.16);
            if (hecke && l.flecken(x, z, 110) > 0.42) c = mix(c, 0x2E4A1E, 0.75);
            if (f.abstand() < 5) c = mix(c, hecke ? 0x2C4A20 : 0x6E6E64, (1 - f.abstand() / 5) * (hecke ? 0.8 : 0.45));
            KlippenPlan.Kante g = plan.gasse(x, z);
            if (g.abstand() < 4) c = mix(c, 0x8A8474, 0.5);
        } else if (l.flecken(x + 500, z, 23) < -0.35 && b.ort() == Landschaft.Ort.NEBELBERGE) c = mix(c, 0x7A5068, 0.35);
        return steil > 0.9 ? mix(c, 0x5C5E58, Math.min(0.6, (steil - 0.9) * 0.9)) : c;
    }

    /** Flaches Wasser ist heller, und am Fuß der Felsen steht weiße Gischt. */
    private int see(WeiteBoden b, int x, int z) {
        double tief = l.spiegel - b.hoehe();
        int c = mix(wasser[b.ort().ordinal()], 0x24505A, 0.35);
        c = mix(c, 0x5E9C98, Math.max(0, 0.5 - tief / 16));
        return tief < 4 && l.flecken(x, z, 9) > -0.1 ? mix(c, 0xE8F0EE, 0.55) : c;
    }

    int meer() {
        return mix(wasser[Landschaft.Ort.KLIPPENMEER.ordinal()], 0x24505A, 0.35);
    }

    private static int mix(int a, int b, double t) {
        return farbe((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t, (a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t, (a & 255) * (1 - t) + (b & 255) * t);
    }
}
