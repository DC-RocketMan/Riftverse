"""Himmel und Weiße Ebene (Meilenstein 14a): Sonnen, Monde, Planeten, Ringe, Galaxie, zerbrochener Mond, Fußspur, Leerfaser.

    python3 tools/texturen/himmel.py

Monde und Planeten sind Karten (Länge × Breite), das Spiel wickelt sie um eine echte Kugel (client/himmel/Kugel).
Rechts und links passen sie nahtlos aneinander. Alles bleibt grobpixelig wie der Rest von Minecraft.
"""
import math
import os
import sys
import zlib

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from lib import Tex, H  # noqa: E402

WURZEL = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'riftverse', 'textures')


def rng(name):
    return np.random.default_rng(zlib.crc32(name.encode()))


def rauschen(r, w, h, zellen_x, zellen_y, oktaven=4):
    """Wertrauschen 0 bis 1, waagerecht kachelbar."""
    out, amp, summe = np.zeros((h, w)), 1.0, 0.0
    for o in range(oktaven):
        zx, zy = zellen_x * 2 ** o, zellen_y * 2 ** o
        g = r.random((zy + 1, zx))
        x = np.arange(w) / w * zx
        y = np.arange(h) / h * zy
        x0, y0 = x.astype(int), y.astype(int)
        fx, fy = x - x0, y - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a, b = g[y0][:, x0 % zx], g[y0][:, (x0 + 1) % zx]
        c, d = g[y0 + 1][:, x0 % zx], g[y0 + 1][:, (x0 + 1) % zx]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy)[:, None] + (c * (1 - fx) + d * fx) * fy[:, None])
        summe += amp
        amp *= 0.5
    return out / summe


def rampe(werte, farben):
    """Werte 0 bis 1 auf feste Farbstufen: das gibt den Pixelkunst-Look."""
    f = np.array([H(c)[:3] for c in farben], float)
    return f[np.clip((werte * len(f)).astype(int), 0, len(f) - 1)]


def bild(rgb, alpha=None):
    h, w = rgb.shape[:2]
    a = np.full((h, w), 255.0) if alpha is None else alpha
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(a, 0, 255)]).astype(np.uint8), 'RGBA')


def strecken(v):
    return (v - v.min()) / (v.max() - v.min())


def kugelpunkte(w, h):
    lon = (np.arange(w) + 0.5) / w * 2 * math.pi
    lat = (0.5 - (np.arange(h) + 0.5) / h) * math.pi
    lo, la = np.meshgrid(lon, lat)
    return np.dstack([np.cos(la) * np.cos(lo), np.sin(la), np.cos(la) * np.sin(lo)])


def krater(rgb, r, n, gross, hell=1.25, dunkel=0.62):
    """Krater liegen auf der Kugel, deshalb sind sie auch nahe den Polen rund."""
    h, w = rgb.shape[:2]
    p = kugelpunkte(w, h)
    for _ in range(n):
        m = r.normal(size=3)
        m /= np.linalg.norm(m)
        radius = gross * r.uniform(0.25, 1) ** 2
        d = np.arccos(np.clip(p @ m, -1, 1)) / radius
        rgb[d < 0.78] *= dunkel + 0.12 * r.random()
        rgb[(d >= 0.78) & (d < 1.05)] *= hell
    return rgb


# ------------------------------------------------------------------ Monde (64 × 32)
def mond(name, farben, n, gross):
    r = rng('mond_' + name)
    return bild(krater(rampe(strecken(rauschen(r, 64, 32, 5, 3)), farben), r, n, gross))


def eismond():
    """Helles Eis mit langen roten Rissen."""
    r = rng('eismond')
    rgb = rampe(strecken(rauschen(r, 64, 32, 4, 3)), ['#a9bccb', '#c4d3de', '#dbe6ec', '#eef4f6'])
    for _ in range(9):
        x, y, w = r.uniform(0, 64), r.uniform(4, 28), r.uniform(-0.5, 0.5)
        for _ in range(int(r.uniform(18, 46))):
            xi, yi = int(x) % 64, int(y)
            if 0 <= yi < 32:
                rgb[yi, xi] = (150, 92, 84) if r.random() < 0.7 else (186, 130, 116)
            x += math.cos(w)
            y += math.sin(w)
            w += r.uniform(-0.22, 0.22)
    return bild(rgb)


