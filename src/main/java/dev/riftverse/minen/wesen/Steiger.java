package dev.riftverse.minen.wesen;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.minen.BebenPayload;
import dev.riftverse.minen.steiger.Heimsuchung;
import dev.riftverse.minen.steiger.SteigerStand;
import dev.riftverse.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashMap;
import java.util.Map;

/**
 * Der Steiger (Meilenstein 13c). Er geht durch Fels, fällt nicht und braucht keinen Weg. Wann und wo er auftaucht, bestimmt
 * {@link Heimsuchung}; hier steht, wie er sich bewegt, zuschlägt, zupackt und wann man ihn verletzen kann.
 * <ul>
 *     <li>Sind seine Augen ganz schwarz, geht alles durch ihn hindurch, und auf einen Hieb antwortet er zuerst (K-06, K-07).</li>
 *     <li>Glimmt ein heller Punkt in den Augen, ist er verwundbar: nach jedem eigenen Hieb und wenn eine Lampe ihn blendet (K-08).</li>
 *     <li>Auf Pfeile legt er den Kopf schief, gräbt sich weg und kommt hinter dem Schützen wieder (K-09).</li>
 * </ul>
 */
public class Steiger extends LumoraWesen {
    public static final int STEHT = 0, KAMPF = 1, PACKT = 2, GRAEBT = 3, TAUCHT = 4, WEG = 5, HAENDE = 6, GEBLENDET = 7;
    /** Er reicht weiter als jedes Schwert. */
    public static final double REICHWEITE = 4.5;
    public static final float HIEB = 8, GRIFF = 14, HOECHSTENS = 40;
    public static final int GRABZEIT = 16, GRIFFZEIT = 48, GRIFFSCHADEN = 22;
    private static final int SCHLAGZEIT = 22, TREFFER = 8, PAUSE = 26, BLENDE = 60, BLENDEPAUSE = 300;
    private static final double TEMPO = 0.21;

    private static final EntityDataAccessor<Boolean> NIEDRIG = SynchedEntityData.defineId(Steiger.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HELL = SynchedEntityData.defineId(Steiger.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GEHT = SynchedEntityData.defineId(Steiger.class, EntityDataSerializers.BOOLEAN);

    /** Wer ihn gerade beschäftigt. */
    @Nullable
    private LivingEntity opfer;
    private int zeit, schlag, pause, hell, konter, geblendetBis, schuesse, ruhe;
    /** Gehört zu einer Heimsuchung; ohne sie (Ei, Fotostudio) steht er nur da und wehrt sich. */
    private boolean gefuehrt;

    public Steiger(EntityType<? extends Steiger> type, Level level) {
        super(type, level);
        xpReward = 150;
        noPhysics = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, SteigerStand.LEBEN).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, HIEB).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(NIEDRIG, false);
        b.define(HELL, false);
        b.define(GEHT, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (NIEDRIG.equals(k)) refreshDimensions();
    }

    /** In Gängen, die nur zwei Blöcke hoch sind, geht er gebückt. */
    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return entityData.get(NIEDRIG) ? EntityDimensions.fixed(0.8f, 1.95f).withEyeHeight(1.6f) : super.getDefaultDimensions(pose);
    }

    public boolean niedrig() {
        return entityData.get(NIEDRIG);
    }

    /** Glimmen seine Augen? Nur dann lässt er sich verletzen (K-07). */
    public boolean verwundbar() {
        return entityData.get(HELL);
    }

    public void fuehren(@Nullable LivingEntity wen) {
        gefuehrt = true;
        opfer = wen;
    }

    @Nullable
    public LivingEntity opfer() {
        return opfer;
    }

    public int ruhe() {
        return ruhe;
    }

    // ------------------------------------------------------------------ Zustände

    /** Stellt ihn hin, das Gesicht zum Spieler. */
    public void hinstellen(Vec3 ort, Vec3 blick) {
        setPos(ort);
        hoeheMessen();
        ansehen(blick, 360);
        setZustand(STEHT);
        setInvisible(false);
    }

