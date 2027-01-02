package dev.riftverse.client.himmel;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import dev.riftverse.Riftverse;
import dev.riftverse.client.himmel.Kugel.Lage;
import dev.riftverse.client.himmel.Kugel.RingMass;
import dev.riftverse.himmel.Himmelsbild;
import dev.riftverse.himmel.Himmelsbild.Mond;
import dev.riftverse.himmel.Himmelsbild.Planet;
import dev.riftverse.himmel.Himmelsbild.Trabant;
import dev.riftverse.himmel.Himmelsereignis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Malt den Himmel eines Universums nach seinem {@link Himmelsbild} (M14-03): Himmelsfarbe, Dämmerung, Milchstraße, Sterne mit
 * Sternbildern, Galaxie, Planeten, Sonne, Monde, Sternschnuppen und Polarlicht. Ersetzt den Himmel von Minecraft ganz.
 */
final class HimmelMaler {
    private static final ResourceLocation SONNE = bild("sonne"), KORONA = bild("korona"), GALAXIE = bild("galaxie"), MILCH = bild("milchstrasse"),
            BRUCH = bild("mond_zerbrochen"), TRUEMMER = bild("truemmer");
    private static final ResourceLocation[] MONDE = {bild("mond_0"), bild("mond_1"), bild("mond_2"), bild("mond_3")};
    private static final ResourceLocation[] PLANETEN = {bild("planet_0"), bild("planet_1"), bild("planet_2"), bild("planet_3"), bild("planet_4")};
    private static final ResourceLocation[] BERGE = {bild("berge_0"), bild("berge_1")};
    private static final ResourceLocation[] RINGE = {bild("ring_0"), bild("ring_1")};
    /** Halbe Kantenlänge des Sonnenbilds und Radius ihres Kerns darin. */
    private static final float SONNE_GROSS = 22, SONNE_KERN = SONNE_GROSS * 11.4f / 32;

    private static VertexBuffer oben, unten, sterne;
    private static Himmelsbild sterneVon;

    private HimmelMaler() {
    }

    private static ResourceLocation bild(String name) {
        return Riftverse.id("textures/environment/himmel/" + name + ".png");
    }

    static boolean malen(ClientLevel level, float teil, Matrix4f sicht, Camera kamera, Matrix4f projektion, boolean neblig, Runnable nebel, Himmelsbild h) {
        nebel.run();
        if (neblig) return true;
        FogType in = kamera.getFluidInCamera();
        if (in == FogType.POWDER_SNOW || in == FogType.LAVA || blind(kamera)) return true;

        double zeit = Himmelsereignis.zeit(level) + (level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DAYLIGHT) ? teil : 0);
        double uhr = (level.getGameTime() % 1_728_000L + teil) / 1200.0;   // Minuten, für alles, was sich ohne Sonne bewegt
        float dunkel = Himmelsereignis.dunkel(h.id(), zeit);
        // Im Sandsturm sieht man von Sonnen und Sternen nichts mehr
        float regen = (1 - level.getRainLevel(teil)) * (1 - dev.riftverse.wueste.Sandsturm.staerke(level, kamera.getPosition().x, kamera.getPosition().z));
        float tageszeit = level.getTimeOfDay(teil), sonnenwinkel = tageszeit * 360;
        // Bei einer Finsternis bleibt „tag“, sonst stünden die Nachtseiten der Monde als schwarze Löcher im Himmel
        float tag = Mth.clamp((level.getSkyDarken(teil) - 0.2f) / 0.8f, 0, 1);
        float nacht = Math.max(level.getStarBrightness(teil) * 2, 0.85f * dunkel) * regen;
        Vec3 farbe = level.getSkyColor(kamera.getPosition(), teil).scale(1 - 0.9 * dunkel);
        if (h.galaxie() == null) {
            // Die Nacht ist nicht überall gleich schwarz
            int nf = h.sterne().bandFarbe();
            farbe = farbe.add(new Vec3(nf >> 16 & 255, nf >> 8 & 255, nf & 255).scale(0.075 / 255 * Math.min(1, nacht) * (1 - dunkel)));
        }

        PoseStack ps = new PoseStack();
        ps.mulPose(sicht);
        Matrix4f m = ps.last().pose();
        RenderSystem.depthMask(false);

