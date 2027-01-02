package dev.riftverse.devtest;

import dev.riftverse.himmel.Himmelsbild;
import dev.riftverse.himmel.Himmelsereignis;
import dev.riftverse.registry.ModHimmel;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.MultiverseData;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.weiss.Tarnumhang;
import dev.riftverse.weiss.WeisseEbene;
import dev.riftverse.weiss.WeissesHerz;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import static dev.riftverse.devtest.RauchTest.check;

/** Rauchtest für Meilenstein 14a: Himmelsbilder, Finsternis und Sternschnuppen, Weiße Ebene, Würfel und Tarnumhang. */
final class RauchTestM14a {
    private RauchTestM14a() {
    }

    static void aufbauen(MinecraftServer server) {
        himmel();
        ereignisse();
        ebene(server);
        umhang(server);
    }

    private static void himmel() {
        StringBuilder falsch = new StringBuilder();
        int verschieden = 0, geprueft = 0;
        for (UniverseType t : UniverseType.values()) {
            boolean soll = t == UniverseType.LUMORA || !t.einzigartig() && t != UniverseType.WEISSE_EBENE;
            for (int i = 0; i < 40; i++) {
                UniverseId id = new UniverseId(t, t.einzigartig() ? 0 : i, 0);
                Himmelsbild b = Himmelsbild.von(id);
                if ((b != null) != soll) falsch.append(' ').append(t.id());
                if (b == null) break;
                boolean ok = b.sterne().anzahl() >= 500 && b.sterne().anzahl() <= 3000 && b.sterne().bilder() > 0;
                for (Himmelsbild.Mond m : b.monde()) ok &= m.radius() >= 2 && m.radius() <= 24 && m.bild() >= Himmelsbild.Mond.ZERBROCHEN && m.bild() < 4 && m.umlauf() >= 0;
                for (Himmelsbild.Planet p : b.planeten()) ok &= p.radius() <= 45 && p.hoehe() > 10 && p.hoehe() < 65 && p.bild() >= 0 && p.bild() < 5 && p.drehzeit() > 0;
                if (!ok) falsch.append(' ').append(t.id()).append('#').append(i);
                if (i > 0 && !t.einzigartig()) {
                    geprueft++;
                    if (!b.sterne().equals(Himmelsbild.von(new UniverseId(t, i - 1, 0)).sterne())) verschieden++;
                }
            }
        }
        check(falsch.isEmpty(), "Himmel: alle gewürfelten Welten und Lumora haben einen eigenen, alle Werte im Rahmen" + falsch);
        check(verschieden == geprueft && geprueft > 300, "Himmel: jedes Universum hat andere Sterne (" + verschieden + " von " + geprueft + ")");
        check(Himmelsbild.von(new UniverseId(UniverseType.SCHROTT, 5, 5)).monde().getFirst().bild() == Himmelsbild.Mond.ZERBROCHEN, "Himmel: zerbrochener Mond über der Schrottwelt");
        Himmelsbild kristall = Himmelsbild.von(new UniverseId(UniverseType.KRISTALL, 5, 5)), leere = Himmelsbild.von(new UniverseId(UniverseType.LEERE, 5, 5));
        check(kristall.polarlicht() != null && kristall.polarlicht().tags(), "Himmel: Polarlicht in der Kristallwelt, auch am Tag");
        check(leere.galaxie() != null && leere.sonne() == null && leere.monde().isEmpty(), "Himmel: Galaxie statt Sonne in der Leeren Welt");
        Himmelsbild lumora = Himmelsbild.von(new UniverseId(UniverseType.LUMORA, 0, 0));
        check(lumora.planeten().size() == 1 && lumora.planeten().getFirst().ring() != null && lumora.planeten().getFirst().trabanten().size() == 2,
                "Himmel: Lumora hat einen Gasriesen mit Ring und zwei Monden");
    }

    private static void ereignisse() {
        UniverseId id = new UniverseId(UniverseType.TOXISCH, 2, -7);
        for (Himmelsereignis e : Himmelsereignis.values()) {
            boolean genau = true;
            for (long block = 0; block < 60; block++) {
                int n = 0;
                for (int i = 0; i < e.abstand; i++) if (e.tag(id, block * e.abstand + i)) n++;
                genau &= n == 1;
            }
            check(genau, "Himmel: " + e + " kommt genau einmal in " + e.abstand + " Tagen");
            long start = e.naechstes(id, 0);
            check(start > 0 && e.fortschritt(id, start - 1) < 0 && e.fortschritt(id, start + 10) >= 0 && e.naechstes(id, start) > start + 20_000,
                    "Himmel: " + e + " beginnt bei Tick " + start);
        }
        long f = Himmelsereignis.FINSTERNIS.naechstes(id, 0);
        int mitte = (Himmelsereignis.FINSTERNIS.bis - Himmelsereignis.FINSTERNIS.von) / 2;
        check(Himmelsereignis.dunkel(id, f - 5) == 0 && Himmelsereignis.dunkel(id, f + mitte) > 0.99f && Himmelsereignis.dunkel(id, f + mitte / 2) < 0.9f,
                "Finsternis: wird langsam dunkel und ist in der Mitte total");
        check(Himmelsereignis.FINSTERNIS.naechstes(new UniverseId(UniverseType.LEERE, 0, 0), 0) < 0, "Finsternis: nicht ohne Sonne");
    }

