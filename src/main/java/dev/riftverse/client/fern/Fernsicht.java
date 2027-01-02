package dev.riftverse.client.fern;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.riftverse.Riftverse;
import dev.riftverse.universe.Multiverse;
import dev.riftverse.universe.UniverseId;
import dev.riftverse.universe.UniverseProfile;
import dev.riftverse.universe.UniverseType;
import dev.riftverse.universe.dichte.GenomGelaende;
import dev.riftverse.universe.weite.Landschaft;
import dev.riftverse.universe.weite.WeiteBoden;
import dev.riftverse.wueste.Sandsturm;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Fernsicht für Steppe und Doppelsonnen-Wüste: Man sieht das ganze Universum bis zu den Bergen am Rand, ohne dass dort Chunks
 * geladen sind.
 * <p>
 * Der Trick: Das Gelände folgt allein aus der Universumsnummer, also rechnet der Client es selbst aus (in einem eigenen
 * Thread) und baut daraus ein grobes Netz. Es wird gleich nach dem Himmel gezeichnet und danach die Tiefe gelöscht, deshalb
 * liegen die echten Chunks immer davor. Nah bei der Kamera liegt das Netz ein Stück tiefer. Je Kachel ein Zeichenaufruf und
 * insgesamt 70.000 bis 400.000 Punkte, das schafft auch eingebaute Grafik.
 * <p>
 * Läuft ein Shaderpack, übernimmt das nicht dieses Netz, sondern Distant Horizons (falls installiert).
 */
@EventBusSubscriber(modid = Riftverse.MODID, value = Dist.CLIENT)
public final class Fernsicht {
    private static final int KACHEL = 512, SEITE = Multiverse.WEIT / KACHEL;
    /** So tief hängt an jeder Kachel ein Saum, damit zwischen verschieden feinen Kacheln keine Ritzen bleiben. */
    private static final int SAUM = 14;
    /** Punktabstand des ersten Durchgangs. */
    private static final int GROB = Landschaft.FERN;

    @Nullable
    private static ShaderInstance shader;
    @Nullable
    private static Netz netz;
    /** Ein bis drei Threads, je nach Prozessor; das Spiel selbst hat immer Vorrang. */
    private static final ExecutorService RECHNER = Executors.newFixedThreadPool(Math.max(1, Math.min(3, Runtime.getRuntime().availableProcessors() / 3)), r -> {
        Thread t = new Thread(r, "Riftverse Fernsicht");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        return t;
    });

    private Fernsicht() {
    }

    // ------------------------------------------------------------------ Wann

    private static FernConfig.Stufe auto;

    static FernConfig.Stufe stufe() {
        FernConfig.Stufe s = FernConfig.SPEC.isLoaded() ? FernConfig.FERNSICHT.get() : FernConfig.Stufe.NIEDRIG;
        if (s != FernConfig.Stufe.AUTO) return s;
        if (System.getProperty("riftverse.fotos") != null) return FernConfig.Stufe.HOCH;
        if (auto == null) {
            String karte = GlUtil.getRenderer().toLowerCase(java.util.Locale.ROOT);
            boolean schwach = karte.contains("intel") && !karte.contains("arc") || karte.contains("llvmpipe") || karte.contains("vega") || karte.contains("radeon(tm) graphics") || karte.contains("apple m1");
            auto = schwach ? FernConfig.Stufe.NIEDRIG : FernConfig.Stufe.HOCH;
        }
        return auto;
    }

    private static boolean welt(@Nullable ClientLevel level) {
        UniverseType t = level == null ? null : UniverseType.of(level.dimension());
        return t != null && t.weit();
    }

    /** Zeichnet die eingebaute Fernsicht gerade? */
    public static boolean aktiv() {
        return welt(Minecraft.getInstance().level) && stufe() != FernConfig.Stufe.AUS && !shaderpack() && !DistantHorizons.zeichnet();
    }

