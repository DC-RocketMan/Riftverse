"""Verlassene Minen (Meilenstein 13a): Texturen für Rost, Maschinen, Lampen und Gleise.

    python3 tools/texturen/minen.py
"""
import json
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(__file__))
from lib import Tex, H  # noqa: E402
from lumora import mix, hell, dunkel, speichern  # noqa: E402

T = (0, 0, 0, 0)
ROST = [H('#3f2317'), H('#5c3320'), H('#79452a'), H('#955b38'), H('#b57c52')]
STAHL = [H('#2b2a2c'), H('#403e40'), H('#575456'), H('#716d6e'), H('#8f8a89')]
GELB = [H('#7d5a1e'), H('#a87c28'), H('#c99a37'), H('#d9b057'), H('#e6c67a')]
LICHT = [H('#c96a18'), H('#f2a038'), H('#ffd070'), H('#fff2c4')]
TOT = [H('#2e2c28'), H('#47443d'), H('#625e54')]


def r_(name):
    return random.Random('minen:' + name)


def flecken(rnd, n, rmin, rmax):
    """Weiche Fleckenmaske 0 bis 1, kachelbar."""
    p = [(rnd.uniform(0, 16), rnd.uniform(0, 16), rnd.uniform(rmin, rmax)) for _ in range(n)]

    def f(x, y):
        best = 0
        for px, py, r in p:
            dx = min(abs(x - px), 16 - abs(x - px))
            dy = min(abs(y - py), 16 - abs(y - py))
            best = max(best, 1 - math.hypot(dx, dy) / r)
        return best
    return f


def blech(name, farben, rost_anteil, nieten=True, fugen=((0, 0, 15, 15),)):
    """Metallplatte: ruhige Grundfläche, Kanten, Nieten, Rost, der von oben nach unten läuft."""
    rnd = r_(name)
    t = Tex(16, 16)
    m = flecken(rnd, 5, 2.5, 5.5)
    for y in range(16):
        for x in range(16):
            c = farben[2] if rnd.random() < 0.8 else farben[1 if rnd.random() < 0.5 else 3]
            if m(x, y) > 1 - rost_anteil:
                c = ROST[2 if rnd.random() < 0.6 else (1 if rnd.random() < 0.6 else 3)]
            t.p(x, y, c)
    for x0, y0, x1, y1 in fugen:
        for x in range(x0, x1 + 1):
            t.p(x, y0, mix(t.get(x, y0), farben[4], 0.45))
            t.p(x, y1, mix(t.get(x, y1), farben[0], 0.7))
        for y in range(y0, y1 + 1):
            t.p(x0, y, mix(t.get(x0, y), farben[4], 0.3))
            t.p(x1, y, mix(t.get(x1, y), farben[0], 0.6))
        if nieten:
            for x, y in ((x0 + 2, y0 + 2), (x1 - 2, y0 + 2), (x0 + 2, y1 - 2), (x1 - 2, y1 - 2)):
                t.p(x, y, farben[4])
                t.p(x, y + 1, farben[0])
                # Rostfahne unter der Niete
                for k in range(2, 2 + rnd.randint(1, 4)):
                    if y + k < 15:
                        t.p(x, y + k, mix(t.get(x, y + k), ROST[1], 0.65))
    return t


def stahltraeger():
    rnd = r_('traeger')
    t = Tex(16, 16)
    for y in range(16):
        for x in range(16):
            innen = 3 <= x <= 12
            c = STAHL[1] if innen else STAHL[3]
            if rnd.random() < 0.18:
                c = mix(c, ROST[2], 0.7)
            t.p(x, y, c)
    for y in range(16):
        t.p(0, y, STAHL[4]); t.p(2, y, STAHL[2]); t.p(3, y, STAHL[0]); t.p(12, y, STAHL[2]); t.p(13, y, STAHL[4]); t.p(15, y, STAHL[1])
    # Kreuzverstrebung
    for i in range(16):
        x = 4 + round(i * 7 / 15)
        t.p(x, i, ROST[2]); t.p(15 - x, i, ROST[1])
    for y in (1, 9):
        for x in (1, 14):
            t.p(x, y, ROST[3])
    return t


