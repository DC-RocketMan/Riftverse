package dev.riftverse.lumora.tier;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Sturmangriff des Lumbok (M12b-05): erst drohen (scharren, Hörner senken), dann geradeaus über das Ziel hinweg stürmen.
 * Weil die Richtung beim Losrennen feststeht, kann man zur Seite ausweichen (M12b-13: jeder Angriff kündigt sich an). Nach
 * einigen Stürmen beruhigt sich das Tier.
 */
class SturmGoal extends Goal {
    private static final int DROHEN = 26, STURM_MAX = 45, PAUSE = 30, STUERME = 4;

    private final Lumbok tier;
    private int phase, zeit, stuerme;
    @Nullable
    private Vec3 ziel;

    SturmGoal(Lumbok tier) {
        this.tier = tier;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        LivingEntity z = tier.getTarget();
        return z != null && z.isAlive() && !tier.isBaby() && tier.distanceToSqr(z) < 24 * 24;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity z = tier.getTarget();
        return z != null && z.isAlive() && stuerme < STUERME && tier.distanceToSqr(z) < 32 * 32;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        stuerme = 0;
        drohen();
    }

    @Override
    public void stop() {
        tier.setStuermt(false);
        tier.setTarget(null);
        tier.setLastHurtByMob(null);
        tier.getNavigation().stop();
    }

    private void drohen() {
        phase = 0;
        // nicht alle Tiere der Herde stürmen im selben Moment
        zeit = DROHEN + tier.getRandom().nextInt(14);
        tier.setStuermt(false);
        tier.getNavigation().stop();
        tier.triggerAnim(TierAnim.AKTION, "drohen");
        tier.playSound(SoundEvents.GOAT_PREPARE_RAM, 1.2f, 0.55f + tier.getRandom().nextFloat() * 0.1f);
    }

    @Override
    public void tick() {
        LivingEntity z = tier.getTarget();
        if (z == null) return;
        zeit--;
        switch (phase) {
            case 0 -> {
                tier.getLookControl().setLookAt(z, 60, 30);
                tier.setYBodyRot(tier.getYHeadRot());
                if (zeit % 5 == 0) staub(6);
                if (zeit <= 0) {
                    // über das Ziel hinaus, geradeaus
                    Vec3 r = z.position().subtract(tier.position()).multiply(1, 0, 1);
                    ziel = tier.position().add(r.normalize().scale(r.length() + 5));
                    phase = 1;
                    zeit = STURM_MAX;
                    tier.setStuermt(true);
                    tier.playSound(SoundEvents.RAVAGER_ROAR, 0.7f, 1.5f);
                }
            }
            case 1 -> {
                tier.getNavigation().moveTo(ziel.x, ziel.y, ziel.z, 2.4);
                if (zeit % 3 == 0) staub(3);
                if (tier.getBoundingBox().inflate(0.5, 0.2, 0.5).intersects(z.getBoundingBox())) {
                    tier.triggerAnim(TierAnim.AKTION, "stoss");
                    tier.doHurtTarget(z);
                    Vec3 r = z.position().subtract(tier.position()).normalize();
                    z.knockback(1.4, -r.x, -r.z);
                    tier.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.2f, 0.7f);
                    pause();
                } else if (zeit <= 0 || tier.position().multiply(1, 0, 1).distanceToSqr(ziel.multiply(1, 0, 1)) < 2.5) {
                    pause();
                }
            }
            default -> {
                if (zeit <= 0 && stuerme < STUERME) drohen();
            }
        }
    }

    private void pause() {
        phase = 2;
        zeit = PAUSE;
        stuerme++;
        tier.setStuermt(false);
        tier.getNavigation().stop();
    }

    private void staub(int n) {
        BlockState b = tier.getBlockStateOn();
        if (tier.level() instanceof ServerLevel l && !b.isAir()) {
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), tier.getX(), tier.getY() + 0.1, tier.getZ(), n, 0.6, 0.05, 0.6, 0.05);
        }
    }
}
