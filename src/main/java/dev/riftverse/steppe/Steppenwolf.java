package dev.riftverse.steppe;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Steppenwolf (M14-19): kommt nachts im Rudel und jagt zuerst die Herden. Spieler greift er nur an, wenn keine Herde in der
 * Nähe ist; vor Feuer in der Hand hat er Angst. Bei Tag zieht das Rudel ab.
 */
public class Steppenwolf extends LumoraWesen {
    private static final double HERDE = 42;

    public Steppenwolf(EntityType<? extends Steppenwolf> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.FOLLOW_RANGE, 44).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, p -> feuer((Player) p) && getLastHurtByMob() != p, 9, 1.0, 1.35, e -> true));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, p -> !nacht() && getTarget() == null, 20, 1.0, 1.3, e -> true));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.36f));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.35, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 20, true, false, this::beute));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 20, true, false, p -> nacht() && jagdbar(p) && !feuer((Player) p) && !herdeNah()));
    }

    private boolean beute(LivingEntity z) {
        return nacht() && jagdbar(z) && (z instanceof Bison || z instanceof Wildpferd w && !w.isTamed());
    }

    private boolean herdeNah() {
        return !level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(HERDE, 12, HERDE), m -> beute(m)).isEmpty();
    }

    private static boolean feuer(Player p) {
        return feuer(p.getMainHandItem()) || feuer(p.getOffhandItem());
    }

    private static boolean feuer(ItemStack s) {
        return s.is(Items.TORCH) || s.is(Items.SOUL_TORCH) || s.is(Items.LANTERN) || s.is(Items.SOUL_LANTERN) || s.is(Items.CAMPFIRE) || s.is(Items.LAVA_BUCKET);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity z = getTarget();
        if (z instanceof Herdentier h && !(z instanceof Wildpferd w && w.isTamed()) && h.rennzeit() < 20 && distanceToSqr(z) < 11 * 11) {
            // Die Herde wittert das Rudel
            Herde.losrennen(h, z.position().subtract(position()), 110);
        }
        if (nacht() && z == null && random.nextInt(900) == 0) heulen();
        // Am Morgen ist das Rudel fort
        if (!nacht() && tickCount % 40 == 0 && !hasCustomName() && level().getNearestPlayer(this, 30) == null) discard();
    }

    public void heulen() {
        getNavigation().stop();
        aktion("heulen");
        playSound(SoundEvents.WOLF_HOWL, 3.5f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override
    public boolean doHurtTarget(Entity z) {
        aktion("beissen");
        return super.doHurtTarget(z);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getTarget() != null ? SoundEvents.WOLF_GROWL : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, "stehen", "gehen", "rennen", w -> w.walkAnimation.speed() > 0.75f, new String[]{"beissen", "heulen"});
    }
}
