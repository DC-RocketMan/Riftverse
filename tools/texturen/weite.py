"""Steppe und Doppelsonnen-Wüste (Meilenstein 14b): Windgras, Jurten, Sonnenglas, Wurmstein, Solarpanels.

    python3 tools/texturen/weite.py

Das Windgras hat acht Texturen mit derselben Animation, jede ein Achtel später. Der Block wählt nach seiner Stelle in der Welle
(steppe/Windgras), so läuft der Wind durchs Gras.
"""
import json
import math
import os
import random
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
from himmel import rng, rauschen, rampe, bild  # noqa: E402
from lib import H  # noqa: E402

WURZEL = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'riftverse', 'textures')
BILDER, TAKT = 16, 4


def speichern(img, *pfad, anim=None):
    p = os.path.join(WURZEL, *pfad) + '.png'
    os.makedirs(os.path.dirname(p), exist_ok=True)
    if isinstance(img, np.ndarray):
        img = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA')
    img.save(p)
    if anim:
        with open(p + '.mcmeta', 'w', encoding='utf-8') as fh:
            json.dump({'animation': anim}, fh, indent=2)
            fh.write('\n')


def boe(theta):
    """Stärke des Winds an dieser Stelle der Welle: eine kurze Böe, danach schwingt das Gras zurück."""
    t = theta % 1
    if t < 0.2:
        return math.sin(t / 0.2 * math.pi / 2)
    return math.exp(-(t - 0.2) * 5.2) * (0.72 + 0.28 * math.cos((t - 0.2) * 24))


def gras_bild(theta):
    r = random.Random(14)
    a = np.zeros((16, 16, 4))
    a[:, :, :3] = (168, 168, 160)     # auch die Lücken sind grau, sonst mischt das Spiel zwischen zwei Bildern Schwarz dazu
    b = boe(theta)
    halme = []
    for i in range(19):
        halme.append((i * 16 / 19 + r.random() * 0.8, 8 + r.randrange(7), r.random(), r.random() < 0.3))
    halme.sort(key=lambda h: -h[1])
    for x0, hoch, w, aehre in halme:
        bieg = (0.5 + 4.6 * b) * (0.75 + 0.5 * w)
        laenge = hoch * (1 - 0.16 * b)
        for k in range(int(round(laenge)) + 1):
            t = k / hoch
            x = int(math.floor(x0 + bieg * t ** 1.7)) % 16
            y = 15 - k
            if y < 0:
                continue
            # Graustufen, das Spiel färbt sie wie den Grasboden. Gebogene Halme zeigen ihre helle Unterseite
            hell = 138 + 74 * t + 18 * (w - 0.5) + 62 * b * t ** 0.8
            c = np.array([hell, hell, hell * (0.96 - 0.06 * t)])
            if aehre and k > laenge - 3:
                c = c * np.array([1.12, 1.02, 0.82]) + 10
            a[y, x] = (*np.clip(c, 0, 255), 255)
    return a


def windgras():
    for phase in range(8):
        # größere Phase = weiter mit dem Wind = die Böe kommt später an
        frames = [gras_bild(f / BILDER - phase / 8) for f in range(BILDER)]
        speichern(np.vstack(frames), 'block', f'windgras_{phase}', anim={'frametime': TAKT, 'interpolate': True})
    speichern(gras_bild(0.3) * np.array([0.80, 0.74, 0.36, 1]), 'item', 'windgras')


def ballen():
    r = rng('windgrasballen')
    n = r.random((16, 16))
    halm = rampe(np.clip(0.5 * n + 0.5 * np.repeat(r.random((16, 1)), 16, 1), 0, 0.999), ['#8f7a34', '#a8913f', '#bfa84e', '#d3bf63', '#e2d27e'])
    seite = bild(halm)
    for x in (4, 11):
        for y in range(16):
            seite.putpixel((x, y), (*H('#6a4a2a' if y % 4 else '#8a6438')[:3], 255))
    speichern(seite, 'block', 'windgrasballen_side')
    yy, xx = np.mgrid[0:16, 0:16] - 7.5
    ring = (np.hypot(xx, yy) * 0.55 + 0.35 * n) % 1
    speichern(bild(rampe(ring * 0.999, ['#96803a', '#b09a45', '#c8b258', '#dcc970'])), 'block', 'windgrasballen_top')


