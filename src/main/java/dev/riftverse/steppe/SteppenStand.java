package dev.riftverse.steppe;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

/** Welche Lager schon besiedelt sind und an welchem Tag zuletzt nachgesehen wurde, ob jemand fehlt. */
public final class SteppenStand extends SavedData {
    private static final String NAME = "riftverse_steppe";
    private final Map<Long, Long> lager = new HashMap<>();

    private static SteppenStand laden(CompoundTag tag, HolderLookup.Provider reg) {
        SteppenStand s = new SteppenStand();
        long[] k = tag.getLongArray("Lager"), t = tag.getLongArray("Tage");
        for (int i = 0; i < Math.min(k.length, t.length); i++) s.lager.put(k[i], t[i]);
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        long[] k = new long[lager.size()], t = new long[k.length];
        int i = 0;
        for (Map.Entry<Long, Long> e : lager.entrySet()) {
            k[i] = e.getKey();
            t[i++] = e.getValue();
        }
        tag.putLongArray("Lager", k);
        tag.putLongArray("Tage", t);
        return tag;
    }

    public static SteppenStand von(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(SteppenStand::new, SteppenStand::laden, null), NAME);
    }

    /** Tag der letzten Besiedlung, oder -1 für ein neues Lager. */
    public long tag(long lager) {
        return this.lager.getOrDefault(lager, -1L);
    }

    public void tagSetzen(long lager, long tag) {
        this.lager.put(lager, tag);
        setDirty();
    }
}
