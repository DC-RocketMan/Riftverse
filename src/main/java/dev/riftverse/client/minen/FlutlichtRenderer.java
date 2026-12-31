package dev.riftverse.client.minen;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.riftverse.minen.Flutlicht;
import dev.riftverse.minen.StromLicht;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lichtkegel eines Flutlichts: ein nach außen verblassender Trichter, der das Bild nur aufhellt. */
public class FlutlichtRenderer implements BlockEntityRenderer<Flutlicht.Kegel> {
    private static final int SEITEN = 12;
    private static final float R = 1f, G = 0.83f, B = 0.52f;

    public FlutlichtRenderer(BlockEntityRendererProvider.Context c) {
    }

    @Override
    public void render(Flutlicht.Kegel be, float teil, PoseStack pose, MultiBufferSource puffer, int licht, int overlay) {
        if (be.getLevel() == null || !be.getBlockState().getValue(StromLicht.AN)) return;
        double weit = be.weit();
        if (weit < 2) return;
        Vec3 r = Flutlicht.strahl(be.getBlockState());
        Vec3 quer = Math.abs(r.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(-r.z, 0, r.x).normalize(), hoch = r.cross(quer);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        PoseStack.Pose p = pose.last();
        // lightning addiert Farbe und schreibt keine Tiefe: Kegel überlagern sich sauber
        VertexConsumer v = puffer.getBuffer(RenderType.lightning());
        for (float schale : new float[]{1f, 0.55f}) {
            double r0 = 0.42 * schale, r1 = (0.6 + weit * 0.26) * schale;
            float a0 = 0.16f, a1 = 0.0f;
            for (int i = 0; i < SEITEN; i++) {
                Vec3 u = kreis(quer, hoch, i), w = kreis(quer, hoch, i + 1);
                ecke(v, p, r.scale(0.45).add(u.scale(r0)), a0);
                ecke(v, p, r.scale(weit).add(u.scale(r1)), a1);
                ecke(v, p, r.scale(weit).add(w.scale(r1)), a1);
                ecke(v, p, r.scale(0.45).add(w.scale(r0)), a0);
                // Innenseite, damit man den Kegel auch von innen und durch ihn hindurch sieht
                ecke(v, p, r.scale(0.45).add(w.scale(r0)), a0);
                ecke(v, p, r.scale(weit).add(w.scale(r1)), a1);
                ecke(v, p, r.scale(weit).add(u.scale(r1)), a1);
                ecke(v, p, r.scale(0.45).add(u.scale(r0)), a0);
            }
        }
        pose.popPose();
    }

    private static Vec3 kreis(Vec3 a, Vec3 b, int i) {
        double w = i * Math.PI * 2 / SEITEN;
        return a.scale(Math.cos(w)).add(b.scale(Math.sin(w)));
    }

    private static void ecke(VertexConsumer v, PoseStack.Pose p, Vec3 o, float a) {
        v.addVertex(p, (float) o.x, (float) o.y, (float) o.z).setColor(R, G, B, a);
    }

    @Override
    public boolean shouldRenderOffScreen(Flutlicht.Kegel be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(Flutlicht.Kegel be) {
        return be.getBlockState().getValue(StromLicht.AN) ? new AABB(be.getBlockPos()).inflate(Flutlicht.WEITE) : new AABB(be.getBlockPos());
    }
}
