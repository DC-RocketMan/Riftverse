package dev.riftverse.client.minen;

import dev.riftverse.Riftverse;
import dev.riftverse.minen.Foerderkorb;
import dev.riftverse.registry.ModBlockEntities;
import dev.riftverse.registry.ModEntities;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Client-Seite der Verlassenen Minen (Meilenstein 13a). */
@EventBusSubscriber(modid = Riftverse.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MinenClient {
    private MinenClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.SCHAUFELRAD.get(), SchaufelradRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.FLUTLICHT.get(), FlutlichtRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SEILROLLE.get(), SeilRenderer::new);
        event.registerEntityRenderer(ModEntities.FOERDERKORB.get(), Korb::new);
    }

    @SubscribeEvent
    public static void himmel(RegisterDimensionSpecialEffectsEvent event) {
        event.register(Riftverse.id("verlassene_minen"), new DimensionSpecialEffects.OverworldEffects());
    }

    /** Förderkorb: starres Modell ohne Animation. */
    private static final class Korb extends GeoEntityRenderer<Foerderkorb> {
        Korb(EntityRendererProvider.Context c) {
            super(c, new DefaultedEntityGeoModel<>(Riftverse.id("foerderkorb")));
        }
    }
}
