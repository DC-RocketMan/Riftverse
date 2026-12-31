package dev.riftverse.devtest;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.Foerderkorb;
import dev.riftverse.minen.Grubengenerator;
import dev.riftverse.minen.MinenNotizen;
import dev.riftverse.minen.MinenStrom;
import dev.riftverse.minen.MinenTakt;
import dev.riftverse.minen.StromBlock;
import dev.riftverse.minen.StromLicht;
import dev.riftverse.recipe.MachineRecipeInput;
import dev.riftverse.registry.ModItems;
import dev.riftverse.registry.ModMinen;
import dev.riftverse.tech.MachineKind;
import dev.riftverse.universe.Einzigartig;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.minen.MinenBau;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dev.riftverse.devtest.RauchTest.check;

/**
 * Rauchtest für Meilenstein 13a (Verlassene Minen, die Welt): feste Karte mit fünf riesigen Gruben, alle Biome, Ankunft auf
 * dem Bagger, Bauwerke, Stollen und Schlund in echten Chunks. Danach wird der Generator repariert: Die Lampen müssen
 * angehen, das Förderband trägt, der Förderkorb fährt zur ersten Sohle.
 */
final class RauchTestM13a {
    private static ServerLevel welt;
    private static MinenGelaende g;
    private static int ticks = -1;
    private static BlockPos generator, lampe;
    private static Foerderkorb korb;
    private static ItemEntity fracht;
    private static double frachtStart;
    private static boolean fertig = true;

    private RauchTestM13a() {
    }

    static boolean fertig() {
        return fertig;
    }

    static void aufbauen(MinecraftServer server) {
        UniverseType t = UniverseType.VERLASSENE_MINEN;
        check(t.einzigartig() && t.gunTier() == 1 && t.weight() == 4 && t.minY() == -192 && t.height() == 448,
                "13a: Verlassene Minen einzigartig, ab Mk I, Gewicht 4 (M13-07)");
        if (!(UniverseProfile.get(Einzigartig.id(t)).gelaende instanceof MinenGelaende gel)) {
            check(false, "13a: eigenes Gelände");
            return;
        }
        g = gel;

        // --- Feste Karte (M13-02) ---------------------------------------------------------------------
        long riesen = g.gruben().stream().filter(MinenGelaende.Grube::riese).count();
        int flachste = g.gruben().stream().filter(MinenGelaende.Grube::riese).mapToInt(MinenGelaende.Grube::tiefe).min().orElse(0);
        check(riesen == 5 && flachste >= 160 && g.gruben().size() >= 12, "13a: " + riesen + " riesige Gruben, mindestens " + flachste + " tief, "
                + (g.gruben().size() - riesen) + " kleinere");
        MinenGelaende g2 = new MinenGelaende(0, 0, g.regionen());
        check(g2.gruben().equals(g.gruben()) && g2.stollen().equals(g.stollen()) && g2.werke().equals(g.werke()), "13a: die Karte ist fest");
        check(g.schaechte().size() == 5 && g.schaechte().stream().allMatch(s -> s.halte().size() == 4), "13a: fünf Schächte mit je vier Haltestellen");
        Set<String> arten = new HashSet<>();
        for (MinenBau.Werk w : g.werke()) arten.add(w.art());
        check(arten.containsAll(List.of("bagger", "foerderturm", "kraftwerk", "brecher", "bandbruecke", "kran", "kipper", "zug", "baracke", "kapelle", "wasserturm", "bohrer")),
                "13a: alle Bauwerke geplant (" + g.werke().size() + " Stück: " + arten + ")");

        // --- Biome (M13-04, M13-05) ---------------------------------------------------------------------
        var reg = server.registryAccess().registryOrThrow(Registries.BIOME);
        StringBuilder fehlt = new StringBuilder();
        for (MinenGelaende.Region r : MinenGelaende.Region.values()) {
            if (!reg.containsKey(ResourceLocation.fromNamespaceAndPath(Riftverse.MODID, r.biom))) fehlt.append(' ').append(r.biom);
        }
        check(fehlt.isEmpty(), "13a: alle acht Biome registriert" + fehlt);
        welt = server.getLevel(t.dimension());
        check(welt != null, "13a: Dimension geladen");
        if (welt == null) return;

        // --- Ankunft auf dem Ausleger (M13-06) ------------------------------------------------------------
        BlockPos ank = Einzigartig.of(t).ankunft();
        welt.getChunk(ank.getX() >> 4, ank.getZ() >> 4);
        int steg = welt.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ank.getX(), ank.getZ());
        int unten = (int) g.hoehe(ank.getX(), ank.getZ());
        check(steg >= 137 && steg <= 145 && steg - unten > 10, "13a: Ankunft auf dem Ausleger (Y " + steg + ", Boden darunter Y " + unten + ")");
        BlockPos landung = dev.riftverse.portal.RiftTravel.findSafe(welt, ank, 8, false);
        check(landung.getY() >= 137 && landung.closerThan(ank.atY(landung.getY()), 8), "13a: gelandet wird auf dem Ausleger (" + landung.toShortString() + ")");

