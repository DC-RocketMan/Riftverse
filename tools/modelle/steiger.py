"""Der Steiger (S-01 bis S-04): der Zwölfte aus dem Bunker. 3,5 Blöcke groß, dürr, kreideweißes Gesicht, Hände wie Werkzeug.

Zwei Gesichter in einem Modell: Gesicht A (glatt, zu breiter Mund) trägt er immer, Gesicht B (Kiefer hängt viel zu tief,
Kohletränen) erst, wenn er zupackt. Beide Gesichter sind Reliefs: eine Höhenkarte, in der jeder Bildpunkt seine eigene Tiefe
hat, mit eingerechnetem Schatten. Das Modell ist 160 Einheiten hoch und im Spiel auf 0,35 verkleinert.
"""
import math

import numpy as np

from geo import Modell, korn, mix, rausch, rgb

KREIDE, KREIDE_S, KREIDE_T = rgb('#efece5'), rgb('#b9b2ab'), rgb('#6f6767')
ADER_B, NICHTS, RUSS = rgb('#8f93a0'), rgb('#050406'), rgb('#1a171a')
JACKE, JACKE_D, JACKE_H = rgb('#332e2b'), rgb('#191617'), rgb('#51473d')
STAUB, KNOCHEN, BLUT = rgb('#8a7c6a'), rgb('#d9cfb8'), rgb('#4a1a1c')
MESSING, MESSING_D = rgb('#d6a640'), rgb('#6a4a18')
SCHIMMER = 0.26
KY, KZ = 145, -5        # Mitte des Kopfes


def glocke(a, b):
    return math.exp(-(a * a + b * b))


def weich(t, a, b):
    u = max(0.0, min(1.0, (t - a) / (b - a)))
    return u * u * (3 - 2 * u)


# ------------------------------------------------------------------ Stoffe (p in Modelleinheiten)
def blass(p, salz=0):
    c = mix(KREIDE_S, KREIDE, 0.6 + 0.4 * rausch(p, 9.0, salz))
    return c * (0.98 + 0.04 * korn(p, 3))


def haut(p, n, i):
    """Haut an Hals und Händen: nach unten hin schwarz vor Kohle."""
    t = weich(p[1], 16, 52) if p[1] < 80 else weich(p[1], 112, 128)
    c = mix(RUSS, blass(p), 0.18 + 0.72 * t)
    if rausch((p[0] * 2.2, p[1] * 0.35, p[2] * 2.2), 3.0, 21) > 0.68:
        c = c * 0.72                                        # Sehnen
    return c, c * SCHIMMER * 0.5 * t


def jacke(p, n, i):
    c = mix(JACKE_D, JACKE, rausch(p, 7.0, 2) * 1.15)
    falte = rausch((p[0] * 1.6, p[1] * 0.45, p[2] * 1.6), 4.0, 31)
    c = c * (0.78 + 0.4 * falte)
    if p[1] > 104 and n[1] > -0.5:
        c = mix(c, STAUB, 0.55 * weich(p[1], 104, 122) * rausch(p, 3.5, 7))
    vorn = n[2] < -0.5
    if vorn and 84 < p[1] < 116:
        offen = 0.8 + 2.6 * weich(p[1], 84, 116)
        if abs(p[0]) < offen:                               # offene Jacke: Rippen im Dunkeln
            rippe = (p[1] - 0.35 * abs(p[0])) % 4.0
            return mix(NICHTS, KREIDE_T, 0.55 if rippe < 1.6 and p[1] > 90 else 0.05), None
        if abs(p[0]) < offen + 1:
            return c * 0.5, None
        if abs(abs(p[0]) - offen - 2.2) < 0.8 and int(p[1]) % 8 < 2:
            return mix(MESSING_D, MESSING, 0.35 * korn(p, 9)), None
    if rausch(p, 3.4, 12) > 0.8:
        c = mix(c, JACKE_H, 0.45)
    return c * (0.95 + 0.1 * korn(p, 1)), None


