package dev.riftverse.wueste;

import dev.riftverse.minen.BebenPayload;
import dev.riftverse.registry.ModDamageTypes;
import dev.riftverse.steppe.Erfolg;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Sandwurm (M14-27): gut 50 Blöcke lang, unter dem Sand unterwegs. Man sieht von ihm nur die Welle, die er vor sich
 * herschiebt. Ist er unter dem Geräusch, wird es still, der Sand beginnt zu brodeln, und dann schießt er mit offenem Maul
 * senkrecht heraus, verschluckt, was dort steht, und taucht in hohem Bogen wieder ein. Wer verschluckt wurde, hat ein paar
 * Sekunden, um ihm von innen so weh zu tun, dass er ihn ausspuckt.
 * <p>
 * Die Entität ist der Kopf. Der Körper folgt ihm auf seiner Spur; die merkt sich jeder Client selbst ({@link #punkt}).
 */
public class Sandwurm extends PathfinderMob {
    public static final int WELLE = 0, TAUCHT = 1, BRICHT = 2, GEHT = 3;
    public static final float LEBEN = 300;
    /** Länge und halbe Dicke in Blöcken. */
    public static final double LANG = 54, DICK = 2.9;
    /** So tief liegt seine Mitte unter dem Sand, wenn er eine Welle schiebt. */
    public static final double TIEFE = 3.6;
    public static final int TAUCHZEIT = 44, SPRUNGZEIT = 74;
    /** Der Sprung: so tief beginnt er, so weit kommt er hinaus, so weit voraus taucht er wieder ein. */
    private static final double UNTEN = 17, HUB = 35, WEIT = 21;
    private static final int VERDAUEN = 130;
    private static final float AUSSPUCKEN = 22, FLUCHT = 60;

    private static final EntityDataAccessor<Byte> ZUSTAND = SynchedEntityData.defineId(Sandwurm.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> SEIT = SynchedEntityData.defineId(Sandwurm.class, EntityDataSerializers.INT);

    @Nullable
    private Wurmjagd.Stand jagd;
    private Vec3 start = Vec3.ZERO, vor = new Vec3(1, 0, 0);
    private int zeit, kreisen, verdaut;
    private double tempo = 0.25;
    private float wunden, vonInnen;
    private boolean draussen, zurueck;
    /** Wird gerade beendet: dann darf niemand mehr einsteigen. */
    private boolean spuckt;

    public Sandwurm(EntityType<? extends Sandwurm> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 120;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, LEBEN).add(Attributes.MOVEMENT_SPEED, 0.5).add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 100);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ZUSTAND, (byte) WELLE);
        b.define(SEIT, 0);
    }

    public int zustand() {
        return entityData.get(ZUSTAND);
    }

    private void wechseln(int z) {
        entityData.set(ZUSTAND, (byte) z);
        entityData.set(SEIT, tickCount);
        zeit = 0;
    }

    /** Ticks im jetzigen Zustand; gilt ungefähr auch auf dem Client. */
    public int seit() {
        return zeit;
    }

    void jagen(Wurmjagd.Stand s) {
        jagd = s;
    }

    // ------------------------------------------------------------------ Takt

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        zeit++;
        if (level().isClientSide) {
            spurMerken();
            clientStaub();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (jagd == null || level.getDifficulty() == Difficulty.PEACEFUL && zustand() != GEHT) {
            if (jagd == null) jagd = Wurmjagd.bei(position());
            if (level.getDifficulty() == Difficulty.PEACEFUL) gehen();
        }
        switch (zustand()) {
            case WELLE -> welle(level);
            case TAUCHT -> tauchen(level);
            case BRICHT -> springen(level);
            default -> {
                vorwaerts(level, null, 0.5);
                setPos(getX(), getY() - 0.12, getZ());
                if (zeit > 90 && !isVehicle()) discard();
            }
        }
        verdauen(level);
    }

    /** Er schiebt sich auf das letzte Geräusch zu. */
    private void welle(ServerLevel level) {
        Vec3 ziel = jagd.ziel;
        if (isVehicle() || ziel == null) {
            vorwaerts(level, null, 0.6);
            halten(level, TIEFE + (isVehicle() ? 5 : 0));
            if (!isVehicle() && zeit > 60) gehen();
            return;
        }
        double d = position().subtract(ziel).horizontalDistance();
        boolean sand = Sand.tief(level, ziel.x, ziel.z);
        if (kreisen > 0) {
            // Das Geräusch ist weg oder liegt auf Fels: Er zieht Kreise darum und lauscht
            kreisen--;
            double w = Math.atan2(getZ() - ziel.z, getX() - ziel.x) + 0.45;
            vorwaerts(level, new Vec3(ziel.x + Math.cos(w) * 15, 0, ziel.z + Math.sin(w) * 15), 0.42);
            halten(level, TIEFE);
            if (sand && jagd.stille < 12) {
                kreisen = 0;
                zeit = 0;
            }
            else if (kreisen == 0) gehen();
            return;
        }
        if (sand && d >= 40 && zeit > 420) {
            // zwischen Felsen festgefahren: Er taucht ab und kommt von anderswo wieder
            jagd.leben = getHealth();
            jagd.wurm = null;
            discard();
            return;
        }
        if (sand && (d < 4.5 || zeit > 420)) {
            start = new Vec3(ziel.x, Sand.oben(level, ziel.x, ziel.z), ziel.z);
            wechseln(TAUCHT);
            level.playSound(null, start.x, start.y, start.z, SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 3f, 0.5f);
            return;
        }
        if (!sand && d < 16 || jagd.stille > 170 && d < 18) {
            kreisen = 240;
            return;
        }
        vorwaerts(level, ziel, jagd.unruhe > 80 ? 0.72 : 0.56);
        halten(level, TIEFE);
        if (tickCount % 12 == 0) beben(level, 46, 0.7f, 16);
    }

    /** Weiter in Blickrichtung, weich auf das Ziel zu, um Felsen herum. */
    private void vorwaerts(ServerLevel level, @Nullable Vec3 ziel, double soll) {
        tempo += (soll - tempo) * 0.06;
        double w = Math.atan2(vor.z, vor.x);
        if (tickCount < 2) w = Math.toRadians(getYRot() + 90);
        double hin = ziel == null ? w : Math.atan2(ziel.z - getZ(), ziel.x - getX());
        // Nah am Ziel dreht er enger, sonst wäre sein Wendekreis größer als sein Maul und er kreiste ewig darum
        double nah = ziel == null ? 0 : Mth.clamp((26 - position().subtract(ziel).horizontalDistance()) / 14, 0, 1), eng = 4.2 + 9 * nah;
        double dreh = Mth.clamp(Mth.wrapDegrees(Math.toDegrees(hin - w)), -eng, eng);
        w += Math.toRadians(dreh);
        for (int i = 0; i < 12; i++) {
            double q = w + ((i + 1) / 2) * 0.28 * (i % 2 == 0 ? 1 : -1);
            if (!Sand.tief(level, getX() + Math.cos(q) * 7, getZ() + Math.sin(q) * 7)) continue;
            w = q;
            break;
        }
        vor = new Vec3(Math.cos(w), 0, Math.sin(w));
        setPos(getX() + vor.x * tempo, getY(), getZ() + vor.z * tempo);
        setYRot((float) Math.toDegrees(w) - 90);
        yBodyRot = yHeadRot = getYRot();
    }

    /** Auf dem Client beginnt mit jedem Wechsel auch die Zeit neu; danach richtet sich das Maul. */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (ZUSTAND.equals(key)) zeit = 0;
        super.onSyncedDataUpdated(key);
    }

    private void halten(ServerLevel level, double tief) {
        // über ein paar Blöcke gemittelt, damit er nicht jede kleine Düne nachzeichnet
        double y = (Sand.oben(level, getX(), getZ()) + Sand.oben(level, getX() + vor.x * 5, getZ() + vor.z * 5) + Sand.oben(level, getX() - vor.x * 5, getZ() - vor.z * 5)) / 3.0 - tief;
        // in einer Senke nie so flach, dass er herausschaut
        y = Math.min(getY() + Mth.clamp(y - getY(), -0.45, 0.45), Sand.oben(level, getX(), getZ()) - DICK - 0.4);
        setPos(getX(), y, getZ());
    }

    /** Still wird es, der Sand brodelt: die letzte Gelegenheit, zur Seite zu laufen. */
    private void tauchen(ServerLevel level) {
        if (jagd.ziel != null && zeit < TAUCHZEIT / 2) {
            // ein Stück weit folgt er neuen Schritten noch
            Vec3 d = jagd.ziel.subtract(start).multiply(1, 0, 1);
            double l = d.length();
            if (l > 0.1 && l < 14 && Sand.tief(level, jagd.ziel.x, jagd.ziel.z)) start = start.add(d.scale(Math.min(0.2, l) / l));
        }
        double k = Math.min(1, zeit / 22.0), y = start.y - TIEFE - (UNTEN - TIEFE) * k * k;
        setPos(getX() + (start.x - getX()) * 0.16, y, getZ() + (start.z - getZ()) * 0.16);
        BlockState sand = level.getBlockState(BlockPos.containing(start.x, start.y - 1, start.z));
        if (!sand.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sand), start.x, start.y + 0.1, start.z, 6 + zeit / 2, 2.2, 0.05, 2.2, 0.06);
        if (zeit % 8 == 0) beben(level, 40, 0.4f + zeit * 0.03f, 12);
        if (zeit >= TAUCHZEIT) {
            start = new Vec3(getX(), Sand.oben(level, getX(), getZ()), getZ());
            Vec3 r = Vec3.directionFromRotation(0, getYRot());
            // nicht in einen Felsen hinein springen
            for (int i = 0; i < 12; i++) {
                Vec3 q = r.yRot((float) (((i + 1) / 2) * 0.5 * (i % 2 == 0 ? 1 : -1)));
                if (!Sand.tief(level, start.x + q.x * WEIT, start.z + q.z * WEIT)) continue;
                r = q;
                break;
            }
            vor = r;
            draussen = zurueck = false;
            wechseln(BRICHT);
        }
    }

    /** Der Sprung als Bogen: senkrecht heraus, oben langsam, kopfüber wieder hinein. */
    private void springen(ServerLevel level) {
        double t = Math.min(1, zeit / (double) SPRUNGZEIT), f = t * t * (3 - 2 * t);
        Vec3 p = new Vec3(start.x + vor.x * WEIT * f, start.y - UNTEN + HUB * Math.sin(t * Math.PI), start.z + vor.z * WEIT * f);
        setPos(p);
        setYRot((float) Math.toDegrees(Math.atan2(vor.z, vor.x)) - 90);
        yBodyRot = yHeadRot = getYRot();
        if (!draussen && p.y > start.y - 2) {
            draussen = true;
            Sand.krater(level, start.x, start.z, 5.6, 3.2);
            level.playSound(null, p.x, start.y, p.z, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 5f, 0.5f);
            level.playSound(null, p.x, start.y, p.z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 5f, 0.45f);
            level.playSound(null, p.x, start.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3f, 0.5f);
            beben(level, 64, 2.4f, 40);
        }
        if (draussen && t < 0.62) fressen(level);
        if (draussen && !zurueck && t > 0.6 && p.y < Sand.oben(level, p.x, p.z) + 1) {
            zurueck = true;
            Sand.krater(level, p.x, p.z, 4.6, 2.2);
            level.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 2.4f, 0.45f);
            beben(level, 54, 1.6f, 30);
        }
        if (t >= 1) {
            if (!isVehicle()) {
                // Hört er noch etwas, kommt er wieder
                jagd.unruhe = Math.max(0, jagd.unruhe - 35);
                if (jagd.stille > 60 || jagd.unruhe < Wurmjagd.GROLLEN) jagd.ziel = null;
            }
            wechseln(WELLE);
            tempo = 0.5;
        }
    }

    /** Alles im Maul wird verschluckt. */
    private void fressen(ServerLevel level) {
        AABB maul = AABB.ofSize(position(), DICK * 2.1, DICK * 2.4, DICK * 2.1);
        for (Entity e : level.getEntities(this, maul, e -> e.isAlive() && !(e instanceof Sandwurm) && e.getVehicle() != this)) {
            if (e instanceof Player p) {
                if (!p.isCreative() && !p.isSpectator() && !spuckt) verschlucken(p);
            } else if (e instanceof LivingEntity l) l.hurt(damageSources().mobAttack(this), 60);
            else if (e instanceof ItemEntity) e.discard();
        }
    }

    // ------------------------------------------------------------------ Verschluckt

    public void verschlucken(Player p) {
        p.stopRiding();
        if (!p.startRiding(this, true)) return;
        verdaut = 0;
        vonInnen = 0;
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EAT, SoundSource.HOSTILE, 4f, 0.45f);
        if (p instanceof ServerPlayer s) s.displayClientMessage(net.minecraft.network.chat.Component.translatable("meldung.riftverse.wurm.verschluckt")
                .withStyle(net.minecraft.ChatFormatting.DARK_RED), true);
    }

    private void verdauen(ServerLevel level) {
        if (!isVehicle()) return;
        verdaut++;
        if (vonInnen >= AUSSPUCKEN) {
            ausspucken(level, true);
            return;
        }
        if (verdaut % 20 == 0) {
            for (Entity e : List.copyOf(getPassengers())) {
                float schaden = verdaut >= VERDAUEN ? 1000 : 2;
                e.hurt(ModDamageTypes.source(level, ModDamageTypes.VERSCHLUCKT), schaden);
                level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1f, 0.5f);
            }
        }
    }

    /** Spuckt alle aus, nach oben auf den Sand. @param gewehrt sie haben sich freigekämpft */
    public void ausspucken(ServerLevel level, boolean gewehrt) {
        spuckt = true;
        double y = Math.max(getY(), Sand.oben(level, getX(), getZ()) + 0.5);
        for (Entity e : List.copyOf(getPassengers())) {
            e.stopRiding();
            e.teleportTo(getX(), y, getZ());
            e.setDeltaMovement(level.random.nextGaussian() * 0.15, 0.75, level.random.nextGaussian() * 0.15);
            e.hurtMarked = true;
            e.fallDistance = 0;
            if (gewehrt && e instanceof ServerPlayer p) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 60, 0, false, false));
                Erfolg.geben(p, "unverdaulich", "ausgespuckt");
            }
        }
        if (gewehrt) {
            Sand.krater(level, getX(), getZ(), 3.4, 1.6);
            level.playSound(null, getX(), y, getZ(), SoundEvents.RAVAGER_HURT, SoundSource.HOSTILE, 4f, 0.45f);
            gehen();
        }
        spuckt = false;
    }

    /** Wo jemand liegen bleibt, den er gefressen hat: oben auf dem Sand, damit seine Sachen nicht verloren sind. */
    public Vec3 oben() {
        return new Vec3(getX(), Sand.oben(level(), getX(), getZ()) + 0.2, getZ());
    }

    private void gehen() {
        if (zustand() == GEHT) return;
        wechseln(GEHT);
        if (jagd != null) jagd.ziel = null;
    }

    private void beben(ServerLevel level, double weit, float stark, int dauer) {
        for (ServerPlayer p : level.players()) {
            double d = p.distanceTo(this);
            if (d < weit) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new BebenPayload((float) (stark * (1 - 0.7 * d / weit)), dauer));
        }
    }

    // ------------------------------------------------------------------ Schaden

    @Override
    public boolean hurt(DamageSource q, float menge) {
        if (q.is(DamageTypes.IN_WALL) || q.is(DamageTypes.FALL) || q.is(DamageTypes.DROWN)) return false;
        boolean innen = q.getEntity() != null && q.getEntity().getVehicle() == this;
        boolean ok = super.hurt(q, innen ? menge * 1.5f : menge);
        if (ok && !level().isClientSide) {
            if (jagd != null) jagd.leben = Math.max(1, getHealth());
            if (innen) vonInnen += menge;
            else wunden += menge;
            // Genug: Er zieht sich zurück
            if (wunden > FLUCHT && zustand() == WELLE) gehen();
        }
        return ok;
    }

    @Override
    public void die(DamageSource q) {
        if (level() instanceof ServerLevel l) {
            ausspucken(l, false);
            if (jagd != null) {
                jagd.leben = LEBEN;
                jagd.pause = 3 * 24000;
            }
            // Seine Beute liegt oben, nicht unter dem Sand
            setPos(getX(), Math.max(getY(), Sand.oben(l, getX(), getZ())), getZ());
            if (q.getEntity() instanceof ServerPlayer p) Erfolg.geben(p, "unverdaulich", "ausgespuckt");
        }
        super.die(q);
    }

    // ------------------------------------------------------------------ Entität

    @Override
    protected void positionRider(Entity e, MoveFunction f) {
        f.accept(e, getX(), getY() - 0.6, getZ());
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity e) {
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return d > 200 * 200;
    }

    @Override
    protected int decreaseAirSupply(int luft) {
        return luft;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 180 * 180;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(LANG);
    }

    // ------------------------------------------------------------------ Spur (Client)

    private final List<Vec3> spur = new ArrayList<>();
    /** Wie weit das Maul offen steht, 0 bis 1. */
    private float maul, maulAlt, brodeln, brodelnAlt;

    private void spurMerken() {
        int z = zustand();
        if (spur.isEmpty()) {
            // Beim ersten Mal liegt er gerade hinter sich
            Vec3 r = Vec3.directionFromRotation(0, getYRot());
            for (int i = 60; i > 0; i--) {
                Vec3 p = position().subtract(r.scale(i));
                spur.addFirst(new Vec3(p.x, Math.min(p.y, Sand.oben(level(), p.x, p.z) - TIEFE), p.z));
            }
        }
        if (spur.getFirst().distanceToSqr(position()) > 0.04) spur.addFirst(position());
        double l = 0;
        for (int i = 1; i < spur.size(); i++) {
            l += spur.get(i).distanceTo(spur.get(i - 1));
            if (l > LANG + 6) {
                spur.subList(i + 1, spur.size()).clear();
                break;
            }
        }
        maulAlt = maul;
        float soll = z == BRICHT ? zeit < SPRUNGZEIT * 0.55 ? 1 : 0.12f : z == TAUCHT ? 0.3f : 0.08f;
        maul += (soll - maul) * (soll > maul ? 0.28f : 0.16f);
        brodelnAlt = brodeln;
        brodeln += ((z == TAUCHT ? 1 : 0) - brodeln) * (z == TAUCHT ? 0.05f : 0.3f);
    }

    public float maul(float partial) {
        return Mth.lerp(partial, maulAlt, maul);
    }

    /** Wie stark der Sand über ihm brodelt, kurz bevor er herauskommt. */
    public float brodeln(float partial) {
        return Mth.lerp(partial, brodelnAlt, brodeln);
    }

    /** Stelle auf der Spur, {@code weit} Blöcke hinter dem Kopf. */
    public Vec3 punkt(double weit, float partial) {
        Vec3 kopf = getPosition(partial), vor = kopf;
        for (Vec3 p : spur) {
            double d = vor.distanceTo(p);
            if (d < 1e-4) continue;
            if (weit <= d) return vor.lerp(p, weit / d);
            weit -= d;
            vor = p;
        }
        return vor;
    }

    private void clientStaub() {
        if (zustand() != WELLE) return;
        for (int i = 0; i < 7; i++) {
            double x = getX() + (random.nextDouble() - 0.5) * 7, z = getZ() + (random.nextDouble() - 0.5) * 7;
            int y = Sand.oben(level(), x, z);
            BlockState s = level().getBlockState(BlockPos.containing(x, y - 1, z));
            if (!s.isAir()) level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), x, y + 1.2, z, (random.nextDouble() - 0.5) * 2, 2.5, (random.nextDouble() - 0.5) * 2);
        }
    }
}
