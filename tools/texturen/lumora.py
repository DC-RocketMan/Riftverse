"""Lumora (Meilenstein 12a): Texturen der 36 Pflanzen, der Bäume und Pilze, des Fallwassers und des Gasriesen.

Jede Pflanze hat ein Tagesbild und ein Nachtbild (`_an`, leuchtend). Alles ist Pixelkunst-Platzhalter und darf
später ersetzt werden. Aufruf (schreibt direkt in die Mod-Ressourcen):
    python3 tools/texturen/lumora.py
"""
import json
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(__file__))
from lib import Tex, H  # noqa: E402
from PIL import Image  # noqa: E402

T = (0, 0, 0, 0)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (a[3] if len(a) > 3 else 255,)


def hell(c, t=0.45):
    return mix(c, (255, 255, 255, 255), t)


def dunkel(c, t=0.45):
    return mix(c, (0, 0, 0, 255), t)


def rgb(h):
    return H('#%06x' % h)


# Lumora-Grün: kühl, leicht türkis
BL = [H('#123a2c'), H('#1c5a3e'), H('#2a7a4e'), H('#3f9a5e'), H('#66bc76')]
ST = [H('#1a3a26'), H('#2a5232'), H('#3a6a3e')]


def r_(name, salz=0):
    return random.Random(f'lumora:{name}:{salz}')


def setz(t, x, y, c):
    if 0 <= x < t.w and 0 <= y < t.h:
        t.p(x, y, c)


def halm(t, x0, y0, x1, y1, c, dicke=1):
    n = max(abs(x1 - x0), abs(y1 - y0), 1)
    for i in range(n + 1):
        x = round(x0 + (x1 - x0) * i / n)
        y = round(y0 + (y1 - y0) * i / n)
        for d in range(dicke):
            setz(t, x + d, y, c)


def blatt(t, cx, cy, laenge, winkel, breite, farbe, rippe=None):
    """Spitzes Blatt vom Punkt (cx, cy) in Richtung winkel (Grad, 0 = rechts, 90 = oben)."""
    w = math.radians(winkel)
    dx, dy = math.cos(w), -math.sin(w)
    for i in range(laenge * 2 + 1):
        s = i / 2
        b = breite * math.sin(math.pi * s / (laenge + 0.01))
        for q in range(-int(b + 0.5), int(b + 0.5) + 1):
            x = cx + dx * s - dy * q * 0.9
            y = cy + dy * s + dx * q * 0.9
            setz(t, round(x), round(y), farbe if abs(q) > 0 or rippe is None else rippe)


def flecken(t, rng, n, farben, maske=None):
    for _ in range(n):
        x, y = rng.randrange(t.w), rng.randrange(t.h)
        if maske is None or t.a[y, x][3]:
            t.p(x, y, rng.choice(farben))


def rauschen(fill, var, rng, n=1.0):
    t = Tex(fill=fill)
    for y in range(16):
        for x in range(16):
            t.p(x, y, mix(fill, (0, 0, 0, 255) if rng.random() < 0.5 else (255, 255, 255, 255), rng.random() * var * n))
    return t


# ============================================================================== Bodenpflanzen

def glockenbusch(an, phase=0):
    t, rng = Tex(), r_('glockenbusch')
    for _ in range(9):
        x, y = rng.randint(3, 12), rng.randint(7, 14)
        blatt(t, x, y, rng.randint(2, 4), rng.randint(30, 150), 1.6, rng.choice(BL[1:4]))
    halm(t, 7, 15, 7, 8, ST[1]); halm(t, 9, 15, 10, 9, ST[1])
    glocke = rgb(0xFF4AD8)
    k = [0.0, 0.25, 0.5, 0.25][phase % 4]
    farbe = hell(glocke, 0.15 + k) if an else mix(glocke, H('#8a3a7a'), 0.4)
    for gx, gy in ((4, 6), (8, 4), (12, 6), (6, 10), (11, 11)):
        setz(t, gx, gy - 1, ST[2])
        t.rect(gx - 1, gy, gx + 1, gy + 1, farbe)
        setz(t, gx - 1, gy + 2, dunkel(farbe, 0.2)); setz(t, gx + 1, gy + 2, dunkel(farbe, 0.2))
        if an:
            setz(t, gx, gy + 2, hell(glocke, 0.8))
    return t


def dornenlicht(an):
    t, rng = Tex(), r_('dornenlicht')
    ast = H('#3a2a22') if not an else H('#2a1c18')
    for _ in range(7):
        x0 = rng.randint(5, 10)
        w = rng.randint(40, 140)
        l = rng.randint(6, 10)
        x1, y1 = x0 + round(math.cos(math.radians(w)) * l), 15 - round(math.sin(math.radians(w)) * l)
        halm(t, x0, 15, x1, y1, ast)
        for s in range(2, l, 2):
            px = x0 + round(math.cos(math.radians(w)) * s)
            py = 15 - round(math.sin(math.radians(w)) * s)
            setz(t, px + (1 if s % 4 else -1), py, H('#ff4a3a') if an else H('#8a2a22'))
        setz(t, x1, y1, H('#ff8a6a') if an else H('#a03a2a'))
    for _ in range(10):
        setz(t, rng.randint(3, 12), rng.randint(7, 14), BL[1])
    return t


def federbusch(an):
    t, rng = Tex(), r_('federbusch')
    for i in range(11):
        x0 = 8 + rng.randint(-2, 2)
        w = 30 + i * 12 + rng.randint(-5, 5)
        l = rng.randint(6, 9)
        for s in range(l + 1):
            x = x0 + round(math.cos(math.radians(w)) * s)
            y = 15 - round(math.sin(math.radians(w)) * s)
            c = H('#e8eef2') if s > 2 else H('#9aa8a0')
            if an:
                c = hell(H('#c8e0ff'), 0.4) if s > 2 else H('#7a8a90')
            setz(t, x, y, c)
            if s > 3 and rng.random() < 0.5:
                setz(t, x + rng.choice((-1, 1)), y, hell(c, 0.2))
    return t


