package dev.riftverse.lumora.tier;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Tiere, die immer in der Luft sind (Gleitrochen, Klippenschwinge, Schleierqualle). Sie steuern weich auf einen Punkt zu,
 * ohne Wegsuche: Das ist billig und sieht aus wie Segeln. Neigung und Schräglage in der Kurve zeichnet der Renderer.
 */
public abstract class LumoraFlieger extends LumoraWesen {
    /** Schräglage in der Kurve (nur Client). */
    private float rolle, rolleAlt;

    protected LumoraFlieger(EntityType<? extends LumoraFlieger> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /**
     * Lenkt auf {@code ziel} zu.
     *
     * @param tempo  Blöcke je Tick
     * @param wendig 0 bis 1: wie schnell die Richtung wechselt
     */
    protected void steuern(Vec3 ziel, double tempo, double wendig) {
        Vec3 d = ziel.subtract(position());
        double l = d.length();
        Vec3 soll = l < 0.01 ? Vec3.ZERO : d.scale(Math.min(tempo, l * 0.5) / l);
        Vec3 v = getDeltaMovement();
        v = v.add(soll.subtract(v).scale(wendig));
        // Hindernis voraus: nach oben ausweichen
        if (horizontalCollision) v = v.add(0, 0.12, 0);
        setDeltaMovement(v);
        double hv = v.horizontalDistance();
        if (hv > 0.02) {
            float yaw = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.rotLerp(0.25f, getYRot(), yaw));
            float pitch = (float) -(Mth.atan2(v.y, hv) * Mth.RAD_TO_DEG);
            setXRot(Mth.rotLerp(0.2f, getXRot(), Mth.clamp(pitch, -70, 80)));
        }
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Ist der gerade Weg dorthin frei? */
    protected boolean freieBahn(Vec3 von, Vec3 nach) {
        return level().clip(new ClipContext(von, nach, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getType() == HitResult.Type.MISS;
    }

    protected boolean geladen(Vec3 p) {
        return level().hasChunkAt(BlockPos.containing(p));
    }

    @Override
    public void travel(Vec3 eingabe) {
        if (isControlledByLocalInstance()) move(MoverType.SELF, getDeltaMovement());
        calculateEntityAnimation(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            rolleAlt = rolle;
            rolle += (Mth.clamp(Mth.wrapDegrees(getYRot() - yRotO) * 6, -42, 42) - rolle) * 0.12f;
        }
    }

    public float rolle(float partial) {
        return Mth.lerp(partial, rolleAlt, rolle);
    }

    /** Steigt das Tier gerade? Gilt auf Server und Client. */
    protected boolean steigt() {
        return getY() - yo > 0.035;
    }

    /** Hoch oben ist nicht weit weg: Für Flieger zählt nur der waagerechte Abstand. */
    @Override
    public boolean removeWhenFarAway(double distanzQuadrat) {
        net.minecraft.world.entity.player.Player p = level().getNearestPlayer(this, -1);
        if (p == null) return true;
        double dx = p.getX() - getX(), dz = p.getZ() - getZ();
        return dx * dx + dz * dz > FERN * FERN;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }
}
