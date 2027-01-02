package dev.riftverse.devtest;

import dev.riftverse.klippen.Banshee;
import dev.riftverse.klippen.Hirtenhund;
import dev.riftverse.klippen.KlippenBestand;
import dev.riftverse.klippen.Klippenbewohner;
import dev.riftverse.klippen.Klippenrind;
import dev.riftverse.klippen.Klippenwetter;
import dev.riftverse.klippen.Papageitaucher;
import dev.riftverse.klippen.Ruderboot;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModKlippen;
import dev.riftverse.tech.BiomasseKesselBlockEntity;
import dev.riftverse.tech.WindradBlockEntity;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.KlippenPlan;
import dev.riftverse.universe.weite.Klippenland;
import dev.riftverse.universe.weite.Landschaft.Ort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import static dev.riftverse.devtest.RauchTest.check;

/** Rauchtest für Meilenstein 14d-1: Inseln, Klippen, Bauten, Wetter und Bewohner der Irischen Klippenwelt, Torf, Windrad, Ruderboot. */
final class RauchTestM14d {
    private static ServerLevel welt;
    private static KlippenPlan plan;
    private static KlippenPlan.Weiler weiler;
    private static KlippenPlan.Abtei abtei;
    private static Banshee banshee;
    private static Ruderboot boot;
    private static int ticks = -1, da0;
    private static boolean fertig = true;

    private RauchTestM14d() {
    }

    static boolean fertig() {
        return fertig;
    }

    static void aufbauen(MinecraftServer server) {
        RauchTestM12b.dateien("papageitaucher", "stehen", "gehen", "fliegen");
        RauchTestM12b.dateien("klippenrind", "stehen", "gehen", "grasen");
        RauchTestM12b.dateien("hirtenhund", "stehen", "gehen", "rennen", "lauern", "bellen");
        RauchTestM12b.dateien("klippenbewohner", "stehen", "gehen", "winken", "reden");
        RauchTestM12b.dateien("banshee", "schweben", "jagen", "heulen");
        welt = server.getLevel(UniverseType.KLIPPEN.dimension());
        check(welt != null, "14d: die Irische Klippenwelt ist geladen");
        if (welt == null) return;
        check(UniverseType.KLIPPEN.weight() == 7 && UniverseType.KLIPPEN.groesse() == UniverseType.STEPPE.groesse(), "14d: Gewicht 7, so groß wie die Steppe");
        inseln();
        wetter();
        brennstoff();
        bauten();
        windrad();
        ticks = 0;
        fertig = false;
    }

    private static KlippenPlan plan(int i) {
        return ((GenomGelaende) UniverseProfile.get(new UniverseId(UniverseType.KLIPPEN, i, -i)).gelaende).plan().klippen();
    }