def sternenklee(an):
    t, rng = Tex(), r_('sternenklee')
    for cx, cy in ((4, 12), (9, 10), (12, 13), (6, 7)):
        halm(t, cx, 15, cx, cy + 1, ST[1])
        for dx, dy in ((-1, 0), (1, 0), (0, -1)):
            t.rect(cx + dx * 2 - 1 if dx else cx - 1, cy + dy * 2, cx + dx * 2 if dx else cx, cy + dy * 2 + 1, BL[3] if dy else BL[2])
        if an:
            setz(t, cx + rng.choice((-2, 2)), cy - 1, hell(rgb(0xA0FFE8), 0.4))
            setz(t, cx, cy, hell(rgb(0xA0FFE8), 0.6))
    return t


def kugelpilz(an):
    t = Tex()
    gruen = rgb(0x6AFF6A)
    for cx, cy, r in ((5, 10, 2.4), (10, 8, 3.0), (12, 12, 1.8), (7, 13, 1.5)):
        halm(t, round(cx), 15, round(cx), round(cy + r), H('#c8d8b8'))
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    k = 1 - d / (r + 0.01)
                    c = mix(gruen, H('#ffffff'), 0.5 * k) if an else mix(H('#4a8a4a'), H('#a8d8a0'), k * 0.6)
                    t.p(x, y, c)
        setz(t, round(cx - r * 0.4), round(cy - r * 0.4), hell(gruen, 0.8) if an else H('#c8e8c0'))
    return t


def wirbelbluete(an, phase=0):
    t = Tex()
    halm(t, 8, 15, 8, 8, ST[1])
    blatt(t, 8, 13, 3, 30, 1.2, BL[3]); blatt(t, 8, 12, 3, 150, 1.2, BL[2])
    c = rgb(0xFFB040)
    for k in range(5):
        w = phase * 18 + k * 72
        for s in range(1, 5):
            ww = math.radians(w + s * 22)
            x, y = 8 + math.cos(ww) * s, 5 - math.sin(ww) * s * 0.9
            setz(t, round(x), round(y), hell(c, 0.35 + 0.1 * s) if an else mix(c, H('#d06a20'), s / 5))
    setz(t, 8, 5, H('#fff0a0') if an else H('#8a4a10'))
    return t


def kristallrose(an):
    t = Tex()
    halm(t, 8, 15, 8, 9, H('#6a8aa0'))
    blatt(t, 8, 13, 3, 20, 1, H('#8ab0c8')); blatt(t, 8, 12, 3, 160, 1, H('#7aa0b8'))
    c = rgb(0xF0C8FF)
    form = ["..#.#..", ".#####.", "##$#$##", ".##$##.", "..###.."]
    for y, zeile in enumerate(form):
        for x, ch in enumerate(zeile):
            if ch == '.':
                continue
            f = c if ch == '#' else H('#ffffff')
            if not an:
                f = mix(f, H('#9a7ab8'), 0.35)
            if (x + y) % 3 == 0:
                f = dunkel(f, 0.15)
            setz(t, 5 + x, 3 + y, f)
    return t


def tauglocke(an):
    t = Tex()
    halm(t, 6, 15, 6, 4, ST[1]); halm(t, 6, 4, 10, 3, ST[1])
    blatt(t, 6, 12, 4, 160, 1.4, BL[3])
    c = rgb(0x80D8FF)
    f = hell(c, 0.3) if an else mix(c, H('#4a7aa0'), 0.35)
    t.rect(9, 4, 12, 7, f); t.rect(8, 7, 13, 8, f)
    setz(t, 9, 4, hell(f, 0.3)); setz(t, 10, 9, H('#d0f4ff') if an else H('#a0c8e0'))
    setz(t, 10, 11, H('#e8fcff') if an else H('#c0e0f0'))
    return t


def schwebsamen(an):
    t, rng = Tex(), r_('schwebsamen')
    halm(t, 8, 15, 8, 7, ST[2])
    blatt(t, 8, 14, 3, 25, 1, BL[3]); blatt(t, 8, 14, 3, 155, 1, BL[2])
    for _ in range(26):
        w = rng.random() * math.tau
        rr = rng.random() * 4
        x, y = 8 + math.cos(w) * rr, 5 + math.sin(w) * rr
        setz(t, round(x), round(y), H('#ffffff') if an or rng.random() < 0.6 else H('#d8dcd8'))
    setz(t, 8, 5, H('#a0a890'))
    return t


def fangkelch(an):
    t = Tex()
    blatt(t, 8, 15, 4, 20, 1.5, BL[2]); blatt(t, 8, 15, 4, 160, 1.5, BL[3])
    rand, innen = H('#c03a3a'), rgb(0xC0FF40)
    for y in range(4, 14):
        b = 2 + (y - 4) // 4
        for x in range(8 - b, 8 + b + 1):
            c = mix(H('#8ab03a'), H('#c8d860'), (x - 8 + b) / (2 * b + 0.01))
            if an and abs(x - 8) < b:
                c = mix(c, innen, 0.6)
            setz(t, x, y, c)
    t.rect(5, 3, 11, 4, rand if not an else hell(rand, 0.25))
    if an:
        setz(t, 8, 6, hell(innen, 0.7))
    return t


# ============================================================================== zwei Blöcke hoch

