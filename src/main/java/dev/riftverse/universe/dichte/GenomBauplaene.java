package dev.riftverse.universe.dichte;

import dev.riftverse.universe.UniverseId;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Die Baupläne gezüchteter Universen (Entscheidung M11b-10): pro Universum die Stufe jedes Merkmals aus dem
 * Weltenformer ({@link Genom#ZUFAELLIG} oder 0 … 4). Gespeichert werden sie in den Multiversums-Speicherdaten; dieser
 * Zwischenspeicher macht sie für die Generator-Threads lesbar, ohne den Server anzufassen.
 */
public final class GenomBauplaene {
    private static final Map<UniverseId, int[]> PLAENE = new ConcurrentHashMap<>();

    private GenomBauplaene() {
    }

    @Nullable
    public static int[] get(UniverseId id) {
        int[] p = PLAENE.get(id);
        return p == null ? null : p.clone();
    }

    /** Merkt sich einen Bauplan (beim Laden der Speicherdaten und beim Erschaffen). */
    public static void setzen(UniverseId id, int[] plan) {
        PLAENE.put(id, plan.clone());
    }

    public static void alleLoeschen() {
        PLAENE.clear();
    }

    /** Ein Bauplan, in dem alles auf „zufällig“ steht. */
    public static int[] zufaellig() {
        int[] p = new int[Merkmal.ALLE.length];
        java.util.Arrays.fill(p, Genom.ZUFAELLIG);
        return p;
    }
}
