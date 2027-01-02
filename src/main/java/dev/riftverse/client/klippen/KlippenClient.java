package dev.riftverse.client.klippen;

import com.mojang.datafixers.util.Pair;
import dev.riftverse.Riftverse;
import dev.riftverse.client.lumora.LumoraTierRenderer;
import dev.riftverse.client.weite.SteppenRenderer;
import dev.riftverse.klippen.Klippenbewohner;
import dev.riftverse.registry.ModBlockEntities;
import dev.riftverse.registry.ModEntities;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Anmeldung der Client-Seite der Irischen Klippenwelt (Meilenstein 14d-1). */
@EventBusSubscriber(modid = Riftverse.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class KlippenClient {
    static final ModelLayerLocation RUDERBOOT = new ModelLayerLocation(Riftverse.id("ruderboot"), "main"), ROTOR = new ModelLayerLocation(Riftverse.id("windrad"), "rotor");

    private KlippenClient() {
    }

    @SubscribeEvent
    public static void renderer(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.PAPAGEITAUCHER.get(), c -> new LumoraTierRenderer<>(c, "papageitaucher", null, 0.25f, 1));
        e.registerEntityRenderer(ModEntities.KLIPPENRIND.get(), c -> new LumoraTierRenderer<>(c, "klippenrind", "kopf", 0.7f, 1));
        e.registerEntityRenderer(ModEntities.HIRTENHUND.get(), c -> new LumoraTierRenderer<>(c, "hirtenhund", "kopf", 0.45f, 1));
        e.registerEntityRenderer(ModEntities.BANSHEE.get(), c -> new LumoraTierRenderer<>(c, "banshee", null, 0, 1));
        e.registerEntityRenderer(ModEntities.KLIPPENBEWOHNER.get(), c -> new Bewohner(c));
        e.registerEntityRenderer(ModEntities.RUDERBOOT.get(), Boot::new);
        e.registerBlockEntityRenderer(ModBlockEntities.WINDRAD.get(), WindradRenderer::new);
    }

    /** Je Beruf andere Kleidung; Bart, Haare, Kappe und Kopftuch wählt schon der Renderer der Steppe. */
    private static final class Bewohner extends SteppenRenderer<Klippenbewohner> {
        private static final ResourceLocation[] KLEIDER = new ResourceLocation[4];

        static {
            for (int i = 0; i < 4; i++) KLEIDER[i] = Riftverse.id("textures/entity/klippenbewohner" + (i == 0 ? "" : "_" + i) + ".png");
        }

        Bewohner(EntityRendererProvider.Context c) {
            super(c, "klippenbewohner", "kopf", 0.45f, 1);
        }

        @Override
        public ResourceLocation getTextureLocation(Klippenbewohner b) {
            return KLEIDER[b.beruf().ordinal()];
        }
    }

    /** Länger und schmaler als das gewöhnliche Boot, mit hochgezogenem Bug. */
    private static final class Boot extends BoatRenderer {
        private final Pair<ResourceLocation, ListModel<Boat>> modell;

        Boot(EntityRendererProvider.Context c) {
            super(c, false);
            modell = Pair.of(Riftverse.id("textures/entity/ruderboot.png"), new BoatModel(c.bakeLayer(RUDERBOOT)));
        }

        @Override
        public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
            return modell;
        }
    }

    @SubscribeEvent
    public static void schichten(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(RUDERBOOT, KlippenClient::ruderboot);
        e.registerLayerDefinition(ROTOR, WindradRenderer::modell);
    }

    private static LayerDefinition ruderboot() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition w = m.getRoot();
        final float quer = (float) Math.PI / 2;
        w.addOrReplaceChild("bottom", CubeListBuilder.create().texOffs(0, 0).addBox(-17, -8, -3, 34, 14, 3), PartPose.offsetAndRotation(0, 3, 1, quer, 0, 0));
        w.addOrReplaceChild("back", CubeListBuilder.create().texOffs(0, 20).addBox(-8, -8, -1, 16, 7, 2), PartPose.offsetAndRotation(-17, 4, 0, 0, 3 * quer, 0));
        w.addOrReplaceChild("front", CubeListBuilder.create().texOffs(40, 20).addBox(-7, -11, -1, 14, 10, 2).texOffs(40, 34).addBox(-4, -14, 1, 8, 9, 2), PartPose.offsetAndRotation(17, 4, 0, -0.3f, quer, 0));
        w.addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 48).addBox(-17, -8, -1, 34, 7, 2), PartPose.offsetAndRotation(0, 4, -8, 0, 2 * quer, 0));
        w.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 60).addBox(-17, -8, -1, 34, 7, 2), PartPose.offset(0, 4, 8));
        w.addOrReplaceChild("left_paddle", CubeListBuilder.create().texOffs(0, 72).addBox(-1, 0, -5, 2, 2, 19).texOffs(44, 72).addBox(-1.001f, -2, 9, 1, 5, 8), PartPose.offsetAndRotation(2, -6, 8, 0, 0, 0.19635f));
        w.addOrReplaceChild("right_paddle", CubeListBuilder.create().texOffs(0, 96).addBox(-1, 0, -5, 2, 2, 19).texOffs(44, 96).addBox(0.001f, -2, 9, 1, 5, 8), PartPose.offsetAndRotation(2, -6, -8, 0, (float) Math.PI, 0.19635f));
        w.addOrReplaceChild("water_patch", CubeListBuilder.create().texOffs(0, 0).addBox(-17, -8, -3, 34, 14, 3), PartPose.offsetAndRotation(0, -4, 1, quer, 0, 0));
        return LayerDefinition.create(m, 128, 128);
    }
}
