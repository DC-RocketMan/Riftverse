package dev.riftverse.lumora.tier;

import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModLumora;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;

/**
 * Lumbok (Meilenstein 12b, M12b-05): großer Grasfresser der Blütenlichtungen und des Kronenwalds mit einem Mantel
 * aus lebenden Blättern, den er zum Drohen aufstellt. Friedlich und in Herden unterwegs. Schlägt man einen, senkt die ganze Herde die
 * Hörner und stürmt los ({@link SturmGoal}). Zucht mit Laternengras.
 */
public class Lumbok extends Animal implements GeoEntity {
    private static final EntityDataAccessor<Boolean> STUERMT = SynchedEntityData.defineId(Lumbok.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Lumbok(EntityType<? extends Lumbok> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.19)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STUERMT, false);
    }

    boolean stuermt() {
        return entityData.get(STUERMT);
    }

    void setStuermt(boolean an) {
        entityData.set(STUERMT, an);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SturmGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.9) {
            @Override
            public boolean canUse() {
                return isBaby() && super.canUse();   // nur Kälber fliehen, die Großen stürmen
            }
        });
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, Ingredient.of(ModLumora.LATERNENGRAS.get()), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new GrasenGoal());
        goalSelector.addGoal(7, new HerdeGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModLumora.LATERNENGRAS.get().asItem());
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return ModEntities.LUMBOK.get().create(level);
    }

    @Override
    public boolean removeWhenFarAway(double distanzQuadrat) {
        return distanzQuadrat > LumoraWesen.FERN * LumoraWesen.FERN;
    }

    /** Wer gefüttert wurde, gehört jemandem und verschwindet nicht mehr. */
    @Override
    public net.minecraft.world.InteractionResult mobInteract(Player player, net.minecraft.world.InteractionHand hand) {
        boolean futter = isFood(player.getItemInHand(hand));
        net.minecraft.world.InteractionResult r = super.mobInteract(player, hand);
        if (futter && r.consumesAction()) setPersistenceRequired();
        return r;
    }

    @Override
    public void finalizeSpawnChildFromBreeding(ServerLevel level, Animal partner, @Nullable AgeableMob kind) {
        super.finalizeSpawnChildFromBreeding(level, partner, kind);
        if (kind != null) kind.setPersistenceRequired();
    }

    // ------------------------------------------------------------------ Verhalten

    /** Bleibt ab und zu stehen, senkt den Kopf und frisst. */
    private final class GrasenGoal extends Goal {
        private int zeit;

        GrasenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && onGround() && random.nextInt(reducedTickDelay(260)) == 0
                    && level().getBlockState(blockPosition().below()).is(BlockTags.DIRT);
        }

        @Override
        public boolean canContinueToUse() {
            return zeit > 0 && getTarget() == null && hurtTime == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            zeit = 60;
            getNavigation().stop();
            triggerAnim(TierAnim.AKTION, "fressen");
        }

        @Override
        public void tick() {
            zeit--;
            if (zeit % 12 == 0 && zeit > 8 && zeit < 50) playSound(SoundEvents.GRASS_BREAK, 0.4f, 0.7f + random.nextFloat() * 0.2f);
        }
    }

    /** Hält die Herde zusammen: Wer zu weit weg ist, läuft zur Mitte der anderen. */
    private final class HerdeGoal extends Goal {
        @Nullable
        private Vec3 mitte;

        HerdeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(60)) != 0) return false;
            List<Lumbok> herde = level().getEntitiesOfClass(Lumbok.class, getBoundingBox().inflate(28, 10, 28), l -> l != Lumbok.this);
            if (herde.isEmpty()) return false;
            Vec3 s = Vec3.ZERO;
            for (Lumbok l : herde) s = s.add(l.position());
            mitte = s.scale(1.0 / herde.size());
            return distanceToSqr(mitte) > 9 * 9;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && mitte != null && distanceToSqr(mitte) > 5 * 5;
        }

        @Override
        public void start() {
            getNavigation().moveTo(mitte.x, mitte.y, mitte.z, 1.15);
        }
    }

    // ------------------------------------------------------------------ Geräusche

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CAMEL_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAMEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.2f, 0.7f);
    }

    // ------------------------------------------------------------------ Animation

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, "stehen", "gehen", "rennen", Lumbok::stuermt, new String[]{"fressen", "drohen", "stoss"});
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
