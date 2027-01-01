package dev.riftverse.minen.steiger;

import dev.riftverse.minen.wesen.Steiger;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Streiche des Steigers (K-03). Nichts davon tut weh, und nichts Gebautes geht verloren (K-11). */
public enum Streich {
    /** Die Fackeln hinter einem gehen nacheinander aus; nach einer Weile brennen sie wieder. */
    FACKELN,
    /** Hackenschläge wie ein Echo, das einen Schlag zu lang weitergeht. */
    ECHO,
    /** Hände aus der Wand. */
    HAENDE,
    /** Der Gang hinter einem ist zugemauert. */
    MAUER,
    /** Ein schmales, von Hand gegrabenes Loch, das vorher nicht da war (S-08). */
    LOCH,
    /** Schlurfende Schritte, die einen Moment zu spät stehen bleiben. */
    SCHRITTE,
    /** Ein Atemzug direkt am Ohr. */
    ATEM;

    private static final int FACKEL_DAUER = 500;

    /** Was später noch passiert: Ticks bis dahin und was zu tun ist. */
    private record Plan(long wann, Runnable tun) {
    }

    private static final ArrayDeque<Plan> plaene = new ArrayDeque<>();
    private static final Map<BlockPos, BlockState> fackeln = new HashMap<>();

    static void tick(ServerLevel level) {
        if (plaene.isEmpty()) return;
        long t = level.getGameTime();
        List<Plan> jetzt = new ArrayList<>();
        plaene.removeIf(p -> p.wann <= t && jetzt.add(p));
        jetzt.forEach(p -> p.tun.run());
    }

    /** Bevor die Welt gespeichert und geschlossen wird, steht jede Fackel wieder an ihrem Platz. */
    static void aufraeumen(ServerLevel level) {
        for (BlockPos p : List.copyOf(fackeln.keySet())) fackelZurueck(level, p);
        plaene.clear();
    }

    private static void spaeter(ServerLevel level, int ticks, Runnable tun) {
        plaene.add(new Plan(level.getGameTime() + ticks, tun));
    }

    /** Führt den Streich aus; false, wenn er hier nicht geht. */
    boolean spielen(ServerLevel level, ServerPlayer p) {
        Vec3 zurueck = p.getViewVector(1).multiply(-1, 0, -1);
        zurueck = zurueck.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : zurueck.normalize();
        return switch (this) {
            case FACKELN -> fackelnAus(level, p);
            case ECHO -> echo(level, p, zurueck);
            case HAENDE -> haende(level, p, zurueck);
            case MAUER -> mauer(level, p, zurueck);
            case LOCH -> loch(level, p, zurueck);
            case SCHRITTE -> schritte(level, p, zurueck);
            case ATEM -> {
                Vec3 o = p.getEyePosition().add(zurueck.scale(0.6));
                level.playSound(null, o.x, o.y, o.z, ModSounds.STEIGER_ATEM.get(), SoundSource.HOSTILE, 0.9f, 1f);
                yield true;
            }
        };
    }

    // ------------------------------------------------------------------ einzeln

