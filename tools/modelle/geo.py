"""Werkzeug für GeckoLib-Modelle: beschreibt ein Tier in Python und schreibt daraus Modell (geo.json), Animationen
(animation.json) und beide Texturen (Grundbild und Leuchtbild). `vorschau()` zeichnet das Tier ohne Minecraft.

Koordinaten wie in Blockbench: 16 Einheiten = 1 Block, y zeigt nach oben, das Tier schaut nach Norden (−z). Die Rechnung
folgt GeckoLib 4 (BakedModelFactory, RenderUtil), damit Vorschau und Spiel gleich aussehen. Die erzeugten geo.json lassen
sich in Blockbench öffnen und dort weiter bearbeiten.
"""
import json
import math
import os
import random

import numpy as np
from PIL import Image

WURZEL = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..')
RES = os.path.join(WURZEL, 'src', 'main', 'resources', 'assets', 'riftverse')


# ------------------------------------------------------------------ Farben und Rauschen
def rgb(h):
    h = h.lstrip('#')
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], float)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return a * (1 - t) + b * t


def _gitter(ix, iy, iz, salz):
    n = (ix * 374761393 + iy * 668265263 + iz * 2147483647 + salz * 1274126177) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def rausch(p, skala=4.0, salz=0):
    """Weiches 3D-Rauschen 0 bis 1; hängt nur an der Stelle im Raum, läuft also über Kanten von Kästen hinweg."""
    q = [c / skala for c in p]
    i = [math.floor(c) for c in q]
    f = [(c - k) for c, k in zip(q, i)]
    f = [c * c * (3 - 2 * c) for c in f]
    s = 0.0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1):
                w = (f[0] if a else 1 - f[0]) * (f[1] if b else 1 - f[1]) * (f[2] if c else 1 - f[2])
                s += w * _gitter(i[0] + a, i[1] + b, i[2] + c, salz)
    return s


def korn(p, salz=0):
    """Hartes Rauschen 0 bis 1 pro Texel."""
    return _gitter(math.floor(p[0] * 1.01), math.floor(p[1] * 1.01), math.floor(p[2] * 1.01), salz)


# ------------------------------------------------------------------ Modell
class Kasten:
    def __init__(self, von, gr, stoff, rot, pivot, inflate, name):
        self.von, self.gr, self.stoff, self.rot, self.pivot, self.inflate, self.name = von, gr, stoff, rot, pivot, inflate, name
        self.uv = None
        self.achse = None   # Anfang und Ende, wenn der Kasten ein Glied ist


    def mitte_z(self, y):
        """Mitte eines schräg stehenden Glieds in der Höhe y (für Linien, die an Beinen hinunterlaufen)."""
        if not self.achse:
            return self.von[2] + self.gr[2] / 2
        (_, y0, z0), (_, y1, z1) = self.achse
        return z0 if y0 == y1 else z0 + (z1 - z0) * max(0, min(1, (y - y0) / (y1 - y0)))


class Knochen:
    def __init__(self, name, pivot, eltern, rot):
        self.name, self.pivot, self.eltern, self.rot, self.kaesten = name, pivot, eltern, rot or (0, 0, 0), []