    private static void inseln() {
        boolean ankunft = true, rand = true, alle = true, hoch = true, licht = true;
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            UniverseId id = new UniverseId(UniverseType.KLIPPEN, i, -i);
            KlippenPlan p = plan(i);
            Klippenland l = p.land();
            EnumSet<Ort> orte = EnumSet.noneOf(Ort.class);
            int meer = 0, punkte = 0;
            double klippe = 0;
            for (int x = 120; x < 12170; x += 48) for (int z = 120; z < 12170; z += 48) {
                double k = l.kueste(id.minX() + x, id.minZ() + z);
                Ort o = l.ort(id.minX() + x, id.minZ() + z);
                orte.add(o);
                punkte++;
                if (k < 0) meer++;
                if (k > 0 && k < 30 && o == Ort.HOCHKLIPPE) klippe = Math.max(klippe, l.hoehe(id.minX() + x, id.minZ() + z) - l.spiegel);
                if (Math.min(Math.min(x, z), Math.min(12288 - x, 12288 - z)) < 260) rand &= k < 0;
            }
            // Fließt dort gerade ein Bach, sucht die Kanone bis zu 32 Blöcke weit nach trockenem Boden
            boolean trocken = false;
            for (int x = -24; x <= 24; x += 6) for (int z = -24; z <= 24; z += 6) trocken |= l.hoehe(id.mitteX() + x, id.mitteZ() + z) > l.spiegel + 2;
            ankunft &= l.kueste(id.mitteX(), id.mitteZ()) > 200 && trocken;
            alle &= orte.size() == 9;
            hoch &= klippe > 110;
            licht &= p.leuchttuerme().size() >= 4;
            s.append(meer * 100 / punkte).append(" % Meer, Klippe ").append((int) klippe).append(", ").append(p.leuchttuerme().size()).append(" Leuchttürme; ");
        }
        check(ankunft, "14d: man kommt immer auf festem Land an");
        check(rand, "14d: am Rand ist rundum offenes Meer");
        check(alle, "14d: jede Klippenwelt hat alle neun Landschaften");
        check(hoch && licht, "14d: hohe Klippen und Leuchttürme (" + s + ")");
        KlippenPlan a = plan(0);
        UniverseProfile.cacheLeeren();
        KlippenPlan b = plan(0);
        boolean gleich = a != b && a.leuchttuerme().equals(b.leuchttuerme());
        int mx = a.land().minX(), mz = a.land().minZ();
        for (int k = 0; k < 12000; k += 7) gleich &= a.hoehe(mx + k, mz + 12287 - k) == b.hoehe(mx + k, mz + 12287 - k);
        check(gleich, "14d: zweimal berechnet, genau gleich");
    }

    private static void wetter() {
        int[] n = new int[5];
        boolean glatt = true;
        for (long a = 0; a < 800; a++) n[Klippenwetter.lage(a).ordinal()]++;
        Klippenwetter.Stand vor = Klippenwetter.stand(0);
        for (int t = 1; t < 400_000; t += 1) {
            Klippenwetter.Stand s = Klippenwetter.stand(t);
            glatt &= Math.abs(s.regen() - vor.regen()) < 0.01f && Math.abs(s.nebel() - vor.nebel()) < 0.01f && Math.abs(s.wind() - vor.wind()) < 0.01f;
            vor = s;
        }
        boolean alle = true;
        for (int k : n) alle &= k > 40;
        check(alle && glatt, "14d: Sonne, Wolken, Nebel, Regen und Sturm lösen sich weich ab " + java.util.Arrays.toString(n));
        check(Klippenwetter.lage(0) == Klippenwetter.Lage.SONNE, "14d: der erste Morgen ist sonnig");
    }

    private static void brennstoff() {
        ItemStack ziegel = new ItemStack(ModKlippen.TORFZIEGEL.get()), kohle = new ItemStack(net.minecraft.world.item.Items.COAL);
        check(ziegel.getBurnTime(RecipeType.SMELTING) == 5 * kohle.getBurnTime(RecipeType.SMELTING) && new ItemStack(ModKlippen.TORFSTAPEL.get()).getBurnTime(RecipeType.SMELTING) == 10 * ziegel.getBurnTime(RecipeType.SMELTING),
                "14d: Torf brennt fünfmal so lange wie Kohle (" + ziegel.getBurnTime(RecipeType.SMELTING) + " Ticks)");
        check(BiomasseKesselBlockEntity.burnDuration(ziegel) == 1000, "14d: Torf geht auch im Biomasse-Kessel");
    }

    private static void bauten() {
        plan = plan(0);
        Klippenland l = plan.land();
        int m = Multiverse.cellCenter(UniverseType.KLIPPEN, 0);
        Comparator<int[]> nah = Comparator.comparingDouble(p -> Math.hypot(p[0] - m, p[1] - m));
        List<KlippenPlan.Weiler> w = plan.weilerNahe(m, m, 1800);
        List<KlippenPlan.Abtei> a = plan.abteienNahe(m, m, 2600);
        check(!w.isEmpty() && !a.isEmpty(), "14d: Weiler (" + w.size() + ") und Abteien (" + a.size() + ") rund um die Ankunft");
        if (w.isEmpty() || a.isEmpty()) return;
        weiler = w.stream().min((p, q) -> nah.compare(new int[]{p.x(), p.z()}, new int[]{q.x(), q.z()})).get();
        abtei = a.stream().min((p, q) -> nah.compare(new int[]{p.x(), p.z()}, new int[]{q.x(), q.z()})).get();
        for (int cx = -4; cx <= 4; cx++) for (int cz = -4; cz <= 4; cz++) welt.setChunkForced((weiler.x() >> 4) + cx, (weiler.z() >> 4) + cz, true);
        for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) welt.setChunkForced((abtei.x() >> 4) + cx, (abtei.z() >> 4) + cz, true);
        int putz = 0, reet = 0, tuer = 0, bett = 0, kiste = 0;
        for (KlippenPlan.Haus h : weiler.haeuser()) {
            for (BlockPos p : BlockPos.betweenClosed(h.x() - h.r(), h.y() - 1, h.z() - h.r(), h.x() + h.r(), h.y() + 12, h.z() + h.r())) {
                BlockState s = welt.getBlockState(p);
                if (s.is(ModKlippen.KALKPUTZ.get())) putz++;
                if (s.is(ModKlippen.REET.get()) || s.is(ModKlippen.REET_TREPPE.get())) reet++;
                if (s.getBlock() instanceof DoorBlock) tuer++;
                if (s.getBlock() instanceof BedBlock) bett++;
                if (welt.getBlockEntity(p) instanceof RandomizableContainerBlockEntity k && k.getLootTable() != null) kiste++;
            }
        }
        int n = weiler.haeuser().size();
        check(putz > 60 && reet > n * 20 && tuer >= 2 && bett >= 2 && kiste > 0, "14d: " + n + " Häuser mit Putz (" + putz + "), Reet (" + reet + "), Türen (" + tuer + "), Betten (" + bett + ") und Kisten (" + kiste + ")");
        int stein = 0, schatz = 0;
        for (BlockPos p : BlockPos.betweenClosed(abtei.x() - 24, abtei.y() - 7, abtei.z() - 24, abtei.x() + 24, abtei.y() + 26, abtei.z() + 24)) {
            if (welt.getBlockState(p).is(ModKlippen.BRUCHSTEIN.get())) stein++;
            if (welt.getBlockEntity(p) instanceof RandomizableContainerBlockEntity k && k.getLootTable() != null) {
                var tisch = welt.getServer().reloadableRegistries().getLootTable(k.getLootTable());
                if (tisch != net.minecraft.world.level.storage.loot.LootTable.EMPTY) schatz++;
            }
        }
        check(stein > 200 && schatz > 0, "14d: die Abteiruine steht (" + stein + " Steine) und hat eine Kiste (" + schatz + ")");
        KlippenPlan.Leuchtturm t = plan.leuchttuerme().stream().min((p, q) -> nah.compare(new int[]{p.x(), p.z()}, new int[]{q.x(), q.z()})).get();
        welt.getChunk(t.x() >> 4, t.z() >> 4);
        check(welt.getBlockState(new BlockPos(t.x(), t.licht(), t.z())).is(ModKlippen.LEUCHTFEUER.get()), "14d: oben im Leuchtturm brennt das Leuchtfeuer");
        // Meer: Wasser bis zum Spiegel, keine Luftlöcher darunter
        int wasser = 0, loch = 0;
        UniverseId id = new UniverseId(UniverseType.KLIPPEN, 0, 0);
        for (int i = 0; i < 12; i++) {
            int x = id.minX() + 60 + i * 16, z = id.minZ() + 900;
            for (int y = (int) l.spiegel - 1; y > l.spiegel - 6; y--) {
                if (welt.getBlockState(new BlockPos(x, y, z)).is(Blocks.WATER)) wasser++;
                else if (welt.getBlockState(new BlockPos(x, y, z)).isAir()) loch++;
            }
        }
        check(wasser > 40 && loch == 0, "14d: das Meer ist randvoll (" + wasser + ", " + loch + " Löcher)");
    }

    private static void windrad() {
        int unten = WindradBlockEntity.leistung(welt, 30), mitte = WindradBlockEntity.leistung(welt, 130), oben = WindradBlockEntity.leistung(welt, 230);
        check(unten == 0 && mitte > 0 && oben > mitte && oben <= WindradBlockEntity.SPITZE, "14d: das Windrad bringt oben mehr (" + unten + ", " + mitte + ", " + oben + " FE/t)");
        BlockPos p = new BlockPos(Multiverse.cellCenter(UniverseType.KLIPPEN, 0), 330, Multiverse.cellCenter(UniverseType.KLIPPEN, 0));
        welt.getChunk(p.getX() >> 4, p.getZ() >> 4);
        boolean frei = WindradBlockEntity.frei(welt, p, Direction.NORTH);
        welt.setBlockAndUpdate(p.north().above(2), Blocks.STONE.defaultBlockState());
        check(frei && !WindradBlockEntity.frei(welt, p, Direction.NORTH), "14d: der Rotor braucht freien Platz");
        welt.removeBlock(p.north().above(2), false);
    }

    static void tick() {
        if (fertig || ticks < 0) return;
        ticks++;
        if (weiler == null) {
            fertig = true;
            return;
        }
        if (da0 == 0) {
            if (ticks < 60 || ticks % 20 != 0) return;
            if (KlippenBestand.besiedeln(welt, weiler) == 0 && ticks < 1200) return;
            da0 = ticks;
            bewohner();
            tiere();
        }
        if (ticks == da0 + 80) {
            check(boot.isAlive() && boot.getY() > weiler.y() - 20, "14d: das Ruderboot steht auf festem Grund, ohne zu verschwinden");
            check(banshee == null || banshee.isRemoved() || banshee.zustand() == Banshee.WACHT, "14d: ohne Spieler bleibt die Banshee bei ihrer Abtei");
            if (banshee != null) banshee.discard();
            fertig = true;
        }
    }

    private static void bewohner() {
        AABB um = AABB.ofSize(new Vec3(weiler.x(), weiler.y(), weiler.z()), 150, 90, 150);
        List<Klippenbewohner> da = welt.getEntitiesOfClass(Klippenbewohner.class, um);
        boolean handelt = true;
        for (Klippenbewohner b : da) handelt &= b.getOffers().size() >= 5;
        check(da.size() > 1 && handelt, "14d: der Weiler zieht ein und handelt (" + da.size() + " Bewohner)");
        check(welt.getEntitiesOfClass(Hirtenhund.class, um).size() == 1 && welt.getEntitiesOfClass(Sheep.class, um).size() >= 6, "14d: mit Hirtenhund und Schafen");
        check(KlippenBestand.besiedeln(welt, weiler) == 0, "14d: am selben Tag zieht niemand nach");
    }

    private static void tiere() {
        Vec3 m = new Vec3(weiler.x(), weiler.y(), weiler.z());
        KlippenBestand.auffuellen(welt, plan, m, true);
        check(!welt.getEntitiesOfClass(Klippenrind.class, AABB.ofSize(m, 260, 200, 260)).isEmpty(), "14d: schwarze Rinder auf der Weide");
        BlockPos oben = welt.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(abtei.x(), 0, abtei.z()));
        Papageitaucher v = ModEntities.PAPAGEITAUCHER.get().spawn(welt, oben, MobSpawnType.COMMAND);
        check(v != null, "14d: ein Papageitaucher lässt sich setzen");
        if (v != null) v.auffliegen();
        banshee = ModEntities.BANSHEE.get().spawn(welt, oben, MobSpawnType.COMMAND);
        check(banshee != null, "14d: eine Banshee lässt sich setzen");
        boot = new Ruderboot(welt, m.x, welt.getHeight(Heightmap.Types.MOTION_BLOCKING, weiler.x(), weiler.z()) + 0.5, m.z);
        welt.addFreshEntity(boot);
        check(boot.getDropItem() == ModKlippen.RUDERBOOT.get(), "14d: das Ruderboot gibt sich selbst zurück");
    }
}
