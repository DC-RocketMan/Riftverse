package dev.riftverse.lumora.tier;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Schleierqualle (M12b-08): schwebt langsam durch Sporental und Gischtgärten. Sie greift nie an. Wer sie berührt, wird
 * genesselt: etwas Schaden, und für zwei Sekunden hebt man ab.
 */
public class Schleierqualle extends LumoraFlieger {
    @Nullable
    private Vec3 ziel;
    private int zielZeit, nesselPause;

    public Schleierqualle(EntityType<? extends Schleierqualle> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.1).add(Attributes.ATTACK_DAMAGE, 3);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (ziel == null || --zielZeit <= 0 || distanceToSqr(ziel) < 1.5) {
            zielZeit = 160 + random.nextInt(160);
            double x = getX() + random.nextInt(17) - 8, z = getZ() + random.nextInt(17) - 8;
            int boden = LumoraSpawn.bodenUnter(level(), (int) Math.floor(x), (int) Math.floor(z), (int) Math.ceil(getY()) + 6);
            ziel = new Vec3(x, boden + 1.5 + random.nextDouble() * 5, z);
        }
        // schubweise: im Takt der Animation (3,2 Sekunden)
        double schub = Math.max(0, Math.sin(tickCount * Math.PI * 2 / 64));
        steuern(ziel, 0.02 + 0.06 * schub, 0.05);
        setXRot(0);
        if (nesselPause > 0) nesselPause--;
        else if (tickCount % 3 == 0) nesseln();
    }

    private void nesseln() {
        for (LivingEntity l : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.15), e -> !(e instanceof Schleierqualle) && jagdbar(e))) {
            if (l.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                l.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 40, 1), this);
                aktion("nesseln");
                playSound(SoundEvents.PUFFER_FISH_STING, 1f, 1.3f);
                nesselPause = 30;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean r = super.hurt(source, amount);
        if (r && !level().isClientSide) {
            ziel = position().add((random.nextDouble() - 0.5) * 8, 7, (random.nextDouble() - 0.5) * 8);
            zielZeit = 120;
        }
        return r;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.AMETHYST_BLOCK_RESONATE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_SQUISH_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    public boolean isInWall() {
        return false;   // streift beim Treiben Blätter
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 5, t -> "schweben", new String[]{"schweben"}, new String[]{"nesseln"});
    }
}