def saum(p, n, i):
    if i['ty'] > i['h'] * (0.3 + 0.7 * rausch((p[0] + p[2], 0, 0), 2.0, 5)):
        return None, None
    return jacke(p, n, i)[0] * (1 - 0.35 * i['ty'] / i['h']), None


def hose(p, n, i):
    c = mix(JACKE_D, RUSS, 0.5) * (0.75 + 0.5 * rausch((p[0] * 1.5, p[1] * 0.4, p[2] * 1.5), 4.0, 33))
    if p[1] < 30:
        c = mix(c, STAUB, 0.4 * (1 - p[1] / 30) * (0.4 + rausch(p, 3.5, 3)))
    return c * (0.93 + 0.14 * korn(p, 4)), None


def finger(p, n, i):
    """Die Finger sind vorn bis auf den Knochen abgewetzt."""
    k = i['kasten']
    if k.name == 'spitze':
        t = i['ty'] / max(1, i['h'] - 1) if abs(n[1]) < 0.7 else 1
        c = mix(RUSS, KNOCHEN, 0.25 + 0.75 * t) * (0.86 + 0.2 * korn(p, 2))
        return (mix(c, BLUT, 0.6) if t < 0.3 and korn(p, 6) > 0.35 else c), c * 0.12
    c = mix(RUSS, blass(p), 0.34 + 0.16 * rausch(p, 2.0, 8))
    return (c * 1.25 if k.name == 'knoechel' else c), None


def marke(p, n, i):
    """Angelaufene Messingmarke mit der 12, tief eingeschlagen."""
    bild = ('.1.222.', '11...2.', '.1...2.', '.1.222.', '.1.2...', '.1.2...', '.1.222.')
    a, b = i['tx'] - 1, i['ty'] - 1
    c = mix(MESSING_D, MESSING, 0.15 + 0.55 * rausch(p, 3.0, 4)) * (0.9 + 0.15 * korn(p, 5))
    if n[2] < -0.5:
        if i['tx'] in (0, 8) and i['ty'] in (0, 8):
            return None, None
        if 0 <= a < 7 and 0 <= b < 7 and bild[b][a] != '.':
            return mix(c, NICHTS, 0.88), None
        if i['tx'] == 0 or i['ty'] == 0:
            c = c * 1.25
    return c, None


# ------------------------------------------------------------------ Gesichter als Höhenkarte
def breite(v, art):
    """Halbe Breite des Kopfes in der Höhe v (Mitte = 0, Scheitel = 15, Kinn = −15)."""
    punkte = [(-15.5, 2.6), (-14, 4.0), (-11, 5.4), (-7, 7.0), (-2, 8.9), (3, 9.1), (7, 9.2), (10, 8.8), (12.5, 7.6), (14.5, 5.4), (16, 2.6)]
    for (v0, b0), (v1, b1) in zip(punkte, punkte[1:]):
        if v <= v1:
            return b0 + (b1 - b0) * max(0, (v - v0) / (v1 - v0))
    return punkte[-1][1]


def mundlinie(a):
    """Der Mund von Gesicht A: in der Mitte fast gerade, läuft um die Wangen herum nach oben."""
    return -8.4 + 0.014 * a * a + 3.4 * weich(a, 3.5, 10)


