package dev.riftverse.universe;

import dev.riftverse.registry.ModBlocks;
import dev.riftverse.registry.ModHimmel;
import dev.riftverse.story.NameGen;
import dev.riftverse.universe.dichte.Dichtefeld;
import dev.riftverse.universe.dichte.Genom;
import dev.riftverse.universe.dichte.GenomBauplaene;
import dev.riftverse.universe.dichte.GenomBereiche;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.dichte.Merkmal;
import dev.riftverse.universe.dichte.Gelaende;
import dev.riftverse.universe.dichte.Regionskarte;
import dev.riftverse.universe.dichte.TestGelaende;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Alle Eigenschaften eines Universums – vollständig deterministisch aus seiner {@link UniverseId} abgeleitet.
 * Der {@link UniverseType} legt Physik, exklusive Ressource und Gefahr fest; innerhalb des Typs würfelt jedes
 * Universum Gelände, Gesteins-Palette und 1–3 {@link UniverseModifier Modifikatoren}.
 * <p>
 * gespeichert wird davon nichts außer Typ und Zelle: Wird ein Universum beim Aufräumen zurückgesetzt, entsteht
 * es aus demselben Seed wieder gleich.
 */
public final class UniverseProfile {

    // ------------------------------------------------------------------ Enums

    public enum Terrain {
        ROLLING("Hügelland"), TERRACED("Tafelberge"), CANYON("Schluchtenland"), SPIKES("Nadelfelsen"),
        ARCHIPELAGO("Seenplatte"), CRATERED("Kraterfeld"), HALDEN("Müllberge"),
        // Meilenstein 3 (immer hinten anhängen, die Gewichte zählen nach Position)
        SCHWEBEINSELN("Schwebeinseln"),
        // Meilenstein 4
        PLATTGEDRUECKT("Plattgedrückte Ebene"),
        // Meilenstein 5
        KERNE("Schwebende Kerne"),
        // Meilenstein 10 der neuen Universen: Bridge's Inn (Fluss, See, Hügel, flache Dorfplätze; siehe DorfPlan)
        DORFLAND("Dorfland"),
        // Meilenstein 11 der neuen Universen: Testgelände mit 3D-Dichte (schwebende Berge, Bögen, Überhänge)
        DICHTETEST("Dichte-Testgelände"),
        // Meilenstein 12
        LUMORA("Schwebende Lichtberge"),
        // Meilenstein 13
        MINEN("Tagebaugruben"),
        // Meilenstein 14a: die Weiße Ebene, überall gleich hoch
        EBENE("Nichts"),
        // Meilenstein 14b: Steppe und Doppelsonnen-Wüste (GenomGelaende)
        GRASLAND("Grasland"), DUENEN("Dünenmeer"),
        // Meilenstein 14d: Irische Klippenwelt (Klippenland)
        KLIPPEN("Klippeninseln");
        public final String label;
        Terrain(String label) { this.label = label; }
    }

    public enum Atmosphere {
        NORMAL("atembar"), TOXIC("giftig – ohne Helm Vergiftung");
        public final String label;
        Atmosphere(String label) { this.label = label; }
    }

    public enum Temperature {
        TEMPERATE("gemäßigt"), HOT("heiß"), COLD("eisig");
        public final String label;
        Temperature(String label) { this.label = label; }
    }

    public record Palette(String name, Block surface, Block under, Block stone, Block seabed) {}

