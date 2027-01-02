import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

/** Raytracer durch das Voxelfeld: Sonne mit Schatten, Umgebungsschatten an Kanten, Wasser, Nebel, nachts Blocklicht. */
final class Kamera {
    final Welt w;
    double ex, ey, ez, dx, dy, dz, rx, ry, rz, ux, uy, uz, tan;
    /** Mehr als 0: Parallelprojektion mit so vielen Blöcken Bildbreite. */
    double ortho;
    /** Schnitt: alles mit z >= cut wird weggelassen. */
    int cut;
    double nebelAb = 1e9, nebelBis = 2e9;
    boolean nacht;
    int himmel = 0x78A7FF, dunst = 0xC0D8FF;
    double lx, ly, lz;

    Kamera(Welt w) {
        this.w = w;
        cut = w.sz;
        sonne(215, 48);
    }

    void sonne(double az, double hoch) {
        double a = Math.toRadians(az), e = Math.toRadians(hoch);
        lx = Math.sin(a) * Math.cos(e); ly = Math.sin(e); lz = -Math.cos(a) * Math.cos(e);
    }

    /** Richtung wie im Spiel gedacht: az 0 = Norden, 90 = Osten; neig negativ = nach unten. */
    void blick(double x, double y, double z, double az, double neig, double fov) {
        ex = x; ey = y; ez = z;
        double a = Math.toRadians(az), n = Math.toRadians(neig);
        dx = Math.sin(a) * Math.cos(n); dy = Math.sin(n); dz = -Math.cos(a) * Math.cos(n);
        rx = Math.cos(a); ry = 0; rz = Math.sin(a);
        ux = ry * dz - rz * dy; uy = rz * dx - rx * dz; uz = rx * dy - ry * dx;
        tan = Math.tan(Math.toRadians(fov / 2));
    }

    void umkreise(double tx, double ty, double tz, double az, double neig, double abstand, double fov) {
        blick(0, 0, 0, az, neig, fov);
        ex = tx - dx * abstand; ey = ty - dy * abstand; ez = tz - dz * abstand;
    }

    BufferedImage bild(int breite, int hoehe, int ss) {
        BufferedImage b = new BufferedImage(breite, hoehe, BufferedImage.TYPE_INT_RGB);
        IntStream.range(0, hoehe).parallel().forEach(py -> {
            float[] c = new float[3];
            for (int px = 0; px < breite; px++) {
                double r = 0, g = 0, bl = 0;
                for (int s = 0; s < ss * ss; s++) {
                    double u = ((px + (s % ss + .5) / ss) / breite * 2 - 1), v = (1 - (py + (s / ss + .5) / ss) / hoehe * 2) * hoehe / breite;
                    if (ortho > 0) {
                        double o = ortho / 2;
                        strahl(ex + (rx * u + ux * v) * o, ey + (ry * u + uy * v) * o, ez + (rz * u + uz * v) * o, dx, dy, dz, c);
                    } else {
                        double X = dx + (rx * u + ux * v) * tan, Y = dy + (ry * u + uy * v) * tan, Z = dz + (rz * u + uz * v) * tan;
                        double l = Math.sqrt(X * X + Y * Y + Z * Z);
                        strahl(ex, ey, ez, X / l, Y / l, Z / l, c);
                    }
                    r += c[0]; g += c[1]; bl += c[2];
                }
                double k = 1.0 / (ss * ss);
                b.setRGB(px, py, srgb(r * k) << 16 | srgb(g * k) << 8 | srgb(bl * k));
            }
        });
        return b;
    }

    private static int srgb(double v) { return (int) Math.min(255, Math.max(0, Math.pow(Math.max(0, v), 1 / 2.2) * 255 + .5)); }
    private static final float[] LIN = new float[256];
    static { for (int i = 0; i < 256; i++) LIN[i] = (float) Math.pow(i / 255.0, 2.2); }

    private void himmel(double dy, float[] c) {
        double t = Math.min(1, Math.max(0, dy * 2.2 + .1));
        for (int i = 0; i < 3; i++) {
            int s = 16 - 8 * i;
            double v = LIN[(dunst >> s) & 255] * (1 - t) + LIN[(himmel >> s) & 255] * t;
            c[i] = (float) (nacht ? v * .03 + (i == 2 ? .012 : .004) : v);
        }
    }