    private static void ebene(MinecraftServer server) {
        ServerLevel welt = server.getLevel(UniverseType.WEISSE_EBENE.dimension());
        check(welt != null, "Weiße Ebene ist geladen");
        if (welt == null) return;
        check(UniverseType.WEISSE_EBENE.weight() == 2 && UniverseType.randomWith(1).contains(UniverseType.WEISSE_EBENE), "Weiße Ebene: seltenes Ziel ab Mk I (Gewicht 2)");
        UniverseId id = new UniverseId(UniverseType.WEISSE_EBENE, 0, 0);
        UniverseProfile p = UniverseProfile.get(id);
        check(p.modifiers.isEmpty() && p.terrain == UniverseProfile.Terrain.EBENE && p.gelaende == null, "Weiße Ebene: keine Modifikatoren, kein Gelände");
        int c = Multiverse.cellCenter(UniverseType.WEISSE_EBENE, 0);
        boolean flach = true;
        for (int i = 0; i < 6; i++) {
            int x = c + i * 97 - 200, z = c - i * 61 + 150;
            welt.getChunk(x >> 4, z >> 4);
            flach &= welt.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) == WeisseEbene.BODEN + 1
                    && welt.getBlockState(new BlockPos(x, WeisseEbene.BODEN, z)).is(ModHimmel.LEERGRUND.get())
                    && welt.getBlockState(new BlockPos(x, 0, z)).is(ModHimmel.LEERGRUND.get())
                    && welt.getBlockState(new BlockPos(x, welt.getMinBuildHeight(), z)).is(Blocks.BEDROCK);
        }
        check(flach, "Weiße Ebene: überall gleich hoch und weiß bis zum Grundgestein");
        boolean leer = true;
        for (MobCategory k : MobCategory.values()) leer &= welt.getBiome(new BlockPos(c, 65, c)).value().getMobSettings().getMobs(k).isEmpty();
        check(leer, "Weiße Ebene: nichts spawnt");

        // Die Würfel: vier je Universum, 27 Blöcke, weit weg von der Ankunft und vom Rand
        boolean lage = true;
        double naechster = Double.MAX_VALUE;
        for (int cell = 0; cell < 50; cell++) {
            UniverseId u = new UniverseId(UniverseType.WEISSE_EBENE, cell, -cell);
            for (int i = 0; i < WeisseEbene.anzahl(); i++) {
                BlockPos w = WeisseEbene.wuerfel(u, i);
                lage &= u.equals(Multiverse.at(welt, w)) && !Multiverse.inBorder(UniverseType.WEISSE_EBENE, w.getX() + 2, w.getZ() + 2) && !Multiverse.inBorder(UniverseType.WEISSE_EBENE, w.getX() - 2, w.getZ() - 2);
                naechster = Math.min(naechster, Math.hypot(w.getX() - Multiverse.cellCenter(UniverseType.WEISSE_EBENE, cell), w.getZ() - Multiverse.cellCenter(UniverseType.WEISSE_EBENE, -cell)));
            }
        }
        check(lage && naechster > 250, "Würfel: liegen im Universum, nie näher als 250 Blöcke an der Mitte (" + (int) naechster + ")");
        BlockPos w = WeisseEbene.wuerfel(id, 0);
        int schwarz = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            welt.getChunk(w.getX() + dx >> 4, w.getZ() + dz >> 4);
            for (int dy = -1; dy <= 2; dy++) if (welt.getBlockState(w.offset(dx, dy, dz)).is(ModHimmel.SCHWARZER_WUERFEL.get())) schwarz++;
        }
        check(schwarz == 27, "Würfel: 3 × 3 × 3 Blöcke, steht auf dem Boden (" + schwarz + ")");
        Vec3 davor = new Vec3(w.getX() + 20, 65, w.getZ());
        check(w.equals(WeissesHerz.naechster(welt, id, davor)), "Herzschlag: führt zum nächsten Würfel");
        check(WeissesHerz.takt(0) < WeissesHerz.takt(200) && WeissesHerz.lautstaerke(10) > WeissesHerz.lautstaerke(200) && WeissesHerz.lautstaerke(400) > 0,
                "Herzschlag: näher heißt schneller und lauter");
        welt.setBlockAndUpdate(w, Blocks.AIR.defaultBlockState());
        check(!w.equals(WeissesHerz.naechster(welt, id, davor)) && MultiverseData.get(server).record(id).wuerfel == 1, "Herzschlag: verstummt, wenn der Würfel weg ist");
        check(server.getRecipeManager().byKey(dev.riftverse.Riftverse.id("garagen_werkbank/tarnumhang")).isPresent(), "Tarnumhang: Rezept geladen");
    }

    private static void umhang(MinecraftServer server) {
        ServerLevel o = server.overworld();
        Husk h = EntityType.HUSK.create(o);
        if (h == null) return;
        h.moveTo(0, 100, 0);
        double ohne = h.getVisibilityPercent(null);
        h.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModHimmel.TARNUMHANG.get()));
        double mit = h.getVisibilityPercent(null);
        check(Math.abs(mit - ohne * Tarnumhang.SICHT) < 1e-6, "Tarnumhang: nur noch ein Viertel der Sichtweite (" + ohne + " zu " + mit + ")");
    }
}