def filz():
    r = rng('jurtenfilz')
    n = rauschen(r, 16, 16, 4, 4, 2)
    a = rampe(np.clip(0.55 * n + 0.45 * r.random((16, 16)), 0, 0.999), ['#cfc3a8', '#dcd1b8', '#e6dcc6', '#eee6d4'])
    # Nähte der Filzbahnen
    a[15, :] *= 0.86
    a[:, 0] *= 0.93
    for x in range(1, 16, 3):
        a[14, x] *= 0.8
    speichern(bild(a), 'block', 'jurtenfilz')
    b = a.copy()
    blau, rot, gold = (np.array(H(c)[:3], float) for c in ('#2f5f8f', '#a8402f', '#d9a83f'))
    b[2:14, :] = blau * (0.9 + 0.2 * r.random((12, 16, 1)))
    b[2, :] = b[13, :] = gold
    # Wellenhaken: ein Muster, das rechts und links anschließt
    muster = ['..r....r..r....r', '.rgr..rr.rgr..rr', 'rg.gr.r.rg.gr.r.', 'r...rr..r...rr..', 'r.g.r...r.g.r...', 'rr.rr..rrr.rr..r', '.rrr..rg.rrr..rg', '......r.......r.']
    for y, z in enumerate(muster):
        for x, c in enumerate(z):
            if c != '.':
                b[4 + y, x] = rot if c == 'r' else gold
    speichern(bild(b), 'block', 'jurtenborte')


def sonnenglas():
    r = rng('sonnenglas')
    n = rauschen(r, 16, 16, 2, 2, 3)
    n = (n - n.min()) / (n.max() - n.min())
    rgb = rampe(np.clip(n, 0, 0.999), ['#e08a1c', '#f0a62e', '#f9c44e', '#ffdc7c', '#fff0b4'])
    alpha = 108 + 70 * n
    for k in range(4):
        x, y = r.integers(2, 13), r.integers(1, 6)
        for i in range(r.integers(4, 8)):
            if 0 <= x < 16 and y + i < 16:
                rgb[y + i, x] = H('#fff6d0')[:3]
                alpha[y + i, x] = 225
            x += r.integers(-1, 2)
    rand = np.zeros((16, 16), bool)
    rand[0, :] = rand[-1, :] = rand[:, 0] = rand[:, -1] = True
    rgb[rand] = rgb[rand] * 0.5 + np.array(H('#ffe9a0')[:3]) * 0.5
    alpha[rand] = 210
    speichern(bild(rgb, alpha), 'block', 'sonnenglas')


def wurmstein():
    r = rng('wurmstein')
    n = rauschen(r, 16, 16, 3, 3, 3)
    yy, xx = np.mgrid[0:16, 0:16]
    # Rillen, wie von Ringen geschliffen
    rille = 0.5 + 0.5 * np.sin((yy + 1.2 * np.sin(xx / 16 * math.tau)) / 16 * math.tau * 3)
    w = np.clip(0.62 * rille + 0.38 * n, 0, 0.999)
    speichern(bild(rampe(w, ['#9c5f38', '#b47345', '#c98a58', '#dba36f', '#e8bb8a'])), 'block', 'wurmstein')


# ------------------------------------------------------------------ Schneeberge am Horizont (M14-15)
BREIT, HOCH = 1024, 64