def faecherfarn(an, eingerollt=False):
    unten, oben, rng = Tex(), Tex(), r_('faecherfarn')
    rand = rgb(0x40FFF0)
    for i, w in enumerate((60, 80, 100, 120, 45, 135)):
        x0 = 8 + rng.randint(-1, 1)
        l = 31 if not eingerollt else 9
        fx, fy = x0, 31.0
        for s in range(l):
            if eingerollt:
                ww = math.radians(w - (s * 2 if w < 90 else -s * 2))
                x = x0 + math.cos(ww) * s * 0.55
                y = 31 - math.sin(ww) * s * 1.05
            else:
                # steigt erst steil auf und neigt sich dann nach außen: zwei Blöcke hoch
                steil = 90 + (w - 90) * 0.45
                ww = math.radians(steil + (-1 if w < 90 else 1) * s * s * 0.075)
                fx += math.cos(ww) * 0.75
                fy -= math.sin(ww) * 0.98
                x, y = fx, max(0, fy)
            ziel = unten if y >= 16 else oben
            yy = round(y) - (16 if y >= 16 else 0)
            setz(ziel, round(x), yy, BL[1])
            if not eingerollt and s > 4 and s % 2 == 0:
                for q in (-2, -1, 1, 2):
                    c = BL[3] if abs(q) == 1 else (hell(rand, 0.2) if an else BL[4])
                    setz(ziel, round(x + q * 0.9), yy + (1 if abs(q) == 2 else 0), c)
        if eingerollt:
            # Farnschnecke
            ex = x0 + math.cos(math.radians(w)) * 5
            for k in range(8):
                ww = k * 0.8
                y = 31 - 9 + math.sin(ww) * 1.6
                ziel = unten if y >= 16 else oben
                setz(ziel, round(ex + math.cos(ww) * 1.6), round(y) - (16 if y >= 16 else 0), BL[3])
    return unten, oben


def laternengras(an):
    unten, oben, rng = Tex(), Tex(), r_('laternengras')
    spitze = rgb(0xFFE060)
    for i in range(7):
        x0 = 2 + i * 2 + rng.randint(0, 1)
        h = rng.randint(18, 28)
        dx = rng.uniform(-0.12, 0.12)
        for y in range(h):
            x = round(x0 + dx * y)
            yy = 31 - y
            ziel = unten if yy >= 16 else oben
            c = mix(BL[1], BL[3], y / h)
            setz(ziel, x, yy - (16 if yy >= 16 else 0), c)
        yy = 31 - h
        ziel = unten if yy >= 16 else oben
        y0 = yy - (16 if yy >= 16 else 0)
        f = hell(spitze, 0.2) if an else mix(spitze, H('#8a8a40'), 0.5)
        t = ziel
        x = round(x0 + dx * h)
        t.rect(x - 1 if x > 0 else x, y0 - 1, x, y0, f)
        setz(t, x, y0 - 2, hell(spitze, 0.7) if an else f)
    return unten, oben


def leuchtschilf(an):
    unten, oben, rng = Tex(), Tex(), r_('leuchtschilf')
    kopf = rgb(0xFFF040)
    for i in range(5):
        x0 = 3 + i * 2 + rng.randint(0, 1)
        h = rng.randint(20, 29)
        for y in range(h):
            yy = 31 - y
            ziel = unten if yy >= 16 else oben
            setz(ziel, x0, yy - (16 if yy >= 16 else 0), mix(H('#3a6a3a'), H('#7aa060'), y / h))
        for k in range(4):
            yy = 31 - h + k
            ziel = unten if yy >= 16 else oben
            f = (hell(kopf, 0.25) if k == 0 else kopf) if an else (H('#8a6a3a') if k else H('#c0a060'))
            setz(ziel, x0, yy - (16 if yy >= 16 else 0), f)
            setz(ziel, x0 + 1, yy - (16 if yy >= 16 else 0), dunkel(f, 0.15))
        blatt(unten, x0, 15, 5, 70 + rng.randint(-30, 30), 1, BL[2])
    return unten, oben


def atemblatt(an, phase=0):
    unten, oben = Tex(), Tex()
    h = [0, 1, 2, 1][phase % 4]
    ader = rgb(0x80FF90)
    halm(unten, 8, 15, 8, 4, ST[1])
    for (cx, cy, w, l) in ((8, 24 - h, 35, 7), (8, 24 - h, 145, 7), (8, 16 - h, 50, 8), (8, 16 - h, 130, 8), (8, 9 - h, 90, 6)):
        tmp = Tex(16, 32)
        blatt(tmp, cx, cy, l, w, 2.6, BL[2], rippe=hell(ader, 0.2) if an else BL[4])
        for y in range(32):
            for x in range(16):
                c = tuple(int(v) for v in tmp.a[y, x])
                if c[3]:
                    (unten if y >= 16 else oben).p(x, y - (16 if y >= 16 else 0), c)
    return unten, oben


def sonnenkelch(an):
    unten, oben = Tex(), Tex()
    halm(unten, 8, 15, 8, 0, ST[1]); halm(oben, 8, 15, 8, 9, ST[1])
    blatt(unten, 8, 10, 5, 30, 1.8, BL[2]); blatt(unten, 8, 6, 5, 150, 1.8, BL[3])
    c = rgb(0xFFA030)
    if not an:
        # offen: große Blüte
        for k in range(8):
            w = math.radians(k * 45)
            for s in range(1, 6):
                setz(oben, round(8 + math.cos(w) * s), round(6 - math.sin(w) * s * 0.8), mix(c, H('#ffd060'), s / 6))
        oben.rect(7, 5, 9, 7, H('#7a3a10'))
    else:
        # geschlossen, glüht von innen
        for y in range(2, 10):
            b = 3 - abs(y - 6) // 2
            for x in range(8 - b, 8 + b + 1):
                setz(oben, x, y, hell(c, 0.15 + 0.1 * (b - abs(x - 8))))
        setz(oben, 8, 5, H('#fff0c0'))
    return unten, oben


def mondlilie(an):
    unten, oben = Tex(), Tex()
    halm(unten, 7, 15, 7, 0, ST[2]); halm(oben, 7, 15, 8, 8, ST[2])
    blatt(unten, 7, 14, 7, 75, 1.2, BL[2]); blatt(unten, 7, 12, 6, 105, 1.2, BL[3])
    c = rgb(0xD0E0FF)
    if an:
        for k in range(6):
            w = math.radians(k * 60 + 90)
            for s in range(1, 5):
                setz(oben, round(8 + math.cos(w) * s), round(5 - math.sin(w) * s), hell(c, 0.2 + 0.1 * s))
        setz(oben, 8, 5, H('#ffffff'))
    else:
        oben.rect(7, 3, 9, 7, mix(c, H('#8aa0b8'), 0.4)); setz(oben, 8, 2, mix(c, H('#8aa0b8'), 0.3))
    return unten, oben


# ============================================================================== hängend

