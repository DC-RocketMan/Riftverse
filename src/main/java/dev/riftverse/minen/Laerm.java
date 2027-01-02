package dev.riftverse.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.wesen.Graeber;
import dev.riftverse.minen.wesen.Klopfer;
import dev.riftverse.registry.ModDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Was der Gräber hört (M13-20). Minecraft meldet jedes Geräusch als GameEvent, wie beim Sculk-Sensor; hier bekommt es eine
 * Reichweite und ein Gewicht. Schleichen ist unhörbar, Gehen hört man nah, Abbauen weit, Explosionen im ganzen Schlund.
 */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Laerm {
    public enum Art {
        /** weit: so weit hört es der Gräber; klopfer: so weit hören es die Klopfer; wert: so sehr weckt es ihn */
        SCHRITT(16, 7, 2), RENNEN(28, 12, 4.5), LANDEN(24, 10, 6), KLEIN(20, 9, 5), SETZEN(40, 14, 8), ABBAU(64, 20, 14),
        TREFFER(32, 14, 9), WURF(80, 24, 24), KREISCHEN(110, 0, 34), KNALL(9999, 48, 105);

        public final double weit, klopfer, wert;

        Art(double weit, double klopfer, double wert) {
            this.weit = weit;
            this.klopfer = klopfer;
            this.wert = wert;
        }

        boolean fuesse() {
            return this == SCHRITT || this == RENNEN || this == LANDEN;
        }
    }

    /** So viel bleibt mit Filzsohlen von einem Schritt übrig (M13-30). */
    public static final double FILZ = 0.4;

    private Laerm() {
    }

    @SubscribeEvent
    public static void beiGeraeusch(VanillaGameEvent e) {
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        if (!MinenStrom.istMine(level) && Graeber.keiner() && !dev.riftverse.wueste.Sandsturm.wueste(level)) return;
        Entity quelle = e.getContext() == null ? null : e.getContext().sourceEntity();
        Art a = art(e.getVanillaEvent(), quelle);
        if (a != null) machen(level, e.getEventPosition(), a, quelle);
    }

    @Nullable
    private static Art art(Holder<GameEvent> g, @Nullable Entity q) {
        // Wer in den Minen zu Hause ist, stört nicht
        if (q instanceof Graeber || q instanceof Klopfer || q instanceof dev.riftverse.minen.wesen.Steiger || q != null && q.isSpectator()) return null;
        boolean leise = q != null && q.isSteppingCarefully();
        if (g.is(GameEvent.STEP) || g.is(GameEvent.SWIM)) return leise || !(q instanceof LivingEntity) ? null : q.isSprinting() ? Art.RENNEN : Art.SCHRITT;
        if (g.is(GameEvent.HIT_GROUND)) return leise || !(q instanceof Player) ? null : Art.LANDEN;
        if (g.is(GameEvent.EXPLODE) || g.is(GameEvent.LIGHTNING_STRIKE)) return Art.KNALL;
        if (g.is(GameEvent.BLOCK_DESTROY)) return dev.riftverse.minen.ding.Steigerhacke.traegt(q) ? null : Art.ABBAU;   // P-02
        if (g.is(GameEvent.BLOCK_PLACE) || g.is(GameEvent.FLUID_PLACE) || g.is(GameEvent.FLUID_PICKUP)) return Art.SETZEN;
        if (g.is(GameEvent.PROJECTILE_LAND)) return Art.TREFFER;
        if (g.is(GameEvent.ENTITY_DAMAGE) || g.is(GameEvent.ENTITY_DIE)) return Art.TREFFER;
        if (g.is(GameEvent.CONTAINER_OPEN) || g.is(GameEvent.BLOCK_OPEN) || g.is(GameEvent.BLOCK_CLOSE) || g.is(GameEvent.EAT) || g.is(GameEvent.DRINK)
                || g.is(GameEvent.EQUIP) || g.is(GameEvent.PROJECTILE_SHOOT)) return leise ? null : Art.KLEIN;
        return null;
    }

    /** Ein Geräusch an dieser Stelle. */
    public static void machen(ServerLevel level, Vec3 ort, Art art, @Nullable Entity quelle) {
        double f = art.fuesse() && filz(quelle) ? FILZ : 1;
        Entity wer = quelle instanceof Projectile p && p.getOwner() != null ? p.getOwner() : quelle;
        // In der Doppelsonnen-Wüste hört der Sandwurm zu (M14-27)
        if (dev.riftverse.wueste.Sandsturm.wueste(level)) dev.riftverse.wueste.Wurmjagd.hoeren(level, ort, art, f, wer);
        GraeberTakt.hoeren(level, ort, art, f, wer);
        Graeber.alle(level, g -> g.hoeren(ort, art, f, wer));
        double r = art.klopfer * f;
        if (r > 0 && MinenStrom.istMine(level)) {
            for (Klopfer k : level.getEntitiesOfClass(Klopfer.class, net.minecraft.world.phys.AABB.ofSize(ort, r * 2, r * 2, r * 2))) {
                if (k.position().closerThan(ort, r)) k.hoeren(ort, art);
            }
        }
    }

    public static boolean filz(@Nullable Entity e) {
        return e instanceof LivingEntity l && l.getItemBySlot(EquipmentSlot.FEET).has(ModDataComponents.FILZ.get());
    }
}
