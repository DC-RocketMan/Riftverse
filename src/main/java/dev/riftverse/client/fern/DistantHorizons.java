package dev.riftverse.client.fern;

import net.neoforged.fml.ModList;

/** Fragt, ob Distant Horizons installiert ist und zeichnet, ohne dass der Mod nötig wäre. */
final class DistantHorizons {
    private static final boolean DA = ModList.get().isLoaded("distanthorizons");

    private DistantHorizons() {
    }

    static boolean zeichnet() {
        return DA;
    }
}
