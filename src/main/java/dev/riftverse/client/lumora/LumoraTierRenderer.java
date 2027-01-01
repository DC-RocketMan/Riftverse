package dev.riftverse.client.lumora;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.riftverse.Riftverse;
import dev.riftverse.lumora.LumoraVerhalten;
import dev.riftverse.lumora.tier.LumoraFlieger;
import dev.riftverse.lumora.tier.LumoraWesen;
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
    private final String name;
    private final float kindGroesse;
    private boolean durchscheinend;

    /** @param kopf Name des Knochens, der dem Blick folgt, oder null */
    public LumoraTierRenderer(EntityRendererProvider.Context c, String name, @Nullable String kopf, float schatten, float kindGroesse) {
        super(c, new DefaultedEntityGeoModel<>(Riftverse.id(name), kopf));
        this.name = name;
        this.shadowRadius = schatten;
        this.kindGroesse = kindGroesse;
        addRenderLayer(new Leuchten<>(this, Riftverse.id("textures/entity/" + name + "_leuchten.png"), false));
    }

    @Override
    public void preRender(PoseStack pose, T tier, BakedGeoModel model, @Nullable MultiBufferSource puffer, @Nullable VertexConsumer buffer,
                          boolean nochmal, float partial, int licht, int overlay, int farbe) {
        super.preRender(pose, tier, model, puffer, buffer, nochmal, partial, licht, overlay, farbe);
        if (!nochmal && tier.isBaby()) pose.scale(kindGroesse, kindGroesse, kindGroesse);
    }

    /** Größe im Spiel im Vergleich zum Modell. */
    public LumoraTierRenderer<T> gross(float faktor) {
        withScale(faktor);
        return this;
    }

    /** Zweites Leuchtbild {@code <name>_augen.png}, das immer leuchtet, auch wenn das Tier sich verdunkelt. */
    LumoraTierRenderer<T> mitAugen() {
        addRenderLayer(new Leuchten<>(this, Riftverse.id("textures/entity/" + name + "_augen.png"), true));
        return this;
    }

    LumoraTierRenderer<T> durchscheinend() {
        durchscheinend = true;
        return this;
    }

    @Override
    public RenderType getRenderType(T tier, ResourceLocation textur, @Nullable MultiBufferSource puffer, float partial) {
        return durchscheinend ? RenderType.entityTranslucent(textur) : super.getRenderType(tier, textur, puffer, partial);
    }

    /** Flieger neigen sich in Flugrichtung und legen sich in die Kurve. */
    @Override
    protected void applyRotations(T tier, PoseStack pose, float alter, float gier, float partial, float groesse) {
        super.applyRotations(tier, pose, alter, gier, partial, groesse);
        if (tier instanceof LumoraFlieger f && tier.deathTime == 0) {
            float mitte = tier.getBbHeight() * 0.5f;
            pose.translate(0, mitte, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-f.getViewXRot(partial)));
            pose.mulPose(Axis.ZP.rotationDegrees(-f.rolle(partial)));
            pose.translate(0, -mitte, 0);
        }
    }

    @Override
    protected float getShadowRadius(T tier) {
        return super.getShadowRadius(tier) * (tier.isBaby() ? kindGroesse : 1f);
    }

    private static final class Leuchten<T extends LivingEntity & GeoEntity> extends GeoRenderLayer<T> {
        private final RenderType typ;
        private final boolean immer;

        Leuchten(GeoEntityRenderer<T> renderer, ResourceLocation textur, boolean immer) {
            super(renderer);
            this.immer = immer;
            this.typ = RenderType.eyes(textur);
        }

        @Override
        public void render(PoseStack pose, T tier, BakedGeoModel model, @Nullable RenderType renderType, MultiBufferSource puffer,
                           @Nullable VertexConsumer buffer, float partial, int licht, int overlay) {
            if (tier.isInvisible()) return;
            // eyes addiert die Farbe: je dunkler die Tönung, desto schwächer das Leuchten
            float hell = LumoraVerhalten.nachtStaerke(tier.level());
            // In den Minen zählt, wie viel Himmel zu sehen ist: Unten leuchten die Tiere immer
            if (dev.riftverse.minen.MinenStrom.istMine(tier.level())) {
                hell = Math.max(hell, 1 - tier.level().getBrightness(net.minecraft.world.level.LightLayer.SKY, tier.blockPosition().above()) / 15f);
            }
            float kraft = !immer && tier instanceof LumoraWesen w ? w.leuchtkraft(partial) : 1;
            int g = (int) (255 * (0.22f + 0.78f * hell) * kraft);
            if (g <= 2) return;
            getRenderer().reRender(model, pose, puffer, tier, typ, puffer.getBuffer(typ), partial, 0xF000F0, OverlayTexture.NO_OVERLAY,
                    0xFF000000 | g << 16 | g << 8 | g);
        }
    }
}
