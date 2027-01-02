package dev.riftverse.universe.weite;

import dev.riftverse.land.Duenensand;
import dev.riftverse.land.Sandwehe;
import dev.riftverse.land.Schicht;
import dev.riftverse.registry.ModKlippen;
import dev.riftverse.registry.ModLand;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.universe.dichte.Gelaende;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Landschaft.Boden;
import dev.riftverse.universe.weite.Landschaft.Ort;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Die Blöcke einer Spalte in Steppe und Wüste. Sand und Schnee enden in dünnen Schichten statt in ganzen Blöcken, dadurch
 * laufen Dünen und Schneefelder fast glatt.
 */
public final class WeiteBoden implements Gelaende.Bloecke {
    private final GenomGelaende g;
    private final Landschaft l;
    private final int x, z;
    private final double h, versatz, fleck;
    private final Ort ort;
    private final Boden boden;
    /** Nur in der Wüste: Hier steht eine Felsinsel im Sand. */
    private final boolean insel, loch;

    public WeiteBoden(GenomGelaende g, int x, int z) {
        this(g, g.landschaft(), x, z);
    }

    /** @param l die genaue Karte, oder für die Ferne {@link Landschaft#fern()}: dann ohne Lagerplätze und kleine Felsinseln */
    public WeiteBoden(GenomGelaende g, Landschaft l, int x, int z) {
        boolean nah = l == g.landschaft();
        this.g = g;
        this.l = l;
        this.x = x;
        this.z = z;
        this.ort = l.ort(x, z);
        double sand = !nah ? l.hoehe(x, z) : l.steppe || l.insel ? g.bodenHoehe(x, z) : g.plan().sand(x, z), fels = l.steppe || l.insel || !nah ? Double.NaN : g.felsOben(x, z);
        this.insel = fels > sand - 1;
        this.h = insel ? Math.max(fels, sand) : sand;
        double steil = l.steil(x, z);
        this.boden = insel ? Boden.FELS : l.boden(x, z, h, steil, ort);
        this.versatz = 5 * l.flecken(x, z, 150) + 0.8 * l.flecken(x, z, 21);
        this.fleck = l.flecken(x, z, 34);
        this.loch = !l.steppe && !l.insel && g.wurmloch(x, z);
    }

    private long wurf(int y) {
        long q = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ y * 0x165667B19E3779F9L;
        q ^= q >>> 29;
        q *= 0xBF58476D1CE4E5B9L;
        return q ^ q >>> 32;
    }

    private static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    // ------------------------------------------------------------------ Fels

    public Boden boden() {
        return boden;
    }

    /** Plan der Klippenwelt, oder null in den anderen Welten. */
    @Nullable
    public KlippenPlan klippen() {
        return l.insel && g.plan() != null ? g.plan().klippen() : null;
    }

    public Ort ort() {
        return ort;
    }

    /** Genaue Höhe der Oberfläche. */
    public double hoehe() {
        return h;
    }

    /** Gestein in dieser Höhe. */
    public Block fels(int y) {
        if (l.insel) {
            // Waagrechte Lagen wie in den großen Klippen am Atlantik: dunkler Schiefer, hellere Sandsteinbänke, Moos auf den Leisten
            int k = (int) Math.floor(y + 0.5 * versatz + 0.5);
            long q = bande(k, 2), dick = bande(k, 5);
            if (y > l.spiegel + 5 && l.flecken(x + y * 0.4, z - y * 0.4, 19) + 0.3 * l.flecken(x, z + y, 5) > 0.42) return ModKlippen.KLIPPENFELS_MOOS.get();
            if (y < l.spiegel + 2) return ModKlippen.KLIPPENFELS_DUNKEL.get();
            return (q & 15) < 1 || (dick & 7) == 7 ? ModKlippen.KLIPPENFELS_HELL.get() : (dick & 7) < 3 ? ModKlippen.KLIPPENFELS_DUNKEL.get() : ModKlippen.KLIPPENFELS.get();
        }
        if (l.steppe) {
            if (ort == Ort.FELSGRAS) return ModLand.FLECHTENFELS.get();
            // schräge Lagen aus verschiedenem Grau
            double v = l.flecken(x + y * 1.7, z + y * 0.9, 26) + 0.35 * l.flecken(x, z + y * 3.1, 9);
            return v > 0.5 ? Blocks.TUFF : v > 0.05 ? Blocks.ANDESITE : v < -0.62 ? Blocks.COBBLED_DEEPSLATE : Blocks.STONE;
        }
        int k = (int) Math.floor(y + versatz);
        if (ort == Ort.ROTE_EBENE) {
            long q = bande(k, 3);
            return (q & 7) == 0 ? ModLand.CANYONFELS.get() : (q & 7) == 1 ? ModLand.CANYONFELS_DUNKEL.get() : ModLand.ROTFELS.get();
        }
        if (ort == Ort.SCHLUCHT || ort == Ort.WADI) {
            long q = bande(k, 2), dick = bande(k, 9);
            if ((q & 7) == 0) return ModLand.CANYONFELS_HELL.get();
            if ((q & 7) == 1) return ModLand.CANYONFELS_DUNKEL.get();
            return (dick & 7) < 6 ? ModLand.CANYONFELS.get() : (dick & 7) == 6 ? ModLand.CANYONFELS_DUNKEL.get() : ModLand.ROTFELS.get();
        }
        // Felsinseln und Randberge: derselbe Fels, dazu die gestreiften Lagen der Tafelberge
        long q = bande(k, 2), dick = bande(k, 7);
        if ((q & 15) < 3) return switch ((int) (q & 15)) {
            case 0 -> ModLand.CANYONFELS_HELL.get();
            case 1 -> Blocks.RED_TERRACOTTA;
            default -> Blocks.ORANGE_TERRACOTTA;
        };
        return (dick & 7) < 4 ? ModLand.CANYONFELS.get() : (dick & 7) == 4 ? ModLand.CANYONFELS_HELL.get() : (dick & 7) == 5 ? ModLand.CANYONFELS_DUNKEL.get() : ModLand.ROTFELS.get();
    }

