package dev.riftverse.minen.wesen;

import dev.riftverse.lumora.tier.LumoraWesen;
import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.minen.GraeberStand;
import dev.riftverse.minen.GraeberTakt;
import dev.riftverse.minen.Laerm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.function.Consumer;

/**
 * Der Gräber (M13-19 bis M13-24): blind. Er läuft auf Geräusche zu und schlägt dorthin, wo er sie zuletzt gehört hat, nicht
 * dorthin, wo man steht. Wer sich nicht rührt, wird nur gefunden, wenn seine Tasthaare ihn berühren. Er verlässt den Schlund
 * nie und gräbt sich wieder ein, wenn es still bleibt.
 */
public class Graeber extends LumoraWesen {
    public static final int LAUSCHT = 0, JAGT = 1, HORCHT = 2, SCHLAEGT = 3, SCHREIT = 4, BRICHT_AUS = 5, GRAEBT_SICH_EIN = 6;
    private static final int AUSBRUCH = 32, HORCHZEIT = 34, SCHLAGZEIT = 18, TREFFER = 8, SCHREI = 44, EINGRABEN = 30, GEDULD = 460;
    /** Alle, die gerade in einer Welt unterwegs sind. */
    private static final Set<Graeber> DA = new CopyOnWriteArraySet<>();

    @Nullable
    private Vec3 ziel, weiterNach;
    private int zeit, stille, fest;
    private double letzterWert;
    /** Kommt aus {@link GraeberTakt}: gehört in den Schlund, sein Leben steht im Spielstand. */
    private boolean ausDemSchlund;
    private final Set<UUID> gegner = new HashSet<>();