    /** Kommen die Berge am Horizont aus der Landschaft selbst? Dann braucht der Himmel keine gemalten. */
    public static boolean echteBerge() {
        return aktiv() || welt(Minecraft.getInstance().level) && DistantHorizons.zeichnet();
    }

    /** Sieht man weit, egal womit? Dann darf der Nebel nicht am Rand der geladenen Chunks anfangen. */
    public static boolean weit() {
        return aktiv() && netz != null && netz.fertig > SEITE * SEITE / 2 || welt(Minecraft.getInstance().level) && DistantHorizons.zeichnet();
    }

    private static Boolean iris;
    private static java.lang.reflect.Method irisAn;
    private static Object irisApi;

    /** Ist über Iris ein Shaderpack an? Dessen eigene Programme kennen unser Netz nicht. */
    static boolean shaderpack() {
        if (iris == null) {
            iris = false;
            if (ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus")) try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = c.getMethod("getInstance").invoke(null);
                irisAn = c.getMethod("isShaderPackInUse");
                iris = true;
            } catch (ReflectiveOperationException e) {
                Riftverse.LOGGER.warn("Iris gefunden, aber seine Schnittstelle nicht: {}", e.toString());
            }
        }
        if (!iris) return false;
        try {
            return (Boolean) irisAn.invoke(irisApi);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    // ------------------------------------------------------------------ Nebel

    /** Statt einer Wand am Rand der geladenen Chunks ein zarter Dunst über Kilometer. Im Sandsturm bleibt dessen Nebel. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void nebel(ViewportEvent.RenderFog e) {
        ClientLevel l = Minecraft.getInstance().level;
        if (e.getType() != FogType.NONE || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || !welt(l) || !weit()) return;
        Vec3 k = e.getCamera().getPosition();
        if (Sandsturm.staerke(l, k.x, k.z) > 0.001f) return;
        e.setNearPlaneDistance(0);
        e.setFarPlaneDistance(dunst(l, (float) e.getPartialTick()));
        e.setCanceled(true);
    }

    private static float dunst(ClientLevel l, float teil) {
        float weit = FernConfig.DUNST.get() * (1 - 0.78f * l.getRainLevel(teil));
        return dev.riftverse.klippen.Klippenwetter.klippen(l) ? Math.min(weit, dev.riftverse.client.klippen.KlippenStimmung.sicht(l, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().y, teil)) : weit;
    }

    // ------------------------------------------------------------------ Zeichnen

    @SubscribeEvent
    public static void zeichnen(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        Minecraft mc = Minecraft.getInstance();
        if (!welt(mc.level)) {
            if (netz != null) {
                netz.schliessen();
                netz = null;
            }
            return;
        }
        if (!aktiv() || shader == null) return;
        Vec3 k = e.getCamera().getPosition();
        UniverseId id = Multiverse.at(mc.level, e.getCamera().getBlockPosition());
        if (id == null || e.getCamera().getFluidInCamera() != FogType.NONE) return;
        FernConfig.Stufe stufe = stufe();
        if (netz == null || !netz.id.equals(id) || netz.stufe != stufe) {
            if (netz != null) netz.schliessen();
            netz = new Netz(id, stufe, mc.level.registryAccess().registryOrThrow(Registries.BIOME), k);
        }
        netz.bestellen(k);
        netz.hochladen();
        if (netz.fertig == 0) return;
        float teil = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        float sturm = Sandsturm.staerke(mc.level, k.x, k.z);
        float ende = sturm > 0.001f ? Mth.lerp(Math.min(1, sturm * 3), dunst(mc.level, teil), 60) : dunst(mc.level, teil);

        Matrix4f sicht = e.getModelViewMatrix(), projektion = tiefer(e.getProjectionMatrix(), mc.gameRenderer.getDepthFar());
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        mc.gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.setShader(() -> shader);
        ShaderInstance s = shader;
        float w = mc.level.getTimeOfDay(teil) * Mth.TWO_PI, hoch = Mth.cos(w);
        // Die Sonne zieht von Osten nach Westen; nachts gibt es kaum Richtung im Licht
        Vector3f sonne = new Vector3f(-Mth.sin(w), Math.max(0.12f, hoch), 0.28f).normalize();
        Objects.requireNonNull(s.getUniform("Sonne")).set(sonne.x, sonne.y, sonne.z, Mth.clamp((hoch + 0.12f) * 4, 0, 1) * (1 - 0.7f * mc.level.getRainLevel(teil)));
        Objects.requireNonNull(s.getUniform("Nah")).set(mc.options.getEffectiveRenderDistance() * 16f - 20);
        float altA = RenderSystem.getShaderFogStart(), altB = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(0);
        RenderSystem.setShaderFogEnd(ende);
        netz.zeichnen(s, sicht, projektion, k);
        RenderSystem.setShaderFogStart(altA);
        RenderSystem.setShaderFogEnd(altB);
        mc.gameRenderer.lightTexture().turnOffLightLayer();
        VertexBuffer.unbind();
        // Alles Echte liegt davor
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    /** Dieselbe Projektion, aber mit Tiefe von 4 bis 18000 Blöcken. Geht auch, wenn das Laufwackeln schon hineingerechnet ist. */
    private static Matrix4f tiefer(Matrix4f p, float fernAlt) {
        float n = 0.05f, f = fernAlt, n2 = 4, f2 = 18000;
        float m22 = -(f + n) / (f - n), m32 = -2 * f * n / (f - n), m22b = -(f2 + n2) / (f2 - n2), m32b = -2 * f2 * n2 / (f2 - n2);
        float a = m32b / m32, b = a * m22 - m22b;
        Matrix4f r = new Matrix4f();
        r.m22(a);
        r.m32(b);
        return r.mul(p);
    }

    @EventBusSubscriber(modid = Riftverse.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Anmeldung {
        private Anmeldung() {
        }

        @SubscribeEvent
        public static void shader(RegisterShadersEvent e) throws IOException {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), Riftverse.id("fernsicht"), DefaultVertexFormat.POSITION_COLOR_NORMAL), s -> shader = s);
        }
    }

