package dev.riftverse.client.weite;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.riftverse.Riftverse;
import dev.riftverse.client.lumora.LumoraTierRenderer;
import dev.riftverse.steppe.Murmeltier;
import dev.riftverse.steppe.Steppenbewohner;
import dev.riftverse.steppe.Wildpferd;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** Renderer der Steppe (Meilenstein 14b): Fellfarben und Sattel der Pferde, Kleidung der Bewohner, Murmeltiere im Bau. */
public class SteppenRenderer<T extends LivingEntity & GeoEntity> extends LumoraTierRenderer<T> {
    private static final ResourceLocation[] MAENTEL = new ResourceLocation[4];

    static {
        for (int i = 0; i < 4; i++) MAENTEL[i] = Riftverse.id("textures/entity/steppenbewohner" + (i == 0 ? "" : "_" + i) + ".png");
    }

    public SteppenRenderer(EntityRendererProvider.Context c, String name, @Nullable String kopf, float schatten, float kind) {
        super(c, name, kopf, schatten, kind);
    }

    @Override
    public ResourceLocation getTextureLocation(T tier) {
        return tier instanceof Steppenbewohner b ? MAENTEL[b.beruf().ordinal()] : super.getTextureLocation(tier);
    }

    @Override
    public void render(T tier, float gier, float partial, PoseStack pose, MultiBufferSource puffer, int licht) {
        if (tier instanceof Murmeltier m && m.imBau()) return;
        super.render(tier, gier, partial, pose, puffer, licht);
    }

    @Override
    public void preRender(PoseStack pose, T tier, BakedGeoModel model, @Nullable MultiBufferSource puffer, @Nullable VertexConsumer buffer,
                          boolean nochmal, float partial, int licht, int overlay, int farbe) {
        if (tier instanceof Wildpferd w) {
            zeigen(model, "sattel", w.isSaddled());
            if (!nochmal && w.leittier()) pose.scale(1.1f, 1.1f, 1.1f);
        } else if (tier instanceof Steppenbewohner b) {
            int a = b.aussehen();
            zeigen(model, "bart", (a & 1) != 0 && (a & 2) == 0);
            zeigen(model, "zoepfe", (a & 2) != 0);
            zeigen(model, "hut_spitz", (a & 4) != 0);
            zeigen(model, "hut_fell", (a & 4) == 0);
        }
        super.preRender(pose, tier, model, puffer, buffer, nochmal, partial, licht, overlay, farbe);
    }

    @Override
    public void actuallyRender(PoseStack pose, T tier, BakedGeoModel model, @Nullable RenderType typ, MultiBufferSource puffer, @Nullable VertexConsumer buffer,
                               boolean nochmal, float partial, int licht, int overlay, int farbe) {
        if (!nochmal && tier instanceof Wildpferd w) farbe = mal(farbe, w.toenung());
        super.actuallyRender(pose, tier, model, typ, puffer, buffer, nochmal, partial, licht, overlay, farbe);
    }

    private static int mal(int a, int b) {
        int r = (a >> 16 & 255) * (b >> 16 & 255) / 255, g = (a >> 8 & 255) * (b >> 8 & 255) / 255, bl = (a & 255) * (b & 255) / 255;
        return a & 0xFF000000 | r << 16 | g << 8 | bl;
    }

    private static void zeigen(BakedGeoModel model, String knochen, boolean ja) {
        model.getBone(knochen).ifPresent(k -> {
            k.setHidden(!ja);
            k.setChildrenHidden(!ja);
        });
    }
}