    private static final Map<UniverseType, List<Palette>> PALETTES = Map.ofEntries(
            Map.entry(UniverseType.SCHROTT, List.of(
                    new Palette("Rostige Halde", Blocks.COARSE_DIRT, Blocks.DIRT, Blocks.TUFF, Blocks.GRAVEL),
                    new Palette("Aschehalde", Blocks.GRAVEL, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.GRAVEL),
                    new Palette("Ölschlamm", Blocks.MUD, Blocks.PACKED_MUD, Blocks.STONE, Blocks.MUD),
                    new Palette("Rostwüste", Blocks.RED_SAND, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.RED_SAND))),
            Map.entry(UniverseType.KRISTALL, List.of(
                    new Palette("Kalkglanz", Blocks.CALCITE, Blocks.CALCITE, Blocks.DEEPSLATE, Blocks.CALCITE),
                    new Palette("Tuffglas", Blocks.TUFF, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.GRAVEL),
                    new Palette("Basaltkristall", Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.DEEPSLATE, Blocks.SMOOTH_BASALT),
                    new Palette("Glassand", Blocks.SAND, Blocks.SANDSTONE, Blocks.DEEPSLATE, Blocks.SAND))),
            Map.entry(UniverseType.TOXISCH, List.of(
                    new Palette("Giftsumpf", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.MUD),
                    new Palette("Moderschlamm", Blocks.MUD, Blocks.PACKED_MUD, Blocks.DEEPSLATE, Blocks.CLAY),
                    new Palette("Myzelfäule", Blocks.MYCELIUM, Blocks.DIRT, Blocks.STONE, Blocks.MUD),
                    new Palette("Moosteppich", Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.DEEPSLATE, Blocks.MUD))),
            Map.entry(UniverseType.NIEDRIGGRAVITATION, List.of(
                    new Palette("Wolkenweide", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.GRAVEL),
                    new Palette("Kalkschollen", Blocks.CALCITE, Blocks.CALCITE, Blocks.STONE, Blocks.CALCITE),
                    new Palette("Mondgeröll", Blocks.ANDESITE, Blocks.ANDESITE, Blocks.TUFF, Blocks.GRAVEL),
                    new Palette("Moosinseln", Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.DEEPSLATE, Blocks.CLAY))),
            Map.entry(UniverseType.ZEITDILATATION, List.of(
                    new Palette("Zeitsandwüste", Blocks.SAND, Blocks.SANDSTONE, Blocks.STONE, Blocks.SAND),
                    new Palette("Uhrwerkwiese", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.GRAVEL),
                    new Palette("Violette Steppe", Blocks.PODZOL, Blocks.DIRT, Blocks.DEEPSLATE, Blocks.MUD),
                    new Palette("Bernsteinheide", Blocks.ROOTED_DIRT, Blocks.DIRT, Blocks.TUFF, Blocks.SAND))),
            Map.entry(UniverseType.ORGANISCH, List.of(
                    new Palette("Fleischsteppe", ModBlocks.BIOMASSE_BLOCK.get(), Blocks.NETHER_WART_BLOCK, Blocks.DRIPSTONE_BLOCK, Blocks.MUD),
                    new Palette("Pilzgewebe", Blocks.MYCELIUM, ModBlocks.BIOMASSE_BLOCK.get(), Blocks.DEEPSLATE, Blocks.MUD),
                    new Palette("Moosfleisch", Blocks.MOSS_BLOCK, ModBlocks.BIOMASSE_BLOCK.get(), Blocks.STONE, Blocks.CLAY),
                    new Palette("Wurzelgeflecht", Blocks.ROOTED_DIRT, Blocks.NETHER_WART_BLOCK, Blocks.DEEPSLATE, Blocks.MUD))),
            Map.entry(UniverseType.HOCHGRAVITATION, List.of(
                    new Palette("Basaltdecke", Blocks.SMOOTH_BASALT, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.GRAVEL),
                    new Palette("Schieferpanzer", Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.DEEPSLATE, Blocks.TUFF),
                    new Palette("Presstuff", Blocks.TUFF, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.GRAVEL),
                    new Palette("Schwerer Lehm", Blocks.PACKED_MUD, Blocks.MUD_BRICKS, Blocks.DEEPSLATE, Blocks.CLAY))),
            Map.entry(UniverseType.SPIEGEL, List.of(
                    new Palette("Quarzspiegel", Blocks.QUARTZ_BLOCK, Blocks.CALCITE, Blocks.STONE, Blocks.SAND),
                    new Palette("Silberwiese", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.DIORITE, Blocks.GRAVEL),
                    new Palette("Glasschnee", Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.STONE, Blocks.ICE),
                    new Palette("Kalkspiegel", Blocks.CALCITE, Blocks.SMOOTH_STONE, Blocks.DEEPSLATE, Blocks.CALCITE))),
            Map.entry(UniverseType.LEERE, List.of(
                    new Palette("Sternenstaub", ModBlocks.LEERSTEIN.get(), ModBlocks.LEERSTEIN.get(), ModBlocks.LEERSTEIN.get(), ModBlocks.LEERSTEIN.get()),
                    new Palette("Obsidiankern", ModBlocks.LEERSTEIN.get(), Blocks.OBSIDIAN, ModBlocks.LEERSTEIN.get(), Blocks.OBSIDIAN))),
            Map.entry(UniverseType.MAGISCHES_DORF, List.of(
                    new Palette("Blütenwiese", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.SAND))),
            // Dichte-Testwelt: die Farben kommen aus den Regionen (TestGelaende), die Palette liefert Gestein und Seegrund
            Map.entry(UniverseType.TEST_DICHTE, List.of(
                    new Palette("Prüfgestein", Blocks.WHITE_CONCRETE, Blocks.WHITE_TERRACOTTA, Blocks.STONE, Blocks.SAND))),
            // Lumora: die Böden kommen aus den Regionen (LumoraGelaende), die Palette liefert Gestein und Seegrund
            Map.entry(UniverseType.LUMORA, List.of(
                    new Palette("Lichtwald", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.CLAY))),
            // Verlassene Minen: Böden und Gesteinsschichten kommen aus MinenGelaende
            Map.entry(UniverseType.VERLASSENE_MINEN, List.of(
                    new Palette("Rostland", Blocks.COARSE_DIRT, Blocks.PACKED_MUD, Blocks.STONE, Blocks.GRAVEL))),
            Map.entry(UniverseType.WEISSE_EBENE, List.of(
                    new Palette("Weiß", ModHimmel.LEERGRUND.get(), ModHimmel.LEERGRUND.get(), ModHimmel.LEERGRUND.get(), ModHimmel.LEERGRUND.get()))),
            Map.entry(UniverseType.STEPPE, List.of(
                    new Palette("Goldgras", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.GRAVEL))),
            Map.entry(UniverseType.KLIPPEN, List.of(
                    new Palette("Klippengras", Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.GRAVEL))),
            // Doppelsonnen-Wüste: Der Sand liegt tief, die Streifen der Tafelberge kommen aus GenomGelaende
            Map.entry(UniverseType.DOPPELSONNEN_WUESTE, List.of(
                    new Palette("Sandmeer", Blocks.SAND, Blocks.SAND, Blocks.SANDSTONE, Blocks.SAND),
                    new Palette("Rote Dünen", Blocks.RED_SAND, Blocks.RED_SAND, Blocks.RED_SANDSTONE, Blocks.RED_SAND))));

    // ------------------------------------------------------------------ Cache

    private static final Map<UniverseId, UniverseProfile> CACHE = new ConcurrentHashMap<>();

    /** Beim Serverstart: Profile einer vorher geöffneten Welt vergessen (gezüchtete hängen von deren Bauplänen ab). */
    public static void cacheLeeren() {
        CACHE.clear();
    }

    public static UniverseProfile get(UniverseId id) {
        UniverseProfile p = CACHE.get(id);
        if (p == null) {
            if (CACHE.size() > 256) CACHE.clear();
            p = new UniverseProfile(id);
            CACHE.put(id, p);
        }
        return p;
    }

    // ------------------------------------------------------------------ Felder

    public final UniverseId id;
    public final UniverseType type;
    /**
     * Wonach das Universum aussieht und welche Gefahren es hat (Gelände, Gestein, Deko, Biom). Bei allen Typen außer
     * den gezüchteten Universen ist das der Typ selbst.
     */
    public final UniverseType look;
    /** Woher die exklusiven Erze kommen; bei gezüchteten Universen frei gewählt. */
    public final UniverseType rohstoff;
    /** Umweltgefahren der Landschaft; nur gezüchtete Universen lassen sich ohne züchten. */
    public final boolean gefahren;
    /** Festes Profil, falls einzigartig, sonst null. */
    @Nullable
    public final Einzigartig einzigartig;
    /** Bauplan, falls gezüchtet, sonst null. */
    @Nullable
    public final Zucht zucht;
    public final long seed;
    public final String name;
    public final List<UniverseModifier> modifiers;
    public final Terrain terrain;
    public final Palette palette;
    public final Atmosphere atmosphere;
    public final Temperature temperature;
    public final double gravity;
    public final double oreRichness;
    public final int danger;
    public final int biomeRoll;
    public final boolean caves;
    public final int fluidLevel;
    /** Anteil der Oberfläche mit Deko (Kristallnadeln, tote Bäume, Wracks). */
    public final float featureDensity;
    public final float plantDensity;
    /** Das Genom (Meilenstein 11b), oder null für Story- und Testwelten. */
    @Nullable
    public final Genom genom;
    /** Raster der schwebenden Kerne in der Leeren Welt (Weite bestimmt den Abstand). */
    public final int kernRaster;
    /** Anteil der Kerne mit Nullmaterie in der Leeren Welt (Typ-Deko). */
    private final double nullkernAnteil;

