package dev.riftverse.wueste;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModWeite;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Sandstürme der Doppelsonnen-Wüste (M14-26): Etwa an jedem dritten Tag steht eine Wand am Horizont, kommt näher und
 * verschluckt für gut anderthalb Minuten alles. Wann, folgt aus Universum und Tageszahl; so wissen Server und Spieler es ohne
 * Absprache. Im Sturm schlagen trockene Blitze ein und schmelzen den Sand zu Sonnenglas (M14-29).
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Sandsturm {
    /** So lange (Ticks) sieht man die Wand kommen, so lange ist man darin, so lange zieht sie ab. */
    public static final int KOMMT = 1100, DRIN = 1900, GEHT = 400, GANZ = KOMMT + DRIN + GEHT;
    /** Von hier kommt die Wand, in Blöcken. */
    public static final float WEIT = 300;
    private static final long SALZ = 0x53414E445354L;

    private Sandsturm() {
    }

    public static boolean wueste(Level level) {
        return level != null && level.dimension() == UniverseType.DOPPELSONNEN_WUESTE.dimension();
    }

    /** Beginn des Sturms an diesem Tag in Ticks der Uhr, oder -1. */
    public static long beginn(UniverseId id, long tag) {
        long h = UniverseId.mix(id.seed() ^ SALZ ^ tag * 0x9E3779B97F4A7C15L);
        return Math.floorMod(h, 3L) != 0 ? -1 : tag * 24000L + 2_000 + Math.floorMod(h >>> 20, 11_000L);
    }

    /** Wie lange der Sturm schon unterwegs ist (Ticks), oder -1. */
    public static double zeit(Level level, double x, double z, float partial) {
        if (!wueste(level)) return -1;
        UniverseId id = Multiverse.at(level, BlockPos.containing(x, 0, z));
        long uhr = level.getDayTime(), b = beginn(id, Math.floorDiv(uhr, 24000L));
        double t = uhr - b + partial;
        return b < 0 || t < 0 || t > GANZ ? -1 : t;
    }

    /** Wie dicht der Sand hier gerade fliegt, 0 bis 1. */
    public static float staerke(Level level, double x, double z) {
        return staerke(zeit(level, x, z, 0));
    }

    public static float staerke(double t) {
        if (t < KOMMT) return 0;
        if (t < KOMMT + 90) return (float) ((t - KOMMT) / 90);
        if (t < KOMMT + DRIN) return 1;
        return (float) Math.max(0, 1 - (t - KOMMT - DRIN) / GEHT);
    }

    /** Abstand der Wand, solange sie kommt. */
    public static float abstand(double t) {
        return (float) (WEIT * Math.max(0, 1 - t / KOMMT));
    }

    /** Der nächste Beginn ab dieser Uhrzeit. */
    public static long naechster(UniverseId id, long uhr) {
        long tag = Math.floorDiv(uhr, 24000L);
        for (int i = 0; i < 60; i++) {
            long b = beginn(id, tag + i);
            if (b > uhr) return b;
        }
        return -1;
    }

    // ------------------------------------------------------------------ Server

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !wueste(level)) return;
        for (ServerPlayer p : level.players()) {
            double t = zeit(level, p.getX(), p.getZ(), 0);
            if (t < 0) continue;
            if ((int) t == 20) {
                p.displayClientMessage(Component.translatable("meldung.riftverse.wueste.sturm").withStyle(ChatFormatting.GOLD), true);
                p.playNotifySound(SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), SoundSource.WEATHER, 0.35f, 0.5f);
            }
            if (staerke(t) > 0.7f && level.random.nextInt(170) == 0) blitz(level, p.position());
        }
    }

    /** Ein trockener Blitz in die Nähe, nie direkt auf den Spieler. */
    private static void blitz(ServerLevel level, Vec3 um) {
        RandomSource r = level.random;
        for (int i = 0; i < 8; i++) {
            double w = r.nextDouble() * Math.PI * 2, l = 22 + r.nextDouble() * 50;
            BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(um.x + Math.cos(w) * l, 0, um.z + Math.sin(w) * l));
            if (!level.isPositionEntityTicking(p) || !level.getBlockState(p.below()).is(BlockTags.SAND)) continue;
            LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
            if (b == null) return;
            b.moveTo(Vec3.atBottomCenterOf(p));
            level.addFreshEntity(b);
            return;
        }
    }

    /** Jeder Blitz in der Wüste schmilzt Sand, auch einer aus dem Dreizack. */
    @SubscribeEvent
    public static void einschlag(EntityJoinLevelEvent e) {
        if (e.getLevel() instanceof ServerLevel level && wueste(level) && e.getEntity() instanceof LightningBolt b) {
            BlockPos p = b.blockPosition();
            level.getServer().execute(() -> verglasen(level, p));
        }
    }

    /** @return Zahl der verglasten Blöcke */
    public static int verglasen(ServerLevel level, BlockPos p) {
        RandomSource r = level.random;
        BlockState glas = ModWeite.SONNENGLAS.get().defaultBlockState();
        BlockPos.MutableBlockPos q = p.mutable();
        int n = 0;
        for (int i = 0; i < 4 && !level.getBlockState(q).is(BlockTags.SAND); i++) q.move(Direction.DOWN);
        for (int i = 4 + r.nextInt(3); i > 0; i--) {
            if (!level.getBlockState(q).is(BlockTags.SAND)) break;
            level.setBlock(q, glas, 3);
            n++;
            if (r.nextInt(3) == 0) {
                BlockPos s = q.relative(Direction.Plane.HORIZONTAL.getRandomDirection(r));
                if (level.getBlockState(s).is(BlockTags.SAND)) {
                    level.setBlock(s, glas, 3);
                    n++;
                }
            }
            // Die Röhre läuft krumm, aber immer nach unten: Seitlich könnte neben einer Düne schon Luft sein
            q.move(Direction.DOWN);
            if (r.nextInt(4) == 0) q.move(Direction.Plane.HORIZONTAL.getRandomDirection(r));
        }
        return n;
    }
}
