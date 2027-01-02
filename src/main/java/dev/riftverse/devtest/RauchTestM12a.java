package dev.riftverse.devtest;

import dev.riftverse.Riftverse;
import dev.riftverse.dorf.LeuchtLogik;
import dev.riftverse.registry.ModLumora;
import dev.riftverse.universe.Einzigartig;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.lumora.LumoraGelaende;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 12a (Lumora, die Welt): Typ und Höhe, feste Karte mit Bergen, Wasserfällen und
 * Wunderorten, alle acht Biome, die Ankunft auf dem Aussichtsfelsen mit der Liane, echte Chunks mit Fallwasser, Gischt,
 * Lianen, Bäumen und Pflanzen, und dass die Pflanzen leuchten und kletterbar sind, wo sie es sollen.
 */
final class RauchTestM12a {
    private RauchTestM12a() {
    }

    static void aufbauen(MinecraftServer server) {
        UniverseType t = UniverseType.LUMORA;
        check(t.einzigartig() && t.gunTier() == 1 && t.weight() == 4 && t.height() == 640 && t.minY() == -64,
                "12a: Lumora ist einzigartig, ab Mk I, Gewicht 4, 640 hoch (M12-02, M12-11)");
        UniverseProfile p = UniverseProfile.get(Einzigartig.id(t));
        check(p.gelaende instanceof LumoraGelaende, "12a: Lumora hat sein eigenes Gelände");
        if (!(p.gelaende instanceof LumoraGelaende g)) return;

        // --- Feste Karte (M12-03, M12-05, M12-14) ---------------------------------------------------
        int riesen = 0, waende = 0, kegel = 0;
        for (LumoraGelaende.Berg b : g.berge()) {
            if (b.riese()) riesen++;
            if (b.wand() > 0.8) waende++;
            if (b.wand() < 0.3) kegel++;
        }
        check(g.berge().size() >= 28 && g.berge().size() <= 38 && riesen == 3,
                "12a: " + g.berge().size() + " schwebende Berge, davon " + riesen + " Riesen");
        check(waende >= 4 && kegel >= 4, "12a: Kegel und Berge mit senkrechten Wänden (" + kegel + " Kegel, " + waende + " Wände)");
        check(g.faelle().size() >= 12, "12a: " + g.faelle().size() + " Wasserfälle");
        LumoraGelaende g2 = new LumoraGelaende(0, 0, g.regionen());
        check(g2 != g && g2.berge().equals(g.berge()) && g2.faelle().equals(g.faelle()) && g2.wunder().equals(g.wunder()),
                "12a: die Karte ist fest (neu berechnet: dieselben Berge, Fälle und Wunderorte)");
        check(g.wunder().size() == 8, "12a: acht Wunderorte (" + g.wunder().size() + ")");

        // --- Biome (M12-12) ------------------------------------------------------------------------
        var reg = server.registryAccess().registryOrThrow(Registries.BIOME);
        StringBuilder fehlt = new StringBuilder();
        for (LumoraGelaende.Region r : LumoraGelaende.Region.values()) {
            if (!reg.containsKey(ResourceLocation.fromNamespaceAndPath(Riftverse.MODID, r.biom))) fehlt.append(' ').append(r.biom);
        }
        check(fehlt.isEmpty(), "12a: alle acht Lumora-Biome registriert" + fehlt);
        ServerLevel level = server.getLevel(t.dimension());
        check(level != null, "12a: Dimension lumora geladen");
        if (level == null) return;
        BiomeSource src = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        Set<String> gesehen = new TreeSet<>();
        int c = Multiverse.cellCenter(UniverseType.SCHROTT, 0);
        for (int dx = -1500; dx <= 1500; dx += 60) {
            for (int dz = -1500; dz <= 1500; dz += 60) {
                Holder<Biome> b = src.getNoiseBiome(QuartPos.fromBlock(c + dx), QuartPos.fromBlock(70), QuartPos.fromBlock(c + dz), sampler);
                gesehen.add(b.unwrapKey().map(k -> k.location().getPath()).orElse("?"));
            }
        }
        LumoraGelaende.Berg riese = g.berge().get(0);
        Holder<Biome> oben = src.getNoiseBiome(QuartPos.fromBlock(riese.x()), QuartPos.fromBlock(riese.gipfel()), QuartPos.fromBlock(riese.z()), sampler);
        gesehen.add(oben.unwrapKey().map(k -> k.location().getPath()).orElse("?"));
        check(gesehen.size() >= 8 && gesehen.contains("lumora_berggarten") && gesehen.contains("lumora_gischtgaerten"),
                "12a: Biome in der Welt " + gesehen);

        // --- Ankunft (M12-07) ----------------------------------------------------------------------
        BlockPos ank = Einzigartig.of(t).ankunft();
        level.getChunk(ank.getX() >> 4, ank.getZ() >> 4);
        int fels = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ank.getX(), ank.getZ());
        check(Math.abs(fels - (LumoraGelaende.FELS_Y + 1)) <= 3, "12a: Ankunft oben auf dem Aussichtsfelsen (Y " + fels + ")");
        int lx = ank.getX() + LumoraGelaende.LIANE_DX;
        level.getChunk(lx >> 4, ank.getZ() >> 4);
        int liane = 0;
        for (int y = LumoraGelaende.FELS_Y - 1; y > 60; y--) {
            BlockState s = level.getBlockState(new BlockPos(lx, y, ank.getZ()));
            if (s.is(ModLumora.LICHTLIANE.get()) || s.is(ModLumora.LICHTLIANE_SPITZE.get())) liane++;
        }
        check(liane >= 30, "12a: Lichtliane vom Felsen bis fast zum Boden (" + liane + " Stück)");
        check(ModLumora.LICHTLIANE.get().defaultBlockState().is(BlockTags.CLIMBABLE)
                        && ModLumora.FALLWASSER.get().defaultBlockState().is(BlockTags.CLIMBABLE),
                "12a: Lichtliane und Fallwasser sind kletterbar");

