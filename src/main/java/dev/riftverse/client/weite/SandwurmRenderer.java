package dev.riftverse.client.weite;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.riftverse.Riftverse;
import dev.riftverse.wueste.Sand;
import dev.riftverse.wueste.Sandwurm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Zeichnet den Sandwurm (M14-27): ein Rohr aus überlappenden Ringen entlang seiner Spur, vorn sechs Lippen und ein Schlund
 * voller Zähne. Steckt er im Boden, hebt er den Sand über sich an: Die Blöcke der Oberfläche werden ein Stück höher noch
 * einmal gezeichnet, die Welt selbst bleibt dabei unverändert.
 */
public class SandwurmRenderer extends EntityRenderer<Sandwurm> {
    private static final ResourceLocation HAUT = Riftverse.id("textures/entity/sandwurm.png"), SCHLUND = Riftverse.id("textures/entity/sandwurm_schlund.png");
    private static final int SEITEN = 12, LIPPEN = 6;
    private static final double RING = 1.8;

    public SandwurmRenderer(EntityRendererProvider.Context c) {
        super(c);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(Sandwurm w) {
        return HAUT;
    }

    @Override
    public boolean shouldRender(Sandwurm w, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        return w.shouldRenderAtSqrDistance(w.distanceToSqr(x, y, z));
    }

    /** Halbe Dicke an dieser Stelle hinter dem Kopf: vorn etwas schlanker, hinten spitz. */
    private static double dick(double s) {
        double k = 0.86 + 0.14 * Math.min(1, s / 7), e = Mth.clamp((Sandwurm.LANG - s) / 22, 0, 1);
        return Sandwurm.DICK * k * Math.pow(e, 0.7);
    }

    @Override
    public void render(Sandwurm w, float gier, float partial, PoseStack pose, MultiBufferSource puffer, int licht) {
        Level l = w.level();
        Vec3 o = w.getPosition(partial);
        pose.pushPose();
        pose.translate(-o.x, -o.y, -o.z);   // ab hier Weltkoordinaten
        welle(w, l, partial, pose, puffer);
        koerper(w, l, partial, pose, puffer);
        pose.popPose();
        super.render(w, gier, partial, pose, puffer, licht);
    }

    // ------------------------------------------------------------------ Körper

    private void koerper(Sandwurm w, Level l, float partial, PoseStack pose, MultiBufferSource puffer) {
        int n = (int) (Sandwurm.LANG / RING);
        Vec3[] p = new Vec3[n + 2], t = new Vec3[n + 2], a = new Vec3[n + 2], b = new Vec3[n + 2];
        boolean[] sicht = new boolean[n + 2];
        for (int i = 0; i < p.length; i++) p[i] = w.punkt(i * RING, partial);
        Vec3 quer = null;
        boolean irgendwas = false;
        for (int i = 0; i < p.length; i++) {
            Vec3 d = p[Math.max(0, i - 1)].subtract(p[Math.min(p.length - 1, i + 1)]);
            t[i] = d.lengthSqr() < 1e-6 ? i > 0 ? t[i - 1] : Vec3.directionFromRotation(0, w.getYRot()) : d.normalize();
            if (quer == null) quer = Math.abs(t[i].y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            // mitgeführt, damit sich die Ringe nicht verdrehen
            quer = quer.subtract(t[i].scale(quer.dot(t[i])));
            quer = quer.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : quer.normalize();
            a[i] = quer;
            b[i] = t[i].cross(quer);
            sicht[i] = p[i].y + Sandwurm.DICK + 1 > Sand.oben(l, p[i].x, p[i].z);
            irgendwas |= sicht[i];
        }
        if (!irgendwas) return;
        VertexConsumer v = puffer.getBuffer(RenderType.entityCutoutNoCull(HAUT));
        PoseStack.Pose m = pose.last();
        int overlay = OverlayTexture.pack(0, OverlayTexture.v(w.hurtTime > 0));
        int hell = licht(l, p[0]);
        for (int i = 0; i < n; i++) {
            if (!sicht[i] && !sicht[i + 1]) continue;
            hell = licht(l, p[i]);
            double s = i * RING, r0 = dick(s) * 1.05, r1 = dick(s + RING) * 0.90, r2 = dick(s + RING) * 1.05;
            for (int k = 0; k < SEITEN; k++) {
                double w0 = k * Math.PI * 2 / SEITEN, w1 = (k + 1) * Math.PI * 2 / SEITEN;
                float u0 = (k % 4) / 4f, u1 = u0 + 0.25f;
                Vec3 n0 = a[i].scale(Math.cos(w0)).add(b[i].scale(Math.sin(w0))), n1 = a[i].scale(Math.cos(w1)).add(b[i].scale(Math.sin(w1)));
                Vec3 q0 = a[i + 1].scale(Math.cos(w0)).add(b[i + 1].scale(Math.sin(w0))), q1 = a[i + 1].scale(Math.cos(w1)).add(b[i + 1].scale(Math.sin(w1)));
                // die Platte, nach hinten schmaler, und die Stufe zum nächsten Ring
                viereck(v, m, p[i].add(n0.scale(r0)), p[i].add(n1.scale(r0)), p[i + 1].add(q1.scale(r1)), p[i + 1].add(q0.scale(r1)),
                        u0, 0, u1, 0.8f, n0.add(n1).normalize(), hell, overlay, 255);
                viereck(v, m, p[i + 1].add(q0.scale(r1)), p[i + 1].add(q1.scale(r1)), p[i + 1].add(q1.scale(r2)), p[i + 1].add(q0.scale(r2)),
                        u0, 0.8f, u1, 1, t[i], hell, overlay, 190);
            }
        }
        if (sicht[0]) maul(w, partial, p[0], t[0], a[0], b[0], m, puffer, licht(l, p[0]), overlay);
    }

    private static int licht(Level l, Vec3 p) {
        // Im Krater selbst wäre es stockdunkel; gezählt wird das Licht über dem Sand
        BlockPos q = BlockPos.containing(p.x, Math.max(p.y, Sand.oben(l, p.x, p.z) + 0.5), p.z);
        return LevelRenderer.getLightColor(l, q);
    }

    private void maul(Sandwurm w, float partial, Vec3 o, Vec3 vor, Vec3 a, Vec3 b, PoseStack.Pose m, MultiBufferSource puffer, int licht, int overlay) {
        float auf = w.maul(partial);
        double r = dick(0) * 1.05;
        // Schlund: nach hinten enger, darin drei Kränze Zähne
        VertexConsumer v = puffer.getBuffer(RenderType.entityCutoutNoCull(SCHLUND));
        double[] tief = {0, 1.3, 2.9, 5.2}, weit = {0.97, 0.86, 0.66, 0.3};
        for (int i = 0; i < 3; i++) for (int k = 0; k < SEITEN; k++) {
            Vec3 n0 = ring(a, b, k, SEITEN), n1 = ring(a, b, k + 1, SEITEN);
            int dunkel = 235 - i * 75;
            float u = (k % 2) / 2f;
            viereck(v, m, o.subtract(vor.scale(tief[i])).add(n0.scale(r * weit[i])), o.subtract(vor.scale(tief[i])).add(n1.scale(r * weit[i])),
                    o.subtract(vor.scale(tief[i + 1])).add(n1.scale(r * weit[i + 1])), o.subtract(vor.scale(tief[i + 1])).add(n0.scale(r * weit[i + 1])),
                    u, 0, u + 0.5f, 0.5f, n0.scale(-1), licht, overlay, dunkel);
        }
        for (int i = 0; i < 3; i++) {
            int zahl = 18 - i * 4;
            double tz = 0.35 + i * 1.15, rz = r * (0.95 - 0.1 * i), lang = 1.35 - 0.2 * i;
            for (int k = 0; k < zahl; k++) {
                double mitte = k + (i % 2) * 0.5;
                Vec3 n0 = ring(a, b, mitte - 0.34, zahl), n1 = ring(a, b, mitte + 0.34, zahl), nm = ring(a, b, mitte, zahl);
                Vec3 fuss = o.subtract(vor.scale(tz)), spitze = fuss.add(nm.scale(rz - lang * 0.95)).subtract(vor.scale(0.55 * lang - 0.5 * auf));
                viereck(v, m, fuss.add(n0.scale(rz)), fuss.add(n1.scale(rz)), spitze, spitze, 0, 0.5f, 0.5f, 1, vor, licht, overlay, 255 - i * 45);
            }
        }
        // Lippen: sechs Dreiecke, die sich wie eine Blüte öffnen
        double winkel = Mth.lerp(auf, -0.30, 1.18), lang = r * 1.16;
        for (int k = 0; k < LIPPEN; k++) {
            Vec3 n0 = ring(a, b, k + 0.02, LIPPEN), n1 = ring(a, b, k + 0.98, LIPPEN), nm = ring(a, b, k + 0.5, LIPPEN);
            Vec3 richtung = vor.scale(Math.cos(winkel)).add(nm.scale(Math.sin(winkel) - Math.cos(winkel) * 0.72));
            Vec3 aussen = nm.scale(Math.cos(winkel)).subtract(vor.scale(Math.sin(winkel)));
            Vec3 f0 = o.add(n0.scale(r)), f1 = o.add(n1.scale(r)), fm = o.add(nm.scale(r));
            Vec3 mitte0 = f0.lerp(fm, 0.16).add(richtung.scale(lang * 0.5)).add(nm.scale(0.25 * (1 - auf))), mitte1 = f1.lerp(fm, 0.16).add(richtung.scale(lang * 0.5)).add(nm.scale(0.25 * (1 - auf)));
            Vec3 s0 = f0.lerp(fm, 0.86).add(richtung.scale(lang)), s1 = f1.lerp(fm, 0.86).add(richtung.scale(lang));
            Vec3 dick = aussen.scale(0.2);
            VertexConsumer h = puffer.getBuffer(RenderType.entityCutoutNoCull(HAUT));
            viereck(h, m, f0.add(dick), f1.add(dick), mitte1.add(dick), mitte0.add(dick), 0, 0, 1, 0.8f, aussen, licht, overlay, 255);
            viereck(h, m, mitte0.add(dick), mitte1.add(dick), s1, s0, 0, 0, 1, 0.8f, aussen, licht, overlay, 235);
            VertexConsumer i = puffer.getBuffer(RenderType.entityCutoutNoCull(SCHLUND));
            Vec3 innen = aussen.scale(-1);
            viereck(i, m, f0, f1, mitte1, mitte0, 0, 0, 1, 0.5f, innen, licht, overlay, 250);
            viereck(i, m, mitte0, mitte1, s1, s0, 0, 0, 1, 0.5f, innen, licht, overlay, 220);
            // Zähne auf der Innenseite
            for (int z = 0; z < 5; z++) {
                double q = (z + 0.5) / 5;
                for (int reihe = 0; reihe < 2; reihe++) {
                    Vec3 za = (reihe == 0 ? f0.lerp(mitte0, 0.55) : mitte0.lerp(s0, 0.3)), zb = (reihe == 0 ? f1.lerp(mitte1, 0.55) : mitte1.lerp(s1, 0.3));
                    Vec3 z0 = za.lerp(zb, q - 0.07), z1 = za.lerp(zb, q + 0.07), sp = za.lerp(zb, q).add(innen.scale(0.85 - 0.2 * reihe)).subtract(vor.scale(0.25));
                    viereck(i, m, z0, z1, sp, sp, 0, 0.5f, 0.5f, 1, innen, licht, overlay, 255);
                }
            }
        }
    }

    private static Vec3 ring(Vec3 a, Vec3 b, double k, int n) {
        double w = k * Math.PI * 2 / n;
        return a.scale(Math.cos(w)).add(b.scale(Math.sin(w)));
    }

    private static void viereck(VertexConsumer v, PoseStack.Pose m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float v0, float u1, float v1, Vec3 n, int licht, int overlay, int hell) {
        ecke(v, m, a, u0, v0, n, licht, overlay, hell);
        ecke(v, m, b, u1, v0, n, licht, overlay, hell);
        ecke(v, m, c, u1, v1, n, licht, overlay, hell);
        ecke(v, m, d, u0, v1, n, licht, overlay, hell);
    }

    private static void ecke(VertexConsumer v, PoseStack.Pose m, Vec3 p, float u, float w, Vec3 n, int licht, int overlay, int hell) {
        v.addVertex(m, (float) p.x, (float) p.y, (float) p.z).setColor(hell, hell, hell, 255).setUv(u, w).setOverlay(overlay).setLight(licht)
                .setNormal(m, (float) n.x, (float) n.y, (float) n.z);
    }

    // ------------------------------------------------------------------ Welle im Sand

    private void welle(Sandwurm w, Level l, float partial, PoseStack pose, MultiBufferSource puffer) {
        Map<Long, Double> hoch = new HashMap<>();
        if (w.zustand() == Sandwurm.WELLE || w.zustand() == Sandwurm.GEHT) {
            for (double s = -3; s < 34; s += 1.5) {
                Vec3 p = s < 0 ? w.punkt(0, partial).add(w.punkt(0, partial).subtract(w.punkt(2, partial)).normalize().scale(-s)) : w.punkt(s, partial);
                double tief = Sand.oben(l, p.x, p.z) - p.y;
                // vorn steil, hinten flach auslaufend; taucht er tiefer, sinkt auch die Welle
                double k = (s < 2 ? Mth.clamp((s + 3) / 5, 0, 1) : Math.pow(1 - (s - 2) / 32, 1.3)) * Mth.clamp((Sandwurm.TIEFE + 3 - tief) / 3, 0, 1);
                stempel(hoch, p, 2.35 * k, s < 4 ? 2.3 : 2.3 + s * 0.02);
            }
        }
        float b = w.brodeln(partial);
        if (b > 0.03f) {
            Vec3 p = w.getPosition(partial);
            double zeit = w.tickCount + partial;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 5.8) continue;
                int x = Mth.floor(p.x) + dx, z = Mth.floor(p.z) + dz;
                double h = b * (1 - d / 6.5) * (0.35 + 0.35 * Math.sin(zeit * 0.9 + x * 2.1 + z * 3.7) + 0.22 * Math.sin(zeit * 1.7 + x * 5.3));
                if (h > 0.04) hoch.merge(BlockPos.asLong(x, 0, z), h, Math::max);
            }
        }
        if (hoch.isEmpty()) return;
        var bloecke = Minecraft.getInstance().getBlockRenderer();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (Map.Entry<Long, Double> e : hoch.entrySet()) {
            double h = e.getValue();
            if (h < 0.1) continue;
            int x = BlockPos.getX(e.getKey()), z = BlockPos.getZ(e.getKey()), y = Sand.oben(l, x, z) - 1;
            BlockState s = l.getBlockState(q.set(x, y, z));
            if (!s.is(BlockTags.SAND)) continue;
            int licht = LevelRenderer.getLightColor(l, q.set(x, y + 1 + (int) Math.ceil(h), z));
            for (double stufe = h; stufe > 0; stufe -= 1) {
                pose.pushPose();
                pose.translate(x, y + stufe, z);
                bloecke.renderSingleBlock(s, pose, puffer, licht, OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
                pose.popPose();
            }
        }
    }

    private static void stempel(Map<Long, Double> hoch, Vec3 p, double h, double breit) {
        if (h < 0.08) return;
        int r = Mth.ceil(breit * 2);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int x = Mth.floor(p.x) + dx, z = Mth.floor(p.z) + dz;
            double ox = x + 0.5 - p.x, oz = z + 0.5 - p.z, v = h * Math.exp(-(ox * ox + oz * oz) / (2 * breit * breit * 0.62));
            if (v > 0.1) hoch.merge(BlockPos.asLong(x, 0, z), v, Math::max);
        }
    }
}
