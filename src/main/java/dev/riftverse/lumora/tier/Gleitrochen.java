package dev.riftverse.lumora.tier;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.Comparator;

/**
 * Gleitrochen (M12b-06): segelt in Schwärmen von 3 bis 6 zwischen den schwebenden Bergen. Friedlich. Schlägt man einen,
 * fliegt genau dieser den Angreifer an und peitscht ihn mit dem Schwanz.
 */
public class Gleitrochen extends LumoraFlieger {
    private static final int SEGELT = 0, WEHRT_SICH = 1;
    @Nullable
    private Vec3 ziel;
    private int zielZeit, wehrZeit, hiebPause;

    public Gleitrochen(EntityType<? extends Gleitrochen> type, Level level) {
        super(type, level);
        xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ATTACK_KNOCKBACK, 1.6).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (hiebPause > 0) hiebPause--;
        LivingEntity feind = getTarget() != null ? getTarget() : getLastHurtByMob();
        if (zustand() == WEHRT_SICH) {
            if (--wehrZeit <= 0 || !jagdbar(feind) || distanceToSqr(feind) > 45 * 45) {
                setZustand(SEGELT);
                setTarget(null);
                setLastHurtByMob(null);
                ziel = position().add(0, 25, 0);
                zielZeit = 120;
                return;
            }
            // vorbeifliegen, zuschlagen, wenden
            Vec3 f = feind.position().add(0, feind.getBbHeight() * 0.6, 0);
            if (hiebPause > 25) {
                steuern(position().add(getLookAngle().multiply(1, 0, 1).normalize().scale(8)).add(0, 3, 0), 0.5, 0.1);
            } else {
                steuern(f, 0.55, 0.12);
                if (distanceToSqr(f) < 2.6 * 2.6 && hiebPause == 0) {
                    hiebPause = 50;
                    aktion("hieb");
                    playSound(SoundEvents.PHANTOM_SWOOP, 1.2f, 0.7f);
                    doHurtTarget(feind);
                }
            }
            return;
        }
        Gleitrochen vorn = leittier();
        if (vorn != this && vorn.ziel != null) {
            // Platz in der Keilform hinter dem Leittier
            double w = Math.toRadians(vorn.getYRot()), seite = (getId() % 2 == 0 ? 1 : -1) * (4.5 + getId() % 3), hinten = 4 + getId() % 4;
            Vec3 platz = vorn.position().add(Math.sin(w) * hinten + Math.cos(w) * seite, Math.sin((tickCount + getId() * 37) * 0.03) * 1.5,
                    -Math.cos(w) * hinten + Math.sin(w) * seite);
            steuern(platz, 0.42, 0.06);
            return;
        }
        if (ziel == null || --zielZeit <= 0 || distanceToSqr(ziel) < 16 || horizontalCollision && tickCount % 20 == 0) neuesZiel();
        steuern(ziel, 0.3, 0.035);
    }

    /** Das Tier mit der kleinsten Nummer führt den Schwarm. */
    private Gleitrochen leittier() {
        return level().getEntitiesOfClass(Gleitrochen.class, getBoundingBox().inflate(48), g -> g.isAlive() && g.zustand() == SEGELT)
                .stream().min(Comparator.comparingInt(Gleitrochen::getId)).orElse(this);
    }

    private void neuesZiel() {
        zielZeit = 200 + random.nextInt(200);
        for (int i = 0; i < 10; i++) {
            double w = Math.toRadians(getYRot() + 90) + (random.nextDouble() - 0.5) * (1.6 + i * 0.4), l = 30 + random.nextInt(35);
            // nicht aus der Gegend verschwinden: Wer weit weg ist, dreht zum Spieler um
            net.minecraft.world.entity.player.Player p = level().getNearestPlayer(this, -1);
            if (p != null && p.position().subtract(position()).horizontalDistance() > 60) {
                w = Math.atan2(p.getZ() - getZ(), p.getX() - getX()) + (random.nextDouble() - 0.5) * 1.2;
            }
            Vec3 z = new Vec3(getX() + Math.cos(w) * l, Mth.clamp(getY() + random.nextInt(41) - 20, 105, 235), getZ() + Math.sin(w) * l);
            if (geladen(z) && freieBahn(position(), z)) {
                ziel = z;
                return;
            }
        }
        ziel = position().add((random.nextDouble() - 0.5) * 20, 12, (random.nextDouble() - 0.5) * 20);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean getroffen = super.hurt(source, amount);
        if (getroffen && !level().isClientSide && source.getEntity() instanceof LivingEntity l && jagdbar(l)) {
            setTarget(l);
            setZustand(WEHRT_SICH);
            wehrZeit = 300;
        }
        return getroffen;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.DOLPHIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DOLPHIN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.55f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 12, t -> t.zustand() == WEHRT_SICH || t.steigt() ? "schlagen" : "gleiten",
                new String[]{"gleiten", "schlagen"}, new String[]{"hieb"});
    }
}