        // --- Wasserfall in echten Chunks (M12-05) ---------------------------------------------------
        LumoraGelaende.Fall fall = null;
        for (LumoraGelaende.Fall f : g.faelle()) if (f.gross() && fall == null) fall = f;
        if (fall != null) {
            Map<Block, Integer> n = zaehlen(level, fall.x(), fall.z(), 1);
            int fw = n.getOrDefault(ModLumora.FALLWASSER.get(), 0), gi = n.getOrDefault(ModLumora.GISCHT.get(), 0);
            check(fw > (fall.oben() - LumoraGelaende.GISCHT_Y) * 3, "12a: Fallwasser vom Berg bis Y " + LumoraGelaende.GISCHT_Y + " (" + fw + " Blöcke)");
            check(gi > 10, "12a: Gischt am Ende des Falls (" + gi + " Blöcke)");
            boolean unten = true;
            for (int y = LumoraGelaende.GISCHT_Y - 1; y > 60; y--) {
                if (level.getBlockState(new BlockPos(fall.x(), y, fall.z())).is(ModLumora.FALLWASSER.get())) unten = false;
            }
            check(unten, "12a: unter Y " + LumoraGelaende.GISCHT_Y + " kein Fallwasser mehr (flutet nichts)");
        }

        // --- Wald und Pflanzen ---------------------------------------------------------------------
        Map<Block, Integer> wald = zaehlen(level, g.wunder().get(0).x() + 20, g.wunder().get(0).z(), 2);
        int arten = 0;
        StringBuilder liste = new StringBuilder();
        for (var e : ModLumora.PFLANZEN.entrySet()) {
            if (wald.getOrDefault(e.getValue().get(), 0) > 0) {
                arten++;
                liste.append(' ').append(e.getKey());
            }
        }
        check(wald.getOrDefault(ModLumora.LUMENHOLZ.get(), 0) > 100 && wald.getOrDefault(ModLumora.LUMENLAUB.get(), 0) > 200,
                "12a: Lumenbäume im Kronenwald");
        check(arten >= 6, "12a: " + arten + " Pflanzenarten am Mutterbaum:" + liste);
        Map<Block, Integer> pilze = zaehlen(level, g.wunder().get(2).x(), g.wunder().get(2).z(), 2);
        check(pilze.getOrDefault(ModLumora.SCHIRMLING_HUT.get(), 0) > 50, "12a: Riesenschirmlinge am Hexenring");

        // --- Verhalten -------------------------------------------------------------------------------
        BlockState glocke = ModLumora.GLOCKENBUSCH.get().defaultBlockState();
        check(glocke.getLightEmission() == 0 && glocke.setValue(LeuchtLogik.LEUCHTET, true).getLightEmission() > 6
                        && glocke.setValue(LeuchtLogik.ANGEREGT, true).getLightEmission() == 15,
                "12a: Pflanzen leuchten nachts und strahlen beim Durchlaufen auf");
        check(ModLumora.LUMENHOLZ_ADER.get().defaultBlockState().getLightEmission() > 8, "12a: Harzadern im Lumenholz leuchten");
    }

    /** Erzeugt (2r + 1)² Chunks um eine Stelle und zählt die Blöcke. */
    private static Map<Block, Integer> zaehlen(ServerLevel level, int x, int z, int r) {
        Map<Block, Integer> n = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        try {
            for (int i = -r; i <= r; i++) {
                for (int k = -r; k <= r; k++) {
                    ChunkAccess c = level.getChunk((x >> 4) + i, (z >> 4) + k);
                    for (int bx = 0; bx < 16; bx++) {
                        for (int bz = 0; bz < 16; bz++) {
                            for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                                Block b = c.getBlockState(pos.set(c.getPos().getMinBlockX() + bx, y, c.getPos().getMinBlockZ() + bz)).getBlock();
                                if (b != net.minecraft.world.level.block.Blocks.AIR) n.merge(b, 1, Integer::sum);
                            }
                        }
                    }
                }
            }
        } catch (Throwable e) {
            Riftverse.LOGGER.error("12a: Chunks in Lumora fehlgeschlagen", e);
            check(false, "12a: Chunks in Lumora ohne Fehler erzeugt (" + e + ")");
        }
        return n;
    }
}
