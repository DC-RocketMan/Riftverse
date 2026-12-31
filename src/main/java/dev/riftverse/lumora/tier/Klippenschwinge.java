package dev.riftverse.lumora.tier;

import dev.riftverse.registry.ModLumora;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Klippenschwinge (M12b-10): Raubvogel an den schwebenden Bergen. Jagt am Tag. Erst kreist sie über dem Opfer und schreit,
 * dann stößt sie herab. Ein Treffer im Sturzflug bricht den Angriff ab. Wer klettert, bleibt verschont.
 */
public class Klippenschwinge extends LumoraFlieger {
    static final int KREIST = 0, WARNT = 1, STUERZT = 2, STEIGT = 3;
    private static final int WARNZEIT = 70, STUERZE = 3;

    @Nullable
    private Vec3 mitte;
    private int zeit, stuerze, jagdPause = 100;
    private double winkel;

    public Klippenschwinge(EntityType<? extends Klippenschwinge> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.ATTACK_KNOCKBACK, 1.2).add(Attributes.FOLLOW_RANGE, 56);
    }

    private boolean opfer(@Nullable LivingEntity z) {
        return jagdbar(z) && !z.onClimbable() && !z.level().getBlockState(z.blockPosition()).is(ModLumora.FALLWASSER.get())
                && distanceToSqr(z) < 64 * 64;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity z = getTarget();
        zeit--;
        switch (zustand()) {
            case WARNT -> {
                if (!opfer(z)) {
                    abbrechen(200);
                    return;
                }
                kreisen(z.position().add(0, 14, 0), 9, 0.5);
                if (zeit == WARNZEIT - 25) schreien();
                if (zeit <= 0 && freieBahn(position(), z.getEyePosition())) {
                    setZustand(STUERZT);
                    zeit = 50;
                    playSound(SoundEvents.PHANTOM_SWOOP, 1.6f, 0.9f);
                } else if (zeit < -120) {
                    abbrechen(300);   // das Opfer steht unter einem Dach
                }
            }
            case STUERZT -> {
                if (!opfer(z)) {
                    abbrechen(200);
                    return;
                }
                Vec3 ziel = z.position().add(0, z.getBbHeight() * 0.7, 0);
                steuern(ziel.add(ziel.subtract(position()).normalize().scale(3)), 0.95, 0.32);
                if (getBoundingBox().inflate(0.8, 0.5, 0.8).intersects(z.getBoundingBox())) {
                    aktion("krallen");
                    doHurtTarget(z);
                    hochziehen();
                } else if (zeit <= 0 || horizontalCollision || verticalCollision || getY() < z.getY() - 0.5) {
                    hochziehen();
                }
            }
            case STEIGT -> {
                Vec3 v = getDeltaMovement().multiply(1, 0, 1);
                steuern(position().add(v.lengthSqr() < 0.01 ? getForward().scale(6) : v.normalize().scale(6)).add(0, 7, 0), 0.6, 0.15);
                if (zeit <= 0) {
                    if (stuerze >= STUERZE || !opfer(z) || nacht()) {
                        abbrechen(500 + random.nextInt(400));
                    } else {
                        setZustand(WARNT);
                        zeit = WARNZEIT;
                    }
                }
            }
            default -> {
                if (mitte == null) mitte = position();
                kreisen(mitte, 16 + getId() % 6, 0.34);
                if (jagdPause > 0) jagdPause--;
                else if (tickCount % 20 == 0 && z == null && !nacht()) {
                    Player p = level().getNearestPlayer(getX(), getY(), getZ(), 56, e -> e instanceof LivingEntity l && opfer(l));
                    if (p != null && freieBahn(position(), p.getEyePosition())) setTarget(p);
                }
                if (jagdPause <= 0 && opfer(getTarget())) {
                    stuerze = 0;
                    setZustand(WARNT);
                    zeit = WARNZEIT;
                }
            }
        }
    }

    private void kreisen(Vec3 um, double radius, double tempo) {
        winkel += tempo / radius;
        Vec3 p = um.add(Math.cos(winkel) * radius, Math.sin(winkel * 0.7 + getId()) * 2.5, Math.sin(winkel) * radius);
        // Kommt der Vogel nicht nach (Berg im Weg), wandert der Kreis nach oben
        if (horizontalCollision && um == mitte) mitte = mitte.add(0, 1, 0);
        if (distanceToSqr(p) > 12 * 12) winkel -= tempo / radius;
        steuern(p, tempo * 1.25, 0.12);
    }

    private void schreien() {
        aktion("schrei");
        playSound(SoundEvents.PHANTOM_AMBIENT, 3f, 1.5f);
    }

    private void hochziehen() {
        stuerze++;
        setZustand(STEIGT);
        zeit = 35;
    }

    private void abbrechen(int pause) {
        setZustand(KREIST);
        setTarget(null);
        jagdPause = pause;
        if (mitte == null || distanceToSqr(mitte) > 70 * 70) mitte = position().add(0, 20, 0);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !level().isClientSide) {
            if (zustand() == STUERZT) hochziehen();
            if (source.getEntity() instanceof LivingEntity l && getTarget() == null && jagdbar(l)) {
                setTarget(l);
                jagdPause = 0;
            }
        }
        return r;
    }

    /** Für den Rauchtest: sofort jagen, auch ohne Spieler. */
    public void jage(LivingEntity z) {
        setTarget(z);
        jagdPause = 0;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.3f;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 6, t -> switch (t.zustand()) {
            case STUERZT -> "sturz";
            case STEIGT -> "schlagen";
            default -> t.steigt() ? "schlagen" : "kreisen";
        }, new String[]{"kreisen", "schlagen", "sturz"}, new String[]{"schrei", "krallen"});
    }
}
