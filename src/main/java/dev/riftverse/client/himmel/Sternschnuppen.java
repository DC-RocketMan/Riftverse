package dev.riftverse.client.himmel;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Sternschnuppen (M14-07): in gewöhnlichen Nächten ab und zu eine, in einer Sternschnuppennacht ein ganzer Regen. */
final class Sternschnuppen {
    private static final RandomSource R = RandomSource.create();
    private static final List<Spur> SPUREN = new ArrayList<>();
    private static final int[] FARBEN = {0xFFFFFF, 0xD0E4FF, 0xFFE6B8, 0xB8FFE2};

    private static final class Spur {
        final Vector3f ort, weg;
        final float tempo, lang, breit;
        final int farbe, dauer;
        int alter;

        Spur(Vector3f ausgang, boolean gross) {
            // Alle kommen ungefähr aus derselben Gegend des Himmels, wie bei einem echten Meteorstrom
            ort = Kugel.richtung(R.nextFloat() * 360, 22 + R.nextFloat() * 60);
            Vector3f w = new Vector3f(ort).sub(ausgang);
            w.sub(new Vector3f(ort).mul(w.dot(ort)));
            if (w.lengthSquared() < 0.01f) w.set(ort).cross(0, 1, 0);
            weg = w.normalize();
            tempo = (gross ? 1.5f : 2.2f) + R.nextFloat() * 1.6f;
            lang = gross ? 26 + R.nextFloat() * 16 : 9 + R.nextFloat() * 13;
            breit = gross ? 0.5f : 0.20f + R.nextFloat() * 0.16f;
            dauer = gross ? 34 : 12 + R.nextInt(12);
            farbe = FARBEN[R.nextInt(FARBEN.length)];
        }
    }

    private Sternschnuppen() {
    }

    static void leeren() {
        SPUREN.clear();
    }

    /** @param regen ist gerade Sternschnuppennacht */
    static void tick(boolean regen, boolean nacht) {
        SPUREN.removeIf(s -> ++s.alter > s.dauer);
        if (!nacht) return;
        Vector3f ausgang = Kugel.richtung(40, 64);
        if (regen) {
            for (int i = 0; i < 2; i++) if (R.nextInt(5) == 0) SPUREN.add(new Spur(ausgang, R.nextInt(16) == 0));
            // kurze Schauer
            if (R.nextInt(160) == 0) for (int i = 0; i < 9; i++) SPUREN.add(new Spur(ausgang, false));
        } else if (R.nextInt(900) == 0) {
            SPUREN.add(new Spur(ausgang, false));
        }
    }

    static void zeichnen(Matrix4f m, float teil, float nacht) {
        if (SPUREN.isEmpty() || nacht < 0.05f) return;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (Spur s : SPUREN) {
            float t = s.alter + teil, l = t / s.dauer;
            if (l >= 1) continue;
            float hell = Mth.clamp(l * 6, 0, 1) * Mth.clamp((1 - l) * 2.2f, 0, 1) * Math.min(1, nacht);
            Vector3f kopf = new Vector3f(s.ort).mul(100).add(new Vector3f(s.weg).mul(s.tempo * t));
            Vector3f ende = new Vector3f(kopf).sub(new Vector3f(s.weg).mul(Math.min(s.lang, s.tempo * t)));
            Vector3f quer = new Vector3f(s.ort).cross(s.weg).normalize();
            float r = (s.farbe >> 16 & 255) / 255f, g = (s.farbe >> 8 & 255) / 255f, bl = (s.farbe & 255) / 255f;
            streifen(b, m, kopf, ende, quer, s.breit * 2.6f, r, g, bl, hell * 0.18f);
            streifen(b, m, kopf, ende, quer, s.breit, r, g, bl, hell);
            // heller Kopf
            Vector3f vor = new Vector3f(kopf).add(new Vector3f(s.weg).mul(s.breit * 2));
            Vector3f nach = new Vector3f(kopf).sub(new Vector3f(s.weg).mul(s.breit * 2));
            streifen(b, m, vor, nach, quer, s.breit * 1.15f, 1, 1, 1, hell);
        }
        Kugel.zeichne(b);
    }

    private static void streifen(BufferBuilder b, Matrix4f m, Vector3f kopf, Vector3f ende, Vector3f quer, float breit, float r, float g, float bl, float a) {
        float x = quer.x * breit, y = quer.y * breit, z = quer.z * breit;
        b.addVertex(m, kopf.x + x, kopf.y + y, kopf.z + z).setColor(r, g, bl, a);
        b.addVertex(m, kopf.x - x, kopf.y - y, kopf.z - z).setColor(r, g, bl, a);
        b.addVertex(m, ende.x - x * 0.15f, ende.y - y * 0.15f, ende.z - z * 0.15f).setColor(r, g, bl, 0f);
        b.addVertex(m, ende.x + x * 0.15f, ende.y + y * 0.15f, ende.z + z * 0.15f).setColor(r, g, bl, 0f);
    }
}
