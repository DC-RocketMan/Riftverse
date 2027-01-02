"""Blöcke der großen Landschaften: Dünensand mit Windrippeln, Canyonfels, Flechtenfels, Dattelpalme, Agave, Sträucher.

    python3 tools/texturen/land.py

Sand, Gras und Sträucher mit Biomfarbe sind Graubilder, das Spiel färbt sie ein.
"""
import math
import os
import random
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
from weite import speichern  # noqa: E402


def kachel_rauschen(n, zellen, seed):
    """Weiches Rauschen, das an den Rändern nahtlos anschließt."""
    r = np.random.default_rng(seed)
    g = r.random((zellen, zellen))
    p = np.arange(n) * zellen / n
    i = p.astype(int)
    f = p - i
    f = f * f * (3 - 2 * f)
    a = g[np.ix_(i % zellen, i % zellen)]
    b = g[np.ix_(i % zellen, (i + 1) % zellen)]
    c = g[np.ix_((i + 1) % zellen, i % zellen)]
    d = g[np.ix_((i + 1) % zellen, (i + 1) % zellen)]
    fx, fy = f[None, :], f[:, None]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy - 0.5


def grau(v, tint=(1, 1, 1)):
    a = np.zeros((*v.shape, 4))
    for k in range(3):
        a[..., k] = v * tint[k]
    a[..., 3] = 255
    return a


def sand():
    n = 64
    y, x = np.mgrid[0:n, 0:n]
    w = 9 * kachel_rauschen(n, 4, 3) + 4 * kachel_rauschen(n, 8, 4)
    # Rippeln quer zum Wind: sanfte Luvseite, kurzer dunkler Lee-Schatten, ab und zu laufen zwei zusammen
    ph = (y + w + x * 0.0) * 13 / n + 0.55 * kachel_rauschen(n, 5, 9)
    t = ph - np.floor(ph)
    prof = np.where(t < 0.68, (t / 0.68) ** 1.2, 1 - ((t - 0.68) / 0.32))
    stark = 0.55 + 0.9 * (kachel_rauschen(n, 3, 21) + 0.5)
    korn = np.random.default_rng(5).normal(0, 1, (n, n))
    v = 214 + 30 * (prof - 0.55) * stark + 4.2 * korn + 10 * kachel_rauschen(n, 4, 12)
    for i in range(16):
        px, py = i % 4, i // 4
        speichern(grau(v[py * 16:py * 16 + 16, px * 16:px * 16 + 16]), 'block', f'duenensand_{i}')
    s = 206 + 5 * np.random.default_rng(8).normal(0, 1, (16, 16)) + 12 * kachel_rauschen(16, 4, 31)
    s += np.array([0, 2, -3, 1, 4, 0, -4, 0, 2, 3, -2, -5, 1, 2, 0, -2])[:, None]
    speichern(grau(s), 'block', 'duenensand_seite')


def fels(name, farbe, seed, lagen=7, risse=3, hell=1.0):
    """Sandsteinfels: waagrechte, leicht wellige Lagen, feine Körnung, ein paar Risse."""
    n = 16
    r = random.Random(seed)
    y, x = np.mgrid[0:n, 0:n]
    welle = 2.2 * kachel_rauschen(n, 4, seed + 1)
    band = np.array([r.uniform(-1, 1) for _ in range(n)])
    idx = np.floor(y + welle).astype(int) % n
    v = 1 + 0.07 * band[idx] + 0.05 * np.random.default_rng(seed).normal(0, 0.6, (n, n)) + 0.16 * kachel_rauschen(n, 4, seed + 2)
    a = np.zeros((n, n, 4))
    for k in range(3):
        a[..., k] = farbe[k] * v * hell
    for _ in range(risse):
        px, py = r.randrange(n), r.randrange(n)
        for _ in range(r.randint(3, 7)):
            a[py % n, px % n, :3] *= 0.74
            a[(py + 1) % n, px % n, :3] *= 1.07
            px += r.choice((1, 1, 1, 0))
            py += r.choice((0, 0, 1, -1))
    # kühle Schatten, warme Lichter
    l = a[..., :3].mean(axis=2, keepdims=True) / (sum(farbe) / 3)
    a[..., 2:3] *= 1 + 0.25 * (1 - l)
    a[..., 3] = 255
    speichern(a, 'block', name)


def flechten():
    n = 16
    r = np.random.default_rng(44)
    v = 84 + 9 * r.normal(0, 1, (n, n)) + 40 * kachel_rauschen(n, 4, 45) + 22 * kachel_rauschen(n, 8, 46)
    a = grau(v, (0.98, 1.0, 1.03))
    fleck = kachel_rauschen(n, 5, 47) + 0.35 * kachel_rauschen(n, 8, 48)
    for (lo, farbe) in ((0.27, (150, 152, 128)), (0.38, (172, 164, 96))):
        m = fleck > lo
        a[m, :3] = a[m, :3] * 0.35 + np.array(farbe) * (0.65 + 0.05 * r.normal(0, 1, (int(m.sum()), 1)))
    speichern(a, 'block', 'flechtenfels')