def seufzerbluete(an):
    t = Tex()
    halm(t, 8, 0, 8, 5, ST[1]); halm(t, 8, 3, 5, 7, ST[1]); halm(t, 8, 3, 11, 8, ST[1])
    c = rgb(0xFF80C0)
    for gx, gy in ((5, 8), (11, 9), (8, 7)):
        f = hell(c, 0.2) if an else mix(c, H('#a04a7a'), 0.4)
        oben_ = gy
        for y in range(oben_, oben_ + 5):
            b = 1 + (y - oben_) // 2
            for x in range(gx - b, gx + b + 1):
                setz(t, x, y, f if abs(x - gx) < b else dunkel(f, 0.2))
        setz(t, gx, oben_ + 5, hell(c, 0.8) if an else f)
    blatt(t, 8, 2, 3, 200, 1, BL[2]); blatt(t, 8, 2, 3, 340, 1, BL[3])
    return t


def luftknolle(an):
    t = Tex()
    for x in (6, 8, 10):
        halm(t, x, 0, 8, 5, H('#6a5a40'))
    c = rgb(0x80E0FF)
    for y in range(4, 14):
        for x in range(16):
            d = math.hypot((x - 8) / 4.2, (y - 9) / 4.8)
            if d <= 1:
                f = mix(H('#3a7a8a'), H('#a0e8f0'), 1 - d) if not an else mix(c, H('#ffffff'), (1 - d) * 0.6)
                t.p(x, y, f)
    setz(t, 8, 14, H('#c0f0ff')); setz(t, 6, 7, H('#e0ffff'))
    return t


def ranke(name, farbe, grund, an, spitze, beeren=False, tropfen=False):
    t, rng = Tex(), r_(name, spitze)
    c = rgb(farbe)
    for x0, wob in ((5, 0), (10, 1)):
        ende = 11 if spitze else 16
        for y in range(ende):
            x = x0 + (1 if (y // 3 + wob) % 2 else 0)
            setz(t, x, y, grund)
            if y % 4 == 2:
                setz(t, x + 1, y, hell(c, 0.45) if an else mix(c, grund, 0.55))
                setz(t, x - 1, y + 1, BL[3])
        if spitze:
            setz(t, x0, ende, hell(c, 0.5) if an else mix(c, grund, 0.4))
    if beeren:
        for bx, by in ((4, 5), (11, 9), (6, 12), (10, 3)):
            if spitze and by > 11:
                continue
            t.rect(bx, by, bx + 1, by + 1, hell(rgb(0xFFE0A0), 0.3) if an else H('#e8d8b0'))
    if tropfen:
        for bx, by in ((4, 7), (11, 13)):
            if not (spitze and by > 11):
                setz(t, bx, by, H('#c0f8ff') if an else H('#a0d0e0'))
    return t


# ============================================================================== flach

def pulsmoos(stufe):
    rng = r_('pulsmoos')
    t = Tex(fill=BL[2])
    for y in range(16):
        for x in range(16):
            v = rng.random()
            c = BL[1] if v < 0.3 else BL[3] if v > 0.8 else BL[2]
            if stufe == 1 and v > 0.93:
                c = hell(rgb(0x40FFB0), 0.2)
            if stufe == 2:
                c = mix(c, rgb(0x40FFB0), 0.55 + 0.3 * v)
            t.p(x, y, c)
    return t


def flechte(an):
    t, rng = Tex(), r_('flechte')
    c = rgb(0x40F0FF)
    for _ in range(9):
        cx, cy, r = rng.uniform(1, 15), rng.uniform(1, 15), rng.uniform(1.2, 3)
        for y in range(16):
            for x in range(16):
                if math.hypot(x - cx, y - cy) <= r and rng.random() < 0.85:
                    t.p(x, y, hell(c, rng.uniform(0, 0.4)) if an else mix(c, H('#3a6a6a'), rng.uniform(0.35, 0.6)))
    return t


def funkenorchidee(an):
    t = Tex()
    blatt(t, 8, 12, 5, 200, 2, BL[2]); blatt(t, 8, 12, 5, 340, 2, BL[3])
    c = rgb(0xFF6AE0)
    for fx, fy in ((5, 5), (10, 4), (8, 8)):
        f = hell(c, 0.15) if an else mix(c, H('#9a3a8a'), 0.35)
        for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1), (-1, 1), (1, 1)):
            setz(t, fx + dx, fy + dy, f)
        setz(t, fx, fy, H('#fff0a0') if an else H('#e0c060'))
    halm(t, 8, 12, 5, 6, ST[2]); halm(t, 8, 12, 10, 5, ST[2])
    return t


def wuergranke(an):
    t = Tex()
    c = rgb(0x9AFF60)
    for x0, ph in ((3, 0.0), (9, 1.7), (13, 3.1)):
        for y in range(16):
            x = x0 + round(math.sin(y * 0.6 + ph) * 1.5)
            setz(t, x, y, H('#2a4a1e'))
            setz(t, x + 1, y, H('#3a6a2a'))
            if y % 5 == 2:
                blatt(t, x, y, 2, 20 if ph < 1 else 160, 0.8, mix(c, BL[2], 0.3) if an else BL[3])
    return t


def seerose(teil, an):
    """Ein Neuntel eines großen Blatts (48 × 48 Pixel); Teil = Zeile * 3 + Spalte."""
    t = Tex()
    rand = rgb(0xA0F0FF)
    zx, zy = teil % 3, teil // 3
    for y in range(16):
        for x in range(16):
            gx, gy = zx * 16 + x, zy * 16 + y
            d = math.hypot(gx - 23.5, gy - 23.5)
            w = math.degrees(math.atan2(gy - 23.5, gx - 23.5))
            if d > 23.5 or (-8 < w < 8 and d > 3):
                continue
            c = mix(H('#1a5a3a'), H('#3a8a5a'), 0.5 + 0.5 * math.sin(d * 0.6))
            if round(w) % 30 == 0 and d > 4:
                c = H('#4aa06a')
            if d > 21.5:
                c = hell(rand, 0.3) if an else H('#5aa080')
            t.p(x, y, c)
    return t


