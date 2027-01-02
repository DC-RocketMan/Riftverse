package dev.riftverse.universe.dichte;

import dev.riftverse.universe.UniverseType;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Die Bereiche der 15 Merkmale pro Welt, genau wie in Davids Tabelle „Riftverse – Merkmalsstärken der Welten“
 * (Stand 30. 12. 2026, mit den Entscheidungen M11b-13 und M11b-14). Die Texte sind die Auswahlwerte der Tabelle, damit
 * man Zeile für Zeile vergleichen kann; {@link #bereich(String)} übersetzt sie in Zahlen (M11b-01, M11b-02).
 * <p>
 * Die geplanten Welten stehen schon mit ihrem Tabellennamen drin und werden beim Bau ihres Typs zugeordnet.
 */
public final class GenomBereiche {
    private GenomBereiche() {
    }

    /**
     * Ein Bereich, aus dem gewürfelt wird.
     *
     * @param nullAnteil Anteil der Universen, in denen das Merkmal ganz fehlt (für den Sonderwert des Maya-Dschungels)
     */
    public record Bereich(double von, double bis, double nullAnteil) {
        public boolean enthaelt(double wert) {
            return (wert >= von - 1e-9 && wert <= bis + 1e-9) || (nullAnteil > 0 && wert == 0);
        }
    }

    /** Spalten in der Reihenfolge von {@link Merkmal}. */
    private static final Map<String, String[]> TABELLE = new LinkedHashMap<>();

    static {
        zeile("Schrottwelt", "mittel–sehr stark", "schwach–stark", "schwach–mittel", "schwach–stark", "schwach–sehr stark", "schwach", "schwach", "mittel–stark", "schwach–mittel", "aus", "stark", "schwach", "mittel–sehr stark", "mittel–sehr stark", "stark–sehr stark");
        zeile("Kristallwelt", "schwach–stark", "stark", "schwach", "stark–sehr stark", "mittel–sehr stark", "schwach–stark", "schwach–mittel", "mittel–sehr stark", "mittel–sehr stark", "schwach–mittel", "stark", "schwach", "schwach–mittel", "schwach–stark", "schwach–stark");
        zeile("Toxische Welt", "schwach–mittel", "mittel–stark", "schwach–stark", "schwach", "schwach–mittel", "schwach–stark", "schwach–mittel", "schwach", "schwach–mittel", "stark–sehr stark", "mittel–sehr stark", "mittel", "schwach", "schwach–mittel", "schwach–stark");
        zeile("Niedriggravitation", "schwach–sehr stark", "mittel–stark", "schwach–mittel", "schwach", "schwach", "mittel–sehr stark", "mittel–sehr stark", "mittel–sehr stark", "mittel–sehr stark", "mittel–sehr stark", "mittel–sehr stark", "schwach–mittel", "schwach–stark", "mittel–sehr stark", "schwach–mittel");
        zeile("Zeitdilatation", "schwach–stark", "schwach–stark", "schwach–sehr stark", "schwach–sehr stark", "schwach–sehr stark", "schwach–sehr stark", "mittel–sehr stark", "schwach–mittel", "schwach–sehr stark", "stark–sehr stark", "schwach–mittel", "schwach–mittel", "schwach–stark", "schwach–stark", "schwach–sehr stark");
        zeile("Organische Welt", "schwach–mittel", "schwach", "schwach–stark", "schwach", "schwach–mittel", "schwach–stark", "schwach–stark", "schwach–mittel", "mittel–stark", "stark–sehr stark", "stark–sehr stark", "mittel–sehr stark", "schwach–mittel", "mittel–sehr stark", "mittel–stark");
        zeile("Hochgravitation", "0 - schwach", "mittel–stark", "schwach", "schwach", "aus", "aus", "aus", "mittel–stark", "schwach", "schwach", "schwach–stark", "mittel–stark", "mittel–stark", "schwach–mittel", "sehr stark");
        zeile("Spiegelwelt", "schwach–mittel", "mittel–stark", "schwach", "mittel–stark", "schwach–stark", "schwach–stark", "mittel–sehr stark", "mittel–stark", "mittel–sehr stark", "mittel–stark", "mittel–stark", "schwach–mittel", "schwach–mittel", "mittel–stark", "schwach–stark");
        zeile("Leere Welt", "aus", "mittel–stark", "aus", "schwach–mittel", "aus", "schwach", "schwach–mittel", "aus", "schwach", "aus", "schwach", "schwach", "aus", "schwach", "schwach");
        // Ab Meilenstein 14; die Zeilen ohne Typ sind geplante Welten
        zeile("Weiße Ebene", "aus", "aus", "aus", "aus", "aus", "aus", "aus", "aus", "aus", "aus", "schwach", "aus", "aus", "aus", "aus");
        zeile("Doppelsonnen-Wüste", "schwach–stark", "mittel–sehr stark", "aus", "mittel–stark", "schwach–mittel", "mittel–stark", "aus", "mittel–stark", "schwach–mittel", "schwach", "schwach", "mittel", "stark–sehr stark", "schwach–mittel", "schwach–stark");
        zeile("Steppe", "schwach", "stark–sehr stark", "schwach", "schwach", "aus", "aus", "aus", "schwach", "schwach–mittel", "stark–sehr stark", "schwach", "schwach–mittel", "aus", "schwach–mittel", "schwach–mittel");
        zeile("Irische Klippenwelt", "mittel–stark", "stark–sehr stark", "stark", "stark–sehr stark", "schwach–mittel", "schwach–mittel", "aus", "schwach–mittel", "schwach–mittel", "stark–sehr stark", "schwach", "schwach–mittel", "aus", "mittel", "mittel");
        zeile("Fremde Heimat", "schwach–stark", "mittel–stark", "schwach–stark", "schwach–stark", "schwach–mittel", "schwach–mittel", "aus", "schwach–mittel", "mittel–stark", "mittel–stark", "schwach", "stark–sehr stark", "schwach–mittel", "schwach", "mittel");
        zeile("Gipfelwelt", "stark–sehr stark", "mittel–stark", "schwach", "stark–sehr stark", "stark–sehr stark", "mittel–stark", "aus", "mittel", "schwach–mittel", "schwach–mittel", "mittel", "mittel", "mittel–stark", "mittel–stark", "schwach–stark");
        zeile("Eiswelt", "mittel–stark", "stark–sehr stark", "schwach–stark", "mittel–stark", "schwach–mittel", "schwach–mittel", "aus", "mittel–stark", "mittel–stark", "schwach", "mittel", "schwach–mittel", "schwach", "schwach–mittel", "mittel–sehr stark");
        zeile("Maya-Dschungel", "schwach–mittel", "mittel", "schwach–mittel", "schwach–mittel", "schwach", "schwach", "0 - schwach, in wenigen welten schon in manchen gar nicht", "mittel–stark", "mittel–stark", "stark–sehr stark", "mittel", "mittel", "schwach", "mittel–stark", "schwach–stark");
        zeile("Höhlenwelt", "mittel–sehr stark", "mittel–sehr stark", "schwach–mittel", "mittel–stark", "stark–sehr stark", "mittel–stark", "aus", "mittel–stark", "stark–sehr stark", "mittel–stark", "mittel", "stark–sehr stark", "mittel", "schwach–mittel", "stark");
        zeile("Tiefsee", "mittel–stark", "stark–sehr stark", "sehr stark", "schwach–mittel", "schwach–mittel", "mittel", "aus", "mittel–stark", "schwach–mittel", "stark–sehr stark", "stark", "stark", "schwach", "schwach–mittel", "mittel");
        zeile("Himmelsreich – oben", "schwach", "mittel–stark", "schwach", "schwach–mittel", "schwach", "mittel", "stark–sehr stark", "aus", "schwach", "mittel–stark", "mittel–stark", "mittel", "schwach–mittel", "mittel", "schwach–mittel");
        zeile("Himmelsreich – Gewitterzone", "mittel–stark", "stark", "mittel", "stark–sehr stark", "stark", "mittel–stark", "schwach", "stark", "mittel", "schwach", "stark", "mittel", "mittel", "stark", "stark");
        zeile("Hölle", "mittel–sehr stark", "schwach–stark", "schwach–mittel", "schwach–sehr stark", "stark–sehr stark", "stark–sehr stark", "mittel–stark", "stark–sehr stark", "stark–sehr stark", "schwach", "mittel–sehr stark", "sehr stark", "mittel–stark", "mittel–stark", "stark–sehr stark");
        zeile("Olymp", "mittel–stark", "mittel", "mittel–stark", "stark", "schwach–mittel", "mittel", "aus", "schwach–mittel", "schwach–mittel", "mittel", "stark", "mittel", "schwach–mittel", "mittel–stark", "schwach–sehr stark");
        zeile("Alien-Metropole", "mittel–sehr stark", "mittel–stark", "schwach", "aus", "mittel–stark", "mittel–stark", "schwach–mittel", "aus", "schwach", "schwach–mittel", "stark–sehr stark", "mittel–stark", "aus", "mittel", "schwach");
        zeile("Asteroidenring", "schwach–stark", "mittel–stark", "aus", "stark–sehr stark", "schwach–mittel", "mittel–stark", "sehr stark", "stark–sehr stark", "mittel–stark", "aus", "mittel", "schwach–mittel", "schwach–mittel", "schwach–mittel", "stark–sehr stark");
        zeile("Diamantwelt", "mittel–stark", "mittel", "aus", "stark–sehr stark", "stark–sehr stark", "mittel", "schwach", "mittel", "mittel–stark", "aus", "sehr stark", "schwach–mittel", "mittel", "stark", "sehr stark");
    }

    /** Welche Tabellenzeile zu welchem Typ im Code gehört. */
    private static final Map<UniverseType, String> ZEILE_FUER = new EnumMap<>(Map.ofEntries(
            Map.entry(UniverseType.SCHROTT, "Schrottwelt"),
            Map.entry(UniverseType.KRISTALL, "Kristallwelt"),
            Map.entry(UniverseType.TOXISCH, "Toxische Welt"),
            Map.entry(UniverseType.NIEDRIGGRAVITATION, "Niedriggravitation"),
            Map.entry(UniverseType.ZEITDILATATION, "Zeitdilatation"),
            Map.entry(UniverseType.ORGANISCH, "Organische Welt"),
            Map.entry(UniverseType.HOCHGRAVITATION, "Hochgravitation"),
            Map.entry(UniverseType.SPIEGEL, "Spiegelwelt"),
            Map.entry(UniverseType.LEERE, "Leere Welt"),
            Map.entry(UniverseType.WEISSE_EBENE, "Weiße Ebene"),
            Map.entry(UniverseType.STEPPE, "Steppe"),
            Map.entry(UniverseType.DOPPELSONNEN_WUESTE, "Doppelsonnen-Wüste"),
            Map.entry(UniverseType.KLIPPEN, "Irische Klippenwelt")));

    private static void zeile(String welt, String... werte) {
        if (werte.length != Merkmal.ALLE.length) throw new IllegalStateException(welt + ": " + werte.length + " Merkmale");
        for (String w : werte) bereich(w);   // jeder Text muss sich übersetzen lassen
        TABELLE.put(welt, werte);
    }

    /** Die Bereiche eines Typs, oder null für Typen ohne Genom (Story-, Test- und gezüchtete Welten). */
    @Nullable
    public static Bereich[] fuer(UniverseType typ) {
        String welt = ZEILE_FUER.get(typ);
        return welt == null ? null : fuerWelt(welt);
    }

    /** Die Bereiche einer Tabellenzeile. */
    public static Bereich[] fuerWelt(String welt) {
        String[] t = TABELLE.get(welt);
        if (t == null) throw new IllegalArgumentException("Keine Zeile " + welt);
        Bereich[] b = new Bereich[t.length];
        for (int i = 0; i < t.length; i++) b[i] = bereich(t[i]);
        return b;
    }

    /** Text der Tabelle, für Anzeigen und Prüfungen. */
    public static String text(UniverseType typ, Merkmal m) {
        String welt = ZEILE_FUER.get(typ);
        return welt == null ? "" : TABELLE.get(welt)[m.ordinal()];
    }

    /** Übersetzt einen Auswahlwert der Tabelle (M11b-01, M11b-02). */
    public static Bereich bereich(String text) {
        String t = text.trim();
        if (t.startsWith("0 - schwach, in wenigen")) return new Bereich(0.05, 0.25, 0.8);   // meist nichts, selten ein paar Brocken
        if (t.equals("0 - schwach")) return new Bereich(0, 0.25, 0);
        int strich = t.indexOf('–');
        if (strich > 0) return new Bereich(stufe(t.substring(0, strich)), stufe(t.substring(strich + 1)), 0);
        double s = stufe(t);
        return new Bereich(s, s, 0);
    }

    private static double stufe(String name) {
        String n = name.trim();
        for (int i = 0; i < Merkmal.STUFEN_NAMEN.length; i++) {
            if (Merkmal.STUFEN_NAMEN[i].equals(n)) return Merkmal.STUFEN[i];
        }
        throw new IllegalArgumentException("Unbekannte Stufe „" + name + "“");
    }
}