def glutmond():
    """Schwarze Kruste, darunter Glut."""
    r = rng('glutmond')
    v = np.abs(strecken(rauschen(r, 64, 32, 6, 4)) - 0.5) * 2
    rgb = rampe(strecken(rauschen(r, 64, 32, 8, 4)), ['#1c1719', '#2a2223', '#3a2e2c'])
    rgb[v < 0.17] = H('#a8351a')[:3]
    rgb[v < 0.085] = H('#ff8a2e')[:3]
    return bild(rgb)


# ------------------------------------------------------------------ Planeten (128 × 64)
def gasplanet(name, farben, baender, wirbel, sturm=None):
    """Wolkenbänder, an den Rändern verwirbelt, dazu auf Wunsch ein großer Sturm."""
    r = rng('planet_' + name)
    w, h = 128, 64
    y = (np.arange(h) + 0.5) / h
    stoer = rauschen(r, w, h, 6, 8, 4) - 0.5
    fein = rauschen(r, w, h, 16, 24, 2) - 0.5
    lage = y[:, None] * baender + stoer * wirbel
    folge = r.permutation(np.arange(baender * 3) % len(farben))
    f = np.array([H(c)[:3] for c in farben], float)
    i = np.clip(np.floor(lage).astype(int), 0, len(folge) - 1)
    rest = lage - np.floor(lage)
    rgb = f[folge[i]] * (1 + 0.10 * np.sign(fein) * (np.abs(fein) > 0.14))[:, :, None]
    rand = rest < 0.16
    rgb[rand] = (rgb[rand] + f[folge[np.maximum(i - 1, 0)]][rand]) / 2
    if sturm:
        sx, sy, sw, sh, farbe = sturm
        x = np.arange(w)
        dx = np.minimum(np.abs(x - sx), w - np.abs(x - sx))[None, :]
        d = np.hypot(dx / sw, (np.arange(h)[:, None] - sy) / sh)
        c = np.array(H(farbe)[:3], float)
        rgb[d < 1] = c * 0.86
        rgb[d < 0.72] = c
        rgb[d < 0.36] = np.minimum(c * 1.12, 255)
    return bild(rgb)


def felsplanet(name, meer, land, eis):
    """Kontinente, Meere, Polkappen und dünne Wolken."""
    r = rng('planet_' + name)
    w, h = 128, 64
    v = strecken(rauschen(r, w, h, 4, 3, 5))
    rgb = np.where((v > 0.52)[:, :, None], rampe(np.clip((v - 0.52) * 2.4, 0, 0.999), land), rampe(np.clip(v * 1.9, 0, 0.999), meer))
    pol = np.abs((np.arange(h) + 0.5) / h - 0.5)[:, None] * 2 + (rauschen(r, w, h, 8, 6, 3) - 0.5) * 0.24
    rgb[pol > 0.82] = H(eis)[:3]
    wolken = strecken(rauschen(r, w, h, 5, 9, 4)) > 0.66
    rgb[wolken] = rgb[wolken] * 0.35 + np.array([236, 240, 244]) * 0.65
    return bild(rgb)


def ring(name, farben, luecken):
    """Querschnitt eines Rings von innen nach außen (64 × 1, als 64 × 4 gespeichert)."""
    r = rng('ring_' + name)
    f = np.array([H(c)[:3] for c in farben], float)
    rgb, a = np.zeros((4, 64, 3)), np.zeros((4, 64))
    dichte, farbe = 0.7, 0
    for x in range(64):
        if x % 3 == 0:
            dichte, farbe = r.uniform(0.35, 1), r.integers(len(f))
        t = (x + 0.5) / 64
        offen = any(abs(t - l) < b for l, b in luecken)
        rgb[:, x] = f[farbe]
        a[:, x] = 0 if offen else 235 * dichte * min(1, x / 5) * min(1, (63 - x) / 4)
    return bild(rgb, a)