def stahltraeger_top():
    t = Tex(16, 16, T)
    for y in range(16):
        for x in range(16):
            t.p(x, y, STAHL[1])
    t.rect(0, 0, 15, 2, STAHL[3]); t.rect(0, 13, 15, 15, STAHL[2]); t.rect(6, 3, 9, 12, STAHL[2])
    t.rect(0, 0, 15, 0, STAHL[4])
    for x in (3, 11):
        t.p(x, 1, ROST[2]); t.p(x, 14, ROST[2])
    return t


def gitterrost():
    t = Tex(16, 16, T)
    rnd = r_('gitter')
    for i in range(16):
        for j in range(16):
            if j % 4 == 0 or i % 4 == 0:
                c = STAHL[3] if j % 4 == 0 else STAHL[2]
                if rnd.random() < 0.3:
                    c = ROST[2 + rnd.randint(0, 1)]
                t.p(i, j, c)
    t.frame(0, 0, 15, 15, STAHL[1])
    return t


def rostgitter():
    t = Tex(16, 16, T)
    rnd = r_('stangen')
    for y in range(16):
        for x in (1, 5, 9, 13):
            t.p(x, y, ROST[3 if rnd.random() < 0.4 else 2]); t.p(x + 1, y, ROST[1])
    for y in (2, 13):
        for x in range(16):
            t.p(x, y, ROST[3]); t.p(x, y + 1, ROST[0])
    return t


def warnstreifen():
    rnd = r_('warn')
    t = Tex(16, 16)
    m = flecken(rnd, 5, 2, 4)
    for y in range(16):
        for x in range(16):
            c = GELB[3] if (x + y) % 16 < 8 else STAHL[0]
            if m(x, y) > 0.55:
                c = mix(c, ROST[1], 0.8)
            elif rnd.random() < 0.12:
                c = dunkel(c, 0.2)
            t.p(x, y, c)
    return t


def rostschotter():
    rnd = r_('schotter')
    t = Tex(16, 16)
    farben = [H('#5a3420'), H('#74442a'), H('#8b5734'), H('#6b5548'), H('#80695a'), H('#a06a3e')]
    for y in range(16):
        for x in range(16):
            t.p(x, y, farben[rnd.choice((0, 1, 1, 2, 3))])
    for _ in range(16):
        x, y = rnd.randrange(16), rnd.randrange(16)
        c = rnd.choice(farben[2:])
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            t.p((x + dx) % 16, (y + dy) % 16, c if dy == 0 else dunkel(c, 0.25))
    return t


def band_top(frames):
    """Förderband von oben; angetrieben läuft das Muster (Laufrichtung nach oben im Bild)."""
    t = Tex(16, 16 * frames)
    for f in range(frames):
        rnd = r_('band')
        for y in range(16):
            for x in range(16):
                yy = (y + f * 8 // max(1, frames) * 1) % 8
                g = STAHL[0] if yy not in (3, 4) else STAHL[1]
                if rnd.random() < 0.10:
                    g = mix(g, ROST[1], 0.5)
                if abs(x - 7.5) < 6 and yy == (3 + int(abs(x - 7.5) / 2)) % 8:
                    g = STAHL[2]
                t.p(x, y + 16 * f, g)
            for x in (0, 15):
                t.p(x, y + 16 * f, ROST[2 if y % 5 else 3])
            for x in (1, 14):
                t.p(x, y + 16 * f, ROST[0])
    return t


def band_seite():
    t = blech('bandseite', ROST, 0.2, False)
    for x in (3, 11):
        t.disc(x, 8, 2.6, STAHL[1]); t.disc(x, 8, 1.2, STAHL[3])
    t.rect(0, 0, 15, 1, STAHL[0])
    return t


def gleis(an):
    t = Tex(16, 16, T)
    rnd = r_('gleis')
    for y0 in (1, 6, 11):
        for y in range(y0, y0 + 3):
            for x in range(16):
                t.p(x, y, H('#5b4634') if y < y0 + 2 else H('#3c2d21'))
                if rnd.random() < 0.2:
                    t.p(x, y, H('#6e5741'))
    for y in range(16):
        for x, c in ((2, ROST[1]), (3, STAHL[4]), (4, ROST[2]), (11, ROST[1]), (12, STAHL[4]), (13, ROST[2])):
            t.p(x, y, c)
    for y in range(16):
        c = LICHT[2 if y % 4 < 2 else 1] if an else TOT[0]
        t.p(7, y, c); t.p(8, y, dunkel(c, 0.2))
    return t


def lampe(an):
    t = Tex(16, 16)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) / 8
            c = mix(LICHT[3], LICHT[1], d) if an else mix(TOT[2], TOT[0], d)
            t.p(x, y, c)
    if not an:
        t.line(4, 3, 9, 9, H('#7c776b')); t.line(9, 9, 11, 8, H('#7c776b'))
    for x in (0, 5, 10, 15):
        for y in range(16):
            t.p(x, y, ROST[2 if x in (0, 15) else 1])
    for y in (0, 1, 14, 15):
        for x in range(16):
            t.p(x, y, ROST[2 if y in (0, 14) else 1])
    return t