def berge(nr):
    """Rundbild aus zwei Bergketten: die ferne blass und hoch, die nahe dunkler. Unten löst sich alles in Dunst auf."""
    r = rng(f'berge_{nr}')
    a = np.zeros((HOCH, BREIT, 4))
    ketten = [
        # Zahl, Höhe von–bis, Schneegrenze, Farben (Fels hell, Fels dunkel, Schnee hell, Schnee dunkel), Dunst
        (34, 24, 47, 20, ('#a9b6cc', '#8c9cba', '#f6f9fd', '#c6d5ea'), 0.30),
        (46, 14, 32, 21, ('#8795ae', '#64738f', '#f2f6fb', '#aebfda'), 0.10),
    ]
    dunst = np.array(H('#c3d4e6')[:3], float)
    for zahl, von, bis, grenze, farben, blass in ketten:
        hell, dunkel, schnee, schatten = (np.array(H(c)[:3], float) for c in farben)
        gipfel = []
        for i in range(zahl):
            # Gruppen: hier ein hohes Massiv, dort eine Lücke
            x = (i + r.random() * 0.9) * BREIT / zahl
            welle = 0.5 + 0.5 * math.sin(x / BREIT * math.tau * (2 + nr) + nr * 2)
            h = von + (bis - von) * (0.55 * welle + 0.45 * r.random())
            gipfel.append((x, h, 0.75 + 0.6 * r.random(), 0.75 + 0.6 * r.random()))
        zacken = np.cumsum(r.random(BREIT) - 0.5)
        zacken -= np.linspace(zacken[0], zacken[-1], BREIT)
        zacken = np.clip(zacken * 0.9, -2.4, 2.4) + (r.random(BREIT) - 0.5) * 1.3
        fein = r.random((HOCH, BREIT))
        for x in range(BREIT):
            best = None
            for gx, h, links, rechts in gipfel:
                d = (x - gx + BREIT / 2) % BREIT - BREIT / 2
                hoehe = h - abs(d) * (links if d < 0 else rechts) + zacken[x] * min(1, abs(d) / 5)
                if best is None or hoehe > best[0]:
                    best = (hoehe, d, h)
            hoehe, d, h = best
            for y in range(int(max(0, hoehe))):
                # Der Grat knickt nach unten hin und her, davon hängt ab, welche Seite im Licht liegt
                grat = 1.9 * math.sin((h - y) * 0.8 + h) + 0.9 * math.sin((h - y) * 2.1)
                licht = d + grat * min(1, (h - y) / 6) > 0
                linie = grenze + 3.4 * math.sin(x * 0.61 + h) + 4 * (fein[y, x] - 0.5) + (3 if licht else -2)
                c = (schnee if licht else schatten) if y > linie else (hell if licht else dunkel)
                c = c * (0.965 + 0.07 * fein[y, x])
                k = blass + (1 - blass) * max(0, 1 - y / 15) ** 1.4
                z = HOCH - 1 - y - 8
                if z >= 0:
                    a[z, x] = (*(c * (1 - k) + dunst * k), 255)
    # der Fuß der Berge liegt hinter dem Horizont und im Dunst
    for z in range(HOCH):
        y = HOCH - 1 - z - 8
        if y < 0:
            a[z] = (*dunst, 0)
        elif y < 9:
            a[z, :, 3] *= (y + 1) / 10
    speichern(a, 'environment', 'himmel', f'berge_{nr}')


