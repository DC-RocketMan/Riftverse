package dev.riftverse.client.klippen;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.riftverse.Riftverse;
import dev.riftverse.klippen.Klippenwetter;
import dev.riftverse.registry.ModKlippen;
import dev.riftverse.universe.weite.KlippenPlan;
import dev.riftverse.universe.weite.KlippenPlan.Leuchtturm;
import dev.riftverse.universe.weite.Klippenland;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Die Leuchttürme: nachts und im Nebel drehen sich zwei Strahlen, und jedes Feuer sieht man über Kilometer blinken, auch wenn
 * dort keine Chunks geladen sind. Wo die Türme stehen, weiß der Client aus dem Plan der Welt.
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class KlippenLicht {
    /** Eine Umdrehung in Ticks, so weit reichen die Strahlen, so weit sieht man das Feuer. */
    private static final int RUNDE = 160, STRAHL = 110, SICHT = 5200;
    private static final Map<Leuchtturm, Boolean> SICHTBAR = new HashMap<>();
    private static long geprueft;

    private KlippenLicht() {
    }

    /** Wie hell die Feuer brennen: nachts ganz, im Nebel auch am Tag ein wenig. */
    private static float an(ClientLevel l, float teil) {
        float nacht = 1 - Mth.clamp((l.getSkyDarken(teil) - 0.25f) / 0.45f, 0, 1);
        return Math.max(nacht, 0.45f * Klippenwetter.stand(l, teil).nebel());
    }

    @SubscribeEvent
    public static void zeichnen(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel l = mc.level;
        if (!Klippenwetter.klippen(l)) return;
        float teil = e.getPartialTick().getGameTimeDeltaPartialTick(false), an = an(l, teil);
        if (an < 0.02f) return;
        Vec3 k = e.getCamera().getPosition();
        KlippenPlan plan = Klippenwetter.plan(l, e.getCamera().getBlockPosition());
        if (plan == null) return;
        List<Leuchtturm> alle = plan.leuchttuerme();
        pruefen(l, plan, alle, k);

        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vector3f rechts = new Vector3f(1, 0, 0).rotate(e.getCamera().rotation()), hoch = new Vector3f(0, 1, 0).rotate(e.getCamera().rotation());
        float fern = mc.gameRenderer.getDepthFar() * 0.8f, nebel = Klippenwetter.stand(l, teil).nebel();
        double zeit = l.getGameTime() % 72000 + teil;
        for (Leuchtturm t : alle) {
            double dx = t.x() + 0.5 - k.x, dy = t.licht() + 0.5 - k.y, dz = t.z() + 0.5 - k.z, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d > SICHT || !SICHTBAR.getOrDefault(t, false)) continue;
            double dreh = zeit / RUNDE * Math.PI * 2 + (t.seed() & 255);
            if (d < 420) for (int s = 0; s < 2; s++) strahl(b, dx, dy, dz, dreh + s * Math.PI, an * 0.34f * (float) (1 - d / 420));
            // Zeigt ein Strahl gerade her, blitzt das Feuer auf
            double zu = Math.abs(Math.cos(dreh - Math.atan2(-dz, -dx)));
            float blitz = (float) Math.pow(zu, 46), dicht = (float) Math.exp(-d * nebel / 260);
            float hell = an * dicht * (0.22f + 0.78f * blitz);
            if (hell < 0.01f) continue;
            double q = d > fern ? fern / d : 1;
            float gr = (float) ((1.1 + d * 0.0042 * (0.5 + 1.6 * blitz)) * q);
            schein(b, (float) (dx * q), (float) (dy * q), (float) (dz * q), rechts, hoch, gr * 3.4f, hell * 0.30f);
            schein(b, (float) (dx * q), (float) (dy * q), (float) (dz * q), rechts, hoch, gr, hell);
        }
        MeshData netz = b.build();
        if (netz == null) return;
        Matrix4fStack stapel = RenderSystem.getModelViewStack();
        stapel.pushMatrix();
        stapel.identity();
        stapel.mul(e.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(netz);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        stapel.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** Zweimal je Sekunde: Steht der Turm noch, und verdeckt ihn ein Berg, der nur in der Fernsicht da ist? */
    private static void pruefen(ClientLevel l, KlippenPlan plan, List<Leuchtturm> alle, Vec3 k) {
        if (l.getGameTime() - geprueft < 10 && l.getGameTime() >= geprueft && SICHTBAR.size() == alle.size() && SICHTBAR.keySet().containsAll(alle)) return;
        geprueft = l.getGameTime();
        SICHTBAR.clear();
        Klippenland grob = (Klippenland) plan.land().fern();
        for (Leuchtturm t : alle) {
            double dx = t.x() - k.x, dy = t.licht() - k.y, dz = t.z() - k.z, d = Math.sqrt(dx * dx + dz * dz);
            boolean frei = d < SICHT;
            BlockPos p = new BlockPos(t.x(), t.licht(), t.z());
            if (frei && l.hasChunkAt(p)) frei = l.getBlockState(p).is(ModKlippen.LEUCHTFEUER.get());
            for (double s = 140; frei && s < d - 60; s += 40) {
                double q = s / d;
                frei = grob.hoehe(k.x + dx * q, k.z + dz * q) < k.y + dy * q + 3;
            }
            SICHTBAR.put(t, frei);
        }
    }

    /** Ein Strahl aus zwei gekreuzten Flächen, die nach außen breiter und durchsichtig werden. */
    private static void strahl(BufferBuilder b, double x, double y, double z, double w, float a) {
        float c = (float) Math.cos(w), s = (float) Math.sin(w), ex = (float) x + c * STRAHL, ez = (float) z + s * STRAHL, ey = (float) y - 4, r0 = 0.5f, r1 = 7;
        for (int i = 0; i < 2; i++) {
            float qx = i == 0 ? -s : 0, qy = i == 0 ? 0 : 1, qz = i == 0 ? c : 0;
            for (int h = -1; h <= 1; h += 2) {
                // in der Mitte hell, am Rand null
                b.addVertex((float) x, (float) y, (float) z).setColor(1, 0.95f, 0.78f, a);
                b.addVertex((float) x + qx * r0 * h, (float) y + qy * r0 * h, (float) z + qz * r0 * h).setColor(1, 0.95f, 0.78f, 0);
                b.addVertex(ex + qx * r1 * h, ey + qy * r1 * h, ez + qz * r1 * h).setColor(1, 0.95f, 0.78f, 0);
                b.addVertex(ex, ey, ez).setColor(1, 0.95f, 0.78f, 0);
            }
        }
    }

    /** Runder Schein, der zum Betrachter zeigt. */
    private static void schein(BufferBuilder b, float x, float y, float z, Vector3f r, Vector3f h, float gr, float a) {
        final int n = 10;
        for (int i = 0; i < n; i += 2) {
            b.addVertex(x, y, z).setColor(1, 0.94f, 0.76f, Math.min(1, a));
            for (int j = 0; j < 3; j++) {
                double w = (i + j) * Math.PI * 2 / n;
                float c = (float) Math.cos(w) * gr, s = (float) Math.sin(w) * gr;
                b.addVertex(x + r.x * c + h.x * s, y + r.y * c + h.y * s, z + r.z * c + h.z * s).setColor(1, 0.94f, 0.76f, 0);
            }
        }
    }
}