    private final double base, amplitude, frequency;
    /** Hochgravitation: Krater flacher. */
    private final double amplitudeScale;
    private final double stepHeight, spikeHeight, canyonDepth, craterDensity, haldenHeight;
    private final SimplexNoise heightNoise, detailNoise, featureNoise, fieldNoise;
    private final ImprovedNoise caveNoise, oreNoise;

    private UniverseProfile(UniverseId id) {
        this.id = id;
        this.type = id.type();
        this.seed = id.seed();
        RandomSource r = RandomSource.create(seed);

        this.zucht = type == UniverseType.GEZUECHTET ? Zucht.of(id) : null;
        // Einzigartige Universen haben ein festes Profil: Vorlage für Gelände und Erze, keine Modifikatoren
        this.einzigartig = Einzigartig.of(type);
        this.look = zucht != null ? zucht.landschaft() : einzigartig != null ? einzigartig.vorlage() : type;
        this.rohstoff = zucht != null ? zucht.rohstoff() : einzigartig != null ? einzigartig.vorlage() : type;
        this.gefahren = zucht == null || zucht.gefahren();
        this.name = einzigartig != null ? einzigartig.name() : NameGen.universeName(r);
        List<UniverseModifier> wurf = einzigartig != null || type == UniverseType.WEISSE_EBENE ? List.of() : UniverseModifier.roll(r);
        // Eine Steppe ohne Tiere wäre keine: Dort steht statt „Keine Tiere“ der nächste freie Modifikator (M14-16)
        if ((type == UniverseType.STEPPE || type == UniverseType.KLIPPEN) && wurf.contains(UniverseModifier.KEINE_TIERE)) {
            List<UniverseModifier> neu = new java.util.ArrayList<>(wurf);
            for (UniverseModifier m : new UniverseModifier[]{UniverseModifier.DOPPELTE_ERZE, UniverseModifier.SUPRALEITEND, UniverseModifier.LEUCHTEN}) {
                if (neu.contains(m)) continue;
                neu.set(neu.indexOf(UniverseModifier.KEINE_TIERE), m);
                break;
            }
            wurf = List.copyOf(neu);
        }
        this.modifiers = wurf;
        // Meilenstein 11b: das Genom, eigener Würfelstrom; gezüchtete Universen nehmen ihren Bauplan
        UniverseType genomTyp = zucht != null ? zucht.landschaft() : type;
        this.genom = einzigartig != null ? null
                : Genom.wuerfeln(genomTyp, seed, zucht != null ? GenomBauplaene.get(id) : null);
        this.gravity = zucht != null ? zucht.gravity() : type.gravity();
        this.atmosphere = look == UniverseType.TOXISCH && gefahren ? Atmosphere.TOXIC : Atmosphere.NORMAL;
        this.temperature = Temperature.TEMPERATE;

        Terrain gewuerfelt = switch (look) {
            case SCHROTT -> weighted(r, Terrain.values(), 15, 0, 0, 0, 0, 25, 60);
            case KRISTALL -> weighted(r, Terrain.values(), 30, 15, 20, 35, 0, 0, 0);
            case TOXISCH -> weighted(r, Terrain.values(), 35, 0, 15, 0, 35, 15, 0);
            case NIEDRIGGRAVITATION -> weighted(r, Terrain.values(), 0, 0, 0, 0, 0, 0, 0, 1);
            case ZEITDILATATION -> weighted(r, Terrain.values(), 40, 25, 15, 0, 10, 10, 0);
            case ORGANISCH -> weighted(r, Terrain.values(), 45, 0, 15, 10, 30, 0, 0);
            case HOCHGRAVITATION -> weighted(r, Terrain.values(), 0, 0, 0, 0, 0, 30, 0, 0, 70);
            case SPIEGEL -> weighted(r, Terrain.values(), 35, 20, 20, 15, 10, 0, 0);
            case LEERE, GEZUECHTET, TEST_EINZIGARTIG -> Terrain.KERNE;
            case MAGISCHES_DORF -> Terrain.DORFLAND;
            case TEST_DICHTE -> Terrain.DICHTETEST;
            case LUMORA -> Terrain.LUMORA;
            case VERLASSENE_MINEN -> Terrain.MINEN;
            case WEISSE_EBENE -> Terrain.EBENE;
            case STEPPE -> Terrain.GRASLAND;
            case DOPPELSONNEN_WUESTE -> Terrain.DUENEN;
            case KLIPPEN -> Terrain.KLIPPEN;
        };
        this.terrain = einzigartig != null ? einzigartig.terrain() : gewuerfelt;
        List<Palette> palettes = PALETTES.get(look);
        int paletteRoll = r.nextInt(palettes.size());
        this.palette = palettes.get(einzigartig != null ? Math.floorMod(einzigartig.palette(), palettes.size()) : paletteRoll);
        float featureAlt = switch (look) {
            case SCHROTT -> 0.15f + r.nextFloat() * 0.2f;
            case KRISTALL -> 0.006f + r.nextFloat() * 0.012f;
            case TOXISCH -> 0.004f + r.nextFloat() * 0.012f;
            case NIEDRIGGRAVITATION -> 0.004f + r.nextFloat() * 0.008f;
            case ZEITDILATATION -> 0.003f + r.nextFloat() * 0.006f;
            case ORGANISCH -> 0.006f + r.nextFloat() * 0.01f;
            case HOCHGRAVITATION -> 0.004f + r.nextFloat() * 0.006f;
            case SPIEGEL -> 0.004f + r.nextFloat() * 0.008f;
            case LEERE, GEZUECHTET, TEST_EINZIGARTIG -> 0.3f + r.nextFloat() * 0.15f;   // Anteil der Raster-Felder mit einem Kern
            case MAGISCHES_DORF -> 0.012f;   // Funkelbäume
            case TEST_DICHTE, LUMORA, VERLASSENE_MINEN, WEISSE_EBENE, STEPPE, DOPPELSONNEN_WUESTE, KLIPPEN -> 0f;
        };
        float plantAlt = switch (look) {
            case SCHROTT -> 0.01f + r.nextFloat() * 0.03f;
            case KRISTALL -> 0.02f + r.nextFloat() * 0.05f;
            case TOXISCH -> 0.08f + r.nextFloat() * 0.2f;
            case NIEDRIGGRAVITATION -> 0.05f + r.nextFloat() * 0.1f;
            case ZEITDILATATION -> 0.1f + r.nextFloat() * 0.2f;
            case ORGANISCH -> 0.03f + r.nextFloat() * 0.05f;
            case HOCHGRAVITATION -> 0.005f + r.nextFloat() * 0.02f;
            case SPIEGEL -> 0.06f + r.nextFloat() * 0.12f;
            case LEERE, GEZUECHTET, TEST_EINZIGARTIG -> 0f;
            case MAGISCHES_DORF -> 0.42f;   // kunterbunt: fast überall Blumen
            case WEISSE_EBENE, STEPPE, DOPPELSONNEN_WUESTE, KLIPPEN -> 0f;
            case VERLASSENE_MINEN -> 0f;    // die Minen gestalten sich selbst (MinenBau)
            case TEST_DICHTE -> 0.05f;      // Kerzen in den Regionsfarben
            case LUMORA -> 0.5f;            // Lumora pflanzt selbst (LumoraBau), das ist nur der Grundwert
        };

        if (genom != null) {
            // Vegetation und Typ-Deko als Faktor auf die bisherige Dichte des Typs (M11b-05)
            this.featureDensity = look == UniverseType.LEERE ? (float) (0.12 + 0.6 * genom.w(Merkmal.SCHWEBENDES))
                    : (float) (FEATURE_MAX.getOrDefault(look, 0.01) * genom.w(Merkmal.TYPDEKO));
            this.plantDensity = (float) (PLANT_MAX.getOrDefault(look, 0.1) * genom.w(Merkmal.VEGETATION));
        } else {
            this.featureDensity = featureAlt;
            this.plantDensity = plantAlt;
        }
        this.kernRaster = genom != null && look == UniverseType.LEERE ? 28 + (int) Math.round(24 * genom.w(Merkmal.WEITE)) : 40;
        this.nullkernAnteil = genom != null && look == UniverseType.LEERE ? 0.06 + 0.5 * genom.w(Merkmal.TYPDEKO) : 40 / 256.0;

        double richness = Mth.clamp(0.5 + r.nextGaussian() * 0.25, 0.1, 1.0);
        if (genom != null) richness = 0.08 + 1.0 * genom.w(Merkmal.ROHSTOFFE);
        this.oreRichness = modifiers.contains(UniverseModifier.DOPPELTE_ERZE) ? Math.min(2.0, richness * 2.0) : richness;
        this.danger = 1 + r.nextInt(5);
        this.biomeRoll = r.nextInt(1 << 20);
        boolean hoehlenWurf = r.nextFloat() < 0.75f;
        this.caves = genom != null ? genom.w(Merkmal.HOEHLEN) > 0.01 && look != UniverseType.LEERE
                : look == UniverseType.LUMORA
                || hoehlenWurf && look != UniverseType.LEERE && look != UniverseType.MAGISCHES_DORF && look != UniverseType.TEST_DICHTE
                && look != UniverseType.VERLASSENE_MINEN;   // die Minen haben ihre eigenen Stollen und den Schlund
        this.hoehlen = genom != null ? genom.w(Merkmal.HOEHLEN) : 0.35;

        // Schwebeinseln haben keine Seen: unter ihnen ist nur das Nichts
        // Verlassene Minen: das Wasser liegt in jeder Grube anders hoch, MinenBau füllt es ein
        boolean dry = look == UniverseType.VERLASSENE_MINEN || look == UniverseType.WEISSE_EBENE || look == UniverseType.DOPPELSONNEN_WUESTE || palette.surface() == Blocks.RED_SAND || look == UniverseType.NIEDRIGGRAVITATION || look == UniverseType.LEERE;
        int fluidAlt = dry ? Integer.MIN_VALUE : terrain == Terrain.DORFLAND ? dev.riftverse.dorf.DorfPlan.WASSER
                : terrain == Terrain.DICHTETEST ? 58
                : terrain == Terrain.LUMORA ? dev.riftverse.universe.lumora.LumoraGelaende.WASSER
                : (terrain == Terrain.ARCHIPELAGO ? 63 : 50 + r.nextInt(18));

        switch (terrain) {
            case ROLLING -> { base = 66 + r.nextInt(20); amplitude = 10 + r.nextInt(30); frequency = 1.0 / (90 + r.nextInt(130)); }
            case TERRACED -> { base = 70 + r.nextInt(20); amplitude = 25 + r.nextInt(35); frequency = 1.0 / (120 + r.nextInt(120)); }
            case CANYON -> { base = 82 + r.nextInt(18); amplitude = 12 + r.nextInt(20); frequency = 1.0 / (140 + r.nextInt(100)); }
            case SPIKES -> { base = 68 + r.nextInt(14); amplitude = 8 + r.nextInt(16); frequency = 1.0 / (100 + r.nextInt(100)); }
            case ARCHIPELAGO -> { base = 52; amplitude = 18 + r.nextInt(14); frequency = 1.0 / (120 + r.nextInt(100)); }
            case CRATERED -> { base = 70 + r.nextInt(16); amplitude = 4 + r.nextInt(9); frequency = 1.0 / (160 + r.nextInt(120)); }
            case SCHWEBEINSELN -> { base = 96 + r.nextInt(24); amplitude = 26 + r.nextInt(26); frequency = 1.0 / (70 + r.nextInt(50)); }
            // Hochgravitation: Die Schwerkraft drückt alles flach, Stufen von höchstens einem Block
            case PLATTGEDRUECKT -> { base = 64 + r.nextInt(8); amplitude = 3 + r.nextInt(4); frequency = 1.0 / (200 + r.nextInt(120)); }
            default -> { base = 66 + r.nextInt(10); amplitude = 6 + r.nextInt(10); frequency = 1.0 / (110 + r.nextInt(90)); }
        }
        if (look == UniverseType.HOCHGRAVITATION && terrain == Terrain.CRATERED) {
            // auch die Krater der Hochgravitationswelt sind flach gedrückt
            this.amplitudeScale = 0.4;
        } else {
            this.amplitudeScale = 1.0;
        }
        this.stepHeight = 5 + r.nextInt(8);
        this.spikeHeight = 30 + r.nextInt(45);
        this.canyonDepth = 25 + r.nextInt(30);
        this.craterDensity = 0.2 + r.nextDouble() * 0.4;
        this.haldenHeight = 18 + r.nextInt(28);

        this.heightNoise = new SimplexNoise(r);
        this.detailNoise = new SimplexNoise(r);
        this.featureNoise = new SimplexNoise(r);
        this.fieldNoise = new SimplexNoise(r);
        this.caveNoise = new ImprovedNoise(r);
        this.oreNoise = new ImprovedNoise(r);

        // Meilenstein 11: Gelände mit 3D-Dichte und Regionskarte (eigene Seeds, damit der Würfelstrom oben gleich bleibt)
        if (terrain == Terrain.LUMORA) {
            // Meilenstein 12: feste Karte; sechs Bodenregionen, der Kronenwald (Art 0) in der Mitte und um die Ankunft
            int mx = id.mitteX(), mz = id.mitteZ();
            this.regionen = new Regionskarte(0x4C554D52454749L, 420, 6, 45, 0.3).anker(mx + dev.riftverse.universe.lumora.LumoraGelaende.ANKUNFT_DX, mz + dev.riftverse.universe.lumora.LumoraGelaende.ANKUNFT_DZ);
            this.gelaende = new dev.riftverse.universe.lumora.LumoraGelaende(id.cellX(), id.cellZ(), regionen);
            this.fluidLevel = fluidAlt;
        } else if (terrain == Terrain.MINEN) {
            // Meilenstein 13: feste Karte; vier Gegenden, der Grubenrand (Art 0) in der Mitte
            this.regionen = new Regionskarte(0x4D494E52454749L, 520, dev.riftverse.universe.minen.MinenGelaende.Region.KARTE, 40, 0.35)
                    .anker(id.mitteX(), id.mitteZ());
            this.gelaende = new dev.riftverse.universe.minen.MinenGelaende(id.cellX(), id.cellZ(), regionen);
            this.fluidLevel = fluidAlt;
        } else if (terrain == Terrain.DICHTETEST) {
            this.regionen = new Regionskarte(seed ^ 0x5245474B41525445L, 256, TestGelaende.ARTEN, 16);
            this.gelaende = new TestGelaende(seed, id.cellX(), id.cellZ(), regionen);
            this.fluidLevel = fluidAlt;
        } else if (genom != null && terrain != Terrain.KERNE && terrain != Terrain.EBENE) {
            // Meilenstein 11b: alle Grundformen als 3D-Dichte, eingestellt durch das Genom
            int arten = 1 + (int) Math.round(genom.w(Merkmal.REGIONSVIELFALT) * 5);
            int groesse = 280 + (int) Math.round(320 * genom.w(Merkmal.WEITE));
            this.regionen = new Regionskarte(seed ^ 0x52454749304EL, groesse, arten, 16, 0.45)
                    .anker(id.mitteX(), id.mitteZ());
            Terrain[] formen = new Terrain[arten];
            Palette[] pal = new Palette[arten];
            for (int i = 0; i < arten; i++) {
                RandomSource ri = RandomSource.create(UniverseId.mix(seed ^ (0x464F524DL + i * 0x9E37L)));
                formen[i] = i == 0 ? terrain : grundform(look, ri);
                // Der Sand hat in der ganzen Wüste eine Farbe
                pal[i] = look == UniverseType.DOPPELSONNEN_WUESTE ? palette : palettes.get(Math.floorMod(paletteRoll + i, palettes.size()));
            }
            GenomGelaende gg = new GenomGelaende(look, genom, seed, id.cellX(), id.cellZ(), regionen, formen, pal);
            this.gelaende = gg;
            // Wasser: Anteil der Fläche unter dem Spiegel; die Seenplatte nimmt das Maximum ihres Bereichs,
            // die Schwebeinseln behalten ihr Nichts
            double wasser = genom.w(Merkmal.WASSER);
            if (terrain == Terrain.ARCHIPELAGO) {
                GenomBereiche.Bereich[] b = GenomBereiche.fuer(zucht != null ? zucht.landschaft() : type);
                if (b != null) wasser = Math.max(wasser, 0.8 * b[Merkmal.WASSER.ordinal()].bis());
            }
            this.fluidLevel = look == UniverseType.NIEDRIGGRAVITATION || look == UniverseType.DOPPELSONNEN_WUESTE ? Integer.MIN_VALUE
                    : look == UniverseType.STEPPE || look == UniverseType.KLIPPEN ? gg.flussSpiegel()
                    : gg.wasserspiegel(Math.pow(wasser, 1.5) * 0.75);
            gg.wasserSetzen(this.fluidLevel);
        } else {
            this.regionen = null;
            this.gelaende = null;
            this.fluidLevel = fluidAlt;
        }
    }