    // ------------------------------------------------------------------ Netz

    /** Fertig berechnete Kachel, wartet auf das Hochladen. */
    private record Paket(int nr, int schritt, MeshData daten, ByteBufferBuilder speicher, float unten, float oben) {
        void weg() {
            daten.close();
            speicher.close();
        }
    }

    private static final class Netz {
        final UniverseId id;
        final FernConfig.Stufe stufe;
        final int x0, z0;
        final VertexBuffer[] puffer = new VertexBuffer[SEITE * SEITE];
        final int[] feinheit = new int[SEITE * SEITE], bestellt = new int[SEITE * SEITE];
        final float[] unten = new float[SEITE * SEITE], oben = new float[SEITE * SEITE];
        final ConcurrentLinkedQueue<Paket> bereit = new ConcurrentLinkedQueue<>();
        final Registry<Biome> biome;
        volatile boolean zu;
        int fertig, offen;
        long gefragt;

        Netz(UniverseId id, FernConfig.Stufe stufe, Registry<Biome> biome, Vec3 k) {
            this.id = id;
            this.stufe = stufe;
            this.biome = biome;
            this.x0 = id.minX();
            this.z0 = id.minZ();
        }

        /** Punktabstand einer Kachel je nach Entfernung. */
        int schritt(double d) {
            return switch (stufe) {
                case HOCH -> d < 620 ? 4 : d < 2300 ? 8 : 16;
                case MITTEL -> d < 760 ? 8 : d < 2600 ? 16 : 32;
                default -> d < 420 ? 8 : d < 1600 ? 16 : 32;
            };
        }