    /** Farbe entlang eines Strahls. */
    private void strahl(double ox, double oy, double oz, double dx, double dy, double dz, float[] out) {
        himmel(dy, out);
        float hr = out[0], hg = out[1], hb = out[2];
        Treffer t = new Treffer();
        double dr = 1, dg = 1, db = 1, sr = 0, sg = 0, sb = 0, start = 0;
        for (int n = 0; n < 24; n++) {
            if (!lauf(ox, oy, oz, dx, dy, dz, start, 4000, false, t)) { sr += dr * hr; sg += dg * hg; sb += db * hb; break; }
            shade(ox + dx * t.t, oy + dy * t.t, oz + dz * t.t, t, out);
            double a = 1;
            Material.Art art = t.m.art;
            if (art == Material.Art.FLUESSIG) a = Math.min(.96, .55 + t.dick * .05);
            else if (art == Material.Art.GLAS) a = (t.farbe >>> 24) / 255.0 * .75 + .1;
            double f = Math.min(1, Math.max(0, (t.t - nebelAb) / (nebelBis - nebelAb)));
            f = f * f;
            sr += dr * a * (out[0] * (1 - f) + hr * f); sg += dg * a * (out[1] * (1 - f) + hg * f); sb += db * a * (out[2] * (1 - f) + hb * f);
            dr *= 1 - a; dg *= 1 - a; db *= 1 - a;
            if (dr < .03) break;
            start = t.ende;
        }
        out[0] = (float) sr; out[1] = (float) sg; out[2] = (float) sb;
    }

    static final class Treffer {
        double t, ende, dick, u, v;
        int x, y, z, nx, ny, nz, farbe;
        Material m;
        boolean schnitt;
    }

    private void shade(double px, double py, double pz, Treffer t, float[] c) {
        int f = t.farbe;
        c[0] = LIN[(f >> 16) & 255]; c[1] = LIN[(f >> 8) & 255]; c[2] = LIN[f & 255];
        Material m = t.m;
        double fl = Math.max(0, t.nx * lx + t.ny * ly + t.nz * lz);
        boolean kreuz = m.art == Material.Art.KREUZ;
        if (kreuz) fl = .75;
        double ao = 1;
        if (t.schnitt) {
            // Schnittfläche gleichmäßig hell, damit man die Schichten lesen kann
            for (int i = 0; i < 3; i++) c[i] *= nacht ? .25 : .8;
            return;
        }
        if (!kreuz && m.kisten == null) ao = ao(px, py, pz, t);
        double so = 0;
        if (fl > 0) {
            Treffer s = new Treffer();
            double e = .002;
            so = lauf(px + t.nx * e, py + t.ny * e, pz + t.nz * e, lx, ly, lz, kreuz ? .3 : 0, 700, true, s) ? 0 : fl;
        }
        double umg = .34 + .16 * (t.ny * .5 + .5);
        double bl = 0;
        if (w.licht != null) {
            int X = t.x + t.nx, Y = t.y + t.ny, Z = t.z + t.nz;
            if (X >= 0 && Y >= 0 && Z >= 0 && X < w.sx && Y < w.h && Z < w.sz) bl = Math.max(w.licht[(Y * w.sz + Z) * w.sx + X], w.licht[(t.y * w.sz + t.z) * w.sx + t.x]);
            bl = Math.pow(bl / 15.0, 1.8) * 1.1;
        }
        double r, g, b;
        if (nacht) {
            r = umg * .035 + so * .05 + bl; g = umg * .045 + so * .06 + bl * .82; b = umg * .085 + so * .11 + bl * .62;
        } else {
            r = umg * .92 + so * 1.02; g = umg * .98 + so * .96; b = umg * 1.12 + so * .84;
            r = Math.max(r, bl * .8); g = Math.max(g, bl * .75); b = Math.max(b, bl * .6);
        }
        if (m.leuchtet) { double g0 = .9; r = Math.max(r, g0); g = Math.max(g, g0); b = Math.max(b, g0); ao = 1; }
        c[0] *= r * ao; c[1] *= g * ao; c[2] *= b * ao;
    }

