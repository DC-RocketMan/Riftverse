package dev.riftverse.lumora.tier;

import dev.riftverse.registry.ModLumora;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Stachelroller (M12b-11): friedlicher Käfersucher der Farnschluchten. Kommt man ihm zu schnell zu nahe, rollt er sich ein.
 * Eingerollt sticht er jeden, der ihn berührt oder mit der Hand schlägt. Nach einem Treffer rollt er davon.
 */
public class Stachelroller extends LumoraWesen {
    static final int OFFEN = 0, KUGEL = 1, ROLLT = 2;
    private int zeit, stichPause, stachelIn;
    private Vec3 richtung = Vec3.ZERO;

    public Stachelroller(EntityType<? extends Stachelroller> type, Level level) {
        super(type, level);
        xpReward = 2;
        stachelIn = 4800 + random.nextInt(4800);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1) {
            @Override
            public boolean canUse() {
                return zustand() == OFFEN && super.canUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean eingerollt() {
        return zustand() != OFFEN;
    }

    private void einrollen(int ticks) {
        if (zustand() == OFFEN) playSound(SoundEvents.ARMADILLO_ROLL, 1, 1);
        if (zustand() != ROLLT) setZustand(KUGEL);
        zeit = Math.max(zeit, ticks);
        getNavigation().stop();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (stichPause > 0) stichPause--;
        if (--stachelIn <= 0) {
            stachelIn = 4800 + random.nextInt(4800);
            spawnAtLocation(ModLumora.STACHEL.get());
            playSound(SoundEvents.ARMADILLO_SCUTE_DROP, 1, 1);
        }
        if (tickCount % 5 == 0) {
            // Schleichen beruhigt: Nur wer normal läuft, erschreckt ihn
            Player p = level().getNearestPlayer(getX(), getY(), getZ(), 5, e -> e instanceof Player q && !q.isSpectator() && !q.isCreative() && !q.isDiscrete());
            if (p != null) einrollen(70);
            else if (zustand() == OFFEN && !level().getEntitiesOfClass(Nachtpirscher.class, getBoundingBox().inflate(7)).isEmpty()) einrollen(100);
        }
        if (zustand() == ROLLT && onGround()) {
            setDeltaMovement(richtung.x * 0.42, getDeltaMovement().y, richtung.z * 0.42);
            float yaw = (float) (Mth.atan2(richtung.z, richtung.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(yaw);
            setYBodyRot(yaw);
            if (horizontalCollision) richtung = new Vec3(-richtung.z, 0, richtung.x);
        }
        if (eingerollt()) {
            getNavigation().stop();
            if (stichPause == 0) {
                for (LivingEntity l : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.12), e -> e != this && !(e instanceof Stachelroller) && jagdbar(e))) stechen(l);
            }
            if (--zeit <= 0) {
                if (zustand() == ROLLT) {
                    setZustand(KUGEL);
                    zeit = 50;
                } else {
                    setZustand(OFFEN);
                    playSound(SoundEvents.ARMADILLO_UNROLL_FINISH, 1, 1);
                }
            }
        }
    }

    private void stechen(LivingEntity l) {
        if (l.hurt(damageSources().thorns(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
            stichPause = 15;
            playSound(SoundEvents.THORNS_HIT, 1, 1);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean warKugel = eingerollt();
        if (warKugel && !source.is(DamageTypes.GENERIC_KILL) && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) amount *= 0.3f;
        boolean r = super.hurt(source, amount);
        if (level().isClientSide || !isAlive()) return r;
        if (source.getDirectEntity() instanceof LivingEntity l) {
            if (warKugel && jagdbar(l)) stechen(l);
            // weg vom Angreifer
            Vec3 w = position().subtract(l.position()).multiply(1, 0, 1);
            richtung = w.lengthSqr() < 0.01 ? getForward().multiply(1, 0, 1).normalize() : w.normalize();
            if (r) {
                if (zustand() == OFFEN) playSound(SoundEvents.ARMADILLO_ROLL, 1, 1);
                setZustand(ROLLT);
                zeit = 45;
            }
        }
        return r;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return eingerollt() ? null : SoundEvents.ARMADILLO_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return eingerollt() ? SoundEvents.ARMADILLO_HURT_REDUCED : SoundEvents.ARMADILLO_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ARMADILLO_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Übergang 0: Kugel und Tier tauschen die Größe, dazwischen soll man nichts Halbes sehen
        TierAnim.eintragen(this, controllers, 0, t -> t.zustand() == ROLLT ? "rollen" : t.zustand() == KUGEL ? "kugel" : TierAnim.laeuft(t) ? "gehen" : "stehen",
                new String[]{"stehen", "gehen", "kugel", "rollen"}, new String[]{});
    }
}
