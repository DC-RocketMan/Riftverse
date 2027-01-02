package dev.riftverse.steppe;

import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModWeite;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * Wildpferd der Steppe (M14-16): lebt in Herden von 8 bis 20 Tieren mit einem Leittier. Wer angerannt kommt, verscheucht die
 * ganze Herde; wer schleicht, darf aufsitzen und das Tier wie jedes Pferd zähmen. Zähmt man das Leittier, gehört einem die
 * Herde: Alle sind zahm und folgen ihm.
 */
public class Wildpferd extends AbstractHorse implements GeoEntity, Herdentier {
    private static final EntityDataAccessor<Boolean> LEIT = SynchedEntityData.defineId(Wildpferd.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> FARBE = SynchedEntityData.defineId(Wildpferd.class, EntityDataSerializers.BYTE);
    /** Tönung des Fells: falb, kastanie, grau, hell, dunkel. */
    private static final int[] FARBEN = {0xFFFFFF, 0xE0A884, 0xC8C8CE, 0xFFF4DC, 0xA88C7C};
    private static final double SCHEU = 10;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID leit;
    private Vec3 richtung = Vec3.ZERO;
    private int rennzeit, ruhig, angeschlichen;

    public Wildpferd(EntityType<? extends Wildpferd> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 40);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(LEIT, false);
        b.define(FARBE, (byte) 0);
    }