        // --- Blöcke in echten Chunks ---------------------------------------------------------------------
        Map<Block, Integer> bagger = zaehlen(g.baggerX(), g.baggerZ(), 2);
        check(bagger.getOrDefault(ModMinen.MASCHINENBLECH.get(), 0) > 400 && bagger.getOrDefault(ModMinen.STAHLTRAEGER.get(), 0) > 400, "13a: Bagger steht ("
                + bagger.getOrDefault(ModMinen.MASCHINENBLECH.get(), 0) + " Maschinenblech, " + bagger.getOrDefault(ModMinen.STAHLTRAEGER.get(), 0) + " Träger)");
        MinenGelaende.Grube b = g.gruben().get(0);
        Map<Block, Integer> sohle = zaehlen(b.x() + 40, b.z(), 1);
        check(sohle.getOrDefault(Blocks.WATER, 0) > 1500, "13a: geflutete Sohle (" + sohle.getOrDefault(Blocks.WATER, 0) + " Wasser)");
        MinenGelaende.Stollen st = g.stollen().stream().filter(MinenGelaende.Stollen::haupt).findFirst().orElseThrow();
        Map<Block, Integer> gang = zaehlen((st.x0() + st.x1()) / 2, (st.z0() + st.z1()) / 2, 1);
        check(gang.getOrDefault(ModMinen.GRUBENGLEIS.get(), 0) > 20 && gang.getOrDefault(Blocks.STRIPPED_SPRUCE_LOG, 0) > 20, "13a: Stollen mit Gleis und Ausbau");
        Map<Block, Integer> tief = zaehlen(b.x() + 60, b.z() - 120, 1);
        check(tief.getOrDefault(ModMinen.TIEFENERZ.get(), 0) > 150, "13a: Tiefenerz im Schlund (" + tief.getOrDefault(ModMinen.TIEFENERZ.get(), 0) + " Blöcke)");
        int hohl = 0;
        for (int y = -180; y < -95; y++) if (welt.getBlockState(new BlockPos(b.x() + 60, y, b.z() - 120)).isAir()) hohl++;
        check(hohl > 25, "13a: große Halle im Schlund (" + hohl + " Blöcke hoch)");

        // --- Rezept und Notizen (M13-17, M13-28) ------------------------------------------------------------
        var rezept = server.getRecipeManager().getRecipeFor(MachineKind.ERZMUEHLE.recipeType(),
                new MachineRecipeInput(List.of(new ItemStack(ModMinen.ROHES_TIEFENERZ.get())), ""), welt).orElse(null);
        check(rezept != null && rezept.value().allOutputs().size() == 3, "13a: Tiefenerz gibt in der Erzmühle Eisen, Kupfer und Zinn");
        check(MinenNotizen.buch(12).has(DataComponents.WRITTEN_BOOK_CONTENT), "13a: Notizen sind lesbare Bücher");

