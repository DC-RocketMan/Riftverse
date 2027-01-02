package dev.riftverse.klippen;

import dev.riftverse.Riftverse;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.KlippenPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Das launische Wetter der Irischen Klippenwelt (Meilenstein 14d-1): Alle zweieinhalb Minuten kann es umschlagen, zwischen
 * Sonne, Wolken, Nebel, Regen und Sturm. Welche Lage wann gilt, folgt aus der Uhrzeit; so wissen Server und Spieler es ohne
 * Absprache. Regen und Gewitter sind das gewöhnliche Wetter des Spiels, nur eben für diese Dimension allein.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Klippenwetter {
    /** Länge einer Lage und des Übergangs zur nächsten, in Ticks. */
    public static final int DAUER = 3000, WECHSEL = 500;

    public enum Lage {
        SONNE(0, 0, 0), WOLKEN(0, 0.10f, 0.15f), NEBEL(0, 1, 0), REGEN(0.75f, 0.35f, 0.3f), STURM(1, 0.45f, 1);

        public final float regen, nebel, wind;

        Lage(float regen, float nebel, float wind) {
            this.regen = regen;
            this.nebel = nebel;
            this.wind = wind;
        }
    }

    /** @param richtung wohin der Wind weht (Bogenmaß) */
    public record Stand(float regen, float nebel, float wind, double richtung) {
        private static final Stand RUHE = new Stand(0, 0, 0, 0);
    }

    private Klippenwetter() {
    }

    public static boolean klippen(@Nullable Level level) {
        return level != null && level.dimension() == UniverseType.KLIPPEN.dimension();
    }

    @Nullable
    public static KlippenPlan plan(Level level, BlockPos pos) {
        if (!klippen(level)) return null;
        UniverseId id = Multiverse.at(level, pos);
        return id != null && UniverseProfile.get(id).gelaende instanceof GenomGelaende g && g.plan() != null ? g.plan().klippen() : null;
    }

    private static long wurf(long abschnitt) {
        return UniverseId.mix(abschnitt * 0x9E3779B97F4A7C15L ^ 0x57455454L);
    }

    /** Lage in diesem Abschnitt. Der erste Morgen ist immer sonnig, damit man die Inseln bei der Ankunft sieht. */
    public static Lage lage(long abschnitt) {
        if (Math.floorMod(abschnitt, 8 * 24000L / DAUER) == 0) return Lage.SONNE;
        int w = (int) Math.floorMod(wurf(abschnitt), 100L);
        return w < 34 ? Lage.SONNE : w < 54 ? Lage.WOLKEN : w < 70 ? Lage.NEBEL : w < 88 ? Lage.REGEN : Lage.STURM;
    }

    public static Stand stand(@Nullable Level level, float teil) {
        return klippen(level) ? stand(level.getDayTime() + (double) teil) : Stand.RUHE;
    }

    public static Stand stand(double uhr) {
        long a = (long) Math.floor(uhr / DAUER);
        double t = uhr - a * (double) DAUER;
        Lage jetzt = lage(a), vor = lage(a - 1);
        float k = (float) Math.min(1, t / WECHSEL);
        k = k * k * (3 - 2 * k);
        double richtung = Math.PI * 2 * (wurf(Math.floorDiv(a, 3L) ^ 0x5249L) >>> 40 & 1023) / 1023.0;
        return new Stand(vor.regen + (jetzt.regen - vor.regen) * k, vor.nebel + (jetzt.nebel - vor.nebel) * k, vor.wind + (jetzt.wind - vor.wind) * k, richtung);
    }

    /** Wie stark gerade eine Böe drückt, 0 bis 1: alle paar Sekunden ein kurzer Stoß, nur bei Sturm. */
    public static float boe(Level level) {
        Stand s = stand(level, 0);
        if (s.wind < 0.6f) return 0;
        long uhr = level.getGameTime();
        long nr = Math.floorDiv(uhr, 130L);
        float t = Math.floorMod(uhr, 130L) - (wurf(nr ^ 77) >>> 30 & 63);
        return t < 0 || t > 34 ? 0 : (float) Math.sin(t / 34 * Math.PI) * (s.wind - 0.5f) * 2;
    }

    /** Wie stark es hier weht, für das Windrad: überall ein wenig, in Regen und Gewitter mehr. */
    public static float wind(Level level) {
        if (klippen(level)) return Math.max(0.35f, stand(level, 0).wind);
        return level.isThundering() ? 1 : level.isRaining() ? 0.6f : 0.35f;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !klippen(level)) return;
        Stand s = stand(level, 0);
        // Abgeleitete Dimensionen teilen sonst das Wetter der Oberwelt
        level.setRainLevel(s.regen);
        level.setThunderLevel(s.wind > 0.95f ? 1 : 0);
    }
}
