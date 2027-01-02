package dev.riftverse.devtest;

import dev.riftverse.Riftverse;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.Gelaende;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.dichte.Unterart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.EnumMap;
import java.util.Map;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 11c (mehr Details in Kristallwelt, Niedriggravitation, Spiegelwelt und Toxischer Welt):
 * Sonderbiome sind registriert und werden in ihren Regionen geliefert, die Deko steht in Feldern, Geoden haben ihre
 * Schichten, die Spiegelwelt hat eine dunkle Seite und eine Naht, die Inselwelt Etagen und Brücken, und das Erzeugen
 * echter Chunks mit allen neuen Bauten läuft ohne Fehler.
 */
final class RauchTestM11c {
    private RauchTestM11c() {
    }

    static void aufbauen(MinecraftServer server) {
        // --- Sonderbiome registriert und geliefert ------------------------------------------------
        var reg = server.registryAccess().registryOrThrow(Registries.BIOME);
        StringBuilder fehlt = new StringBuilder();
        for (Unterart u : Unterart.values()) {
            if (u.biom != null && !reg.containsKey(ResourceLocation.fromNamespaceAndPath(Riftverse.MODID, u.biom))) fehlt.append(' ').append(u.biom);
        }
        check(fehlt.isEmpty(), "11c: alle Sonderbiome sind registriert" + fehlt);

        Map<Unterart, String> gefunden = new EnumMap<>(Unterart.class);
        for (UniverseType t : new UniverseType[]{UniverseType.NIEDRIGGRAVITATION, UniverseType.SPIEGEL, UniverseType.TOXISCH}) {
            ServerLevel level = server.getLevel(t.dimension());
            if (level == null) continue;
            BiomeSource src = level.getChunkSource().getGenerator().getBiomeSource();
            var sampler = level.getChunkSource().randomState().sampler();
            for (int i = 0; i < 16; i++) {
                UniverseId id = new UniverseId(t, i - 8, 3);
                if (!(UniverseProfile.get(id).gelaende instanceof GenomGelaende g)) continue;
                int mx = id.mitteX(), mz = id.mitteZ();
                for (int dx = -1500; dx <= 1500; dx += 150) {
                    for (int dz = -1500; dz <= 1500; dz += 150) {
                        Unterart u = g.unterartBei(mx + dx, mz + dz);
                        if (u.biom == null || gefunden.containsKey(u)) continue;
                        Holder<Biome> b = src.getNoiseBiome(QuartPos.fromBlock(mx + dx), QuartPos.fromBlock(64), QuartPos.fromBlock(mz + dz), sampler);
                        String name = b.unwrapKey().map(k -> k.location().getPath()).orElse("?");
                        gefunden.put(u, name.equals(u.biom) ? "ok" : name);
                    }
                }
            }
        }
        StringBuilder falsch = new StringBuilder();
        for (Unterart u : Unterart.values()) {
            if (u.biom == null) continue;
            String r = gefunden.get(u);
            if (!"ok".equals(r)) falsch.append(' ').append(u.biom).append('=').append(r == null ? "nicht gefunden" : r);
        }
        check(falsch.isEmpty(), "11c: jedes Sonderbiom taucht auf und hat sein eigenes Biom" + falsch);

        // --- Felder statt gleichmäßig (M11c-01) ---------------------------------------------------
        GenomGelaende tox = (GenomGelaende) UniverseProfile.get(new UniverseId(UniverseType.TOXISCH, 2, 2)).gelaende;
        int lichtung = 0, dicht = 0;
        double summe = 0;
        for (int i = 0; i < 40; i++) {
            for (int k = 0; k < 40; k++) {
                float f = tox.feld(i * 37, k * 41);
                summe += f;
                if (f < 0.1f) lichtung++;
                if (f > 1.4f) dicht++;
            }
        }
        double mittel = summe / 1600;
        check(lichtung > 30 && dicht > 30 && mittel > 0.5 && mittel < 1.5,
                String.format(java.util.Locale.ROOT, "11c: Felder und Lichtungen (%d Lichtungen, %d dichte Stellen, Mittel %.2f)", lichtung, dicht, mittel));

        // --- Geoden mit Schichten (M11c-03) -------------------------------------------------------
        UniverseProfile kp = UniverseProfile.get(new UniverseId(UniverseType.KRISTALL, 1, 1));
        GenomGelaende kri = (GenomGelaende) kp.gelaende;
        int mx = Multiverse.cellCenter(UniverseType.SCHROTT, 1), mz = Multiverse.cellCenter(UniverseType.SCHROTT, 1);
        GenomGelaende.Geode geode = null;
        for (int dx = -800; dx <= 800 && geode == null; dx += 32) {
            for (int dz = -800; dz <= 800 && geode == null; dz += 32) {
                for (GenomGelaende.Geode g : kri.geodenNahe(mx + dx, mz + dz)) geode = g;
            }
        }
        check(geode != null, "11c: die Kristallwelt hat Geoden");
        if (geode != null) {
            // ein Punkt in der Schale, auf der geschlossenen Seite
            int sx = (int) Math.floor(geode.cx() - geode.nx() * (geode.r() - 0.7)), sy = (int) Math.floor(geode.cy() - geode.ny() * (geode.r() - 0.7)),
                    sz = (int) Math.floor(geode.cz() - geode.nz() * (geode.r() - 0.7));
            var schale = kri.bloecke(sx, sz).vorrang(sy);
            check(schale != null, "11c: Geodenschale hat eigene Blöcke (" + (schale == null ? "keine" : schale.getBlock()) + ")");
        }

        // --- Spiegelwelt: dunkle Seite und Naht (M11c-13, M11c-14) --------------------------------
        UniverseProfile sp = UniverseProfile.get(new UniverseId(UniverseType.SPIEGEL, 0, 0));
        GenomGelaende spg = (GenomGelaende) sp.gelaende;
        int achse = Multiverse.cellCenter(UniverseType.SCHROTT, 0), sz0 = Multiverse.cellCenter(UniverseType.SCHROTT, 0);
        int verschieden = 0, naht = 0;
        for (int dz = -900; dz <= 900; dz += 60) {
            var hell = spg.bloecke(achse - 40, sz0 + dz).oberflaeche(70);
            var dunkel = spg.bloecke(achse + 40, sz0 + dz).oberflaeche(70);
            if (hell != null && dunkel != null && hell.getBlock() != dunkel.getBlock()) verschieden++;
            if (Math.abs(dz) > GenomGelaende.NAHT_FREI && oben(spg, achse, sz0 + dz) < oben(spg, achse + 20, sz0 + dz) - 3) naht++;
        }
        check(verschieden >= 25, "11c: Spiegelwelt hat eine helle und eine dunkle Seite (" + verschieden + " von 31)");
        check(naht >= 3, "11c: Spiegelnaht auf der Achse (" + naht + " Kluftstellen)");
        check(oben(spg, achse + 137, sz0 + 50) == oben(spg, achse - 137, sz0 + 50), "11c: das Gelände bleibt gespiegelt");

        // --- Niedriggravitation: Etagen, Brücken ---------------------------------------------------
        int mehrere = 0, bruecken = 0;
        for (int i = 0; i < 6; i++) {
            GenomGelaende ng = (GenomGelaende) UniverseProfile.get(new UniverseId(UniverseType.NIEDRIGGRAVITATION, i, -1)).gelaende;
            int nx = Multiverse.cellCenter(UniverseType.SCHROTT, i), nz = Multiverse.cellCenter(UniverseType.SCHROTT, -1);
            for (int dx = -1200; dx <= 1200; dx += 100) for (int dz = -1200; dz <= 1200; dz += 100) if (ng.etagenZahl(nx + dx, nz + dz) >= 2) mehrere++;
            bruecken += ng.brueckenNahe(nx, nz, 4);
        }
        check(mehrere > 20, "11c: Schwebeinseln in mehreren Etagen (" + mehrere + " Stellen mit zwei oder drei)");
        check(bruecken > 0, "11c: manchmal Brücken zwischen Inseln (" + bruecken + " in sechs Universen)");

        // --- Echte Chunks mit allen Bauten ---------------------------------------------------------
        chunks(server, UniverseType.KRISTALL, new UniverseId(UniverseType.KRISTALL, 1, 1), 300, 300,
                Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.QUARTZ_BLOCK, Blocks.PINK_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.PEARLESCENT_FROGLIGHT);
        chunks(server, UniverseType.TOXISCH, new UniverseId(UniverseType.TOXISCH, 2, 2), 300, -300,
                Blocks.MUSHROOM_STEM, Blocks.CAMPFIRE, Blocks.BONE_BLOCK, Blocks.VERDANT_FROGLIGHT, Blocks.CAVE_VINES, Blocks.GLOW_LICHEN);
        chunks(server, UniverseType.NIEDRIGGRAVITATION, new UniverseId(UniverseType.NIEDRIGGRAVITATION, 0, 0), -40, 40,
                Blocks.HANGING_ROOTS, Blocks.CAVE_VINES, Blocks.POINTED_DRIPSTONE, Blocks.OAK_LOG, Blocks.AMETHYST_CLUSTER);
        chunks(server, UniverseType.SPIEGEL, new UniverseId(UniverseType.SPIEGEL, 0, 0), 0, 300,
                Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.TINTED_GLASS, Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.MYCELIUM);
    }

