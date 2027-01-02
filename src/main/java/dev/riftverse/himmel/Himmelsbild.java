package dev.riftverse.himmel;

import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Der Himmel eines Universums (Meilenstein 14a, M14-03 bis M14-06): Sonne, Monde, Planeten, Sterne und Polarlicht. Alles folgt
 * aus der {@link UniverseId}, deshalb sieht jedes Universum bei jedem Besuch und für jeden Spieler gleich aus, ohne dass der
 * Server etwas schicken muss. Gezeichnet wird es von {@code client/himmel/HimmelMaler}.
 * <p>
 * Winkel in Grad, Größen als Radius auf einer Himmelskugel mit Radius 100, Farben als 0xRRGGBB.
 */
public record Himmelsbild(UniverseId id, @Nullable Sonne sonne, List<Mond> monde, List<Planet> planeten, Sterne sterne,
                          @Nullable Polarlicht polarlicht, @Nullable Galaxie galaxie, int daemmerung, @Nullable ZweiteSonne zweite, @Nullable Berge berge) {

    /** Himmel ohne zweite Sonne und ohne Berge am Horizont. */
    public Himmelsbild(UniverseId id, @Nullable Sonne sonne, List<Mond> monde, List<Planet> planeten, Sterne sterne,
                       @Nullable Polarlicht polarlicht, @Nullable Galaxie galaxie, int daemmerung) {
        this(id, sonne, monde, planeten, sterne, polarlicht, galaxie, daemmerung, null, null);
    }

    /** @param groesse Faktor auf die normale Sonne */
    public record Sonne(float groesse, int farbe) {
    }

    /**
     * Die kleine zweite Sonne der Wüste (M14-23): Sie läuft der großen hinterher, deshalb geht die Sonne zweimal unter.
     *
     * @param vor        so viele Grad ist die große Sonne der Uhr voraus
     * @param nach       so viele Grad läuft die kleine hinterher
     * @param neigung    wie schräg ihre Bahn liegt
     * @param daemmerung Farbe der zweiten Dämmerung
     */
    public record ZweiteSonne(Sonne sonne, float vor, float nach, float neigung, int daemmerung) {
    }

    /** Ferne Schneeberge rund um den Horizont (M14-15). @param drehung in Grad */
    public record Berge(int bild, float drehung, float hoehe) {
    }

    /**
     * @param bild       Textur {@code mond_<bild>}, oder {@link #ZERBROCHEN}
     * @param drehung    wohin die Bahn gedreht ist, 0 = wie die Sonne
     * @param neigung    wie schräg die Bahn liegt
     * @param umlauf     Tage für eine Runde am Himmel; 0 = gegenüber der Sonne, mit Phasen wie der Mond der Oberwelt
     * @param versatz    Anfangswinkel
     */
    public record Mond(int bild, float radius, int farbe, float drehung, float neigung, float umlauf, float versatz) {
        public static final int ZERBROCHEN = -1;
    }

    /**
     * Ein Planet steht fest am Himmel und dreht sich nur um sich selbst.
     *
     * @param richtung von Norden im Uhrzeigersinn
     * @param hoehe    über dem Horizont
     * @param kippen   Neigung der Achse in der Himmelsebene
     * @param drehzeit Minuten für eine Umdrehung
     */
    public record Planet(int bild, float richtung, float hoehe, float radius, int farbe, float kippen, float drehzeit,
                         @Nullable Ring ring, List<Trabant> trabanten) {
    }

    /**
     * @param innen   Innenrand in Planetenradien
     * @param oeffnen wie weit der Ring aufgeklappt ist (0 = von der Kante, 90 = von oben)
     */
    public record Ring(int bild, float innen, float aussen, float oeffnen) {
    }

    /** Kleiner Mond, der um einen Planeten kreist. Bahn in Planetenradien, Umlauf in Minuten. */
    public record Trabant(int bild, float radius, float bahn, float umlauf, float versatz) {
    }

    /**
     * @param bilder Zahl der Sternbilder
     * @param band   Stärke der Milchstraße, 0 = keine
     */
    public record Sterne(int anzahl, int farbeA, int farbeB, int bilder, float band, int bandFarbe, float bandNeigung, float bandDrehung) {
    }

    /** @param tags auch am Tag zu sehen (Kristallwelt, dort ist immer Tag) */
    public record Polarlicht(int farbeA, int farbeB, float staerke, boolean tags) {
    }

    public record Galaxie(float richtung, float hoehe, float radius, float kippen) {
    }

    // ------------------------------------------------------------------ Zugriff

    private static final Map<UniverseId, Himmelsbild> CACHE = new ConcurrentHashMap<>();

    /** Der Himmel dieses Universums, oder null, wenn es den normalen Himmel (oder gar keinen) hat. */
    @Nullable
    public static Himmelsbild von(UniverseId id) {
        if (!eigener(id.type())) return null;
        Himmelsbild b = CACHE.get(id);
        if (b == null) {
            if (CACHE.size() > 64) CACHE.clear();
            b = id.type() == UniverseType.LUMORA ? lumora(id) : wuerfeln(id);
            CACHE.put(id, b);
        }
        return b;
    }

    /** Welche Welten einen eigenen Himmel haben: alle gewürfelten und Lumora. Die Weiße Ebene hat gar keinen. */
    public static boolean eigener(UniverseType typ) {
        return typ == UniverseType.LUMORA || !typ.einzigartig() && typ != UniverseType.WEISSE_EBENE;
    }

    // ------------------------------------------------------------------ Würfeln

    private static final int[] SONNEN = {0xFFFFFF, 0xFFF1D0, 0xFFD9A0, 0xFFB37A, 0xFF8E6A, 0xD6E6FF, 0xB4D0FF};
    private static final int[] MONDE = {0xFFFFFF, 0xFFFFFF, 0xFFE2C4, 0xCFE4FF, 0xE6CCFF, 0xC8F0D6, 0xFFC4C0};
    private static final int[] STERNE = {0xFFFFFF, 0xCFE0FF, 0xFFE8C8, 0xFFD0D8, 0xD8FFF0, 0xE6D0FF};
    private static final int[] BAENDER = {0xA8B8FF, 0xC9A8FF, 0xFFC0A8, 0x98E6E0, 0xFF9CC8, 0xD8E4B0};
    private static final int[] DAEMMERUNGEN = {0xFF7A3A, 0xFF5A78, 0xC86AFF, 0x6AC8FF, 0xFFB84A, 0x7AFFB0};
    private static final int[][] LICHTER = {{0x39FFA0, 0x8A6BFF}, {0x4AE8FF, 0xFF6AD8}, {0x9CFF5A, 0x2AD0C0}, {0xFF7A6A, 0xB04AFF}};

    private static float von(RandomSource r, double a, double b) {
        return (float) (a + (b - a) * r.nextDouble());
    }

    private static int aus(RandomSource r, int[] liste) {
        return liste[r.nextInt(liste.length)];
    }

    private static Himmelsbild wuerfeln(UniverseId id) {
        RandomSource r = RandomSource.create(UniverseId.mix(id.seed() ^ 0x48494D4D454CL));
        UniverseType t = id.type();
        Sonne sonne = new Sonne(von(r, 0.75, 1.45), aus(r, SONNEN));
        List<Mond> monde = new ArrayList<>();
        int zahl = r.nextInt(10) < 4 ? 1 : r.nextInt(3) < 2 ? 2 : 3;
        for (int i = 0; i < zahl; i++) monde.add(mond(r, i == 0));
        List<Planet> planeten = new ArrayList<>();
        if (r.nextInt(100) < 35) planeten.add(planet(r, von(r, 8, 17)));
        Polarlicht licht = r.nextInt(100) < 18 ? polarlicht(r, 0.75f, false) : null;
        Galaxie galaxie = null;
        Sterne sterne = new Sterne(1100 + r.nextInt(900), aus(r, STERNE), aus(r, STERNE), 4 + r.nextInt(4),
                r.nextInt(100) < 65 ? von(r, 0.45, 1) : 0, aus(r, BAENDER), von(r, 15, 75), von(r, 0, 360));
        int daemmerung = aus(r, DAEMMERUNGEN);
        ZweiteSonne zweite = null;
        Berge berge = null;

        switch (t) {
            case SCHROTT -> {
                // Zerbrochener Mond (M14-06); der Staub schluckt die meisten Sterne
                monde.clear();
                monde.add(new Mond(Mond.ZERBROCHEN, von(r, 15, 21), 0xFFFFFF, von(r, -25, 25), von(r, -22, 22), 0, 0));
                if (r.nextBoolean()) monde.add(mond(r, false));
                sterne = new Sterne(550, sterne.farbeA, sterne.farbeB, sterne.bilder, 0, sterne.bandFarbe, 0, 0);
                daemmerung = 0xD8742E;
            }
            case KRISTALL -> licht = polarlicht(r, 1f, true);
            case TOXISCH -> {
                sonne = new Sonne(sonne.groesse, r.nextBoolean() ? 0xE8FF9A : 0xFFF0A0);
                daemmerung = 0x9CE03A;
            }
            case NIEDRIGGRAVITATION -> {
                while (monde.size() < 3) monde.add(mond(r, false));
                planeten.clear();
                planeten.add(planet(r, von(r, 18, 27)));
            }
            case ZEITDILATATION -> {
                // Hier rasen die Monde über den Himmel
                for (int i = 1; i < monde.size(); i++) monde.set(i, rasend(r, monde.get(i)));
                monde.add(rasend(r, mond(r, false)));
            }
            case ORGANISCH -> {
                sonne = new Sonne(sonne.groesse, 0xFFC0A8);
                daemmerung = 0xFF4A62;
            }
            case HOCHGRAVITATION -> {
                // Der Nachbarplanet, der alles so schwer macht, hängt tief über dem Horizont
                planeten.clear();
                Planet p = planet(r, von(r, 32, 42));
                planeten.add(new Planet(p.bild, p.richtung, von(r, 14, 24), p.radius, p.farbe, p.kippen, p.drehzeit, null, p.trabanten));
            }
            case SPIEGEL -> {
                // Alles doppelt und gespiegelt
                List<Mond> doppelt = new ArrayList<>();
                for (Mond m : monde) {
                    Mond a = Math.abs(m.neigung) < 10 ? new Mond(m.bild, m.radius, m.farbe, m.drehung, 16, m.umlauf, m.versatz) : m;
                    doppelt.add(a);
                    doppelt.add(new Mond(a.bild, a.radius, a.farbe, a.drehung, -a.neigung, a.umlauf, a.versatz));
                }
                monde = doppelt;
                List<Planet> gespiegelt = new ArrayList<>(planeten);
                for (Planet p : planeten) gespiegelt.add(new Planet(p.bild, 360 - p.richtung, p.hoehe, p.radius, p.farbe, -p.kippen, p.drehzeit, p.ring, p.trabanten));
                planeten = gespiegelt;
            }
            case STEPPE -> {
                // Hoher, klarer Himmel: normale Sonne, viele Sterne, ringsum Schneeberge
                sonne = new Sonne(von(r, 0.85, 1.1), 0xFFF6DC);
                planeten.clear();
                sterne = new Sterne(2300, sterne.farbeA, sterne.farbeB, 8, von(r, 0.8, 1), sterne.bandFarbe, sterne.bandNeigung, sterne.bandDrehung);
                daemmerung = r.nextBoolean() ? 0xFF8A3A : 0xFF6E5A;
                berge = new Berge(r.nextInt(2), von(r, 0, 360), von(r, 0.85, 1.15));
            }
            case KLIPPEN -> {
                // blasse Sonne hinter ziehenden Wolken, in klaren Nächten oft Polarlicht
                sonne = new Sonne(von(r, 0.8, 1.0), 0xFFF3DA);
                planeten.clear();
                daemmerung = r.nextBoolean() ? 0xFF9A5A : 0xF08A78;
            }
            case DOPPELSONNEN_WUESTE -> {
                sonne = new Sonne(von(r, 1.75, 2.1), 0xFFD070);
                zweite = new ZweiteSonne(new Sonne(von(r, 0.5, 0.66), 0xE8F2FF), 18, 5, von(r, 26, 36) * (r.nextBoolean() ? 1 : -1), 0xA050E8);
                daemmerung = 0xFF7A1E;
                licht = null;
            }
            case LEERE -> {
                sonne = null;
                monde.clear();
                planeten.clear();
                licht = null;
                galaxie = new Galaxie(von(r, 0, 360), von(r, 34, 56), von(r, 46, 58), von(r, 46, 66));
                sterne = new Sterne(2600, sterne.farbeA, sterne.farbeB, 7, 0.5f, sterne.bandFarbe, sterne.bandNeigung, sterne.bandDrehung);
            }
            default -> {
            }
        }
        return new Himmelsbild(id, sonne, List.copyOf(monde), List.copyOf(planeten), sterne, licht, galaxie, daemmerung, zweite, berge);
    }

    /** Winkel der großen Sonne auf ihrer Bahn; {@code uhr} ist der Sonnenwinkel nach der Tageszeit. */
    public double sonnenWinkel(double uhr) {
        return zweite == null ? uhr : uhr + zweite.vor;
    }

    private static Mond mond(RandomSource r, boolean haupt) {
        int bild = r.nextInt(10) < 4 ? 0 : 1 + r.nextInt(3);
        if (haupt) return new Mond(bild, von(r, 6, 10), aus(r, MONDE), von(r, -30, 30), von(r, -25, 25), 0, 0);
        return new Mond(bild, von(r, 2.2, 6.5), aus(r, MONDE), von(r, -70, 70), von(r, -40, 40), von(r, 0.6, 2.4), von(r, 0, 360));
    }

    private static Mond rasend(RandomSource r, Mond m) {
        return new Mond(m.bild, m.radius, m.farbe, m.drehung, m.neigung, von(r, 0.06, 0.2), m.versatz);
    }

    private static Planet planet(RandomSource r, float radius) {
        int bild = r.nextInt(5);
        boolean gas = bild != 3;
        Ring ring = gas && r.nextInt(100) < 55 ? new Ring(r.nextInt(2), von(r, 1.3, 1.5), von(r, 1.9, 2.4), von(r, 12, 34)) : null;
        List<Trabant> trabanten = new ArrayList<>();
        for (int i = r.nextInt(3); i > 0; i--) {
            trabanten.add(new Trabant(r.nextInt(4), radius * von(r, 0.07, 0.15), von(r, 2.6, 3.8), von(r, 8, 25), von(r, 0, 360)));
        }
        return new Planet(bild, von(r, 0, 360), von(r, 24, 58), radius, 0xFFFFFF, von(r, -35, 35), von(r, 10, 30), ring, List.copyOf(trabanten));
    }

    private static Polarlicht polarlicht(RandomSource r, float staerke, boolean tags) {
        int[] f = LICHTER[r.nextInt(LICHTER.length)];
        return new Polarlicht(f[0], f[1], staerke, tags);
    }

    /** Lumora (M14-04): der Gasriese steht, wo er seit 12a steht, jetzt als echte Kugel mit Ring, Ringschatten und zwei Monden. */
    private static Himmelsbild lumora(UniverseId id) {
        Planet riese = new Planet(0, 105, 34, 27, 0xFFFFFF, -17, 14, new Ring(0, 1.38f, 2.18f, 15),
                List.of(new Trabant(2, 2.5f, 2.75f, 11, 200), new Trabant(1, 1.7f, 3.35f, 17, 40)));
        return new Himmelsbild(id, new Sonne(1, 0xFFF6E6), List.of(new Mond(0, 6.5f, 0xDCEBFF, 12, -18, 0, 0)), List.of(riese),
                new Sterne(1700, 0xCFE8FF, 0xE6CCFF, 7, 0.9f, 0x8FD8FF, 38, 60), null, null, 0xFF6A9C);
    }

    // ------------------------------------------------------------------ Bahnen

    /** Winkel auf der Bahn: 0 = höchster Stand, 180 = unter den Füßen. {@code sonnenwinkel} in Grad, {@code zeit} in Ticks. */
    public static double winkel(Mond m, double sonnenwinkel, double zeit) {
        double tage = zeit / 24000.0;
        // Hauptmond: am Tag 0 gegenüber der Sonne (Vollmond), dann jeden Tag ein Achtel weiter, wie die Phasen der Oberwelt
        if (m.umlauf == 0) return sonnenwinkel + 180 + 45 * tage;
        return m.versatz + 360 * tage / m.umlauf;
    }
}