def punkt(art, u, v):
    """(Tiefe nach vorn, Farbe) an der Stelle u, v. Tiefe None = außerhalb."""
    a, b = abs(u), breite(v, art)
    if a > b + 0.1:
        return None, None
    h = 8.6 * math.sqrt(max(0.02, 1 - 0.86 * (a / (b + 0.6)) ** 2)) - 0.05 * max(0, v - 6) ** 2 - 0.02 * max(0, -v - 9) ** 2
    h += 0.9 * glocke((a - 4.2) / 3.2, (v - 6.6) / 1.5)                     # Brauenbogen
    h += 1.0 * glocke((a - 6.6) / 2.0, (v + 1.6) / 1.8)                     # Wangenknochen
    h -= 1.9 * glocke((a - 5.2) / 2.0, (v + 6.2) / 2.6)                     # eingefallene Wangen
    h -= 0.8 * glocke((a - 8.6) / 1.6, (v - 7.5) / 3.0)                     # Schläfen
    farbe, schwarz = 0.0, 0.0
    p = (u + 40, v + 150, 3.0)
    if art == 'a':
        # Nase: nur ein Rücken, der nirgends richtig endet
        h += 1.7 * math.exp(-(u / 1.25) ** 2) * weich(v, -4.2, -1.6) * (1 - weich(v, 1.5, 7.0))
        h += 0.5 * glocke((a - 1.5) / 0.9, (v + 2.6) / 0.9)
        h -= 1.5 * glocke((a - 4.0) / 2.9, (v - 2.0) / 2.7)                 # Höhle
        r = math.hypot(a - 4.0, v - 2.0)
        h += 0.7 * math.exp(-((r - 2.6) / 0.6) ** 2)                        # Lidrand, zu rund, zu weit offen
        if r < 1.8:
            h, schwarz = h - 5.5, 1.0
        elif r < 2.7:
            farbe = 0.42
        # Oberlippe und Kinn
        h += 0.5 * glocke(u / 3.6, (v + 7.1) / 0.8) + 0.45 * glocke(u / 3.0, (v + 9.8) / 0.9) + 1.3 * glocke(u / 2.4, (v + 13.3) / 1.6)
        h -= 0.5 * glocke(u / 0.8, (v + 5.6) / 1.0)
        m = mundlinie(a)
        dick = 0.56 * math.sqrt(1 + (mundlinie(a + 0.5) - mundlinie(a - 0.5)) ** 2)
        if a < 9.2 and abs(v - m) < dick:
            h, schwarz = h - 1.6, 0.62 + 0.38 * weich(a, 2.5, 5.5)
        elif a < 9.2 and abs(v - m) < 1.6:
            farbe = max(farbe, 0.30 * weich(a, 1, 6))                       # gespannte Haut am Mund
        if a > 2 and abs(v - (m + 2.4 + 0.10 * a)) < 0.6 and 3 < a < 7.5:
            farbe = max(farbe, 0.28)                                        # Lachfalten, die nicht dazu passen
    else:
        h += 1.2 * math.exp(-(u / 1.2) ** 2) * weich(v, -4.5, -2.0) * (1 - weich(v, 0.5, 6.0))
        # Augenhöhlen hängen nach außen herunter
        r = math.hypot((a - 4.6) / 3.1, (v - 2.0 + 0.5 * (a - 4.6)) / 3.7)
        h -= 1.0 * math.exp(-((r - 1.1) / 0.35) ** 2)
        if r < 1:
            h, schwarz = h - 6.5, 1.0
        elif r < 1.3:
            farbe = 0.75
        for au, tief in ((3.4, 9.5), (5.2, 13.0), (6.6, 7.0)):              # Kohletränen
            l = tief * (0.75 + 0.25 * korn((au * 3, 1 if u > 0 else 0, 0), 9))
            if abs(a - au - 0.25 * math.sin(v * 0.7)) < 0.55 and 1 - l < v < 0:
                schwarz = max(schwarz, 0.75 * (1 - weich(-v, l * 0.35, l)))
        if 0.5 < a < 1.6 and -4.6 < v < -2.6:
            h, schwarz = h - 1.5, 0.9                                       # Nasenlöcher, Schlitze
        h += 0.5 * math.sin(v * 1.9) * weich(v, 7.5, 9.0) * (1 - weich(a, 4, 7))   # hochgezogene Stirn
        # Haut zieht sich zum Maul hin in Strähnen
        if v < -5:
            farbe = max(farbe, 0.5 * weich(rausch((u * 3, v * 0.5, 7), 2.6, 41), 0.45, 0.75))
    # Haarrisse und Adern
    riss = abs(rausch((u * 1.0 + 60, v * 0.8 + 20, 1), 4.2, 51) - 0.5)
    if riss < 0.018 and v > 4:
        farbe = max(farbe, 0.34)
    c = mix(mix(KREIDE_S, KREIDE, 0.62 + 0.38 * rausch(p, 7.0, 1)), ADER_B, 0.35 * weich(rausch((u * 1.4, v * 0.7, 9), 3.2, 61), 0.66, 0.8) * weich(a, 4, 8))
    c = mix(c, KREIDE_T, farbe)
    return h, mix(c, NICHTS, schwarz)