    public Graeber(EntityType<? extends Graeber> type, Level level) {
        super(type, level);
        xpReward = 80;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, GraeberStand.LEBEN).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 16).add(Attributes.ATTACK_KNOCKBACK, 1.4).add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.SAFE_FALL_DISTANCE, 40);
    }

    // ------------------------------------------------------------------ Wer ist da?

    public static boolean keiner() {
        return DA.isEmpty();
    }

    public static void alle(ServerLevel level, Consumer<Graeber> tun) {
        for (Graeber g : DA) if (g.level() == level && !g.isRemoved()) tun.accept(g);
    }

    /** Der Gräber, der gerade im Schlund draußen ist. */
    @Nullable
    public static Graeber imSchlund(ServerLevel level) {
        for (Graeber g : DA) if (g.level() == level && g.ausDemSchlund && !g.isRemoved()) return g;
        return null;
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) DA.add(this);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        DA.remove(this);
    }

    /** Bricht aus dem Fels und geht auf dieses Geräusch los. */
    public void kommt(Vec3 geraeusch, float leben, boolean schlund) {
        ziel = geraeusch;
        letzterWert = 40;
        setHealth(schlund ? leben : getMaxHealth());
        ausDemSchlund = schlund;
        setZustand(BRICHT_AUS);
        zeit = AUSBRUCH;
    }

    // ------------------------------------------------------------------ Hören (M13-20, M13-22)

    public void hoeren(Vec3 wo, Laerm.Art art, double faktor, @Nullable Entity wer) {
        if (level().isClientSide || !isAlive() || zustand() == GRAEBT_SICH_EIN) return;
        if (ausDemSchlund && !GraeberTakt.imSchlund(level(), wo)) return;
        boolean feind = wer != null && level() instanceof ServerLevel l && ausDemSchlund && GraeberStand.von(l).feind(wer.getUUID());
        if (position().distanceTo(wo) > art.weit * faktor * (feind ? 1.5 : 1)) return;
        // Ein leises Geräusch lenkt ihn nicht von einem lauten ab, außer das laute ist schon eine Weile her
        double wert = art.wert * faktor;
        if (ziel != null && wert < letzterWert * 0.4 && stille < 30) return;
        ziel = wo;
        letzterWert = wert;
        stille = 0;
        if (zustand() == LAUSCHT) {
            if (wert >= 10) jagen();
            else horchen();
        }
    }

    private void horchen() {
        setZustand(HORCHT);
        zeit = HORCHZEIT;
        getNavigation().stop();
        aktion("horchen");
        playSound(SoundEvents.WARDEN_LISTENING, 1.6f, 0.6f);
    }

    private void jagen() {
        setZustand(JAGT);
        fest = 0;
    }

    private void schlagen() {
        setZustand(SCHLAEGT);
        zeit = SCHLAGZEIT;
        getNavigation().stop();
        aktion("schlagen");
        playSound(SoundEvents.WARDEN_TENDRIL_CLICKS, 1.4f, 0.6f);
    }

    private void schreien() {
        setZustand(SCHREIT);
        zeit = SCHREI;
        aktion("schreien");
        playSound(SoundEvents.WARDEN_ROAR, 3f, 0.62f);
    }

    /** @param weiter dorthin gräbt er sich durch, oder null, wenn er aufgibt */
    public void eingraben(@Nullable Vec3 weiter) {
        if (zustand() == GRAEBT_SICH_EIN) return;
        weiterNach = weiter;
        setZustand(GRAEBT_SICH_EIN);
        zeit = EINGRABEN;
        getNavigation().stop();
        playSound(SoundEvents.WARDEN_DIG, 2.4f, 0.7f);
    }

    // ------------------------------------------------------------------ Verhalten

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        zeit--;
        stille++;
        if (ausDemSchlund && tickCount % 10 == 0) GraeberStand.von(level).leben(getHealth());
        if (ausDemSchlund && zustand() != GRAEBT_SICH_EIN && zustand() != BRICHT_AUS) {
            // Er kommt nie nach oben. Und ist niemand mehr unten, gräbt er sich ein
            boolean leer = tickCount % 20 == 0 && tickCount > 200 && level.players().stream().noneMatch(p -> !p.isSpectator() && GraeberTakt.imSchlund(level, p.position()));
            if (!GraeberTakt.imSchlund(level, position()) || leer) eingraben(null);
        }
        switch (zustand()) {
            case BRICHT_AUS -> {
                broeckeln(level, 6);
                if (zeit <= 0) schreien();
            }
            case SCHREIT -> {
                if (ziel != null) drehen(ziel, 8);
                if (zeit == SCHREI - 10) for (ServerPlayer p : level.players()) {
                    if (p.distanceToSqr(this) < 28 * 28) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 140, 0, false, false));
                }
                if (zeit <= 0) nachstes();
            }
            case HORCHT -> {
                if (ziel != null) drehen(ziel, 5);
                if (zeit <= 0) nachstes();
            }
            case JAGT -> jagt();
            case SCHLAEGT -> {
                if (ziel != null && zeit > TREFFER) drehen(ziel, 14);
                if (zeit == TREFFER) treffen(level);
                if (zeit <= 0) {
                    ziel = stille < SCHLAGZEIT - 4 ? ziel : null;
                    if (ziel != null) jagen();
                    else horchen();
                }
            }
            case GRAEBT_SICH_EIN -> {
                broeckeln(level, 8);
                if (zeit <= 0) {
                    if (ausDemSchlund) GraeberTakt.eingegraben(level, this, weiterNach);
                    discard();
                }
            }
            default -> lauscht(level);
        }
        if (zustand() == LAUSCHT || zustand() == JAGT || zustand() == HORCHT) tasten(level);
    }

    private void nachstes() {
        if (ziel != null) jagen();
        else setZustand(LAUSCHT);
    }

    private void jagt() {
        if (ziel == null) {
            horchen();
            return;
        }
        double dx = ziel.x - getX(), dz = ziel.z - getZ(), d = Math.sqrt(dx * dx + dz * dz);
        if (d < 3.4 && Math.abs(ziel.y - getY()) < 4) {
            schlagen();
            return;
        }
        if (tickCount % 5 == 0 || getNavigation().isDone()) getNavigation().moveTo(ziel.x, ziel.y, ziel.z, letzterWert >= 10 ? 1.25 : 1.0);
        // Kommt er nicht hin, gräbt er sich durch und bricht dort aus
        fest = getNavigation().isDone() || getDeltaMovement().horizontalDistanceSqr() < 0.0009 ? fest + 1 : Math.max(0, fest - 2);
        if (fest > 50) {
            Vec3 z = ziel;
            ziel = null;
            if (ausDemSchlund) eingraben(z);
            else horchen();
        }
    }

    private void lauscht(ServerLevel level) {
        if (stille > GEDULD && ausDemSchlund) {
            eingraben(null);
            return;
        }
        if (!getNavigation().isDone() || random.nextInt(50) != 0) return;
        // Er tastet sich umher; ein Nachfolger sucht dabei nach dem, der seinen Vorgänger getötet hat
        Vec3 um = position();
        if (ausDemSchlund) for (ServerPlayer p : level.players()) {
            if (GraeberStand.von(level).feind(p.getUUID()) && p.distanceToSqr(this) < 60 * 60 && random.nextBoolean()) um = p.position();
        }
        if (random.nextInt(4) == 0) aktion("horchen");
        else getNavigation().moveTo(um.x + random.nextInt(17) - 8, um.y, um.z + random.nextInt(17) - 8, 0.6);
    }

    /** Seine Tasthaare: Was er berührt, findet er auch ohne Geräusch. Wer schleicht, muss ihm fast auf die Füße treten. */
    private void tasten(ServerLevel level) {
        for (LivingEntity z : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.2, 0.5, 1.2), this::beute)) {
            if (z.isSteppingCarefully() && !getBoundingBox().inflate(0.15).intersects(z.getBoundingBox())) continue;
            ziel = z.position();
            letzterWert = 20;
            stille = 0;
            schlagen();
            return;
        }
    }

    private boolean beute(LivingEntity z) {
        return z != this && !(z instanceof Graeber) && !(z instanceof Klopfer) && jagdbar(z);
    }

    /** Schlägt dorthin, wo das Geräusch war (M13-22): Wer schon weg ist, wird nicht getroffen. */
    private void treffen(ServerLevel level) {
        Vec3 vor = Vec3.directionFromRotation(0, yBodyRot), mitte = position().add(vor.scale(2.7)).add(0, 1, 0);
        for (LivingEntity z : level.getEntitiesOfClass(LivingEntity.class, GraeberTakt.umkreis(mitte, 2.4), this::beute)) {
            if (z.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                z.knockback(1.3, -vor.x, -vor.z);
                if (z instanceof Player p) p.disableShield();
            }
        }
        BlockState b = level.getBlockState(BlockPos.containing(mitte).below(2));
        if (!b.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), mitte.x, getY() + 0.2, mitte.z, 40, 1, 0.1, 1, 0.15);
        playSound(SoundEvents.WARDEN_ATTACK_IMPACT, 2f, 0.7f);
    }

    private void drehen(Vec3 wohin, float tempo) {
        float soll = (float) (Mth.atan2(wohin.z - getZ(), wohin.x - getX()) * Mth.RAD_TO_DEG) - 90;
        setYRot(Mth.approachDegrees(getYRot(), soll, tempo));
        yBodyRot = getYRot();
        setYHeadRot(getYRot());
    }

    private void broeckeln(ServerLevel level, int n) {
        BlockState b = getBlockStateOn();
        if (!b.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, b), getX(), getY() + 0.2, getZ(), n, 1.2, 0.2, 1.2, 0.1);
    }

    @Override
    protected int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanzQuadrat) {
        return false;
    }

    // ------------------------------------------------------------------ Schaden und Tod (M13-23, M13-24)

    @Override
    public boolean isInvulnerableTo(DamageSource s) {
        return super.isInvulnerableTo(s) || s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.CRAMMING) || s.is(DamageTypes.FALL)
                || (zustand() == BRICHT_AUS || zustand() == GRAEBT_SICH_EIN) && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean hurt(DamageSource s, float menge) {
        boolean ja = super.hurt(s, menge);
        if (ja && !level().isClientSide && s.getEntity() instanceof LivingEntity a) {
            if (a instanceof Player) gegner.add(a.getUUID());
            // Wer zuschlägt, verrät sich. Bei einem Pfeil spürt er nur die ungefähre Richtung
            Vec3 d = a.position().subtract(position());
            ziel = s.isDirect() ? a.position() : position().add(d.scale(Math.min(1, 9 / Math.max(1, d.length()))));
            letzterWert = 16;
            stille = 0;
            if (zustand() == LAUSCHT || zustand() == HORCHT) jagen();
        }
        return ja;
    }

    @Override
    public void die(DamageSource s) {
        boolean schonTot = dead;
        super.die(s);
        if (!schonTot && dead && ausDemSchlund && level() instanceof ServerLevel l) GraeberTakt.besiegt(l, this, gegner);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return zustand() == JAGT ? SoundEvents.WARDEN_AGITATED : SoundEvents.WARDEN_SNIFF;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f + random.nextFloat() * 0.1f;
    }

    @Override
    protected float getSoundVolume() {
        return 2.2f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WARDEN_STEP, 1.8f, 0.6f);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        TierAnim.eintragen(this, controllers, 5, t -> t.zustand() == BRICHT_AUS ? "ausbrechen"
                        : t.zustand() == GRAEBT_SICH_EIN ? "eingraben" : TierAnim.laeuft(t) ? "laufen" : "stehen",
                new String[]{"stehen", "laufen", "ausbrechen", "eingraben"}, new String[]{"horchen", "schlagen", "schreien"});
    }

    @Nullable
    public Vec3 ziel() {
        return ziel;
    }

    public List<UUID> gegner() {
        return List.copyOf(gegner);
    }

    public int stille() {
        return stille;
    }
}
