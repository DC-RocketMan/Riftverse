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
        event.registerEntityRenderer(ModEntities.LUMBOK.get(), c -> new LumoraTierRenderer<>(c, "lumbok", "kopf", 1.1f, 0.5f));
        event.registerEntityRenderer(ModEntities.GLEITROCHEN.get(), c -> new LumoraTierRenderer<>(c, "gleitrochen", null, 1.2f, 1).gross(1.25f));
        event.registerEntityRenderer(ModEntities.NACHTPIRSCHER.get(), c -> new LumoraTierRenderer<>(c, "nachtpirscher", "kopf", 0.8f, 1).mitAugen());
        event.registerEntityRenderer(ModEntities.SCHLEIERQUALLE.get(), c -> new LumoraTierRenderer<>(c, "schleierqualle", null, 0.5f, 1).durchscheinend());
        event.registerEntityRenderer(ModEntities.SUMPFLAUERER.get(), c -> new LumoraTierRenderer<>(c, "sumpflauerer", null, 1.2f, 1));
        event.registerEntityRenderer(ModEntities.KLIPPENSCHWINGE.get(), c -> new LumoraTierRenderer<>(c, "klippenschwinge", null, 0.9f, 1).gross(1.15f));
        event.registerEntityRenderer(ModEntities.STACHELROLLER.get(), c -> new LumoraTierRenderer<>(c, "stachelroller", null, 0.5f, 1));
        event.registerEntityRenderer(ModEntities.GLIMMHUEPFER.get(), c -> new LumoraTierRenderer<>(c, "glimmhuepfer", "kopf", 0.3f, 1));
    }
}
