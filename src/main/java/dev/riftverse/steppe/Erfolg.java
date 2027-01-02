package dev.riftverse.steppe;

import dev.riftverse.Riftverse;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** Vergibt Erfolge, die kein eingebauter Auslöser von Minecraft erkennt. */
public final class Erfolg {
    private Erfolg() {
    }

    public static void geben(ServerPlayer p, String name, String kriterium) {
        AdvancementHolder a = p.server.getAdvancements().get(Riftverse.id(name));
        if (a != null) p.getAdvancements().award(a, kriterium);
    }
}
