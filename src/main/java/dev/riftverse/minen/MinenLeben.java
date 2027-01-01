package dev.riftverse.minen;

import dev.riftverse.registry.ModEntities;
import dev.riftverse.universe.minen.MinenGelaende;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;

/** Setzt die Wesen der Minen, sobald ein Chunk fertig ist: vorerst die Förderkörbe. */
public final class MinenLeben {
    private MinenLeben() {
    }

    public static void beleben(WorldGenRegion region, MinenGelaende g) {
        ChunkPos cp = region.getCenter();
        for (int i = 0; i < g.schaechte().size(); i++) {
            MinenGelaende.Schacht s = g.schaechte().get(i);
            if (s.x() >> 4 != cp.x || s.z() >> 4 != cp.z) continue;
            Foerderkorb k = ModEntities.FOERDERKORB.get().create(region.getLevel());
            if (k == null) continue;
            k.moveTo(s.x() + 0.5, s.oben() + 1, s.z() + 0.5, 0, 0);
            k.einrichten(i);
            region.addFreshEntity(k);
        }
    }
}
