package dev.riftverse.lumora.tier;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModLumora;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.EnumSet;

/**
 * Nachtpirscher (M12b-07): das gefährlichste Tier von Lumora. Schleicht sich nachts an, faucht (dabei erlischt seine
 * Leuchtzeichnung) und springt. Licht hält ihn fern, drei Treffer vertreiben ihn. Am Tag meidet er jeden Spieler.
 */
public class Nachtpirscher extends LumoraWesen {
    static final int RUHIG = 0, SCHLEICHT = 1, FAUCHT = 2, SPRINGT = 3, FLIEHT = 4;
    /** Blöcke und Items, deren Licht den Nachtpirscher vertreibt: Fackeln, Laternen, Lagerfeuer und so weiter. */
    public static final TagKey<Block> LICHTBLOECKE = TagKey.create(Registries.BLOCK, Riftverse.id("vertreibt_nachtpirscher"));
    public static final TagKey<Item> LICHTITEMS = TagKey.create(Registries.ITEM, Riftverse.id("vertreibt_nachtpirscher"));
    private static final int LICHT_RADIUS = 7, LUMEN_RADIUS = 12, TREFFER_BIS_FLUCHT = 3;

    private int treffer, jagdPause;
    private float glanz = 1, glanzAlt = 1;
    /** Der Rauchtest lässt ihn auch am Tag jagen. */
    private boolean immerJagd;

