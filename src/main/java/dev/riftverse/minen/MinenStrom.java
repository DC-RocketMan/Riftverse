package dev.riftverse.minen;

import dev.riftverse.universe.Einzigartig;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Welche Gruben wieder Strom haben (M13-16). Jede der fünf großen Gruben hat ihr eigenes Kraftwerk und ihr eigenes Netz;
 * jede Stelle der Welt gehört zum Netz der nächsten großen Grube. Der Stand gilt für alle Spieler und bleibt für immer.
 */
public final class MinenStrom extends SavedData {
    private static final String NAME = "riftverse_minenstrom";
    public static final int NETZE = 5;
    private int an;

    private static MinenStrom laden(CompoundTag tag, HolderLookup.Provider reg) {
        MinenStrom s = new MinenStrom();
        s.an = tag.getInt("An");
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putInt("An", an);
        return tag;
    }

    public static MinenStrom von(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(MinenStrom::new, MinenStrom::laden, null), NAME);
    }

    public static boolean istMine(@Nullable Level level) {
        return level != null && level.dimension() == UniverseType.VERLASSENE_MINEN.dimension();
    }

    @Nullable
    public static MinenGelaende gelaende() {
        return UniverseProfile.get(Einzigartig.id(UniverseType.VERLASSENE_MINEN)).gelaende instanceof MinenGelaende g ? g : null;
    }

    /** Nummer des Netzes an dieser Stelle. */
    public static int netz(BlockPos pos) {
        MinenGelaende g = gelaende();
        return g == null ? 0 : g.netz(pos.getX(), pos.getZ()).nummer();
    }

    /** Hat die Stelle Strom? Außerhalb der Minen zählt Redstone. */
    public static boolean an(Level level, BlockPos pos) {
        if (!istMine(level)) return level.hasNeighborSignal(pos);
        return level instanceof ServerLevel s && von(s).hat(netz(pos));
    }

    public boolean hat(int netz) {
        return (an >> netz & 1) != 0;
    }

    public int anzahl() {
        return Integer.bitCount(an);
    }

    public void setzen(int netz, boolean strom) {
        an = strom ? an | 1 << netz : an & ~(1 << netz);
        setDirty();
    }
}
