package dev.riftverse.client.weite;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.riftverse.Riftverse;
import dev.riftverse.client.himmel.HimmelClient;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.wueste.HitzePayload;
import dev.riftverse.wueste.Sandsturm;
import dev.riftverse.wueste.Sandwurm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;

/**
 * Was man in der Doppelsonnen-Wüste sieht und hört (M14-24 bis M14-27): zwei Schatten, die Wand des Sandsturms, Sand in der
 * Luft, flimmernde Hitze und die Dunkelheit im Bauch des Sandwurms.
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class WuestenHimmel {
    private static final ResourceLocation WAND = Riftverse.id("textures/environment/sandwand.png"), SCHATTEN = Riftverse.id("textures/environment/sonnenschatten.png"),
            BAUCH = Riftverse.id("textures/environment/wurmbauch.png");
    private static final float[] SAND = {0.80f, 0.58f, 0.34f};
    @Nullable
    private static Wind wind;

    private WuestenHimmel() {
    }

    @Nullable
    private static ClientLevel wueste() {
        ClientLevel l = Minecraft.getInstance().level;
        return l != null && Sandsturm.wueste(l) ? l : null;
    }

    private static double sturmzeit(ClientLevel l, Vec3 wo, float partial) {
        return Sandsturm.zeit(l, wo.x, wo.z, l.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT) ? partial : 0);
    }

    /** Woher der Wind weht, passend zu den Dünen. */
    private static double windrichtung(ClientLevel l, Vec3 wo) {
        UniverseId id = Multiverse.at(l, BlockPos.containing(wo));
        return id != null && UniverseProfile.get(id).gelaende instanceof GenomGelaende g ? g.wind() : 0;
    }

    private static float hell(ClientLevel l) {
        return 0.16f + 0.84f * Mth.clamp((l.getSkyDarken(1) - 0.2f) / 0.8f, 0, 1);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        ClientLevel l = wueste();
        HitzePayload.clientTick(l != null);
        if (l == null || mc.player == null) return;
        double t = sturmzeit(l, mc.player.position(), 0);
        if (t >= 0 && (wind == null || wind.isStopped())) mc.getSoundManager().play(wind = new Wind());
    }

    /** Wind, der mit der Wand lauter wird. */
    private static final class Wind extends AbstractTickableSoundInstance {
        Wind() {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.01f;
            pitch = 0.6f;
            relative = true;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            ClientLevel l = wueste();
            double t = l == null || mc.player == null ? -1 : sturmzeit(l, mc.player.position(), 0);
            if (t < 0) {
                stop();
                return;
            }
            float soll = t < Sandsturm.KOMMT ? 0.35f * (1 - Sandsturm.abstand(t) / Sandsturm.WEIT) : 0.75f * Sandsturm.staerke(t);
            if (!l.canSeeSky(mc.player.blockPosition().above())) soll *= 0.45f;
            volume += (Math.max(0.01f, soll) - volume) * 0.05f;
            pitch = 0.55f + 0.1f * Mth.sin(l.getGameTime() * 0.05f);
        }
    }

    // ------------------------------------------------------------------ Nebel

    private static float nebel(ClientLevel l, ViewportEvent e) {
        Vec3 k = e.getCamera().getPosition();
        float s = Sandsturm.staerke(sturmzeit(l, k, (float) e.getPartialTick()));
        // Unter der Erde und im Schatten eines Felsens ist die Luft klarer
        int himmel = l.getBrightness(net.minecraft.world.level.LightLayer.SKY, BlockPos.containing(k));
        return s * (0.25f + 0.75f * himmel / 15f);
    }

    @SubscribeEvent
    public static void farbe(ViewportEvent.ComputeFogColor e) {
        ClientLevel l = wueste();
        if (l == null || e.getCamera().getFluidInCamera() != FogType.NONE) return;
        float s = nebel(l, e), h = hell(l);
        if (s <= 0) return;
        e.setRed(Mth.lerp(s, e.getRed(), SAND[0] * h));
        e.setGreen(Mth.lerp(s, e.getGreen(), SAND[1] * h));
        e.setBlue(Mth.lerp(s, e.getBlue(), SAND[2] * h));
    }

    @SubscribeEvent
    public static void sicht(ViewportEvent.RenderFog e) {
        ClientLevel l = wueste();
        if (l == null || e.getType() != FogType.NONE) return;
        float s = nebel(l, e);
        if (s <= 0) return;
        float k = (float) Math.pow(s, 0.35);
        e.setNearPlaneDistance(Mth.lerp(k, e.getNearPlaneDistance(), -2));
        e.setFarPlaneDistance(Mth.lerp(k, e.getFarPlaneDistance(), 21));
        e.setCanceled(true);
    }

    // ------------------------------------------------------------------ Wand und fliegender Sand

    @SubscribeEvent
    public static void zeichnen(RenderLevelStageEvent e) {
        ClientLevel l = wueste();
        if (l == null) return;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            schatten(l, e, partial);
            return;
        }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER) return;
        Vec3 k = e.getCamera().getPosition();
        double t = sturmzeit(l, k, partial);
        if (t < 0) return;
        Matrix4fStack stapel = RenderSystem.getModelViewStack();
        stapel.pushMatrix();
        stapel.identity();
        stapel.mul(e.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        double w = windrichtung(l, k), zeit = l.getGameTime() % 100_000 + partial;
        if (t < Sandsturm.KOMMT + 60) wand(l, k, w, Sandsturm.abstand(t), zeit, (float) Mth.clamp(t / 160, 0, 1) * (float) Mth.clamp((Sandsturm.KOMMT + 60 - t) / 90, 0, 1));
        float s = Sandsturm.staerke(t);
        if (s > 0.02f) koerner(l, k, w, zeit, s);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        stapel.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** Die Wand: vier Vorhänge aus wallendem Sand hintereinander, die vordersten unten, die hintersten bis weit in den Himmel. */
    private static void wand(ClientLevel l, Vec3 k, double w, float abstand, double zeit, float deckung) {
        float h = hell(l), fern = Minecraft.getInstance().gameRenderer.getRenderDistance() * 0.97f;
        double boden = l.getSeaLevel() - 20 - k.y;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, WAND);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int teile = 28;
        for (int s = 3; s >= 0; s--) {
            double d = Math.min(fern, abstand + 3 + s * 13), gross = d / Math.max(1, abstand + 3 + s * 13);
            float hoch = (float) ((74 + s * 27) * gross), dunkel = h * (0.72f + 0.1f * s);
            double zug = zeit * (0.0004 + 0.0002 * s) * (s % 2 == 0 ? 1 : -1);
            // ein weiter Bogen um den Betrachter, an den Seiten dünner und niedriger; jeder Vorhang endet woanders
            double weit = 3.8 - s * 0.34, schief = (s % 2 - 0.5) * 0.18;
            for (int i = 0; i < teile; i++) {
                double w0 = w + schief + (i / (double) teile - 0.5) * weit, w1 = w + schief + ((i + 1) / (double) teile - 0.5) * weit;
                float e0 = rand(i / (float) teile), e1 = rand((i + 1) / (float) teile), a0 = e0 * deckung, a1 = e1 * deckung;
                float u0 = (float) (i * 0.085 + zug + s * 0.37), u1 = u0 + 0.085f;
                float x0 = (float) (Math.cos(w0) * d), z0 = (float) (Math.sin(w0) * d), x1 = (float) (Math.cos(w1) * d), z1 = (float) (Math.sin(w1) * d), y0 = (float) (boden * gross);
                float r = SAND[0] * dunkel, g = SAND[1] * dunkel, bl = SAND[2] * dunkel;
                b.addVertex(x0, y0 + (hoch + 40) * (0.5f + 0.5f * e0), z0).setUv(u0, 0).setColor(r, g, bl, a0);
                b.addVertex(x0, y0, z0).setUv(u0, 1).setColor(r, g, bl, a0);
                b.addVertex(x1, y0, z1).setUv(u1, 1).setColor(r, g, bl, a1);
                b.addVertex(x1, y0 + (hoch + 40) * (0.5f + 0.5f * e1), z1).setUv(u1, 0).setColor(r, g, bl, a1);
            }
        }
        MeshData netz = b.build();
        if (netz != null) BufferUploader.drawWithShader(netz);
    }

    private static float rand(float u) {
        return Mth.clamp(Math.min(u, 1 - u) * 3.4f, 0, 1);
    }

    /** Sandkörner, die waagerecht vorbeischießen. */
    private static void koerner(ClientLevel l, Vec3 k, double w, double zeit, float staerke) {
        float h = hell(l);
        double wx = -Math.cos(w), wz = -Math.sin(w), box = 22;
        Vector3f blick = new Vector3f();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int zahl = (int) (620 * staerke);
        boolean frei = l.canSeeSky(BlockPos.containing(k));
        if (!frei) zahl /= 6;
        for (int i = 0; i < zahl; i++) {
            double a = zufall(i, 1), c = zufall(i, 2), y = zufall(i, 3), tempo = 0.55 + 0.5 * zufall(i, 4);
            double x = rest(a * box + wx * tempo * zeit - k.x, box), z = rest(c * box + wz * tempo * zeit - k.z, box);
            double q = rest(y * box - 0.05 * zeit + 0.9 * Math.sin(zeit * 0.07 + i) - k.y, box) * 0.7;
            float lang = (float) (0.35 + 0.5 * zufall(i, 5)), dick = 0.016f + 0.022f * (float) zufall(i, 6);
            float d = (float) Math.sqrt(x * x + q * q + z * z), da = Mth.clamp((float) (1 - d / (box * 0.5)), 0, 1) * staerke * 0.85f * Mth.clamp(d - 0.4f, 0, 1);
            if (da < 0.04f) continue;
            float t = h * (0.75f + 0.4f * (float) zufall(i, 7)), r = Math.min(1, 0.92f * t), g = Math.min(1, 0.70f * t), bl = 0.44f * t;
            // quer zur Flugrichtung und zum Auge
            blick.set((float) x, (float) q, (float) z).cross((float) wx, 0, (float) wz).normalize().mul(dick);
            float ex = (float) (wx * lang), ez = (float) (wz * lang);
            b.addVertex((float) x + blick.x, (float) q + blick.y, (float) z + blick.z).setColor(r, g, bl, da);
            b.addVertex((float) x - blick.x, (float) q - blick.y, (float) z - blick.z).setColor(r, g, bl, da);
            b.addVertex((float) x - blick.x + ex, (float) q - blick.y, (float) z - blick.z + ez).setColor(r, g, bl, 0);
            b.addVertex((float) x + blick.x + ex, (float) q + blick.y, (float) z + blick.z + ez).setColor(r, g, bl, 0);
        }
        MeshData netz = b.build();
        if (netz != null) BufferUploader.drawWithShader(netz);
    }

    private static double zufall(int i, int k) {
        double v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453;
        return v - Math.floor(v);
    }

    private static double rest(double v, double box) {
        return v - Math.floor(v / box) * box - box / 2;
    }

    // ------------------------------------------------------------------ Zwei Schatten (M14-24)

    private static void schatten(ClientLevel l, RenderLevelStageEvent e, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.options.entityShadows().get()) return;
        Vec3 k = e.getCamera().getPosition();
        float weg = 1 - Sandsturm.staerke(sturmzeit(l, k, partial));
        if (weg < 0.05f) return;
        float[] a = HimmelClient.blick(l, BlockPos.containing(k), "sonne"), b = HimmelClient.blick(l, BlockPos.containing(k), "sonne2");
        if (a == null || b == null) return;
        MultiBufferSource.BufferSource puffer = mc.renderBuffers().bufferSource();
        RenderType typ = RenderType.entityShadow(SCHATTEN);
        VertexConsumer v = puffer.getBuffer(typ);
        PoseStack ps = new PoseStack();
        for (Entity w : l.entitiesForRendering()) {
            if (!(w instanceof LivingEntity t) || w instanceof Sandwurm || w.isInvisible() || w.isSpectator() || w.distanceToSqr(k) > 40 * 40) continue;
            if (w == e.getCamera().getEntity() && !e.getCamera().isDetached() && w.isSpectator()) continue;
            Vec3 p = w.getPosition(partial);
            if (!l.canSeeSky(BlockPos.containing(p.x, p.y + 0.5, p.z))) continue;
            float nah = Mth.clamp((40 - (float) Math.sqrt(w.distanceToSqr(k))) / 12f, 0, 1) * weg;
            werfen(l, ps.last(), v, t, p.subtract(k), p, a, 0.46f * nah);
            werfen(l, ps.last(), v, t, p.subtract(k), p, b, 0.27f * nah);
        }
        puffer.endBatch(typ);
    }

    /** Ein Schatten: liegt auf dem Boden, zeigt von der Sonne weg und wird länger, je tiefer sie steht. */
    private static void werfen(ClientLevel l, PoseStack.Pose m, VertexConsumer v, LivingEntity t, Vec3 rel, Vec3 p, float[] sonne, float stark) {
        double hoehe = Math.toRadians(-sonne[1]);
        if (hoehe < 0.09 || stark < 0.02f) return;
        stark *= (float) Mth.clamp((hoehe - 0.09) / 0.12, 0, 1);
        double g = Math.toRadians(sonne[0]), sx = Math.sin(g), sz = -Math.cos(g);   // von der Sonne weg
        double breit = t.getBbWidth() * 1.25, lang = Math.min(7, t.getBbHeight() / Math.tan(hoehe)) + breit * 0.5;
        // Schattenkoordinaten: v von den Füßen zur Spitze, u quer
        int x0 = Mth.floor(p.x + Math.min(0, sx * lang) - breit), x1 = Mth.floor(p.x + Math.max(0, sx * lang) + breit);
        int z0 = Mth.floor(p.z + Math.min(0, sz * lang) - breit), z1 = Mth.floor(p.z + Math.max(0, sz * lang) + breit);
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            double oben = boden(l, q, x, Mth.floor(p.y + 0.6), z);
            if (Double.isNaN(oben)) continue;
            float y = (float) (rel.y + oben - p.y) + 0.012f;
            float a = stark * (float) Mth.clamp(1.4 - Math.abs(oben - p.y) * 0.45, 0, 1);
            for (int i = 0; i < 4; i++) {
                int ex = i == 0 || i == 1 ? 0 : 1, ez = i == 0 || i == 3 ? 0 : 1;
                double dx = x + ex - p.x, dz = z + ez - p.z, laengs = dx * sx + dz * sz, quer = -dx * sz + dz * sx;
                v.addVertex(m, (float) (rel.x + dx), y, (float) (rel.z + dz)).setColor(0.16f, 0.09f, 0.05f, a)
                        .setUv((float) (quer / breit + 0.5), (float) ((laengs + breit * 0.5) / (lang + breit * 0.5)))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(m, 0, 1, 0);
            }
        }
    }

    /** Oberkante des Bodens in dieser Spalte, höchstens drei Blöcke tiefer, oder NaN. */
    private static double boden(BlockGetter l, BlockPos.MutableBlockPos q, int x, int y, int z) {
        for (int i = 0; i < 5; i++) {
            BlockState s = l.getBlockState(q.set(x, y - i, z));
            if (s.isAir()) continue;
            VoxelShape f = s.getCollisionShape(l, q);
            if (!f.isEmpty()) return y - i + f.max(net.minecraft.core.Direction.Axis.Y);
        }
        return Double.NaN;
    }

    // ------------------------------------------------------------------ Hitze und Wurmbauch

    @SubscribeEvent
    public static void weite(ViewportEvent.ComputeFov e) {
        float h = HitzePayload.jetzt((float) e.getPartialTick());
        ClientLevel l = wueste();
        if (h <= 0.01f || l == null) return;
        float s = h * Minecraft.getInstance().options.fovEffectScale().get().floatValue();
        double t = l.getGameTime() % 100_000 + e.getPartialTick();
        e.setFOV(e.getFOV() * (1 + 0.035 * s * Math.sin(t * 0.11) + 0.012 * s * Math.sin(t * 0.37)));
    }

    @SubscribeEvent
    public static void neigung(ViewportEvent.ComputeCameraAngles e) {
        float h = HitzePayload.jetzt((float) e.getPartialTick());
        ClientLevel l = wueste();
        if (h <= 0.01f || l == null) return;
        float s = h * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        double t = l.getGameTime() % 100_000 + e.getPartialTick();
        e.setRoll(e.getRoll() + (float) (1.6 * s * Math.sin(t * 0.07)));
    }

    @SubscribeEvent
    public static void vorDerAnzeige(RenderGuiEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        GuiGraphics g = e.getGuiGraphics();
        int b = g.guiWidth(), h = g.guiHeight();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (mc.player.getVehicle() instanceof Sandwurm w) {
            // Im Bauch ist es dunkel, rot und eng; die Wände pulsieren
            float puls = 0.5f + 0.5f * Mth.sin((w.tickCount + partial) * 0.35f), k = 0.34f + 0.16f * puls;
            g.fill(0, 0, b, h, 0xFF120405);
            RenderSystem.enableBlend();
            g.setColor(k, k, k, 1);
            int gross = (int) (Math.max(b, h) * (1.12f + 0.07f * puls));
            g.blit(BAUCH, (b - gross) / 2, (h - gross) / 2, gross, gross, 0, 0, 64, 64, 64, 64);
            g.setColor(1, 1, 1, 1);
            return;
        }
        float heiss = HitzePayload.jetzt(partial);
        if (heiss <= 0.01f) return;
        int a = (int) (heiss * (88 + 26 * Mth.sin((mc.player.tickCount + partial) * 0.09f))), farbe = a << 24 | 0xFF8A2A, leer = 0xFF8A2A;
        g.fillGradient(0, 0, b, h * 2 / 5, farbe, leer);
        g.fillGradient(0, h * 3 / 5, b, h, leer, farbe);
    }
}
