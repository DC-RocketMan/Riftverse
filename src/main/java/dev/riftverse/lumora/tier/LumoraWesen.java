package dev.riftverse.lumora.tier;

import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.universe.Einzigartig;
import dev.riftverse.universe.UniverseType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Grundlage der wilden Lumora-Tiere (Meilenstein 12b): ein Zustand, den auch der Spieler sieht (für die Animation), die
 * Regeln für die Jagd und das Verschwinden in der Ferne. Der Lumbok ist ein Zuchttier und erbt von {@code Animal}.
 */
public abstract class LumoraWesen extends PathfinderMob implements GeoEntity {
    private static final EntityDataAccessor<Byte> ZUSTAND = SynchedEntityData.defineId(LumoraWesen.class, EntityDataSerializers.BYTE);
    /** So weit um den Ankunftspunkt jagt nichts (M12b-13). */
    public static final double RUHE_ANKUNFT = 40;
    /** Ab hier dürfen Tiere verschwinden; {@link LumoraBestand} setzt neue in die Nähe der Spieler. */
    static final double FERN = 110;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected LumoraWesen(EntityType<? extends LumoraWesen> type, Level level) {
        super(type, level);
    }

    // ------------------------------------------------------------------ Zustand

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ZUSTAND, (byte) 0);
    }

    public final int zustand() {
        return entityData.get(ZUSTAND);
    }

    protected final void setZustand(int z) {
        entityData.set(ZUSTAND, (byte) z);
    }

    /** Wie hell das Tier gerade leuchtet: 0 aus, 1 normal. Nur auf dem Client gefragt. */
    public float leuchtkraft(float partial) {
        return 1;
    }

    // ------------------------------------------------------------------ Jagd

    /** Liegt die Stelle im geschützten Umkreis der Ankunft von Lumora? */
    public static boolean beiAnkunft(Level level, Vec3 ort) {
        if (level.dimension() != UniverseType.LUMORA.dimension()) return false;
        BlockPos a = Einzigartig.of(UniverseType.LUMORA).ankunft();
        double dx = ort.x - a.getX(), dz = ort.z - a.getZ();
        return dx * dx + dz * dz < RUHE_ANKUNFT * RUHE_ANKUNFT;
    }

    /** Darf dieses Ziel gejagt werden? Keine Jagd auf friedlich, an der Ankunft oder auf Spieler im Kreativmodus. */
    protected boolean jagdbar(@Nullable LivingEntity z) {
        return z != null && z.isAlive() && !z.isRemoved() && z.level() == level() && canAttack(z)
                && !(z instanceof Player p && (p.isCreative() || p.isSpectator() || level().getDifficulty() == Difficulty.PEACEFUL))
                && !beiAnkunft(level(), z.position());
    }

    protected final boolean nacht() {
        return LumoraVerhalten.istNacht(level());
    }

    @Override
    public boolean removeWhenFarAway(double distanzQuadrat) {
        return distanzQuadrat > FERN * FERN;
    }

    // ------------------------------------------------------------------ Animation

    protected final void aktion(String name) {
        triggerAnim(TierAnim.AKTION, name);
    }

    @Override
    public abstract void registerControllers(AnimatableManager.ControllerRegistrar controllers);

    @Override
    public final AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setZustand(0);
    }
}
