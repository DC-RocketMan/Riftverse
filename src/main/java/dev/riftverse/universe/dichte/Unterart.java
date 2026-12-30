package dev.riftverse.universe.dichte;

import dev.riftverse.universe.UniverseProfile.Palette;
import dev.riftverse.universe.UniverseType;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Sonderbiome (Meilenstein 11c): Regionsarten mit eigenem Biom, eigener Palette und eigenen Details. Sie tauchen nur
 * auf, wenn ein Universum genug Regionsarten hat – die Hauptart (Art 0, mit der Ankunft) ist immer {@link #GRUND}.
 */
public enum Unterart {
    GRUND(null, null, null),

    // Niedriggravitation: Inselarten (M11c-08); die Wiese ist das Grundbiom
    WALDINSEL(UniverseType.NIEDRIGGRAVITATION, "schwebe_wald",
            new Palette("Schwebewald", Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.STONE, Blocks.GRAVEL)),
    FELSINSEL(UniverseType.NIEDRIGGRAVITATION, "schwebe_fels",
            new Palette("Felsinsel", Blocks.ANDESITE, Blocks.TUFF, Blocks.STONE, Blocks.GRAVEL)),
    KRISTALLINSEL(UniverseType.NIEDRIGGRAVITATION, "schwebe_kristall",
            new Palette("Kristallinsel", Blocks.CALCITE, Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.CALCITE)),
    SEEINSEL(UniverseType.NIEDRIGGRAVITATION, "schwebe_see",
            new Palette("Teichinsel", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.CLAY)),

    // Spiegelwelt (M11c-15, M11c-16)
    PRISMENFELD(UniverseType.SPIEGEL, "spiegel_prisma", null),
    GLASSEEN(UniverseType.SPIEGEL, "spiegel_glasseen",
            new Palette("Glasseen", Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.STONE, Blocks.PACKED_ICE)),

    // Toxische Welt (M11c-20 bis M11c-22)
    TOTWALD(UniverseType.TOXISCH, "toxisch_totwald",
            new Palette("Totholzgrund", Blocks.PODZOL, Blocks.COARSE_DIRT, Blocks.STONE, Blocks.MUD)),
    KNOCHENBECKEN(UniverseType.TOXISCH, "toxisch_knochen",
            new Palette("Bleichbecken", Blocks.DRIPSTONE_BLOCK, Blocks.CALCITE, Blocks.TUFF, Blocks.CALCITE)),
    SCHLEIMGROTTEN(UniverseType.TOXISCH, "toxisch_schleim",
            new Palette("Schleimgrund", Blocks.MOSS_BLOCK, Blocks.MUD, Blocks.DEEPSLATE, Blocks.MUD));

    /** Welttyp, oder null für {@link #GRUND}. */
    @Nullable
    public final UniverseType typ;
    /** Biom-Name (ohne Namensraum), oder null: Grundbiom des Typs. */
    @Nullable
    public final String biom;
    /** Eigene Palette, oder null: die Palette der Region. */
    @Nullable
    public final Palette palette;

    Unterart(@Nullable UniverseType typ, @Nullable String biom, @Nullable Palette palette) {
        this.typ = typ;
        this.biom = biom;
        this.palette = palette;
    }

    /** Die Sonderbiome eines Typs (leer für Typen ohne). */
    public static List<Unterart> fuer(UniverseType typ) {
        List<Unterart> out = new ArrayList<>();
        for (Unterart u : values()) if (u.typ == typ) out.add(u);
        return out;
    }

    /** Ist dieser Biom-Name ein Sonderbiom? */
    public static boolean istSonderbiom(String biom) {
        for (Unterart u : values()) if (biom.equals(u.biom)) return true;
        return false;
    }
}