def auf_schwarz(rgb, a):
    """Für Licht, das im Spiel addiert wird: Helligkeit in die Farbe rechnen, denn der Shader wirft fast Durchsichtiges weg."""
    return bild(rgb * np.clip(a, 0, 1)[:, :, None])


# ------------------------------------------------------------------ Sonne, Korona, Galaxie, Milchstraße
def sonne():
    """Runde Pixelsonne: weißer Kern, darum ein warmer Schein in klaren Stufen. Eingefärbt wird im Spiel."""
    n = 64
    y, x = np.mgrid[0:n, 0:n] + 0.5 - n / 2
    d = np.hypot(x, y)
    hell = np.select([d < 9.6, d < 11.4, d < 14, d < 18, d < 23, d < 29], [1.0, 0.94, 0.42, 0.22, 0.11, 0.04], 0)
    rgb = np.dstack([np.full((n, n), 255.0), 255 - 26 * (d > 9.6), 255 - 92 * (d > 9.6)])
    return auf_schwarz(rgb, hell)


def korona():
    """Strahlenkranz bei einer Sonnenfinsternis."""
    n = 96
    r = rng('korona')
    y, x = np.mgrid[0:n, 0:n] + 0.5 - n / 2
    d, w = np.hypot(x, y) / (n / 2), np.arctan2(y, x)
    strahl = sum(np.cos(w * k + r.uniform(0, 6.28)) / k ** 0.6 for k in (2, 3, 5, 7, 11, 17))
    strahl = strecken(strahl)
    a = np.clip(1 - (d - 0.34) / (0.20 + 0.46 * strahl), 0, 1) ** 1.7
    a[d < 0.30] = 0
    a = np.round(a * 9) / 9
    return auf_schwarz(np.dstack([np.full((n, n), 250.0), np.full((n, n), 246.0), np.full((n, n), 255.0)]), a)


def galaxie():
    """Zweiarmige Spirale von oben; das Spiel kippt und dreht sie."""
    n = 192
    r = rng('galaxie2')
    y, x = (np.mgrid[0:n, 0:n] + 0.5 - n / 2) / (n / 2)
    d, w = np.hypot(x, y), np.arctan2(y, x)
    fleck = np.array(Image.fromarray((rauschen(r, n, n, 14, 14, 4) * 255).astype(np.uint8))) / 255.0
    arm = np.cos(2 * (w - 3.1 * np.log(d + 0.09))) * 0.5 + 0.5
    arm = arm ** 2.2
    scheibe = np.exp(-d * 3.1) * np.clip((1 - d) / 0.35, 0, 1)
    staub = np.cos(2 * (w - 3.1 * np.log(d + 0.09)) + 0.9) * 0.5 + 0.5
    hell = scheibe * (0.22 + 1.9 * arm * (0.35 + 1.1 * fleck)) * (1 - 0.45 * staub ** 6)
    kern = np.exp(-(d / 0.11) ** 2) * 1.25 + np.exp(-(d / 0.24) ** 2) * 0.55
    warm, kalt, rosa = np.array([255, 226, 176.]), np.array([126, 158, 255.]), np.array([255, 120, 190.])
    m = np.clip(1 - d * 2.4, 0, 1)[:, :, None]
    rgb = warm * m + kalt * (1 - m)
    knoten = (r.random((n, n)) < 0.02) & (arm > 0.55) & (d > 0.16) & (d < 0.72)
    knoten |= np.roll(knoten, 1, 0) | np.roll(knoten, 1, 1)
    rgb[knoten] = rosa
    a = np.clip(hell + kern, 0, 1)
    a[knoten] = np.clip(a[knoten] * 1.7 + 0.08, 0, 1)
    sterne = (r.random((n, n)) < 0.035 * np.clip(1.1 - d, 0, 1))
    a[sterne] = np.clip(a[sterne] + 0.35, 0, 1)
    rgb[sterne] = (236, 240, 255)
    return auf_schwarz(rgb, np.round(a * 20) / 20)


