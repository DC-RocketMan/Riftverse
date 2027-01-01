package dev.riftverse.client.weiss;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.riftverse.Riftverse;
import dev.riftverse.registry.ModHimmel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Fußspuren im Weiß (M14-11): Jeder Schritt bleibt ein paar Minuten zu sehen. Ganz selten kreuzt man eine Spur, die von
 * niemandem ist. Sie kommt von weit her, läuft quer über den eigenen Weg und hört dann einfach auf.
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class Fussspuren {
    private static final ResourceLocation BILD = Riftverse.id("textures/environment/fussspur.png");
    private static final int DAUER = 4200, VERBLASSEN = 1400, HOECHSTENS = 3000;
    private static final double SCHRITT = 0.82, FUSS = 0.15;
    /** Frühestens nach so vielen eigenen Schritten eine fremde Spur, danach mit dieser Chance je Schritt. */
    private static final int RUHE = 500, CHANCE = 1100;

    private record Spur(double x, double y, double z, float richtung, boolean links, long seit) {
    }

    private static final class Gang {
        Vec3 zuletzt;
        boolean links;
    }

    private static final Deque<Spur> SPUREN = new ArrayDeque<>();
    private static final Map<UUID, Gang> GAENGE = new HashMap<>();
    private static final RandomSource R = RandomSource.create();
    private static int schritte;

    private Fussspuren() {
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (!WeisseStille.weiss(level)) {
            if (!GAENGE.isEmpty() || !SPUREN.isEmpty()) {
                SPUREN.clear();
                GAENGE.clear();
                schritte = 0;
            }
            return;
        }
        if (mc.isPaused()) return;
        long jetzt = level.getGameTime();
        while (!SPUREN.isEmpty() && (jetzt - SPUREN.peekFirst().seit > DAUER || SPUREN.size() > HOECHSTENS)) SPUREN.pollFirst();
        for (Player p : level.players()) {
            if (p.isSpectator() || p.isInvisible()) continue;
            Gang g = GAENGE.computeIfAbsent(p.getUUID(), u -> new Gang());
            if (!p.onGround() || p.isPassenger() || !level.getBlockState(BlockPos.containing(p.getX(), p.getY() - 0.2, p.getZ())).is(ModHimmel.LEERGRUND.get())) {
                g.zuletzt = null;
                continue;
            }
            Vec3 ort = p.position();
            if (g.zuletzt == null) {
                g.zuletzt = ort;
                continue;
            }
            Vec3 weg = ort.subtract(g.zuletzt).multiply(1, 0, 1);
            if (weg.lengthSqr() < SCHRITT * SCHRITT) continue;
            g.zuletzt = ort;
            g.links = !g.links;
            setzen(ort, weg.normalize(), g.links, jetzt);
            if (p == mc.player && ++schritte > RUHE && R.nextInt(CHANCE) == 0) {
                schritte = 0;
                fremd(ort, weg.normalize(), jetzt);
            }
        }
    }

    private static void setzen(Vec3 ort, Vec3 weg, boolean links, long seit) {
        double s = links ? 1 : -1;
        SPUREN.addLast(new Spur(ort.x + weg.z * FUSS * s, ort.y, ort.z - weg.x * FUSS * s, (float) Math.atan2(weg.x, weg.z), links, seit));
    }

    /** Legt eine fremde Spur quer über den Weg. Auch für das Fotostudio. */
    public static void fremd(Vec3 ort, Vec3 weg, long jetzt) {
        Vec3 treffpunkt = ort.add(weg.scale(18 + R.nextInt(10)));
        double seite = R.nextBoolean() ? 1 : -1, w = Math.atan2(weg.x, weg.z) + seite * (1.1 + R.nextDouble() * 0.7);
        int vorher = 62 + R.nextInt(20), nachher = 4 + R.nextInt(9);
        Vec3 r = new Vec3(Math.sin(w), 0, Math.cos(w)), p = treffpunkt.subtract(r.scale(vorher * 0.9));
        for (int i = 0; i < vorher + nachher; i++) {
            // sie schlurft ein wenig und wird vor dem Ende langsamer
            w += (R.nextDouble() - 0.5) * 0.10;
            r = new Vec3(Math.sin(w), 0, Math.cos(w));
            p = p.add(r.scale(i > vorher + nachher - 5 ? 0.45 : 0.9));
            setzen(p, r, i % 2 == 0, jetzt);
        }
    }

    @SubscribeEvent
    public static void zeichnen(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || SPUREN.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (!WeisseStille.weiss(level)) return;
        Vec3 k = event.getCamera().getPosition();
        long jetzt = level.getGameTime();
        Matrix4fStack stapel = RenderSystem.getModelViewStack();
        stapel.pushMatrix();
        stapel.identity();
        stapel.mul(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BILD);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Matrix4f m = new Matrix4f();
        for (Spur s : SPUREN) {
            double dx = s.x - k.x, dy = s.y - k.y + 0.012, dz = s.z - k.z, d = Math.sqrt(dx * dx + dz * dz);
            float a = Mth.clamp((DAUER - (jetzt - s.seit)) / (float) VERBLASSEN, 0, 1) * (float) Mth.clamp((120 - d) / 70, 0, 1);
            if (a < 0.03f) continue;
            float sin = Mth.sin(s.richtung) * 0.30f, cos = Mth.cos(s.richtung) * 0.30f, u = s.links ? 0 : 0.5f;
            // vorn im Bild (v = 0) zeigt in Laufrichtung
            ecke(b, m, dx + sin + cos, dy, dz + cos - sin, u, 0, a);
            ecke(b, m, dx - sin + cos, dy, dz - cos - sin, u, 1, a);
            ecke(b, m, dx - sin - cos, dy, dz - cos + sin, u + 0.5f, 1, a);
            ecke(b, m, dx + sin - cos, dy, dz + cos + sin, u + 0.5f, 0, a);
        }
        MeshData netz = b.build();
        if (netz != null) BufferUploader.drawWithShader(netz);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        stapel.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    private static void ecke(BufferBuilder b, Matrix4f m, double x, double y, double z, float u, float v, float a) {
        b.addVertex(m, (float) x, (float) y, (float) z).setUv(u, v).setColor(1f, 1f, 1f, a);
    }
}
