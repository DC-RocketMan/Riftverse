package dev.riftverse.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Bringt den Strom zu den Blöcken (M13-16). Geht ein Generator an, läuft eine Welle vom Kraftwerk durch die ganze Grube und
 * schaltet Lampen, Bänder und Gleise der Reihe nach ein. Chunks, die später geladen werden, gleichen sich beim Laden an,
 * und mit Einbruch der Nacht gehen die Flutlichter an.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class MinenTakt {
    /** So schnell läuft die Welle (Blöcke je Tick). */
    private static final double TEMPO = 3.5;
    /** Höchstens so viele Blöcke schalten je Tick um; jeder kostet ein Licht-Update. */
    private static final int JE_TICK = 160;

    private static final LongLinkedOpenHashSet geladen = new LongLinkedOpenHashSet(), offen = new LongLinkedOpenHashSet();
    private static final List<Welle> wellen = new ArrayList<>();
    private static boolean warNacht;

    private static final class Welle {
        final BlockPos von;
        final List<BlockPos> ziele;
        double r;
        int i;

        Welle(BlockPos von, List<BlockPos> ziele) {
            this.von = von;
            this.ziele = ziele;
        }
    }

    private MinenTakt() {
    }

    @SubscribeEvent
    public static void laden(ChunkEvent.Load e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !MinenStrom.istMine(l)) return;
        long k = e.getChunk().getPos().toLong();
        synchronized (geladen) {
            geladen.add(k);
            offen.add(k);
        }
    }

    @SubscribeEvent
    public static void entladen(ChunkEvent.Unload e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !MinenStrom.istMine(l)) return;
        synchronized (geladen) {
            geladen.remove(e.getChunk().getPos().toLong());
            offen.remove(e.getChunk().getPos().toLong());
        }
    }

    @SubscribeEvent
    public static void weltZu(LevelEvent.Unload e) {
        if (!(e.getLevel() instanceof ServerLevel l) || !MinenStrom.istMine(l)) return;
        synchronized (geladen) {
            geladen.clear();
            offen.clear();
        }
        wellen.clear();
        warNacht = false;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !MinenStrom.istMine(level)) return;
        boolean nacht = LumoraVerhalten.istNacht(level);
        MinenStrom strom = MinenStrom.von(level);
        if (nacht != warNacht) {
            warNacht = nacht;
            if (strom.anzahl() > 0) synchronized (geladen) {
                offen.addAll(geladen);
            }
        }
        // Wellen
        int frei = JE_TICK;
        for (int n = wellen.size() - 1; n >= 0; n--) {
            Welle w = wellen.get(n);
            w.r += TEMPO;
            int vorher = w.i;
            while (w.i < w.ziele.size() && frei > 0) {
                BlockPos p = w.ziele.get(w.i);
                if (p.distSqr(w.von) > w.r * w.r) break;
                if (level.isLoaded(p) && angleichen(level, p, strom, nacht)) frei--;
                w.i++;
            }
            if (w.i > vorher && level.getGameTime() % 3 == 0) {
                BlockPos p = w.ziele.get(w.i - 1);
                level.playSound(null, p, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 2.5f, 0.55f + level.random.nextFloat() * 0.2f);
            }
            if (w.i >= w.ziele.size()) wellen.remove(n);
        }
        // Frisch geladene Chunks und der Wechsel zur Nacht
        for (int k = 0; k < 6; k++) {
            long c;
            synchronized (geladen) {
                if (offen.isEmpty()) return;
                c = offen.removeFirstLong();
            }
            ChunkPos cp = new ChunkPos(c);
            LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x, cp.z);
            if (chunk == null) continue;
            boolean spaeter = false;
            for (BlockPos p : stromBloecke(chunk)) {
                if (!wellen.isEmpty() && inWelle(p)) spaeter = true;
                else angleichen(level, p, strom, nacht);
            }
            // Während der Welle geladen: noch einmal nachsehen, wenn sie hier vorbei ist
            if (spaeter) synchronized (geladen) {
                offen.addAndMoveToLast(c);
            }
        }
    }

    /** Noch nicht erreichte Stellen einer laufenden Welle bleiben dunkel. */
    private static boolean inWelle(BlockPos p) {
        int netz = MinenStrom.netz(p);
        for (Welle w : wellen) if (MinenStrom.netz(w.von) == netz && p.distSqr(w.von) > w.r * w.r) return true;
        return false;
    }

    private static boolean angleichen(ServerLevel level, BlockPos p, MinenStrom strom, boolean nacht) {
        BlockState s = level.getBlockState(p);
        if (!(s.getBlock() instanceof StromBlock b)) return false;
        BlockState neu = b.mitStrom(s, strom.hat(MinenStrom.netz(p)), nacht);
        if (neu == s) return false;
        level.setBlock(p, neu, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return true;
    }

    private static List<BlockPos> stromBloecke(LevelChunk chunk) {
        List<BlockPos> out = new ArrayList<>();
        LevelChunkSection[] sec = chunk.getSections();
        for (int i = 0; i < sec.length; i++) {
            LevelChunkSection s = sec[i];
            if (s.hasOnlyAir() || !s.maybeHas(st -> st.getBlock() instanceof StromBlock)) continue;
            int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                if (s.getBlockState(x, y, z).getBlock() instanceof StromBlock) {
                    out.add(new BlockPos(chunk.getPos().getMinBlockX() + x, y0 + y, chunk.getPos().getMinBlockZ() + z));
                }
            }
        }
        return out;
    }

    /** Schaltet das Netz dieser Stelle ein oder aus und schickt die Welle los. */
    public static void schalten(ServerLevel level, BlockPos von, boolean an) {
        int netz = MinenStrom.netz(von);
        MinenStrom.von(level).setzen(netz, an);
        List<BlockPos> ziele = new ArrayList<>();
        long[] chunks;
        synchronized (geladen) {
            chunks = geladen.toLongArray();
        }
        for (long c : chunks) {
            LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(c), ChunkPos.getZ(c));
            if (chunk == null) continue;
            for (BlockPos p : stromBloecke(chunk)) if (MinenStrom.netz(p) == netz) ziele.add(p);
        }
        ziele.sort(Comparator.comparingDouble(p -> p.distSqr(von)));
        wellen.add(new Welle(von.immutable(), ziele));
    }

    /** Läuft gerade noch eine Welle? (Rauchtest) */
    public static boolean unterwegs() {
        return !wellen.isEmpty();
    }
}