def milchstrasse():
    """Helles Band mit dunklen Staubwolken, waagerecht kachelbar. Weiß, die Farbe kommt aus dem Universum."""
    w, h = 512, 96
    r = rng('milch')
    v = rauschen(r, w, h, 12, 3, 6)
    staub = rauschen(r, w, h, 9, 4, 5)
    y = (np.arange(h) + 0.5) / h * 2 - 1
    quer = np.exp(-(y / 0.42) ** 2)[:, None]
    a = quer * (0.16 + 0.62 * strecken(v) ** 1.6)
    a *= np.where(np.abs(y)[:, None] < 0.34, np.clip(1.5 - 1.7 * strecken(staub), 0.12, 1), 1)
    a *= np.clip((1 - np.abs(y)) / 0.3, 0, 1)[:, None]
    punkte = r.random((h, w)) < 0.03 * quer
    a[punkte] += 0.22
    return auf_schwarz(np.full((h, w, 3), 255.0), np.round(np.clip(a, 0, 1) * 16) / 16)


# ------------------------------------------------------------------ Der zerbrochene Mond der Schrottwelt
def zerbrochen():
    """128 × 128: eine Kugel, aus der ein Viertel herausgebrochen ist. In der Bruchfläche glimmt der Kern nach."""
    n = 128
    r = rng('zerbrochen')
    karte = np.array(mond('bruch', ['#6f675f', '#857b70', '#9c9184', '#b2a798'], 46, 0.30).convert('RGB'), float)
    y, x = (np.mgrid[0:n, 0:n] + 0.5 - n / 2) / (n * 0.46)
    d2 = x * x + y * y
    z = np.sqrt(np.clip(1 - d2, 0, 1))
    kante = rauschen(r, n, n, 9, 9, 4) - 0.5
    grob = rauschen(r, n, n, 4, 4, 2) - 0.5
    bruch = x * 0.80 - y * 0.60 + kante * 0.34 + grob * 0.36
    da = (d2 < 1) & (bruch < 0.34)
    innen = da & (bruch > 0.20 - 0.10 * z)
    licht = np.clip(-x * 0.45 - y * 0.35 + z * 0.75, 0.10, 1)
    u = ((np.arctan2(x, z) / (2 * math.pi) + 0.5) * 64).astype(int) % 64
    v = np.clip(((0.5 + np.arcsin(np.clip(y, -1, 1)) / math.pi) * 32).astype(int), 0, 31)
    rgb = karte[v, u] * licht[:, :, None] * 1.12
    glut = np.clip(1 - np.hypot(x - 0.10, y + 0.02) / 0.62, 0, 1)
    schicht = np.array(H('#4a3b34')[:3], float) * (0.75 + 0.5 * strecken(kante))[:, :, None]
    rot = np.array(H('#e2602a')[:3], float)
    misch = (np.round(glut * 5) / 5 * 0.95)[:, :, None]
    rgb[innen] = (schicht * (1 - misch) + rot * misch)[innen]
    # lange Risse in der heilen Hälfte
    for _ in range(7):
        px, py, w = r.uniform(62, 82), r.uniform(30, 96), r.uniform(2.5, 3.9)
        for _ in range(int(r.uniform(18, 52))):
            i, k = int(py), int(px)
            if 0 <= i < n and 0 <= k < n and da[i, k] and not innen[i, k]:
                rgb[i, k] *= 0.42
            px += math.cos(w)
            py += math.sin(w)
            w += r.uniform(-0.45, 0.45)
    return bild(rgb, da * 255.0)


