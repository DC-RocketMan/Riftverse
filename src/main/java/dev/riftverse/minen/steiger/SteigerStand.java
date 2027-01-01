package dev.riftverse.minen.steiger;

import dev.riftverse.universe.UniverseType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Was vom Steiger gespeichert wird (Meilenstein 13c): wen er kennt und wie nah er ihm ist, sein Leben, seine Siege und
 * Niederlagen und welche der zwölf Marken schon gefunden sind und im Tresor liegen.
 */
public final class SteigerStand extends SavedData {
    public static final float LEBEN = 300;
    /** Besiegt kommt er nach fünf Spieltagen wieder (K-10). */
    public static final long WARTEZEIT = 5 * 24000L;
    /** Zwischen zwei Heimsuchungen liegen ohne Abbau etwa 10 bis 20 Minuten unter Tage (K-01). */
    public static final int FRIST_MIN = 12000, FRIST_MAX = 24000;
    /** Egal wie viel Erz man abbaut: So lange lässt er einen unter Tage mindestens in Ruhe. */
    public static final int PAUSE = 6000;
    public static final int MARKEN = 12;
    private static final String NAME = "riftverse_steiger";

    /** Was er über einen Spieler weiß. */
    public static final class Akte {
        /** Hat ihn einmal gesehen und wird seitdem heimgesucht. */
        public boolean gezeichnet;
        public int begegnungen;
        public double druck;
        public int frist = FRIST_MIN, wartet;
    }

    private final Map<UUID, Akte> akten = new HashMap<>();
    private float leben = LEBEN;
    private long totBis = Long.MIN_VALUE;
    private int siege, vergeben, drin;
    private boolean offen;

    private static SteigerStand laden(CompoundTag tag, HolderLookup.Provider reg) {
        SteigerStand s = new SteigerStand();
        s.leben = tag.getFloat("Leben");
        s.totBis = tag.contains("TotBis") ? tag.getLong("TotBis") : Long.MIN_VALUE;
        s.siege = tag.getInt("Siege");
        s.vergeben = tag.getInt("Vergeben");
        s.drin = tag.getInt("Drin");
        s.offen = tag.getBoolean("Offen");
        for (Tag t : tag.getList("Akten", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Akte a = new Akte();
            a.gezeichnet = c.getBoolean("Gezeichnet");
            a.begegnungen = c.getInt("Begegnungen");
            a.druck = c.getDouble("Druck");
            a.frist = c.getInt("Frist");
            a.wartet = c.getInt("Wartet");
            s.akten.put(NbtUtils.loadUUID(c.get("Wer")), a);
        }
        return s;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        tag.putFloat("Leben", leben);
        if (totBis != Long.MIN_VALUE) tag.putLong("TotBis", totBis);
        tag.putInt("Siege", siege);
        tag.putInt("Vergeben", vergeben);
        tag.putInt("Drin", drin);
        tag.putBoolean("Offen", offen);
        ListTag l = new ListTag();
        akten.forEach((u, a) -> {
            CompoundTag c = new CompoundTag();
            c.put("Wer", NbtUtils.createUUID(u));
            c.putBoolean("Gezeichnet", a.gezeichnet);
            c.putInt("Begegnungen", a.begegnungen);
            c.putDouble("Druck", a.druck);
            c.putInt("Frist", a.frist);
            c.putInt("Wartet", a.wartet);
            l.add(c);
        });
        tag.put("Akten", l);
        return tag;
    }

    public static SteigerStand von(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(SteigerStand::new, SteigerStand::laden, null), NAME);
    }

    /** Der Stand liegt immer in den Minen, auch wenn jemand woanders danach fragt. */
    @Nullable
    public static SteigerStand von(MinecraftServer server) {
        ServerLevel l = server.getLevel(UniverseType.VERLASSENE_MINEN.dimension());
        return l == null ? null : von(l);
    }

    public Akte akte(UUID wer) {
        setDirty();
        return akten.computeIfAbsent(wer, u -> new Akte());
    }

    public void neueFrist(UUID wer, RandomSource r) {
        Akte a = akte(wer);
        a.druck = 0;
        a.frist = FRIST_MIN + r.nextInt(FRIST_MAX - FRIST_MIN);
    }

    // ------------------------------------------------------------------ sein Leben

    public boolean lebt(long jetzt) {
        return totBis == Long.MIN_VALUE || jetzt >= totBis;
    }

    public float leben() {
        return leben;
    }

    public void leben(float l) {
        leben = Math.max(1, Math.min(LEBEN, l));
        setDirty();
    }

    public int siege() {
        return siege;
    }

    public void besiegt(long jetzt) {
        siege++;
        totBis = jetzt + WARTEZEIT;
        leben = LEBEN;
        setDirty();
    }

    // ------------------------------------------------------------------ Marken (P-04)

    /**
     * Die nächste Marke für eine Kiste: 1 bis 11, zuerst die, die noch niemand gefunden hat. Sind alle verteilt, taucht
     * selten noch einmal eine auf, die nicht im Tresor liegt, falls sie jemand verloren hat. 0, wenn es keine mehr gibt.
     */
    public int marke(RandomSource r) {
        int n = waehlen(r, ~vergeben & ~drin);
        if (n == 0 && r.nextInt(4) == 0) n = waehlen(r, ~drin);
        if (n > 0) {
            vergeben |= 1 << n;
            setDirty();
        }
        return n;
    }

    private static int waehlen(RandomSource r, int frei) {
        int anzahl = 0, n = 0;
        for (int k = 1; k < MARKEN; k++) if ((frei >> k & 1) != 0 && r.nextInt(++anzahl) == 0) n = k;
        return n;
    }

    public boolean drin(int n) {
        return (drin >> n & 1) != 0;
    }

    public void einlegen(int n) {
        drin |= 1 << n;
        setDirty();
    }

    public int anzahl() {
        return Integer.bitCount(drin);
    }

    public boolean offen() {
        return offen;
    }

    public void oeffnen() {
        offen = true;
        setDirty();
    }

    /** Alles auf Anfang (Befehl und Rauchtest). */
    public void zuruecksetzen() {
        akten.clear();
        leben = LEBEN;
        totBis = Long.MIN_VALUE;
        siege = vergeben = drin = 0;
        offen = false;
        setDirty();
    }
}