class Relief:
    """Höhenkarte mit Farbe; daraus werden Kästen, die nach vorn genau so weit stehen wie das Gesicht dort."""

    def __init__(self, art, v_von, v_bis, versatz=0.0):
        self.us = [k + 0.5 for k in range(-10, 10)]
        self.vs = [k + 0.5 for k in range(v_von, v_bis)]
        self.h = np.full((len(self.vs), len(self.us)), np.nan)
        self.c = {}
        for j, v in enumerate(self.vs):
            for i, u in enumerate(self.us):
                h, c = punkt(art, u, v)
                if h is not None:
                    self.h[j, i], self.c[j, i] = h, c
        self.schatten()

    def schatten(self):
        """Licht von vorn oben plus Verdeckung durch die Umgebung, fest in die Farbe gerechnet."""
        H, W = self.h.shape
        f = np.where(np.isnan(self.h), 0.5, self.h)
        q = np.pad(f, 3, mode='edge')
        for (j, i), c in list(self.c.items()):
            o = q[j:j + 7, i:i + 7]
            dx, dy = (o[3, 4] - o[3, 2]) / 2, (o[4, 3] - o[2, 3]) / 2
            n = np.array([-dx, -dy, 1.0]) / math.sqrt(dx * dx + dy * dy + 1)
            l = np.array([0.12, 0.62, 0.77])
            hell = 0.5 + 0.56 * max(0, float(n @ l))
            tiefer = float(np.clip(o - o[3, 3], 0, 2.5).mean())
            self.c[j, i] = c * min(1.08, hell * (1.06 - 0.42 * min(1, tiefer)))

    def stoff(self, hinten):
        def f(p, n, i):
            a = min(len(self.us) - 1, max(0, int(math.floor(p[0])) + 10))
            b = min(len(self.vs) - 1, max(0, int(math.floor(p[1] - KY - self.vs[0] + 0.5))))
            c = self.c.get((b, a))
            if c is None:
                c = RUSS
            if n[2] > -0.5:
                # Seiten der kleinen Stufen: dunkler, nach hinten in den Ruß
                t = weich(p[2], KZ - 4.5, KZ + 0.5)
                # was tief hinter der Oberfläche liegt, ist schwarz (Augen, Mund)
                tiefe = p[2] - (KZ - self.h[b, a]) if not np.isnan(self.h[b, a]) else 9
                c = mix(mix(c * 0.86, NICHTS, weich(tiefe, 0.7, 2.2) * (1 - t)), RUSS, t)
                return c, c * SCHIMMER * (1 - t)
            return c, c * SCHIMMER
        return f

    def kaesten(self, m, knochen, name):
        H, W = self.h.shape
        q = np.round(self.h * 2) / 2
        frei = ~np.isnan(self.h)
        stoff = self.stoff(0)
        zahl = 0
        for j in range(H):
            for i in range(W):
                if not frei[j, i]:
                    continue
                w = 1
                while i + w < W and w < 6 and frei[j, i + w] and q[j, i + w] == q[j, i]:
                    w += 1
                k = 1
                while j + k < H and k < 6 and all(frei[j + k, i + d] and q[j + k, i + d] == q[j, i] for d in range(w)):
                    k += 1
                frei[j:j + k, i:i + w] = False
                # so tief, dass zum tiefsten Nachbarn keine Lücke bleibt
                um = q[max(0, j - 1):j + k + 1, max(0, i - 1):i + w + 1]
                rand = np.isnan(um).any() or j == 0 or i == 0 or i + w == W or j + k == H
                t = max(2, math.ceil(q[j, i] - np.nanmin(um)) + 1)
                if rand:
                    t = max(t, math.ceil(q[j, i]) + 2)
                m.box(knochen, (self.us[i] - 0.5, KY + self.vs[j] - 0.5, KZ - q[j, i]), (w, k, t), stoff, name=name)
                zahl += 1
        return zahl


