package dev.riftverse.fern;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiDistantGeneratorMode;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiLevelType;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiWorldGeneratorReturnType;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBiomeWrapper;
import com.seibel.distanthorizons.api.interfaces.block.IDhApiBlockStateWrapper;
import com.seibel.distanthorizons.api.interfaces.override.worldGenerator.IDhApiWorldGenerator;
import com.seibel.distanthorizons.api.interfaces.world.IDhApiLevelWrapper;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiLevelLoadEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiEventParam;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import com.seibel.distanthorizons.api.objects.data.IDhApiFullDataSource;
import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Landschaft;
import dev.riftverse.universe.weite.WeiteBoden;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Sagt Distant Horizons, wie Steppe und Wüste in der Ferne aussehen. Ohne das müsste es jeden Chunk bis zum Horizont
 * wirklich erzeugen; so fragt es nur die fertige Höhenkarte. Diese Klasse darf nur geladen werden, wenn der Mod da ist.
 */
public final class DhGelaende implements IDhApiWorldGenerator {
    /** Gröbste Stufe: ein Messpunkt je 32 Blöcke. */
    private static final byte GROEBSTE = 5;
    private static final Comparator<DhApiTerrainDataPoint> OBEN_ZUERST = Comparator.comparingInt(p -> -p.bottomYBlockPos);
    private static final AtomicInteger ANFRAGEN = new AtomicInteger(), FEHLER = new AtomicInteger();
    private final IDhApiLevelWrapper welt;
    private final ServerLevel level;
    private final UniverseType typ;
    private final int unten, oben;
    private final Map<BlockState, IDhApiBlockStateWrapper> bloecke = new ConcurrentHashMap<>();
    private final IDhApiBiomeWrapper[] biome = new IDhApiBiomeWrapper[Landschaft.Ort.values().length];
    private final IDhApiBlockStateWrapper luft;

    private DhGelaende(IDhApiLevelWrapper welt, ServerLevel level, UniverseType typ) {
        this.welt = welt;
        this.level = level;
        this.typ = typ;
        this.unten = level.getMinBuildHeight();
        this.oben = level.getMaxBuildHeight();
        this.luft = DhApi.Delayed.wrapperFactory.getAirBlockStateWrapper();
        for (Landschaft.Ort o : Landschaft.Ort.values()) {
            Holder<Biome> b = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(ResourceKey.create(Registries.BIOME, Riftverse.id(o.biom)));
            biome[o.ordinal()] = DhApi.Delayed.wrapperFactory.getBiomeWrapper(new Object[]{b}, welt);
        }
    }

    /** Meldet sich an; ab dann bekommt jede Steppe und jede Wüste beim Laden diesen Generator. */
    public static void anmelden() {
        DhApi.events.bind(DhApiLevelLoadEvent.class, new DhApiLevelLoadEvent() {
            @Override
            public void onLevelLoad(DhApiEventParam<EventParam> e) {
                IDhApiLevelWrapper w = e.value.levelWrapper;
                if (w.getLevelType() != EDhApiLevelType.SERVER_LEVEL || !(w.getWrappedMcObject() instanceof ServerLevel level)) return;
                for (UniverseType t : new UniverseType[]{UniverseType.STEPPE, UniverseType.DOPPELSONNEN_WUESTE}) {
                    if (level.dimension() != t.dimension()) continue;
                    var erg = DhApi.worldGenOverrides.registerWorldGeneratorOverride(w, new DhGelaende(w, level, t));
                    Riftverse.LOGGER.info("Distant Horizons: Fernsicht für {} angemeldet: {} {}", level.dimension().location(), erg.success, erg.message);
                }
            }
        });
    }

    /** Nur fürs Fotostudio: Auf einem Rechner ohne Grafikkarte kommt Distant Horizons sonst nicht zum Arbeiten. */
    public static void fotostudio() {
        var c = DhApi.Delayed.configs;
        c.graphics().ambientOcclusion().enabled().setValue(false);
        c.multiThreading().threadCount().setValue(4);
        c.multiThreading().threadRuntimeRatio().setValue(1.0);
    }

    @Override
    public EDhApiWorldGeneratorReturnType getReturnType() {
        return EDhApiWorldGeneratorReturnType.API_DATA_SOURCES;
    }

    @Override
    public byte getLargestDataDetailLevel() {
        return GROEBSTE;
    }

    @Override
    public boolean runApiValidation() {
        return !net.neoforged.fml.loading.FMLEnvironment.production;
    }

    @Override
    public void preGeneratorTaskStart() {
    }

    @Override
    public void close() {
    }

