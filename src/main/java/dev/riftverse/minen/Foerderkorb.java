package dev.riftverse.minen;

import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Förderkorb im Schacht (M13-16): Rechtsklick steigt ein, vorwärts fährt hoch, rückwärts hinunter, er hält an jeder
 * Sohle. Ohne Strom steht er still. Bis zu vier Leute passen hinein.
 */
public class Foerderkorb extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Float> FAHRT = SynchedEntityData.defineId(Foerderkorb.class, EntityDataSerializers.FLOAT);
    private static final double TEMPO = 0.42;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Haltestelle, zu der er fährt; {@link Integer#MIN_VALUE}: steht. */
    private int ziel = Integer.MIN_VALUE;
    private int schacht = -1;

    public Foerderkorb(EntityType<?> typ, Level level) {
        super(typ, level);
        noPhysics = true;
        blocksBuilding = true;
    }

    public void einrichten(int schacht) {
        this.schacht = schacht;
    }

    /** Böden der Sohlen, an denen der Korb hält (Standhöhe). */
    private List<Integer> halte() {
        MinenGelaende g = MinenStrom.istMine(level()) ? MinenStrom.gelaende() : null;
        return g == null || schacht < 0 || schacht >= g.schaechte().size() ? List.of() : g.schaechte().get(schacht).halte();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(FAHRT, 0f);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag t) {
        schacht = t.contains("Schacht") ? t.getInt("Schacht") : -1;
        ziel = t.contains("Ziel") ? t.getInt("Ziel") : Integer.MIN_VALUE;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag t) {
        t.putInt("Schacht", schacht);
        if (ziel != Integer.MIN_VALUE) t.putInt("Ziel", ziel);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        boolean strom = MinenStrom.an(level(), BlockPos.containing(position()));
        double v = 0;
        if (strom && ziel != Integer.MIN_VALUE) {
            double weg = ziel + 1 - getY();
            v = Math.signum(weg) * Math.min(TEMPO, Math.max(0.05, Math.abs(weg) * 0.12));
            if (Math.abs(weg) < 0.06) {
                setPos(getX(), ziel + 1, getZ());
                ziel = Integer.MIN_VALUE;
                v = 0;
                level().playSound(null, blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.9f, 1.5f);
            } else {
                setPos(getX(), getY() + v, getZ());
                if (tickCount % 7 == 0) level().playSound(null, blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.7f, 0.6f);
            }
        } else if (!getPassengers().isEmpty() && getFirstPassenger() instanceof ServerPlayer p && Math.abs(p.zza) > 0.1f) {
            if (!strom) {
                if (tickCount % 20 == 0) p.displayClientMessage(Component.translatable("meldung.riftverse.minen.kein_strom").withStyle(ChatFormatting.GRAY), true);
            } else {
                fahren(p.zza > 0);
            }
        }
        entityData.set(FAHRT, (float) v);
    }

    /** Fährt zur nächsten Haltestelle nach oben oder unten. */
    public boolean fahren(boolean hoch) {
        int best = Integer.MIN_VALUE;
        for (int h : halte()) {
            double weg = h + 1 - getY();
            if (hoch ? weg < 0.5 : weg > -0.5) continue;
            if (best == Integer.MIN_VALUE || Math.abs(weg) < Math.abs(best + 1 - getY())) best = h;
        }
        if (best == Integer.MIN_VALUE) return false;
        ziel = best;
        level().playSound(null, blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.8f, 0.6f);
        return true;
    }

    public boolean steht() {
        return ziel == Integer.MIN_VALUE;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive() || !canAddPassenger(player)) return InteractionResult.PASS;
        if (!level().isClientSide && player.startRiding(this)) {
            boolean strom = MinenStrom.an(level(), BlockPos.containing(position()));
            player.displayClientMessage(Component.translatable("meldung.riftverse.minen." + (strom ? "korb" : "kein_strom")).withStyle(strom ? ChatFormatting.YELLOW : ChatFormatting.GRAY), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return getPassengers().size() < 4;
    }

    @Override
    protected void positionRider(Entity e, MoveFunction f) {
        int i = getPassengers().indexOf(e), n = getPassengers().size();
        double x = n < 2 ? 0 : (i % 2 == 0 ? -0.6 : 0.6), z = n < 3 ? 0 : (i < 2 ? -0.6 : 0.6);
        f.accept(e, getX() + x, getY() + 0.12, getZ() + z);
    }

    /** An einer Haltestelle steigt man auf die Sohle aus, unterwegs hält man sich an der Leiter fest. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity e) {
        MinenGelaende g = MinenStrom.istMine(level()) ? MinenStrom.gelaende() : null;
        double y = getY() + 0.1;
        for (int[] d : new int[][]{{3, 0}, {-3, 0}, {0, 3}, {0, -3}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {
            BlockPos p = BlockPos.containing(getX() + d[0], y - 0.6, getZ() + d[1]);
            if (steht() && !level().getBlockState(p).getCollisionShape(level(), p).isEmpty() && level().getBlockState(p.above()).getCollisionShape(level(), p.above()).isEmpty()
                    && level().getBlockState(p.above(2)).getCollisionShape(level(), p.above(2)).isEmpty()) {
                return new Vec3(p.getX() + 0.5, p.getY() + 1.02, p.getZ() + 0.5);
            }
        }
        for (int[] d : new int[][]{{2, 2}, {-2, 2}, {2, -2}, {-2, -2}}) {
            BlockPos p = BlockPos.containing(getX() + d[0], y, getZ() + d[1]);
            if (level().getBlockState(p).is(net.minecraft.world.level.block.Blocks.LADDER)) return new Vec3(p.getX() + 0.5, y, p.getZ() + 0.5);
        }
        return new Vec3(getX(), y, getZ());
    }

    public float fahrt() {
        return entityData.get(FAHRT);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
