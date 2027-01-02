package dev.riftverse.klippen;

import dev.riftverse.lumora.tier.LumoraFlieger;
import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.universe.weite.KlippenPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Papageitaucher: steht in Gruppen auf der Klippenkante, watschelt ein Stück, schwirrt aufs Meer hinaus und kommt zurück. Wer
 * angerannt kommt, scheucht die ganze Gruppe auf.
 */
public class Papageitaucher extends LumoraFlieger {
    public static final int STEHT = 0, FLIEGT = 1, LANDET = 2;

    @Nullable
    private BlockPos platz;
    @Nullable
    private Vec3 ziel;
    private int zeit;

    public Papageitaucher(EntityType<? extends Papageitaucher> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 5).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.4);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        zeit++;
        if (platz == null) platz = blockPosition();
        switch (zustand()) {
            case FLIEGT -> {
                if (ziel == null || distanceToSqr(ziel) < 20 || zeit % 120 == 0) {
                    if (zeit > 300 && random.nextInt(3) == 0) {
                        ziel = Vec3.atBottomCenterOf(platz);
                        setZustand(LANDET);
                        zeit = 0;
                        return;
                    }
                    ziel = meer();
                }
                steuern(ziel, 0.62, 0.08);
            }
            case LANDET -> {
                if (ziel == null) ziel = Vec3.atBottomCenterOf(platz);
                double d = position().distanceTo(ziel_());
                // zuerst über den Platz, dann hinunter
                Vec3 hin = d > 9 ? ziel_().add(0, 5, 0) : ziel_();
                steuern(hin, d > 9 ? 0.55 : 0.28, 0.12);
                if (d < 1.3 || verticalCollision && getDeltaMovement().y <= 0.02 || zeit > 500) {
                    setZustand(STEHT);
                    setDeltaMovement(Vec3.ZERO);
                    setXRot(0);
                    zeit = 0;
                    ziel = null;
                }
            }
            default -> stehen();
        }
    }

    private Vec3 ziel_() {
        return ziel == null ? position() : ziel;
    }

    private void stehen() {
        Vec3 v = getDeltaMovement();
        if (!onGround()) v = new Vec3(v.x * 0.8, Math.max(-0.5, v.y - 0.06), v.z * 0.8);
        else if (ziel != null) {
            Vec3 d = ziel.subtract(position());
            double l = d.horizontalDistance();
            if (l < 0.4 || horizontalCollision || zeit % 90 == 0) ziel = null;
            else {
                v = new Vec3(d.x / l * 0.05, -0.05, d.z / l * 0.05);
                setYRot(Mth.rotLerp(0.3f, getYRot(), (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90));
            }
        } else v = new Vec3(0, -0.05, 0);
        setDeltaMovement(v);
        yBodyRot = yHeadRot = getYRot();
        if (ziel == null && random.nextInt(140) == 0) {
            Vec3 n = position().add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            // nicht über die Kante watscheln
            if (Math.abs(level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(n.x), Mth.floor(n.z)) - getY()) < 1.2) ziel = n;
        }
        Player p = level().getNearestPlayer(this, 9);
        boolean schreck = p != null && !p.isSpectator() && (p.isSprinting() || distanceToSqr(p) < 3.2 * 3.2 && !p.isCrouching());
        if (schreck || isInWater() || random.nextInt(1500) == 0) {
            auffliegen();
            if (schreck) for (Papageitaucher n : level().getEntitiesOfClass(Papageitaucher.class, getBoundingBox().inflate(7), n -> n.zustand() == STEHT)) n.auffliegen();
        }
    }

    public void auffliegen() {
        setZustand(FLIEGT);
        zeit = random.nextInt(80);
        setDeltaMovement(getDeltaMovement().add(0, 0.35, 0));
        ziel = meer();
    }

    /** Ein Punkt über dem offenen Wasser, unterhalb der Klippenkante. */
    private Vec3 meer() {
        KlippenPlan plan = Klippenwetter.plan(level(), blockPosition());
        BlockPos p = platz == null ? blockPosition() : platz;
        for (int i = 0; i < 12; i++) {
            double w = random.nextDouble() * Math.PI * 2, l = 18 + random.nextDouble() * 46, x = p.getX() + Math.cos(w) * l, z = p.getZ() + Math.sin(w) * l;
            if (!geladen(new Vec3(x, getY(), z))) continue;
            if (plan == null || plan.land().kueste(x, z) < -6) {
                double unten = plan == null ? p.getY() : plan.land().spiegel + 3;
                return new Vec3(x, unten + random.nextDouble() * Math.max(6, p.getY() + 8 - unten), z);
            }
        }
        return position().add(random.nextInt(21) - 10, 6, random.nextInt(21) - 10);
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        boolean ok = super.hurt(quelle, menge);
        if (ok && !level().isClientSide && zustand() == STEHT) auffliegen();
        return ok;
    }

    @Override
    public boolean canDrownInFluidType(net.neoforged.neoforge.fluids.FluidType typ) {
        return !isEyeInFluid(FluidTags.WATER) && super.canDrownInFluidType(typ);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return zustand() == STEHT && random.nextInt(3) == 0 ? SoundEvents.SNIFFER_SNIFFING : null;
    }

    @Override
    public float getVoicePitch() {
        return 1.7f + random.nextFloat() * 0.3f;
    }

    @Override
    protected float getSoundVolume() {
        return 0.35f;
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
        TierAnim.eintragen(this, c, 3, a -> a.zustand() != STEHT ? "fliegen" : a.getDeltaMovement().horizontalDistanceSqr() > 1e-4 || Math.abs(a.getX() - a.xo) + Math.abs(a.getZ() - a.zo) > 0.01 ? "gehen" : "stehen",
                new String[]{"stehen", "gehen", "fliegen"}, new String[0]);
    }
}