        // Himmelsfläche; der Nebel macht daraus den Verlauf zum Horizont
        FogRenderer.levelFogColor();
        RenderSystem.setShader(GameRenderer::getPositionShader);
        RenderSystem.setShaderColor((float) farbe.x, (float) farbe.y, (float) farbe.z, 1);
        if (oben == null) {
            oben = flaeche(16);
            unten = flaeche(-16);
        }
        oben.bind();
        oben.drawWithShader(m, projektion, RenderSystem.getShader());
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1, 1, 1, 1);

        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        if (h.sonne() != null) daemmerung(level, teil, ps, tageszeit, daemmerFarbe(h, sonnenwinkel));

        Quaternionf drehung = new Quaternionf().rotateY(-Mth.HALF_PI).rotateX((float) Math.toRadians(h.sonne() == null ? uhr * 1.5 : sonnenwinkel));
        if (nacht > 0.02f) {
            FogRenderer.setupNoFog();
            licht();
            if (h.sterne().band() > 0) milchstrasse(m, drehung, h.sterne(), nacht);
            sterne(ps, projektion, drehung, h, Math.min(1, nacht));
            nebel.run();
        }
        Vector3f sonne = bahn(0, 0, h.sonnenWinkel(sonnenwinkel));
        if (h.galaxie() != null) {
            licht();
            Lage l = Lage.von(Kugel.richtung(h.galaxie().richtung(), h.galaxie().hoehe()), (float) (h.galaxie().kippen() - uhr * 1.2), 0);
            // schräg gesehen: in der Höhe gestaucht, gedreht wird in der Scheibe
            Lage schief = Lage.von(Kugel.richtung(h.galaxie().richtung(), h.galaxie().hoehe()), 24, h.galaxie().kippen());
            float w = (float) Math.toRadians(uhr * 2);
            Vector3f a = new Vector3f(schief.rechts()).mul(Mth.cos(w)).add(new Vector3f(schief.vorn()).mul(Mth.sin(w)));
            Vector3f b = new Vector3f(schief.vorn()).mul(Mth.cos(w)).sub(new Vector3f(schief.rechts()).mul(Mth.sin(w)));
            Kugel.schild(m, new Lage(l.mitte(), b, a, schief.achse()), h.galaxie().radius(), GALAXIE, 0, 0, 1, 1, 1, 1, 1, 1);
        }
        List<Mond> monde = h.monde();
        if (h.zweite() != null) {
            licht();
            Himmelsbild.Sonne z = h.zweite().sonne();
            Kugel.schild(m, lageAufBahn(zweiteSonne(h, sonnenwinkel)), SONNE_GROSS * z.groesse(), SONNE, 0, 0, 1, 1, (z.farbe() >> 16 & 255) / 255f * regen,
                    (z.farbe() >> 8 & 255) / 255f * regen, (z.farbe() & 255) / 255f * regen, 1);
        }
        if (h.sonne() != null) sonne(m, h, sonne, zeit, dunkel, regen, farbe);
        deckend();
        for (Planet p : h.planeten()) planet(m, p, sonne, tag, regen, uhr);
        deckend();
        for (Mond mond : monde) {
            Vector3f ort = bahn(mond.drehung(), mond.neigung(), Himmelsbild.winkel(mond, sonnenwinkel, zeit));
            float da = regen * Mth.clamp((ort.y + 0.12f) / 0.14f, 0, 1);
            if (da <= 0.02f) continue;
            if (mond.bild() == Mond.ZERBROCHEN) zerbrochen(m, mond, ort, tag, da, uhr);
            else Kugel.kugel(m, Lage.von(ort, mond.neigung() * 0.6f, 0), mond.radius(), MONDE[mond.bild()], 0.1f * mond.bild(), sonne, tag, da, mond.farbe(), false,
                    mond.bild() == 3 ? 0.3f * (1 - tag) : 0, null);
        }

        FogRenderer.setupNoFog();
        licht();
        Sternschnuppen.zeichnen(m, teil, nacht);
        if (h.polarlicht() != null) polarlicht(m, h.polarlicht(), tag, nacht, regen, uhr);
        deckend();
        // Mit Fernsicht stehen am Horizont echte Berge, die gemalten sind nur der Ersatz
        if (h.berge() != null && !dev.riftverse.client.fern.Fernsicht.echteBerge()) berge(level, teil, m, h.berge(), tageszeit, tag, nacht, regen, h.daemmerung());
        nebel.run();
        deckend();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();

        // Unter der Erde ist der untere Himmel schwarz, wie in Minecraft; in der Leere gibt es kein Unten
        if (h.galaxie() == null && kamera.getEntity().getEyePosition(teil).y - level.getLevelData().getHorizonHeight(level) < 0) {
            RenderSystem.setShader(GameRenderer::getPositionShader);
            RenderSystem.setShaderColor(0, 0, 0, 1);
            ps.pushPose();
            ps.translate(0, 12, 0);
            unten.bind();
            unten.drawWithShader(ps.last().pose(), projektion, RenderSystem.getShader());
            VertexBuffer.unbind();
            ps.popPose();
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.depthMask(true);
        return true;
    }

    /** Wo etwas gerade am Himmel steht, für das Fotostudio: {@code sonne}, {@code mond}, {@code planet} oder {@code galaxie}. */
    static Vector3f ort(ClientLevel level, Himmelsbild h, String was) {
        float w = level.getTimeOfDay(1) * 360;
        return switch (was) {
            case "planet" -> h.planeten().isEmpty() ? null : Kugel.richtung(h.planeten().getFirst().richtung(), h.planeten().getFirst().hoehe());
            case "galaxie" -> h.galaxie() == null ? null : Kugel.richtung(h.galaxie().richtung(), h.galaxie().hoehe());
            case "mond" -> h.monde().isEmpty() ? null
                    : bahn(h.monde().getFirst().drehung(), h.monde().getFirst().neigung(), Himmelsbild.winkel(h.monde().getFirst(), w, Himmelsereignis.zeit(level)));
            case "sonne2" -> h.zweite() == null ? null : zweiteSonne(h, w);
            default -> bahn(0, 0, h.sonnenWinkel(w));
        };
    }

    static Vector3f zweiteSonne(Himmelsbild h, double uhr) {
        return bahn(0, h.zweite().neigung(), uhr - h.zweite().nach());
    }

    /** Mit zwei Sonnen dämmert es erst in der Farbe der großen, dann in der der kleinen (M14-23). */
    private static int daemmerFarbe(Himmelsbild h, float sonnenwinkel) {
        if (h.zweite() == null) return h.daemmerung();
        // am Abend liegt der Übergang, wenn die große Sonne weg ist und die kleine noch steht; morgens geht auch die große voraus
        float w = sonnenwinkel > 180 ? sonnenwinkel - 360 : sonnenwinkel;
        float k = Mth.clamp(w > 0 ? (w - 77) / 13f : (106 + w) / 10f, 0, 1);
        return net.minecraft.util.FastColor.ARGB32.lerp(k, 0xFF000000 | h.daemmerung(), 0xFF000000 | h.zweite().daemmerung());
    }

    /** Schneeberge in weiter Ferne: ein Rundbild, das am Fuß im Dunst verschwindet und mit dem Tageslicht die Farbe wechselt. */
    private static void berge(ClientLevel level, float teil, Matrix4f m, Himmelsbild.Berge b, float tageszeit, float tag, float nacht, float regen, int daemmerung) {
        float[] f = level.effects().getSunriseColor(tageszeit, teil);
        float hell = 0.13f + 0.87f * tag, rot = f == null ? 0 : f[3] * regen * Math.min(1, 0.15f + 1.3f * tag);
        // nachts fast nur ein Umriss, im Abendlicht glühen die Gipfel
        float r = Mth.lerp(rot * 0.55f, hell * 0.97f, (daemmerung >> 16 & 255) / 255f), g = Mth.lerp(rot * 0.55f, hell, (daemmerung >> 8 & 255) / 255f * 0.85f),
                bl = Mth.lerp(rot * 0.5f, Math.min(1, hell * 1.05f + 0.05f), (daemmerung & 255) / 255f * 0.9f);
        float a = 0.35f + 0.65f * regen;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BERGE[b.bild()]);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int teile = 48;
        float unten = -7, oben = 25 * b.hoehe(), dreh = (float) Math.toRadians(b.drehung());
        for (int i = 0; i < teile; i++) {
            float w0 = i * Mth.TWO_PI / teile + dreh, w1 = (i + 1) * Mth.TWO_PI / teile + dreh, u0 = (float) i / teile, u1 = (float) (i + 1) / teile;
            float x0 = Mth.cos(w0) * 100, z0 = Mth.sin(w0) * 100, x1 = Mth.cos(w1) * 100, z1 = Mth.sin(w1) * 100;
            buf.addVertex(m, x0, oben, z0).setUv(u0, 0).setColor(r, g, bl, a);
            buf.addVertex(m, x0, unten, z0).setUv(u0, 1).setColor(r, g, bl, a);
            buf.addVertex(m, x1, unten, z1).setUv(u1, 1).setColor(r, g, bl, a);
            buf.addVertex(m, x1, oben, z1).setUv(u1, 0).setColor(r, g, bl, a);
        }
        Kugel.zeichne(buf);
    }

    private static boolean blind(Camera k) {
        return k.getEntity() instanceof LivingEntity e && (e.hasEffect(MobEffects.BLINDNESS) || e.hasEffect(MobEffects.DARKNESS));
    }

    private static void licht() {
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
    }

    private static void deckend() {
        RenderSystem.defaultBlendFunc();
    }

    /** Richtung auf einer Bahn; 0 Grad ist der höchste Punkt, die Sonne hat Drehung und Neigung 0. */
    static Vector3f bahn(double drehung, double neigung, double winkel) {
        return new Quaternionf().rotateY((float) (Math.toRadians(drehung) - Math.PI / 2)).rotateZ((float) Math.toRadians(neigung))
                .rotateX((float) Math.toRadians(winkel % 360)).transform(new Vector3f(0, 1, 0));
    }

    private static VertexBuffer flaeche(float y) {
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
        float weit = Math.signum(y) * 512;
        b.addVertex(0, y, 0);
        for (int i = -180; i <= 180; i += 15) b.addVertex(weit * Mth.cos(i * Mth.DEG_TO_RAD), y, 512 * Mth.sin(i * Mth.DEG_TO_RAD));
        return hochladen(b);
    }

    private static VertexBuffer hochladen(BufferBuilder b) {
        VertexBuffer v = new VertexBuffer(VertexBuffer.Usage.STATIC);
        v.bind();
        v.upload(b.buildOrThrow());
        VertexBuffer.unbind();
        return v;
    }

    // ------------------------------------------------------------------ Dämmerung, Sterne, Milchstraße

    private static void daemmerung(ClientLevel level, float teil, PoseStack ps, float tageszeit, int farbe) {
        float[] f = level.effects().getSunriseColor(tageszeit, teil);
        if (f == null) return;
        deckend();
        // halb Minecraft, halb die Farbe dieses Universums
        float r = f[0] * 0.45f + (farbe >> 16 & 255) / 255f * 0.55f, g = f[1] * 0.45f + (farbe >> 8 & 255) / 255f * 0.55f, b = f[2] * 0.45f + (farbe & 255) / 255f * 0.55f;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        ps.pushPose();
        ps.mulPose(Axis.XP.rotationDegrees(90));
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.sin(level.getSunAngle(teil)) < 0 ? 180 : 0));
        ps.mulPose(Axis.ZP.rotationDegrees(90));
        Matrix4f m = ps.last().pose();
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buf.addVertex(m, 0, 100, 0).setColor(r, g, b, f[3]);
        for (int i = 0; i <= 16; i++) {
            float w = i * Mth.TWO_PI / 16, s = Mth.sin(w), c = Mth.cos(w);
            buf.addVertex(m, s * 120, c * 120, -c * 40 * f[3]).setColor(r, g, b, 0f);
        }
        Kugel.zeichne(buf);
        ps.popPose();
    }

    private static void sterne(PoseStack ps, Matrix4f projektion, Quaternionf drehung, Himmelsbild h, float hell) {
        if (sterneVon != h) {
            if (sterne != null) sterne.close();
            sterne = sterneBauen(h);
            sterneVon = h;
        }
        ps.pushPose();
        ps.mulPose(drehung);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, hell);
        sterne.bind();
        sterne.drawWithShader(ps.last().pose(), projektion, RenderSystem.getShader());
        VertexBuffer.unbind();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        ps.popPose();
    }

    private static Quaternionf bandLage(Himmelsbild.Sterne s) {
        return new Quaternionf().rotateY((float) Math.toRadians(s.bandDrehung())).rotateZ((float) Math.toRadians(s.bandNeigung()));
    }

    private static VertexBuffer sterneBauen(Himmelsbild h) {
        Himmelsbild.Sterne s = h.sterne();
        RandomSource r = RandomSource.create(h.id().seed() ^ 0x53544552L);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Quaternionf band = bandLage(s);
        for (int i = 0; i < s.anzahl(); i++) {
            Vector3f v = zufall(r);
            // in der Milchstraße stehen die Sterne dichter und kleiner
            boolean dicht = s.band() > 0 && r.nextFloat() < 0.4f;
            if (dicht) {
                float w = r.nextFloat() * Mth.TWO_PI, q = (float) r.nextGaussian() * 0.13f;
                v = band.transform(new Vector3f(Mth.cos(w), q, Mth.sin(w))).normalize();
            }
            float gross = dicht ? 0.10f + 0.09f * r.nextFloat() : 0.13f + 0.13f * r.nextFloat() * r.nextFloat() * 1.6f;
            int farbe = r.nextInt(3) == 0 ? s.farbeB() : r.nextInt(3) == 0 ? 0xFFFFFF : s.farbeA();
            stern(b, v, gross, r.nextFloat() * Mth.TWO_PI, farbe, 0.45f + 0.55f * r.nextFloat());
        }
        // Sternbilder: helle Sterne auf einem kurzen Weg, mit ganz feinen Linien
        for (int k = 0; k < s.bilder(); k++) {
            Vector3f ort = zufall(r);
            ort.x = Math.abs(ort.x) * (r.nextBoolean() ? 1 : -1);
            Vector3f weg = new Vector3f(ort).cross(zufall(r)).normalize();
            int punkte = 5 + r.nextInt(4);
            List<Vector3f> bild = new ArrayList<>();
            for (int i = 0; i < punkte; i++) {
                bild.add(new Vector3f(ort));
                float schritt = 0.055f + 0.075f * r.nextFloat();
                weg.rotateAxis((r.nextFloat() - 0.5f) * 2.3f, ort.x, ort.y, ort.z);
                ort.add(new Vector3f(weg).mul(schritt)).normalize();
                weg.sub(new Vector3f(ort).mul(weg.dot(ort))).normalize();
            }
            for (int i = 0; i < punkte; i++) {
                stern(b, bild.get(i), 0.30f + 0.17f * r.nextFloat(), Mth.PI / 4, i == 1 ? s.farbeB() : 0xFFFFFF, 1);
                if (i > 0) linie(b, bild.get(i - 1), bild.get(i), s.farbeA());
            }
            // ein Ast, damit es nicht nur eine Schlange ist
            if (punkte > 5) {
                Vector3f ast = new Vector3f(bild.get(2)).add(new Vector3f(bild.get(2)).cross(bild.get(3)).normalize().mul(0.09f)).normalize();
                stern(b, ast, 0.3f, Mth.PI / 4, 0xFFFFFF, 1);
                linie(b, bild.get(2), ast, s.farbeA());
            }
        }
        return hochladen(b);
    }

    private static Vector3f zufall(RandomSource r) {
        Vector3f v;
        do v = new Vector3f(r.nextFloat() * 2 - 1, r.nextFloat() * 2 - 1, r.nextFloat() * 2 - 1); while (v.lengthSquared() > 1 || v.lengthSquared() < 0.01f);
        return v.normalize();
    }

    private static void stern(BufferBuilder b, Vector3f v, float gross, float dreh, int farbe, float hell) {
        Lage l = Lage.von(v, (float) Math.toDegrees(dreh), 0);
        float f = 1 / 255f, r = (farbe >> 16 & 255) * f, g = (farbe >> 8 & 255) * f, bl = (farbe & 255) * f;
        for (int i = 0; i < 4; i++) {
            float x = i == 0 || i == 3 ? -gross : gross, y = i < 2 ? gross : -gross;
            b.addVertex(l.mitte().x + l.rechts().x * x + l.achse().x * y, l.mitte().y + l.rechts().y * x + l.achse().y * y, l.mitte().z + l.rechts().z * x + l.achse().z * y)
                    .setColor(r, g, bl, hell);
        }
    }

    private static void linie(BufferBuilder b, Vector3f a, Vector3f c, int farbe) {
        Vector3f quer = new Vector3f(a).cross(c).normalize().mul(0.055f), weg = new Vector3f(c).sub(a);
        // die Linie endet kurz vor den Sternen
        Vector3f p = new Vector3f(weg).mul(0.12f).add(a).mul(100), q = new Vector3f(weg).mul(0.88f).add(a).mul(100);
        float f = 1 / 255f, r = (farbe >> 16 & 255) * f, g = (farbe >> 8 & 255) * f, bl = (farbe & 255) * f;
        b.addVertex(p.x + quer.x, p.y + quer.y, p.z + quer.z).setColor(r, g, bl, 0.17f);
        b.addVertex(p.x - quer.x, p.y - quer.y, p.z - quer.z).setColor(r, g, bl, 0.17f);
        b.addVertex(q.x - quer.x, q.y - quer.y, q.z - quer.z).setColor(r, g, bl, 0.17f);
        b.addVertex(q.x + quer.x, q.y + quer.y, q.z + quer.z).setColor(r, g, bl, 0.17f);
    }

    private static void milchstrasse(Matrix4f m, Quaternionf drehung, Himmelsbild.Sterne s, float nacht) {
        Quaternionf q = new Quaternionf(drehung).mul(bandLage(s));
        float k = Math.min(1, nacht) * s.band() * 0.62f;
        float r = (s.bandFarbe() >> 16 & 255) / 255f * k, g = (s.bandFarbe() >> 8 & 255) / 255f * k, b = (s.bandFarbe() & 255) / 255f * k;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, MILCH);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int teile = 72;
        float hoch = 36;
        for (int i = 0; i < teile; i++) {
            float w0 = i * Mth.TWO_PI / teile, w1 = (i + 1) * Mth.TWO_PI / teile, u0 = 2f * i / teile, u1 = 2f * (i + 1) / teile;
            bandpunkt(buf, m, q, w0, hoch, u0, 0, r, g, b);
            bandpunkt(buf, m, q, w0, -hoch, u0, 1, r, g, b);
            bandpunkt(buf, m, q, w1, -hoch, u1, 1, r, g, b);
            bandpunkt(buf, m, q, w1, hoch, u1, 0, r, g, b);
        }
        Kugel.zeichne(buf);
    }

    private static void bandpunkt(BufferBuilder buf, Matrix4f m, Quaternionf q, float w, float y, float u, float v, float r, float g, float b) {
        Vector3f p = q.transform(new Vector3f(Mth.cos(w) * 100, y, Mth.sin(w) * 100));
        buf.addVertex(m, p.x, p.y, p.z).setUv(u, v).setColor(r, g, b, 1f);
    }

    // ------------------------------------------------------------------ Körper

    private static void planet(Matrix4f m, Planet p, Vector3f sonne, float tag, float regen, double uhr) {
        if (regen < 0.02f) return;
        Lage l = Lage.von(Kugel.richtung(p.richtung(), p.hoehe()), p.kippen(), p.ring() == null ? 8 : p.ring().oeffnen());
        RingMass r = p.ring() == null ? null : new RingMass(p.ring().innen() * p.radius(), p.ring().aussen() * p.radius());
        trabanten(m, p, l, sonne, tag, regen, uhr, true);
        if (r != null) Kugel.ring(m, l, r, p.radius(), RINGE[p.ring().bild()], sonne, tag, regen, true);
        Kugel.kugel(m, l, p.radius(), PLANETEN[p.bild()], (float) (-uhr / p.drehzeit() % 1), sonne, tag, regen, p.farbe(), true, 0, r);
        if (r != null) Kugel.ring(m, l, r, p.radius(), RINGE[p.ring().bild()], sonne, tag, regen, false);
        trabanten(m, p, l, sonne, tag, regen, uhr, false);
    }

    private static void trabanten(Matrix4f m, Planet p, Lage l, Vector3f sonne, float tag, float regen, double uhr, boolean hinten) {
        for (Trabant t : p.trabanten()) {
            double w = Math.toRadians(t.versatz() + 360 * uhr / t.umlauf());
            float c = (float) Math.cos(w), s = (float) Math.sin(w);
            if (c < 0 != hinten) continue;
            Vector3f ort = new Vector3f(l.vorn()).mul(c).add(new Vector3f(l.rechts()).mul(s)).mul(t.bahn() * p.radius()).add(l.mitte()).normalize();
            Kugel.kugel(m, Lage.von(ort, 0, 0), t.radius(), MONDE[t.bild()], (float) (w / Math.PI / 2), sonne, tag, regen, 0xFFFFFF, false, 0, null);
        }
    }

    private static void sonne(Matrix4f m, Himmelsbild h, Vector3f ort, double zeit, float dunkel, float regen, Vec3 himmel) {
        float g = h.sonne().groesse();
        int f = h.sonne().farbe();
        // Die Bildachse folgt der Bahn, so bleibt der Mond bei der Finsternis auf seiner Linie
        Lage l = lageAufBahn(ort);
        licht();
        float k = regen * (1 - 0.55f * dunkel);
        // Hinter einem Planeten verschwindet sie ganz, auch ihr Schein
        for (Planet p : h.planeten()) {
            float ab = new Vector3f(Kugel.richtung(p.richtung(), p.hoehe())).sub(ort).length() * Kugel.WEIT, rand = SONNE_KERN * g;
            k *= Mth.clamp((ab - p.radius() + rand) / (2 * rand), 0, 1);
        }
        Kugel.schild(m, l, SONNE_GROSS * g, SONNE, 0, 0, 1, 1, (f >> 16 & 255) / 255f * k, (f >> 8 & 255) / 255f * k, (f & 255) / 255f * k, 1);
        float v = Himmelsereignis.versatz(h.id(), zeit);
        if (Float.isNaN(v)) return;
        float kern = SONNE_KERN * g, hell = (float) Math.pow(dunkel, 4) * regen;
        if (hell > 0.01f) Kugel.schild(m, l, kern / 0.315f, KORONA, 0, 0, 1, 1, hell, hell, hell, 1);
        deckend();
        // Der Mond vor der Sonne ist so dunkel wie der Himmel daneben, bei Totalität fast schwarz
        float d = 1 - 0.75f * dunkel;
        Kugel.scheibe(m, l, 0, v * kern, kern * 1.03f, (float) himmel.x * d, (float) himmel.y * d, (float) himmel.z * d);
    }

    private static Lage lageAufBahn(Vector3f ort) {
        // Die Sonne läuft in der Ost-West-Ebene: „rechts“ zeigt nach Norden, „achse“ die Bahn entlang
        // (bei der kleinen Sonne der Wüste ist die Bahn geneigt, dann wird „rechts“ nachgestellt)
        Vector3f achse = new Vector3f(0, 0, -1).cross(ort).normalize(), rechts = new Vector3f(ort).cross(achse).normalize();
        return new Lage(new Vector3f(ort).mul(Kugel.WEIT), achse, rechts, new Vector3f(ort).negate());
    }

    /** Der Mond der Schrottwelt: ein großes Bruchstück und acht Brocken, die daneben treiben. */
    private static void zerbrochen(Matrix4f m, Mond mond, Vector3f ort, float tag, float da, double uhr) {
        float a = da * (1 - 0.38f * tag), g = mond.radius() / 0.92f;
        Lage l = Lage.von(ort, 0, 0);
        Kugel.schild(m, l, g, BRUCH, 0, 0, 1, 1, 1, 1, 1, a);
        RandomSource r = RandomSource.create(77);
        for (int i = 0; i < 22; i++) {
            int b = r.nextInt(8);
            float weg = (0.50f + 0.95f * r.nextFloat()) * mond.radius(), quer = (r.nextFloat() - 0.5f) * (0.65f + 0.5f * weg / mond.radius()) * mond.radius();
            float gross = mond.radius() * (i < 6 ? 0.15f + 0.13f * r.nextFloat() : 0.04f + 0.06f * r.nextFloat());
            float treiben = (float) Math.sin(uhr * (0.5 + r.nextFloat()) + i) * 0.03f * mond.radius(), dreh = (float) (r.nextFloat() * 360 + uhr * (r.nextFloat() - 0.5) * 60);
            // aus der Bruchkante hinaus: nach rechts oben
            float x = weg * 0.80f - quer * 0.60f + treiben, y = weg * 0.60f + quer * 0.80f + treiben * 0.5f;
            Vector3f o = new Vector3f(l.mitte()).add(new Vector3f(l.rechts()).mul(x)).add(new Vector3f(l.achse()).mul(y)).normalize();
            float u = b % 4 / 4f, v = b / 4 / 2f;
            Kugel.schild(m, Lage.von(o, dreh, 0), gross, TRUEMMER, u, v, u + 0.25f, v + 0.5f, 1, 1, 1, a);
        }
    }

    // ------------------------------------------------------------------ Polarlicht

    private static void polarlicht(Matrix4f m, Himmelsbild.Polarlicht p, float tag, float nacht, float regen, double uhr) {
        float k = (p.tags() ? 1 : Math.min(1, nacht)) * regen * p.staerke();
        if (k < 0.02f) return;
        // Am hellen Himmel würde addiertes Licht nur weiß, deshalb wird dort überdeckt
        boolean hell = tag > 0.35f;
        if (hell) deckend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int teile = 110;
        for (int s = 0; s < 4; s++) {
            double t = uhr * 1.6 + s * 41;
            float vorX = 0, vorZ = 0, vorH = 0, vorF = 0;
            for (int i = 0; i <= teile; i++) {
                double u = (double) i / teile * 2 - 1;
                float x = (float) (u * 190);
                float z = (float) (-62 - s * 30 + 26 * Math.sin(u * 3.1 + t * 0.23 + s) + 11 * Math.sin(u * 8.3 - t * 0.41) + 3.5 * Math.sin(u * 23 + t * 0.9));
                float stark = (float) (Mth.clamp(1.3 - Math.abs(u) * 1.5, 0, 1) * (0.45 + 0.55 * Math.sin(u * 9.7 + t * 0.7 + s * 2) * Math.sin(u * 4.1 - t * 0.31))
                        * (0.72 + 0.28 * Math.sin(u * 61 + t * 2.3)));
                float hoch = (float) (34 + 12 * Math.sin(u * 5.3 + t * 0.5 + s));
                stark = Math.max(0, stark) * k * (hell ? 1.35f : 0.62f);
                if (i > 0) vorhang(b, m, vorX, vorZ, vorH, vorF, x, z, hoch, stark, 46 + s * 7, p, hell);
                vorX = x;
                vorZ = z;
                vorH = hoch;
                vorF = stark;
            }
        }
        Kugel.zeichne(b);
        if (hell) licht();
    }

    private static float satt(float f) {
        return f * f * 0.9f;
    }

    private static void vorhang(BufferBuilder b, Matrix4f m, float x0, float z0, float h0, float s0, float x1, float z1, float h1, float s1, float y, Himmelsbild.Polarlicht p, boolean hell) {
        float ar = (p.farbeA() >> 16 & 255) / 255f, ag = (p.farbeA() >> 8 & 255) / 255f, ab = (p.farbeA() & 255) / 255f;
        if (hell) {
            // am hellen Himmel wirken nur satte Farben
            ar = satt(ar);
            ag = satt(ag);
            ab = satt(ab);
        }
        float br = (p.farbeB() >> 16 & 255) / 255f, bg = (p.farbeB() >> 8 & 255) / 255f, bb = (p.farbeB() & 255) / 255f;
        // unten ein weicher Saum, dann kräftig, nach oben in die zweite Farbe auslaufend
        float[] hoehe = {-0.12f, 0, 0.35f, 1}, deck = {0, 1, 0.52f, 0}, misch = {0, 0, 0.45f, 1};
        for (int i = 0; i < 3; i++) {
            for (int e = 0; e < 4; e++) {
                boolean rechts = e == 2 || e == 3;
                int j = e == 1 || e == 2 ? i + 1 : i;
                float q = misch[j], st = (rechts ? s1 : s0) * deck[j];
                b.addVertex(m, rechts ? x1 : x0, y + (rechts ? h1 : h0) * hoehe[j], rechts ? z1 : z0)
                        .setColor(Mth.lerp(q, ar, br), Mth.lerp(q, ag, bg), Mth.lerp(q, ab, bb), Mth.clamp(st, 0, 1));
            }
        }
    }
}