    @Override
    protected void randomizeAttributes(RandomSource r) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(generateMaxHealth(r::nextInt));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Math.max(0.2, generateSpeed(r::nextDouble)));
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(generateJumpStrength(r::nextDouble));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType typ, @Nullable SpawnGroupData daten) {
        int w = random.nextInt(10);
        entityData.set(FARBE, (byte) (w < 5 ? 0 : w < 7 ? 1 : w < 8 ? 2 : w < 9 ? 3 : 4));
        return super.finalizeSpawn(level, d, typ, daten);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Herde.Rennen(this, 1.85));
        goalSelector.addGoal(5, new Herde.Folgen(this, 5, 11, 1.0, 1.75));
    }

    /** Fellfarbe als Tönung; das Leittier ist dunkler. */
    public int toenung() {
        int f = FARBEN[Math.floorMod(entityData.get(FARBE), FARBEN.length)];
        if (!leittier()) return f;
        return (f >> 16 & 255) * 3 / 4 << 16 | (f >> 8 & 255) * 7 / 10 << 8 | (f & 255) * 2 / 3;
    }

    // ------------------------------------------------------------------ Herde

    @Override
    public boolean leittier() {
        return entityData.get(LEIT);
    }

    @Override
    public void leittierSetzen(boolean ja) {
        entityData.set(LEIT, ja);
        if (ja) {
            leit = null;
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(28, getAttribute(Attributes.MAX_HEALTH).getBaseValue()));
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Math.max(0.28, getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue()));
        }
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
        if (isTamed() && Herde.leittier(this) == null && !leittier()) return;
        richtung = r;
        rennzeit = ticks;
        ruhig = 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (rennzeit > 0) {
            rennzeit--;
            if (tickCount % 4 == 0 && getDeltaMovement().horizontalDistanceSqr() > 0.01) Herde.staub(this, 3);
        }
        if (ruhig > 0) ruhig--;
        if (!isTamed()) Herde.pflegen(this);
        if (isTamed() || isVehicle() || rennzeit > 0 || tickCount % 10 != 0) return;
        Player p = level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player s && !s.isCreative() && !s.isSpectator());
        if (p == null) {
            angeschlichen = 0;
            return;
        }
        if (p.isSteppingCarefully() || isFood(p.getMainHandItem())) {
            // Wer sich anschleicht, dem trauen sie nach kurzer Zeit
            if (++angeschlichen >= 4 && ruhig == 0 && distanceToSqr(p) < 36) {
                for (PathfinderMob m : Herde.mitglieder(this)) if (m instanceof Wildpferd w && w.distanceToSqr(p) < 12 * 12) w.ruhig = 400;
                playSound(SoundEvents.HORSE_BREATHE, 1, 1);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.6, getZ(), 5, 0.4, 0.3, 0.4, 0);
            }
            return;
        }
        if (ruhig > 0) return;
        playSound(SoundEvents.HORSE_ANGRY, 1.2f, 1);
        Herde.losrennen(this, position().subtract(p.position()), 70);
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide && !isTamed()) {
            Vec3 von = quelle.getSourcePosition();
            Herde.losrennen(this, von == null ? getLookAngle() : position().subtract(von), 160);
        }
        return getroffen;
    }

    /** Das Leittier zu zähmen zähmt die Herde (M14-16). */
    @Override
    public boolean tameWithName(Player spieler) {
        boolean ok = super.tameWithName(spieler);
        if (level().isClientSide) return ok;
        if (!leittier()) {
            leit = null;
            return ok;
        }
        int n = 0;
        for (PathfinderMob m : Herde.mitglieder(this)) {
            if (m == this || !(m instanceof Wildpferd w)) continue;
            w.setTamed(true);
            w.setOwnerUUID(spieler.getUUID());
            w.rennzeit = 0;
            level().broadcastEntityEvent(w, (byte) 7);
            n++;
        }
        if (n > 0) {
            spieler.displayClientMessage(Component.translatable("meldung.riftverse.steppe.herde", n).withStyle(ChatFormatting.GOLD), true);
            playSound(SoundEvents.HORSE_GALLOP, 1.4f, 0.9f);
            if (spieler instanceof net.minecraft.server.level.ServerPlayer s) Erfolg.geben(s, "herrin_der_herde", "herde");
        }
        return ok;
    }

    // ------------------------------------------------------------------ Pferd

    @Override
    public boolean isFood(ItemStack s) {
        return super.isFood(s) || s.is(ModWeite.WINDGRAS.get().asItem());
    }

    @Override
    protected boolean handleEating(Player p, ItemStack s) {
        if (!s.is(ModWeite.WINDGRAS.get().asItem())) return super.handleEating(p, s);
        if (getHealth() < getMaxHealth()) heal(2);
        if (isBaby()) ageUp(20);
        if (!isTamed()) modifyTemper(4);
        playSound(SoundEvents.HORSE_EAT, 1, 1);
        return true;
    }

    @Override
    public boolean canMate(Animal a) {
        return a != this && a instanceof Wildpferd w && canParent() && w.canParent();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob anderer) {
        Wildpferd k = ModEntities.WILDPFERD.get().create(level);
        if (k != null) {
            k.entityData.set(FARBE, random.nextBoolean() || !(anderer instanceof Wildpferd w) ? entityData.get(FARBE) : w.entityData.get(FARBE));
            setOffspringAttributes(anderer, k);
            k.leit = leittier() ? getUUID() : leit;
        }
        return k;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return !isTamed() && !hasCustomName() && d > SteppenBestand.FERN * SteppenBestand.FERN;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.HORSE_HURT;
    }

    @Override
    protected SoundEvent getAngrySound() {
        return SoundEvents.HORSE_ANGRY;
    }

    @Override
    protected SoundEvent getEatingSound() {
        return SoundEvents.HORSE_EAT;
    }

    // ------------------------------------------------------------------ Animation und Speichern

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, 5, w -> w.isStanding() ? "steigen" : TierAnim.laeuft(w) ? w.walkAnimation.speed() > 0.85f ? "rennen" : "gehen"
                : w.isEating() ? "grasen" : "stehen", new String[]{"stehen", "gehen", "rennen", "grasen", "steigen"}, new String[0]);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Leittier", leittier());
        tag.putByte("Farbe", entityData.get(FARBE));
        if (leit != null) tag.putUUID("Leit", leit);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(LEIT, tag.getBoolean("Leittier"));
        entityData.set(FARBE, tag.getByte("Farbe"));
        leit = tag.hasUUID("Leit") ? tag.getUUID("Leit") : null;
    }
}
