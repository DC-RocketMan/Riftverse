package dev.riftverse.client.himmel;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Zeichnet Monde, Planeten und Ringe als echte Körper auf die Himmelskugel: mit Tag- und Nachtseite, Ringschatten auf dem
 * Planeten und Planetenschatten auf dem Ring. Die Texturen sind Karten (Länge × Breite).
 */
final class Kugel {
    /** Radius der Himmelskugel. */
    static final float WEIT = 100;
    private static final int LAENGEN = 56, BREITEN = 28;
    private static final float[] COS_L = new float[LAENGEN + 1], SIN_L = new float[LAENGEN + 1], COS_B = new float[BREITEN + 1], SIN_B = new float[BREITEN + 1];

    static {
        for (int i = 0; i <= LAENGEN; i++) {
            double w = Math.PI * 2 * i / LAENGEN;
            COS_L[i] = (float) Math.cos(w);
            SIN_L[i] = (float) Math.sin(w);
        }
        for (int i = 0; i <= BREITEN; i++) {
            double w = Math.PI * (0.5 - (double) i / BREITEN);
            COS_B[i] = (float) Math.cos(w);
            SIN_B[i] = (float) Math.sin(w);
        }
    }

    private Kugel() {
    }

    /** Richtung aus Himmelsrichtung (von Norden im Uhrzeigersinn) und Höhe, in Grad. */
    static Vector3f richtung(double von, double hoehe) {
        double r = Math.toRadians(von), h = Math.toRadians(hoehe);
        return new Vector3f((float) (Math.sin(r) * Math.cos(h)), (float) Math.sin(h), (float) (-Math.cos(r) * Math.cos(h)));
    }

    /**
     * Lage eines Körpers: Mittelpunkt, Drehachse und zwei Achsen in der Äquatorebene ({@code vorn} zeigt zum Betrachter).
     */
    record Lage(Vector3f mitte, Vector3f achse, Vector3f rechts, Vector3f vorn) {
        /**
         * @param kippen  Achse in der Himmelsebene gedreht, in Grad
         * @param oeffnen Achse zum Betrachter geneigt, in Grad (so sieht man auf den Ring)
         */
        static Lage von(Vector3f richtung, float kippen, float oeffnen) {
            Vector3f hilfe = Math.abs(richtung.y) > 0.98f ? new Vector3f(0, 0, -1) : new Vector3f(0, 1, 0);
            Vector3f r = new Vector3f(richtung).cross(hilfe).normalize(), o = new Vector3f(r).cross(richtung).normalize();
            float k = (float) Math.toRadians(kippen), q = (float) Math.toRadians(oeffnen);
            Vector3f achse = new Vector3f(o).mul(Mth.cos(k)).add(new Vector3f(r).mul(Mth.sin(k)));
            Vector3f rechts = new Vector3f(r).mul(Mth.cos(k)).sub(new Vector3f(o).mul(Mth.sin(k)));
            Vector3f v = new Vector3f(richtung).negate();
            Vector3f a2 = new Vector3f(achse).mul(Mth.cos(q)).add(new Vector3f(v).mul(Mth.sin(q)));
            Vector3f v2 = new Vector3f(v).mul(Mth.cos(q)).sub(new Vector3f(achse).mul(Mth.sin(q)));
            return new Lage(new Vector3f(richtung).mul(WEIT), a2, rechts, v2);
        }
    }

    /** Ring in denselben Maßen wie der Planet (Himmelsradien). */
    record RingMass(float innen, float aussen) {
    }