    public void kaempfen(@Nullable LivingEntity gegen) {
        if (gegen != null) opfer = gegen;
        ruhe = 0;
        if (zustand() == KAMPF || zustand() == PACKT || zustand() == GRAEBT || zustand() == WEG || zustand() == TAUCHT || zustand() == GEBLENDET) return;
        setZustand(KAMPF);
        pause = 10;
    }

    /** Er packt zu (K-05): Gesicht B, dann der Schaden. Danach fragt {@link Heimsuchung}, wohin er einen eingräbt. */
    public void packen(LivingEntity wen) {
        opfer = wen;
        setZustand(PACKT);
        zeit = 0;
        setzeHell(0);
        ansehen(wen.getEyePosition(), 360);
    }

    /** Er versinkt im Boden; danach ist er weg oder taucht woanders auf. */
    public void graben() {
        if (zustand() == GRAEBT || zustand() == WEG) return;
        setZustand(GRAEBT);
        zeit = schlag = 0;
        setzeHell(0);
        playSound(SoundEvents.GRAVEL_BREAK, 1.6f, 0.5f);
    }

    public void auftauchen(Vec3 ort, Vec3 blick) {
        setPos(ort);
        hoeheMessen();
        ansehen(blick, 360);
        setInvisible(false);
        setZustand(TAUCHT);
        zeit = 0;
        playSound(SoundEvents.DEEPSLATE_BREAK, 1.8f, 0.5f);
    }

    public void haende(Vec3 ort, Vec3 blick) {
        hinstellen(ort, blick);
        setZustand(HAENDE);
    }

    /** Eine frisch gesetzte Lampe blendet ihn (K-08). Danach ist er eine Weile gewarnt. */
    public boolean blenden() {
        if (tickCount < geblendetBis || zustand() == GRAEBT || zustand() == WEG || zustand() == PACKT || zustand() == HAENDE) return false;
        geblendetBis = tickCount + BLENDEPAUSE;
        setZustand(GEBLENDET);
        zeit = 0;
        schlag = 0;
        setzeHell(BLENDE);
        playSound(SoundEvents.ENDERMAN_HURT, 1.6f, 0.45f);
        return true;
    }

    private void setzeHell(int dauer) {
        hell = dauer;
        entityData.set(HELL, dauer > 0);
    }