def flutlicht(an):
    t = blech('flut', STAHL, 0.25, False)
    for cx in (4, 11):
        for cy in (4, 11):
            for y in range(16):
                for x in range(16):
                    d = math.hypot(x - cx - 0.0, y - cy)
                    if d <= 3.2:
                        t.p(x, y, (LICHT[3] if d < 2.2 else LICHT[2]) if an else (TOT[2] if d < 2.2 else TOT[1]))
    return t


def warnleuchte(an):
    t = Tex(16, 16)
    a = [H('#6a0c0c'), H('#d82020'), H('#ff6a50'), H('#ffd0c0')] if an else [H('#2a0f0f'), H('#4c1a18'), H('#642622'), H('#7c3a34')]
    for y in range(16):
        for x in range(16):
            t.p(x, y, a[2] if 5 <= x <= 7 else a[1] if x < 12 else a[0])
    for x in range(16):
        t.p(x, 0, a[3]); t.p(x, 15, STAHL[1]); t.p(x, 14, STAHL[2])
    return t


def tiefenerz(rand=False):
    """Mischerz: Eisen (beige), Kupfer (orange) und Zinn (blauweiß) in einem dunklen Stein."""
    rnd = r_('tiefenerz')
    t = Tex(16, 16)
    st = [H('#35353a'), H('#424248'), H('#4f4f55'), H('#5d5d62')]
    for y in range(16):
        for x in range(16):
            t.p(x, y, st[rnd.choice((0, 1, 1, 2, 2, 3))])
    sorten = [(H('#e0b898'), H('#a87858')), (H('#f08850'), H('#a04820')), (H('#cfe4ee'), H('#7a98a8'))]
    for i, (x, y) in enumerate(((2, 2), (9, 1), (6, 6), (12, 7), (2, 10), (8, 11), (13, 13))):
        h, d = sorten[i % 3]
        for dx, dy, c in ((0, 0, h), (1, 0, h), (2, 1, d), (0, 1, h), (1, 1, h), (1, 2, d), (0, 2, d)):
            t.p((x + dx) % 16, (y + dy) % 16, c)
    return t


def kratzspuren():
    t = Tex(16, 16, T)
    for k, x0 in enumerate((2, 5, 9, 12)):
        lang = (13, 15, 14, 11)[k]
        for i in range(lang):
            x = x0 + round(i * 0.18)
            y = 1 + i
            t.p(x, y, H('#0d0b0b'))
            if 2 < i < lang - 2:
                t.p(x + 1, y, H('#1d1918'))
            t.p(x - 1, y, H('#c9b8a6', 150))
    return t