    /**
     * @param drehung Drehung um die Achse, 0 bis 1
     * @param licht   Richtung zur Sonne
     * @param tag     Helligkeit des Himmels: am Tag verschwindet die Nachtseite im Blau
     * @param weich   Lufthülle: Das Licht reicht um den Planeten herum, und am Tag bleibt er als Ganzes blass zu sehen
     * @param glimmen Mindesthelligkeit (Glutmonde leuchten selbst)
     */
    static void kugel(Matrix4f m, Lage l, float radius, ResourceLocation bild, float drehung, Vector3f licht, float tag, float alpha, int farbe,
                      boolean weich, float glimmen, @Nullable RingMass ring) {
        float fr = (farbe >> 16 & 255) / 255f, fg = (farbe >> 8 & 255) / 255f, fb = (farbe & 255) / 255f;
        int breit = LAENGEN + 1;
        float[] px = new float[breit * (BREITEN + 1)], py = new float[px.length], pz = new float[px.length], hell = new float[px.length];
        boolean[] sicht = new boolean[px.length];
        float an = licht.dot(l.achse);
        for (int b = 0; b <= BREITEN; b++) {
            for (int i = 0; i <= LAENGEN; i++) {
                float cl = COS_B[b] * COS_L[i], sl = COS_B[b] * SIN_L[i], h = SIN_B[b];
                float nx = l.vorn.x * cl + l.rechts.x * sl + l.achse.x * h;
                float ny = l.vorn.y * cl + l.rechts.y * sl + l.achse.y * h;
                float nz = l.vorn.z * cl + l.rechts.z * sl + l.achse.z * h;
                int k = b * breit + i;
                px[k] = l.mitte.x + nx * radius;
                py[k] = l.mitte.y + ny * radius;
                pz[k] = l.mitte.z + nz * radius;
                float zum = -(nx * px[k] + ny * py[k] + nz * pz[k]) / WEIT;
                sicht[k] = zum > 0;
                float lichtWinkel = nx * licht.x + ny * licht.y + nz * licht.z;
                float s = Mth.clamp(weich ? lichtWinkel * 1.05f + 0.42f : lichtWinkel * 1.7f + 0.14f, 0, 1) * (0.68f + 0.32f * Mth.clamp(zum, 0, 1));
                // Durch die helle Luft davor wirkt ein Planet am Tag nie dunkler als der Himmel
                if (weich) s = Mth.lerp(tag, s, 0.80f + 0.20f * s);
                if (ring != null && Math.abs(an) > 0.02f) {
                    // Strahl zur Sonne: Trifft er den Ring, liegt dieser Punkt im Ringschatten
                    float t = -h / an;
                    if (t > 0) {
                        float qx = nx + licht.x * t, qy = ny + licht.y * t, qz = nz + licht.z * t;
                        float d = Mth.sqrt(qx * qx + qy * qy + qz * qz) * radius;
                        float saum = (ring.aussen - ring.innen) * 0.12f;
                        float im = Mth.clamp((d - ring.innen) / saum, 0, 1) * Mth.clamp((ring.aussen - d) / saum, 0, 1);
                        s *= 1 - 0.58f * im;
                    }
                }
                hell[k] = Math.max(s, glimmen);
            }
        }
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, bild);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int b = 0; b < BREITEN; b++) {
            for (int i = 0; i < LAENGEN; i++) {
                int k = b * breit + i;
                if (!sicht[k] && !sicht[k + 1] && !sicht[k + breit] && !sicht[k + breit + 1]) continue;
                punkt(buf, m, px, py, pz, hell, k, i, b, drehung, tag, alpha, fr, fg, fb);
                punkt(buf, m, px, py, pz, hell, k + breit, i, b + 1, drehung, tag, alpha, fr, fg, fb);
                punkt(buf, m, px, py, pz, hell, k + breit + 1, i + 1, b + 1, drehung, tag, alpha, fr, fg, fb);
                punkt(buf, m, px, py, pz, hell, k + 1, i + 1, b, drehung, tag, alpha, fr, fg, fb);
            }
        }
        zeichne(buf);
    }

    private static void punkt(BufferBuilder buf, Matrix4f m, float[] x, float[] y, float[] z, float[] hell, int k, int i, int b, float drehung,
                              float tag, float alpha, float fr, float fg, float fb) {
        float h = hell[k];
        float a = alpha * ((float) Math.sqrt(h) * (1 - 0.36f * tag) + (1 - (float) Math.sqrt(h)) * (1 - tag) * 0.97f);
        float c = 0.03f + 0.97f * h;
        buf.addVertex(m, x[k], y[k], z[k]).setUv((float) i / LAENGEN + drehung, (float) b / BREITEN).setColor(fr * c, fg * c, fb * c, Mth.clamp(a, 0, 1));
    }

    /**
     * Die hintere oder vordere Hälfte eines Rings.
     *
     * @param planet Radius des Planeten, der seinen Schatten auf den Ring wirft
     */
    static void ring(Matrix4f m, Lage l, RingMass r, float planet, ResourceLocation bild, Vector3f licht, float tag, float alpha, boolean hinten) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, bild);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int teile = 120, stufen = 5;
        for (int i = 0; i < teile; i++) {
            // vorn = zum Betrachter: dort ist cos > 0
            float w0 = Mth.TWO_PI * i / teile, w1 = Mth.TWO_PI * (i + 1) / teile;
            if (Mth.cos((w0 + w1) / 2) < 0 != hinten) continue;
            for (int s = 0; s < stufen; s++) {
                float t0 = (float) s / stufen, t1 = (float) (s + 1) / stufen;
                ringpunkt(buf, m, l, w0, t0, r, planet, licht, tag, alpha);
                ringpunkt(buf, m, l, w0, t1, r, planet, licht, tag, alpha);
                ringpunkt(buf, m, l, w1, t1, r, planet, licht, tag, alpha);
                ringpunkt(buf, m, l, w1, t0, r, planet, licht, tag, alpha);
            }
        }
        zeichne(buf);
    }

    private static void ringpunkt(BufferBuilder buf, Matrix4f m, Lage l, float w, float t, RingMass r, float planet, Vector3f licht, float tag, float alpha) {
        float d = Mth.lerp(t, r.innen, r.aussen), c = Mth.cos(w) * d, s = Mth.sin(w) * d;
        float x = l.vorn.x * c + l.rechts.x * s, y = l.vorn.y * c + l.rechts.y * s, z = l.vorn.z * c + l.rechts.z * s;
        float zu = x * licht.x + y * licht.y + z * licht.z, hell = 1;
        if (zu < 0) {
            float qx = x - licht.x * zu, qy = y - licht.y * zu, qz = z - licht.z * zu;
            float ab = Mth.sqrt(qx * qx + qy * qy + qz * qz) / planet;
            hell = Mth.clamp((ab - 0.94f) / 0.12f, 0.10f, 1);
        }
        buf.addVertex(m, l.mitte.x + x, l.mitte.y + y, l.mitte.z + z).setUv(t, 0.5f)
                .setColor(hell, hell, hell, alpha * (1 - 0.4f * tag) * (tag > 0.5f ? 0.35f + 0.65f * hell : 1));
    }

    /** Ein ebenes Bild am Himmel; {@code u0 … v1} schneiden es aus der Textur. */
    static void schild(Matrix4f m, Lage l, float groesse, ResourceLocation bild, float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, bild);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        ecke(buf, m, l, -groesse, groesse, u0, v0, r, g, b, a);
        ecke(buf, m, l, -groesse, -groesse, u0, v1, r, g, b, a);
        ecke(buf, m, l, groesse, -groesse, u1, v1, r, g, b, a);
        ecke(buf, m, l, groesse, groesse, u1, v0, r, g, b, a);
        zeichne(buf);
    }

    private static void ecke(BufferBuilder buf, Matrix4f m, Lage l, float re, float ob, float u, float v, float r, float g, float b, float a) {
        buf.addVertex(m, l.mitte.x + l.rechts.x * re + l.achse.x * ob, l.mitte.y + l.rechts.y * re + l.achse.y * ob, l.mitte.z + l.rechts.z * re + l.achse.z * ob)
                .setUv(u, v).setColor(r, g, b, a);
    }

    /** Eine einfarbige Scheibe (der dunkle Mond bei einer Finsternis). */
    static void scheibe(Matrix4f m, Lage l, float re, float ob, float radius, float r, float g, float b) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        for (int i = -1; i <= 48; i++) {
            float w = Mth.TWO_PI * i / 48, x = re + (i < 0 ? 0 : Mth.cos(w) * radius), y = ob + (i < 0 ? 0 : Mth.sin(w) * radius);
            buf.addVertex(m, l.mitte.x + l.rechts.x * x + l.achse.x * y, l.mitte.y + l.rechts.y * x + l.achse.y * y, l.mitte.z + l.rechts.z * x + l.achse.z * y)
                    .setColor(r, g, b, 1f);
        }
        zeichne(buf);
    }

    static void zeichne(BufferBuilder buf) {
        MeshData netz = buf.build();
        if (netz != null) BufferUploader.drawWithShader(netz);
    }
}