class Modell:
    """Ein Tier. `stoff` eines Kastens ist eine Funktion (p, n, i) → (Farbe oder None, Leuchtfarbe oder None)."""

    def __init__(self, name, breite, hoehe_blocks):
        self.name, self.breite, self.hoehe = name, breite, hoehe_blocks
        self.knochen, self.reihen, self.anims = {}, [], {}
        self.tw = self.th = 0

    def bone(self, name, pivot, eltern=None, rot=None):
        k = Knochen(name, pivot, eltern, rot)
        self.knochen[name] = k
        self.reihen.append(k)
        return name

    def box(self, knochen, von, gr, stoff, rot=None, pivot=None, inflate=0.0, name=''):
        k = Kasten(tuple(von), tuple(gr), stoff, rot, pivot or tuple(v + g / 2 for v, g in zip(von, gr)), inflate, name)
        self.knochen[knochen].kaesten.append(k)

    def paar(self, knochen, von, gr, stoff, rot=None, pivot=None, inflate=0.0):
        """Kasten und sein Spiegelbild an der x-Achse am selben Knochen."""
        self.box(knochen, von, gr, stoff, rot, pivot, inflate)
        v2 = (-von[0] - gr[0], von[1], von[2])
        r2 = (rot[0], -rot[1], -rot[2]) if rot else None
        p2 = (-pivot[0], pivot[1], pivot[2]) if pivot else None
        self.box(knochen, v2, gr, stoff, r2, p2, inflate)

    def stab(self, knochen, a, b, breit, hoch, stoff, name='', ueber=0.6, kante=0.0):
        """Glied von Punkt a nach Punkt b in beliebiger Richtung. `breit` quer, `hoch` in der dritten Richtung, `ueber` lässt
        die Enden ineinanderlaufen. Mit `kante` > 0 wird der Querschnitt achteckig (zwei gekreuzte Kästen)."""
        d = [q - p for p, q in zip(a, b)]
        lang = math.sqrt(sum(c * c for c in d))
        d = [c / lang for c in d]
        rot = (math.degrees(math.asin(max(-1, min(1, -d[1])))), math.degrees(math.atan2(-d[0], -d[2])) if abs(d[0]) + abs(d[2]) > 1e-6 else 0, 0)
        # genau nach hinten gerichtete Glieder: nicht um die Hochachse drehen, sondern umgekehrt bauen
        if d[2] > 0 and abs(d[1]) < 0.98:
            return self.stab(knochen, b, a, breit, hoch, stoff, name, ueber, kante)
        l2 = lang + 2 * ueber
        def leg(w, h):
            self.box(knochen, (a[0] - w / 2, a[1] - h / 2, a[2] - lang - ueber), (w, h, max(1, round(l2))), stoff, rot, tuple(a), name=name)
            self.knochen[knochen].kaesten[-1].achse = (a, b)
        if kante:
            leg(breit, hoch * (1 - kante))
            leg(breit * (1 - kante), hoch)
        else:
            leg(breit, hoch)

    def schlauch(self, knochen, punkte, stoff, name=''):
        """Runder Körper entlang einer Linie in der Mittelebene. Punkte: (y, z, halbe Breite, halbe Höhe), von hinten nach vorn."""
        for (y0, z0, w0, h0), (y1, z1, w1, h1) in zip(punkte, punkte[1:]):
            w, h = (w0 + w1), (h0 + h1)
            for fw, fh in ((1, 0.5), (0.8, 0.8), (0.48, 1)):
                self.stab(knochen, (0, y0, z0), (0, y1, z1), w * fw, h * fh, stoff, name)

    # -------------------------------------------------------------- UV
    def packen(self):
        """Verteilt die Kästen (Box-UV) auf eine möglichst kleine Textur mit Zweierpotenzen."""
        alle = [k for b in self.reihen for k in b.kaesten]
        masse = []
        for k in alle:
            x, y, z = (math.floor(g) for g in k.gr)
            masse.append((max(1, 2 * (x + z)), max(1, y + z), k))
        masse.sort(key=lambda m: (-m[1], -m[0]))
        for tw, th in ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512)):
            if self._regale(masse, tw, th):
                self.tw, self.th = tw, th
                return
        raise ValueError('Textur zu klein für ' + self.name)

    @staticmethod
    def _regale(masse, tw, th):
        regale, y = [], 0
        for w, h, k in masse:
            for r in regale:
                if h <= r[1] and r[2] + w <= tw:
                    k.uv = (r[2], r[0])
                    r[2] += w
                    break
            else:
                if y + h > th or w > tw:
                    return False
                k.uv = (0, y)
                regale.append([y, h, w])
                y += h
        return True

    def flaechen(self, k):
        """Sechs Flächen eines Kastens wie in GeckoLib: (4 Ecken, 4 UV in Pixeln, Normale)."""
        f, (ox, oy, oz), (sx, sy, sz) = k.inflate, k.von, k.gr
        x0, x1 = -(ox + sx) - f, -ox + f
        y0, y1, z0, z1 = oy - f, oy + sy + f, oz - f, oz + sz + f
        TLB, TRB, TLF, TRF = (x0, y1, z0), (x0, y1, z1), (x1, y1, z0), (x1, y1, z1)
        BLB, BRB, BLF, BRF = (x0, y0, z0), (x0, y0, z1), (x1, y0, z0), (x1, y0, z1)
        X, Y, Z = (math.floor(g) for g in k.gr)
        u, v = k.uv
        roh = [((TRB, TLB, BLB, BRB), (u + Z + X, v + Z, Z, Y), (-1, 0, 0)), ((TLF, TRF, BRF, BLF), (u, v + Z, Z, Y), (1, 0, 0)),
               ((TLB, TLF, BLF, BLB), (u + Z, v + Z, X, Y), (0, 0, -1)), ((TRF, TRB, BRB, BRF), (u + 2 * Z + X, v + Z, X, Y), (0, 0, 1)),
               ((TRB, TRF, TLF, TLB), (u + Z, v, X, Z), (0, 1, 0)), ((BLB, BLF, BRF, BRB), (u + Z + X, v + Z, X, -Z), (0, -1, 0))]
        out = []
        for ecken, (a, b, w, h), n in roh:
            if w == 0 or h == 0:
                continue
            # Ohne Spiegelung vertauscht GeckoLib u und u + Breite
            out.append((np.array(ecken, float), np.array([(a + w, b), (a, b), (a, b + h), (a + w, b + h)], float), np.array(n, float)))
        return out

    # -------------------------------------------------------------- Textur
    def malen(self):
        """Malt jedes Texel mit der Stofffunktion an seiner Stelle im Raum (Ruhehaltung mit gedrehtem Kasten, ohne Knochendrehung)."""
        grund = np.zeros((self.th, self.tw, 4), np.uint8)
        licht = np.zeros((self.th, self.tw, 4), np.uint8)
        for b in self.reihen:
            for k in b.kaesten:
                K = self._kastenlage(k)
                for ecken, uv, n in self.flaechen(k):
                    ecken = (K[:3, :3] @ ecken.T).T + K[:3, 3]
                    n = K[:3, :3] @ n
                    u0, u1 = uv[:, 0].min(), uv[:, 0].max()
                    v0, v1 = uv[:, 1].min(), uv[:, 1].max()
                    # affine Abbildung UV → Raum aus drei Ecken
                    A = np.array([uv[1] - uv[0], uv[3] - uv[0]]).T
                    Ai = np.linalg.inv(A)
                    e1, e2 = ecken[1] - ecken[0], ecken[3] - ecken[0]
                    for ty in range(int(v0), int(v1)):
                        for tx in range(int(u0), int(u1)):
                            s, t = Ai @ (np.array([tx + 0.5, ty + 0.5]) - uv[0])
                            p = ecken[0] + s * e1 + t * e2
                            q = (-p[0], p[1], p[2])   # zurück in Blockbench-Koordinaten
                            info = {'tx': tx - int(u0), 'ty': ty - int(v0), 'w': int(u1 - u0), 'h': int(v1 - v0), 'kasten': k}
                            c, g = k.stoff(q, (-n[0], n[1], n[2]), info)
                            if c is not None:
                                # vierter Wert = Deckkraft (nur für durchscheinende Tiere)
                                grund[ty, tx, :3] = np.clip(c[:3], 0, 255)
                                grund[ty, tx, 3] = 255 if len(c) == 3 else int(max(0, min(255, c[3])))
                            if g is not None:
                                licht[ty, tx, :3] = np.clip(g, 0, 255)
                                licht[ty, tx, 3] = 255
        self.grund, self.licht = grund, licht

    # -------------------------------------------------------------- Animation
    def anim(self, name, dauer, spuren, schleife=True, bilder=12):
        """`spuren`: Knochen → {'rot'|'pos'|'gr': Funktion(t von 0 bis 1) → (x, y, z)}; wird in `bilder` Schritten abgetastet."""
        self.anims[name] = dict(dauer=dauer, spuren=spuren, schleife=schleife, bilder=bilder)

    def _keys(self, a, f):
        out = {}
        for i in range(a['bilder'] + 1):
            t = i / a['bilder']
            out[f'{t * a["dauer"]:.4f}'.rstrip('0').rstrip('.') or '0'] = {'vector': [round(float(c), 3) for c in f(t)]}
        return out

    def schreiben(self):
        kn = []
        for b in self.reihen:
            d = {'name': b.name, 'pivot': list(b.pivot)}
            if b.eltern:
                d['parent'] = b.eltern
            if any(b.rot):
                d['rotation'] = list(b.rot)
            if b.kaesten:
                d['cubes'] = []
                for k in b.kaesten:
                    c = {'origin': list(k.von), 'size': list(k.gr), 'uv': list(k.uv)}
                    if k.inflate:
                        c['inflate'] = k.inflate
                    if k.rot:
                        c['pivot'], c['rotation'] = list(k.pivot), list(k.rot)
                    d['cubes'].append(c)
            kn.append(d)
        geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
            'description': {'identifier': 'geometry.' + self.name, 'texture_width': self.tw, 'texture_height': self.th,
                            'visible_bounds_width': self.breite, 'visible_bounds_height': self.hoehe, 'visible_bounds_offset': [0, 1, 0]},
            'bones': kn}]}
        an = {'format_version': '1.8.0', 'animations': {}}
        for name, a in self.anims.items():
            bones = {}
            for bone, sp in a['spuren'].items():
                assert bone in self.knochen, f'{self.name}/{name}: Knochen {bone} fehlt'
                bones[bone] = {{'rot': 'rotation', 'pos': 'position', 'gr': 'scale'}[art]: self._keys(a, f) for art, f in sp.items()}
            an['animations'][name] = {'loop': True if a['schleife'] else ('hold_on_last_frame' if a['schleife'] is None else False),
                                      'animation_length': a['dauer'], 'bones': bones}
        for pfad, obj in ((('geo', 'entity', self.name + '.geo.json'), geo), (('animations', 'entity', self.name + '.animation.json'), an)):
            p = os.path.join(RES, *pfad)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            with open(p, 'w', encoding='utf-8') as fh:
                json.dump(obj, fh, separators=(',', ':'))   # kompakt, Blockbench liest es genauso
                fh.write('\n')
        d = os.path.join(RES, 'textures', 'entity')
        os.makedirs(d, exist_ok=True)
        Image.fromarray(self.grund).save(os.path.join(d, self.name + '.png'))
        Image.fromarray(self.licht).save(os.path.join(d, self.name + '_leuchten.png'))

    def schreiben_teil(self, kasten, endung):
        """Leuchtbild nur für Kästen mit diesem Namen, als eigene Datei `<tier>_<endung>.png`."""
        teil = np.zeros_like(self.licht)
        for b in self.reihen:
            for k in b.kaesten:
                if k.name == kasten:
                    X, Y, Z = (math.floor(g) for g in k.gr)
                    u, v = k.uv
                    teil[v:v + Y + Z, u:u + 2 * (X + Z)] = self.licht[v:v + Y + Z, u:u + 2 * (X + Z)]
        Image.fromarray(teil).save(os.path.join(RES, 'textures', 'entity', f'{self.name}_{endung}.png'))

    # -------------------------------------------------------------- Vorschau
    @staticmethod
    def _rot(x, y, z):
        cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
        X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
        Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
        Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
        return Z @ Y @ X

    def _kastenlage(self, k):
        """Eigene Drehung eines Kastens als 4×4-Matrix in GeckoLib-Koordinaten."""
        K = np.eye(4)
        if k.rot:
            R = self._rot(math.radians(-k.rot[0]), math.radians(-k.rot[1]), math.radians(k.rot[2]))
            pv = np.array([-k.pivot[0], k.pivot[1], k.pivot[2]], float)
            K[:3, :3] = R
            K[:3, 3] = pv - R @ pv
        return K

    def _lage(self, anim, t):
        """Knochen → 4×4-Matrix in GeckoLib-Koordinaten."""
        a = self.anims.get(anim)
        lagen = {}
        for b in self.reihen:
            sp = a['spuren'].get(b.name, {}) if a else {}
            r = np.array(b.rot, float)
            if 'rot' in sp:
                r = r + np.array(sp['rot'](t), float)
            pos = np.array(sp['pos'](t), float) if 'pos' in sp else np.zeros(3)
            gr = np.array(sp['gr'](t), float) if 'gr' in sp else np.ones(3)
            R = self._rot(math.radians(-r[0]), math.radians(-r[1]), math.radians(r[2])) @ np.diag(gr)
            pv = np.array([-b.pivot[0], b.pivot[1], b.pivot[2]], float)
            M = np.eye(4)
            M[:3, :3] = R
            M[:3, 3] = np.array([-pos[0], pos[1], pos[2]]) + pv - R @ pv
            lagen[b.name] = (lagen[b.eltern] @ M) if b.eltern else M
        return lagen

    def bild(self, az=35, neig=15, s=9, groesse=(480, 400), anim=None, t=0.0, nacht=False, mitte=None, hinter=(96, 150, 110)):
        """Zeichnet das Tier (parallele Projektion). az = 0 von vorne, 90 von der linken Seite des Tiers."""
        W, H = groesse
        img = np.zeros((H, W, 3), float)
        img[:] = np.array((14, 22, 30) if nacht else hinter, float)
        tief = np.full((H, W), -1e9)
        lagen = self._lage(anim, t)
        a, n = math.radians(az), math.radians(neig)
        # Blick auf die Vorderseite (−z): Kamera steht bei −z und dreht sich um die Hochachse
        vor = np.array([math.sin(a) * math.cos(n), math.sin(n), -math.cos(a) * math.cos(n)])
        rechts = np.array([-math.cos(a), 0, -math.sin(a)])
        hoch = np.cross(vor, rechts)
        m = np.array(mitte if mitte is not None else (0, self.hoehe * 8, 0), float)
        l1, l2 = np.array([0.2, 1, -0.7]), np.array([-0.2, 1, 0.7])
        l1, l2 = l1 / np.linalg.norm(l1), l2 / np.linalg.norm(l2)
        for b in self.reihen:
            M = lagen[b.name]
            for k in b.kaesten:
                G = M @ self._kastenlage(k)
                for ecken, uv, nor in self.flaechen(k):
                    P = (G[:3, :3] @ ecken.T).T + G[:3, 3]
                    N = G[:3, :3] @ nor
                    N = N / (np.linalg.norm(N) + 1e-9)
                    hell = min(1.0, 0.4 + 0.6 * max(0, N @ l1) + 0.6 * max(0, N @ l2))
                    Q = P - m
                    sx, sy, sz = W / 2 + s * (Q @ rechts), H / 2 - s * (Q @ hoch), Q @ vor
                    self._flaeche(img, tief, sx, sy, sz, uv, hell * (0.28 if nacht else 1.0), 1.0 if nacht else 0.25)
        return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))

    def _flaeche(self, img, tief, sx, sy, sz, uv, hell, glut):
        H, W = tief.shape
        A = np.array([[sx[1] - sx[0], sx[3] - sx[0]], [sy[1] - sy[0], sy[3] - sy[0]]])
        det = A[0, 0] * A[1, 1] - A[0, 1] * A[1, 0]
        if abs(det) < 0.5:
            return
        x0, x1 = max(0, int(sx.min())), min(W, int(sx.max()) + 2)
        y0, y1 = max(0, int(sy.min())), min(H, int(sy.max()) + 2)
        if x0 >= x1 or y0 >= y1:
            return
        X, Y = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        dx, dy = X - sx[0], Y - sy[0]
        a = (A[1, 1] * dx - A[0, 1] * dy) / det
        b = (-A[1, 0] * dx + A[0, 0] * dy) / det
        drin = (a >= 0) & (a < 1) & (b >= 0) & (b < 1)
        U = uv[0, 0] + a * (uv[1, 0] - uv[0, 0]) + b * (uv[3, 0] - uv[0, 0])
        V = uv[0, 1] + a * (uv[1, 1] - uv[0, 1]) + b * (uv[3, 1] - uv[0, 1])
        tx = np.clip(np.floor(U).astype(int), 0, self.tw - 1)
        ty = np.clip(np.floor(V).astype(int), 0, self.th - 1)
        z = sz[0] + a * (sz[1] - sz[0]) + b * (sz[3] - sz[0])
        g, l = self.grund[ty, tx], self.licht[ty, tx]
        T = tief[y0:y1, x0:x1]
        ok = drin & (g[..., 3] > 0) & (z > T + 1e-6)
        T[ok] = z[ok]
        farbe = g[..., :3] * hell + l[..., :3] * (l[..., 3:] / 255.0) * glut
        deck = np.minimum(1.0, g[..., 3:] / 255.0 + (l[..., 3:] / 255.0) * l[..., :3].max(-1, keepdims=True) / 255.0 * glut)
        img[y0:y1, x0:x1][ok] = (farbe * deck + img[y0:y1, x0:x1] * (1 - deck))[ok]

    def tafel(self, pfad, anims=(), s=8, zelle=(440, 360), mitte=None, ruhe=None, seite=75):
        """Kontaktbogen: vorne, schräg, Seite, hinten, oben, Nacht und Bewegungsphasen."""
        ans = [dict(az=0, neig=5), dict(az=35, neig=18), dict(az=90, neig=5), dict(az=150, neig=20), dict(az=30, neig=55),
               dict(az=40, neig=12, nacht=True)]
        bilder = [self.bild(s=s, groesse=zelle, mitte=mitte, anim=ruhe, **a) for a in ans]
        for name in anims:
            for t in (0.0, 0.25, 0.5, 0.75)[:3]:
                bilder.append(self.bild(az=seite, neig=8, s=s, groesse=zelle, mitte=mitte, anim=name, t=t))
        sp = 3
        o = Image.new('RGB', (sp * zelle[0], -(-len(bilder) // sp) * zelle[1]))
        for i, b in enumerate(bilder):
            o.paste(b, ((i % sp) * zelle[0], (i // sp) * zelle[1]))
        o.save(pfad)
        return o


def welle(ampl, phase=0.0, mal=1, mitte=0.0):
    return lambda t: mitte + ampl * math.sin((t * mal + phase) * math.tau)


def x(f):
    return lambda t: (f(t), 0, 0)


def y(f):
    return lambda t: (0, f(t), 0)


def z(f):
    return lambda t: (0, 0, f(t))
