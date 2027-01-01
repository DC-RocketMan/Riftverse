package dev.riftverse.himmel;

import dev.riftverse.universe.SpiegelZeit;
import dev.riftverse.universe.UniverseId;
import net.minecraft.world.level.Level;

/**
 * Seltene Ereignisse am Himmel (M14-07). Welcher Tag es ist, folgt aus dem Universum und der Tageszahl, so wissen Server und
 * Spieler es ohne Absprache.
 * <ul>
 *     <li><b>Sternschnuppennacht:</b> eine von je acht Nächten</li>
 *     <li><b>Sonnenfinsternis:</b> einer von je zwölf Tagen, am Nachmittag, gut anderthalb Minuten lang</li>
 * </ul>
 */
public enum Himmelsereignis {
    STERNSCHNUPPEN(8, 0x5354455242L, 13_600, 22_600),
    FINSTERNIS(12, 0x46494E5354L, 8_600, 10_400);

    /** Aus so vielen Tagen trifft es einen. */
    public final int abstand;
    private final long salz;
    /** Beginn und Ende in Ticks des Tages. */
    public final int von, bis;

    Himmelsereignis(int abstand, long salz, int von, int bis) {
        this.abstand = abstand;
        this.salz = salz;
        this.von = von;
        this.bis = bis;
    }

    /** Die Tageszeit, wie man sie dort sieht (die Spiegelwelt ist einen halben Tag verschoben). */
    public static long zeit(Level level) {
        return SpiegelZeit.verschieben(level.dimensionType().effectsLocation(), level.getDayTime());
    }

    public boolean gibtEs(UniverseId id) {
        Himmelsbild b = Himmelsbild.von(id);
        return b != null && (this == STERNSCHNUPPEN || b.sonne() != null);
    }

    public boolean tag(UniverseId id, long tag) {
        long block = Math.floorDiv(tag, (long) abstand);
        long h = UniverseId.mix(id.seed() ^ salz ^ block * 0x9E3779B97F4A7C15L);
        return Math.floorMod(tag, (long) abstand) == Math.floorMod(h, (long) abstand);
    }

    /** Fortschritt 0 bis 1 während des Ereignisses, sonst -1. */
    public float fortschritt(UniverseId id, double zeit) {
        long tag = (long) Math.floor(zeit / 24000.0);
        double t = zeit - tag * 24000.0;
        if (t < von || t > bis || !gibtEs(id) || !tag(id, tag)) return -1;
        return (float) ((t - von) / (bis - von));
    }

    /**
     * Wie weit sich der dunkle Mond vor die Sonne geschoben hat: Versatz in Sonnenradien, von −2,4 bis 2,4. In der Mitte bleibt
     * er kurz stehen. Ohne Finsternis {@link Float#NaN}.
     */
    public static float versatz(UniverseId id, double zeit) {
        float f = FINSTERNIS.fortschritt(id, zeit);
        if (f < 0) return Float.NaN;
        float s = f * 2 - 1, weg = Math.max(0, Math.abs(s) - 0.14f) / 0.86f;
        return Math.signum(s) * weg * 2.4f;
    }

    /** Wie dunkel es durch eine Finsternis gerade ist, 0 bis 1. */
    public static float dunkel(UniverseId id, double zeit) {
        float v = versatz(id, zeit);
        if (Float.isNaN(v)) return 0;
        float k = 1 - Math.min(1, Math.abs(v) / 2f);
        return k * k * (3 - 2 * k);
    }

    /** Die nächste Zeit ab {@code zeit}, zu der das Ereignis beginnt, oder -1, wenn es das dort nicht gibt. */
    public long naechstes(UniverseId id, long zeit) {
        if (!gibtEs(id)) return -1;
        long tag = Math.floorDiv(zeit, 24000L);
        for (int i = 0; i <= abstand * 2; i++) {
            long beginn = (tag + i) * 24000L + von;
            if (beginn > zeit && tag(id, tag + i)) return beginn;
        }
        return -1;
    }
}
