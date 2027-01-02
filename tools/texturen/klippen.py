"""Texturen der Irischen Klippenwelt (Meilenstein 14d-1): Klippenfels, Trockenmauer, Bruchstein, Kalkputz, Reet, Torf, Pflanzen.

    python3 tools/texturen/klippen.py
"""
import math
import os
import random
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
from weite import speichern  # noqa: E402
from land import kachel_rauschen, zeichne, leer  # noqa: E402

N = 16


def flaeche(farbe, v):
    a = np.zeros((N, N, 4))
    for k in range(3):
        a[..., k] = farbe[k] * v
    a[..., 3] = 255
    return a


def schiefer(name, farbe, seed, kontrast=1.0, moos=None):
    """Dünne waagrechte Platten mit dunklen Fugen, wie in den großen Klippen am Atlantik."""
    r, z = random.Random(seed), np.random.default_rng(seed)
    v = np.ones((N, N)) + 0.05 * z.normal(0, 1, (N, N)) + 0.14 * kachel_rauschen(N, 4, seed + 1)
    y = 0
    while y < N:
        dick = r.choice((1, 2, 2, 3))
        v[y:y + dick] *= 1 + kontrast * r.uniform(-0.09, 0.11)
        # Die Fuge läuft nicht durch, und über ihr liegt eine helle Kante
        x, rest = r.randrange(N), r.randint(8, 15)
        for i in range(rest):
            v[min(N - 1, y), (x + i) % N] *= 1 - 0.30 * kontrast
            v[(y + 1) % N, (x + i) % N] *= 1 + 0.10 * kontrast
        if r.random() < 0.7:
            sx = r.randrange(N)
            v[y:y + dick, sx] *= 0.72
        y += dick
    a = flaeche(farbe, v)
    if moos:
        m = kachel_rauschen(N, 4, seed + 5) + 0.6 * kachel_rauschen(N, 8, seed + 6) + 0.10
        f = np.clip(m * 7, 0, 1)[..., None]
        g = np.array(moos)[None, None, :] * (0.85 + 0.3 * z.random((N, N, 1)))
        a[..., :3] = a[..., :3] * (1 - f) + g * f
    speichern(a, 'block', name)


def steine(name, farben, seed, zahl, fuge=(58, 56, 52), flechte=0.0):
    """Aufgeschichtete Feldsteine: ein Voronoi-Muster aus breiten, flachen Brocken, das nahtlos anschließt."""
    r, z = random.Random(seed), np.random.default_rng(seed)
    p = []
    while len(p) < zahl:
        q = (r.uniform(0, N), r.uniform(0, N))
        if all(min(abs(q[0] - o[0]), N - abs(q[0] - o[0])) ** 2 + (1.7 * min(abs(q[1] - o[1]), N - abs(q[1] - o[1]))) ** 2 > 150 / zahl for o in p):
            p.append(q)
    ton = [np.array(r.choice(farben)) * r.uniform(0.86, 1.12) for _ in p]
    a = np.zeros((N, N, 4))
    a[..., 3] = 255
    for y in range(N):
        for x in range(N):
            d = []
            for i, (px, py) in enumerate(p):
                dx = (x + 0.5 - px + N / 2) % N - N / 2
                dy = ((y + 0.5 - py + N / 2) % N - N / 2) * 1.7
                d.append((math.hypot(dx, dy), i, dx, dy))
            d.sort()
            rand = d[1][0] - d[0][0]
            if rand < 0.75:
                c = np.array(fuge) * (0.8 + 0.35 * z.random())
            else:
                # oben links fällt das Licht ein
                c = ton[d[0][1]] * (1 - 0.055 * d[0][3] - 0.02 * d[0][2] + 0.05 * z.normal())
                if z.random() < flechte:
                    c = np.array((196, 198, 186)) * (0.9 + 0.15 * z.random())
            a[y, x, :3] = c
    speichern(a, 'block', name)


