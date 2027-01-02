package dev.riftverse.wueste;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.BebenPayload;
import dev.riftverse.minen.Laerm;
import dev.riftverse.registry.ModEntities;
import dev.riftverse.steppe.Erfolg;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Was der Sandwurm hört, solange man ihn nicht sieht (M14-27). Er benutzt das Gehör des Gräbers ({@link Laerm}), lauscht aber
 * auf Schritte im Sand: Gehen macht ihn langsam aufmerksam, Rennen schnell, Schleichen gar nicht. Auf Fels hört und erreicht
 * er niemanden. Ein Klopfstein lenkt ihn ab (M14-28). In jedem Universum gibt es einen.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Wurmjagd {
    /** Ab hier grollt es, ab hier kommt er, mehr merkt er sich nicht. */
    public static final double GROLLEN = 22, KOMMT = 55, HOECHSTENS = 120;
    /** So viel zählt ein Schritt im Sand im Vergleich zum Gräber. */
    private static final double SAND = 0.42;
    /** Ticks Ruhe, nachdem er weg ist. */
    private static final int PAUSE = 900;

    /** Der Wurm eines Universums. */
    public static final class Stand {
        @Nullable
        Vec3 ziel;
        double unruhe;
        int stille, pause, abgelenkt;
        float leben = Sandwurm.LEBEN;
        @Nullable
        Sandwurm wurm;

        public double unruhe() {
            return unruhe;
        }

        @Nullable
        public Vec3 ziel() {
            return ziel;
        }

        @Nullable
        public Sandwurm wurm() {
            return wurm;
        }
    }

    private static final Map<Long, Stand> JAGDEN = new HashMap<>();

    private Wurmjagd() {
    }

    public static Stand bei(Vec3 p) {
        return JAGDEN.computeIfAbsent((long) Multiverse.cellOf(UniverseType.DOPPELSONNEN_WUESTE, (int) p.x) << 32 | Multiverse.cellOf(UniverseType.DOPPELSONNEN_WUESTE, (int) p.z) & 0xFFFFFFFFL, k -> new Stand());
    }

    public static void vergessen() {
        JAGDEN.clear();
    }

    @SubscribeEvent
    public static void weltZu(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ServerLevel l && Sandsturm.wueste(l)) vergessen();
    }

    /** Ein Geräusch in der Wüste. */
    public static void hoeren(ServerLevel level, Vec3 wo, Laerm.Art art, double faktor, @Nullable Entity wer) {
        if (wer instanceof Sandwurm || wer != null && (wer.isSpectator() || wer.getVehicle() instanceof Sandwurm)) return;
        Stand s = bei(wo);
        boolean laut = art == Laerm.Art.WURF || art == Laerm.Art.KNALL;
        if (!laut && (s.abgelenkt > 0 || !Sand.unter(level, wo.x, wo.y, wo.z))) return;
        if (s.pause > 0 && !laut) return;
        s.unruhe = Math.min(HOECHSTENS, s.unruhe + (art == Laerm.Art.WURF ? 30 : art == Laerm.Art.KNALL ? 60 : art.wert * faktor * SAND));
        s.ziel = wo;
        s.stille = 0;
        if (art == Laerm.Art.WURF) s.abgelenkt = 220;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || !Sandsturm.wueste(level)) return;
        long t = level.getGameTime();
        for (Stand s : JAGDEN.values()) {
            s.stille++;
            if (s.abgelenkt > 0) s.abgelenkt--;
            if (s.pause > 0) s.pause--;
            if (s.wurm != null && s.wurm.isRemoved()) {
                s.wurm = null;
                s.pause = PAUSE;
                s.unruhe = 0;
            }
            if (s.wurm != null && !level.isPositionEntityTicking(s.wurm.blockPosition())) {
                // aus der lebendigen Gegend hinausgeraten: Dort bliebe er stehen und hielte die Jagd auf
                s.leben = s.wurm.getHealth();
                s.wurm.discard();
                s.wurm = null;
            }
            if (s.stille > 60) s.unruhe = Math.max(0, s.unruhe - 0.05);
            if (s.wurm == null && s.leben < Sandwurm.LEBEN && t % 100 == 0) s.leben++;
            if (s.ziel == null || s.unruhe < GROLLEN) continue;
            if (s.wurm == null && t % 70 == 0) grollen(level, s);
            if (s.wurm == null && s.unruhe >= KOMMT && t % 20 == 0) kommen(level, s, s.ziel);
        }
    }

    private static void grollen(ServerLevel level, Stand s) {
        float k = (float) Math.min(1.2, s.unruhe / KOMMT);
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(s.ziel) > 60 * 60) continue;
            level.playSound(null, p.getX(), p.getY() - 6, p.getZ(), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 0.9f * k, 0.5f);
            PacketDistributor.sendToPlayer(p, new BebenPayload(0.35f * k, 24));
        }
    }

    /** Er taucht weit weg auf: Man sieht nur die Welle im Sand, die näher kommt. */
    @Nullable
    public static Sandwurm kommen(ServerLevel level, Stand s, Vec3 ziel) {
        RandomSource r = level.random;
        for (int i = 0; i < 60; i++) {
            double w = r.nextDouble() * Math.PI * 2, l = 92 - i;
            double x = ziel.x + Math.cos(w) * l, z = ziel.z + Math.sin(w) * l;
            // Am Rand der Simulationsdistanz stünde er still und käme nie an
            if (!level.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(x, 64, z)) || !Sand.tief(level, x, z)) continue;
            return setzen(level, s, new Vec3(x, Sand.oben(level, x, z) - Sandwurm.TIEFE, z), ziel);
        }
        return null;
    }

    @Nullable
    public static Sandwurm setzen(ServerLevel level, Stand s, Vec3 wo, Vec3 ziel) {
        Sandwurm w = ModEntities.SANDWURM.get().create(level);
        if (w == null) return null;
        w.moveTo(wo.x, wo.y, wo.z, (float) Math.toDegrees(Math.atan2(ziel.z - wo.z, ziel.x - wo.x)) - 90, 0);
        w.jagen(s);
        w.setHealth(s.leben);
        s.wurm = w;
        s.ziel = ziel;
        s.stille = 0;
        level.addFreshEntity(w);
        for (ServerPlayer p : level.players()) if (p.position().distanceToSqr(ziel) < 90 * 90) {
            Erfolg.geben(p, "wurmzeichen", "gesehen");
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.5f, 0.5f);
        }
        return w;
    }
}