    public Nachtpirscher(EntityType<? extends Nachtpirscher> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 6.5).add(Attributes.ATTACK_KNOCKBACK, 0.6).add(Attributes.FOLLOW_RANGE, 36)
                .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FluchtGoal());
        goalSelector.addGoal(2, new PirschGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public void jage(LivingEntity z) {
        immerJagd = true;
        setTarget(z);
    }

    private boolean jagdzeit() {
        return immerJagd || nacht();
    }

    // ------------------------------------------------------------------ Licht

    /** Hält das Ziel ein Licht oder steht es bei einem? Leuchtpflanzen zählen nicht, sonst wäre man überall sicher. */
    public static boolean imLicht(LivingEntity z) {
        if (z.getMainHandItem().is(LICHTITEMS) || z.getOffhandItem().is(LICHTITEMS)) return true;
        return lichtBei(z.level(), z.blockPosition());
    }

    public static boolean lichtBei(Level level, BlockPos p) {
        // Lumenfackeln wirken weiter als alles andere (M12b-17)
        return BlockPos.findClosestMatch(p, LUMEN_RADIUS, 5, q -> {
            BlockState s = level.getBlockState(q);
            return s.is(ModLumora.LUMENFACKEL.get()) || s.is(ModLumora.LUMENFACKEL_WAND.get())
                    || s.is(LICHTBLOECKE) && q.distManhattan(p) <= LICHT_RADIUS + 3 && q.closerThan(p, LICHT_RADIUS + 0.5);
        }).isPresent();
    }

    private boolean beute(@Nullable LivingEntity z) {
        return jagdbar(z) && (z instanceof Glimmhuepfer || !imLicht(z));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            glanzAlt = glanz;
            boolean dunkel = zustand() == FAUCHT || zustand() == SPRINGT;
            glanz = Mth.clamp(glanz + (dunkel ? -0.12f : 0.04f), 0, 1);
            return;
        }
        if (jagdPause > 0) jagdPause--;
    }

    @Override
    public float leuchtkraft(float partial) {
        return Mth.lerp(partial, glanzAlt, glanz);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !level().isClientSide && source.getEntity() instanceof LivingEntity l) {
            if (++treffer >= TREFFER_BIS_FLUCHT) fliehen(1200);
            else if (getTarget() == null && jagdbar(l)) setTarget(l);
        }
        return r;
    }

    private void fliehen(int pause) {
        jagdPause = pause;
        treffer = 0;
        setTarget(null);
        setZustand(FLIEHT);
        playSound(SoundEvents.OCELOT_DEATH, 1.2f, 0.6f);
    }

    @Override
    public boolean removeWhenFarAway(double distanzQuadrat) {
        return super.removeWhenFarAway(distanzQuadrat) || !nacht() && !immerJagd && distanzQuadrat > 32 * 32;
    }

    // ------------------------------------------------------------------ Verhalten

    /** Läuft weg: nach drei Treffern, vor Licht und am Tag vor jedem Spieler. */
    private final class FluchtGoal extends Goal {
        private int zeit;
        @Nullable
        private LivingEntity vor;

        FluchtGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (zustand() == FLIEHT) {
                vor = getLastHurtByMob();
                return true;
            }
            if (jagdzeit() || random.nextInt(reducedTickDelay(10)) != 0) return false;
            vor = level().getNearestPlayer(Nachtpirscher.this, 16);
            return vor != null && !((Player) vor).isCreative();
        }

        @Override
        public boolean canContinueToUse() {
            return zeit > 0;
        }

        @Override
        public void start() {
            zeit = adjustedTickDelay(240);
            setZustand(FLIEHT);
            weg();
        }

        @Override
        public void tick() {
            zeit--;
            if (getNavigation().isDone()) weg();
        }

        private void weg() {
            Vec3 p = vor == null ? DefaultRandomPos.getPos(Nachtpirscher.this, 20, 8)
                    : DefaultRandomPos.getPosAway(Nachtpirscher.this, 20, 8, vor.position());
            if (p != null) getNavigation().moveTo(p.x, p.y, p.z, 1.7);
        }

        @Override
        public void stop() {
            setZustand(RUHIG);
            getNavigation().stop();
        }
    }

    /** Anschleichen, fauchen, springen, zuschlagen und wieder in die Dunkelheit. */
    private final class PirschGoal extends Goal {
        private int zeit, sucheIn;
        private boolean getroffen;

        PirschGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!jagdzeit() || jagdPause > 0) return false;
            if (beute(getTarget())) return true;
            if (--sucheIn > 0) return false;
            sucheIn = reducedTickDelay(20);
            LivingEntity z = level().getNearestPlayer(getX(), getY(), getZ(), 32, e -> e instanceof LivingEntity l && beute(l) && hasLineOfSight(l));
            if (z == null && random.nextInt(4) == 0) {
                z = level().getEntitiesOfClass(Glimmhuepfer.class, getBoundingBox().inflate(16, 6, 16)).stream().findFirst().orElse(null);
            }
            setTarget(z);
            return beute(z);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity z = getTarget();
            return zustand() != FLIEHT && z != null && jagdzeit() && jagdPause <= 0 && jagdbar(z) && distanceToSqr(z) < 44 * 44;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            setZustand(SCHLEICHT);
            zeit = 0;
        }

        @Override
        public void stop() {
            if (zustand() != FLIEHT) setZustand(RUHIG);
            setTarget(null);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity z = getTarget();
            if (z == null) return;
            double d = distanceToSqr(z);
            zeit--;
            switch (zustand()) {
                case SCHLEICHT -> {
                    if (tickCount % 10 == 0 && !(z instanceof Glimmhuepfer) && imLicht(z)) {
                        // Licht: er faucht einmal und verzieht sich
                        aktion("fauchen");
                        playSound(SoundEvents.CAT_HISS, 1.4f, 0.55f);
                        fliehen(500);
                        return;
                    }
                    getLookControl().setLookAt(z, 30, 30);
                    if (tickCount % 5 == 0 && zeit <= 0) getNavigation().moveTo(z, d > 14 * 14 ? 1.15 : 0.85);
                    if (d < 7.5 * 7.5 && d > 2.5 * 2.5 && onGround() && zeit <= 0 && getSensing().hasLineOfSight(z)) {
                        getNavigation().stop();
                        setZustand(FAUCHT);
                        zeit = 24;
                        aktion("fauchen");
                        playSound(SoundEvents.CAT_HISS, 1.6f, 0.5f);
                    } else if (d <= 2.5 * 2.5) {
                        setZustand(FAUCHT);
                        zeit = 14;
                        aktion("fauchen");
                        playSound(SoundEvents.CAT_HISS, 1.6f, 0.5f);
                    }
                }
                case FAUCHT -> {
                    getNavigation().stop();
                    getLookControl().setLookAt(z, 60, 40);
                    setYBodyRot(getYHeadRot());
                    if (zeit <= 0) {
                        Vec3 r = z.position().subtract(position());
                        double h = Math.max(0.5, r.horizontalDistance());
                        double v = Math.min(1.25, 0.28 + h * 0.115);
                        setDeltaMovement(r.x / h * v, 0.38 + Mth.clamp(r.y * 0.09, -0.1, 0.35), r.z / h * v);
                        hasImpulse = true;
                        setZustand(SPRINGT);
                        zeit = 24;
                        getroffen = false;
                        aktion("sprung");
                        playSound(SoundEvents.OCELOT_AMBIENT, 1.6f, 0.4f);
                    }
                }
                case SPRINGT -> {
                    if (!getroffen && getBoundingBox().inflate(0.45, 0.3, 0.45).intersects(z.getBoundingBox())) {
                        getroffen = true;
                        // Der Sprung trifft doppelt so hart wie ein Hieb
                        if (z.hurt(damageSources().mobAttack(Nachtpirscher.this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 2)) {
                            z.knockback(0.9, getX() - z.getX(), getZ() - z.getZ());
                            aktion("biss");
                        }
                        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.SWEEP_ATTACK, z.getX(), z.getY(0.6), z.getZ(), 1, 0, 0, 0, 0);
                    }
                    if (zeit <= 18 && onGround() || zeit <= 0) {
                        setZustand(SCHLEICHT);
                        // nach einem Treffer setzt er nach, nach einem Fehlsprung zieht er sich kurz zurück
                        zeit = getroffen ? 12 : 45;
                        if (!getroffen) {
                            Vec3 weg = DefaultRandomPos.getPosAway(Nachtpirscher.this, 10, 5, z.position());
                            if (weg != null) getNavigation().moveTo(weg.x, weg.y, weg.z, 1.4);
                        }
                    }
                }
                default -> setZustand(SCHLEICHT);
            }
        }
    }

    // ------------------------------------------------------------------ Geräusche und Animation

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return nacht() && zustand() == RUHIG ? SoundEvents.CAT_PURREOW : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.OCELOT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.OCELOT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.5f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (zustand() != SCHLEICHT) super.playStepSound(pos, state);   // beim Anschleichen hört man nichts
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 4, t -> !TierAnim.laeuft(t) ? "stehen" : t.zustand() == FLIEHT ? "rennen" : t.zustand() == RUHIG ? "gehen" : "schleichen",
                new String[]{"stehen", "gehen", "schleichen", "rennen"}, new String[]{"fauchen", "sprung", "biss"});
    }
}
