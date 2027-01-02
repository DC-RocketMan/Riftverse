package dev.riftverse.steppe;

import dev.riftverse.Riftverse;
import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.steppe.SteppenHandel.Beruf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.EnumSet;

/**
 * Bewohner der Jurten (M14-21): lebt in einem Lager, handelt nach seinem Beruf mit Smaragden, sitzt abends am Feuer und geht
 * nachts heim. Wer einen von ihnen schlägt, mit dem handelt das ganze Lager einen Tag lang nicht.
 */
public class Steppenbewohner extends LumoraWesen implements Merchant {
    private static final EntityDataAccessor<Byte> BERUF = SynchedEntityData.defineId(Steppenbewohner.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> AUSSEHEN = SynchedEntityData.defineId(Steppenbewohner.class, EntityDataSerializers.BYTE);
    private static final String[] VORN = {"Tem", "Bat", "Sar", "Oyu", "Nar", "Khu", "Al", "Dol", "Erd", "Tug", "Bor", "Sol"};
    private static final String[] HINTEN = {"ür", "ai", "an", "gan", "tuya", "mon", "bek", "ra", "goo", "lun", "dai", "kha"};

    @Nullable
    private BlockPos zuhause, feuer;
    @Nullable
    private MerchantOffers angebote;
    @Nullable
    private Player kunde;
    private long auffuellTag = -1, boeseBis;
    private int xp;

    public Steppenbewohner(EntityType<? extends Steppenbewohner> type, Level level) {
        super(type, level);
        if (getNavigation() instanceof GroundPathNavigation nav) nav.setCanOpenDoors(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BERUF, (byte) 0);
        b.define(AUSSEHEN, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Steppenwolf.class, 10, 1.1, 1.3));
        goalSelector.addGoal(2, new Handeln());
        goalSelector.addGoal(3, new OpenDoorGoal(this, true));
        goalSelector.addGoal(4, new Abend());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.65) {
            @Override
            public boolean canUse() {
                return !level().isNight() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Steppenbewohner.class, 5));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ------------------------------------------------------------------ Einrichten

    public void einrichten(Beruf beruf, BlockPos zuhause, BlockPos feuer, RandomSource r) {
        entityData.set(BERUF, (byte) beruf.ordinal());
        entityData.set(AUSSEHEN, (byte) (beruf == Beruf.SCHAMANIN ? 2 | 4 : r.nextInt(8)));
        this.zuhause = zuhause.immutable();
        this.feuer = feuer.immutable();
        setCustomName(Component.literal(namen(r)));
        restrictTo(feuer, 24);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance d, MobSpawnType typ, @Nullable SpawnGroupData daten) {
        if (zuhause == null) einrichten(Beruf.von(random.nextInt(4)), blockPosition(), blockPosition(), random);
        return super.finalizeSpawn(level, d, typ, daten);
    }

    /** Zufälliger Name; die Bewohner anderer Welten haben ihre eigenen. */
    protected String namen(RandomSource r) {
        return VORN[r.nextInt(VORN.length)] + HINTEN[r.nextInt(HINTEN.length)];
    }

    /** Übersetzungsschlüssel des Berufs. */
    protected String berufSchluessel() {
        return "beruf.riftverse.steppe." + beruf().id();
    }

    protected MerchantOffers neueAngebote() {
        return SteppenHandel.angebote(beruf(), random);
    }

    public Beruf beruf() {
        return Beruf.von(entityData.get(BERUF));
    }

    /** Bit 0: Bart, Bit 1: Zöpfe, Bit 2: Spitzhut statt Fellmütze. */
    public int aussehen() {
        return entityData.get(AUSSEHEN);
    }

