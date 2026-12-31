package dev.riftverse.client.minen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.riftverse.minen.Seilrolle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet Stahlseile als dünne, leicht durchhängende Bänder (zwei gekreuzte Streifen, von jeder Seite sichtbar). */
public class SeilRenderer implements BlockEntityRenderer<Seilrolle.Rolle> {
    private static final float DICK = 0.055f;

    public SeilRenderer(BlockEntityRendererProvider.Context c) {
    }

    @Override
    public void render(Seilrolle.Rolle be, float teil, PoseStack pose, MultiBufferSource puffer, int licht, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        VertexConsumer v = puffer.getBuffer(RenderType.leash());
        for (Seilrolle.Seil s : be.seile()) {
            Vec3 ziel = new Vec3(s.dx(), s.dy(), s.dz());
            double lang = ziel.length();
            int n = Math.max(6, Math.min(40, (int) (lang / 2)));
            Vec3 quer = new Vec3(-s.dz(), 0, s.dx());
            quer = quer.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : quer.normalize();
            BlockPos a = be.getBlockPos(), b = a.offset(s.dx(), s.dy(), s.dz());
            int la = helligkeit(level, a.above()), lb = helligkeit(level, b.above());
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            PoseStack.Pose p = pose.last();
            // leash ist ein Dreiecksstreifen: erst der senkrechte, dann der waagrechte, mit entarteten Punkten verbunden
            streifen(v, p, ziel, s.hang(), n, new Vec3(0, DICK, 0), la, lb);
            streifen(v, p, ziel, s.hang(), n, quer.scale(DICK), la, lb);
            pose.popPose();
        }
    }

    private static int helligkeit(Level l, BlockPos p) {
        return LightTexture.pack(l.getBrightness(LightLayer.BLOCK, p), l.getBrightness(LightLayer.SKY, p));
    }

    private static void streifen(VertexConsumer v, PoseStack.Pose p, Vec3 ziel, float hang, int n, Vec3 breit, int la, int lb) {
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            Vec3 m = ziel.scale(t).add(0, -hang * 4 * t * (1 - t), 0);
            float g = i % 2 == 0 ? 0.20f : 0.15f;
            int l = t < 0.5 ? la : lb;
            if (i == 0) punkt(v, p, m.add(breit), g, l);
            punkt(v, p, m.add(breit), g, l);
            punkt(v, p, m.subtract(breit), g, l);
            if (i == n) punkt(v, p, m.subtract(breit), g, l);
        }
    }

    private static void punkt(VertexConsumer v, PoseStack.Pose p, Vec3 o, float g, int licht) {
        v.addVertex(p, (float) o.x, (float) o.y, (float) o.z).setColor(g * 1.15f, g, g * 0.9f, 1f).setLight(licht);
    }

    @Override
    public boolean shouldRenderOffScreen(Seilrolle.Rolle be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(Seilrolle.Rolle be) {
        AABB b = new AABB(be.getBlockPos());
        for (Seilrolle.Seil s : be.seile()) b = b.minmax(new AABB(be.getBlockPos().offset(s.dx(), s.dy() - (int) Math.ceil(s.hang()), s.dz()))).minmax(new AABB(be.getBlockPos().offset(s.dx(), s.dy(), s.dz())));
        return b;
    }
}
