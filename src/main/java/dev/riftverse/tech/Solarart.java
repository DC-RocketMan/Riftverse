package dev.riftverse.tech;

/**
 * Solarpanels (M14-30). Die vier normalen sind nach IndustrialCraft 2 gestuft: Acht Panels werden zu einem Verbund, acht
 * Verbünde zum nächsten, und jeder leistet so viel wie die acht darin. Das Sonnenglas-Panel läuft in der Doppelsonnen-Wüste
 * mit zwei Sonnen doppelt so stark.
 */
public enum Solarart {
    PANEL("solarpanel", 4), VERBUND_I("solarverbund_1", 32), VERBUND_II("solarverbund_2", 256), VERBUND_III("solarverbund_3", 2048),
    SONNENGLAS("sonnenglas_panel", 16);

    public final String id;
    /** FE/t bei klarem Himmel am Tag. */
    public final int leistung;

    Solarart(String id, int leistung) {
        this.id = id;
        this.leistung = leistung;
    }

    public int puffer() {
        return Math.max(4_000, leistung * 200);
    }
}