def palme():
    n = 16
    r = random.Random(6)
    a = np.zeros((n, n, 4))
    for y in range(n):
        for x in range(n):
            reihe = y // 4
            v = (x + reihe * 2) % 4
            # Rauten alter Blattansätze
            h = 0.74 + 0.09 * (3 - y % 4) + (0.08 if v in (1, 2) else -0.1) + r.uniform(-0.05, 0.05)
            if y % 4 == 3:
                h -= 0.22
            a[y, x] = (*(np.array((154, 116, 76)) * h), 255)
    speichern(a, 'block', 'dattelstamm')
    o = np.zeros((n, n, 4))
    for y in range(n):
        for x in range(n):
            d = max(abs(x - 7.5), abs(y - 7.5))
            h = 0.95 - 0.28 * (d > 6) + r.uniform(-0.09, 0.06) + 0.04 * math.sin(d * 3)
            o[y, x] = (*(np.array((176, 140, 92)) * h), 255)
    speichern(o, 'block', 'dattelstamm_top')
    # Laub: lange schmale Fiedern
    b = np.zeros((n, n, 4))
    b[..., :3] = (84, 112, 52)
    for i in range(15):
        x, y, ri = r.randrange(n), r.randrange(n), r.choice((-1, 1))
        for k in range(r.randint(7, 12)):
            h = 0.72 + 0.045 * k
            b[(y + k // 2) % n, (x + ri * k) % n] = (*(np.array((116, 142, 66)) * h), 255)
            if k % 2 == 0:
                b[(y + k // 2 + 1) % n, (x + ri * k) % n] = (*(np.array((78, 104, 46)) * h), 255)
    speichern(b, 'block', 'dattellaub')


def zeichne(a, x0, y0, x1, y1, c0, c1, breit=1):
    k = int(max(abs(x1 - x0), abs(y1 - y0)) * 2) + 1
    for i in range(k + 1):
        t = i / k
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        c = np.array(c0) * (1 - t) + np.array(c1) * t
        for b in range(breit if t < 0.6 else 1):
            px, py = int(round(x + b)), int(round(y))
            if 0 <= px < a.shape[1] and 0 <= py < a.shape[0]:
                a[py, px] = (*(c * (1 - 0.12 * b)), 255)


def leer(farbe):
    a = np.zeros((16, 16, 4))
    a[..., :3] = farbe
    return a


def pflanzen():
    r = random.Random(31)
    a = leer((96, 112, 70))
    # Agave: schwertförmige Blätter aus einer Mitte
    for w in (-78, -58, -40, -24, -9, 8, 23, 41, 57, 76):
        l = 12.5 - abs(w) * 0.045 + r.uniform(-1, 1)
        q = math.radians(w)
        zeichne(a, 7.5, 15, 7.5 + math.sin(q) * l * 0.72, 15 - math.cos(q) * l, (70, 86, 50), (176, 178, 116), 2)
    speichern(a, 'block', 'agave')
    # Silberstrauch: dürre Zweige mit graugrünen Blättchen
    a = leer((142, 148, 120))
    for i in range(9):
        w = math.radians(-62 + i * 15.5 + r.uniform(-5, 5))
        l = r.uniform(7.5, 12.5)
        x1, y1 = 7.5 + math.sin(w) * l * 0.85, 15 - math.cos(w) * l
        zeichne(a, 7.5, 15, x1, y1, (92, 76, 58), (132, 122, 96))
        for k in range(7):
            t = r.uniform(0.35, 1.05)
            x, y = int(7.5 + (x1 - 7.5) * t + r.choice((-1, 0, 1))), int(15 + (y1 - 15) * t + r.choice((-1, 0)))
            if 0 <= x < 16 and 0 <= y < 16:
                a[y, x] = (*(np.array((166, 172, 138)) * r.uniform(0.8, 1.15)), 255)
    speichern(a, 'block', 'silberstrauch')
    # Salbeibusch: dichter, runder, blaugrün
    a = leer((120, 136, 112))
    for i in range(150):
        w, d = r.uniform(0, math.pi), math.sqrt(r.random())
        x, y = int(7.5 + math.cos(w) * d * 7.6), int(15 - math.sin(w) * d * 10.5)
        h = 0.62 + 0.045 * (15 - y) + r.uniform(-0.12, 0.14)
        if 0 <= x < 16 and 0 <= y < 16:
            a[y, x] = (*np.clip(np.array((138, 154, 124)) * h, 0, 255), 255)
    for x in (6, 8, 9):
        a[15, x] = (86, 70, 52, 255)
    speichern(a, 'block', 'salbei')
    # Horstgras: dichtes, überhängendes Büschel, Farbe vom Biom
    a = leer((165, 165, 158))
    for i in range(34):
        w = r.gauss(0, 0.52)
        l = r.uniform(8, 15)
        x, y = 7.5 + r.uniform(-3, 3), 15.0
        for k in range(int(l)):
            t = k / l
            h = 118 + 96 * t + r.uniform(-8, 8)
            px, py = int(round(x)), int(round(y))
            if 0 <= px < 16 and 0 <= py < 16:
                a[py, px] = (h, h, h * (0.97 - 0.05 * t), 255)
            x += w * (0.35 + 1.1 * t)
            y -= 1 - 0.45 * t * abs(w)
    speichern(a, 'block', 'horstgras')


if __name__ == '__main__':
    sand()
    fels('canyonfels', (204, 132, 78), 71)
    fels('canyonfels_hell', (222, 160, 102), 72, risse=2)
    fels('canyonfels_dunkel', (172, 108, 66), 73, risse=4)
    fels('rotfels', (202, 114, 80), 74)
    flechten()
    palme()
    pflanzen()
