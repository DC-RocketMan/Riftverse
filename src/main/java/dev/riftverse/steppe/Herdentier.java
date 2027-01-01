package dev.riftverse.steppe;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Tier, das in einer Herde mit Leittier lebt (M14-16, M14-17). Was die Herde tut, steht in {@link Herde}. */
public interface Herdentier {
    boolean leittier();

    void leittierSetzen(boolean ja);

    /** Das Leittier, dem dieses Tier folgt, oder null. */
    @Nullable
    UUID leit();

    void leitSetzen(@Nullable UUID leit);

    /** In diese Richtung rennt es gerade, solange {@link #rennzeit()} über 0 ist. */
    Vec3 rennrichtung();

    int rennzeit();

    void rennen(Vec3 richtung, int ticks);

    default PathfinderMob tier() {
        return (PathfinderMob) this;
    }
}
