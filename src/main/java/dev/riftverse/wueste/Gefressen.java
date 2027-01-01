package dev.riftverse.wueste;

import dev.riftverse.Riftverse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Regeln im Bauch des Sandwurms: Man kann nicht einfach aussteigen, und die Sachen Gefressener landen oben auf dem Sand. */
@EventBusSubscriber(modid = Riftverse.MODID)
public final class Gefressen {
    private Gefressen() {
    }

    @SubscribeEvent
    public static void aussteigen(EntityMountEvent e) {
        if (e.isDismounting() && e.getEntityBeingMounted() instanceof Sandwurm w && w.isAlive() && e.getEntityMounting() instanceof Player p
                && p.isAlive() && p.isShiftKeyDown() && !p.isCreative()) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tod(LivingDeathEvent e) {
        if (e.getEntity() instanceof Player p && p.getVehicle() instanceof Sandwurm w) {
            Vec3 o = w.oben();
            p.stopRiding();
            p.setPos(o.x, o.y, o.z);
        }
    }
}
