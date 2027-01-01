package dev.riftverse.universe;

import dev.riftverse.Riftverse;
import net.minecraft.resources.ResourceLocation;

/**
 * Eigene Tageszeiten (siehe {@code DimensionTypeMixin}): In der Spiegelwelt sind Tag und Nacht vertauscht, in der
 * Doppelsonnen-Wüste ist der Tag länger und die Nacht kürzer (M14-23). Alle Welten teilen sich die Uhr der Overworld; hier wird
 * sie für einen Dimensionstyp umgerechnet.
 */
public final class SpiegelZeit {
    /** Himmelseffekte des Dimensionstyps der Spiegelwelt; daran erkennt der Mixin ihn. */
    public static final ResourceLocation EFFECTS = Riftverse.id("spiegelwelt");
    /** Himmelseffekte der Doppelsonnen-Wüste. */
    public static final ResourceLocation DOPPELSONNE = Riftverse.id("doppelsonne");
    public static final long HALBER_TAG = 12_000L;
    /** So viele der 24 000 Ticks ist es in der Wüste hell (sonst etwa 13 000). */
    public static final long LANGER_TAG = 17_000L;
    private static final long TAG = 24_000L, ABEND = 13_000L;

    public static long verschieben(ResourceLocation effects, long dayTime) {
        if (EFFECTS.equals(effects)) return dayTime + HALBER_TAG;
        if (!DOPPELSONNE.equals(effects)) return dayTime;
        long t = Math.floorMod(dayTime, TAG), tag = dayTime - t;
        return tag + (t < LANGER_TAG ? t * ABEND / LANGER_TAG : ABEND + (t - LANGER_TAG) * (TAG - ABEND) / (TAG - LANGER_TAG));
    }

    /** Die Uhrzeit der Overworld, zu der es dort so spät ist. */
    public static long zurueck(ResourceLocation effects, long dort) {
        if (EFFECTS.equals(effects)) return dort - HALBER_TAG;
        if (!DOPPELSONNE.equals(effects)) return dort;
        long t = Math.floorMod(dort, TAG), tag = dort - t;
        return tag + (t < ABEND ? (t * LANGER_TAG + ABEND - 1) / ABEND : LANGER_TAG + ((t - ABEND) * (TAG - LANGER_TAG) + TAG - ABEND - 1) / (TAG - ABEND));
    }

    private SpiegelZeit() {}
}