def putz():
    z = np.random.default_rng(5)
    v = 1 + 0.018 * z.normal(0, 1, (N, N)) + 0.07 * kachel_rauschen(N, 4, 15) + 0.04 * kachel_rauschen(N, 8, 16)
    a = flaeche((236, 234, 224), v)
    for x, y in ((3, 11), (4, 11), (12, 4)):
        a[y, x, :3] *= 0.9
    speichern(a, 'block', 'kalkputz')


def reet():
    """Halme von der Seite, und die Enden von oben gesehen."""
    z, r = np.random.default_rng(8), random.Random(8)
    v = np.ones((N, N))
    for x in range(N):
        v[:, x] *= r.uniform(0.80, 1.14)
        for _ in range(3):
            y = r.randrange(N)
            v[y:y + 3, x] *= r.uniform(0.74, 0.92)
    v += 0.05 * z.normal(0, 1, (N, N))
    for y in (4, 5, 12, 13):
        v[y] *= 0.84 if y % 2 else 1.06
    speichern(flaeche((170, 146, 98), v), 'block', 'reet')


def torf():
    z = np.random.default_rng(12)
    v = 1 + 0.10 * z.normal(0, 1, (N, N)) + 0.5 * kachel_rauschen(N, 4, 13) + 0.3 * kachel_rauschen(N, 8, 14)
    a = flaeche((58, 42, 31), v)
    r = random.Random(4)
    for _ in range(9):   # helle Fasern
        x, y = r.randrange(N), r.randrange(N)
        for i in range(r.randint(2, 4)):
            a[(y + (i // 2)) % N, (x + i) % N, :3] = np.array((112, 86, 56)) * r.uniform(0.85, 1.1)
    for _ in range(7):   # nasse Stellen glänzen
        a[r.randrange(N), r.randrange(N), :3] = (92, 92, 90)
    speichern(a, 'block', 'torf')
    # Stapel: Ziegel im Verband, mit Luft dazwischen
    a = flaeche((26, 19, 15), np.ones((N, N)))
    for zeile in range(4):
        ver = 0 if zeile % 2 else 4
        for k in range(-1, 3):
            c = np.array((88, 64, 45)) * r.uniform(0.82, 1.15)
            for y in range(zeile * 4, zeile * 4 + 3):
                for x in range(k * 8 + ver, k * 8 + ver + 7):
                    if 0 <= x < N:
                        a[y, x, :3] = c * (1.12 if y == zeile * 4 else 1.0) * (1 + 0.07 * z.normal())
    speichern(a, 'block', 'torfstapel_side')
    a = flaeche((26, 19, 15), np.ones((N, N)))
    for i in range(4):
        for k in range(2):
            c = np.array((94, 69, 48)) * r.uniform(0.85, 1.12)
            for y in range(k * 8, k * 8 + 7):
                for x in range(i * 4, i * 4 + 3):
                    a[y, x, :3] = c * (1 + 0.07 * z.normal())
    speichern(a, 'block', 'torfstapel_top')
    # Torfziegel als Gegenstand
    a = np.zeros((N, N, 4))
    for y in range(N):
        for x in range(N):
            u, w = (x + y) / 2, (x - y) / 2
            if 4.2 <= u <= 11.2 and -3.2 <= w <= 3.4:
                oben = y < 15 - x - 2 + 3
                c = np.array((104, 76, 52) if w > -0.6 else (74, 54, 38)) * (1 + 0.09 * z.normal())
                a[y, x] = (*c, 255)
    kante = a[..., 3] > 0
    for y in range(N):
        for x in range(N):
            if kante[y, x] and not all(0 <= y + d < N and 0 <= x + e < N and kante[y + d, x + e] for d, e in ((0, 1), (1, 0), (0, -1), (-1, 0))):
                a[y, x, :3] *= 0.55
    speichern(a, 'item', 'torfziegel')


def pflanzen():
    r = random.Random(77)

    def setz(a, x, y, c, k=1.0):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < N and 0 <= y < N:
            a[y, x] = (*np.clip(np.array(c) * k, 0, 255), 255)

    # Binsen: steifes, dunkles Büschel mit strohigen Spitzen
    a = leer((88, 96, 56))
    for i in range(30):
        w = r.gauss(0, 0.34)
        l, x = r.uniform(9, 15.5), 7.5 + r.uniform(-2.2, 2.2)
        for k in range(int(l)):
            t = k / l
            c = np.array((62, 82, 40)) * (1 - t) + np.array((150, 128, 78)) * t if t > 0.45 else np.array((62, 82, 40)) * (0.8 + 0.6 * t)
            setz(a, x + w * k * (0.5 + 0.5 * t), 15 - k, c, r.uniform(0.88, 1.1))
    speichern(a, 'block', 'binsen')
    # Heidekraut: niedrige Zweige voller kleiner rosa Blüten
    a = leer((120, 80, 110))
    for i in range(11):
        w = math.radians(-66 + i * 13 + r.uniform(-5, 5))
        l = r.uniform(6, 10.5)
        x1, y1 = 7.5 + math.sin(w) * l, 15 - math.cos(w) * l
        zeichne(a, 7.5 + (i - 5) * 0.5, 15, x1, y1, (62, 58, 34), (78, 92, 48))
        for k in range(8):
            t = r.uniform(0.35, 1.05)
            setz(a, 7.5 + (x1 - 7.5) * t + r.choice((-1, 0, 1)), 15 + (y1 - 15) * t + r.choice((-1, 0)), r.choice(((176, 92, 158), (196, 122, 180), (150, 70, 132), (210, 150, 196))), r.uniform(0.9, 1.1))
    speichern(a, 'block', 'heidekraut')
    # Klippengold: orange Blüten auf dünnen Stielen, dazwischen braune Ähren
    a = leer((180, 120, 50))
    for i in range(13):
        x0, w = 7.5 + r.uniform(-4, 4), r.uniform(-0.28, 0.28)
        l = r.uniform(7, 13)
        x1 = x0 + w * l
        aehre = i % 4 == 3
        zeichne(a, x0, 15, x1, 15 - l, (52, 74, 34), (92, 104, 46))
        if aehre:
            for k in range(4):
                setz(a, x1 + w * k * 0.6, 15 - l - k + 1, (150, 104, 76), 0.85 + 0.1 * k)
        else:
            c = r.choice(((244, 152, 24), (252, 176, 40), (232, 130, 20)))
            for dx, dy, k in ((0, 0, 0.72), (-1, 0, 1), (1, 0, 1), (0, -1, 1.1), (0, 1, 0.86)):
                setz(a, x1 + dx, 15 - l + dy, c, k)
    speichern(a, 'block', 'klippengold')
    # Schafgarbe: weiße Schirme
    a = leer((180, 190, 150))
    for x0, l, b in ((4, 9, 2), (8, 13, 3), (12, 10, 2), (10, 7, 1)):
        zeichne(a, 8 + (x0 - 8) * 0.5, 15, x0, 15 - l, (62, 92, 42), (104, 128, 66))
        for dx in range(-b, b + 1):
            setz(a, x0 + dx, 15 - l - (1 if abs(dx) < b else 0), (244, 244, 234), r.uniform(0.92, 1.03))
            setz(a, x0 + dx, 15 - l, (222, 224, 208), r.uniform(0.9, 1.05))
        for k in range(3):
            setz(a, 8 + (x0 - 8) * 0.7 + r.choice((-1, 1)), 15 - l * 0.45 - k, (82, 116, 54))
    speichern(a, 'block', 'schafgarbe')
    # Rotklee: runde Köpfchen über Kleeblättern
    a = leer((120, 130, 80))
    for i in range(26):
        setz(a, r.uniform(1, 14), r.uniform(11, 15), r.choice(((72, 122, 46), (92, 144, 58), (58, 100, 40))))
    for x0, l in ((4, 7), (8, 10), (12, 8), (10, 5)):
        zeichne(a, x0, 15, x0, 15 - l, (62, 96, 42), (92, 120, 58))
        for dx, dy, k in ((0, 0, 0.9), (-1, 0, 0.85), (1, 0, 0.95), (0, -1, 1.15), (-1, -1, 1.0), (1, -1, 1.05)):
            setz(a, x0 + dx, 15 - l + dy, (190, 84, 142), k)
    speichern(a, 'block', 'rotklee')
    # Stechginster: dichter dunkler Busch voller gelber Blüten
    a = leer((80, 96, 40))
    for i in range(190):
        w, d = r.uniform(0, math.pi), math.sqrt(r.random())
        x, y = 7.5 + math.cos(w) * d * 7.8, 15 - math.sin(w) * d * 13
        gelb = r.random() < 0.26 and y < 12
        setz(a, x, y, (246, 204, 44) if gelb else (62, 88, 38), r.uniform(0.82, 1.14) if gelb else 0.66 + 0.04 * (15 - y) + r.uniform(-0.1, 0.1))
    speichern(a, 'block', 'stechginster')


def holz(h, b, seed, farbe=(128, 98, 64)):
    z, r = np.random.default_rng(seed), random.Random(seed)
    v = np.ones((h, b)) + 0.05 * z.normal(0, 1, (h, b))
    for y in range(h):
        v[y] *= r.uniform(0.86, 1.1) * (0.78 if y % 5 == 0 else 1)
    a = np.zeros((h, b, 4))
    for k in range(3):
        a[..., k] = farbe[k] * v
    a[..., 3] = 255
    return a


def teer(h, b, seed):
    z = np.random.default_rng(seed)
    v = 1 + 0.10 * z.normal(0, 1, (h, b))
    a = np.zeros((h, b, 4))
    for k, c in enumerate((44, 42, 44)):
        a[..., k] = c * v
    a[..., 3] = 255
    return a


def maschine():
    # Windrad: helles Gehäuse mit Nabe in der Mitte, daneben Nieten; läuft es, glimmt ein Lämpchen
    for an in (False, True):
        z = np.random.default_rng(3)
        a = flaeche((150, 154, 156), 1 + 0.04 * z.normal(0, 1, (N, N)))
        a[0, :, :3] *= 1.18
        a[:, 0, :3] *= 1.10
        a[-1, :, :3] *= 0.66
        a[:, -1, :3] *= 0.74
        for y in range(N):
            for x in range(N):
                d = math.hypot(x - 7.5, y - 7.5)
                if d < 5.2:
                    a[y, x, :3] = np.array((74, 78, 82)) * (1.1 - 0.03 * (x + y - 15))
                if d < 3.6:
                    a[y, x, :3] = np.array((112, 116, 120)) * (1.1 - 0.03 * (x + y - 15))
                if d < 1.6:
                    a[y, x, :3] = (40, 42, 46)
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            a[y, x, :3] = (92, 96, 98)
        a[13, 7:9, :3] = (120, 232, 130) if an else (62, 78, 64)
        speichern(a, 'block', 'windrad_front' + ('_on' if an else ''))
    # Leuchtfeuer: Messingkäfig mit Linse
    a = np.zeros((N, N, 4))
    for y in range(N):
        for x in range(N):
            rand = x in (0, 15) or y in (0, 1, 14, 15) or x in (5, 10) and False
            hell = 1 - 0.02 * abs(x - 7.5) * abs(y - 7.5)
            a[y, x] = (*(np.array((176, 138, 62)) if rand else np.array((255, 244, 200)) * hell * (0.93 if y % 3 == 0 else 1)), 255)
    speichern(a, 'block', 'leuchtfeuer')
    # Rotor: weiße Flügel mit roter Spitze, graue Nabe (UV von WindradRenderer.modell)
    a = np.zeros((32, 64, 4))
    z = np.random.default_rng(6)
    a[...] = (0, 0, 0, 0)
    a[0:17, 0:24] = (*(96, 100, 104), 255)
    a[0:20, 24:50] = (*(226, 226, 220), 255)
    a[0:6, 38:50] = (*(186, 52, 42), 255)
    a[..., :3] *= (1 + 0.035 * z.normal(0, 1, (32, 64)))[..., None]
    speichern(a, 'entity', 'windrad_rotor')
    # Ruderboot: außen geteertes Leinen, innen helle Rippen
    a = np.zeros((128, 128, 4))
    a[0:20, 0:80] = holz(20, 80, 11)
    a[3:17, 40:74] = teer(14, 34, 14)
    a[20:72, 0:80] = teer(52, 80, 12)
    for (u, v, b, h, t) in ((0, 20, 16, 7, 2), (40, 20, 14, 10, 2), (40, 34, 8, 9, 2), (0, 48, 34, 7, 2), (0, 60, 34, 7, 2)):
        # Rückseite des Kastens liegt innen: Rippen und oben eine Holzleiste
        innen = holz(h, b, 20 + v)
        innen[:, ::4, :3] *= 0.72
        a[v + t:v + t + h, u + 2 * t + b:u + 2 * t + 2 * b] = innen
        a[v:v + t, u + t:u + t + b] = holz(t, b, 30 + v, (150, 116, 74))
        a[v + t, u:u + 2 * (b + t), :3] = (120, 92, 60)
    a[72:120, 0:64] = holz(48, 64, 17, (150, 120, 80))
    speichern(a, 'entity', 'ruderboot')
    # Gegenstand: Boot von der Seite
    a = np.zeros((N, N, 4))
    for x in range(1, 15):
        oben = 8 - (2 if x > 12 else 1 if x > 10 or x < 2 else 0)
        unten = 12 - max(0, x - 11) - max(0, 2 - x)
        for y in range(oben, unten + 1):
            a[y, x] = (*((132, 102, 66) if y == oben else (50, 48, 50) if y < unten else (34, 33, 35)), 255)
    for i in range(9):
        a[3 + i, 4 + i] = (*(168, 136, 90), 255)
    for x, y in ((12, 12), (13, 12), (13, 13), (12, 13), (14, 13)):
        a[y, x] = (*(150, 120, 78), 255)
    speichern(a, 'item', 'ruderboot')
    # Torfziegel: ein länglicher, faseriger Ziegel, schräg gesehen
    z = np.random.default_rng(9)
    a = np.zeros((N, N, 4))
    for y in range(N):
        for x in range(N):
            k = y - (10 - x * 0.35)
            if 1 <= x <= 14 and -3.4 <= k <= 4.2:
                deckel = k < -0.4
                c = np.array((122, 90, 60) if deckel else (78, 56, 38)) * (1 + 0.10 * z.normal())
                if x == 1 or x == 14 or k < -2.6 or k > 3.2:
                    c = c * 0.62
                a[y, x] = (*c, 255)
    speichern(a, 'item', 'torfziegel')


if __name__ == '__main__':
    schiefer('klippenfels', (92, 94, 92), 101)
    schiefer('klippenfels_hell', (136, 132, 120), 102, 0.8)
    schiefer('klippenfels_dunkel', (60, 62, 64), 103)
    schiefer('klippenfels_moos', (84, 88, 80), 104, 0.9, (92, 112, 52))
    steine('trockenmauer', ((128, 126, 118), (108, 106, 100), (150, 146, 134), (94, 94, 92)), 21, 13, flechte=0.07)
    steine('bruchstein', ((126, 122, 112), (112, 108, 98), (142, 136, 122), (98, 96, 90)), 33, 9, fuge=(92, 88, 80), flechte=0.03)
    putz()
    reet()
    torf()
    pflanzen()
    maschine()