    /** Wie dicht Pflanzen und Typ-Deko bei Vegetation bzw. Typ-Deko „sehr stark“ stehen (bisheriges Maximum × 1,25). */
    private static final Map<UniverseType, Double> PLANT_MAX = Map.of(
            UniverseType.SCHROTT, 0.05, UniverseType.KRISTALL, 0.09, UniverseType.TOXISCH, 0.35,
            UniverseType.NIEDRIGGRAVITATION, 0.19, UniverseType.ZEITDILATATION, 0.38, UniverseType.ORGANISCH, 0.1,
            UniverseType.HOCHGRAVITATION, 0.03, UniverseType.SPIEGEL, 0.22);
    private static final Map<UniverseType, Double> FEATURE_MAX = Map.of(
            UniverseType.SCHROTT, 0.44, UniverseType.KRISTALL, 0.024, UniverseType.TOXISCH, 0.02,
            UniverseType.NIEDRIGGRAVITATION, 0.015, UniverseType.ZEITDILATATION, 0.012, UniverseType.ORGANISCH, 0.02,
            UniverseType.HOCHGRAVITATION, 0.013, UniverseType.SPIEGEL, 0.015);

    /** Grundform einer weiteren Regionsart, mit denselben Gewichten wie die Grundform des Universums. */
    private static Terrain grundform(UniverseType look, RandomSource r) {
        return switch (look) {
            case SCHROTT -> weighted(r, Terrain.values(), 15, 0, 0, 0, 0, 25, 60);
            case KRISTALL -> weighted(r, Terrain.values(), 30, 15, 20, 35, 0, 0, 0);
            case TOXISCH -> weighted(r, Terrain.values(), 35, 0, 15, 0, 35, 15, 0);
            case NIEDRIGGRAVITATION -> Terrain.SCHWEBEINSELN;
            case ZEITDILATATION -> weighted(r, Terrain.values(), 40, 25, 15, 0, 10, 10, 0);
            case ORGANISCH -> weighted(r, Terrain.values(), 45, 0, 15, 10, 30, 0, 0);
            case HOCHGRAVITATION -> weighted(r, Terrain.values(), 0, 0, 0, 0, 0, 30, 0, 0, 70);
            case SPIEGEL -> weighted(r, Terrain.values(), 35, 20, 20, 15, 10, 0, 0);
            case STEPPE -> Terrain.GRASLAND;
            case DOPPELSONNEN_WUESTE -> Terrain.DUENEN;
            case KLIPPEN -> Terrain.KLIPPEN;
            default -> Terrain.ROLLING;
        };
    }