def hinterkopf(p, n, i):
    t = weich(p[2], KZ - 4, KZ + 2)
    c = mix(blass(p, 1) * 0.8, RUSS * (0.8 + 0.4 * rausch(p, 3.0, 6)), t)
    return c, c * SCHIMMER * (1 - t)


def auge(p, n, i):
    """Ganz hinten in der Höhle sitzt ein stumpfer, nasser Punkt. Er schaut einen an."""
    if n[2] < -0.5 and i['tx'] == (1 if p[0] > 0 else 2) and i['ty'] == 1:
        return rgb('#57534f'), rgb('#3a3836')
    return NICHTS, None


def schlund(p, n, i):
    """Im Maul ist nichts. Nur ganz außen hängen Fäden."""
    return NICHTS, None


def kiefer_b(p, n, i):
    c = blass(p, 1) * (0.72 + 0.28 * weich(-n[2], -0.2, 1))
    u = abs(p[0])
    if n[1] > 0.5:
        return mix(BLUT, NICHTS, 0.75), None
    c = mix(c, KREIDE_T, 0.55 * weich(rausch((p[0] * 3, p[1] * 0.6, 7), 2.6, 41), 0.5, 0.8))
    if p[1] > 131.6 and n[2] < -0.5:
        c = mix(c, BLUT, 0.4)
    t = weich(p[2], KZ - 4.5, KZ + 1)
    if n[1] < -0.5:
        t = 0.6
    return mix(c, RUSS, t), c * SCHIMMER * (1 - t)


def straehne(p, n, i):
    """Haut, die sich am offenen Maul spannt und reißt."""
    k = rausch((p[2] * 3 + p[0], p[1] * 0.35, 3), 2.0, 44)
    if k > 0.60:
        return None, None
    c = mix(KREIDE_S, BLUT, 0.25 + 0.6 * k) * 0.75
    return c, c * SCHIMMER * 0.5


# ------------------------------------------------------------------ Körper
def saeule(m, knochen, punkte, stoff, name=''):
    """Runder Körper, der nach oben steht: (y, z-Mitte, halbe Breite, halbe Tiefe)."""
    for (y0, z0, w0, d0), (y1, z1, w1, d1) in zip(punkte, punkte[1:]):
        w, d, zm = w0 + w1, d0 + d1, (z0 + z1) / 2
        for fw, fd in ((1, 0.5), (0.84, 0.82), (0.55, 1)):
            b, t = max(1, round(w * fw)), max(1, round(d * fd))
            m.box(knochen, (-b / 2, y0, zm - t / 2), (b, math.ceil(y1 - y0), t), stoff, name=name)