def tang(an):
    t, rng = Tex(), r_('tang')
    c = rgb(0x30FFD8)
    for x0 in (3, 6, 9, 12):
        ph = rng.random() * 6
        for y in range(16):
            x = x0 + round(math.sin(y * 0.5 + ph))
            setz(t, x, y, mix(c, H('#0a4a40'), 0.2 + 0.4 * (y / 16)) if an else mix(c, H('#0a4a40'), 0.55))
            if rng.random() < 0.3:
                setz(t, x + 1, y, mix(c, H('#ffffff'), 0.3) if an else mix(c, H('#0a4a40'), 0.4))
    return t


# ============================================================================== Holz, Laub, Pilze

def rinde(name, grund, rillen, ader=None, licht=None):
    rng = r_(name)
    t = Tex(fill=grund)
    for y in range(16):
        for x in range(16):
            v = rng.random()
            c = mix(grund, (0, 0, 0, 255), 0.25) if (x + (y // 5)) % 4 == 0 else mix(grund, (255, 255, 255, 255), v * 0.12)
            t.p(x, y, c)
    for x in range(0, 16, rillen):
        for y in range(16):
            if rng.random() < 0.8:
                setz(t, x + (1 if (y // 4) % 2 else 0), y, dunkel(grund, 0.35))
    if ader:
        for x0 in (3, 11):
            for y in range(16):
                x = x0 + round(math.sin(y * 0.5 + x0) * 1.3)
                setz(t, x, y, ader)
                if rng.random() < 0.3:
                    setz(t, x + 1, y, hell(ader, 0.4))
    if licht:
        for _ in range(7):
            setz(t, rng.randrange(16), rng.randrange(16), licht)
    return t


def holz_oben(name, rinde_c, kern):
    t = Tex(fill=kern)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7:
                t.p(x, y, rinde_c)
            elif int(d) % 2 == 0:
                t.p(x, y, dunkel(kern, 0.15))
    return t


def laub(name, grund, akzent=None, dichte=0.0):
    rng = r_(name)
    t = Tex()
    for y in range(16):
        for x in range(16):
            v = rng.random()
            if v < 0.12 - dichte:
                continue
            c = mix(grund, (0, 0, 0, 255), 0.3) if v < 0.35 else mix(grund, (255, 255, 255, 255), (v - 0.35) * 0.25)
            t.p(x, y, c)
    if akzent:
        for _ in range(9):
            setz(t, rng.randrange(16), rng.randrange(16), akzent)
    return t


def palmwedel():
    t, rng = Tex(), r_('palmwedel')
    # schräge Fiederblätter mit Lücken
    for k in range(-16, 16, 5):
        for i in range(16):
            x, y = i, i + k
            setz(t, x, y, BL[1])
            for q in (1, 2, 3):
                if rng.random() < 0.8:
                    setz(t, x + q, y - q + 1, mix(BL[2], BL[4], q / 4))
    return t


def farnwedel():
    t, rng = Tex(), r_('farnwedel')
    for _ in range(5):
        x0, y0 = rng.randint(0, 15), rng.randint(0, 15)
        w = rng.uniform(0, math.tau)
        for s_ in range(9):
            x, y = x0 + math.cos(w) * s_, y0 + math.sin(w) * s_
            setz(t, round(x) % 16, round(y) % 16, BL[1])
            for q in (-2, -1, 1, 2):
                if (s_ + q) % 2 == 0 and rng.random() < 0.85:
                    setz(t, round(x - math.sin(w) * q) % 16, round(y + math.cos(w) * q) % 16, BL[3] if abs(q) == 1 else BL[2])
    return t


def pilzhut(grund, punkt):
    rng = r_('hut')
    t = rauschen(grund, 0.15, rng)
    for _ in range(6):
        x, y = rng.randrange(1, 15), rng.randrange(1, 15)
        t.rect(x, y, x + 1, y + 1, punkt)
    return t


def lamellen():
    t = Tex(fill=H('#2a4a6a'))
    for x in range(16):
        for y in range(16):
            if x % 3 == 0:
                t.p(x, y, H('#7af0ff'))
            elif x % 3 == 1:
                t.p(x, y, H('#4ab0d0'))
    return t


def sporenkappe():
    rng = r_('kappe')
    t = rauschen(H('#8a40c8'), 0.25, rng)
    for _ in range(12):
        setz(t, rng.randrange(16), rng.randrange(16), H('#e0a0ff'))
    return t


def fallwasser_frames():
    frames = []
    rng = r_('fallwasser')
    streifen = [(rng.randrange(16), rng.uniform(0.6, 1.0)) for _ in range(9)]
    for f in range(16):
        t = Tex()
        for y in range(16):
            for x in range(16):
                v = 0.5 + 0.5 * math.sin((y + f) * 0.8 + x * 1.7)
                t.p(x, y, mix(H('#2fb8c8', 170), H('#9af0f8', 190), v * 0.4))
        for sx, st in streifen:
            for k in range(5):
                y = (f * 2 + sx * 3 + k) % 16
                setz(t, sx, y, mix(H('#e8ffff', 220), H('#9af0f8', 200), k / 5))
        frames.append(t)
    return frames


def gasriese():
    """256 × 256: blasser Gasriese mit Bändern und schrägem Ring, Hintergrund durchsichtig."""
    n = 256
    img = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    px = img.load()
    rng = r_('gasriese')
    baender = [rng.uniform(-1, 1) for _ in range(8)]
    farben = [(230, 210, 190), (210, 180, 160), (190, 200, 215), (235, 225, 205), (180, 165, 170)]
    R = 78
    for y in range(n):
        for x in range(n):
            dx, dy = (x - n / 2) / R, (y - n / 2) / R
            d = dx * dx + dy * dy
            if d <= 1:
                breite = dy * 4 + 0.15 * math.sin(dx * 9 + baender[int(abs(dy * 7)) % 8] * 3)
                k = int((breite + 4) * 1.6) % len(farben)
                c = farben[k]
                licht = max(0.25, 1 - 0.75 * math.sqrt(d)) * (0.75 + 0.25 * (-dx + 1) / 2)
                a = 235
                px[x, y] = (int(c[0] * licht), int(c[1] * licht), int(c[2] * licht), a)
    # Ring: Ellipse, schräg
    for y in range(n):
        for x in range(n):
            dx, dy = (x - n / 2), (y - n / 2)
            w = math.radians(-18)
            rx = dx * math.cos(w) - dy * math.sin(w)
            ry = dx * math.sin(w) + dy * math.cos(w)
            e = math.hypot(rx / 120, ry / 30)
            if 0.82 < e < 1.0:
                hinten = ry < 0 and math.hypot(dx, dy) < R
                if hinten:
                    continue
                band = 0.6 + 0.4 * math.sin(e * 60)
                c = px[x, y]
                neu = (int(210 * band), int(200 * band), int(185 * band), 150)
                px[x, y] = neu if c[3] == 0 else tuple(int((c[i] + neu[i]) / 2) for i in range(3)) + (240,)
    return img


def perlenbeere():
    t = Tex()
    for cx, cy in ((6, 9), (10, 7), (9, 11)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= 2.2:
                    t.p(x, y, mix(H('#e8d8b0'), H('#fff8e0'), 1 - d / 2.2))
        setz(t, cx - 1, cy - 1, H('#ffffff'))
    halm(t, 8, 2, 6, 7, ST[2]); halm(t, 8, 2, 10, 5, ST[2])
    return t


# ============================================================================== Tierbeute (Meilenstein 12b)

def bild_aus(zeilen, farben):
    t = Tex()
    for y, z in enumerate(zeilen):
        for x, ch in enumerate(z):
            if ch in farben:
                setz(t, x, y, farben[ch])
    return t


def lumbok_haut():
    f = {'o': H('#23152f'), 'd': H('#3b2752'), 'm': H('#2f7480'), 'h': H('#4a93a0'), 's': H('#c9584f'), 't': H('#58e0cc')}
    return bild_aus(["................", "...oo......oo...", "..ohmo.oo.omho..", "..ommmommommmo..", "..odmmmhhmmmdo..", "...ommdmmdmmo...",
                     "...omtmmmmtmo...", "...ommmddmmmo...", "...omtmmmmtmo...", "...ommdmmdmmo...", "..odmmmmmmmmdo..", "..ommsmmmmsmmo..",
                     "..omsssmmsssmo..", "...oosoosooso...", ".....o..o..o....", "................"], f)


def lumbok_fleisch(gebraten):
    r = {'o': H('#4a1826'), 'd': H('#8a2c40'), 'm': H('#c04858'), 'h': H('#e07a80'), 'f': H('#f4d8cc'), 'b': H('#efe6cc'), 'g': H('#c9bb98')}
    if gebraten:
        r.update({'o': H('#35190e'), 'd': H('#6a3518'), 'm': H('#9a5626'), 'h': H('#c98240'), 'f': H('#e8b878')})
    return bild_aus(["................", ".........ooo....", ".......oohhmo...", "......ohhmmmmo..", ".....ohmmffmmo..", "....ohmmfmmfmdo.",
                     "...ohmmmfmmfmdo.", "...ohmmmmffmmdo.", "...ommmmmmmmdo..", "...omdmmmmmddo..", "...oodddmdddo...", "..obgooddddo....",
                     ".obbg..oooo.....", "obbbg...........", ".ogbg...........", "..oo............"], r)


def leuchtklaue():
    f = {'o': H('#1c1436'), 'd': H('#6a2a7a'), 'm': H('#c040b0'), 'h': H('#ff7adc'), 'w': H('#ffe0f8'), 'b': H('#d8c4b8')}
    return bild_aus(["................", "..o.............", "..oho...........", "..ohho..........", "...ohmo.........", "...ohhmo........", "....ohhmo.......", "....ohhmmo......",
                     ".....ohwmmo.....", ".....ohwhmmo....", "......ohwhmdo...", ".......ohhmddo..", "........oommdbo.", ".........oodbbo.", "...........oobo.", ".............o.."], f)


def leuchtstachel():
    f = {'o': H('#1f4a3a'), 'm': H('#3f8a5a'), 'h': H('#8ad080'), 't': H('#38f0d8'), 'w': H('#d0fff0')}
    return bild_aus(["................", ".............tw.", "............twt.", "...........twt..", "..........oht...", ".........ohm....", "........ohmo....", ".......ohmo.....",
                     "......ohmo......", ".....ohmo.......", "....ohmo........", "...ohmo.........", "..omho..........", "..omo...........", "...o............", "................"], f)


# ============================================================================== Lumenharz (Meilenstein 12b, Teil 2)

def lumenharz():
    f = {'o': H('#0e4a4a'), 'd': H('#1f8a86'), 'm': H('#38d0c4'), 'h': H('#8affee'), 'w': H('#ffffff')}
    return bild_aus(["................", "................", ".......oo.......", "......ohdo......", "......omdo......", ".....ohmmdo.....", "....ohwmmmdo....", "....ohmmmmdo....",
                     "...ohwmmmmmdo...", "...ohmmmmmmdo...", "...ommmmmmmdo...", "...odmmmmmddo...", "....oddmmddo....", ".....oooooo.....", "................", "................"], f)


def lumenlinse():
    f = {'o': H('#6a5a2a'), 'g': H('#d8b048'), 'k': H('#fff0b0'), 'd': H('#1f8a86'), 'm': H('#50e0d4'), 'h': H('#b0fff4'), 'w': H('#ffffff')}
    return bild_aus(["................", ".....oggggo.....", "...oggkkkkggo...", "..oggddmmddggo..", "..ggdmmmmmmdgg..", ".ogdmhhmmmmmdgo.", ".gkdmhwhmmmmdkg.", ".gkmmhhmmmmmmkg.",
                     ".gkmmmmmmmhmmkg.", ".gkdmmmmmhhmdkg.", ".ogdmmmmhhmmdgo.", "..ggdmmmmmmdgg..", "..oggddmmddggo..", "...oggkkkkggo...", ".....oggggo.....", "................"], f)


def klauendolch():
    f = {'o': H('#1c1436'), 'd': H('#8a3090'), 'm': H('#e050c0'), 'h': H('#ffa0e8'), 'w': H('#fff0fa'), 't': H('#40e0d0'), 's': H('#6a4a2a'), 'b': H('#9a7a4a')}
    return bild_aus(["............oo..", "..........oohmo.", ".........ohwmo..", "........ohwmmo..", ".......ohwmmo...", "......ohwmmo....", ".....ohhmmdo....", "...oohmmmdo.....",
                     "...otommdo......", "..ottoddo.......", "...otoo.o.......", "...sbooto.......", "..sbso.oo.......", ".sbso...........", ".oso............", "..o............."], f)


def herbarium():
    f = {'o': H('#150c20'), 'l': H('#3b2752'), 'h': H('#5a4078'), 'p': H('#f1e6cc'), 'q': H('#c8b48a'), 'g': H('#d8b048'), 't': H('#40e0c8'), 'b': H('#2f9a78')}
    return bild_aus(["................", "..oooooooooo....", ".ohhhhhhhhhlo...", ".ohllllllllloq..", ".ohllltltlllopo.", ".ohlltttttllopo.", ".ohllltgtlllopo.", ".ohlltttttllopo.",
                     ".ohllltbtlllopo.", ".ohllllblbllopo.", ".ohlllbbbllllpo.", ".ohllllblllllpo.", ".ohlllllllllopo.", ".oqqqqqqqqqqqpo.", "..oooooooooooo..", "................"], f)


def lumenlampe(farbe, hell, rahmen):
    """Glaskern in einem Rahmen aus Harz und Wurzeln, mit einem Blattmuster."""
    t = Tex(fill=farbe)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = mix(hell, farbe, min(1, d / 9))
            # vier Blätter um die Mitte
            if abs(abs(x - 7.5) - abs(y - 7.5)) < 0.8 and 1.5 < d < 7:
                c = mix(c, H('#ffffff'), 0.55)
            t.p(x, y, c)
    for i in range(16):
        for k in (0, 15):
            t.p(i, k, rahmen); t.p(k, i, rahmen)
    for i in range(1, 15):
        c = mix(rahmen, H('#ffffff'), 0.22)
        t.p(i, 1, c); t.p(1, i, c)
        t.p(i, 14, dunkel(rahmen, 0.25)); t.p(14, i, dunkel(rahmen, 0.25))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        t.p(x, y, rahmen)
    return t


def lumenfackel():
    t = Tex()
    for y in range(8, 16):
        t.p(7, y, H('#5a7a70') if y % 3 else H('#3a5450')); t.p(8, y, H('#3a5450'))
    for y in (6, 7):
        t.p(7, y, H('#c8fff4')); t.p(8, y, H('#50e8dc'))
    return t


def leuchtteppich():
    t = Tex(fill=H('#2f7480'))
    for y in range(16):
        for x in range(16):
            v = ((x * 7 + y * 13) % 5) / 5
            t.p(x, y, mix(H('#2f7480'), H('#28606c'), v))
            r = math.hypot((x % 8) - 3.5, (y % 8) - 3.5)
            if abs(r - 2.7) < 0.55:
                t.p(x, y, H('#7ae8d8'))
            elif x % 8 == 7 and y % 4 < 2 or y % 8 == 7 and x % 4 < 2:
                t.p(x, y, H('#3b2752'))
    return t


# ============================================================================== Ausgabe

EINFACH = {'glockenbusch': glockenbusch, 'dornenlicht': dornenlicht, 'federbusch': federbusch, 'sternenklee': sternenklee,
           'kugelpilz': kugelpilz, 'wirbelbluete': wirbelbluete, 'kristallrose': kristallrose, 'tauglocke': tauglocke,
           'schwebsamen': schwebsamen, 'fangkelch': fangkelch, 'seufzerbluete': seufzerbluete, 'luftknolle': luftknolle,
           'teppichflechte': flechte, 'funkenorchidee': funkenorchidee, 'wuergranke': wuergranke, 'schleiertang': tang}
HOCH = {'faecherfarn': faecherfarn, 'laternengras': laternengras, 'leuchtschilf': leuchtschilf, 'atemblatt': atemblatt,
        'sonnenkelch': sonnenkelch, 'mondlilie': mondlilie}
# animiert: Name -> (Zeichner mit phase, Bilder, Bildzeit)
ANIMIERT = {'glockenbusch_an': (lambda p: glockenbusch(True, p), 4, 6), 'wirbelbluete': (lambda p: wirbelbluete(False, p), 20, 2),
            'wirbelbluete_an': (lambda p: wirbelbluete(True, p), 20, 2)}


def speichern(d, name, tex):
    os.makedirs(d, exist_ok=True)
    if isinstance(tex, list):
        img = Image.new('RGBA', (16, 16 * len(tex)))
        for i, f in enumerate(tex):
            img.paste(f.image(), (0, i * 16))
        img.save(os.path.join(d, name + '.png'))
        return img
    tex.image().save(os.path.join(d, name + '.png'))
    return tex.image()


def mcmeta(d, name, zeit):
    with open(os.path.join(d, name + '.png.mcmeta'), 'w') as fh:
        json.dump({'animation': {'frametime': zeit, 'interpolate': True}}, fh, indent=2)


def alles(wurzel):
    blk = os.path.join(wurzel, 'block')
    n = 0
    for name, z in EINFACH.items():
        speichern(blk, name, z(False)); speichern(blk, name + '_an', z(True)); n += 2
    for name, (z, bilder, zeit) in ANIMIERT.items():
        speichern(blk, name, [z(p) for p in range(bilder)]); mcmeta(blk, name, zeit)
    for name, z in HOCH.items():
        u, o = z(False); speichern(blk, name + '_unten', u); speichern(blk, name + '_oben', o)
        u, o = z(True); speichern(blk, name + '_unten_an', u); speichern(blk, name + '_oben_an', o)
        n += 4
    u, o = faecherfarn(False, True)
    speichern(blk, 'faecherfarn_eingerollt_unten', u); speichern(blk, 'faecherfarn_eingerollt_oben', o)
    # Atemblatt atmet (animiert, Tag und Nacht)
    for an in (False, True):
        s = '_an' if an else ''
        bilder = [atemblatt(an, p) for p in range(4)]
        speichern(blk, 'atemblatt_unten' + s, [b[0] for b in bilder]); mcmeta(blk, 'atemblatt_unten' + s, 10)
        speichern(blk, 'atemblatt_oben' + s, [b[1] for b in bilder]); mcmeta(blk, 'atemblatt_oben' + s, 10)
    # Ranken
    RANKEN = {'perlenranke': (0xFFE0A0, H('#4a6a3a'), True, False), 'traenenranke': (0x80FFE8, H('#4a8a5a'), False, True),
              'lichtliane': (0x60FFD8, H('#2f7a5a'), False, False)}
    for name, (farbe, grund, beeren, tropfen) in RANKEN.items():
        for spitze in (False, True):
            for an in (False, True):
                base = name + ('_spitze' if spitze else '') + ('_an' if an else '')
                speichern(blk, base, ranke(name, farbe, grund, an, spitze, False, tropfen)); n += 1
                if beeren:
                    b = name + ('_spitze' if spitze else '') + '_beeren' + ('_an' if an else '')
                    speichern(blk, b, ranke(name, farbe, grund, an, spitze, True, tropfen)); n += 1
    speichern(blk, 'pulsmoos', pulsmoos(0)); speichern(blk, 'pulsmoos_an', pulsmoos(1)); speichern(blk, 'pulsmoos_hell', pulsmoos(2))
    for i in range(9):
        speichern(blk, f'spiegelseerose_{i}', seerose(i, False)); speichern(blk, f'spiegelseerose_{i}_an', seerose(i, True)); n += 2
    # Holz und Laub
    HOLZ = {'lumenholz': (H('#3a5450'), 4, None, None, H('#c8d0b0')), 'lumenholz_ader': (H('#3a5450'), 4, H('#3af0e0'), None, H('#c8d0b0')),
            'schirmholz': (H('#6a3e2a'), 3, None, None, H('#c09a70')), 'wurzelholz': (H('#5a5048'), 5, None, None, H('#a8907a')),
            'wurzelholz_ader': (H('#5a5048'), 5, H('#ffb040'), None, H('#a8907a')), 'weidenholz': (H('#8a8a80'), 3, None, None, H('#d0c8b0')),
            'palmholz': (H('#a08a50'), 2, None, H('#6aff8a'), H('#d8c890')), 'hoehenbirke_holz': (H('#5a7ab0'), 3, None, H('#a8d8ff'), H('#d8e0f0')),
            'riesenfarn_stamm': (H('#3a4a2a'), 2, None, None, H('#7a8a5a')), 'schirmling_stiel': (H('#d8d0c0'), 5, None, None, H('#f0e8d8')),
            'sporenturm_stiel': (H('#7a6a8a'), 4, None, None, H('#b8a8c8'))}
    for name, (grund, rillen, ader, licht, kern) in HOLZ.items():
        speichern(blk, name, rinde(name, grund, rillen, ader, licht))
        speichern(blk, name + '_top', holz_oben(name, grund, kern)); n += 2
    LAUB = {'lumenlaub': (H('#2a7a5a'), H('#6af0e0')), 'schirmlaub': (H('#1e5a32'), None),
            'schirmlaub_unterseite': (H('#6a3ab0'), H('#d0a0ff')), 'traenenlaub': (H('#5aa070'), H('#c0fff0')),
            'hoehenbirke_laub': (H('#7ab0a0'), H('#d8f0e8'))}
    for name, (grund, akzent) in LAUB.items():
        speichern(blk, name, laub(name, grund, akzent)); n += 1
    speichern(blk, 'lumenholz_ader_leer', rinde('lumenholz_ader', H('#3a5450'), 4, H('#1c3634'), None))
    for name, farbe, hell in (('tuerkis', '#30c0b8', '#c0fff6'), ('violett', '#8050d8', '#e0c8ff'), ('magenta', '#d840b0', '#ffc8f0'), ('gold', '#e0a020', '#fff4c0')):
        speichern(blk, 'lumenlampe_' + name, lumenlampe(H(farbe), H(hell), H('#6a5020') if name == 'gold' else H('#2a3a44')))
    speichern(blk, 'lumenfackel', lumenfackel()); speichern(blk, 'leuchtteppich', leuchtteppich())
    for name, z in (('lumenharz', lumenharz), ('lumenlinse', lumenlinse), ('klauendolch', klauendolch), ('herbarium', herbarium)):
        speichern(os.path.join(wurzel, 'item'), name, z())
    speichern(blk, 'palmwedel', palmwedel()); speichern(blk, 'farnwedel', farnwedel())
    speichern(blk, 'schirmling_hut', pilzhut(H('#7a3a9a'), H('#e8c8f8')))
    speichern(blk, 'schirmling_lamellen', lamellen())
    speichern(blk, 'sporenturm_kappe', sporenkappe())
    speichern(blk, 'fallwasser', fallwasser_frames())
    with open(os.path.join(blk, 'fallwasser.png.mcmeta'), 'w') as fh:
        json.dump({'animation': {'frametime': 2}}, fh, indent=2)
    n += 8
    env = os.path.join(wurzel, 'environment')
    os.makedirs(env, exist_ok=True)
    gasriese().save(os.path.join(env, 'lumora_gasriese.png'))
    speichern(os.path.join(wurzel, 'item'), 'perlenbeere', perlenbeere())
    speichern(os.path.join(wurzel, 'item'), 'leuchtklaue', leuchtklaue())
    speichern(os.path.join(wurzel, 'item'), 'leuchtstachel', leuchtstachel())
    speichern(os.path.join(wurzel, 'item'), 'lumbok_haut', lumbok_haut())
    speichern(os.path.join(wurzel, 'item'), 'lumbok_fleisch', lumbok_fleisch(False))
    speichern(os.path.join(wurzel, 'item'), 'lumbok_braten', lumbok_fleisch(True))
    return n


if __name__ == '__main__':
    wurzel = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'riftverse', 'textures')
    print(alles(wurzel), 'Lumora-Texturen geschrieben')