    /** Gelände mit 3D-Dichte, oder null für den alten Weg über die Höhenkarte ({@link #column}). */
    @Nullable
    public final Gelaende gelaende;
    /** Regionskarte für Welten mit mehreren Regionen, sonst null. */
    @Nullable
    public final Regionskarte regionen;
    @Nullable
    private volatile Dichtefeld dichtefeld;

    /** Die 3D-Dichte dieses Universums; nur aufrufen, wenn {@link #gelaende} gesetzt ist. */
    public Dichtefeld dichtefeld() {
        Dichtefeld d = dichtefeld;
        if (d == null) {
            synchronized (this) {
                if (dichtefeld == null) dichtefeld = new Dichtefeld(gelaende, type.minY(), type.height());
                d = dichtefeld;
            }
        }
        return d;
    }

    @Nullable
    private volatile dev.riftverse.dorf.DorfPlan dorfPlan;

    /** Bridge's Inn: Lage von Fluss, See, Hügel und Dörfern (nur für {@link Terrain#DORFLAND}). */
    public dev.riftverse.dorf.DorfPlan dorfPlan() {
        dev.riftverse.dorf.DorfPlan d = dorfPlan;
        if (d == null) {
            synchronized (this) {
                if (dorfPlan == null) dorfPlan = new dev.riftverse.dorf.DorfPlan(this);
                d = dorfPlan;
            }
        }
        return d;
    }