def bauen():
    m = Modell('steiger', 3, 4)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 72, 0), 'wurzel')
    saeule(m, 'koerper', [(69, 0, 5.5, 3.6), (74, 0, 6.5, 4), (78, 0, 6, 3.8)], hose, 'becken')
    saeule(m, 'koerper', [(76, 0, 6, 4), (82, 0.2, 5.4, 3.7), (88, 0, 5.8, 3.9), (94, -0.5, 7.4, 4.6), (100, -1.2, 8.8, 5.2), (106, -1.8, 9.6, 5.5),
                          (111, -2.4, 9.8, 5.3), (115, -3, 8.6, 4.8), (118, -3.2, 5.5, 4)], jacke, 'brust')
    for s in (1, -1):
        m.stab('koerper', (s * 3, 117.5, -3.2), (s * 12.5, 114.5, -3), 5, 5, jacke, 'schulter', kante=0.3)
        m.box('koerper', (s * 3.6 - 0.5, 115, -7.6), (1, 6, 8), jacke, rot=(0, 0, -s * 14), name='kragen')
    m.box('koerper', (-4, 116, 0.6), (8, 6, 1), jacke, rot=(-10, 0, 0), name='kragen')
    # zerfetzter Saum
    for s in (1, -1):
        m.box('koerper', (s * 1.0 - (6 if s < 0 else 0), 54, -4.4), (6, 25, 0.3), saum, rot=(-3, 0, s * 3), pivot=(s * 3, 79, -4.4), name='saum')
        m.box('koerper', (s * 6.6 - 0.15, 52, -4), (0.3, 27, 8), saum, rot=(0, 0, s * 4), pivot=(s * 6.6, 79, 0), name='saum')
    m.box('koerper', (-6, 48, 4.2), (12, 31, 0.3), saum, rot=(3, 0, 0), pivot=(0, 79, 4.2), name='saum')
    # Marke hängt an der Brust, etwas schief
    m.bone('marke', (5.6, 108, -8.6), 'koerper', (0, 0, -6))
    m.box('marke', (1.4, 99, -8.9), (9, 9, 0.6), marke, name='marke')
    # Hals: zu lang, Sehnen und Kehlkopf
    m.bone('hals', (0, 116, -3.5), 'koerper')
    m.stab('hals', (0, 115, -2.6), (0, 133, -4.4), 5, 5, haut, 'hals', kante=0.3)
    m.box('hals', (-1, 122, -6.9), (2, 3, 2), haut, name='hals')
    for s in (1, -1):
        m.stab('hals', (s * 1.4, 116, -5.6), (s * 2.8, 131, -4.6), 1, 1, haut, 'hals')
    m.bone('kopf', (0, 131, -3.5), 'hals')
    # Hinterkopf gemeinsam für beide Gesichter
    for dy, h, w, zt in ((-9, 4, 9, 4), (-5, 5, 14, 6), (0, 5, 17, 8), (5, 5, 18, 9), (10, 3, 16, 7), (13, 2, 9, 4)):
        m.box('kopf', (-w / 2, KY + dy, KZ - 1), (w, h, zt), hinterkopf, name='hinterkopf')
        m.box('kopf', (-w / 2 + 2, KY + dy, KZ), (w - 4, h, zt + 1), hinterkopf, name='hinterkopf')
    m.bone('gesicht_a', (0, KY, KZ), 'kopf')
    na = Relief('a', -15, 15).kaesten(m, 'gesicht_a', 'a')
    for s in (1, -1):       # schwarzer Grund hinter den Augen
        m.box('gesicht_a', (s * 4 - 2, KY, KZ - 3.4), (4, 4, 1), auge, name='auge')
    # Gesicht B: Oberteil als Relief, darunter Maul, Kiefer und Strähnen
    m.bone('gesicht_b', (0, KY, KZ), 'kopf')
    nb = Relief('b', -7, 15).kaesten(m, 'gesicht_b', 'b')
    m.box('gesicht_b', (-5, KY - 7, KZ - 5), (10, 3, 5), schlund, name='maul')
    for s in (1, -1):
        m.box('gesicht_b', (s * 4.6 - 3.5, KY - 2, KZ - 1.8), (7, 7, 1), schlund, name='auge')
    m.bone('maul', (0, KY - 6, KZ), 'gesicht_b')
    m.box('maul', (-5, KY - 29, KZ - 4.5), (10, 24, 4), schlund, name='maul')
    for s in (1, -1):
        m.box('maul', (s * 5.6 - 0.5, KY - 29, KZ - 7), (1, 24, 7), straehne, name='haut')
        m.box('maul', (s * 4.6 - 0.5, KY - 29, KZ - 7.2), (1, 24, 1), straehne, name='haut')
    m.bone('kiefer', (0, KY - 27, KZ), 'gesicht_b')
    for b, yy, h, d in ((12, -30, 3, 7), (10, -32, 2, 7.4), (7, -34, 2, 6.8), (4, -35, 1, 6)):
        m.box('kiefer', (-b / 2, KY + yy, KZ - d), (b, h, 6), kiefer_b, name='kiefer')
    # Arme: viel zu lang, die Finger reichen bis unter die Knie
    for s, sn in ((1, 'l'), (-1, 'r')):
        a, b, c = (s * 13, 113.5, -3), (s * 16, 76, 2.5), (s * 14.6, 40, -4)
        m.bone('arm_' + sn, a, 'koerper')
        m.stab('arm_' + sn, a, b, 5, 5, jacke, 'arm', kante=0.35)
        m.bone('unterarm_' + sn, b, 'arm_' + sn)
        m.box('unterarm_' + sn, (b[0] - 2.5, b[1] - 2.5, b[2] - 2), (5, 5, 5), jacke, name='ellbogen')
        m.stab('unterarm_' + sn, b, (s * 15, 50, -2.2), 4, 4, jacke, 'arm', kante=0.35)
        m.stab('unterarm_' + sn, (s * 15, 52, -1.8), c, 3, 3, haut, 'arm', kante=0.34)
        m.bone('hand_' + sn, c, 'unterarm_' + sn)
        hx = s * 14.6
        m.box('hand_' + sn, (hx - 1.5, 32, -7.4), (3, 8, 7), haut, name='hand')
        m.box('hand_' + sn, (hx - 1, 30, -8.5), (2, 9, 9), haut, name='hand')
        for k in range(4):
            fz, lang, sp = -7.6 + k * 2.3, (10, 12, 11, 9)[k], (k - 1.5) * 5
            f = f'finger{k}_{sn}'
            m.bone(f, (hx, 31, fz + 0.5), 'hand_' + sn, (sp, 0, 0))
            m.box(f, (hx - 0.5, 31 - lang, fz), (1, lang, 1), finger, name='finger')
            m.box(f, (hx - 1, 30.5, fz - 0.5), (2, 2, 2), finger, name='knoechel')
            m.box(f, (hx - 1, 31 - lang - 1, fz - 0.5), (2, 2, 2), finger, name='knoechel')
            m.bone(f + 's', (hx, 31 - lang, fz + 0.5), f, (-sp * 0.5, 0, -s * 5))
            m.box(f + 's', (hx - 0.5, 31 - lang - 8, fz), (1, 8, 1), finger, name='finger')
            m.box(f + 's', (hx - 0.5, 31 - lang - 14, fz), (1, 7, 1), finger, inflate=-0.15, name='spitze')
        m.bone('daumen_' + sn, (hx - s * 1, 37, -7), 'hand_' + sn, (14, 0, s * 16))
        m.box('daumen_' + sn, (hx - s * 1.5 - 0.5, 29, -7.5), (1, 8, 1), finger, name='finger')
        m.box('daumen_' + sn, (hx - s * 1.5 - 0.5, 22, -7.5), (1, 7, 1), finger, inflate=-0.1, name='spitze')
        a, b, c = (s * 4, 72, 0), (s * 5, 37, -2.4), (s * 4.6, 3, 2)
        m.bone('bein_' + sn, a, 'wurzel')
        m.stab('bein_' + sn, a, b, 5, 5, hose, 'bein', kante=0.35)
        m.bone('knie_' + sn, b, 'bein_' + sn)
        m.box('knie_' + sn, (b[0] - 2, b[1] - 3, b[2] - 3), (4, 6, 5), hose, name='knie')
        m.stab('knie_' + sn, b, c, 4, 4, hose, 'bein', kante=0.35)
        m.box('knie_' + sn, (s * 4.6 - 2.5, 0, -7), (5, 3, 12), hose, name='schuh')
        m.box('knie_' + sn, (s * 4.6 - 2, 2, -5), (4, 2, 9), hose, name='schuh')
    m.packen()
    m.malen()
    animieren(m)
    m.zahlen = (na, nb)
    return m