    // ------------------------------------------------------------------ Leben

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (kunde != null && (!kunde.isAlive() || !(kunde.containerMenu instanceof MerchantMenu) || distanceToSqr(kunde) > 100)) setTradingPlayer(null);
        if (tickCount % 100 == 0) {
            long tag = level().getDayTime() / 24000L;
            if (tag != auffuellTag) {
                auffuellTag = tag;
                if (angebote != null) angebote.forEach(MerchantOffer::resetUses);
            }
            if (getHealth() < getMaxHealth()) heal(1);
            if (!hasRestriction() && feuer != null) restrictTo(feuer, 24);
        }
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        boolean ok = super.hurt(quelle, menge);
        if (ok && !level().isClientSide && quelle.getEntity() instanceof Player) {
            long bis = level().getGameTime() + 24000L;
            for (Steppenbewohner b : level().getEntitiesOfClass(Steppenbewohner.class, getBoundingBox().inflate(40, 10, 40))) b.boeseBis = bis;
        }
        return ok;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player spieler, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isAlive()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (level().getGameTime() < boeseBis) {
            playSound(SoundEvents.VILLAGER_NO, 1, 0.9f);
            spieler.displayClientMessage(Component.translatable("steppe.riftverse.boese", getName()), true);
            return InteractionResult.CONSUME;
        }
        if (kunde != null && kunde != spieler) {
            spieler.displayClientMessage(Component.translatable("dorf.riftverse.beschaeftigt", getName()), true);
            return InteractionResult.CONSUME;
        }
        aktion("winken");
        setTradingPlayer(spieler);
        openTradingScreen(spieler, getDisplayName().copy().append(" · ").append(Component.translatable(berufSchluessel())), 1);
        return InteractionResult.CONSUME;
    }

    // ------------------------------------------------------------------ Händler

    @Override
    public void setTradingPlayer(@Nullable Player p) {
        kunde = p;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return kunde;
    }

    @Override
    public MerchantOffers getOffers() {
        if (angebote == null) angebote = neueAngebote();
        return angebote;
    }

    @Override
    public void overrideOffers(MerchantOffers o) {
        angebote = o;
    }

    @Override
    public void notifyTrade(MerchantOffer o) {
        o.increaseUses();
        xp += o.getXp();
        aktion("reden");
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.8, getZ(), 6, 0.3, 0.3, 0.3, 0);
    }

    @Override
    public void notifyTradeUpdated(ItemStack s) {
        if (!level().isClientSide && ambientSoundTime > -getAmbientSoundInterval() + 20) {
            ambientSoundTime = -getAmbientSoundInterval();
            playSound(s.isEmpty() ? SoundEvents.VILLAGER_NO : SoundEvents.VILLAGER_YES, 0.8f, 0.85f);
        }
    }

    @Override
    public int getVillagerXp() {
        return xp;
    }

    @Override
    public void overrideXp(int x) {
        xp = x;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return kunde != null ? SoundEvents.VILLAGER_TRADE : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, "stehen", "gehen", null, b -> false, new String[]{"winken", "reden"});
    }

    // ------------------------------------------------------------------ Speichern

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Beruf", entityData.get(BERUF));
        tag.putByte("Aussehen", entityData.get(AUSSEHEN));
        tag.putLong("BoeseBis", boeseBis);
        tag.putLong("AuffuellTag", auffuellTag);
        tag.putInt("Xp", xp);
        if (zuhause != null) tag.put("Zuhause", NbtUtils.writeBlockPos(zuhause));
        if (feuer != null) tag.put("Feuer", NbtUtils.writeBlockPos(feuer));
        if (angebote != null) {
            MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), angebote).result().ifPresent(t -> tag.put("Angebote", t));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(BERUF, tag.getByte("Beruf"));
        entityData.set(AUSSEHEN, tag.getByte("Aussehen"));
        boeseBis = tag.getLong("BoeseBis");
        auffuellTag = tag.getLong("AuffuellTag");
        xp = tag.getInt("Xp");
        NbtUtils.readBlockPos(tag, "Zuhause").ifPresent(p -> zuhause = p);
        NbtUtils.readBlockPos(tag, "Feuer").ifPresent(p -> {
            feuer = p;
            restrictTo(p, 24);
        });
        if (tag.contains("Angebote")) {
            MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("Angebote"))
                    .resultOrPartial(e -> Riftverse.LOGGER.warn("Angebote der Steppe: {}", e)).ifPresent(o -> angebote = o);
        }
    }

    // ------------------------------------------------------------------ Ziele

    private final class Handeln extends Goal {
        Handeln() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return kunde != null;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (kunde != null) getLookControl().setLookAt(kunde, 30, 30);
        }
    }

    /** Am Abend ans Feuer, in der Nacht in die Jurte. */
    private final class Abend extends Goal {
        Abend() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Nullable
        private Vec3 ziel() {
            long t = Math.floorMod(level().getDayTime(), 24000L);
            if (t > 11_000 && t < 14_000 && feuer != null) {
                double w = getId() * 2.4;
                return Vec3.atBottomCenterOf(feuer).add(Math.cos(w) * 3.2, 1, Math.sin(w) * 3.2);
            }
            return t >= 14_000 && zuhause != null ? Vec3.atBottomCenterOf(zuhause) : null;
        }

        @Override
        public boolean canUse() {
            Vec3 z = ziel();
            return z != null && distanceToSqr(z) > 5 && random.nextInt(10) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void start() {
            Vec3 z = ziel();
            if (z != null) getNavigation().moveTo(z.x, z.y, z.z, 0.75);
        }
    }
}