def stempeluhr():
    t = Tex(16, 16, T)
    t.disc(7.5, 7.5, 6.6, ROST[1]); t.disc(7.5, 7.5, 5.6, H('#d8cfb4'))
    for i in range(12):
        w = i * math.pi / 6
        t.p(round(7.5 + 4.6 * math.cos(w)), round(7.5 + 4.6 * math.sin(w)), H('#3a332a'))
    # 3 Uhr 17: Alle Uhren der Minen stehen auf derselben Zeit
    t.line(7, 7, 10, 8, H('#1a1614')); t.line(7, 7, 11, 5, H('#1a1614')); t.p(7, 7, H('#902018'))
    return t


def aushang(n):
    rnd = r_(f'aushang{n}')
    t = Tex(16, 16, T)
    p = [H('#d9cdaa'), H('#c8b98f'), H('#b09c70')]
    y1 = 14 if n != 1 else 11
    for y in range(1, y1 + 1):
        for x in range(2, 14):
            if y == y1 and rnd.random() < 0.5:
                continue
            t.p(x, y, p[0] if rnd.random() < 0.8 else p[1])
    t.p(7, 1, H('#a02018'))
    if n == 2:     # Warnplakat
        t.rect(3, 3, 12, 8, H('#b03020')); t.rect(7, 4, 8, 6, H('#f0e0c0')); t.rect(7, 7, 8, 7, H('#f0e0c0'))
        for y in (10, 12):
            for x in range(4, 12):
                t.p(x, y, H('#5a4c3a'))
    else:          # Dienstplan oder Zettel
        for y in range(3, y1 - 1, 2):
            for x in range(4, 12 - (y * 7 % 4)):
                t.p(x, y, H('#5a4c3a'))
        if n == 0:
            for y in range(3, 13):
                t.p(8, y, H('#8a7a5a'))
            t.rect(4, 9, 11, 12, p[0])     # Der Plan endet mitten in der Schicht
    return t


def generator(front, stufe):
    t = blech('gen' + str(front), STAHL, 0.3)
    if front:
        t.disc(7.5, 7.5, 5.4, STAHL[0]); t.ring(7.5, 7.5, 5, ROST[3])
        n = 4
        an = stufe == 5
        for i in range(8):
            w = i * math.pi / 4
            t.line(8, 8, round(7.5 + 4 * math.cos(w)), round(7.5 + 4 * math.sin(w)), LICHT[1] if an else ROST[1])
        t.disc(7.5, 7.5, 1.4, LICHT[3] if an else STAHL[3])
        for i in range(n):
            t.p(2 + i * 4, 15 - 1, H('#58e070') if stufe > i else H('#701818'))
            t.p(3 + i * 4, 15 - 1, H('#2a7a3a') if stufe > i else H('#401010'))
    else:
        for y in (4, 7, 10):
            t.rect(3, y, 12, y, STAHL[0]); t.rect(3, y + 1, 12, y + 1, STAHL[4])
    return t