        void bestellen(Vec3 k) {
            long jetzt = System.nanoTime();
            if (offen > 24 || jetzt - gefragt < 100_000_000L && fertig == SEITE * SEITE) return;
            gefragt = jetzt;
            // Erst einmal überall grob, das Nächste zuerst: So steht der ganze Horizont nach wenigen Sekunden. Dann feiner
            for (int n = 0; n < 6 && offen <= 24; n++) {
                int best = -1, bs = 0;
                double bd = 1e18;
                for (int i = 0; i < puffer.length; i++) {
                    double d = abstand(i, k);
                    int s = schritt(d);
                    if (bestellt[i] == 0) s = Math.max(s, GROB);
                    // schon fein genug oder feiner: erst neu bauen, wenn man deutlich weiter weg ist
                    else if (bestellt[i] == s || bestellt[i] < s && d < 1.5 * grenze(bestellt[i])) continue;
                    else d += 20000;
                    if (d < bd) {
                        bd = d;
                        best = i;
                        bs = s;
                    }
                }
                if (best < 0) return;
                int nr = best, s = bs;
                bestellt[nr] = s;
                offen++;
                RECHNER.execute(() -> {
                    Paket p = null;
                    if (!zu) try {
                        p = bauen(nr, s);
                    } catch (RuntimeException ex) {
                        Riftverse.LOGGER.error("Fernsicht: Kachel {} von {} ging nicht", nr, id, ex);
                    }
                    if (p != null && zu) p.weg();
                    else if (p != null) bereit.add(p);
                });
            }
        }

        /** Bis zu dieser Entfernung wird ein Punktabstand gebraucht. */
        private double grenze(int s) {
            double g = 0;
            for (double d = 0; d < 4000; d += 100) if (schritt(d) <= s) g = d;
            return g;
        }

        double abstand(int i, Vec3 k) {
            double x = x0 + (i % SEITE) * KACHEL, z = z0 + (i / SEITE) * KACHEL;
            double dx = Math.max(0, Math.max(x - k.x, k.x - x - KACHEL)), dz = Math.max(0, Math.max(z - k.z, k.z - z - KACHEL));
            return Math.sqrt(dx * dx + dz * dz);
        }

        @Nullable
        private VertexBuffer ozean;

        /** Inselwelten: Das Meer geht hinter dem Rand des Universums bis zum Horizont weiter. */
        private void ozean(ShaderInstance s, Vec3 k) {
            if (ozean == null) {
                if (!(UniverseProfile.get(id).gelaende instanceof GenomGelaende g) || g.plan() == null || !g.landschaft().insel) return;
                final int feld = 1024, aussen = 8, mitte = Multiverse.WEIT / feld;
                float y = (float) (g.landschaft().spiegel + 0.9);
                int farbe = new FernFarbe(g.landschaft().fern(), biome).meer();
                try (ByteBufferBuilder speicher = new ByteBufferBuilder(((mitte + 2 * aussen) * (mitte + 2 * aussen)) * 4 * DefaultVertexFormat.POSITION_COLOR_NORMAL.getVertexSize())) {
                    BufferBuilder q = new BufferBuilder(speicher, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_NORMAL);
                    for (int j = -aussen; j < mitte + aussen; j++) for (int i = -aussen; i < mitte + aussen; i++) {
                        if (i >= 0 && j >= 0 && i < mitte && j < mitte) continue;
                        for (int[] p : new int[][]{{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}}) q.addVertex(p[0] * feld, y, p[1] * feld).setColor(farbe).setNormal(0, 1, 0);
                    }
                    ozean = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    ozean.bind();
                    ozean.upload(q.buildOrThrow());
                }
            }
            var versatz = Objects.requireNonNull(s.getUniform("Versatz"));
            versatz.set((float) (x0 - k.x), (float) -k.y, (float) (z0 - k.z));
            versatz.upload();
            var kachel = Objects.requireNonNull(s.getUniform("Kachel"));
            kachel.set(0f, 0f);
            kachel.upload();
            ozean.bind();
            ozean.draw();
        }

