package dev.riftverse.steppe;

import dev.riftverse.lumora.tier.LumoraFlieger;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/** Steppenadler (M14-18): kreist hoch am Himmel und stürzt sich ab und zu auf ein Murmeltier. Meistens ist es schneller. */
public class Steppenadler extends LumoraFlieger {
    public static final int KREIST = 0, STURZ = 1, STEIGT = 2;

    @Nullable
    private Vec3 mitte;
    private double winkel, radius = 18, hoehe = 30;
    private int zeit;
    @Nullable
    private Murmeltier beute;

    public Steppenadler(EntityType<? extends Steppenadler> type, Level level) {
        super(type, level);
        winkel = random.nextDouble() * Math.PI * 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.4);
    }

    private double boden(double x, double z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        zeit++;
        if (mitte == null || zeit % 1200 == 0) {
            mitte = position().add(random.nextInt(61) - 30, 0, random.nextInt(61) - 30);
            radius = 14 + random.nextInt(16);
            hoehe = 24 + random.nextInt(18);
        }
        switch (zustand()) {
            case STURZ -> {
                if (beute == null || !beute.isAlive() || beute.imBau() || zeit > 130) {
                    steigen();
                    return;
                }
                steuern(beute.position().add(0, 0.3, 0), 0.95, 0.16);
                if (distanceToSqr(beute) < 3.2) {
                    if (random.nextInt(3) == 0) beute.hurt(damageSources().mobAttack(this), 20);
                    else beute.verschwinden();
                    steigen();
                } else if (horizontalCollision || onGround()) steigen();
            }
            case STEIGT -> {
                Vec3 v = Vec3.directionFromRotation(0, getYRot()).scale(14);
                steuern(position().add(v.x, 12, v.z), 0.5, 0.09);
                if (getY() - boden(getX(), getZ()) > hoehe - 4) {
                    setZustand(KREIST);
                    zeit = 1;
                }
            }
            default -> {
                winkel += 0.34 / radius;
                double x = mitte.x + Math.cos(winkel) * radius, z = mitte.z + Math.sin(winkel) * radius;
                if (!geladen(new Vec3(x, getY(), z))) {
                    mitte = null;
                    return;
                }
                steuern(new Vec3(x, boden(x, z) + hoehe + 2.5 * Math.sin(winkel * 1.7), z), 0.42, 0.07);
                if (random.nextInt(700) == 0) schreien();
                if (zeit % 160 == 0 && random.nextInt(3) == 0) {
                    var nahe = level().getEntitiesOfClass(Murmeltier.class, getBoundingBox().inflate(44, 60, 44), m -> !m.imBau());
                    if (!nahe.isEmpty()) {
                        beute = nahe.get(random.nextInt(nahe.size()));
                        setZustand(STURZ);
                        zeit = 0;
                        schreien();
                    }
                }
            }
        }
    }

    private void steigen() {
        setZustand(STEIGT);
        beute = null;
        setDeltaMovement(getDeltaMovement().multiply(0.8, 0, 0.8).add(0, 0.3, 0));
    }

    private void schreien() {
        playSound(SoundEvents.PHANTOM_AMBIENT, 2.4f, 1.75f + random.nextFloat() * 0.2f);
    }

    /** Jagt er gerade? Dann verstecken sich die Murmeltiere. */
    public boolean stuerzt() {
        return zustand() == STURZ;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, 8, a -> a.zustand() == STURZ ? "sturz" : a.zustand() == STEIGT || a.steigt() ? "fliegen" : "segeln",
                new String[]{"segeln", "fliegen", "sturz"}, new String[0]);
    }
}