    /** Sieht der Spieler ihn gerade an? */
    public boolean gesehenVon(Player p) {
        if (isInvisible() || p.level() != level() || p.isSpectator()) return false;
        Vec3 a = p.getEyePosition(), b = p.getViewVector(1);
        for (double h : new double[]{0.9, 0.55}) {
            Vec3 ziel = position().add(0, getBbHeight() * h, 0), d = ziel.subtract(a);
            double l = d.length();
            if (l > 48) return false;
            if (l > 0.3 && d.scale(1 / l).dot(b) < 0.62) continue;
            HitResult r = level().clip(new ClipContext(a, ziel, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            if (r.getType() == HitResult.Type.MISS || r.getLocation().distanceToSqr(ziel) < 0.6) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ Bewegung

    @Override
    public void travel(Vec3 v) {
        // Er läuft nicht, er kommt näher; das macht schritt()
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected void registerGoals() {
    }

    /** Ein Stück auf diese Stelle zu, auch durch Fels. */
    public void schritt(Vec3 ziel, double weit) {
        Vec3 d = new Vec3(ziel.x - getX(), 0, ziel.z - getZ());
        double l = d.length();
        if (l < 1e-3) return;
        d = d.scale(Math.min(weit, l) / l);
        double y = getY() + Mth.clamp(ziel.y - getY(), -0.35, 0.35);
        setPos(getX() + d.x, y, getZ() + d.z);
        BlockState s = level().getBlockState(blockPosition().above());
        if (s.isSolid() && level() instanceof ServerLevel sl) {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), getX(), getY() + 1.2, getZ(), 6, 0.4, 0.8, 0.4, 0.05);
            if (tickCount % 4 == 0) playSound(SoundEvents.DEEPSLATE_BREAK, 0.8f, 0.5f);
        }
    }

    public void ansehen(Vec3 wohin, float tempo) {
        double dx = wohin.x - getX(), dz = wohin.z - getZ();
        float soll = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), soll, tempo));
        yBodyRot = getYRot();
        setYHeadRot(getYRot());
        // Der lange Hals beugt sich zu einem herunter
        setXRot((float) Mth.clamp(Math.atan2(getEyeY() - wohin.y, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG, -30, 55));
    }

    private void hoeheMessen() {
        int frei = 0;
        BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
        for (int k = 0; k < 4; k++) {
            b.set(getX(), getY() + 0.1 + k, getZ());
            if (!level().getBlockState(b).getCollisionShape(level(), b).isEmpty()) break;
            frei++;
        }
        // Mitten im Fels behält er seine Haltung
        if (frei > 0) entityData.set(NIEDRIG, frei < 4);
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        zeit++;
        ruhe++;
        if (hell > 0 && --hell == 0) entityData.set(HELL, false);
        if (konter > 0) konter--;
        if (tickCount % 5 == 0) hoeheMessen();
        boolean geht = false;
        switch (zustand()) {
            case KAMPF -> geht = kampf(level);
            case GEBLENDET -> {
                if (zeit % 6 == 0) level.sendParticles(ParticleTypes.SMOKE, getX(), getEyeY(), getZ(), 6, 0.2, 0.2, 0.2, 0.02);
                if (zeit >= BLENDE) {
                    setZustand(KAMPF);
                    pause = 6;
                }
            }
            case PACKT -> griff(level);
            case GRAEBT -> {
                broeckeln(level, 10);
                if (zeit >= GRABZEIT) {
                    setInvisible(true);
                    setZustand(WEG);
                    zeit = 0;
                }
            }
            case TAUCHT -> {
                broeckeln(level, 10);
                if (zeit >= GRABZEIT) {
                    setZustand(gefuehrt && opfer != null ? KAMPF : STEHT);
                    pause = 0;
                }
            }
            case WEG -> {
                // Ohne Führung (Ei) kommt er hinter dem Schützen selbst wieder
                if (opfer == null || !opfer.isAlive()) {
                    discard();
                    return;
                }
                if (zeit >= Math.max(18, 74 - schuesse * 14)) {
                    Vec3 ort = Heimsuchung.hinter(level, opfer, 2.6);
                    auftauchen(ort != null ? ort : opfer.position(), opfer.getEyePosition());
                }
            }
            default -> {
                if (opfer != null && zustand() == STEHT) ansehen(opfer.getEyePosition(), 360);
            }
        }
        if (entityData.get(GEHT) != geht) entityData.set(GEHT, geht);
    }

    /** Auf Armlänge heran, ausholen, zuschlagen. Nach dem Hieb glimmen seine Augen, das ist der Moment für den Gegenschlag. */
    private boolean kampf(ServerLevel level) {
        if (opfer == null || !opfer.isAlive() || opfer.level() != level || opfer instanceof Player p && (p.isCreative() || p.isSpectator())) {
            if (!gefuehrt) setZustand(STEHT);
            return false;
        }
        double weit = opfer.position().subtract(position()).horizontalDistance();
        if (schlag > 0) {
            if (--schlag > TREFFER) ansehen(opfer.getEyePosition(), 14);
            if (schlag == TREFFER) treffen(level);
            if (schlag == 0) {
                pause = PAUSE;
                setzeHell(PAUSE + 8);
            }
            return false;
        }
        ansehen(opfer.getEyePosition(), 20);
        if (pause > 0) {
            pause--;
            return false;
        }
        if (weit < REICHWEITE - 0.7 && Math.abs(opfer.getY() - getY()) < 3.5) {
            schlag = SCHLAGZEIT;
            aktion("schlagen");
            playSound(SoundEvents.BREEZE_INHALE, 1.5f, 0.5f);
            return false;
        }
        schritt(opfer.position(), weit > 12 ? TEMPO * 1.7 : TEMPO);
        if (tickCount % 13 == 0) playSound(SoundEvents.GRAVEL_STEP, 1.1f, 0.5f);
        return true;
    }

    private void treffen(ServerLevel level) {
        Vec3 vor = Vec3.directionFromRotation(0, getYRot());
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4f, 0.5f);
        for (LivingEntity z : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REICHWEITE, 1.5, REICHWEITE), this::beute)) {
            Vec3 d = z.position().subtract(position());
            double l = d.horizontalDistance();
            if (l > REICHWEITE || l > 0.8 && (d.x * vor.x + d.z * vor.z) / l < 0.35) continue;
            schaden(z, HIEB);
        }
    }

    private boolean beute(LivingEntity z) {
        return z != this && !(z instanceof Steiger) && !(z instanceof Graeber) && jagdbar(z) && (z == opfer || z instanceof Player);
    }

    private void schaden(LivingEntity z, float menge) {
        if (!z.hurt(damageSources().mobAttack(this), menge)) return;
        Vec3 d = z.position().subtract(position());
        z.knockback(0.9, -d.x, -d.z);
        if (z instanceof ServerPlayer p) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new BebenPayload(1.6f, 12));
        ruhe = 0;
    }

    private void griff(ServerLevel level) {
        if (opfer == null || !opfer.isAlive() || opfer.level() != level) {
            graben();
            return;
        }
        // Er hält einen fest und zieht das Gesicht zu sich
        Vec3 vor = Vec3.directionFromRotation(0, getYRot());
        Vec3 halt = position().add(vor.scale(niedrig() ? 1.5 : 1.35));
        opfer.setDeltaMovement(Vec3.ZERO);
        opfer.fallDistance = 0;
        if (opfer instanceof ServerPlayer p) {
            if (zeit == 1) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, GRIFFZEIT, 9, false, false));
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new BebenPayload(1.4f, GRIFFZEIT));
            }
            if (zeit % 2 == 0) p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, position().add(vor.scale(0.5)).add(0, niedrig() ? 1.35 : 2.55, 0));
            if (zeit % 5 == 0 && p.position().distanceToSqr(halt) > 0.5 && level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(halt.x, p.getY(), halt.z))) {
                p.teleportTo(halt.x, p.getY(), halt.z);
            }
        }
        if (zeit == 11) playSound(ModSounds.STEIGER_SCHREI.get(), 2.2f, 1f);
        if (zeit == GRIFFSCHADEN) opfer.hurt(damageSources().mobAttack(this), GRIFF);
        if (zeit >= GRIFFZEIT) {
            LivingEntity z = opfer;
            Heimsuchung.eingraben(level, this, z);
            graben();
        }
    }

    private void broeckeln(ServerLevel level, int n) {
        BlockState b = level.getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ()));
        if (!b.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), getX(), getY() + 0.2, getZ(), n, 0.4, 0.2, 0.4, 0.1);
    }

    // ------------------------------------------------------------------ Schaden (K-06, K-07, K-09, K-10)

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        // Nur was von jemandem kommt, zählt: kein Ersticken im Fels, keine Lava, kein Sturz
        return super.isInvulnerableTo(s) || !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !(s.getEntity() instanceof LivingEntity);
    }

    @Override
    public boolean hurt(DamageSource s, float menge) {
        if (!(level() instanceof ServerLevel level) || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(s, menge);
        if (isInvulnerableTo(s) || !(s.getEntity() instanceof LivingEntity wer)) return false;
        int z = zustand();
        if (z == GRAEBT || z == TAUCHT || z == WEG || z == PACKT || z == HAENDE) return false;
        boolean nah = s.isDirect();
        kaempfen(wer);
        if (gefuehrt) Heimsuchung.angegriffen(level, this, wer);
        boolean ja = false;
        if (verwundbar()) {
            ja = super.hurt(s, Math.min(HOECHSTENS, menge * (nah ? 1 : 0.6f)));
        } else {
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + getBbHeight() * 0.6, getZ(), 8, 0.25, 0.5, 0.25, 0.01);
            playSound(SoundEvents.SOUL_ESCAPE.value(), 1.6f, 0.5f);
            if (nah && konter == 0 && schlag == 0) {
                // Er fängt den Hieb ab und trifft zuerst
                konter = 16;
                ansehen(wer.getEyePosition(), 360);
                aktion("schlagen");
                if (beute(wer)) schaden(wer, HIEB);
            }
        }
        if (!nah && zustand() == KAMPF && !isDeadOrDying()) {
            schuesse = Math.min(4, schuesse + 1);
            aktion("schief");
            graben();
        }
        return ja;
    }

    @Override
    public void die(DamageSource s) {
        boolean schonTot = dead;
        super.die(s);
        if (schonTot || !dead || !(level() instanceof ServerLevel l)) return;
        // Er fällt nicht um, er zerfällt
        l.sendParticles(ParticleTypes.ASH, getX(), getY() + 1.6, getZ(), 300, 0.35, 1.1, 0.35, 0.02);
        l.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.6, getZ(), 50, 0.3, 1.0, 0.3, 0.02);
        l.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.6, getZ(), 60, 0.3, 1.0, 0.3, 0.02);
        if (gefuehrt) Heimsuchung.besiegt(l, this);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 3 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------ Kleinkram

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return super.isPickable() && !isInvisible() && zustand() != HAENDE;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) {
        return SoundEvents.ENDERMAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENDERMAN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.45f;
    }

    /** Steckt er halb im Fels, zählt das Licht vor ihm, sonst wären seine Hände schwarz. */
    @Override
    public Vec3 getLightProbePosition(float partial) {
        Vec3 vor = Vec3.directionFromRotation(0, getYRot());
        return getPosition(partial).add(vor.scale(zustand() == HAENDE ? 1.9 : 0.6)).add(0, zustand() == HAENDE ? 1.9 : 1.1, 0);
    }

    /** Ohne Licht schwebt nur das Gesicht im Gang; im Kampf ist er ein wenig besser zu sehen. */
    @Override
    public float leuchtkraft(float partial) {
        return isInvisible() ? 0 : 1;
    }

    private static String bewegung(Steiger s) {
        boolean tief = s.niedrig();
        return switch (s.zustand()) {
            case PACKT -> tief ? "packen_tief" : "packen";
            case GRAEBT, WEG -> "graben";
            case TAUCHT -> "tauchen";
            case HAENDE -> "haende";
            default -> s.entityData.get(GEHT) ? tief ? "kriechen" : "gehen" : tief ? "gebueckt" : "stehen";
        };
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        Map<String, RawAnimation> a = new HashMap<>();
        for (String n : new String[]{"stehen", "gebueckt", "gehen", "kriechen", "haende", "augen_an", "augen_aus"}) a.put(n, RawAnimation.begin().thenLoop(n));
        for (String n : new String[]{"packen", "packen_tief", "graben", "tauchen"}) a.put(n, RawAnimation.begin().thenPlayAndHold(n));
        c.add(new AnimationController<>(this, "bewegung", 3, s -> s.setAndContinue(a.get(bewegung(s.getAnimatable())))));
        c.add(new AnimationController<>(this, "blick", 0, s -> s.setAndContinue(a.get(s.getAnimatable().verwundbar() ? "augen_an" : "augen_aus"))));
        AnimationController<Steiger> aktion = new AnimationController<>(this, "aktion", 2, s -> PlayState.STOP);
        for (String n : new String[]{"schlagen", "schief"}) aktion.triggerableAnim(n, RawAnimation.begin().thenPlay(n));
        // Für das Fotostudio
        a.forEach(aktion::triggerableAnim);
        c.add(aktion);
    }
}
