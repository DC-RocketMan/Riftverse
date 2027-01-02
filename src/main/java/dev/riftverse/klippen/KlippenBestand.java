package dev.riftverse.klippen;

import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.steppe.Erfolg;
import dev.riftverse.steppe.SteppenHandel.Beruf;
import dev.riftverse.steppe.SteppenStand;
import dev.riftverse.universe.weite.KlippenPlan;
import dev.riftverse.universe.weite.KlippenPlan.Abtei;
import dev.riftverse.universe.weite.KlippenPlan.Haus;
import dev.riftverse.universe.weite.KlippenPlan.Weiler;
import dev.riftverse.universe.weite.Klippenland;
import dev.riftverse.universe.weite.Landschaft.Ort;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Wer in der Klippenwelt lebt: Schafe und schwarze Rinder auf den Weiden, Papageitaucher an der Kante, nachts an jeder Abtei
 * eine Banshee. Die Weiler füllen sich, sobald ein Spieler in die Nähe kommt, und jeder hat einen Hirtenhund.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class KlippenBestand {
    private static final int TAKT = 40, FERN = 120;

    private KlippenBestand() {
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !Klippenwetter.klippen(level) || level.getGameTime() % TAKT != 0) return;
        for (ServerPlayer p : level.players()) {
            KlippenPlan plan = p.isSpectator() ? null : Klippenwetter.plan(level, p.blockPosition());
            if (plan == null) continue;
            erfolge(level, plan, p);
            for (Weiler w : plan.weilerNahe(p.getBlockX(), p.getBlockZ(), 90)) besiedeln(level, w);
            if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) auffuellen(level, plan, p.position(), false);
        }
    }

    private static void erfolge(ServerLevel level, KlippenPlan plan, ServerPlayer p) {
        Klippenland l = plan.land();
        double k = l.kueste(p.getX(), p.getZ());
        if (p.onGround() && k > -4 && k < 7 && p.getY() > l.spiegel + 95) Erfolg.geben(p, "klippenkante", "kante");
        if (!LumoraVerhalten.istNacht(level)) return;
        for (KlippenPlan.Leuchtturm t : plan.leuchttuerme()) {
            if (Math.hypot(t.x() + 0.5 - p.getX(), t.z() + 0.5 - p.getZ()) < 4.5 && p.getY() > t.y() + t.hoehe() - 1) Erfolg.geben(p, "leuchtturmwaerter", "oben");
        }
    }

    private static <T extends Mob> int zahl(ServerLevel level, Class<T> art, Vec3 um) {
        return level.getEntitiesOfClass(art, AABB.ofSize(um, FERN * 2, 400, FERN * 2)).size();
    }

    /** Setzt fehlende Tiere rund um eine Stelle; {@code sofort} ohne Zufall, für Rauchtest und Fotostudio. */
    public static void auffuellen(ServerLevel level, KlippenPlan plan, Vec3 um, boolean sofort) {
        RandomSource r = level.random;
        if (zahl(level, Sheep.class, um) < 9 && (sofort || r.nextInt(3) == 0)) {
            BlockPos p = weide(level, plan, um, sofort ? 16 : 40, sofort ? 50 : 90);
            if (p != null) for (int i = 4 + r.nextInt(5); i > 0; i--) setzen(level, EntityType.SHEEP, streuen(level, p, 8));
        }
        if (zahl(level, Klippenrind.class, um) < 4 && (sofort || r.nextInt(5) == 0)) {
            BlockPos p = weide(level, plan, um, sofort ? 16 : 40, sofort ? 50 : 90);
            if (p != null) for (int i = 3 + r.nextInt(3); i > 0; i--) setzen(level, ModEntities.KLIPPENRIND.get(), streuen(level, p, 9));
        }
        if (zahl(level, Papageitaucher.class, um) < 14 && (sofort || r.nextInt(2) == 0)) {
            BlockPos p = kante(level, plan, um, sofort ? 6 : 24, 80);
            if (p != null) for (int i = 5 + r.nextInt(6); i > 0; i--) {
                BlockPos q = streuen(level, p, 5);
                if (plan.land().kueste(q.getX(), q.getZ()) > 2 || plan.land().inselBei(q.getX(), q.getZ(), 0) != null) setzen(level, ModEntities.PAPAGEITAUCHER.get(), q);
            }
        }
        if (LumoraVerhalten.istNacht(level) && level.getDifficulty() != Difficulty.PEACEFUL) {
            for (Abtei a : plan.abteienNahe((int) um.x, (int) um.z, 88)) {
                BlockPos m = new BlockPos(a.x(), a.y() + 1, a.z());
                if (!level.isPositionEntityTicking(m) || !level.getEntitiesOfClass(Banshee.class, new AABB(m).inflate(90, 60, 90)).isEmpty() || !sofort && r.nextInt(8) != 0) continue;
                Banshee b = setzen(level, ModEntities.BANSHEE.get(), m);
                if (b != null) b.heimSetzen(m);
            }
        }
    }

    // ------------------------------------------------------------------ Bewohner

    /** Beim ersten Besuch zieht der Weiler ein; fehlt später jemand, kommt jeden Tag höchstens einer dazu. */
    public static int besiedeln(ServerLevel level, Weiler w) {
        BlockPos mitte = new BlockPos(w.x(), w.y(), w.z());
        if (!level.isPositionEntityTicking(mitte)) return 0;
        for (Haus h : w.haeuser()) if (!level.isPositionEntityTicking(new BlockPos(h.x(), h.y(), h.z()))) return 0;
        SteppenStand stand = SteppenStand.von(level);
        long k = BlockPos.asLong(w.x(), 0, w.z()), tag = Math.floorDiv(level.getDayTime(), 24000L), zuletzt = stand.tag(k);
        if (zuletzt == tag) return 0;
        var haeuser = w.haeuser().stream().filter(Haus::bewohnt).toList();
        if (haeuser.isEmpty()) return 0;
        stand.tagSetzen(k, tag);
        int soll = haeuser.size() + 1, da = level.getEntitiesOfClass(Klippenbewohner.class, new AABB(mitte).inflate(80, 24, 80)).size();
        if (zuletzt >= 0 && da >= soll) return 0;
        RandomSource r = level.random;
        int neu = zuletzt < 0 ? soll : 1;
        for (int i = 0; i < neu; i++) {
            Haus h = haeuser.get((i + da) % haeuser.size());
            Klippenbewohner b = ModEntities.KLIPPENBEWOHNER.get().create(level);
            if (b == null) continue;
            BlockPos heim = new BlockPos(h.x(), h.y(), h.z());
            int[] v = h.davor(2);
            b.einrichten(Beruf.von(i + (int) (w.seed() & 3)), heim, boden(level, v[0], v[1]).below(), r);
            BlockPos p = boden(level, v[0] + r.nextInt(3) - 1, v[1] + r.nextInt(3) - 1);
            b.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r.nextFloat() * 360, 0);
            level.addFreshEntity(b);
        }
        if (zuletzt < 0) {
            Haus h = haeuser.getFirst();
            int[] v = h.davor(4);
            Hirtenhund d = setzen(level, ModEntities.HIRTENHUND.get(), boden(level, v[0], v[1]));
            if (d != null) d.heimSetzen(d.blockPosition());
            for (int i = 0; i < 6; i++) {
                Sheep s = setzen(level, EntityType.SHEEP, streuen(level, boden(level, v[0], v[1]), 10));
                if (s != null) s.setPersistenceRequired();
            }
        }
        return neu;
    }

    // ------------------------------------------------------------------ Helfer

    /** Grüne, eher ebene Stelle im Landesinneren. */
    @Nullable
    private static BlockPos weide(ServerLevel level, KlippenPlan plan, Vec3 um, int nah, int weit) {
        RandomSource r = level.random;
        Klippenland l = plan.land();
        for (int i = 0; i < 12; i++) {
            double w = r.nextDouble() * Math.PI * 2, d = nah + r.nextDouble() * (weit - nah);
            int x = (int) (um.x + Math.cos(w) * d), z = (int) (um.z + Math.sin(w) * d);
            Ort o = l.ort(x, z);
            if (l.kueste(x, z) < 28 || l.steil(x, z) > 0.5 || o == Ort.LEUCHTTURMKAP || plan.platz(x, z, 2)) continue;
            BlockPos p = oben(level, x, z);
            if (p != null) return p;
        }
        return null;
    }

    /** Stelle dicht an der Kante einer hohen Klippe oder am Hang einer Mönchsinsel. */
    @Nullable
    private static BlockPos kante(ServerLevel level, KlippenPlan plan, Vec3 um, int nah, int weit) {
        RandomSource r = level.random;
        Klippenland l = plan.land();
        for (int i = 0; i < 40; i++) {
            double w = r.nextDouble() * Math.PI * 2, d = nah + r.nextDouble() * (weit - nah);
            int x = (int) (um.x + Math.cos(w) * d), z = (int) (um.z + Math.sin(w) * d);
            double k = l.kueste(x, z);
            boolean insel = k < -20 && l.inselBei(x, z, -14) != null;
            if (!insel && (k < 4 || k > 34)) continue;
            BlockPos p = oben(level, x, z);
            if (p != null && p.getY() > l.spiegel + (insel ? 6 : 24) && l.steil(x, z) < 1.4) return p;
        }
        return null;
    }

    private static BlockPos streuen(ServerLevel level, BlockPos p, int weit) {
        for (int i = 0; i < 6; i++) {
            BlockPos q = oben(level, p.getX() + level.random.nextInt(weit * 2 + 1) - weit, p.getZ() + level.random.nextInt(weit * 2 + 1) - weit);
            if (q != null && Math.abs(q.getY() - p.getY()) < 7) return q;
        }
        return p;
    }

    private static BlockPos boden(ServerLevel level, int x, int z) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    @Nullable
    private static BlockPos oben(ServerLevel level, int x, int z) {
        BlockPos p = new BlockPos(x, 0, z);
        if (!level.isPositionEntityTicking(p)) return null;
        p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, p);
        return level.getFluidState(p.below()).isEmpty() ? p : null;
    }

    @Nullable
    static <T extends Mob> T setzen(ServerLevel level, EntityType<T> art, BlockPos p) {
        T m = art.create(level);
        if (m == null) return null;
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
        return level.addFreshEntity(m) ? m : null;
    }
}
