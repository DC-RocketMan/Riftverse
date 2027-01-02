package dev.riftverse.universe;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Jeder Universumstyp ist eine Dimension, die in ein Raster aus Zellen von {@link UniverseType#groesse()} Blöcken aufgeteilt ist.
 * Jede Zelle ist ein komplett eigenes, zufällig generiertes Universum; zwischen den Zellen liegt ein Abgrund
 * aus Leere (das „Ende des Universums“).
 * <p>
 * Eine Zelle umfasst immer ganze Region-Dateien (512 Blöcke), gewöhnlich 8 × 8, in Steppe und Wüste 24 × 24. Deshalb lässt
 * sich ein Universum beim Aufräumen sauber löschen, ohne seine Nachbarn zu berühren.
 */
public final class Multiverse {
    /** Seitenlänge der meisten Universen. */
    public static final int CELL = 4096;
    /** Seitenlänge der weiten Welten: neunmal so viel Fläche. */
    public static final int WEIT = 3 * CELL;
    public static final int BORDER = 40;
    /** Seitenlänge einer Region-Datei. */
    public static final int REGION = 512;
    /** Zellen pro Richtung → (2*150+1)² ≈ 90.000 Universen je Typ. */
    public static final int MAX_CELL = 150;

    public static boolean isMultiverse(Level level) {
        return UniverseType.of(level.dimension()) != null;
    }

    public static int cellOf(UniverseType type, int blockCoord) {
        return Math.floorDiv(blockCoord, type.groesse());
    }

    public static int cellCenter(UniverseType type, int cell) {
        return cell * type.groesse() + type.groesse() / 2;
    }

    /** Liegt die Position im leeren Grenzbereich zwischen zwei Universen? */
    public static boolean inBorder(UniverseType type, int x, int z) {
        int g = type.groesse(), lx = Math.floorMod(x, g), lz = Math.floorMod(z, g);
        return lx < BORDER || lz < BORDER || lx >= g - BORDER || lz >= g - BORDER;
    }

    /** Das Universum dieses Typs an diesen Koordinaten. */
    public static UniverseId at(UniverseType type, int x, int z) {
        return new UniverseId(type, cellOf(type, x), cellOf(type, z));
    }

    @Nullable
    public static UniverseId at(Level level, BlockPos pos) {
        UniverseType type = UniverseType.of(level.dimension());
        return type == null ? null : at(type, pos.getX(), pos.getZ());
    }

    @Nullable
    public static UniverseProfile profileAt(Level level, BlockPos pos) {
        UniverseId id = at(level, pos);
        return id == null ? null : UniverseProfile.get(id);
    }

    /**
     * Ein zufälliges Universum eines der erlaubten Typen, gewichtet nach {@link UniverseType#weight()}. Einzigartige
     * Typen haben nur ein Universum: die Zelle 0,0.
     */
    public static UniverseId random(RandomSource random, List<UniverseType> types) {
        UniverseType type = waehle(random, types);
        if (type.einzigartig()) return Einzigartig.id(type);
        int cx = random.nextInt(MAX_CELL * 2 + 1) - MAX_CELL;
        int cz = random.nextInt(MAX_CELL * 2 + 1) - MAX_CELL;
        return new UniverseId(type, cx, cz);
    }

    /** Wählt einen Typ nach Gewicht; haben alle Gewicht 0, ist jeder gleich wahrscheinlich. */
    public static UniverseType waehle(RandomSource random, List<UniverseType> types) {
        int total = summe(types);
        if (total <= 0) return types.get(random.nextInt(types.size()));
        int roll = random.nextInt(total);
        for (UniverseType t : types) {
            roll -= t.weight();
            if (roll < 0) return t;
        }
        return types.get(types.size() - 1);
    }

    /** Chance (0–1), dass ein Zufallssprung unter diesen Typen in {@code type} führt. */
    public static double chance(UniverseType type, List<UniverseType> types) {
        if (!types.contains(type)) return 0;
        int total = summe(types);
        if (total <= 0) return 1.0 / types.size();
        return (double) type.weight() / total;
    }

    private static int summe(List<UniverseType> types) {
        int total = 0;
        for (UniverseType t : types) total += t.weight();
        return total;
    }

    /** Faktor für den Leitungsverlust: supraleitend 0, hochohmig 2, sonst 1. */
    public static double cableLossFactor(Level level, BlockPos pos) {
        UniverseProfile p = profileAt(level, pos);
        if (p == null) return 1.0;
        if (p.has(UniverseModifier.SUPRALEITEND)) return 0.0;
        if (p.has(UniverseModifier.HOCHOHMIG)) return 2.0;
        return 1.0;
    }

    private Multiverse() {}
}