        // --- Kraftwerk: Generator suchen und reparieren (M13-16) ----------------------------------------------
        int[] kw = g.kraftwerkOrt(b);
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            welt.setChunkForced((kw[0] >> 4) + i, (kw[1] >> 4) + k, true);
            ChunkAccess c = welt.getChunk((kw[0] >> 4) + i, (kw[1] >> 4) + k);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 120; y < 150; y++) {
                BlockPos p = new BlockPos(c.getPos().getMinBlockX() + x, y, c.getPos().getMinBlockZ() + z);
                BlockState s = c.getBlockState(p);
                if (s.is(ModMinen.GRUBENGENERATOR.get())) generator = p;
                if (s.is(ModMinen.GRUBENLAMPE.get())) lampe = p;
            }
        }
        check(generator != null && lampe != null, "13a: Generator und Lampen im Kraftwerk (" + generator + ")");
        check(Grubengenerator.passt(0, new ItemStack(ModItems.EISEN_PLATTE.get())) && Grubengenerator.passt(1, new ItemStack(ModItems.KUPFERDRAHT.get()))
                && Grubengenerator.passt(2, new ItemStack(ModMinen.KEILRIEMEN.get())) && Grubengenerator.passt(3, new ItemStack(Items.COAL))
                && !Grubengenerator.passt(0, new ItemStack(Items.COAL)), "13a: Reparatur braucht Platten, Draht, Keilriemen, Kohle in dieser Reihenfolge");
        int kisten = 0, pulte = 0;
        MinenBau.Werk buero = g.werke().stream().filter(w -> w.art().equals("baracke") && w.a() == 2).findFirst().orElse(null);
        if (buero != null) for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            for (var be : welt.getChunk((buero.x() >> 4) + i, (buero.z() >> 4) + k).getBlockEntities().values()) {
                if (be instanceof RandomizableContainerBlockEntity) kisten++;
                if (be instanceof LecternBlockEntity l && l.hasBook()) pulte++;
            }
        }
        check(kisten > 0 && pulte > 0, "13a: Büro mit Kisten (" + kisten + ") und Notiz auf dem Pult (" + pulte + ")");
        MinenGelaende.Schacht s = g.schaechte().get(0);
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) welt.setChunkForced((s.x() >> 4) + i, (s.z() >> 4) + k, true);
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) welt.getChunk((s.x() >> 4) + i, (s.z() >> 4) + k);
        fertig = false;
        ticks = 0;
    }

    /** Läuft mit dem Servertakt mit. */
    static void tick() {
        if (fertig || ticks < 0) return;
        ticks++;
        if (ticks == 40) {
            check(!welt.getBlockState(lampe).getValue(StromLicht.AN), "13a: ohne Strom bleiben die Lampen dunkel");
            welt.setBlock(generator, welt.getBlockState(generator).setValue(Grubengenerator.STUFE, 4), 3);
            Grubengenerator.einschalten(welt, generator);
            check(MinenStrom.von(welt).hat(0) && !MinenStrom.von(welt).hat(1), "13a: nur Grube Barbara hat Strom");
        } else if (ticks == 120) {
            check(welt.getBlockState(lampe).getValue(StromLicht.AN) && welt.getBlockState(lampe).getLightEmission() == 15, "13a: Lampen im Kraftwerk brennen");
            MinenGelaende.Schacht s = g.schaechte().get(0);
            List<Foerderkorb> l = welt.getEntitiesOfClass(Foerderkorb.class, new AABB(s.x() - 4, -192, s.z() - 4, s.x() + 5, 255, s.z() + 5));
            check(l.size() == 1, "13a: ein Förderkorb im Schacht (" + l.size() + ")");
            if (!l.isEmpty()) {
                korb = l.get(0);
                check(korb.fahren(false), "13a: Förderkorb fährt los");
            }
            // Förderband unter ein Stück Kohle legen
            BlockPos band = generator.above(6).north(2);
            for (int i = 0; i < 6; i++) welt.setBlock(band.east(i), ModMinen.FOERDERBAND.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.EAST), 3);
            fracht = new ItemEntity(welt, band.getX() + 0.5, band.getY() + 1.1, band.getZ() + 0.5, new ItemStack(Items.COAL), 0, 0, 0);
            frachtStart = fracht.getX();
            welt.addFreshEntity(fracht);
            // Maschinen mit Strom: Flutlicht, Gleis und Brecher auf dem Dach des Kraftwerks
            BlockPos dach = generator.above(8);
            BlockState flut = ModMinen.FLUTLICHT.get().defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, net.minecraft.core.Direction.EAST);
            StromBlock b = ModMinen.FLUTLICHT.get();
            check(b.mitStrom(flut, true, true).getValue(StromLicht.AN) && !b.mitStrom(flut, true, false).getValue(StromLicht.AN)
                    && !b.mitStrom(flut, false, true).getValue(StromLicht.AN), "13a: Flutlicht brennt nur mit Strom und bei Nacht");
            BlockPos frei = dach.above(30);
            welt.setBlock(frei, flut.setValue(StromLicht.AN, false), 2);
            welt.setBlock(frei, flut.setValue(StromLicht.AN, true), 2);
            check(lichter(frei) >= 1, "13a: Flutlicht macht den Boden hell");
            welt.setBlock(frei, flut.setValue(StromLicht.AN, false), 2);
            check(lichter(frei) == 0, "13a: ausgeschaltet verschwindet das Bodenlicht");
            welt.removeBlock(frei, false);
            for (var r : List.of(ModMinen.GRUBENGLEIS.get(), ModMinen.BRECHER.get(), ModMinen.FOERDERBAND.get(), ModMinen.SCHAUFELRAD.get())) {
                BlockState aus = ((StromBlock) r).mitStrom(r.defaultBlockState(), false, false);
                check(((StromBlock) r).mitStrom(aus, true, false) != aus, "13a: " + r.getName().getString() + " hört auf den Strom");
            }
            mahlen(dach.above(4));
        } else if (ticks == 170) {
            check(fracht.getX() - frachtStart > 1.5, "13a: das Förderband trägt (" + String.format(java.util.Locale.ROOT, "%.1f", fracht.getX() - frachtStart) + " Blöcke)");
        } else if (ticks >= 420) {
            check(!MinenTakt.unterwegs(), "13a: Stromwelle ist durchgelaufen");
            if (korb != null) {
                int halt = g.schaechte().get(0).halte().get(1) + 1;
                check(Math.abs(korb.getY() - halt) < 0.1 && korb.steht(), "13a: Förderkorb hält an der ersten Sohle (Y " + korb.getY() + ", soll " + halt + ")");
            }
            fertig = true;
        }
    }

    /** Unsichtbare Lichtblöcke auf dem Strahl eines Flutlichts nach Osten. */
    private static int lichter(BlockPos von) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(von.offset(0, -40, -1), von.offset(46, 0, 1))) if (welt.getBlockState(p).is(Blocks.LIGHT)) n++;
        return n;
    }

    /** Ein Klick mit rohem Tiefenerz auf einen laufenden Brecher. */
    private static void mahlen(BlockPos pos) {
        BlockState brecher = ModMinen.BRECHER.get().defaultBlockState().setValue(StromLicht.AN, true);
        welt.setBlock(pos, brecher, 2);
        var spieler = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(welt);
        ItemStack erz = new ItemStack(ModMinen.ROHES_TIEFENERZ.get(), 2);
        brecher.useItemOn(erz, welt, spieler, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.NORTH, pos, false));
        int staub = welt.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).size();
        check(erz.getCount() == 1 && staub >= 2, "13a: der Brecher mahlt Tiefenerz (" + staub + " Sorten)");
        welt.removeBlock(pos, false);
    }

    private static Map<Block, Integer> zaehlen(int x, int z, int r) {
        Map<Block, Integer> n = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        try {
            for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) {
                ChunkAccess c = welt.getChunk((x >> 4) + i, (z >> 4) + k);
                for (int bx = 0; bx < 16; bx++) for (int bz = 0; bz < 16; bz++) for (int y = welt.getMinBuildHeight(); y < welt.getMaxBuildHeight(); y++) {
                    Block b = c.getBlockState(pos.set(c.getPos().getMinBlockX() + bx, y, c.getPos().getMinBlockZ() + bz)).getBlock();
                    if (b != Blocks.AIR) n.merge(b, 1, Integer::sum);
                }
            }
        } catch (Throwable e) {
            Riftverse.LOGGER.error("13a: Chunks in den Minen fehlgeschlagen", e);
            check(false, "13a: Chunks ohne Fehler erzeugt (" + e + ")");
        }
        return n;
    }
}