    @Override
    public CompletableFuture<Void> generateLod(int chunkX, int chunkZ, int lodX, int lodZ, byte stufe, IDhApiFullDataSource ziel, EDhApiDistantGeneratorMode modus,
                                               ExecutorService arbeiter, Consumer<IDhApiFullDataSource> fertig) {
        return CompletableFuture.runAsync(() -> {
            long t0 = System.nanoTime();
            try {
            int n = ziel.getWidthInDataColumns(), schritt = 1 << stufe;
            List<DhApiTerrainDataPoint> spalte = new ArrayList<>(4);
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < n; j++) {
                    spalte.clear();
                    fuellen(spalte, chunkX * 16 + i * schritt + schritt / 2, chunkZ * 16 + j * schritt + schritt / 2);
                    // von oben nach unten: so will es die Schnittstelle, sortiert aber nicht selbst
                    spalte.sort(OBEN_ZUERST);
                    ziel.setApiDataPointColumn(i, j, spalte);
                }
            }
            fertig.accept(ziel);
            int k = ANFRAGEN.incrementAndGet();
            if (k < 6 || k % 100 == 0) Riftverse.LOGGER.info("Distant Horizons: Anfrage {} bei {},{} Stufe {} Spalten {} in {} ms", k, chunkX, chunkZ, stufe, n, (System.nanoTime() - t0) / 1000000);
            } catch (Throwable e) {
                if (FEHLER.getAndIncrement() < 5) Riftverse.LOGGER.error("Distant Horizons: Gelände bei {},{} Stufe {} misslungen", chunkX * 16, chunkZ * 16, stufe, e);
                throw e;
            }
        }, arbeiter);
    }

    private IDhApiBlockStateWrapper block(BlockState s) {
        return bloecke.computeIfAbsent(s, b -> DhApi.Delayed.wrapperFactory.getBlockStateWrapper(new Object[]{b}, welt));
    }

    private void fuellen(List<DhApiTerrainDataPoint> spalte, int x, int z) {
        int cx = Multiverse.cellOf(x), cz = Multiverse.cellOf(z);
        if (Multiverse.inBorder(x, z) || Math.abs(cx) > Multiverse.MAX_CELL || Math.abs(cz) > Multiverse.MAX_CELL
                || !(UniverseProfile.get(new UniverseId(typ, cx, cz)).gelaende instanceof GenomGelaende g) || g.plan() == null) {
            punkt(spalte, unten, oben, luft, biome[0], 15);
            return;
        }
        WeiteBoden b = new WeiteBoden(g, x, z);
        Landschaft l = g.landschaft();
        IDhApiBiomeWrapper bio = biome[b.ort().ordinal()];
        int h = (int) Math.max(unten + 9, Math.min(oben - 4, Math.round(b.hoehe())));
        // Sand, Schnee und Gras als volle Blöcke: dünne Schichten sähe man aus der Ferne ohnehin nicht
        BlockState oben1 = switch (b.boden()) {
            case GRAS -> Blocks.GRASS_BLOCK.defaultBlockState();
            case SCHNEE -> Blocks.SNOW_BLOCK.defaultBlockState();
            case SAND -> b.unterschicht(h - 1);
            default -> b.oberflaeche(h - 1);
        };
        // Licht haben auch die festen Blöcke: Die groben Stufen mitteln darüber, mit 0 würden sie schwarz
        // Felswände zeigen ihre Lagen: bis 48 Blöcke unter die Kante, in Bändern
        int y = h;
        int dick = b.boden() == Landschaft.Boden.GRAS || b.boden() == Landschaft.Boden.FELS ? 1 : 4;
        punkt(spalte, y - dick, y, block(oben1), bio, 15);
        y -= dick;
        if (b.boden() == Landschaft.Boden.GRAS) {
            punkt(spalte, y - 3, y, block(Blocks.DIRT.defaultBlockState()), bio, 15);
            y -= 3;
        }
        if (b.boden() == Landschaft.Boden.FELS || l.steil(x, z) > 0.9) {
            for (int k = 0; k < 12 && y - 5 > unten; k++, y -= 4) punkt(spalte, y - 4, y, block(b.fels(y - 2).defaultBlockState()), bio, 15);
        }
        punkt(spalte, unten, y, block(b.gestein(y - 8, 20)), bio, 15);
        int frei = h;
        if (l.steppe && b.boden() == Landschaft.Boden.WASSER && h < l.spiegel) {
            frei = (int) Math.ceil(l.spiegel);
            punkt(spalte, h, frei, block(Blocks.WATER.defaultBlockState()), bio, 15);
        } else if (b.boden() == Landschaft.Boden.GRAS && switch (b.ort()) {
            case GOLDSTEPPE, GRASMEER, GOLDHUEGEL, FELSGRAS -> true;
            default -> false;
        }) {
            // Distant Horizons färbt den Boden mit der Farbe der Halme, zeichnet sie aber nicht als Block
            frei = h + 1;
            punkt(spalte, h, frei, block(ModWeite.WINDGRAS.get().defaultBlockState()), bio, 15);
        }
        punkt(spalte, frei, oben, luft, bio, 15);
    }

    /** Höhen zählt Distant Horizons hier ab dem Boden der Welt, nicht ab null. */
    private void punkt(List<DhApiTerrainDataPoint> spalte, int von, int bis, IDhApiBlockStateWrapper block, IDhApiBiomeWrapper bio, int himmel) {
        spalte.add(DhApiTerrainDataPoint.create((byte) 0, 0, himmel, von - unten, bis - unten, block, bio));
    }
}
