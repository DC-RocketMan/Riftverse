package dev.riftverse.minen.wesen;

import dev.riftverse.Riftverse;
import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.EnumSet;

/**
 * Rostkäfer (M13-26): friedlich, solange man ihn in Ruhe lässt. Er knabbert an rostigen Blöcken, ohne sie zu zerstören, und
 * frisst Metall, das am Boden liegt. Schlägt man einen, wehrt sich die ganze Gruppe.
 */
public class Rostkaefer extends LumoraWesen {
    /** Metall, das er vom Boden frisst. */
    public static final TagKey<Item> FUTTER = TagKey.create(Registries.ITEM, Riftverse.id("rostkaefer_futter"));
    /** Blöcke, an denen er knabbert. */
    public static final TagKey<Block> ROST = TagKey.create(Registries.BLOCK, Riftverse.id("rostkaefer_knabbert"));
    private int gefressen;

    public Rostkaefer(EntityType<? extends Rostkaefer> type, Level level) {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ARMOR, 10).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.35, true));
        goalSelector.addGoal(2, new FressGoal());
        goalSelector.addGoal(3, new KnabberGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public void setTarget(@Nullable LivingEntity z) {
        if (z != null && getTarget() == null && !level().isClientSide) {
            aktion("drohen");
            playSound(SoundEvents.SPIDER_AMBIENT, 1f, 0.6f);
        }
        super.setTarget(z);
    }

    @Override
    public boolean doHurtTarget(Entity ziel) {
        aktion("zwicken");
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 0.6f, 1.8f);
        return super.doHurtTarget(ziel);
    }

    public int gefressen() {
        return gefressen;
    }

    private final class FressGoal extends Goal {
        @Nullable
        private ItemEntity ding;
        private int kauen;

        FressGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || random.nextInt(6) != 0) return false;
            ding = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9, 3, 9), e -> e.isAlive() && e.getItem().is(FUTTER))
                    .stream().min(java.util.Comparator.comparingDouble(Rostkaefer.this::distanceToSqr)).orElse(null);
            return ding != null;
        }

        @Override
        public boolean canContinueToUse() {
            return ding != null && ding.isAlive() && getTarget() == null;
        }

        @Override
        public void start() {
            kauen = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ding == null) return;
            getLookControl().setLookAt(ding);
            // Der Weg darf ein Feld daneben enden, sonst stünde er für immer hungrig davor
            if (distanceToSqr(ding) > 4) {
                if (tickCount % 8 == 0) getNavigation().moveTo(ding, 1.1);
                return;
            }
            getNavigation().stop();
            if (kauen++ == 0) aktion("fressen");
            ItemStack s = ding.getItem();
            if (kauen % 6 == 0 && level() instanceof ServerLevel l) {
                playSound(SoundEvents.CHAIN_BREAK, 0.8f, 0.6f);
                l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, s.copyWithCount(1)), ding.getX(), ding.getY() + 0.2, ding.getZ(), 5, 0.1, 0.1, 0.1, 0.05);
            }
            if (kauen >= 24) {
                kauen = 0;
                gefressen++;
                heal(4);
                ItemStack rest = s.copy();
                rest.shrink(1);
                if (rest.isEmpty()) ding.discard();
                else ding.setItem(rest);
            }
        }
    }

    private final class KnabberGoal extends Goal {
        @Nullable
        private BlockPos block;
        private int zeit;

        KnabberGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || random.nextInt(160) != 0) return false;
            block = BlockPos.findClosestMatch(blockPosition(), 7, 2, p -> level().getBlockState(p).is(ROST) && level().getBlockState(p.above()).isAir()).orElse(null);
            return block != null;
        }

        @Override
        public boolean canContinueToUse() {
            return block != null && zeit > 0 && getTarget() == null;
        }

        @Override
        public void start() {
            zeit = 240;
            getNavigation().moveTo(block.getX() + 0.5, block.getY() + 1, block.getZ() + 0.5, 0.9);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            zeit--;
            Vec3 m = Vec3.atCenterOf(block);
            if (position().distanceToSqr(m) > 4) return;
            if (zeit > 80) zeit = 80;
            getNavigation().stop();
            getLookControl().setLookAt(m);
            if (zeit % 24 == 0) aktion("fressen");
            if (zeit % 8 == 0 && level() instanceof ServerLevel l) {
                BlockState s = level().getBlockState(block);
                l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), m.x, m.y + 0.5, m.z, 4, 0.2, 0.1, 0.2, 0.02);
                playSound(SoundEvents.COPPER_HIT, 0.5f, 0.6f);
            }
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ARMOR_EQUIP_IRON.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.4f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHAIN_STEP, 0.15f, 1.2f);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 3, t -> TierAnim.laeuft(t) ? "laufen" : "stehen", new String[]{"stehen", "laufen"}, new String[]{"fressen", "drohen", "zwicken"});
    }
}
