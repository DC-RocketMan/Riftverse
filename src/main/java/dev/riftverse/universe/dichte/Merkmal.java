package dev.riftverse.universe.dichte;

/**
 * Die 15 Merkmale des Universums-Genoms (Meilenstein 11b). Jedes Universum hat für jedes Merkmal eine Stärke von 0
 * (aus) bis 1 (sehr stark); wie stark es würfeln darf, steht in der Tabelle „Riftverse – Merkmalsstärken der Welten“
 * und hier in {@link GenomBereiche}.
 * <p>
 * Reihenfolge = Spaltenreihenfolge der Tabelle. Neue Merkmale nur hinten anhängen: gezüchtete Baupläne speichern
 * ihre Einstellungen nach Position.
 */
public enum Merkmal {
    BERGHOEHE("berghoehe", "Berghöhe", Gruppe.GEBIRGE),
    WEITE("weite", "Weite", Gruppe.VIELFALT),
    WASSER("wasser", "Wasser", Gruppe.WASSER),
    SCHROFFHEIT("schroffheit", "Schroffheit", Gruppe.GEBIRGE),
    GRATE("grate", "Grate & Nadeln", Gruppe.GEBIRGE),
    UEBERHAENGE("ueberhaenge", "Überhänge & Bögen", Gruppe.DREI_D),
    SCHWEBENDES("schwebendes", "Schwebendes", Gruppe.DREI_D),
    SCHLUCHTEN("schluchten", "Schluchten & Krater", Gruppe.WASSER),
    HOEHLEN("hoehlen", "Höhlen", Gruppe.UNTERGRUND),
    VEGETATION("vegetation", "Vegetation", Gruppe.LEBEN),
    TYPDEKO("typdeko", "Typ-Deko", Gruppe.LEBEN),
    REGIONSVIELFALT("regionsvielfalt", "Regionsvielfalt", Gruppe.VIELFALT),
    SCHICHTEN("schichten", "Gesteinsschichten", Gruppe.VIELFALT),
    WUNDER("wunder", "Wunder", Gruppe.DREI_D),
    ROHSTOFFE("rohstoffe", "Rohstoffe", Gruppe.UNTERGRUND);

    /**
     * Gruppen für die Standardansicht des Weltenformers (Entscheidung M11b-12): Ein Regler stellt alle Merkmale
     * seiner Gruppe gleich ein; einzeln geht es in der erweiterten Ansicht.
     */
    public enum Gruppe {
        GEBIRGE("gebirge"), WASSER("wasser"), DREI_D("drei_d"), UNTERGRUND("untergrund"), LEBEN("leben"), VIELFALT("vielfalt");
        public final String id;

        Gruppe(String id) {
            this.id = id;
        }
    }

    public static final Merkmal[] ALLE = values();

    public final String id, name;
    public final Gruppe gruppe;

    Merkmal(String id, String name, Gruppe gruppe) {
        this.id = id;
        this.name = name;
        this.gruppe = gruppe;
    }

    /** Die festen Stufen (aus, schwach, mittel, stark, sehr stark) als Zahl. */
    public static final double[] STUFEN = {0, 0.25, 0.5, 0.75, 1.0};
    public static final String[] STUFEN_NAMEN = {"aus", "schwach", "mittel", "stark", "sehr stark"};

    /** Nächste feste Stufe (0 … 4) zu einer Stärke, für Anzeigen. */
    public static int stufe(double wert) {
        return (int) Math.max(0, Math.min(4, Math.round(wert * 4)));
    }
}
