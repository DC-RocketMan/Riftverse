package dev.riftverse.steppe;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Murmeltier (M14-18): hält neben seinem Bau Wache. Kommt jemand näher, pfeift es, und im nächsten Augenblick ist die ganze
 * Gruppe unter der Erde. Erst wenn es lange ruhig war, schaut wieder eins heraus.
 */
public class Murmeltier extends LumoraWesen {
    public static final int FRISST = 0, WACHT = 1, IM_BAU = 2;
    private static final double SICHT = 13;

    @Nullable
    private BlockPos bau;
    private int zeit;
    private boolean laeuftHeim;

    public Murmeltier(EntityType<? extends Murmeltier> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7) {
            @Override
            public boolean canUse() {
                return zustand() == FRISST && !laeuftHeim && super.canUse();
            }
        });
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    public void bauSetzen(BlockPos p) {
        bau = p.immutable();
        restrictTo(p, 7);
    }

    public boolean imBau() {
        return zustand() == IM_BAU;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (bau == null) bauSetzen(blockPosition());
        zeit--;
        if (imBau()) {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (zeit <= 0) {
                if (gefahr(SICHT + 4) != null) zeit = 60 + random.nextInt(80);
                else auftauchen();
            }
            return;
        }
        if (laeuftHeim) {
            if (zeit <= 0 || bau.closerToCenterThan(position(), 1.3)) verschwinden();
            else if (getNavigation().isDone()) getNavigation().moveTo(bau.getX() + 0.5, bau.getY(), bau.getZ() + 0.5, 1.6);
            return;
        }
        if (tickCount % 8 == 0) {
            LivingEntity g = gefahr(SICHT);
            if (g != null) {
                pfeifen(g);
                return;
            }
        }
        if (zeit <= 0) {
            setZustand(zustand() == WACHT ? FRISST : WACHT);
            if (zustand() == WACHT) getNavigation().stop();
            zeit = 100 + random.nextInt(160);
        }
    }

    @Nullable
    private LivingEntity gefahr(double weit) {
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(weit, 40, weit),
                e -> e instanceof Player || e instanceof Steppenwolf || e instanceof Steppenadler)) {
            if (e instanceof Steppenadler a) {
                if (a.stuerzt()) return a;
                continue;
            }
            if (e.isSpectator() || e instanceof Player p && p.isCreative()) continue;
            double d = e.distanceTo(this);
            if (d < (e.isSteppingCarefully() ? weit * 0.4 : weit)) return e;
        }
        return null;
    }

    /** Warnpfiff: Alle in der Nähe rennen zu ihrem Bau. */
    private void pfeifen(LivingEntity wovor) {
        setZustand(WACHT);
        aktion("pfeifen");
        getLookControl().setLookAt(wovor);
        playSound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 1.6f, 1.95f);
        for (Murmeltier m : level().getEntitiesOfClass(Murmeltier.class, getBoundingBox().inflate(20, 8, 20), m -> !m.imBau())) {
            m.laeuftHeim = true;
            m.zeit = (m == this ? 16 : 4) + 34 + random.nextInt(10);
            if (m != this) m.setZustand(FRISST);
        }
    }

    public void verschwinden() {
        laeuftHeim = false;
        setZustand(IM_BAU);
        zeit = 220 + random.nextInt(260);
        getNavigation().stop();
        erde();
        if (bau != null && bau.closerToCenterThan(position(), 9)) setPos(Vec3.atBottomCenterOf(bau));
    }

    private void auftauchen() {
        setZustand(WACHT);
        zeit = 120;
        erde();
    }

    private void erde() {
        playSound(SoundEvents.ROOTED_DIRT_BREAK, 0.7f, 1.2f);
        if (level() instanceof ServerLevel l) {
            l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY() + 0.1, getZ(), 14, 0.25, 0.1, 0.25, 0.08);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return imBau() && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(s);
    }

    @Override
    public boolean isPickable() {
        return !imBau() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !imBau() && super.isPushable();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, 4, m -> TierAnim.laeuft(m) ? "gehen" : m.zustand() == WACHT ? "wachen" : "stehen",
                new String[]{"stehen", "wachen", "gehen"}, new String[]{"pfeifen"});
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (bau != null) tag.put("Bau", NbtUtils.writeBlockPos(bau));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Bau").ifPresent(this::bauSetzen);
    }
}
