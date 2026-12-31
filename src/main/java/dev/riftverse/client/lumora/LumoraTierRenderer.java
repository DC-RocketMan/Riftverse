package dev.riftverse.client.lumora;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Renderer für alle Lumora-Tiere (Meilenstein 12b): Modell, Animation und Textur heißen wie das Tier, dazu kommt ein
 * Leuchtbild ({@code <name>_leuchten.png}). Nachts strahlt es voll, tagsüber schimmert es nur. Kälber sind kleiner.
 */
public class LumoraTierRenderer<T extends LivingEntity & GeoEntity> extends GeoEntityRenderer<T> {
    private final float kindGroesse;

    /** @param kopf Name des Knochens, der dem Blick folgt, oder null */
    public LumoraTierRenderer(EntityRendererProvider.Context c, String name, @Nullable String kopf, float schatten, float kindGroesse) {
        super(c, new DefaultedEntityGeoModel<>(Riftverse.id(name), kopf));
        this.shadowRadius = schatten;
        this.kindGroesse = kindGroesse;
        addRenderLayer(new Leuchten<>(this, Riftverse.id("textures/entity/" + name + "_leuchten.png")));
    }

    @Override
    public void preRender(PoseStack pose, T tier, BakedGeoModel model, @Nullable MultiBufferSource puffer, @Nullable VertexConsumer buffer,
                          boolean nochmal, float partial, int licht, int overlay, int farbe) {
        super.preRender(pose, tier, model, puffer, buffer, nochmal, partial, licht, overlay, farbe);
        if (!nochmal && tier.isBaby()) pose.scale(kindGroesse, kindGroesse, kindGroesse);
    }

    @Override
    protected float getShadowRadius(T tier) {
        return super.getShadowRadius(tier) * (tier.isBaby() ? kindGroesse : 1f);
    }

    private static final class Leuchten<T extends LivingEntity & GeoEntity> extends GeoRenderLayer<T> {
        private final RenderType typ;

        Leuchten(GeoEntityRenderer<T> renderer, ResourceLocation textur) {
            super(renderer);
            this.typ = RenderType.eyes(textur);
        }

        @Override
        public void render(PoseStack pose, T tier, BakedGeoModel model, @Nullable RenderType renderType, MultiBufferSource puffer,
                           @Nullable VertexConsumer buffer, float partial, int licht, int overlay) {
            if (tier.isInvisible()) return;
            // eyes addiert die Farbe: je dunkler die Tönung, desto schwächer das Leuchten
            float hell = LumoraVerhalten.nachtStaerke(tier.level());
            int g = (int) (255 * (0.22f + 0.78f * hell));
            getRenderer().reRender(model, pose, puffer, tier, typ, puffer.getBuffer(typ), partial, 0xF000F0, OverlayTexture.NO_OVERLAY,
                    0xFF000000 | g << 16 | g << 8 | g);
        }
    }
}