def truemmer():
    """Atlas 4 × 2 mit acht Brocken zu je 32 × 32."""
    out = Image.new('RGBA', (128, 64))
    for k in range(8):
        r = rng(f'truemmer{k}')
        n = 32
        y, x = (np.mgrid[0:n, 0:n] + 0.5 - n / 2) / (n / 2)
        w = np.arctan2(y, x)
        rand = 0.56 + 0.20 * np.cos(w * 2 + r.uniform(0, 6)) + 0.13 * np.cos(w * 3 + r.uniform(0, 6)) + 0.09 * np.cos(w * 5 + r.uniform(0, 6))
        d = np.hypot(x, y)
        da = d < rand
        v = strecken(rauschen(r, n, n, 5, 5, 3))
        licht = np.clip(0.75 - 0.55 * x / 0.7 - 0.45 * y / 0.7, 0.25, 1.15)
        rgb = rampe(v, ['#5f574f', '#7a7066', '#93887b', '#aba091']) * licht[:, :, None]
        glut = da & (x * 0.8 - y * 0.6 > rand * 0.55)
        rgb[glut] = np.array(H('#b5502a')[:3], float) * (0.6 + 0.5 * v[glut])[:, None]
        out.paste(bild(rgb, da * 255.0), ((k % 4) * 32, (k // 4) * 32))
    return out


# ------------------------------------------------------------------ Weiße Ebene
def fussspur():
    """Ein Stiefelabdruck mit Profil: linke Hälfte linker Fuß, rechte Hälfte rechter Fuß (32 × 16)."""
    t = Tex(32, 16)
    c = H('#9aa0a8')
    for ox, spiegel in ((0, False), (16, True)):
        for y in range(1, 15):
            a, b = {1: (6, 9), 2: (5, 10), 3: (5, 10), 4: (5, 11), 5: (5, 11), 6: (5, 11), 7: (6, 10), 8: (6, 9), 9: (7, 9),
                    10: (6, 9), 11: (6, 10), 12: (6, 10), 13: (6, 10), 14: (7, 9)}[y]
            for x in range(a, b + 1):
                profil = y in (3, 5, 11) and a < x < b
                t.p(ox + (15 - x if spiegel else x), y, (c[0], c[1], c[2], 70 if profil else 165))
    return t


def leerfaser():
    """Ein Knäuel aus Fäden, die kein Licht zurückwerfen; nur die Kanten verraten sie."""
    t = Tex(16, 16)
    r = rng('leerfaser')
    schwarz, rand, glanz = H('#050507'), H('#2b2b36'), H('#8e8ea6')
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, (y - 7.5) * 1.12)
            if d < 5.9:
                faden = (x * 2 + y * 3 + int(d)) % 7
                t.p(x, y, rand if faden == 0 or (faden == 3 and d > 4) else schwarz)
    for x, y in ((3, 13), (2, 14), (13, 2), (14, 1), (13, 12), (14, 13)):
        t.p(x, y, schwarz)
    for x, y in ((5, 4), (9, 3), (11, 7), (4, 9), (8, 11)):
        t.p(x, y, glanz)
    return t


def tarnumhang():
    """Umhang in Weiß, das zum Rand hin verschwindet, mit schwarzer Spange."""
    t = Tex(16, 16)
    W = [H('#9aa3ad'), H('#c3cad2'), H('#dfe4e9'), H('#f4f6f8')]
    breit = {2: (6, 9), 3: (4, 11), 4: (3, 12), 5: (3, 12), 6: (3, 12), 7: (2, 13), 8: (2, 13), 9: (2, 13), 10: (2, 13), 11: (1, 14), 12: (1, 14), 13: (1, 14), 14: (2, 13)}
    for y, (a, b) in breit.items():
        for x in range(a, b + 1):
            falte = (x + y // 4) % 4
            c = W[3] if falte == 0 else W[2] if falte in (1, 3) else W[1]
            if x in (a, b):
                c = W[0]
            al = 255 if y < 10 else 255 - (y - 9) * 38
            t.p(x, y, (c[0], c[1], c[2], al))
    for x, y in ((7, 4), (8, 4), (7, 5), (8, 5)):
        t.p(x, y, H('#08080b'))
    t.p(7, 4, H('#5a5a70'))
    return t


def tarn_schicht():
    """Rüstungsbild 64 × 32: Brust, Rücken und Ärmel aus hellem Stoff, unten durchscheinend."""
    t = Tex(64, 32)
    r = rng('tarn_schicht')
    W = [H('#aab3bc'), H('#c9d0d7'), H('#e2e7eb'), H('#f6f8fa')]

    def flaeche(x0, y0, b, h, aus=0):
        for y in range(h):
            for x in range(b):
                c = W[3] if (x + x0) % 4 == 1 else W[2] if (x + x0) % 4 in (0, 2) else W[1]
                if r.random() < 0.06:
                    c = W[1]
                t.p(x0 + x, y0 + y, (c[0], c[1], c[2], 255 if y < h - aus else 255 - (y - h + aus + 1) * 50))
    flaeche(20, 16, 8, 4)        # Schultern
    flaeche(16, 20, 24, 12, 3)   # Brust, Seiten, Rücken
    flaeche(44, 16, 4, 4)        # Ärmel oben; unten bleiben sie offen
    flaeche(40, 20, 16, 8, 3)    # Ärmel
    for x, y in ((23, 21), (24, 21), (23, 22), (24, 22)):
        t.p(x, y, H('#08080b'))
    for y in range(20, 26):
        t.p(23 if y % 2 else 24, y + 3 if y < 23 else y + 2, W[0])
    return t


def speichern(pfad, t):
    p = os.path.join(WURZEL, pfad)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    (Image.fromarray(t.a, 'RGBA') if isinstance(t, Tex) else t).save(p)
    return 1


def alles():
    n = 0
    h = 'environment/himmel/'
    n += speichern(h + 'mond_0.png', mond('grau', ['#8d8d92', '#a5a5a8', '#bcbcbd', '#d3d2cf'], 38, 0.34))
    n += speichern(h + 'mond_1.png', mond('sand', ['#a98f6c', '#c0a680', '#d3bb95', '#e4d2b0'], 22, 0.42))
    n += speichern(h + 'mond_2.png', eismond())
    n += speichern(h + 'mond_3.png', glutmond())
    n += speichern(h + 'planet_0.png', gasplanet('lumora', ['#e9d8c4', '#d9b79c', '#c48f80', '#b9c6cf', '#efe6d2', '#a98a96'], 15, 1.5, (38, 41, 9, 4.2, '#d98a6e')))
    n += speichern(h + 'planet_1.png', gasplanet('blau', ['#3f63a8', '#5b86c6', '#7fa9dc', '#a8c8e8', '#34518c'], 10, 2.2, (80, 24, 7, 3.2, '#dfeaf6')))
    n += speichern(h + 'planet_2.png', gasplanet('rost', ['#8a3f28', '#b0603a', '#cf8a55', '#e2b07a', '#6e3226'], 13, 2.0))
    n += speichern(h + 'planet_3.png', felsplanet('gruen', ['#1c3f6a', '#27558a', '#3a74a8'], ['#4f7a3e', '#6f9250', '#9a8a58', '#b8a67a'], '#eef3f6'))
    n += speichern(h + 'planet_4.png', gasplanet('violett', ['#57407e', '#7558a2', '#9a7cc2', '#c4a8dc', '#3f2f60'], 9, 2.8, (100, 38, 8, 3.6, '#e6b6e0')))
    n += speichern(h + 'ring_0.png', ring('hell', ['#e6d9c2', '#cdbba0', '#b8a48c', '#f0e6d4'], [(0.62, 0.035), (0.30, 0.012)]))
    n += speichern(h + 'ring_1.png', ring('eis', ['#cfe0ea', '#a8c0d0', '#e6f0f4', '#8fa8ba'], [(0.48, 0.05), (0.80, 0.02)]))
    n += speichern(h + 'sonne.png', sonne())
    n += speichern(h + 'korona.png', korona())
    n += speichern(h + 'galaxie.png', galaxie())
    n += speichern(h + 'milchstrasse.png', milchstrasse())
    n += speichern(h + 'mond_zerbrochen.png', zerbrochen())
    n += speichern(h + 'truemmer.png', truemmer())
    weiss, schwarz = Tex(16, 16, H('#ffffff')), Tex(16, 16, H('#030304'))
    n += speichern('block/leergrund.png', weiss)
    n += speichern('block/schwarzer_wuerfel.png', schwarz)
    n += speichern('environment/fussspur.png', fussspur())
    n += speichern('item/leerfaser.png', leerfaser())
    n += speichern('item/tarnumhang.png', tarnumhang())
    n += speichern('models/armor/tarnumhang_layer_1.png', tarn_schicht())
    return n


if __name__ == '__main__':
    print(alles(), 'Himmels-Texturen geschrieben')
