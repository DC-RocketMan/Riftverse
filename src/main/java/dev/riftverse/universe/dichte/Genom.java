package dev.riftverse.universe.dichte;

import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Locale;

/**
 * Das Genom eines Universums (Meilenstein 11b): für jedes der 15 {@link Merkmal Merkmale} eine Stärke von 0 bis 1.
 * Zufallsuniversen würfeln jede Stärke gleichmäßig in ihrem Bereich (M11b-01); etwa jedes 50. würfelt ein einziges
 * Merkmal außerhalb davon (Mutation, M11b-18). Gezüchtete Universen nehmen die Stufen ihres Bauplans und würfeln nur
 * die Merkmale, die auf „zufällig“ stehen, im Bereich ihrer Landschaft.
 * <p>
 * Alles ist deterministisch aus dem Seed des Universums, gespeichert wird nur der Bauplan gezüchteter Universen.
 */
public final class Genom {
    /** Etwa jedes 50. Zufallsuniversum mutiert. */
    public static final int MUTATION_JEDES = 50;
    /** Eintrag im Bauplan: Merkmal wird gewürfelt. Sonst 0 … 4 = aus … sehr stark. */
    public static final int ZUFAELLIG = -1;

    private final double[] werte;
    @Nullable
    private final Merkmal mutation;

    private Genom(double[] werte, @Nullable Merkmal mutation) {
        this.werte = werte;
        this.mutation = mutation;
    }

    public double w(Merkmal m) {
        return werte[m.ordinal()];
    }

    /** Das mutierte Merkmal, oder null. */
    @Nullable
    public Merkmal mutation() {
        return mutation;
    }

    public double[] alle() {
        return werte.clone();
    }

    /**
     * Würfelt das Genom.
     *
     * @param landschaft Typ, dessen Bereiche gelten (bei gezüchteten Universen die Landschaft)
     * @param bauplan    Stufen aus dem Weltenformer ({@link #ZUFAELLIG} oder 0 … 4), oder null für ein Zufallsuniversum
     * @return null für Typen ohne Genom
     */
    @Nullable
    public static Genom wuerfeln(UniverseType landschaft, long seed, @Nullable int[] bauplan) {
        GenomBereiche.Bereich[] b = GenomBereiche.fuer(landschaft);
        if (b == null) return null;
        // eigener Würfelstrom, unabhängig vom Rest des Profils
        RandomSource r = RandomSource.create(UniverseId.mix(seed ^ 0x47454E4F4DL));
        double[] w = new double[b.length];
        for (int i = 0; i < b.length; i++) {
            double wurf = r.nextDouble(), null_ = r.nextDouble();
            int fest = bauplan != null && i < bauplan.length ? bauplan[i] : ZUFAELLIG;
            if (fest >= 0) {
                w[i] = Merkmal.STUFEN[Math.min(fest, 4)];
            } else if (b[i].nullAnteil() > 0 && null_ < b[i].nullAnteil()) {
                w[i] = 0;
            } else {
                w[i] = b[i].von() + (b[i].bis() - b[i].von()) * wurf;
            }
        }
        Merkmal mutation = null;
        if (bauplan == null && r.nextInt(MUTATION_JEDES) == 0) {
            Merkmal m = Merkmal.ALLE[r.nextInt(Merkmal.ALLE.length)];
            GenomBereiche.Bereich br = b[m.ordinal()];
            double unten = br.von(), oben = 1 - br.bis();   // Platz unter und über dem Bereich
            if (unten + oben > 0.05) {
                double t = r.nextDouble() * (unten + oben);
                w[m.ordinal()] = t < unten ? t : br.bis() + (t - unten);
                mutation = m;
            }
        }
        return new Genom(w, mutation);
    }

    /** Liegt jedes Merkmal im Bereich des Typs (außer einem mutierten)? Für den Rauchtest. */
    public boolean imBereich(UniverseType landschaft) {
        GenomBereiche.Bereich[] b = GenomBereiche.fuer(landschaft);
        if (b == null) return true;
        for (Merkmal m : Merkmal.ALLE) {
            if (m == mutation) continue;
            if (!b[m.ordinal()].enthaelt(w(m))) return false;
        }
        return true;
    }

    @Override
    public String toString() {
        StringBuilder s = new StringBuilder();
        for (Merkmal m : Merkmal.ALLE) {
            if (s.length() > 0) s.append(", ");
            s.append(m.id).append('=').append(String.format(Locale.ROOT, "%.2f", w(m)));
        }
        if (mutation != null) s.append(" (mutiert: ").append(mutation.id).append(')');
        return s.toString();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Genom g && Arrays.equals(werte, g.werte);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(werte);
    }
}