    /** Glattes Höhenrauschen –1..1 (für das Dorfland). */
    public double sanft(double x, double z) {
        return fbm(heightNoise, x / 260.0, z / 260.0, 4) + 0.12 * fbm(detailNoise, x / 30.0, z / 30.0, 2);
    }

    /** Zweites Rauschen –1..1 für Blumenfelder und Wälder. */
    public double feld(double x, double z) {
        return fbm(fieldNoise, x, z, 2);
    }

    public boolean has(UniverseModifier modifier) {
        return modifiers.contains(modifier);
    }

    // ------------------------------------------------------------------ Auswahl-Helfer

    private static <T> T weighted(RandomSource r, T[] values, int... weights) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = r.nextInt(Math.max(1, total));
        for (int i = 0; i < weights.length && i < values.length; i++) {
            roll -= weights[i];
            if (roll < 0) return values[i];
        }
        return values[0];
    }

    // ------------------------------------------------------------------ Gelände

    private static double fbm(SimplexNoise n, double x, double z, int octaves) {
        double sum = 0, amp = 1, freq = 1, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += n.getValue(x * freq, z * freq) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.0;
        }
        return sum / norm;
    }

    /**
     * Berechnet die Landsäule an (x, z).
     * @param out out[0] = unterster fester Block, out[1] = oberster fester Block
     * @return false, wenn hier kein Land ist (Leere)
     */
    public boolean column(int x, int z, int[] out) {
        if (look == UniverseType.SPIEGEL) {
            // Spiegelwelt: Das Gelände ist an der Mittelachse des Universums gespiegelt
            int axis = id.mitteX();
            if (x > axis) x = 2 * axis - x;
        }
        double n = fbm(heightNoise, x * frequency, z * frequency, 4);
        double detail = fbm(detailNoise, x / 24.0, z / 24.0, 2) * 2.0;
        int minY = -64;
        double h;
        switch (terrain) {
            case TERRACED -> {
                h = base + amplitude * n;
                h = Math.floor(h / stepHeight) * stepHeight + Math.max(0, detail * 0.5);
            }
            case CANYON -> {
                h = base + amplitude * n + detail;
                double ridge = Math.abs(featureNoise.getValue(x * frequency * 0.7, z * frequency * 0.7));
                if (ridge < 0.09) h -= (1.0 - ridge / 0.09) * canyonDepth;
            }
            case SPIKES -> {
                h = base + amplitude * n + detail;
                double s = featureNoise.getValue(x * 0.045, z * 0.045);
                if (s > 0.55) {
                    double k = (s - 0.55) / 0.45;
                    h += k * k * spikeHeight;
                }
            }
            case ARCHIPELAGO -> h = base + amplitude * (n + 0.1) + detail;
            case CRATERED -> h = base + (amplitude * n + craters(x, z)) * amplitudeScale + detail * 0.5 * amplitudeScale;
            case PLATTGEDRUECKT -> h = base + amplitude * n + Math.round(detail * 0.25);
            case HALDEN -> {
                double m = Math.max(0, halde(x, z));
                h = base + amplitude * n + m * m * haldenHeight + detail;
            }
            case SCHWEBEINSELN -> {
                return island(x, z, n, detail, out);
            }
            case KERNE -> {
                return core(x, z, out);
            }
            case EBENE -> {
                out[0] = minY;
                out[1] = dev.riftverse.weiss.WeisseEbene.BODEN;
                return true;
            }
            case DORFLAND -> {
                out[0] = minY;
                out[1] = dorfPlan().hoehe(x, z);
                return true;
            }
            default -> h = base + amplitude * n + detail;
        }
        out[0] = minY;
        out[1] = Mth.clamp((int) h, minY + 6, 300);
        return true;
    }

    /**
     * Schwebeinseln der Niedriggravitationswelt: Inseln in verschiedenen Höhen über dem Nichts, unten spitz
     * zulaufend. Um die Zellmitte liegt immer eine große Heimatinsel, auf der die Rifts landen.
     */
    private boolean island(int x, int z, double n, double detail, int[] out) {
        double m = fbm(featureNoise, x * frequency * 1.3, z * frequency * 1.3, 3);
        double cx = x - id.mitteX(), cz = z - id.mitteZ();
        double home = Math.max(0, 1.0 - Math.sqrt(cx * cx + cz * cz) / 190.0);
        m = Math.max(m, home * 1.4 - 0.3);
        if (m < 0.08) return false;
        double k = Math.min(1.0, (m - 0.08) / 0.6);
        double layer = fbm(fieldNoise, x / 400.0, z / 400.0, 2) * 40 * (1.0 - home);
        int top = (int) (base + layer + amplitude * 0.25 * n + k * 6 + detail);
        int depth = (int) (3 + k * k * 34 + Math.abs(detail) * 2);
        out[0] = Mth.clamp(top - depth, -60, 300);
        out[1] = Mth.clamp(top, out[0] + 1, 300);
        return true;
    }

    // ------------------------------------------------------------------ Leere Welt

    /** Raster der schwebenden Kerne in der Leeren Welt ohne Genom; mit Genom siehe {@link #kernRaster}. */
    public static final int KERN_RASTER = 40;
    /** Um die Zellmitte schwebt der große Ankunftskern; im Umkreis davon gibt es keine anderen Kerne. */
    public static final int ANKUNFT_RADIUS = 14, ANKUNFT_Y = 80;

    /**
     * Ein schwebender Kern der Leeren Welt.
     * @param nullkern ob er Nullmaterie trägt (dann mit Kammer und Wächter-Spawner in der Mitte)
     */
    public record Kern(int x, int y, int z, int radius, boolean nullkern) {}

    /** Kern im Rasterfeld (gx, gz), oder null. Mitte immer mindestens 2 Blöcke vom Chunkrand (Kammer passt in einen Chunk). */
    @Nullable
    public Kern kernIn(int gx, int gz) {
        int cx = id.mitteX(), cz = id.mitteZ();
        long h = UniverseId.mix(seed ^ ((long) gx * 0x632BE59BD9B4E019L) ^ ((long) gz * 0x85157AF5L) ^ 0x4B45524EL);
        if ((h & 0xFFFF) / 65535.0 > featureDensity) return null;
        int frei = Math.max(4, kernRaster - 24);
        int x = gx * kernRaster + 11 + (int) (((h >>> 16) & 15) * frei / 16);
        int z = gz * kernRaster + 11 + (int) (((h >>> 20) & 15) * frei / 16);
        if ((x & 15) < 2) x += 2;
        if ((x & 15) > 13) x -= 2;
        if ((z & 15) < 2) z += 2;
        if ((z & 15) > 13) z -= 2;
        double dx = x - cx, dz = z - cz;
        if (dx * dx + dz * dz < 44 * 44) return null;
        int radius = 4 + (int) ((h >>> 24) % 6);
        int y = 40 + (int) ((h >>> 32) % 120);
        boolean nullkern = look == UniverseType.LEERE && radius >= 6 && ((h >>> 40) & 0xFF) < nullkernAnteil * 256;
        return new Kern(x, y, z, radius, nullkern);
    }

    /** Ein schwebender Kern: unten tief und rund, oben flach abgeplattet. Um die Zellmitte liegt der Ankunftskern. */
    private boolean core(int x, int z, int[] out) {
        int cx = id.mitteX(), cz = id.mitteZ();
        double rough = fbm(detailNoise, x / 9.0, z / 9.0, 2);
        double dh = Math.sqrt((double) (x - cx) * (x - cx) + (double) (z - cz) * (z - cz));
        if (dh < ANKUNFT_RADIUS) {
            double k = Math.sqrt(ANKUNFT_RADIUS * ANKUNFT_RADIUS - dh * dh);
            out[0] = (int) (ANKUNFT_Y - k * 1.1 + rough * 2);
            out[1] = (int) (ANKUNFT_Y + Math.min(3, k * 0.25) + rough);
            return true;
        }
        int gx = Math.floorDiv(x, kernRaster), gz = Math.floorDiv(z, kernRaster);
        Kern k = kernIn(gx, gz);
        if (k == null) return false;
        double d = Math.sqrt((double) (x - k.x()) * (x - k.x()) + (double) (z - k.z()) * (z - k.z()));
        double r = k.radius() + rough * 1.2;
        if (d >= r) return false;
        double s = Math.sqrt(r * r - d * d);
        out[0] = (int) Math.floor(k.y() - s);
        out[1] = (int) Math.ceil(k.y() + s * 0.55);
        if (out[1] <= out[0]) out[1] = out[0] + 1;
        return true;
    }

    /** Müllberge der Schrottwelt: -1..1, über 0 liegt eine Halde. */
    public double halde(int x, int z) {
        return fbm(featureNoise, x * frequency * 1.8, z * frequency * 1.8, 3) * 1.4;
    }

    /** Wrackfelder der Schrottwelt: dort liegen viele Wracks mit Xenit-Erz. */
    public boolean wreckField(int x, int z) {
        return fieldNoise.getValue(x / 260.0, z / 260.0) > 0.35;
    }

    private double craters(int x, int z) {
        final int grid = 56;
        int gx = Math.floorDiv(x, grid), gz = Math.floorDiv(z, grid);
        double h = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long cx = gx + dx, cz = gz + dz;
                long hs = UniverseId.mix(seed ^ (cx * 0x632BE59BD9B4E019L) ^ (cz * 0x85157AF5L));
                double p = (hs & 0xFFFF) / 65535.0;
                if (p > craterDensity) continue;
                double px = cx * grid + ((hs >>> 16) & 0xFF) / 255.0 * grid;
                double pz = cz * grid + ((hs >>> 24) & 0xFF) / 255.0 * grid;
                double radius = 6 + ((hs >>> 32) & 0xFF) / 255.0 * 20;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz)) / radius;
                double depth = radius * 0.45;
                if (d < 1) h -= depth * (1 - d * d);
                else if (d < 1.5) h += depth * 0.35 * (1 - (d - 1) / 0.5);
            }
        }
        return h;
    }

    // ------------------------------------------------------------------ Blöcke

    public boolean hasFluid() {
        return fluidLevel != Integer.MIN_VALUE;
    }

    /** Seen: Säure in der toxischen Welt, sonst Wasser. */
    public BlockState fluidBlock() {
        return look == UniverseType.TOXISCH ? ModBlocks.SAEURE.get().defaultBlockState() : Blocks.WATER.defaultBlockState();
    }

    public BlockState stoneAt(int y) {
        if (palette.stone() == Blocks.STONE && y < 0) return Blocks.DEEPSLATE.defaultBlockState();
        return palette.stone().defaultBlockState();
    }

    /** Stärke der Höhlen (Genom), 0,35 bei Welten ohne Genom. */
    private final double hoehlen;

    public boolean isCave(int x, int y, int z) {
        if (!caves) return false;
        // Lumora: Höhlen nur im Boden, nie in den schwebenden Bergen
        if (look == UniverseType.LUMORA && y > 100) return false;
        // Doppelsonnen-Wüste: Alle Höhlen sind Gänge des Sandwurms (M14-28)
        if (gelaende instanceof GenomGelaende g && look == UniverseType.DOPPELSONNEN_WUESTE) return g.wurmgang(x, y, z) < 1;
        double n = caveNoise.noise(x / 26.0, y / 14.0, z / 26.0);
        if (genom == null) return Math.abs(n) < 0.055;
        // Gänge werden mit den Höhlen breiter, ab „mittel“ kommen große Hallen dazu (M11b-05)
        double gang = Math.abs(n) - (0.018 + 0.07 * hoehlen);
        if (hoehlen < 0.5) return gang < 0;
        if (gang < -0.04) return true;
        // Hallen weich mit den Gängen verbunden (glattes Minimum), damit zwischen beiden keine dünnen Felsfetzen
        // stehen bleiben
        double halle = (0.62 - (hoehlen - 0.5) * 0.5 - caveNoise.noise(x / 70.0 + 113.3, y / 34.0, z / 70.0)) * 0.4;
        double r = 0.05, h = Mth.clamp(0.5 + 0.5 * (halle - gang) / r, 0, 1);
        return halle * (1 - h) + gang * h - r * h * (1 - h) < 0;
    }

    public BlockState caveFluid() {
        return look == UniverseType.TOXISCH ? ModBlocks.SAEURE.get().defaultBlockState() : Blocks.LAVA.defaultBlockState();
    }

    /** Erz-Adern über 3D-Rauschen: zusammenhängende Klumpen statt Einzelblöcke. */
    @Nullable
    public BlockState oreAt(int x, int y, int z) {
        double n = oreNoise.noise(x / 5.0, y / 5.0, z / 5.0);
        double threshold = 0.66 - oreRichness * 0.08;
        // In den Minen wurde nicht umsonst gegraben: etwa ein Drittel mehr Erz als anderswo
        if (terrain == Terrain.MINEN) threshold -= 0.018;
        if (n < threshold) return null;
        long h = UniverseId.mix(seed ^ ((long) Math.floorDiv(x, 8) * 0x9E3779B97F4A7C15L)
                ^ ((long) Math.floorDiv(y, 8) * 0xC2B2AE3D27D4EB4FL) ^ ((long) Math.floorDiv(z, 8) * 0x165667B19E3779F9L));
        int roll = (int) Math.floorMod(h, 1000);
        boolean deep = y < 0;
        UniverseType type = rohstoff;
        // Die Leere hat außer Nullmaterie (in den Nullkernen, siehe Weltengenerator) kaum Rohstoffe
        if (type == UniverseType.LEERE) return roll < 40 ? Blocks.OBSIDIAN.defaultBlockState() : null;
        // Typ-Erz zuerst: Fluxkristall in der Kristallwelt, etwas Xenit in der Schrottwelt
        if (type == UniverseType.KRISTALL && roll < 220) return ModBlocks.FLUXKRISTALL_ORE.get().defaultBlockState();
        if (type == UniverseType.SCHROTT && roll < 60) {
            return (deep ? ModBlocks.DEEPSLATE_XENIT_ORE : ModBlocks.XENIT_ORE).get().defaultBlockState();
        }
        // T2: Schwebstein-Adern in den Inseln, Biomasse-Nester in der organischen Welt
        if (type == UniverseType.NIEDRIGGRAVITATION && roll < 180) return ModBlocks.SCHWEBSTEIN.get().defaultBlockState();
        if (type == UniverseType.ORGANISCH && roll < 120) return ModBlocks.BIOMASSE_BLOCK.get().defaultBlockState();
        // T3: Gravitit tief und dicht in der Hochgravitationswelt, Spiegelkristall in der Spiegelwelt
        if (type == UniverseType.HOCHGRAVITATION && roll < 160 && y < 40) return ModBlocks.GRAVITIT_ORE.get().defaultBlockState();
        if (type == UniverseType.SPIEGEL && roll < 150) return ModBlocks.SPIEGELKRISTALL.get().defaultBlockState();
        // Verlassene Minen: Tiefenerz, oben selten, im Schlund überall (M13-28)
        if (type == UniverseType.VERLASSENE_MINEN && roll < (y > 40 ? 40 : y > dev.riftverse.universe.minen.MinenGelaende.SCHLUND_Y ? 130 : 520)) {
            return dev.riftverse.registry.ModMinen.TIEFENERZ.get().defaultBlockState();
        }
        if (roll < 300) return (deep ? Blocks.DEEPSLATE_COAL_ORE : Blocks.COAL_ORE).defaultBlockState();
        if (roll < 470) return (deep ? Blocks.DEEPSLATE_IRON_ORE : Blocks.IRON_ORE).defaultBlockState();
        if (roll < 590) return (deep ? Blocks.DEEPSLATE_COPPER_ORE : Blocks.COPPER_ORE).defaultBlockState();
        if (roll < 680) return (deep ? ModBlocks.DEEPSLATE_TIN_ORE : ModBlocks.TIN_ORE).get().defaultBlockState();
        if (roll < 760) return (deep ? Blocks.DEEPSLATE_REDSTONE_ORE : Blocks.REDSTONE_ORE).defaultBlockState();
        if (roll < 810) return (deep ? Blocks.DEEPSLATE_GOLD_ORE : Blocks.GOLD_ORE).defaultBlockState();
        if (roll < 840) return (deep ? Blocks.DEEPSLATE_LAPIS_ORE : Blocks.LAPIS_ORE).defaultBlockState();
        if (roll < 856 && deep) return Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState();
        return null;
    }

    // ------------------------------------------------------------------ Texte

    public String gravityText() {
        return String.format(Locale.GERMAN, "%.2f g", gravity);
    }

    /** „Universum K-317“, bei einzigartigen Universen ihr Name. */
    public String title() {
        return einzigartig != null ? einzigartig.name() : "Universum " + id.code();
    }

    /** „Riesen-Mobs, Supraleitend“ */
    public MutableComponent modifierText() {
        MutableComponent c = Component.empty();
        for (int i = 0; i < modifiers.size(); i++) {
            if (i > 0) c.append(", ");
            c.append(modifiers.get(i).displayName());
        }
        return c;
    }
}
