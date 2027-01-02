package dev.riftverse.klippen;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Hirtenhund: hält die Schafe zusammen. Läuft eines zu weit weg, umkreist er es, duckt sich und treibt es zurück. Mit einem
 * Knochen schließt er sich einem Spieler an und treibt dann dessen Schafe hinterher.
 */
public class Hirtenhund extends LumoraWesen {
    public static final int FREI = 0, LAUERT = 1;
    private static final int WEIT = 13;

    @Nullable
    private UUID herr;
    @Nullable
    private BlockPos heim;

    public Hirtenhund(EntityType<? extends Hirtenhund> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32);
    }

    public void heimSetzen(BlockPos p) {
        heim = p.immutable();
        restrictTo(heim, 34);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new Folgen());
        goalSelector.addGoal(3, new Treiben());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Nullable
    private Player herr() {
        return herr == null ? null : level().getPlayerByUUID(herr);
    }

    /** Um diesen Punkt sollen die Schafe stehen. */
    private Vec3 mitte() {
        Player p = herr();
        return p != null ? p.position() : heim != null ? Vec3.atCenterOf(heim) : position();
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        ItemStack s = p.getItemInHand(hand);
        if (s.is(Items.BONE) && !p.getUUID().equals(herr)) {
            if (!level().isClientSide) {
                s.consume(1, p);
                herr = p.getUUID();
                clearRestriction();
                setPersistenceRequired();
                level().broadcastEntityEvent(this, (byte) 18);
                p.displayClientMessage(Component.translatable("meldung.riftverse.klippen.hund"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(p, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 18) for (int i = 0; i < 7; i++) level().addParticle(net.minecraft.core.particles.ParticleTypes.HEART, getRandomX(1), getRandomY() + 0.5, getRandomZ(1), 0, 0.02, 0);
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return herr == null && heim == null && super.removeWhenFarAway(d);
    }

    /** Dem neuen Herrn nach, wenn er weggeht. */
    private final class Folgen extends Goal {
        Folgen() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player p = herr();
            return p != null && !p.isSpectator() && distanceToSqr(p) > 12 * 12;
        }

        @Override
        public boolean canContinueToUse() {
            Player p = herr();
            return p != null && distanceToSqr(p) > 16;
        }

        @Override
        public void tick() {
            Player p = herr();
            if (p == null) return;
            getLookControl().setLookAt(p, 10, 40);
            if (distanceToSqr(p) > 40 * 40 && p.onGround()) moveTo(p.getX(), p.getY(), p.getZ());
            else if (tickCount % 10 == 0) getNavigation().moveTo(p, 1.35);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Hinter das verirrte Schaf laufen und es mit dem Blick zurücktreiben. */
    private final class Treiben extends Goal {
        @Nullable
        private Sheep schaf;
        private int zeit;

        Treiben() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(20) != 0) return false;
            Vec3 m = mitte();
            List<Sheep> alle = level().getEntitiesOfClass(Sheep.class, getBoundingBox().inflate(30, 10, 30), s -> s.distanceToSqr(m) > WEIT * WEIT && s.distanceToSqr(m) < 42 * 42);
            schaf = null;
            double best = 1e9;
            for (Sheep s : alle) if (distanceToSqr(s) < best) {
                best = distanceToSqr(s);
                schaf = s;
            }
            return schaf != null;
        }

        @Override
        public boolean canContinueToUse() {
            return schaf != null && schaf.isAlive() && zeit < 400 && schaf.distanceToSqr(mitte()) > 8 * 8;
        }

        @Override
        public void start() {
            zeit = 0;
        }

        @Override
        public void tick() {
            zeit++;
            if (schaf == null) return;
            getLookControl().setLookAt(schaf, 30, 30);
            Vec3 m = mitte(), weg = schaf.position().subtract(m);
            double l = Math.max(0.1, weg.horizontalDistance());
            Vec3 hinter = schaf.position().add(weg.x / l * 3.5, 0, weg.z / l * 3.5);
            boolean da = distanceToSqr(hinter) < 9;
            setZustand(da ? LAUERT : FREI);
            if (zeit % 8 == 0) {
                if (!da) getNavigation().moveTo(hinter.x, hinter.y, hinter.z, 1.55);
                else {
                    getNavigation().moveTo(hinter.x, hinter.y, hinter.z, 0.8);
                    schaf.getNavigation().moveTo(m.x, m.y, m.z, 1.25);
                    if (random.nextInt(7) == 0) {
                        aktion("bellen");
                        playSound(SoundEvents.WOLF_AMBIENT, 0.7f, 1.35f);
                    }
                }
            }
        }

        @Override
        public void stop() {
            setZustand(FREI);
            schaf = null;
            getNavigation().stop();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return random.nextInt(3) == 0 ? SoundEvents.WOLF_PANT : null;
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
        TierAnim.eintragen(this, c, 4, a -> TierAnim.laeuft(a) ? a.walkAnimation.speed() > 0.85f ? "rennen" : "gehen" : a.zustand() == LAUERT ? "lauern" : "stehen",
                new String[]{"stehen", "gehen", "rennen", "lauern"}, new String[]{"bellen"});
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (herr != null) tag.putUUID("Herr", herr);
        if (heim != null) tag.put("Heim", NbtUtils.writeBlockPos(heim));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        herr = tag.hasUUID("Herr") ? tag.getUUID("Herr") : null;
        NbtUtils.readBlockPos(tag, "Heim").ifPresent(p -> {
            heim = p;
            if (herr == null) restrictTo(p, 34);
        });
    }
}
