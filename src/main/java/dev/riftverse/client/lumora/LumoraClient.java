package dev.riftverse.client.lumora;

import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-Seite der Lumora-Tiere (Meilenstein 12b). */
@EventBusSubscriber(modid = Riftverse.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LumoraClient {
    private LumoraClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.LUMBOK.get(), c -> new LumoraTierRenderer<>(c, "lumbok", "kopf", 0.9f, 0.5f));
    }
}
