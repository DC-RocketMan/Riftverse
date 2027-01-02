package dev.riftverse.steppe;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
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

import java.util.UUID;

/**
 * Bison (M14-17): friedlich, solange man ihn in Ruhe lässt. Ein Schlag, und die ganze Herde rennt los, vom Angreifer weg, und
 * überrennt alles, was im Weg steht. Wer vor der Herde steht statt neben ihr, hat Pech.
 */
public class Bison extends LumoraWesen implements Herdentier {
    private static final EntityDataAccessor<Boolean> LEIT = SynchedEntityData.defineId(Bison.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> KALB = SynchedEntityData.defineId(Bison.class, EntityDataSerializers.BOOLEAN);
    public static final int STAMPEDE = 200;

    @Nullable
    private UUID leit;
    private Vec3 richtung = Vec3.ZERO;
    private int rennzeit;

    public Bison(EntityType<? extends Bison> type, Level level) {
        super(type, level);
        xpReward = 4;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ARMOR, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LEIT, false);
        b.define(KALB, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Herde.Rennen(this, 2.1));
        goalSelector.addGoal(3, new Herde.Folgen(this, 6, 13, 0.9, 1.8));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7, 0.0008f));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ Herde

    @Override
    public boolean leittier() {
        return entityData.get(LEIT);
    }

    @Override
    public void leittierSetzen(boolean ja) {
        entityData.set(LEIT, ja);
        if (ja) leit = null;
    }

    @Nullable
    @Override
    public UUID leit() {
        return leit;
    }

    @Override
    public void leitSetzen(@Nullable UUID l) {
        leit = l;
    }

    @Override
    public Vec3 rennrichtung() {
        return richtung;
    }

    @Override
    public int rennzeit() {
        return rennzeit;
    }

    @Override
    public void rennen(Vec3 r, int ticks) {
        richtung = r;
        rennzeit = ticks;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Herde.pflegen(this);
        if (rennzeit <= 0) {
            if (getNavigation().isDone() && random.nextInt(260) == 0) aktion("grasen");
            return;
        }
        rennzeit--;
        if (getDeltaMovement().horizontalDistanceSqr() < 0.008) return;
        if (tickCount % 3 == 0) Herde.staub(this, 5);
        if (tickCount % 6 == 0) playSound(SoundEvents.RAVAGER_STEP, 0.9f, 0.8f + random.nextFloat() * 0.2f);
        if (!isBaby()) ueberrennen((ServerLevel) level());
    }

    private void ueberrennen(ServerLevel level) {
        Vec3 v = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity z : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0, 0.35), e -> !(e instanceof Bison) && e.isAlive())) {
            if (z instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
            // Wer hinter oder neben dem Tier steht, wird nicht getroffen
            if (z.position().subtract(position()).normalize().dot(v) < 0.1) continue;
            if (z.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                z.knockback(1.1, -v.x, -v.z);
                z.push(0, 0.18, 0);
                playSound(SoundEvents.GOAT_RAM_IMPACT, 1, 0.7f);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide && rennzeit < STAMPEDE - 60) {
            Vec3 von = quelle.getSourcePosition();
            Herde.losrennen(this, von == null ? getLookAngle() : position().subtract(von), STAMPEDE);
            playSound(SoundEvents.RAVAGER_ROAR, 1.6f, 1.25f);
        }
        return getroffen;
    }

    // ------------------------------------------------------------------ Kalb, Klang, Speichern

    public void kalbSetzen(boolean ja) {
        entityData.set(KALB, ja);
        refreshDimensions();
        if (ja) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(18);
            setHealth(18);
        }
    }

    @Override
    public boolean isBaby() {
        return entityData.get(KALB);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? super.getDefaultDimensions(pose).scale(0.55f) : super.getDefaultDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (KALB.equals(key)) refreshDimensions();
        super.onSyncedDataUpdated(key);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COW_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.COW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COW_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isBaby() ? 0.85f : 0.55f);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, "stehen", "gehen", "rennen", b -> b.walkAnimation.speed() > 0.8f, new String[]{"grasen", "drohen"});
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Leittier", leittier());
        tag.putBoolean("Kalb", isBaby());
        if (leit != null) tag.putUUID("Leit", leit);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(LEIT, tag.getBoolean("Leittier"));
        entityData.set(KALB, tag.getBoolean("Kalb"));
        leit = tag.hasUUID("Leit") ? tag.getUUID("Leit") : null;
    }
}
