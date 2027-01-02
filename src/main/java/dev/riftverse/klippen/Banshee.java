package dev.riftverse.klippen;

import dev.riftverse.lumora.tier.LumoraFlieger;
import dev.riftverse.lumora.tier.TierAnim;
import dev.riftverse.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Banshee: erscheint nachts an den Abteiruinen und heult. Wer ihr zu nahe kommt, den verfolgt sie, bis er weit genug weg ist,
 * über einen Bach flieht oder der Morgen kommt. Sie geht durch Mauern, mag aber kein helles Licht.
 */
public class Banshee extends LumoraFlieger {
    public static final int WACHT = 0, JAGT = 1;
    /** Ab hier bemerkt sie jemanden; so weit von der Abtei folgt sie. */
    public static final int NAH = 13, WEIT = 64;

    @Nullable
    private BlockPos heim;
    @Nullable
    private Player opfer;
    private int zeit, heulZeit = 60;
    private double winkel;

    public Banshee(EntityType<? extends Banshee> type, Level level) {
        super(type, level);
        noPhysics = true;
        xpReward = 12;
        winkel = random.nextDouble() * 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 64);
    }

    public void heimSetzen(BlockPos p) {
        heim = p.immutable();
    }

    private double boden(double x, double z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        zeit++;
        if (heim == null) heim = blockPosition();
        if (!nacht()) {
            vergehen();
            return;
        }
        if (--heulZeit <= 0) heulen();
        Vec3 h = Vec3.atCenterOf(heim);
        if (zustand() == JAGT) {
            if (!jagdbar(opfer) || opfer.position().subtract(h).horizontalDistance() > WEIT || opfer.isInWater()) {
                aufgeben();
                return;
            }
            // In hellem Licht wird sie langsam
            boolean hell = level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, blockPosition()) > 11;
            steuern(opfer.position().add(0, 0.2, 0), hell ? 0.10 : 0.255, 0.10);
            if (zeit % 20 == 0 && distanceToSqr(opfer) < 3.4) {
                opfer.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
                opfer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 0), this);
                playSound(SoundEvents.PHANTOM_BITE, 0.8f, 0.6f);
            }
            return;
        }
        winkel += 0.012;
        double r = 7 + 3 * Math.sin(winkel * 2.3), x = h.x + Math.cos(winkel) * r, z = h.z + Math.sin(winkel) * r;
        steuern(new Vec3(x, boden(x, z) + 0.9 + 0.5 * Math.sin(zeit * 0.05), z), 0.09, 0.06);
        if (zeit % 10 == 0) {
            Player p = level().getNearestPlayer(getX(), getY(), getZ(), NAH, e -> e instanceof Player q && jagdbar(q) && (!q.isCrouching() || distanceToSqr(q) < 25));
            if (p != null) {
                opfer = p;
                setZustand(JAGT);
                heulen();
                p.displayClientMessage(Component.translatable("meldung.riftverse.klippen.banshee"), true);
            }
        }
    }

    private void aufgeben() {
        if (opfer instanceof net.minecraft.server.level.ServerPlayer p && p.isAlive() && !p.isCreative()) dev.riftverse.steppe.Erfolg.geben(p, "heulen_in_der_nacht", "entkommen");
        setZustand(WACHT);
        opfer = null;
    }

    private void heulen() {
        heulZeit = 360 + random.nextInt(500);
        aktion("heulen");
        playSound(ModSounds.KLIPPEN_BANSHEE.get(), 3, 0.92f + random.nextFloat() * 0.16f);
    }

    /** Am Morgen löst sie sich in Nebel auf. */
    private void vergehen() {
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 26, 0.4, 0.9, 0.4, 0.02);
        discard();
    }

    @Override
    public boolean hurt(DamageSource quelle, float menge) {
        boolean ok = super.hurt(quelle, menge);
        if (ok && !level().isClientSide && quelle.getEntity() instanceof Player p && jagdbar(p)) {
            opfer = p;
            setZustand(JAGT);
        }
        return ok;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource d) {
        return d.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || super.isInvulnerableTo(d);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource d) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        TierAnim.eintragen(this, c, 6, a -> a.zustand() == JAGT ? "jagen" : "schweben", new String[]{"schweben", "jagen"}, new String[]{"heulen"});
    }
}
