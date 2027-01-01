package dev.riftverse.weiss;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModHimmel;
import dev.riftverse.registry.ModSounds;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.MultiverseData;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Was in der Weißen Ebene auf dem Server geschieht: In der Nähe eines schwarzen Würfels hört man den eigenen Herzschlag, je
 * näher, desto lauter und schneller (M14-10). Welche Würfel schon weg sind, steht in {@link MultiverseData.Record#wuerfel}.
 * Dazu der Tarnumhang (M14-12), der überall wirkt.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class WeissesHerz {
    /** Ab so vielen Blöcken Abstand schlägt das Herz hörbar. */
    public static final int REICHWEITE = 420;
    private static final String HERZ = "riftverse:herzschlag";

    private WeissesHerz() {
    }

    /** Mitte des nächsten Würfels, den noch niemand abgebaut hat, oder null. */
    @Nullable
    public static BlockPos naechster(ServerLevel level, UniverseId id, Vec3 ort) {
        MultiverseData.Record r = MultiverseData.get(level.getServer()).existing(id);
        int weg = r == null ? 0 : r.wuerfel;
        BlockPos bester = null;
        double weit = Double.MAX_VALUE;
        for (int i = 0; i < WeisseEbene.anzahl(); i++) {
            if ((weg & 1 << i) != 0) continue;
            BlockPos w = WeisseEbene.wuerfel(id, i);
            double d = abstand(w, ort);
            if (d < weit) {
                weit = d;
                bester = w;
            }
        }
        return bester;
    }

    private static double abstand(BlockPos w, Vec3 ort) {
        return Math.hypot(w.getX() + 0.5 - ort.x, w.getZ() + 0.5 - ort.z);
    }

    /** Ticks zwischen zwei Schlägen bei diesem Abstand. */
    public static int takt(double abstand) {
        return 18 + (int) (30 * Math.min(1, abstand / REICHWEITE));
    }

    public static float lautstaerke(double abstand) {
        double k = 1 - Math.min(1, abstand / REICHWEITE);
        return (float) (0.07 + 0.75 * k * k * k);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();
        if (level.dimension() != UniverseType.WEISSE_EBENE.dimension()) return;
        UniverseId id = Multiverse.at(level, p.blockPosition());
        BlockPos w = id == null ? null : naechster(level, id, p.position());
        if (w == null) return;
        double d = abstand(w, p.position());
        // Der nächste Schlag steht fest, sonst stolpert das Herz, während man läuft
        long jetzt = level.getGameTime(), faellig = p.getPersistentData().getLong(HERZ);
        if (d > REICHWEITE || jetzt < faellig && faellig - jetzt < 100) return;
        p.getPersistentData().putLong(HERZ, jetzt + takt(d));
        p.playNotifySound(ModSounds.WEISS_HERZ.get(), SoundSource.PLAYERS, lautstaerke(d), 0.9f + 0.25f * (float) (1 - d / REICHWEITE));
    }

    /** Ein schwarzer Block ist weg. War er die Mitte eines echten Würfels, gilt der Würfel als gefunden. */
    static void abgebaut(ServerLevel level, BlockPos pos) {
        if (level.dimension() != UniverseType.WEISSE_EBENE.dimension()) return;
        UniverseId id = Multiverse.at(level, pos);
        if (id == null) return;
        for (int i = 0; i < WeisseEbene.anzahl(); i++) {
            if (!WeisseEbene.wuerfel(id, i).equals(pos)) continue;
            MultiverseData daten = MultiverseData.get(level.getServer());
            daten.record(id).wuerfel |= 1 << i;
            daten.setDirty();
        }
    }

    @SubscribeEvent
    public static void sichtbarkeit(LivingEvent.LivingVisibilityEvent event) {
        if (Tarnumhang.traegt(event.getEntity())) event.modifyVisibility(Tarnumhang.SICHT);
    }

    /** Der Block, aus dem die Würfel sind, für Tests. */
    public static boolean istWuerfel(ServerLevel level, BlockPos mitte) {
        return level.getBlockState(mitte).is(ModHimmel.SCHWARZER_WUERFEL.get());
    }
}
