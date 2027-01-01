package dev.riftverse.steppe;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.steppe.SteppenHandel.Beruf;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.WeitePlan;
import dev.riftverse.universe.weite.WeitePlan.Jurte;
import dev.riftverse.universe.weite.WeitePlan.Platz;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Wer in der Steppe unterwegs ist (M14-16 bis M14-21): Herden als Ganzes, Adler am Himmel, Murmeltiere an ihren Bauen, nachts
 * ein Wolfsrudel. Ein eigener Regler statt der Minecraft-Listen im Biom, weil Herden zusammen ankommen sollen. Die Bewohner
 * ziehen ein, sobald ein Spieler in die Nähe ihres Lagers kommt.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class SteppenBestand {
    /** Ab hier dürfen Tiere verschwinden. */
    static final double FERN = 120;
    private static final int TAKT = 40, NAH = 46, WEIT = 92;

    private SteppenBestand() {
    }

    @Nullable
    public static WeitePlan plan(ServerLevel level, BlockPos pos) {
        if (level.dimension() != UniverseType.STEPPE.dimension()) return null;
        UniverseId id = Multiverse.at(level, pos);
        return id != null && UniverseProfile.get(id).gelaende instanceof GenomGelaende g ? g.plan() : null;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.dimension() != UniverseType.STEPPE.dimension() || level.getGameTime() % TAKT != 0) return;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            WeitePlan plan = plan(level, p.blockPosition());
            if (plan == null) continue;
            for (Platz l : plan.plaetzeNahe(p.getBlockX(), p.getBlockZ(), 96, true)) if (l.bewohnt()) besiedeln(level, l);
            if (level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) auffuellen(level, plan, p.position(), false);
        }
    }

    private static <T extends Mob> int zahl(ServerLevel level, Class<T> art, Vec3 um) {
        return level.getEntitiesOfClass(art, AABB.ofSize(um, FERN * 2 + 12, 320, FERN * 2 + 12)).size();
    }

    /**
     * Setzt fehlende Tiere rund um eine Stelle.
     *
     * @param sofort ohne Zufall, für Rauchtest und Fotostudio
     */
    public static void auffuellen(ServerLevel level, WeitePlan plan, Vec3 um, boolean sofort) {
        RandomSource r = level.random;
        if (zahl(level, Wildpferd.class, um) < 6 && (sofort || r.nextInt(5) == 0)) herde(level, plan, ModEntities.WILDPFERD.get(), um, 8 + r.nextInt(13));
        if (zahl(level, Bison.class, um) < 4 && (sofort || r.nextInt(7) == 0)) herde(level, plan, ModEntities.BISON.get(), um, 7 + r.nextInt(8));
        if (zahl(level, Steppenadler.class, um) < 2 && (sofort || r.nextInt(6) == 0)) {
            BlockPos p = stelle(level, plan, um, 20, 70, false);
            if (p != null) setzen(level, ModEntities.STEPPENADLER.get(), p.above(30));
        }
        if (zahl(level, Murmeltier.class, um) < 7 && (sofort || r.nextInt(3) == 0)) {
            int weit = sofort ? 60 : 80;
            for (int[] b : plan.baue((int) um.x - weit, (int) um.z - weit, (int) um.x + weit, (int) um.z + weit)) {
                BlockPos p = oben(level, b[0], b[1]);
                if (p == null || !sofort && um.distanceToSqr(Vec3.atCenterOf(p)) < 22 * 22 || !level.getEntitiesOfClass(Murmeltier.class, new AABB(p).inflate(3)).isEmpty()) continue;
                Murmeltier m = setzen(level, ModEntities.MURMELTIER.get(), p);
                if (m != null) m.bauSetzen(p);
            }
        }
        if (dev.riftverse.lumora.LumoraVerhalten.istNacht(level) && zahl(level, Steppenwolf.class, um) == 0 && (sofort || r.nextInt(18) == 0)) {
            BlockPos p = stelle(level, plan, um, NAH, WEIT, false);
            if (p != null) for (int i = 3 + r.nextInt(4); i > 0; i--) {
                Steppenwolf w = setzen(level, ModEntities.STEPPENWOLF.get(), streuen(level, p, 5));
                if (w != null && i == 1) w.heulen();
            }
        }
    }

    /** Eine ganze Herde mit Leittier. */
    @Nullable
    public static <T extends Mob & Herdentier> T herde(ServerLevel level, @Nullable WeitePlan plan, EntityType<T> art, Vec3 um, int zahl) {
        BlockPos p = plan == null ? BlockPos.containing(um) : stelle(level, plan, um, NAH, WEIT, true);
        if (p == null) return null;
        T leit = setzen(level, art, p);
        if (leit == null) return null;
        leit.leittierSetzen(true);
        for (int i = 1; i < zahl; i++) {
            T t = setzen(level, art, streuen(level, p, 9));
            if (t == null) continue;
            t.leitSetzen(leit.getUUID());
            if (i % 5 == 4) {
                if (t instanceof Bison b) b.kalbSetzen(true);
                else if (t instanceof Wildpferd w) w.setBaby(true);
            }
        }
        return leit;
    }

    // ------------------------------------------------------------------ Bewohner

    private static long schluessel(Platz l) {
        return BlockPos.asLong(l.x(), 0, l.z());
    }

    /** Beim ersten Besuch zieht das Lager ein; fehlt später jemand, kommt jeden Tag höchstens einer dazu. */
    public static int besiedeln(ServerLevel level, Platz l) {
        BlockPos feuer = new BlockPos(l.x(), l.y(), l.z());
        if (!level.isPositionEntityTicking(feuer)) return 0;
        for (Jurte j : l.jurten()) if (!level.isPositionEntityTicking(new BlockPos(j.x(), l.y(), j.z()))) return 0;
        SteppenStand stand = SteppenStand.von(level);
        long k = schluessel(l), tag = Math.floorDiv(level.getDayTime(), 24000L), zuletzt = stand.tag(k);
        if (zuletzt == tag) return 0;
        int soll = l.jurten().size() + 1, da = level.getEntitiesOfClass(Steppenbewohner.class, new AABB(feuer).inflate(40, 16, 40)).size();
        stand.tagSetzen(k, tag);
        if (zuletzt >= 0 && da >= soll) return 0;
        RandomSource r = level.random;
        int neu = zuletzt < 0 ? soll : 1;
        for (int i = 0; i < neu; i++) {
            Jurte j = l.jurten().get((i + da) % l.jurten().size());
            Steppenbewohner b = ModEntities.STEPPENBEWOHNER.get().create(level);
            if (b == null) continue;
            BlockPos heim = new BlockPos(j.x(), l.y() + 1, j.z());
            // Jeder Beruf kommt vor; in der großen Jurte wohnt die Schamanin
            Beruf beruf = i == 0 && zuletzt < 0 ? Beruf.SCHAMANIN : Beruf.von((i + (int) (l.seed() & 3)) % 3);
            b.einrichten(beruf, heim.relative(net.minecraft.core.Direction.getNearest(j.dx(), 0, j.dz())), feuer, r);
            double w = i * 2.4;
            b.moveTo(l.x() + 0.5 + Math.cos(w) * 6, l.y() + 1, l.z() + 0.5 + Math.sin(w) * 6, r.nextFloat() * 360, 0);
            level.addFreshEntity(b);
        }
        if (zuletzt < 0) {
            // Zwei zahme Pferde gehören zum Lager
            for (int i = 0; i < 2; i++) {
                double w = Math.atan2(l.jurten().getFirst().z() - l.z(), l.jurten().getFirst().x() - l.x()) - 0.55 * Math.PI * 2 / (l.jurten().size() + 0.6);
                Wildpferd p = setzen(level, ModEntities.WILDPFERD.get(), new BlockPos(l.x() + (int) Math.round(Math.cos(w) * 21) - 1 + i * 2, l.y() + 1, l.z() + (int) Math.round(Math.sin(w) * 21)));
                if (p != null) {
                    p.setTamed(true);
                    p.setPersistenceRequired();
                }
            }
        }
        return neu;
    }

    // ------------------------------------------------------------------ Helfer

    /** Trockene Stelle auf Gras in diesem Abstand, mit genug Platz zu Lagern und Steinkreisen. */
    @Nullable
    private static BlockPos stelle(ServerLevel level, WeitePlan plan, Vec3 um, int nah, int weit, boolean eben) {
        RandomSource r = level.random;
        for (int i = 0; i < 14; i++) {
            double w = r.nextDouble() * Math.PI * 2, l = nah + r.nextDouble() * (weit - nah);
            BlockPos p = oben(level, (int) (um.x + Math.cos(w) * l), (int) (um.z + Math.sin(w) * l));
            if (p == null || !plan.plaetzeNahe(p.getX(), p.getZ(), 44, true).isEmpty()) continue;
            if (eben) {
                BlockPos q = oben(level, p.getX() + 8, p.getZ()), s = oben(level, p.getX(), p.getZ() + 8);
                if (q == null || s == null || Math.abs(q.getY() - p.getY()) > 4 || Math.abs(s.getY() - p.getY()) > 4) continue;
            }
            return p;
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

    /** Erster freier Block über trockenem Boden, oder null. */
    @Nullable
    private static BlockPos oben(ServerLevel level, int x, int z) {
        BlockPos p = new BlockPos(x, 0, z);
        if (!level.isPositionEntityTicking(p)) return null;
        p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, p);
        return level.getFluidState(p.below()).isEmpty() ? p : null;
    }

    @Nullable
    private static <T extends Mob> T setzen(ServerLevel level, EntityType<T> art, BlockPos p) {
        T m = art.create(level);
        if (m == null) return null;
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.NATURAL, null);
        return level.addFreshEntity(m) ? m : null;
    }
}
