package dev.riftverse.steppe;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Gemeinsames Verhalten der Herden: dem Leittier folgen, zusammen losrennen, ein neues Leittier wählen. */
public final class Herde {
    /** So weit hört eine Herde den Schreck eines Tiers. */
    public static final double RUF = 44;

    private Herde() {
    }

    /** Das Leittier, oder null, wenn es keins (mehr) gibt oder es gerade nicht geladen ist. */
    @Nullable
    public static PathfinderMob leittier(Herdentier t) {
        if (t.leit() == null || !(t.tier().level() instanceof ServerLevel l)) return null;
        return l.getEntity(t.leit()) instanceof PathfinderMob m && m.isAlive() && m instanceof Herdentier h && h.leittier() ? m : null;
    }

    /** Alle Tiere derselben Herde in Rufweite, dieses eingeschlossen. */
    public static List<PathfinderMob> mitglieder(Herdentier t) {
        PathfinderMob ich = t.tier();
        return ich.level().getEntitiesOfClass(ich.getClass().asSubclass(PathfinderMob.class), ich.getBoundingBox().inflate(RUF, 16, RUF),
                m -> m.isAlive() && (m == ich || zusammen(t, (Herdentier) m)));
    }

    private static boolean zusammen(Herdentier a, Herdentier b) {
        var la = a.leittier() ? a.tier().getUUID() : a.leit();
        var lb = b.leittier() ? b.tier().getUUID() : b.leit();
        return la != null && la.equals(lb);
    }

    /** Die ganze Herde rennt in eine Richtung los, jedes Tier einen Augenblick später als sein Nachbar. */
    public static int losrennen(Herdentier t, Vec3 richtung, int ticks) {
        Vec3 r = richtung.multiply(1, 0, 1);
        if (r.lengthSqr() < 1e-4) r = new Vec3(1, 0, 0);
        r = r.normalize();
        int n = 0;
        for (PathfinderMob m : mitglieder(t)) {
            double w = (m.getRandom().nextDouble() - 0.5) * 0.35;
            ((Herdentier) m).rennen(r.yRot((float) w), ticks + m.getRandom().nextInt(30));
            n++;
        }
        return n;
    }

    /** Alle paar Sekunden: Fehlt das Leittier, schließt sich das Tier einer Herde in der Nähe an oder führt selbst eine neue. */
    public static void pflegen(Herdentier t) {
        PathfinderMob ich = t.tier();
        if (t.leittier() || ich.tickCount % 100 != ich.getId() % 100 || leittier(t) != null) return;
        // Ist das alte Leittier nur nicht geladen, lieber warten, solange noch andere aus der Herde da sind
        List<? extends PathfinderMob> nahe = ich.level().getEntitiesOfClass(ich.getClass().asSubclass(PathfinderMob.class), ich.getBoundingBox().inflate(48, 16, 48),
                m -> m != ich && m.isAlive() && !m.isBaby());
        PathfinderMob neu = nahe.stream().filter(m -> ((Herdentier) m).leittier()).min(Comparator.comparingDouble(ich::distanceToSqr)).orElse(null);
        if (neu != null) t.leitSetzen(neu.getUUID());
        else if (!ich.isBaby() && !nahe.isEmpty()) {
            t.leitSetzen(null);
            t.leittierSetzen(true);
        }
    }

    /** Folgt dem Leittier; rennt es, rennt die Herde mit. */
    public static final class Folgen extends Goal {
        private final Herdentier t;
        private final PathfinderMob tier;
        private final double nah, fern, tempo, schnell;
        private int takt;

        public Folgen(Herdentier t, double nah, double fern, double tempo, double schnell) {
            this.t = t;
            this.tier = t.tier();
            this.nah = nah;
            this.fern = fern;
            this.tempo = tempo;
            this.schnell = schnell;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            PathfinderMob l = t.leittier() ? null : leittier(t);
            return l != null && tier.distanceToSqr(l) > fern * fern;
        }

        @Override
        public boolean canContinueToUse() {
            PathfinderMob l = leittier(t);
            return l != null && tier.distanceToSqr(l) > nah * nah;
        }

        @Override
        public void start() {
            takt = 0;
        }

        @Override
        public void stop() {
            tier.getNavigation().stop();
        }

        @Override
        public void tick() {
            PathfinderMob l = leittier(t);
            if (l == null || --takt > 0) return;
            takt = 8 + tier.getRandom().nextInt(6);
            double d = tier.distanceTo(l);
            // Auf dem Client wie auf dem Server zählt, wie weit das Leittier wirklich gekommen ist
            boolean eilig = d > fern * 2.2 || l.walkAnimation.speed() > 0.9f;
            double w = (tier.getId() * 2.399963) % (Math.PI * 2);   // jedes Tier hat seinen Platz in der Herde
            tier.getNavigation().moveTo(l.getX() + Math.cos(w) * nah, l.getY(), l.getZ() + Math.sin(w) * nah, eilig ? schnell : tempo);
        }
    }

    /** Rennt geradeaus, bis die Zeit um ist. */
    public static final class Rennen extends Goal {
        private final Herdentier t;
        private final PathfinderMob tier;
        private final double tempo;
        private int takt;

        public Rennen(Herdentier t, double tempo) {
            this.t = t;
            this.tier = t.tier();
            this.tempo = tempo;
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return t.rennzeit() > 0 && !tier.isVehicle();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            takt = 0;
        }

        @Override
        public void stop() {
            tier.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (--takt > 0 && !tier.getNavigation().isDone()) return;
            takt = 10;
            // vor Wasser und Wänden zur Seite ausweichen
            for (int i = 0; i < 7; i++) {
                double w = (i + 1) / 2 * 0.5 * (i % 2 == 0 ? 1 : -1);
                Vec3 r = t.rennrichtung().yRot((float) w);
                int x = Mth.floor(tier.getX() + r.x * 13), z = Mth.floor(tier.getZ() + r.z * 13);
                int y = tier.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (Math.abs(y - tier.getY()) > 9 || !tier.level().getFluidState(new net.minecraft.core.BlockPos(x, y - 1, z)).isEmpty()) continue;
                if (tier.getNavigation().moveTo(x + 0.5, y, z + 0.5, tempo)) return;
            }
        }
    }

    /** Staub unter den Hufen. */
    public static void staub(PathfinderMob m, int n) {
        if (!(m.level() instanceof ServerLevel l)) return;
        var b = m.getBlockStateOn();
        if (!b.isAir()) {
            l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, b),
                    m.getX(), m.getY() + 0.1, m.getZ(), n, 0.5, 0.05, 0.5, 0.05);
        }
    }

    static boolean istHerdentier(Entity e) {
        return e instanceof Herdentier;
    }
}
