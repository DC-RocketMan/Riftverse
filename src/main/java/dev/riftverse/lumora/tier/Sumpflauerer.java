package dev.riftverse.lumora.tier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.EnumSet;

/**
 * Sumpflauerer (M12b-09): liegt Tag und Nacht reglos im Leuchtsumpf und sieht aus wie eine bewachsene Insel. Kommt jemand
 * nah genug, reißt er das Maul auf und schnellt vor. Verraten kann ihn nur der Leuchtköder.
 */
public class Sumpflauerer extends LumoraWesen {
    static final int LAUERT = 0, DROHT = 1, STOESST = 2, VERFOLGT = 3;
    private static final double REICHWEITE = 7.5;

    public Sumpflauerer(EntityType<? extends Sumpflauerer> type, Level level) {
        super(type, level);
        xpReward = 12;
        setPathfindingMalus(PathType.WATER, 0);
        setPathfindingMalus(PathType.WATER_BORDER, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 13).add(Attributes.ATTACK_KNOCKBACK, 0.3).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LauerGoal());
        goalSelector.addGoal(5, new ZumWasserGoal());
    }

    public void jage(LivingEntity z) {
        setTarget(z);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !level().isClientSide && getTarget() == null && source.getEntity() instanceof LivingEntity l && jagdbar(l)) setTarget(l);
        return r;
    }

    // ------------------------------------------------------------------ Verhalten

    private final class LauerGoal extends Goal {
        private int zeit, sucheIn, stoesse;
        private boolean getroffen;

        LauerGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (jagdbar(getTarget())) return true;
            if (--sucheIn > 0) return false;
            sucheIn = reducedTickDelay(8);
            LivingEntity z = level().getNearestPlayer(getX(), getY(), getZ(), REICHWEITE, e -> e instanceof LivingEntity l && jagdbar(l));
            if (z == null && random.nextInt(20) == 0) {
                z = level().getEntitiesOfClass(Glimmhuepfer.class, getBoundingBox().inflate(4, 2, 4)).stream().findFirst().orElse(null);
            }
            setTarget(z);
            return jagdbar(z);
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity z = getTarget();
            return jagdbar(z) && stoesse < 5 && distanceToSqr(z) < 16 * 16;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            stoesse = 0;
            drohen(16);
        }

        @Override
        public void stop() {
            setZustand(LAUERT);
            setTarget(null);
            getNavigation().stop();
        }

        private void drohen(int ticks) {
            setZustand(DROHT);
            zeit = ticks;
            getNavigation().stop();
            aktion("drohen");
            playSound(SoundEvents.RAVAGER_ROAR, 0.9f, 0.6f);
            if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 1, getZ(), 30, 1.2, 0.2, 1.2, 0.1);
        }

        @Override
        public void tick() {
            LivingEntity z = getTarget();
            if (z == null) return;
            zeit--;
            getLookControl().setLookAt(z, 40, 40);
            double weite = distanceToSqr(z);
            switch (zustand()) {
                case DROHT -> {
                    setYBodyRot(Mth.rotLerp(0.4f, yBodyRot, (float) (Mth.atan2(z.getZ() - getZ(), z.getX() - getX()) * Mth.RAD_TO_DEG) - 90));
                    setYRot(yBodyRot);
                    if (zeit <= 0) {
                        Vec3 r = z.position().subtract(position());
                        double h = Math.max(0.5, r.horizontalDistance()), v = Math.min(1.3, (isInWater() ? 0.55 : 0.35) + h * 0.13);
                        setDeltaMovement(r.x / h * v, 0.24 + Mth.clamp(r.y * 0.12, 0, 0.4), r.z / h * v);
                        hasImpulse = true;
                        setZustand(STOESST);
                        zeit = 14;
                        getroffen = false;
                        stoesse++;
                        aktion("biss");
                    }
                }
                case STOESST -> {
                    Vec3 vorn = Vec3.directionFromRotation(0, yBodyRot).scale(1.2);
                    if (!getroffen && getBoundingBox().move(vorn).inflate(0.5, 0.6, 0.5).intersects(z.getBoundingBox())) {
                        getroffen = true;
                        playSound(SoundEvents.EVOKER_FANGS_ATTACK, 1.2f, 0.6f);
                        if (doHurtTarget(z)) z.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1), Sumpflauerer.this);
                    }
                    if (zeit <= 0) {
                        setZustand(VERFOLGT);
                        zeit = 60;
                    }
                }
                default -> {
                    if (tickCount % 6 == 0) getNavigation().moveTo(z, isInWater() ? 1.5 : 1.0);
                    if (zeit < 35 && weite < 4.5 * 4.5) drohen(10);
                    else if (zeit <= 0) stoesse = 9;   // zu weit weg: aufgeben
                }
            }
        }
    }

    /** Liegt er trocken, kriecht er ins nächste Wasser zurück. */
    private final class ZumWasserGoal extends Goal {
        @Nullable
        private BlockPos wasser;

        ZumWasserGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isInWater() || random.nextInt(reducedTickDelay(40)) != 0) return false;
            wasser = BlockPos.findClosestMatch(blockPosition(), 14, 5, p -> level().getFluidState(p).is(FluidTags.WATER)).orElse(null);
            return wasser != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isInWater() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            getNavigation().moveTo(wasser.getX() + 0.5, wasser.getY(), wasser.getZ() + 0.5, 1);
        }
    }

    // ------------------------------------------------------------------ Geräusche und Animation

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8f;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 5, t -> !TierAnim.laeuft(t) ? "stehen" : t.isInWater() ? "schwimmen" : "gehen",
                new String[]{"stehen", "gehen", "schwimmen"}, new String[]{"drohen", "biss"});
    }
}
