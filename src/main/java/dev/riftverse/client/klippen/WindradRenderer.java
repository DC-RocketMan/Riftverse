package dev.riftverse.client.klippen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.riftverse.Riftverse;
import dev.riftverse.klippen.Klippenwetter;
import dev.riftverse.tech.TechBlock;
import dev.riftverse.tech.WindradBlockEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** Der Rotor des Windrads: drei schmale Flügel, fünf Blöcke Durchmesser. Dreht sich nur, wenn Strom kommt, bei Sturm schneller. */
public class WindradRenderer implements BlockEntityRenderer<WindradBlockEntity> {
    private static final ResourceLocation BILD = Riftverse.id("textures/entity/windrad_rotor.png");
    private final ModelPart rotor;

    public WindradRenderer(BlockEntityRendererProvider.Context c) {
        rotor = c.bakeLayer(KlippenClient.ROTOR);
    }

    static LayerDefinition modell() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition w = m.getRoot();
        w.addOrReplaceChild("nabe", CubeListBuilder.create().texOffs(0, 0).addBox(-3, -3, -3, 6, 6, 5).texOffs(0, 12).addBox(-1.5f, -1.5f, -5, 3, 3, 2), PartPose.ZERO);
        for (int i = 0; i < 3; i++) {
            PartDefinition f = w.addOrReplaceChild("fluegel" + i, CubeListBuilder.create(), PartPose.rotation(0, 0, (float) (i * Math.PI * 2 / 3)));
            // leicht verwunden: außen flacher als innen
            f.addOrReplaceChild("innen", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5f, -20, -0.5f, 5, 18, 1), PartPose.rotation(0, 0.42f, 0));
            f.addOrReplaceChild("aussen", CubeListBuilder.create().texOffs(38, 0).addBox(-2, -38, -0.5f, 4, 18, 1), PartPose.rotation(0, 0.24f, 0));
        }
        return LayerDefinition.create(m, 64, 32);
    }

    @Override
    public void render(WindradBlockEntity be, float teil, PoseStack pose, MultiBufferSource puffer, int licht, int overlay) {
        if (be.getLevel() == null) return;
        Direction vorn = be.getBlockState().getValue(TechBlock.FACING);
        boolean an = be.getBlockState().getValue(TechBlock.ACTIVE);
        float wind = Klippenwetter.wind(be.getLevel());
        // Der Winkel folgt der Uhr der Welt, so drehen sich alle gleich und nichts muss übertragen werden
        double zeit = be.getLevel().getGameTime() % 72000 + teil, tempo = wind > 0.9f ? 11 : wind > 0.5f ? 7 : 4;
        float winkel = an ? (float) ((zeit * tempo + be.getBlockPos().hashCode() * 37L) % 360) : (be.getBlockPos().hashCode() & 7) * 15;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-vorn.toYRot() + 180));
        pose.translate(0, 0, -0.72);
        pose.mulPose(Axis.ZP.rotationDegrees(winkel));
        int hell = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(vorn));
        rotor.render(pose, puffer.getBuffer(RenderType.entityCutoutNoCull(BILD)), hell, overlay);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(WindradBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(3);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
