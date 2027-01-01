package dev.riftverse.minen.wesen;

import dev.riftverse.lumora.tier.LumoraFlieger;
import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.minen.StromLicht;
import dev.riftverse.registry.ModMinen;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Lampenmotte (M13-27): tanzt um brennende Lampen, Blindschirme und die Lampe am Grubenhelm. Kommt der Gräber, fliegen alle
 * auf einmal weg, noch bevor die Lampen flackern. Wer auf sie achtet, hat am meisten Zeit.
 */
public class Lampenmotte extends LumoraFlieger {
    public static final int FLIEGT = 0, SITZT = 1, FLIEHT = 2;
    @Nullable
    private BlockPos lampe;
    @Nullable
    private Player helm;
    private int zeit, suche = random.nextInt(40);

    public Lampenmotte(EntityType<? extends Lampenmotte> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 3).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    public static boolean istLicht(BlockState s) {
        return s.is(ModMinen.BLINDSCHIRM.get()) || s.getBlock() instanceof StromLicht && s.getValue(StromLicht.AN);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        zeit--;
        if (zustand() != FLIEHT && GraeberTakt.unheimlich(level(), position())) {
            setZustand(FLIEHT);
            // nicht alle im selben Tick, aber fast
            zeit = 110 + random.nextInt(12);
            playSound(SoundEvents.BAT_TAKEOFF, 0.5f, 1.8f);
        }
        switch (zustand()) {
            case FLIEHT -> {
                Vec3 v = getDeltaMovement().multiply(1, 0, 1);
                Vec3 r = v.lengthSqr() < 0.001 ? Vec3.directionFromRotation(0, random.nextFloat() * 360) : v.normalize();
                steuern(position().add(r.scale(5)).add(0, 3.5, 0), 0.55, 0.12);
                if (zeit <= 0) discard();
            }
            case SITZT -> {
                setDeltaMovement(Vec3.ZERO);
                if (zeit <= 0 || lampe == null || !istLicht(level().getBlockState(lampe))) setZustand(FLIEGT);
            }
            default -> {
                if (--suche <= 0) {
                    suche = 50 + random.nextInt(40);
                    helm = level().getNearestPlayer(getX(), getY(), getZ(), 9, p -> p instanceof Player q && !q.isSpectator()
                            && q.getItemBySlot(EquipmentSlot.HEAD).is(ModMinen.GRUBENHELM.get()));
                    if (lampe == null || !level().isLoaded(lampe) || !istLicht(level().getBlockState(lampe))) {
                        lampe = BlockPos.findClosestMatch(blockPosition(), 10, 7, p -> istLicht(level().getBlockState(p))).orElse(null);
                    }
                }
                Vec3 mitte = helm != null && helm.isAlive() ? helm.getEyePosition().add(helm.getLookAngle().scale(0.8)) : lampe != null ? Vec3.atCenterOf(lampe) : position();
                double w = (tickCount + getId() * 37) * 0.09, r = 1.3 + 0.7 * Math.sin(w * 0.37 + getId());
                Vec3 ziel = mitte.add(Math.cos(w) * r, 0.2 + 0.8 * Math.sin(w * 0.8 + getId()), Math.sin(w) * r);
                steuern(ziel.add(random.nextGaussian() * 0.25, random.nextGaussian() * 0.25, random.nextGaussian() * 0.25), 0.2, 0.22);
                if (helm == null && lampe != null && zeit < -200 && random.nextInt(60) == 0 && position().closerThan(mitte, 1.7)) {
                    setZustand(SITZT);
                    zeit = 100 + random.nextInt(260);
                }
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEE_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4f;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 4, t -> t.zustand() == SITZT ? "sitzen" : "fliegen", new String[]{"fliegen", "sitzen"}, new String[]{});
    }
}
