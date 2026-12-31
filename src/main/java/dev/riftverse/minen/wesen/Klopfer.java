package dev.riftverse.minen.wesen;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.minen.Laerm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Klopfer (M13-25): blindes Höhlentier, das an den Fels klopft und auf das Echo lauscht. Beim ersten fremden Geräusch erstarrt
 * es, beim zweiten kreischt es, und das hört der Gräber sehr weit. Wer schleicht, kommt unbemerkt vorbei.
 */
public class Klopfer extends LumoraWesen {
    public static final int RUHIG = 0, LAUSCHT = 1, KREISCHT = 2, KLOPFT = 3;
    private static final int LAUSCHZEIT = 60, KREISCHZEIT = 36, PAUSE = 400;
    private int zeit, pause, klopfen = 100 + random.nextInt(200);
    private Vec3 von = Vec3.ZERO;

    public Klopfer(EntityType<? extends Klopfer> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 12);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return zustand() == RUHIG && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return zustand() == RUHIG && super.canContinueToUse();
            }
        });
    }

    /** Ein Geräusch in der Nähe. */
    public void hoeren(Vec3 wo, Laerm.Art art) {
        if (!isAlive() || pause > 0 || zustand() == KREISCHT) return;
        von = wo;
        // kurz nach dem ersten Geräusch zählt dasselbe noch nicht als zweites
        if (zustand() == LAUSCHT && zeit < LAUSCHZEIT - 14 || art.wert >= 20) kreischen();
        else if (zustand() != LAUSCHT) {
            setZustand(LAUSCHT);
            zeit = LAUSCHZEIT;
            getNavigation().stop();
            getLookControl().setLookAt(wo);
            playSound(SoundEvents.SCULK_CLICKING, 1f, 1.5f);
        }
    }

    private void kreischen() {
        setZustand(KREISCHT);
        zeit = KREISCHZEIT;
        pause = PAUSE;
        getNavigation().stop();
        aktion("kreischen");
        playSound(SoundEvents.SCULK_SHRIEKER_SHRIEK, 2.5f, 1.5f);
        if (level() instanceof ServerLevel l) {
            Laerm.machen(l, position(), Laerm.Art.KREISCHEN, this);
            l.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 0.6, getZ(), 1, 0, 0, 0, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (pause > 0) pause--;
        zeit--;
        switch (zustand()) {
            case LAUSCHT -> {
                getLookControl().setLookAt(von);
                if (zeit <= 0) setZustand(RUHIG);
            }
            case KREISCHT -> {
                if (zeit <= 0) {
                    setZustand(RUHIG);
                    Vec3 weg = DefaultRandomPos.getPosAway(this, 16, 6, von);
                    if (weg != null) getNavigation().moveTo(weg.x, weg.y, weg.z, 1.8);
                }
            }
            case KLOPFT -> {
                // Schläge genau dann, wenn die Stirn den Fels trifft
                if (zeit == 44 || zeit == 36 || zeit == 28) playSound(SoundEvents.DEEPSLATE_HIT, 1.6f, 0.7f);
                if (zeit <= 0) setZustand(RUHIG);
            }
            default -> {
                if (--klopfen <= 0 && getNavigation().isDone()) {
                    klopfen = 160 + random.nextInt(320);
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockPos p = blockPosition().relative(d);
                        if (!level().getBlockState(p).isSolid()) continue;
                        setYRot(d.toYRot());
                        yBodyRot = d.toYRot();
                        setYHeadRot(d.toYRot());
                        break;
                    }
                    setZustand(KLOPFT);
                    zeit = 48;
                    aktion("klopfen");
                }
            }
        }
    }

    @Override
    public boolean hurt(DamageSource s, float menge) {
        boolean ja = super.hurt(s, menge);
        if (ja && isAlive() && !level().isClientSide && zustand() != KREISCHT) {
            von = s.getSourcePosition() == null ? position() : s.getSourcePosition();
            kreischen();
        }
        return ja;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.5f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.FROG_STEP, 0.2f, 0.8f);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 3, t -> TierAnim.laeuft(t) ? "huepfen" : "stehen", new String[]{"stehen", "huepfen"}, new String[]{"klopfen", "kreischen"});
    }
}