# ------------------------------------------------------------------ Solarpanels (M14-30)
def solar():
    """Oben die Zellen, an der Seite ein schmaler Zellenrand über dem Gehäuse. Jede Stufe hat ihr eigenes Rahmenmetall."""
    arten = {
        'solarpanel': ('#7d858c', '#c3cad0', ['#16305e', '#234a8c', '#3a6cb8'], 2),
        'solarverbund_1': ('#8a4e2a', '#e09a62', ['#15345f', '#22579a', '#4488cf'], 3),
        'solarverbund_2': ('#8a6a1c', '#f5d465', ['#0f3c50', '#17707f', '#3db3b8'], 4),
        'solarverbund_3': ('#4a3a78', '#c9b2ff', ['#1a1446', '#3a2a86', '#7a5ad8'], 5),
        'sonnenglas_panel': ('#a5661a', '#ffe08a', ['#c0701a', '#eda02c', '#ffd468'], 3),
    }
    for name, (rahmen, glanz, zellen, zahl) in arten.items():
        r = rng(name)
        a = np.zeros((16, 16, 3))
        a[:] = H(rahmen)[:3]
        a[0, :] = a[:, 0] = H(glanz)[:3]
        a[15, :] = a[:, 15] = np.array(H(rahmen)[:3]) * 0.6
        breit = 14
        for zy in range(zahl):
            for zx in range(zahl):
                x0, x1 = 1 + zx * breit // zahl, 1 + (zx + 1) * breit // zahl - (1 if zx < zahl - 1 else 0)
                y0, y1 = 1 + zy * breit // zahl, 1 + (zy + 1) * breit // zahl - (1 if zy < zahl - 1 else 0)
                for y in range(y0, y1):
                    for x in range(x0, x1):
                        a[y, x] = np.array(H(zellen[1])[:3]) * (0.93 + 0.14 * r.random())
                        if y == y0 or x == x0:
                            a[y, x] = H(zellen[2])[:3]
                        elif y == y1 - 1 or x == x1 - 1:
                            a[y, x] = H(zellen[0])[:3]
        # schräger Lichtstreif über alle Zellen
        for y in range(1, 15):
            for x in range(1, 15):
                if (x + y) % 15 in (4, 5) and a[y, x].sum() > 0 and (x + y) < 24:
                    a[y, x] = a[y, x] * 0.6 + np.array(H(glanz)[:3]) * 0.4
        speichern(bild(a), 'block', f'{name}_top')
        b = np.zeros((16, 16, 3))
        b[:] = H('#5a6068')[:3]
        b *= (0.92 + 0.14 * r.random((16, 16, 1)))
        b[0:3, :] = H(rahmen)[:3]
        b[0, :] = H(glanz)[:3]
        for x in range(1, 15, 3):
            b[1, x:x + 2] = H(zellen[2])[:3]
        b[3, :] *= 0.6
        b[15, :] *= 0.6
        b[4:15, 0] *= 1.15
        b[4:15, 15] *= 0.75
        # Anschlussdose mit Anzeige
        b[7:12, 5:11] = H('#3a3f46')[:3]
        b[7, 5:11] = H('#8a929a')[:3]
        b[9, 6:10] = H(zellen[2])[:3]
        b[10, 6 + zahl % 4] = H(glanz)[:3]
        speichern(bild(b), 'block', f'{name}_side')


def murmelbau():
    r = rng('murmelbau')
    n = r.random((16, 16))
    a = rampe(np.clip(n, 0, 0.999), ['#5e3f28', '#73502f', '#86603d', '#98724b'])
    yy, xx = np.mgrid[0:16, 0:16] - 7.5
    d = np.hypot(xx, yy * 1.1) + 0.7 * (n - 0.5)
    a[d < 3.6] = H('#1a100a')[:3]
    a[(d >= 3.6) & (d < 4.6)] *= 0.62
    speichern(bild(a), 'block', 'murmelbau')


