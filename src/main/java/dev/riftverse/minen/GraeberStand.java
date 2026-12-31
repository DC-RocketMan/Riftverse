package dev.riftverse.minen;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Wie es dem Gräber geht (M13-24): sein Leben, solange er im Fels steckt, wann er besiegt wurde und an wem sein Nachfolger
 * sich rächen will. Gilt für alle Spieler.
 */
public final class GraeberStand extends SavedData {
    public static final float LEBEN = 250;
    /** Nach sieben Minecraft-Tagen kommt der Nachfolger. */
    public static final long WARTEZEIT = 7 * 24000L;
    private static final String NAME = "riftverse_graeber";

    private float leben = LEBEN;
    private boolean tot;
    private long totSeit;
    private int siege;
    /** Wer beim letzten Sieg dabei war. */
    private final Set<UUID> feinde = new HashSet<>();

    private static GraeberStand laden(CompoundTag tag, HolderLookup.Provider reg) {
        GraeberStand s = new GraeberStand();
        s.leben = tag.getFloat("Leben");
        s.tot = tag.getBoolean("Tot");
        s.totSeit = tag.getLong("TotSeit");
        s.siege = tag.getInt("Siege");
        for (Tag t : tag.getList("Feinde", Tag.TAG_INT_ARRAY)) s.feinde.add(NbtUtils.loadUUID(t));
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putFloat("Leben", leben);
        tag.putBoolean("Tot", tot);
        tag.putLong("TotSeit", totSeit);
        tag.putInt("Siege", siege);
        ListTag l = new ListTag();
        for (UUID u : feinde) l.add(NbtUtils.createUUID(u));
        tag.put("Feinde", l);
        return tag;
    }

    public static GraeberStand von(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(GraeberStand::new, GraeberStand::laden, null), NAME);
    }

    public boolean lebt() {
        return !tot;
    }

    public float leben() {
        return leben;
    }

    public void leben(float l) {
        l = Math.max(1, Math.min(LEBEN, l));
        if (l == leben) return;
        leben = l;
        setDirty();
    }

    public int siege() {
        return siege;
    }

    /** Ist der jetzige Gräber ein Nachfolger und will Rache? */
    public boolean raecher() {
        return siege > 0 && lebt();
    }

    public boolean feind(UUID wer) {
        return raecher() && feinde.contains(wer);
    }

    /** Wie viele Ticks es noch dauert, bis der Nachfolger kommt; 0, wenn er fällig ist. */
    public long wartet(long jetzt) {
        return lebt() ? 0 : Math.max(0, totSeit + WARTEZEIT - jetzt);
    }

    public void besiegt(long jetzt, Collection<UUID> wer) {
        tot = true;
        totSeit = jetzt;
        siege++;
        feinde.clear();
        feinde.addAll(wer);
        setDirty();
    }

    public void nachfolger() {
        tot = false;
        leben = LEBEN;
        setDirty();
    }

    /** Alles auf Anfang (Befehl und Rauchtest). */
    public void zuruecksetzen() {
        siege = 0;
        feinde.clear();
        nachfolger();
    }
}