    private static boolean fackelnAus(ServerLevel level, ServerPlayer p) {
        List<BlockPos> f = new ArrayList<>();
        BlockPos m = p.blockPosition();
        for (BlockPos b : BlockPos.betweenClosed(m.offset(-16, -5, -16), m.offset(16, 6, 16))) {
            BlockState s = level.getBlockState(b);
            if (istFackel(s)) f.add(b.immutable());
        }
        if (f.size() < 2) return false;
        // Von hinten nach vorn: Die Dunkelheit kommt näher
        f.sort(Comparator.comparingDouble(b -> -b.distSqr(m)));
        int n = 0;
        for (BlockPos b : f.subList(0, Math.min(14, f.size()))) {
            spaeter(level, 10 + n * 14, () -> {
                BlockState s = level.getBlockState(b);
                if (!istFackel(s) || fackeln.containsKey(b)) return;
                fackeln.put(b, s);
                level.setBlock(b, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                level.playSound(null, b, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.5f, 0.6f);
                level.sendParticles(ParticleTypes.SMOKE, b.getX() + 0.5, b.getY() + 0.6, b.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.01);
                spaeter(level, FACKEL_DAUER, () -> fackelZurueck(level, b));
            });
            n++;
        }
        return true;
    }

    private static boolean istFackel(BlockState s) {
        return s.getBlock() instanceof TorchBlock || s.getBlock() instanceof WallTorchBlock;
    }

    private static void fackelZurueck(ServerLevel level, BlockPos b) {
        BlockState s = fackeln.remove(b);
        if (s == null) return;
        if (level.getBlockState(b).canBeReplaced() && s.canSurvive(level, b)) level.setBlock(b, s, 3);
        else Block.popResource(level, b, new net.minecraft.world.item.ItemStack(s.getBlock()));
    }

    private static boolean echo(ServerLevel level, ServerPlayer p, Vec3 zurueck) {
        int n = 5 + level.random.nextInt(4);
        for (int i = 0; i < n; i++) {
            // Der letzte Schlag kommt zu spät
            spaeter(level, 6 + i * 9 + (i == n - 1 ? 22 : 0), () -> {
                Vec3 o = p.position().add(zurueck.scale(9)).add(0, 1, 0);
                level.playSound(null, o.x, o.y, o.z, SoundEvents.DEEPSLATE_HIT, SoundSource.HOSTILE, 1.3f, 0.7f);
            });
        }
        return true;
    }

    private static boolean schritte(ServerLevel level, ServerPlayer p, Vec3 zurueck) {
        for (int i = 0; i < 9; i++) {
            int k = i;
            spaeter(level, 8 + i * 11 + (i == 8 ? 10 : 0), () -> {
                Vec3 o = p.position().add(zurueck.scale(8.5 - k * 0.7));
                level.playSound(null, o.x, o.y, o.z, SoundEvents.GRAVEL_STEP, SoundSource.HOSTILE, 0.9f, 0.5f);
            });
        }
        return true;
    }

    /** Die nächste Felswand hinter dem Spieler: erste feste Stelle, dahinter zwei Blöcke Fels. */
    private static boolean haende(ServerLevel level, ServerPlayer p, Vec3 zurueck) {
        double w0 = Math.atan2(zurueck.z, zurueck.x);
        for (int i = 0; i < 14; i++) {
            double w = w0 + (level.random.nextDouble() - 0.5) * 2.2;
            Vec3 r = new Vec3(Math.cos(w), 0, Math.sin(w));
            for (double l = 1.5; l < 7; l += 0.5) {
                Vec3 q = p.position().add(r.scale(l));
                if (level.getBlockState(BlockPos.containing(q).above()).isAir()) continue;
                Vec3 tief = q.add(r.scale(1.15));
                if (l < 2.5 || !natur(level.getBlockState(BlockPos.containing(q).above())) || !level.getBlockState(BlockPos.containing(tief).above()).isSolid()) break;
                Steiger s = ModEntities.STEIGER.get().create(level);
                if (s == null) return false;
                // Auf Brusthöhe greifen die Arme etwa 2,2 Blöcke über dem Boden nach vorn
                s.haende(new Vec3(tief.x, p.getY() - 0.9, tief.z), p.getEyePosition());
                level.addFreshEntity(s);
                level.playSound(null, q.x, q.y + 1, q.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 0.5f, 0.6f);
                wegWennGesehen(level, p, s, 0, 0);
                return true;
            }
        }
        return false;
    }

    private static void wegWennGesehen(ServerLevel level, ServerPlayer p, Steiger s, int alter, int gesehen) {
        spaeter(level, 2, () -> {
            if (s.isRemoved()) return;
            Vec3 d = s.position().add(0, 2, 0).subtract(p.getEyePosition());
            int g = d.normalize().dot(p.getViewVector(1)) > 0.55 ? gesehen + 1 : gesehen;
            // Einen Moment lang sieht man sie noch
            if (g > 7 || alter > 220 || d.length() > 20) {
                level.playSound(null, s.getX(), s.getY() + 2, s.getZ(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 0.8f, 0.6f);
                s.discard();
            } else wegWennGesehen(level, p, s, alter + 1, g);
        });
    }

    /** Füllt den Querschnitt des Gangs fünf bis neun Blöcke hinter dem Spieler mit Bruchstein. Nur Luft wird gefüllt, und nur wenn der Gang eng ist. */
    private static boolean mauer(ServerLevel level, ServerPlayer p, Vec3 zurueck) {
        Direction r = Direction.getNearest(zurueck.x, 0, zurueck.z), quer = r.getClockWise();
        for (int l = 9; l >= 5; l--) {
            BlockPos m = p.blockPosition().relative(r, l);
            if (!level.getBlockState(m).isAir()) continue;
            Set<BlockPos> flaeche = new HashSet<>();
            ArrayDeque<BlockPos> offen = new ArrayDeque<>(List.of(m));
            boolean gut = true;
            while (!offen.isEmpty() && gut) {
                BlockPos b = offen.poll();
                BlockState s = level.getBlockState(b);
                if (flaeche.contains(b) || s.isSolid()) continue;
                // Gleise, Lampen, Kisten: Hier wird nichts zugemauert
                if (!s.isAir() || flaeche.size() >= 16) gut = false;
                flaeche.add(b);
                for (Direction d : new Direction[]{Direction.UP, Direction.DOWN, quer, quer.getOpposite()}) offen.add(b.relative(d));
            }
            if (!gut) continue;
            for (BlockPos b : flaeche) level.setBlock(b, (level.random.nextInt(3) == 0 ? Blocks.TUFF : Blocks.COBBLED_DEEPSLATE).defaultBlockState(), 3);
            level.playSound(null, m, SoundEvents.DEEPSLATE_PLACE, SoundSource.HOSTILE, 1f, 0.5f);
            return true;
        }
        return false;
    }

    /** Ein Loch, einen Block breit und drei hoch, vier Blöcke tief in die Wand hinter dem Spieler. */
    private static boolean loch(ServerLevel level, ServerPlayer p, Vec3 zurueck) {
        Direction[] seiten = {Direction.getNearest(zurueck.x, 0, zurueck.z).getClockWise(), Direction.getNearest(zurueck.x, 0, zurueck.z).getCounterClockWise()};
        for (int i = 0; i < 10; i++) {
            BlockPos m = p.blockPosition().offset(Mth.floor(zurueck.x * (4 + i * 0.6)), 0, Mth.floor(zurueck.z * (4 + i * 0.6)));
            if (!level.getBlockState(m).isAir()) continue;
            for (Direction d : seiten) {
                BlockPos w = m;
                for (int k = 0; k < 4 && level.getBlockState(w).isAir(); k++) w = w.relative(d);
                boolean fels = true;
                for (int t = 0; t < 4; t++) for (int y = 0; y < 3; y++) fels &= natur(level.getBlockState(w.relative(d, t).above(y)));
                if (!fels) continue;
                for (int t = 0; t < 4; t++) for (int y = 0; y < 3; y++) level.setBlock(w.relative(d, t).above(y), Blocks.AIR.defaultBlockState(), 3);
                level.playSound(null, w, SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 0.9f, 0.5f);
                return true;
            }
        }
        return false;
    }

    /** Gewachsener Fels, den niemand gesetzt hat. */
    static boolean natur(BlockState s) {
        return s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || s.is(net.minecraft.tags.BlockTags.TERRACOTTA) || s.is(Blocks.SMOOTH_BASALT) || s.is(Blocks.BLACKSTONE);
    }
}