    /** Dunkle Ecken wie im Spiel, weich zwischen den vier Ecken der Fläche. */
    private double ao(double px, double py, double pz, Treffer t) {
        int X = t.x + t.nx, Y = t.y + t.ny, Z = t.z + t.nz;
        double a, b;
        int ax, ay, az, bx, by, bz;
        if (t.nx != 0) { a = py - t.y; b = pz - t.z; ax = 0; ay = 1; az = 0; bx = 0; by = 0; bz = 1; }
        else if (t.ny != 0) { a = px - t.x; b = pz - t.z; ax = 1; ay = 0; az = 0; bx = 0; by = 0; bz = 1; }
        else { a = px - t.x; b = py - t.y; ax = 1; ay = 0; az = 0; bx = 0; by = 1; bz = 0; }
        double sum = 0;
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) {
            int s = 0;
            boolean p = w.fest(X + ax * i, Y + ay * i, Z + az * i), q = w.fest(X + bx * j, Y + by * j, Z + bz * j);
            if (p) s++;
            if (q) s++;
            if ((p && q) || w.fest(X + ax * i + bx * j, Y + ay * i + by * j, Z + az * i + bz * j)) s++;
            sum += (1 - s * .2) * (i < 0 ? 1 - a : a) * (j < 0 ? 1 - b : b);
        }
        return Math.min(1, Math.max(.35, sum));
    }

    /** Läuft durch das Gitter, leere 8er-Würfel werden übersprungen. */
    private boolean lauf(double ox, double oy, double oz, double dx, double dy, double dz, double tA, double tB, boolean schatten, Treffer r) {
        double t0 = tA, t1 = tB;
        int n = 0;
        double[] o = {ox, oy, oz}, d = {dx, dy, dz}, hi = {w.sx, w.h, cut};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(d[i]) < 1e-12) { if (o[i] < 0 || o[i] >= hi[i]) return false; continue; }
            double a = -o[i] / d[i], b = (hi[i] - o[i]) / d[i];
            if (a > b) { double q = a; a = b; b = q; }
            if (a > t0) { t0 = a; n = i + 1; }
            t1 = Math.min(t1, b);
        }
        if (t0 >= t1) return false;
        boolean rand = n != 0;
        double t = t0;
        int sx = dx >= 0 ? 1 : -1, sy = dy >= 0 ? 1 : -1, sz = dz >= 0 ? 1 : -1;
        double ix = 1 / (dx == 0 ? 1e-30 : dx), iy = 1 / (dy == 0 ? 1e-30 : dy), iz = 1 / (dz == 0 ? 1e-30 : dz);
        double e = t + 1e-7;
        int x = kl(ox + dx * e, w.sx), y = kl(oy + dy * e, w.h), z = kl(oz + dz * e, cut);
        double startKern = tA > 0 ? tA + 1e-6 : -1;
        while (t < t1) {
            if (w.brick[((y >> 3) * w.bz + (z >> 3)) * w.bx + (x >> 3)] == 0) {
                double qx = (((x >> 3) + (sx > 0 ? 1 : 0)) * 8 - ox) * ix, qy = (((y >> 3) + (sy > 0 ? 1 : 0)) * 8 - oy) * iy, qz = (((z >> 3) + (sz > 0 ? 1 : 0)) * 8 - oz) * iz;
                double q = Math.min(qx, Math.min(qy, qz));
                n = q == qx ? 1 : q == qy ? 2 : 3;
                rand = false;
                t = Math.max(q, t + 1e-6);
                if (t >= t1) return false;
                double m = t + 1e-6;
                int gx = x >> 3, gy = y >> 3, gz = z >> 3;
                x = n == 1 ? (gx + (sx > 0 ? 1 : 0)) * 8 - (sx > 0 ? 0 : 1) : kl(ox + dx * m, w.sx);
                y = n == 2 ? (gy + (sy > 0 ? 1 : 0)) * 8 - (sy > 0 ? 0 : 1) : kl(oy + dy * m, w.h);
                z = n == 3 ? (gz + (sz > 0 ? 1 : 0)) * 8 - (sz > 0 ? 0 : 1) : kl(oz + dz * m, cut);
                if (x < 0 || y < 0 || z < 0 || x >= w.sx || y >= w.h || z >= cut) return false;
                continue;
            }
            double nxT = ((x + (sx > 0 ? 1 : 0)) - ox) * ix, nyT = ((y + (sy > 0 ? 1 : 0)) - oy) * iy, nzT = ((z + (sz > 0 ? 1 : 0)) - oz) * iz;
            double next = Math.min(nxT, Math.min(nyT, nzT));
            Material m = w.mat[w.v[(y * w.sz + z) * w.sx + x] & 0xFFFF];
            if (m.art != Material.Art.LUFT && next > startKern) {
                r.m = m; r.x = x; r.y = y; r.z = z;
                r.nx = n == 1 ? -sx : 0; r.ny = n == 2 ? -sy : 0; r.nz = n == 3 ? -sz : 0;
                r.schnitt = rand && n == 3 && cut < w.sz && sz < 0;
                if (treffe(ox, oy, oz, dx, dy, dz, t, next, schatten, m, r)) return true;
            }
            t = next;
            rand = false;
            if (next == nxT) { x += sx; n = 1; if (x < 0 || x >= w.sx) return false; }
            else if (next == nyT) { y += sy; n = 2; if (y < 0 || y >= w.h) return false; }
            else { z += sz; n = 3; if (z < 0 || z >= cut) return false; }
        }
        return false;
    }

    private static int kl(double v, int max) { return Math.max(0, Math.min(max - 1, (int) Math.floor(v))); }

    private boolean treffe(double ox, double oy, double oz, double dx, double dy, double dz, double t, double next, boolean schatten, Material m, Treffer r) {
        switch (m.art) {
            case VOLL, LAUB, GLAS -> {
                if (schatten) return m.art != Material.Art.GLAS;
                r.t = Math.max(t, 0); r.ende = next;
                farbe(ox, oy, oz, dx, dy, dz, m, r);
                if (m.art == Material.Art.LAUB && (r.farbe >>> 24) < 40) r.farbe = Material.mal(r.farbe, .55);
                return true;
            }
            case FLUESSIG -> {
                if (schatten) return false;
                r.t = Math.max(t, 0);
                // bis zum Ende des Wassers durchlaufen
                double q = next;
                int k = 0;
                for (; k < 40; k++) {
                    double g = q + 1e-6;
                    int X = (int) Math.floor(ox + dx * g), Y = (int) Math.floor(oy + dy * g), Z = (int) Math.floor(oz + dz * g);
                    if (Z >= cut || w.m(X, Y, Z) != m) break;
                    q = Math.min(rand(ox, dx, X, g), Math.min(rand(oy, dy, Y, g), rand(oz, dz, Z, g)));
                }
                r.ende = q; r.dick = q - r.t;
                farbe(ox, oy, oz, dx, dy, dz, m, r);
                return true;
            }
            case KREUZ -> {
                if (schatten) return false;
                double best = 1e18;
                double lx = ox - r.x, ly = oy - r.y, lz = oz - r.z;
                for (int k = 0; k < 2; k++) {
                    double nen = k == 0 ? dx - dz : dx + dz;
                    if (Math.abs(nen) < 1e-9) continue;
                    double q = k == 0 ? (lz - lx) / nen : (1 - lx - lz) / nen;
                    if (q < t - 1e-6 || q > next + 1e-6 || q < 0 || q >= best) continue;
                    double u = lx + dx * q, v = ly + dy * q + m.tief;
                    if (v >= 1) continue;
                    int tx = kl(u * 16, 16), ty = kl((1 - v) * 16, 16);
                    int c = m.seite[ty * 16 + tx];
                    if ((c >>> 24) < 100) continue;
                    best = q; r.farbe = toenen(c, r.x, r.z);
                }
                if (best > 1e17) return false;
                r.t = best; r.ende = next; r.nx = 0; r.ny = 1; r.nz = 0;
                return true;
            }
            default -> {
                // Pflanze, die vom Block darüber in diese dünne Schicht herabreicht
                Material pfl = m.schicht ? w.m(r.x, r.y + 1, r.z) : null;
                if (pfl != null && pfl.tief > 0 && !schatten && pflanze(ox, oy, oz, dx, dy, dz, t, next, pfl, m.kisten[0][4], r)) return true;
                double best = 1e18;
                int bn = 0;
                double[] o = {ox - r.x, oy - r.y, oz - r.z}, d = {dx, dy, dz};
                for (float[] k : m.kisten) {
                    double a = -1e18, b = 1e18;
                    int na = 0;
                    boolean weg = false;
                    for (int i = 0; i < 3; i++) {
                        if (Math.abs(d[i]) < 1e-12) { if (o[i] < k[i] || o[i] > k[i + 3]) weg = true; continue; }
                        double p = (k[i] - o[i]) / d[i], q = (k[i + 3] - o[i]) / d[i];
                        if (p > q) { double s = p; p = q; q = s; }
                        if (p > a) { a = p; na = i + 1; }
                        b = Math.min(b, q);
                    }
                    if (weg || a > b || a < t - 1e-6 || a < 1e-6 || a >= best) continue;
                    best = a; bn = na;
                }
                if (best > 1e17) return false;
                if (schatten) return true;
                r.t = best; r.ende = next; r.schnitt = false;
                r.nx = bn == 1 ? (dx > 0 ? -1 : 1) : 0; r.ny = bn == 2 ? (dy > 0 ? -1 : 1) : 0; r.nz = bn == 3 ? (dz > 0 ? -1 : 1) : 0;
                farbe(ox, oy, oz, dx, dy, dz, m, r);
                return true;
            }
        }
    }

    private static double rand(double o, double d, int c, double g) {
        if (Math.abs(d) < 1e-12) return 1e18;
        return Math.max(g, (c + (d > 0 ? 1 : 0) - o) / d);
    }

    private void farbe(double ox, double oy, double oz, double dx, double dy, double dz, Material m, Treffer r) {
        double px = ox + dx * r.t - r.x, py = oy + dy * r.t - r.y, pz = oz + dz * r.t - r.z, u, v;
        int[] tex;
        if (r.ny != 0) { u = px; v = pz; tex = r.ny > 0 ? m.oben : m.unten; }
        else if (r.nx != 0) { u = pz; v = 1 - py; tex = m.seite; }
        else { u = px; v = 1 - py; tex = m.seite; }
        r.farbe = toenen(tex[kl(v * 16, 16) * 16 + kl(u * 16, 16)], r.x, r.z);
    }

    /** Gras-, Laub- und Sandfarbe des Bioms an dieser Spalte. */
    private int toenen(int c, int x, int z) {
        int a = c >>> 24;
        if (w.gras == null || a != 254 && a != 253) return c;
        int t = (a == 254 ? w.gras : w.laub)[Math.max(0, Math.min(w.sz - 1, z)) * w.sx + Math.max(0, Math.min(w.sx - 1, x))];
        return 0xFF000000 | (c >> 16 & 255) * (t >> 16 & 255) / 255 << 16 | (c >> 8 & 255) * (t >> 8 & 255) / 255 << 8 | (c & 255) * (t & 255) / 255;
    }

    private boolean pflanze(double ox, double oy, double oz, double dx, double dy, double dz, double t, double next, Material p, double boden, Treffer r) {
        double lx = ox - r.x, ly = oy - r.y, lz = oz - r.z, best = 1e18;
        for (int k = 0; k < 2; k++) {
            double nen = k == 0 ? dx - dz : dx + dz;
            if (Math.abs(nen) < 1e-9) continue;
            double q = k == 0 ? (lz - lx) / nen : (1 - lx - lz) / nen;
            if (q < t - 1e-6 || q > next + 1e-6 || q < 0 || q >= best) continue;
            double u = lx + dx * q, h = ly + dy * q, v = h - 1 + p.tief;
            if (h < boden || v < 0 || v >= 1) continue;
            int c = p.seite[kl((1 - v) * 16, 16) * 16 + kl(u * 16, 16)];
            if ((c >>> 24) < 100) continue;
            best = q;
            r.farbe = toenen(c, r.x, r.z);
        }
        if (best > 1e17) return false;
        r.t = best; r.ende = next; r.nx = 0; r.ny = 1; r.nz = 0; r.m = p;
        return true;
    }
}