        private FernFarbe nah, fern;

        /** Läuft im eigenen Thread. */
        @Nullable
        Paket bauen(int nr, int s) {
            if (!(UniverseProfile.get(id).gelaende instanceof GenomGelaende g) || g.plan() == null) return null;
            // Ab 16 Blöcken Abstand reicht die grobe Karte, sie ist ein Vielfaches schneller da
            boolean weit = s >= Landschaft.FERN;
            Landschaft l = weit ? g.landschaft().fern() : g.landschaft();
            FernFarbe farbe;
            synchronized (this) {
                if (weit && fern == null) fern = new FernFarbe(l, biome);
                if (!weit && nah == null) nah = new FernFarbe(l, biome);
                farbe = weit ? fern : nah;
            }
            int n = KACHEL / s + 1, kx = x0 + (nr % SEITE) * KACHEL, kz = z0 + (nr / SEITE) * KACHEL;
            float[] h = new float[(n + 2) * (n + 2)];
            int[] c = new int[n * n];
            WeiteBoden[] b = new WeiteBoden[n * n];
            float tief = 1e9f, hoch = -1e9f;
            double spiegel = l.steppe || l.insel ? l.spiegel + 0.9 : -1e9;
            for (int j = -1; j <= n; j++) for (int i = -1; i <= n; i++) {
                int x = Mth.clamp(kx + i * s, x0 + Multiverse.BORDER, x0 + Multiverse.WEIT - Multiverse.BORDER - 1), z = Mth.clamp(kz + j * s, z0 + Multiverse.BORDER, z0 + Multiverse.WEIT - Multiverse.BORDER - 1);
                double y;
                if (i >= 0 && j >= 0 && i < n && j < n) {
                    WeiteBoden w = b[j * n + i] = new WeiteBoden(g, l, x, z);
                    y = w.hoehe();
                } else y = weit ? l.hoehe(x, z) : g.bodenHoehe(x, z);
                y = Math.max(y, spiegel);
                h[(j + 1) * (n + 2) + i + 1] = (float) y;
                tief = Math.min(tief, (float) y);
                hoch = Math.max(hoch, (float) y);
            }
            int punkte = ((n - 1) * (n - 1) + 4 * (n - 1)) * 4;
            ByteBufferBuilder speicher = new ByteBufferBuilder(punkte * DefaultVertexFormat.POSITION_COLOR_NORMAL.getVertexSize());
            BufferBuilder q = new BufferBuilder(speicher, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_NORMAL);
            float[] nx = new float[n * n], ny = new float[n * n], nz = new float[n * n];
            for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
                int a = (j + 1) * (n + 2) + i + 1;
                float dx = (h[a + 1] - h[a - 1]) / (2 * s), dz = (h[a + n + 2] - h[a - n - 2]) / (2 * s), len = Mth.sqrt(dx * dx + dz * dz + 1);
                int o = j * n + i;
                nx[o] = -dx / len;
                ny[o] = 1 / len;
                nz[o] = -dz / len;
                c[o] = farbe.bei(b[o], kx + i * s, kz + j * s, Math.sqrt(dx * dx + dz * dz));
            }
            for (int j = 0; j < n - 1; j++) for (int i = 0; i < n - 1; i++) {
                int a = j * n + i;
                // Die Diagonale folgt dem Grat oder der Rinne, sonst wirken Kämme gezackt
                boolean quer = Math.abs(y(h, n, i, j) - y(h, n, i + 1, j + 1)) > Math.abs(y(h, n, i + 1, j) - y(h, n, i, j + 1));
                int[][] e = quer ? new int[][]{{i, j + 1}, {i + 1, j + 1}, {i + 1, j}, {i, j}} : new int[][]{{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                for (int[] p : e) punkt(q, p[0], p[1], s, n, h, c, nx, ny, nz, 0);
            }
            for (int i = 0; i < n - 1; i++) {
                saum(q, i + 1, 0, i, 0, s, n, h, c, nx, ny, nz);
                saum(q, i, n - 1, i + 1, n - 1, s, n, h, c, nx, ny, nz);
                saum(q, 0, i, 0, i + 1, s, n, h, c, nx, ny, nz);
                saum(q, n - 1, i + 1, n - 1, i, s, n, h, c, nx, ny, nz);
            }
            return new Paket(nr, s, q.buildOrThrow(), speicher, tief - SAUM - s, hoch);
        }

        private static float y(float[] h, int n, int i, int j) {
            return h[(j + 1) * (n + 2) + i + 1];
        }

        private static void saum(BufferBuilder q, int i, int j, int i2, int j2, int s, int n, float[] h, int[] c, float[] nx, float[] ny, float[] nz) {
            punkt(q, i, j, s, n, h, c, nx, ny, nz, 0);
            punkt(q, i, j, s, n, h, c, nx, ny, nz, SAUM + s);
            punkt(q, i2, j2, s, n, h, c, nx, ny, nz, SAUM + s);
            punkt(q, i2, j2, s, n, h, c, nx, ny, nz, 0);
        }

        private static void punkt(BufferBuilder q, int i, int j, int s, int n, float[] h, int[] c, float[] nx, float[] ny, float[] nz, float ab) {
            int o = j * n + i;
            q.addVertex(i * s, y(h, n, i, j) - ab, j * s).setColor(c[o]).setNormal(nx[o], ny[o], nz[o]);
        }

        /** Wenige Kacheln je Bild, damit nichts ruckelt. */
        void hochladen() {
            for (int i = 0; i < 4; i++) {
                Paket p = bereit.poll();
                if (p == null) return;
                offen--;
                VertexBuffer b = puffer[p.nr];
                if (b == null) {
                    b = puffer[p.nr] = new VertexBuffer(VertexBuffer.Usage.STATIC);
                    fertig++;
                }
                b.bind();
                b.upload(p.daten);
                VertexBuffer.unbind();
                p.speicher.close();
                feinheit[p.nr] = p.schritt;
                unten[p.nr] = p.unten;
                oben[p.nr] = p.oben;
            }
        }

        void zeichnen(ShaderInstance s, Matrix4f sicht, Matrix4f projektion, Vec3 k) {
            org.joml.FrustumIntersection blick = new org.joml.FrustumIntersection(new Matrix4f(projektion).mul(sicht));
            s.setDefaultUniforms(VertexFormat.Mode.QUADS, sicht, projektion, Minecraft.getInstance().getWindow());
            s.apply();
            var versatz = Objects.requireNonNull(s.getUniform("Versatz"));
            var kachel = Objects.requireNonNull(s.getUniform("Kachel"));
            for (int i = 0; i < puffer.length; i++) {
                if (puffer[i] == null) continue;
                float dx = (float) (x0 + (i % SEITE) * KACHEL - k.x), dz = (float) (z0 + (i / SEITE) * KACHEL - k.z), dy = (float) -k.y;
                if (!blick.testAab(dx, unten[i] + dy - 12, dz, dx + KACHEL, oben[i] + dy, dz + KACHEL)) continue;
                versatz.set(dx, dy, dz);
                versatz.upload();
                kachel.set((float) ((i % SEITE) * KACHEL), (float) ((i / SEITE) * KACHEL));
                kachel.upload();
                puffer[i].bind();
                puffer[i].draw();
            }
            ozean(s, k);
            s.clear();
        }

        void schliessen() {
            zu = true;
            if (ozean != null) ozean.close();
            for (VertexBuffer b : puffer) if (b != null) b.close();
            for (Paket p; (p = bereit.poll()) != null; ) p.weg();
        }
    }
}