def animieren(m):
    S = lambda t, n=1, ph=0.0: math.sin(math.tau * (n * t + ph))
    WEG, DA = (0.001,) * 3, (1, 1, 1)
    kipp = lambda t: weich(t, 0.45, 0.5) * (1 - weich(t, 0.9, 0.97))
    # Er steht einfach da. Nur die Finger bewegen sich, und einmal kippt der Kopf
    an = {'kopf': {'rot': lambda t: (4, 0, 21 * kipp(t))}, 'marke': {'rot': lambda t: (0, 0, 2.5 * S(t, 2))},
          'gesicht_b': {'gr': lambda t: WEG}}
    for s, sn in ((1, 'l'), (-1, 'r')):
        an['hand_' + sn] = {'rot': lambda t, s=s: (3 * S(t, 3, 0.2 * s), 0, 2 * S(t, 2, 0.3 * s))}
        for k in range(4):
            an[f'finger{k}_{sn}'] = {'rot': lambda t, k=k, s=s: (0, 0, 5 * S(t, 2, 0.11 * k + 0.25 * s))}
    m.anim('stehen', 8.0, an, bilder=64)
    # Er packt zu: Arme nach vorn, der Kopf ruckt, und dann ist es ein anderes Gesicht
    auf = lambda t: weich(t, 0.05, 0.22)
    b = lambda t: t > 0.24
    beben = lambda t, n: (2.2 if b(t) else 0) * S(t, n)
    an = {'koerper': {'rot': lambda t: (22 * auf(t), 0, beben(t, 9) * 0.4)},
          'hals': {'rot': lambda t: (6 * auf(t), 0, 0)},
          'kopf': {'rot': lambda t: (-14 * auf(t) + beben(t, 13), 0, 24 * weich(t, 0.1, 0.2) * (1 - weich(t, 0.24, 0.3)) + beben(t, 11))},
          'gesicht_a': {'gr': lambda t: WEG if b(t) else DA}, 'gesicht_b': {'gr': lambda t: DA if b(t) else WEG},
          'maul': {'gr': lambda t: (1, 0.15 + 0.85 * weich(t, 0.24, 0.42) + 0.03 * S(t, 8), 1)},
          'kiefer': {'pos': lambda t: (0, 20 * (1 - weich(t, 0.24, 0.42)) - 0.7 * S(t, 8), 0), 'rot': lambda t: (0, 0, beben(t, 7))}}
    for s, sn in ((1, 'l'), (-1, 'r')):
        an['arm_' + sn] = {'rot': lambda t, s=s: (-92 * auf(t) + beben(t, 10) * 0.5, -s * 7 * auf(t), 0)}
        an['unterarm_' + sn] = {'rot': lambda t, s=s: (-20 * auf(t), 0, s * 17 * auf(t))}
        an['hand_' + sn] = {'rot': lambda t, s=s: (12 * auf(t), 0, s * 12 * weich(t, 0.2, 0.3))}
        for k in range(4):
            an[f'finger{k}_{sn}'] = {'rot': lambda t, k=k, s=s: ((k - 1.5) * 9 * auf(t), 0, s * (-24 * auf(t) + 46 * weich(t, 0.22, 0.3)))}
            an[f'finger{k}_{sn}s'] = {'rot': lambda t, s=s: (0, 0, s * 38 * weich(t, 0.2, 0.3))}
    m.anim('packen', 2.4, an, schleife=None, bilder=96)


if __name__ == '__main__':
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen, Gesichter', m.zahlen)
