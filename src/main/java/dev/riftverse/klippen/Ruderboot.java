package dev.riftverse.klippen;

import dev.riftverse.registry.ModEntities;
import dev.riftverse.registry.ModKlippen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Leichtes Ruderboot der Klippenfischer, geteertes Leinen über Holzrippen: gut anderthalbmal so schnell wie ein gewöhnliches Boot. */
public class Ruderboot extends Boat {
    /** Zusätzlicher Schub je Tick beim Vorwärtsrudern; ein gewöhnliches Boot hat 0,04. */
    public static final double SCHUB = 0.022;

    public Ruderboot(EntityType<? extends Ruderboot> type, Level level) {
        super(type, level);
    }

    public Ruderboot(Level level, double x, double y, double z) {
        this(ModEntities.RUDERBOOT.get(), level);
        setPos(x, y, z);
        xo = x;
        yo = y;
        zo = z;
    }

    @Override
    public void tick() {
        super.tick();
        if (isControlledByLocalInstance() && isInWater() && getControllingPassenger() instanceof Player && getPaddleState(0) && getPaddleState(1)) {
            Vec3 v = Vec3.directionFromRotation(0, getYRot());
            // nur vorwärts, nicht beim Zurückrudern
            if (getDeltaMovement().dot(v) > 0.02) setDeltaMovement(getDeltaMovement().add(v.scale(SCHUB)));
        }
    }

    @Override
    public Item getDropItem() {
        return ModKlippen.RUDERBOOT.get();
    }
}