    private static int oben(GenomGelaende g, int x, int z) {
        Gelaende.Spalte s = g.spalte(x, z);
        for (int y = 300; y > -64; y--) if (s.dichte(y) > 0) return y;
        return Integer.MIN_VALUE;
    }

    /** 5 × 5 Chunks erzeugen und zählen, wie viele der neuen Blöcke darin stehen. */
    private static void chunks(MinecraftServer server, UniverseType t, UniverseId id, int dx, int dz, Block... zeichen) {
        ServerLevel level = server.getLevel(t.dimension());
        if (level == null) {
            check(false, "11c: Dimension " + t.id() + " fehlt");
            return;
        }
        int cx = (id.mitteX() + dx) >> 4, cz = (id.mitteZ() + dz) >> 4;
        int treffer = 0;
        try {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = -2; i <= 2; i++) {
                for (int k = -2; k <= 2; k++) {
                    ChunkAccess c = level.getChunk(cx + i, cz + k);
                    for (int x = 0; x < 16; x += 1) {
                        for (int z = 0; z < 16; z += 1) {
                            for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                                Block b = c.getBlockState(pos.set(c.getPos().getMinBlockX() + x, y, c.getPos().getMinBlockZ() + z)).getBlock();
                                for (Block z2 : zeichen) if (b == z2) treffer++;
                            }
                        }
                    }
                }
            }
        } catch (Throwable e) {
            Riftverse.LOGGER.error("11c: Chunks in {} fehlgeschlagen", t.id(), e);
            check(false, "11c: Chunks in " + t.id() + " ohne Fehler erzeugt (" + e + ")");
            return;
        }
        check(true, "11c: Chunks in " + t.id() + " ohne Fehler erzeugt");
        Riftverse.LOGGER.info("RIFTVERSE-RAUCHTEST: 11c {} – {} neue Detailblöcke in 25 Chunks", t.id(), treffer);
        check(treffer > 0, "11c: neue Details in " + t.id() + " (" + treffer + " Blöcke in 25 Chunks)");
    }
}
