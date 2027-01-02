package dev.riftverse.klippen;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

/** Kleines, schwarzes, zottiges Rind der Klippenweiden. Gibt Milch und kommt für Weizen. */
public class Klippenrind extends LumoraWesen {
    public Klippenrind(EntityType<? extends Klippenrind> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new TemptGoal(this, 1.2, Ingredient.of(Items.WHEAT), false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && getNavigation().isDone() && random.nextInt(260) == 0) aktion("grasen");
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (!s.is(Items.BUCKET)) return super.mobInteract(p, hand);
        p.playSound(SoundEvents.COW_MILK, 1, 1);
        p.setItemInHand(hand, ItemUtils.createFilledResult(s, p, Items.MILK_BUCKET.getDefaultInstance()));
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COW_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.8f + random.nextFloat() * 0.12f;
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
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, "stehen", "gehen", null, b -> false, new String[]{"grasen"});
    }
}