# ------------------------------------------------------------------ Sandwurm (M14-27)
def sandwurm():
    """Haut: eine Ringplatte, oben (v=0) die Vorderkante. Schlund: obere Hälfte Fleisch, untere Hälfte Zahn."""
    r = rng('sandwurm')
    n = rauschen(r, 64, 64, 4, 4, 4)
    yy, xx = np.mgrid[0:64, 0:64]
    falten = 0.5 + 0.5 * np.sin(xx / 64 * math.tau * 9 + 2.2 * np.sin(yy / 64 * math.tau))
    w = np.clip(0.18 + 0.5 * n + 0.28 * falten - 0.20 * (yy / 64), 0, 0.999)
    a = rampe(w, ['#4e3424', '#644431', '#7c573e', '#936a4c', '#aa805d', '#c09a74'])
    a[0:4] = a[0:4] * 0.55 + np.array(H('#d6b48c')[:3]) * 0.45      # abgewetzte Kante
    a[4:6] *= 0.72
    for y in (20, 35):                                              # Querrillen
        a[y:y + 2] *= 0.74
        a[y + 2] = a[y + 2] * 0.8 + np.array(H('#cfa97f')[:3]) * 0.2
    a[50:] *= 0.5
    for _ in range(26):                                             # anhaftender Sand
        x, y = r.integers(0, 64), r.integers(6, 48)
        a[y, x:x + 3] = H('#dcc08c')[:3]
    speichern(bild(a), 'entity', 'sandwurm')
    b = np.zeros((32, 32, 3))
    m = rauschen(r, 32, 16, 4, 2, 3)
    b[:16] = rampe(np.clip(m * 1.1, 0, 0.999), ['#3c0f12', '#5e1b1c', '#85302a', '#a8483a', '#c26a50'])
    for x in range(0, 32, 4):
        b[:16, x] *= 0.68
    b[16:] = rampe(np.clip(np.linspace(0.1, 0.95, 16)[:, None] + 0.14 * (r.random((16, 32)) - 0.5), 0, 0.999), ['#8f7a55', '#b8a37a', '#d8c8a2', '#eee3c6', '#fbf6e6'])
    speichern(bild(b), 'entity', 'sandwurm_schlund')


def umgebung():
    # Wand des Sandsturms: wallende Wolken, oben ausgefranst
    r = rng('sandwand')
    n = rauschen(r, 128, 64, 6, 3, 4)
    fein = rauschen(r, 128, 64, 16, 8, 2)
    yy = np.mgrid[0:64, 0:128][0] / 63
    hoch = np.clip((yy * 1.5 - 0.06 - 0.75 * (1 - n) + 0.16) * 3.2, 0, 1)
    stufen = np.floor(np.clip(0.50 + 0.72 * (0.7 * n + 0.3 * fein), 0, 1) * 7) / 7
    rgb = np.repeat((255 * stufen)[:, :, None], 3, 2)
    speichern(bild(rgb, np.floor(hoch * 6) / 6 * 242), 'environment', 'sandwand')
    # Schatten: an den Füßen schmal und scharf, zur Spitze weich; die Ränder müssen leer sein
    s = np.zeros((32, 32, 4))
    for y in range(32):
        for x in range(32):
            u, v = (x + 0.5) / 32 * 2 - 1, (y + 0.5) / 32
            kopf = math.sqrt(max(0, 1 - ((v - 0.5) / 0.47) ** 2))
            rand = (0.74 * kopf - abs(u)) * 5
            s[y, x] = (255, 255, 255, 255 * max(0, min(1, rand)) * (1 - 0.45 * v) * (0 if x in (0, 31) or y in (0, 31) else 1))
    speichern(s, 'environment', 'sonnenschatten')
    with open(os.path.join(WURZEL, 'environment', 'sonnenschatten.png.mcmeta'), 'w', encoding='utf-8') as fh:
        json.dump({'texture': {'blur': True, 'clamp': True}}, fh, indent=2)
        fh.write('\n')
    # Wurmbauch von innen: Ringe, die in die Tiefe laufen
    b = np.zeros((64, 64, 3))
    nn = rauschen(r, 64, 64, 8, 8, 3)
    for y in range(64):
        for x in range(64):
            dx, dy = x - 31.5, y - 31.5
            d = math.hypot(dx, dy) / 32
            ring = 0.5 + 0.5 * math.sin(math.log(d + 0.05) * 13 + 2.5 * nn[y, x] + 0.5 * math.sin(math.atan2(dy, dx) * 6))
            hell = min(1, d * 1.25) * (0.35 + 0.65 * ring) * (0.8 + 0.4 * nn[y, x])
            b[y, x] = np.array((235, 78, 62)) * hell
    speichern(bild(np.floor(b / 18) * 18), 'environment', 'wurmbauch')


if __name__ == '__main__':
    windgras()
    ballen()
    filz()
    sonnenglas()
    wurmstein()
    solar()
    murmelbau()
    sandwurm()
    umgebung()
    berge(0)
    berge(1)
    print('Steppe und Wüste: Texturen fertig')