    private static long bande(int k, int dick) {
        long q = Math.floorDiv(k, dick) * 0x9E3779B97F4A7C15L + dick;
        q ^= q >>> 30;
        q *= 0xBF58476D1CE4E5B9L;
        return q >>> 40;
    }

    private BlockState geroell(int y) {
        long q = wurf(y) & 15;
        return s(q < 7 ? Blocks.GRAVEL : q < 11 ? Blocks.COBBLESTONE : q < 14 ? Blocks.STONE : Blocks.ANDESITE);
    }

    private BlockState sand() {
        return Duenensand.an(x, z);
    }

    // ------------------------------------------------------------------ Schichten

    /** Wie viel vom obersten Block wirklich zur Oberfläche gehört, in Achteln (1 bis 8). */
    private int achtel(int y) {
        return (int) Math.max(1, Math.min(8, Math.round((h - y) * 8)));
    }

    @Override
    public BlockState oberflaeche(int y) {
        // unter Überhängen und auf Leisten der Felswände
        if (boden == Boden.FELS || y < h - 7 || y > h + 2) return s(fels(y));
        return switch (boden) {
            case SAND -> {
                if (l.insel) yield s(Blocks.SAND);
                int n = achtel(y);
                yield n >= 8 ? sand() : Sandwehe.an(x, z, n);
            }
            case SCHNEE -> {
                int n = achtel(y);
                yield n >= 8 ? s(Blocks.SNOW_BLOCK) : s(Blocks.SNOW).setValue(SnowLayerBlock.LAYERS, n);
            }
            case KIES -> l.steppe ? s((wurf(y) & 7) == 0 ? Blocks.STONE : fleck > 0.45 ? Blocks.SAND : Blocks.GRAVEL) : s(Blocks.GRAVEL);
            case WASSER -> s(Blocks.GRAVEL);
            case MOOR -> s(ModKlippen.TORF.get());
            case GEROELL -> geroell(y);
            case ERDE -> {
                int n = achtel(y);
                yield n >= 8 ? s(Blocks.COARSE_DIRT) : s(ModLand.ERDSCHICHT.get()).setValue(Schicht.SCHICHT, n);
            }
            default -> {
                int n = achtel(y);
                yield n >= 8 ? s(Blocks.GRASS_BLOCK) : s(ModLand.GRASNARBE.get()).setValue(Schicht.SCHICHT, n);
            }
        };
    }

    @Override
    public BlockState unterschicht(int y) {
        if (y < h - 7 || y > h + 1) return s(fels(y));
        return switch (boden) {
            case FELS -> s(fels(y));
            case SAND -> l.insel ? s(Blocks.SAND) : sand();
            case SCHNEE -> s(Blocks.SNOW_BLOCK);
            case MOOR -> s(ModKlippen.TORF.get());
            case KIES, WASSER -> s(Blocks.GRAVEL);
            case GEROELL -> geroell(y);
            // Unter einer dünnen Grasnarbe ist schon Gras. Läge dort Erde, würde sie Block für Block zuwachsen, und jeder
            // neue Chunk würde minutenlang immer wieder neu gezeichnet
            case ERDE -> s(h - y < 2.5 ? Blocks.COARSE_DIRT : Blocks.DIRT);
            default -> s(achtel(y + 1) < 8 ? Blocks.GRASS_BLOCK : Blocks.DIRT);
        };
    }

    @Override
    public BlockState seeboden(int y) {
        return s(fleck > 0.35 ? Blocks.SAND : Blocks.GRAVEL);
    }

    @Override
    public BlockState unterseite(int y) {
        // Sand ohne etwas darunter fiele beim ersten Anstoß herunter
        return !l.steppe && !l.insel && boden == Boden.SAND && y > h - 30 && l.fels(x, z) < 0.1 ? s(Blocks.SANDSTONE) : s(fels(y));
    }

    @Override
    public BlockState gestein(int y, int tiefe) {
        if (y < 0) return s(Blocks.DEEPSLATE);
        if (l.steppe || l.insel) return y > h - 40 || l.insel && y > l.spiegel - 30 ? s(fels(y)) : s(Blocks.STONE);
        if (boden == Boden.SAND && l.fels(x, z) < 0.2 && y <= h) return tiefe < 13 ? sand() : s(Blocks.SANDSTONE);
        return y > l.grund - 22 ? s(fels(y)) : s(Blocks.SANDSTONE);
    }

    @Nullable
    @Override
    public BlockState vorrang(int y) {
        // knapp unter der Oberfläche nur dort, wo ein Gang ins Freie bricht
        if (l.steppe || l.insel || y > l.grund + 26 || y < -40 || y > h - 6 && !loch) return null;
        return g.wurmgang(x, y, z) < 1.3 ? s(ModWeite.WURMSTEIN.get()) : null;
    }
}