def brecher(teil, an=False):
    if teil == 'top':
        t = Tex(16, 16)
        for y in range(16):
            for x in range(16):
                t.p(x, y, STAHL[0])
        for i in range(0, 16, 4):
            for y in range(16):
                t.p(i + 1 + (y // 4) % 2, y, ROST[3]); t.p(i + 2 + (y // 4) % 2, y, STAHL[3])
        t.frame(0, 0, 15, 15, ROST[2]); t.frame(1, 1, 14, 14, ROST[1])
        return t
    t = blech('brecher', GELB, 0.45)
    if teil == 'front':
        t.rect(3, 8, 12, 13, STAHL[0]); t.frame(3, 8, 12, 13, STAHL[3])
        for x in range(4, 12, 2):
            t.p(x, 9, STAHL[4]); t.p(x, 10, STAHL[2])
        t.p(12, 4, H('#58e070') if an else H('#701818'))
    return t


def tuer(oben):
    t = blech('tuer' + str(oben), STAHL, 0.28, False)
    for y in range(16):
        t.p(1, y, STAHL[4]); t.p(14, y, STAHL[0])
    if oben:
        t.rect(4, 3, 11, 5, STAHL[0]); t.frame(3, 2, 12, 6, ROST[2])
        for i in range(5):
            t.p(4 + i, 9 + i, H('#1a1614')); t.p(6 + i, 8 + i, H('#1a1614'))
    else:
        t.disc(11, 3, 2.4, ROST[3]); t.disc(11, 3, 1.1, STAHL[0])
        t.rect(2, 8, 13, 9, ROST[1]); t.rect(2, 8, 13, 8, ROST[3])
        for x in range(2, 14):
            if (x // 2) % 2:
                t.p(x, 13, GELB[3]); t.p(x, 14, GELB[2])
            else:
                t.p(x, 13, STAHL[0]); t.p(x, 14, STAHL[0])
    return t


def blindschirm():
    t = Tex(16, 16, T)
    blass, licht, stiel = H('#a8c8c8'), H('#d8fff8'), H('#c8c0b0')
    for x0, h, r in ((4, 6, 2), (10, 9, 3), (13, 4, 1)):
        for y in range(h):
            t.p(x0, 15 - y, stiel if y % 3 else dunkel(stiel, 0.2))
        for dx in range(-r, r + 1):
            for dy in range(0, r):
                if abs(dx) + dy <= r:
                    t.p(x0 + dx, 15 - h - dy, licht if dy == 0 else blass)
        t.p(x0, 15 - h - r + 1, H('#7a9a9c'))
    return t


def keilriemen():
    t = Tex(16, 16, T)
    t.ring(7.5, 7.5, 5.4, STAHL[0], 1.4); t.ring(7.5, 7.5, 5.4, STAHL[2], 0.5)
    for i in range(14):
        w = i * math.pi / 7
        t.p(round(7.5 + 4 * math.cos(w)), round(7.5 + 4 * math.sin(w)), STAHL[1])
    return t


def brocken():
    t = Tex(16, 16, T)
    rnd = r_('brocken')
    t.shaded_disc(7.5, 8.5, 5.6, [H('#2e2e34'), H('#3d3d44'), H('#4c4c54'), H('#5e5e66'), H('#74747c')])
    for (x, y), c in zip(((4, 6), (9, 5), (7, 10), (11, 9), (5, 11)), (H('#e0b898'), H('#f08850'), H('#cfe4ee'), H('#e0b898'), H('#f08850'))):
        t.p(x, y, c); t.p(x + 1, y, c); t.p(x, y + 1, dunkel(c, 0.3))
    t.outline()
    return t


def grubenhelm():
    """Gelber Helm mit Krempe und Stirnlampe."""
    t = Tex(16, 16, T)
    for y, (a, b) in enumerate(((5, 10), (3, 12), (2, 13), (2, 13), (2, 13), (2, 13), (2, 13)), 3):
        for x in range(a, b + 1):
            t.p(x, y, GELB[4] if x - a < 2 and y < 6 else GELB[3] if x < 8 else GELB[2] if x < 12 else GELB[1])
    for y in range(3, 9):
        t.p(8, y, GELB[4]); t.p(4, y + 1, dunkel(GELB[2], 0.1)); t.p(11, y + 1, GELB[1])
    t.rect(1, 10, 14, 10, GELB[1]); t.rect(1, 11, 14, 11, GELB[0])
    t.rect(6, 5, 9, 8, STAHL[1]); t.rect(6, 5, 9, 5, STAHL[3]); t.rect(7, 6, 8, 7, LICHT[2]); t.p(7, 6, LICHT[3])
    for x, y in ((3, 8), (12, 6), (5, 4)):
        t.p(x, y, ROST[3])
    t.outline()
    return t


def filzsohlen():
    t = Tex(16, 16, T)
    rnd = r_('filz')
    F = [H('#5a5148'), H('#746a5e'), H('#8d8274'), H('#a69a8a')]
    for ox, oy in ((1, 1), (8, 3)):
        for y in range(12):
            b = (2, 3, 3, 3, 3, 2, 2, 2, 3, 3, 3, 2)[y]
            m = 2.5 if y < 6 else 3
            for x in range(6):
                if abs(x + 0.5 - m) <= b * 0.95:
                    t.p(ox + x, oy + y, F[min(3, max(0, 2 + rnd.randint(-1, 1) - (x > 3)))])
        for y in range(1, 11, 2):
            t.p(ox + 2, oy + y, H('#c8bca8'))
    t.outline()
    return t


def klopfstein():
    t = Tex(16, 16, T)
    t.shaded_disc(7.5, 8.5, 4.9, [H('#2c2c33'), H('#3b3b43'), H('#4d4d56'), H('#62626b'), H('#7d7d86')])
    for x, y in ((5, 9), (6, 10), (7, 9), (8, 10), (9, 9)):      # eingeritztes Zeichen
        t.p(x, y, H('#c9bfae'))
    t.p(7, 6, H('#c9bfae')); t.p(8, 6, H('#c9bfae'))
    for x, y in ((13, 4), (14, 6), (12, 2), (2, 3), (1, 5)):     # Schall
        t.p(x, y, H('#e8dcc0'))
    t.outline()
    return t


# ------------------------------------------------------------------ Meilenstein 13c: der Steiger
SCHWARZ = [H('#07070a'), H('#0c0c11'), H('#121219'), H('#1b1b25'), H('#2b2b3a')]
GLUT = [H('#2a0508'), H('#5a0c10'), H('#96201a'), H('#d8502a'), H('#ffa04a'), H('#ffe0a0')]


def hohlstein():
    """Zu glatt für Stein: fast schwarz, mit einem Schimmer, der schräg über die Fläche läuft."""
    rnd = r_('hohlstein')
    t = Tex(16, 16)
    for y in range(16):
        for x in range(16):
            k = ((x + y * 0.6) % 16) / 16
            c = mix(SCHWARZ[1], SCHWARZ[3], max(0, 1 - abs(k - 0.35) * 5) * 0.55)
            t.p(x, y, c if rnd.random() > 0.05 else SCHWARZ[0])
    for x, y in ((3, 11), (4, 11), (11, 4), (12, 3)):
        t.p(x, y, SCHWARZ[4])
    return t


def kernstein_ader(phase, bilder):
    """Glühende Klumpen im schwarzen Stein, das Glühen atmet."""
    t = hohlstein()
    p = 0.5 + 0.5 * math.sin(2 * math.pi * phase / bilder)
    for cx, cy, r in ((4.5, 4.0, 2.6), (11.0, 6.5, 3.0), (6.0, 11.5, 2.8), (13.0, 13.0, 1.9)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, (y - cy) * 1.15) / r
                if d < 1:
                    s = (1 - d) * 4.2 + p * 0.9 - 0.2
                    i = max(0, min(4, int(s)))
                    t.p(x, y, mix(GLUT[i], GLUT[i + 1], s - i if 0 <= s - i <= 1 else 0))
                elif d < 1.3:
                    t.p(x, y, SCHWARZ[0])
    return t


def kernherz(phase, bilder):
    """Haut, unter der etwas schlägt: dunkles Fleisch mit Adern, die im Takt aufleuchten."""
    rnd = r_('kernherz')
    m = flecken(rnd, 6, 3, 6)
    t = Tex(16, 16)
    u = phase / bilder
    schlag = max(0, 1 - abs(u - 0.15) * 9) + 0.7 * max(0, 1 - abs(u - 0.38) * 9)
    for y in range(16):
        for x in range(16):
            a = abs(math.sin(x * 0.75 + 1.6 * math.sin(y * 0.5)) * math.cos(y * 0.62 + 1.1 * math.sin(x * 0.45)))
            c = mix(GLUT[0], GLUT[1], m(x, y) * 0.9)
            if a < 0.17:
                c = mix(GLUT[2], GLUT[4], min(1, schlag))
            elif a < 0.3:
                c = mix(c, GLUT[2], 0.35 + 0.5 * min(1, schlag))
            t.p(x, y, c)
    return t


def tresor_front(stufe):
    """Tresortür mit zwölf Mulden im Kreis; jede eingelegte Marke glänzt. 13 = offen."""
    t = Tex(16, 16)
    t.rect(0, 0, 15, 15, STAHL[1])
    t.bevel(0, 0, 15, 15, STAHL[3], STAHL[0])
    if stufe == 13:
        t.rect(2, 2, 13, 13, H('#0a090b'))
        for x in range(2, 14):
            t.p(x, 7, STAHL[1]); t.p(x, 8, STAHL[0])
        for x, y in ((4, 6), (5, 6), (9, 12), (10, 12), (11, 12), (10, 11)):
            t.p(x, y, GELB[3])
        return t
    t.disc(7.5, 7.5, 6.4, STAHL[2])
    for k in range(12):
        w = math.pi * 2 * k / 12 - math.pi / 2
        x, y = round(7.5 + 5.1 * math.cos(w)), round(7.5 + 5.1 * math.sin(w))
        t.p(x, y, GELB[4] if k < stufe else STAHL[0])
    t.disc(7.5, 7.5, 2.3, STAHL[3])
    for d in range(-3, 4):
        t.p(7 + d, 7, STAHL[4] if d % 2 else STAHL[3]); t.p(7, 7 + d, STAHL[4] if d % 2 else STAHL[3])
    t.p(7, 7, STAHL[0]); t.p(8, 8, STAHL[0])
    return t


def tresor_seite():
    t = blech('tresor', STAHL, 0.12)
    for x in range(3, 13):
        t.p(x, 3, STAHL[1]); t.p(x, 12, STAHL[1])
    return t


def kernstein():
    t = Tex(16, 16, T)
    t.sprite(['....55......', '...5445.....', '..544435....', '..5433345...', '.54332234...', '.53322223...', '.43221122...', '..3211112...', '...21111....', '....111.....'],
             {str(i): GLUT[i] for i in range(6)}, 2, 3)
    t.outline()
    return t


def marke():
    """Runde Messingmarke mit Loch."""
    t = Tex(16, 16, T)
    t.shaded_disc(7.5, 8.5, 5.6, [H('#5c4018'), H('#8a6424'), H('#b48834'), H('#d6a640'), H('#f0cf78')])
    t.ring(7.5, 8.5, 4.2, H('#8a6424'), 0.6)
    t.p(7, 4, T); t.p(8, 4, T)
    for x, y in ((6, 8), (6, 9), (6, 10), (9, 8), (9, 9), (9, 10), (7, 11), (8, 11), (7, 7), (8, 7)):
        t.p(x, y, H('#4a3010'))
    t.outline()
    return t


def steigerhacke():
    """Schmale schwarze Hacke, in der Schneide glüht Kernstein."""
    t = Tex(16, 16, T)
    for k in range(10):
        t.p(2 + k, 13 - k, H('#2c2320')); t.p(3 + k, 13 - k, H('#4a3a30'))
    for x, y in ((6, 2), (7, 2), (8, 2), (9, 3), (10, 3), (11, 4), (12, 5), (12, 6), (13, 7), (13, 8), (13, 9)):
        t.p(x, y, GLUT[3])
    for x, y in ((7, 3), (8, 3), (9, 4), (10, 4), (11, 5), (11, 6), (12, 7), (12, 8)):
        t.p(x, y, SCHWARZ[4])
    for x, y in ((9, 5), (10, 5), (10, 6)):
        t.p(x, y, SCHWARZ[3])
    t.p(5, 2, GLUT[4]); t.p(13, 10, GLUT[4]); t.p(10, 3, GLUT[4]); t.p(12, 5, GLUT[4])
    t.outline()
    return t


def helm_schicht():
    """Rüstungsbild 64 × 32: nur der Kopf, vorne die Lampe."""
    t = Tex(64, 32, T)
    rnd = r_('helmschicht')
    def flaeche(x0, y0, w, h):
        for y in range(h):
            for x in range(w):
                t.p(x0 + x, y0 + y, GELB[max(0, min(4, 3 - (y > h // 2) + rnd.choice((0, 0, 0, -1)))) ])
    flaeche(8, 0, 8, 8)                                          # oben
    for x in (0, 8, 16, 24):
        flaeche(x, 8, 8, 4)
        t.rect(x, 12, x + 7, 12, GELB[0])
        t.p(x + rnd.randint(1, 6), 9 + rnd.randint(0, 2), ROST[3])
    t.rect(11, 0, 12, 7, GELB[4])                                # Grat
    t.rect(10, 8, 13, 11, STAHL[1]); t.rect(10, 8, 13, 8, STAHL[3]); t.rect(11, 9, 12, 10, LICHT[3])
    t.rect(16, 10, 31, 10, H('#2a2622')); t.rect(0, 10, 7, 10, H('#2a2622'))     # Riemen
    # Zweite Schicht: Krempe rundherum und die Lampe steht vor
    for x in (32, 40, 48, 56):
        t.rect(x, 12, x + 7, 12, GELB[2]); t.rect(x, 13, x + 7, 13, GELB[0])
    t.rect(42, 8, 45, 11, STAHL[2]); t.rect(43, 9, 44, 10, LICHT[3])
    return t


def alles(wurzel):
    blk, itm = os.path.join(wurzel, 'block'), os.path.join(wurzel, 'item')
    b = {'rostblech': blech('rostblech', [H('#3f2a22'), H('#5a3a2c'), H('#744b37'), H('#8d6249'), H('#ab8064')], 0.42), 'maschinenblech': blech('maschinenblech', GELB, 0.5),
         'stahlblech': blech('stahlblech', STAHL, 0.35), 'stahltraeger': stahltraeger(), 'stahltraeger_top': stahltraeger_top(),
         'gitterrost': gitterrost(), 'rostgitter': rostgitter(), 'warnstreifen': warnstreifen(), 'rostschotter': rostschotter(),
         'foerderband_top': band_top(1), 'foerderband_top_an': band_top(8), 'foerderband_side': band_seite(),
         'grubengleis': gleis(False), 'grubengleis_an': gleis(True), 'grubenlampe': lampe(False), 'grubenlampe_an': lampe(True),
         'flutlicht_front': flutlicht(False), 'flutlicht_front_an': flutlicht(True), 'warnleuchte': warnleuchte(False), 'warnleuchte_an': warnleuchte(True),
         'tiefenerz': tiefenerz(), 'kratzspuren': kratzspuren(), 'blindschirm': blindschirm(), 'stempeluhr': stempeluhr(), 'grubengenerator_side': generator(False, 0),
         'brecher_top': brecher('top'), 'brecher_side': brecher('side'), 'brecher_front': brecher('front'), 'brecher_front_an': brecher('front', True),
         'bunkertuer_oben': tuer(True), 'bunkertuer_unten': tuer(False)}
    for i in range(3):
        b[f'aushang_{i}'] = aushang(i)
    for i in range(6):
        b[f'grubengenerator_front_{i}'] = generator(True, i)
    for n, t in b.items():
        speichern(blk, n, t)
    with open(os.path.join(blk, 'foerderband_top_an.png.mcmeta'), 'w') as fh:
        json.dump({'animation': {'frametime': 2}}, fh, indent=2)
    from lumora import mcmeta
    speichern(blk, 'hohlstein', hohlstein()); speichern(blk, 'tresor_side', tresor_seite())
    speichern(blk, 'kernstein_ader', [kernstein_ader(i, 12) for i in range(12)]); mcmeta(blk, 'kernstein_ader', 5)
    speichern(blk, 'kernherz', [kernherz(i, 16) for i in range(16)]); mcmeta(blk, 'kernherz', 2)
    for i in range(14):
        speichern(blk, f'tresor_front_{i}', tresor_front(i))
    speichern(itm, 'kernstein', kernstein()); speichern(itm, 'marke', marke()); speichern(itm, 'steigerhacke', steigerhacke())
    speichern(itm, 'keilriemen', keilriemen()); speichern(itm, 'rohes_tiefenerz', brocken()); speichern(itm, 'bunkertuer', tuer(True))
    speichern(itm, 'grubenhelm', grubenhelm()); speichern(itm, 'filzsohlen', filzsohlen()); speichern(itm, 'klopfstein', klopfstein())
    speichern(os.path.join(wurzel, 'models', 'armor'), 'grubenhelm_layer_1', helm_schicht())
    return len(b) + 28


if __name__ == '__main__':
    w = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'riftverse', 'textures')
    print(alles(w), 'Minen-Texturen geschrieben')
