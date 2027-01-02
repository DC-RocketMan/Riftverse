package dev.riftverse.universe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.dichte.Unterart;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/**
 * Jedes Universum bekommt ein Biom (ab Meilenstein 11b eines je Regionsart) (Himmels-, Nebel-, Wasser- und Grasfarben, Spawns)
 * aus der Liste seines Typs – passend zum Universums-Seed. Gezüchtete Universen nehmen ein Biom ihrer Landschaft.
 */
public class UniverseBiomeSource extends BiomeSource {
    public static final MapCodec<UniverseBiomeSource> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Biome.LIST_CODEC.fieldOf("biomes").forGetter(src -> src.biomes),
            UniverseType.CODEC.fieldOf("universe").forGetter(src -> src.type)
    ).apply(instance, UniverseBiomeSource::new));

    private final HolderSet<Biome> biomes;
    private final UniverseType type;

    public UniverseBiomeSource(HolderSet<Biome> biomes, UniverseType type) {
        this.biomes = biomes;
        this.type = type;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        int x = QuartPos.toBlock(quartX);
        int z = QuartPos.toBlock(quartZ);
        UniverseId id = new UniverseId(type, Multiverse.cellOf(x), Multiverse.cellOf(z));
        UniverseProfile p = UniverseProfile.get(id);
        // Meilenstein 11b (M11b-07): jede Regionsart hat ihr eigenes Biom
        int art = 0;
        // Meilenstein 12: Lumora hat ein Biom je Region, der Berggarten hängt an der Höhe
        if (p.gelaende instanceof dev.riftverse.universe.lumora.LumoraGelaende l) {
            Holder<Biome> h = nachName().get(l.biomRegion(x, QuartPos.toBlock(quartY), z).biom);
            if (h != null) return h;
        }
        // Meilenstein 13: ein Biom je Gegend und Ebene, nach unten wird der Nebel kälter (M13-05)
        if (p.gelaende instanceof dev.riftverse.universe.minen.MinenGelaende m) {
            Holder<Biome> h = nachName().get(m.region(x, QuartPos.toBlock(quartY), z).biom);
            if (h != null) return h;
        }
        // Steppe und Wüste: ein Unterbiom je Ort der Landschaft
        if (p.gelaende instanceof GenomGelaende w && w.plan() != null) {
            boolean oase = w.plan().oaseBei(x + 2, z + 2, 9) != null;
            Holder<Biome> h = nachName().get(oase ? dev.riftverse.universe.weite.Landschaft.Ort.OASE.biom : w.landschaft().ort(x + 2, z + 2).biom);
            if (h != null) return h;
        }
        if (p.gelaende instanceof GenomGelaende g) {
            art = g.artBei(x, z);
            // Meilenstein 11c: Sonderbiome (Inselarten, Toter Wald, Glasseen …) haben ein eigenes Biom
            Unterart u = g.unterart(art);
            if (u.biom != null) {
                Holder<Biome> sonder = sonderbiome().get(u.biom);
                if (sonder != null) return sonder;
            }
        }
        // Die Grundbiome stehen vorne in der Liste, die Sonderbiome dahinter
        int grund = grundbiome();
        int index = Math.floorMod(p.biomeRoll + art, grund);
        // Gezüchtete Universen: zwei Biome je Grundtyp, in der Reihenfolge von Zucht.BASIS
        if (p.zucht != null && grund >= Zucht.BASIS.size() * 2) {
            index = Zucht.BASIS.indexOf(p.look) * 2 + Math.floorMod(p.biomeRoll + art, 2);
        }
        return biomes.get(index);
    }

    @Nullable
    private volatile Map<String, Holder<Biome>> sonder;
    private volatile int grundAnzahl = -1;

    @Nullable
    private volatile Map<String, Holder<Biome>> alle;

    /** Alle Biome der Liste nach Namen. */
    private Map<String, Holder<Biome>> nachName() {
        Map<String, Holder<Biome>> m = alle;
        if (m != null) return m;
        m = new HashMap<>();
        for (Holder<Biome> h : biomes) m.put(h.unwrapKey().map(k -> k.location().getPath()).orElse(""), h);
        alle = m;
        return m;
    }

    /** Sonderbiome der Liste nach Namen. */
    private Map<String, Holder<Biome>> sonderbiome() {
        Map<String, Holder<Biome>> m = sonder;
        if (m != null) return m;
        m = new HashMap<>();
        for (Holder<Biome> h : biomes) {
            String name = h.unwrapKey().map(k -> k.location().getPath()).orElse("");
            if (Unterart.istSonderbiom(name)) m.put(name, h);
        }
        sonder = m;
        return m;
    }

    /** Anzahl der Grundbiome vorne in der Liste (mindestens 1). */
    private int grundbiome() {
        int n = grundAnzahl;
        if (n >= 0) return n;
        n = biomes.size() - sonderbiome().size();
        grundAnzahl = Math.max(1, n);
        return grundAnzahl;
    }
}
