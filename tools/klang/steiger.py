"""Klänge des Steigers (Meilenstein 13c), von Grund auf berechnet: keine Aufnahmen, keine fremden Melodien.

    python3 tools/klang/steiger.py      (braucht numpy, scipy und ffmpeg)

- steiger_leise: eine verstimmte Spieluhr, deren Feder abläuft, darunter ein tiefer Atemton
- steiger_kampf: wie im Horrorfilm: dieselbe Melodie in Dur, die langsam verbogen wird, Streicher, die auseinanderkriechen, Schläge
  ohne Takt, ein Abriss in die Stille und dann alles zugleich
- steiger_atem, steiger_schrei: kurze Geräusche
"""
import math
import os
import subprocess

import numpy as np
from scipy.signal import butter, sosfilt

SR = 44100
AUS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'riftverse', 'sounds')
rnd = np.random.default_rng(12)
# Eigene Tonfolge in e-Moll mit einem falschen Ton (b), Halbtöne über e4
MELODIE = [0, 3, 7, 6, 3, 0, -2, 3, 7, 10, 6, 7, 3, 1, 0, None]


def hz(h):
    return 329.63 * 2 ** (h / 12)


def zeit(s):
    return np.arange(int(SR * s)) / SR


def tiefpass(x, f):
    """Einfacher Tiefpass im Frequenzbereich, weich."""
    X, fr = np.fft.rfft(x), np.fft.rfftfreq(len(x), 1 / SR)
    return np.fft.irfft(X / (1 + (fr / f) ** 4), len(x))


def hochpass(x, f):
    return x - tiefpass(x, f)


def zinke(h, lang=2.4, verstimmt=0.0):
    """Eine Zinke der Spieluhr: unharmonische Teiltöne, heller Anschlag."""
    t, f = zeit(lang), hz(h + 12) * 2 ** (verstimmt / 1200)
    y = sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-t * d) for k, a, d in ((1, 1, 2.2), (2.01, .35, 3.6), (3.93, .28, 6), (6.3, .12, 12)))
    return y * np.minimum(1, t / 0.002) + 0.05 * rnd.normal(size=len(t)) * np.exp(-t * 220)


def einmischen(x, y, ab, laut=1.0):
    """Mischt y ab Sekunde `ab` ein; was hinten übersteht, läuft vorne weiter, damit die Schleife nahtlos ist."""
    i = (int(ab * SR) + np.arange(len(y))) % len(x)
    np.add.at(x, i, y * laut)


def hall(x, n=14, lang=1.6, anteil=0.45):
    """Hall eines langen Stollens: unregelmäßige Echos, jedes dumpfer als das davor; kreisförmig."""
    y = x.copy()
    d = x
    for k in range(n):
        d = tiefpass(d, 5200 * 0.86 ** k)
        y = y + np.roll(d, int(SR * lang * ((k + 1) / n) ** 1.4 * (0.9 + 0.2 * rnd.random()))) * anteil * 0.80 ** k
    return y


def leise():
    takt = 0.62
    # Die Feder läuft ab: Jeder Ton kommt etwas später, dann zieht sie wieder an
    zeiten, t = [], 0.0
    for runde in range(3):
        for i in range(16):
            zeiten.append((t, MELODIE[i], runde, i))
            t += takt * (1 + 0.035 * i * (1 if runde == 2 else 0.35))
    lang = t
    x = np.zeros(int(lang * SR))
    for ab, h, runde, i in zeiten:
        if h is None or runde == 1 and i in (6, 11):        # fehlende Zinken
            continue
        v = rnd.normal(0, 9) - 14 * runde
        einmischen(x, zinke(h, verstimmt=v), ab, 0.5)
        if i % 4 == 0:
            einmischen(x, zinke(h - 12 - (1 if runde == 2 and i == 8 else 0), 3.2, v - 20), ab + 0.01, 0.3)
    x = tiefpass(x, 4200)
    t = np.arange(len(x)) / SR
    # Tiefer Ton, der wie Atem an- und abschwillt (ganze Schwingungen, damit die Schleife passt)
    def ganz(f):
        return round(f * lang) / lang
    brumm = sum(a * np.sin(2 * np.pi * ganz(f) * t + p) for f, a, p in ((41.2, .5, 0), (43.6, .35, 1), (82.5, .16, 2)))
    atem = 0.55 + 0.45 * np.sin(2 * np.pi * ganz(0.13) * t) 
    rausch = tiefpass(rnd.normal(size=len(x)), 420) * 1.2 * (0.5 + 0.5 * np.sin(2 * np.pi * ganz(0.13) * t + 1)) ** 2
    return hall(x) * 0.8 + brumm * atem * 0.30 + rausch * 0.35


# ------------------------------------------------------------------ Kampfmusik: wie im Horrorfilm, kein Takt zum Mitwippen
# Die Melodie der Spieluhr, aber in Dur und lieb. Sie wird beim Spielen immer weiter verbogen.
LIEB = [0, 4, 7, 9, 4, 0, -1, 4, 7, 12, 9, 7, 4, 2, 0, None]


def band(x, lo, hi, ordnung=2):
    return sosfilt(butter(ordnung, (lo, hi), 'bandpass', fs=SR, output='sos'), x)


def tief(x, f, ordnung=2):
    return sosfilt(butter(ordnung, f, 'lowpass', fs=SR, output='sos'), x)


def hoch(x, f, ordnung=2):
    return sosfilt(butter(ordnung, f, 'highpass', fs=SR, output='sos'), x)


def saege(f):
    """Sägezahn mit geglätteten Sprüngen (PolyBLEP); f ist die Tonhöhe je Abtastwert."""
    dt = f / SR
    t = (np.cumsum(dt) + rnd.random()) % 1
    y = 2 * t - 1
    m = t < dt
    u = t[m] / dt[m]
    y[m] -= u + u - u * u - 1
    m = t > 1 - dt
    u = (t[m] - 1) / dt[m]
    y[m] -= u * u + u + u + 1
    return y


def drift(n, tempo, tiefe):
    """Langsames Schwanken wie bei altem Band oder unsicheren Händen, in Halbtönen."""
    k = max(4, int(n / SR * tempo) + 3)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), rnd.normal(0, tiefe, k))


def filterfahrt(x, lage, grenzen=(180, 420, 900, 1900, 4200)):
    """Tiefpass, der sich bewegt: überblendet zwischen festen Filtern. lage 0 bis 1 = zu bis offen."""
    w = np.clip(lage, 0, 1) * (len(grenzen) - 1)
    return sum(tief(x, g) * np.clip(1 - np.abs(w - i), 0, 1) for i, g in enumerate(grenzen))


class Buehne:
    """Stereospur als Schleife: Was hinten übersteht, klingt vorne weiter."""

    def __init__(self, lang):
        self.lang, self.n = lang, int(lang * SR)
        self.t = np.arange(self.n) / SR
        self.trocken, self.nass = np.zeros((2, self.n)), np.zeros((2, self.n))

    def dazu(self, y, ab, laut=1.0, seite=0.0, hallig=0.4):
        l, r = math.cos((seite + 1) * math.pi / 4), math.sin((seite + 1) * math.pi / 4)
        i = (int(ab * SR) + np.arange(len(y))) % self.n
        for k, g in enumerate((l, r)):
            np.add.at(self.trocken[k], i, y * laut * g)
            np.add.at(self.nass[k], i, y * laut * g * hallig)

    def raum(self, dauer=3.6):
        """Dunkler, langer Hall: tiefe Töne hängen nach, hohe sterben schnell."""
        t = np.arange(int(dauer * SR)) / SR
        out = []
        for k in range(2):
            r = rnd.normal(size=len(t))
            ir = tief(r, 350) * 2.2 * np.exp(-t * 1.5) + band(r, 350, 1800) * np.exp(-t * 2.4) + hoch(r, 1800) * 0.35 * np.exp(-t * 6)
            ir[:int(0.012 * SR)] = 0
            ir /= np.sqrt(np.sum(ir ** 2))
            out.append(np.fft.irfft(np.fft.rfft(self.nass[k]) * np.fft.rfft(ir, self.n), self.n))
        return np.array(out)


def absturz(gross=1.0):
    """Tiefer Schlag, der nach unten wegbricht, dazu Eisen auf Eisen."""
    t = zeit(2.6)
    f = 30 + 78 * gross * np.exp(-t * 6.5)
    bauch = np.tanh(2.6 * np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * 1.7)) * np.minimum(1, t / 0.002)
    r = rnd.normal(size=len(t))
    eisen = sum(np.sin(2 * np.pi * g * t + g) * np.exp(-t * d) for g, d in ((173, 5), (281, 6), (467, 8), (733, 11), (1171, 14))) * 0.22
    knall = (band(r, 120, 2600) * np.exp(-t * 16) * 1.5 + hoch(r, 2500) * np.exp(-t * 45) * 0.4)
    return bauch + np.tanh((eisen + knall) * 1.8 * gross) * 0.6


def wand(lang, toene, auf=0.5):
    """Breite Wand aus verstimmten Synthesizern, deren Filter aufreißt und wieder zufällt."""
    n = int(lang * SR)
    t = np.arange(n) / SR
    y = sum(saege(hz(h + d + drift(n, 1.2, 0.05) - 0.5 * (t / lang) ** 2)) for h in toene for d in (-0.13, 0.0, 0.11))
    huelle = np.minimum(1, t / 0.03) * np.exp(-np.maximum(0, t - lang * 0.45) * 2.6 / lang * 2)
    return np.tanh(filterfahrt(y, auf * np.exp(-t * 2.2 / lang) + 0.12) * huelle * 0.5)


def geige(f, kraft, flimmern):
    """Eine Geige dicht am Steg: Sägezahn, Zittern im Bogen, Kratzen, ein hölzerner Körper."""
    n = len(f)
    t = np.arange(n) / SR
    v = 1 + 0.008 * np.sin(2 * np.pi * (5.2 + rnd.random()) * t + rnd.random() * 6)
    y = saege(f * v) + 0.25 * rnd.normal(size=n)
    k = band(y, 250, 520, 1) + 0.9 * band(y, 900, 1700, 1) + 0.8 * band(y, 2300, 3900, 1)
    bogen = 1 - flimmern * (0.5 + 0.5 * np.sin(2 * np.pi * (11 + 3 * rnd.random()) * t + rnd.random() * 6))
    return k * kraft * bogen


def stimmen(n, toene, vokal):
    """Chor ohne Worte: Sägezähne durch Mundformen. vokal 0 = oh, 1 = ah."""
    y = sum(saege(hz(h + d) * 2 ** (drift(n, 3, 0.09) / 12)) for h in toene for d in (-0.08, 0.07)) + 0.5 * rnd.normal(size=n)
    oh = band(y, 380, 520, 1) * 1.2 + band(y, 750, 950, 1) * 0.7
    ah = band(y, 700, 900, 1) * 1.1 + band(y, 1100, 1350, 1) * 0.9 + band(y, 2500, 2900, 1) * 0.3
    return oh * (1 - vokal) + ah * vokal


def lied(b, ab, schritt, krumm, tiefer=0, laut=1.0, dreck=0.0):
    """Die liebe Melodie. Je weiter sie kommt, desto mehr rutscht sie ab; eine zweite Stimme rutscht in die andere Richtung."""
    for i, h in enumerate(LIEB):
        if h is None:
            continue
        for stimme, seite in ((-1, -0.35), (1, 0.35)):
            n = int(schritt * 2.4 * SR)
            t = np.arange(n) / SR
            u = (i * schritt + t) / (16 * schritt)
            bogen = -krumm * u ** 2 * 1.9 if stimme < 0 else krumm * 0.55 * u ** 2
            leiern = (0.06 + 0.5 * krumm * u) * 0.35 * np.sin(2 * np.pi * 0.9 * (ab + i * schritt + t)) + 0.05 * krumm * u * np.sin(2 * np.pi * 6.3 * t)
            f = hz(h - tiefer + bogen + leiern)
            y = saege(f) * 0.5 + np.sin(2 * np.pi * np.cumsum(f) / SR) * 0.9 + saege(f * 1.006) * 0.4
            y = tief(y, 1500) * np.minimum(1, t / 0.06) * np.exp(-np.maximum(0, t - schritt * 0.8) * 2.6)
            if dreck:
                y = np.tanh(y * (1 + 5 * dreck)) * 0.8
            b.dazu(y, ab + i * schritt, laut * 0.34, seite, 0.9)
        if not dreck:
            b.dazu(zinke(h, 1.8, -100 * krumm * (i / 16) ** 2 * 1.9), ab + i * schritt, laut * 0.10, 0.1, 0.9)


def schwarm(b, ab, lang, von, weit, anzahl, laut, hart=True):
    """Streicher, die auf einem Ton beginnen und in alle Richtungen davonkriechen, immer lauter, bis es abreißt."""
    n = int(lang * SR)
    u = np.linspace(0, 1, n)
    for k in range(anzahl):
        ziel = (k / (anzahl - 1) * 2 - 1) * weit + rnd.normal(0, 0.3)
        f = hz(von + ziel * u ** 1.7 + drift(n, 2, 0.07))
        y = geige(f, 0.12 + 0.88 * u ** 2, 0.25 + 0.6 * u)
        ende = np.minimum(1, (1 - u) * lang / (0.012 if hart else 0.5)) * np.minimum(1, u * lang / 0.6)
        b.dazu(y * ende, ab, laut / math.sqrt(anzahl), (k % 5 - 2) * 0.4, 0.5)


def kreischen(b, ab, laut, von=26, fall=5, lang=1.1):
    """Kurzer Aufschrei der hohen Streicher, der nach unten wegrutscht."""
    n = int(lang * SR)
    u = np.linspace(0, 1, n)
    for k in range(7):
        f = hz(von + (k - 3) * 1.05 + rnd.normal(0, 0.15) - fall * u ** 1.5 * (0.6 + 0.8 * rnd.random()))
        b.dazu(geige(f, np.minimum(1, u * lang / 0.008) * np.exp(-u * 3.2), 0.5), ab + rnd.random() * 0.02, laut / 2.6, (k - 3) * 0.28, 0.6)


def herz(b, ab, laut):
    for d, g in ((0, 1.0), (0.19, 0.7)):
        t = zeit(0.4)
        b.dazu(np.sin(2 * np.pi * (48 * t + 1.1 * (1 - np.exp(-t * 40)))) * np.exp(-t * 15) * np.minimum(1, t / 0.004), ab + d, laut * g, 0, 0.15)


def kampf():
    """Eine Minute in drei Akten: das verbogene Lied, der Schwarm bis zum Abriss, und nach einem Atemzug Stille alles zugleich."""
    # Jede Gruppe spielt auf ihrer eigenen Spur und bekommt am Ende ihre Lautstärke (lauteste 0,4 Sekunden, in dB)
    PEGEL = {'grund': -25, 'lied': -16, 'flaeche': -22, 'schwarm': -10.5, 'chor': -18, 'kaputt': -17, 'nachhall': -17, 'schlag': -7.5, 'klein': -12, 'wand': -12, 'schrei': -10, 'herz': -21}
    spur = {name: Buehne(60.0) for name in PEGEL}
    b = spur['grund']
    STILLE, ENDE = (29.2, 30.9), 60.0
    # Schläge ohne Takt: Man weiß nie, wann der nächste kommt
    gross = [0.10, 12.4, 30.9, 38.2, 45.7, 52.3]
    klein = [4.1, 6.7, 15.2, 18.3, 22.4, 24.0, 25.3, 26.3, 27.05, 27.6, 28.05, 28.4, 28.7, 28.95, 33.6, 34.5, 41.0, 42.3, 47.9, 48.6, 50.2, 54.6, 55.7, 56.6, 57.3, 57.85, 58.3, 58.65, 58.95, 59.2, 59.4]
    # Grund: ein tiefer Ton mit Schwebung und Grollen
    def ganz(f):
        return round(f * b.lang) / b.lang
    grund = sum(a * np.sin(2 * np.pi * ganz(f) * b.t) for f, a in ((41.2, .6), (43.65, .42), (61.7, .2), (30.9, .35)))
    groll = tief(np.tile(rnd.normal(size=b.n // 4), 4)[:b.n], 75) * 7 * (0.6 + 0.4 * np.sin(2 * np.pi * ganz(0.31) * b.t))
    lage = np.interp(b.t, (0, 20, 29.1, 29.25, 30.85, 31, 60), (0.55, 0.7, 1.0, 0.0, 0.0, 1.0, 0.75))
    for k in range(2):
        b.trocken[k] += (grund * 0.34 + groll * 0.22) * lage
    for s in gross:
        spur['schlag'].dazu(absturz(1.15), s, 0.95, 0, 0.5)
        spur['wand'].dazu(wand(4.2, (-36, -35, -29, -24), 0.95), s, 0.62, -0.5, 0.35)
        spur['wand'].dazu(wand(4.2, (-36, -30, -23), 0.85), s + 0.01, 0.62, 0.5, 0.35)
        kreischen(spur['schrei'], s + 0.02, 0.85)
    for i, s in enumerate(klein):
        spur['klein'].dazu(absturz(0.55 + 0.3 * rnd.random()), s, 0.42 + 0.2 * rnd.random(), (-0.5, 0.4, 0)[i % 3], 0.6)
        if s > 31 and i % 2:
            kreischen(spur['schrei'], s, 0.42, 22 + int(rnd.integers(0, 7)), 7, 0.7)
    # Akt 1: das Lied, lieb und warm, und dann stimmt etwas nicht
    lied(spur['lied'], 0.9, 1.18, 1.6, 0, 1.15)
    n = int(20 * SR)
    u = np.linspace(0, 1, n)
    for toene, seite in (((-12, -5, 4), -0.5), ((-8, 0, 7), 0.5)):
        spur['flaeche'].dazu(tief(sum(saege(hz(h + c - 1.3 * u ** 2 + 0.25 * u * np.sin(2 * np.pi * 0.45 * np.arange(n) / SR))) for h in toene for c in (-0.07, 0.06)), 700)
               * np.minimum(1, u * 12) * np.minimum(1, (1 - u) * 6), 0.4, 0.085, seite, 0.8)
    # Akt 2: der Schwarm kriecht auseinander und reißt ab
    schwarm(spur['schwarm'], 17.5, STILLE[0] - 17.5, 12, 9, 20, 0.95)
    schwarm(spur['schwarm'], 20.5, STILLE[0] - 20.5, -8, 5, 10, 0.7)
    n = int((STILLE[0] - 19) * SR)
    u = np.linspace(0, 1, n)
    spur['chor'].dazu(stimmen(n, (0, 1, 6), u) * u ** 1.6 * np.minimum(1, (1 - u) * 700), 19, 0.55, 0, 0.7)
    # Stille: nur ein Atemzug und ein Herz
    # Akt 3: alles zugleich, das Lied tief und kaputt
    lied(spur['kaputt'], 31.6, 0.98, 3.2, 12, 1.0, 0.5)
    lied(spur['kaputt'], 46.9, 0.80, 4.5, 0, 0.8, 0.5)
    schwarm(spur['nachhall'], 31.0, 14.5, 19, 4, 12, 0.5, False)
    schwarm(spur['schwarm'], 44.5, ENDE - 44.6, 7, 14, 20, 0.9)
    n = int(28.5 * SR)
    u = np.linspace(0, 1, n)
    for toene, seite in (((-12, -11, -6), -0.55), ((0, 1, 7), 0.55)):
        spur['chor'].dazu(stimmen(n, toene, 0.35 + 0.65 * u) * (0.35 + 0.65 * u) * np.minimum(1, u * 30) * np.minimum(1, (1 - u) * 90), 31.2, 0.42, seite, 0.7)
    # Herz: wird schneller, in der Stille hört man es allein
    s, pause = 1.6, 1.15
    while s < ENDE - 0.6:
        herz(spur['herz'], s, 0.85 if STILLE[0] < s < STILLE[1] else 0.5)
        pause = 1.15 - 0.6 * (s / ENDE) + (0.1 if STILLE[0] - 1 < s < STILLE[1] else 0)
        s += pause
    # Jeder große Schlag drückt alles andere für einen Moment weg
    druck = np.ones(b.n)
    for s, g in [(s, 0.85) for s in gross] + [(s, 0.45) for s in klein]:
        t = zeit(1.4)
        ab = (int(s * SR) + np.arange(len(t))) % b.n
        druck[ab] = np.minimum(druck[ab], 1 - g * np.exp(-t * 3.2) * np.minimum(1, t / 0.01))
    x = np.zeros((2, b.n))
    for name, sp in spur.items():
        y = sp.trocken + sp.raum() * 1.1
        f = int(0.4 * SR)
        laut = np.sqrt(np.max(np.mean(np.mean(y[:, :b.n // f * f] ** 2, 0).reshape(-1, f), 1)))
        y *= 10 ** (PEGEL[name] / 20) / laut
        x += y if name in ('schlag', 'klein', 'schrei', 'herz') else y * druck
    # Abriss: Der Hall fällt weg wie ein Vorhang
    t = b.t
    zu = np.interp(t, (STILLE[0], STILLE[0] + 0.03, STILLE[1] - 0.05, STILLE[1]), (1, 0.05, 0.05, 1))
    x = x * zu
    a = atem()
    m = np.zeros(b.n)
    i = int((STILLE[0] + 0.25) * SR)
    a = a[:int(1.35 * SR)] * np.minimum(1, np.arange(int(1.35 * SR))[::-1] / (0.06 * SR))
    m[i:i + len(a)] = a / np.max(np.abs(a))
    pfeif = np.sin(2 * np.pi * 3320 * t) * np.interp(t, (STILLE[0], STILLE[0] + 0.1, STILLE[1] - 0.3, STILLE[1]), (0, 0.03, 0.012, 0))
    hz2 = np.zeros((2, b.n))
    for k, g in enumerate((0.5, 1.0)):
        hz2[k] = m * 0.34 * g + pfeif
    c = Buehne(60.0)
    herz(c, STILLE[0] + 0.35, 0.9)
    herz(c, STILLE[0] + 1.05, 1.0)
    # Sättigung wie auf Band: nur die lautesten Stellen werden rau, die Höhen bleiben gedämpft
    x = np.tanh(x * 1.15) * 0.85 + hz2 * 0.55 + c.trocken * 0.35
    return np.array([tief(k, 7200, 1) for k in x])


def atem():
    t = zeit(1.9)
    h = np.exp(-((t - 0.55) / 0.3) ** 2) + 0.75 * np.exp(-((t - 1.35) / 0.26) ** 2)
    n = rnd.normal(size=len(t))
    y = (hochpass(tiefpass(n, 1500), 350) + 0.35 * hochpass(tiefpass(n, 3800), 2000)) * h
    rassel = np.maximum(0, np.sin(2 * np.pi * 27 * t + 2 * np.sin(9 * t))) ** 5
    return y * (0.65 + 0.6 * rassel * (t > 0.95))


def schrei():
    t = zeit(1.7)
    f = 520 + 900 * np.exp(-((t - 0.35) / 0.28) ** 2) - 180 * t + 30 * np.sin(2 * np.pi * 31 * t)
    ph = 2 * np.pi * np.cumsum(f) / SR
    y = sum(np.sin(ph * k + 0.4 * np.sin(ph * 0.51)) / k ** 0.7 for k in (1, 1.5, 2.02, 3.1))
    tief = np.sin(ph * 0.25) * 0.9
    rauh = hochpass(rnd.normal(size=len(t)), 1200) * 0.5
    huelle = np.minimum(1, t / 0.03) * np.exp(-np.maximum(0, t - 0.7) * 3.4)
    x = np.tanh((y * 0.5 + tief + rauh) * huelle * 1.5)
    lang = np.concatenate([x, np.zeros(int(SR * 0.8))])
    return hall(lang, 8, 0.7, 0.35)


def schreiben(name, x, guete):
    """Eine Spur oder zwei (Stereo)."""
    os.makedirs(AUS, exist_ok=True)
    x = np.atleast_2d(x)
    x = x / np.max(np.abs(x)) * 0.86
    kanaele, x = len(x), x.T.reshape(-1)
    p = subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(SR), '-ac', str(kanaele), '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                        '-ar', '32000', '-c:a', 'libvorbis', '-q:a', str(guete), os.path.join(AUS, name + '.ogg')], input=(x * 32767).astype('<i2').tobytes())
    p.check_returncode()
    print(name, round(len(x) / SR / kanaele, 1), 's', os.path.getsize(os.path.join(AUS, name + '.ogg')) // 1024, 'KB')


if __name__ == '__main__':
    import sys
    for name, f, guete in (('leise', leise, 1), ('kampf', kampf, 2), ('atem', atem, 1), ('schrei', schrei, 2)):
        if len(sys.argv) < 2 or name in sys.argv[1:]:
            rnd = np.random.default_rng(12)
            schreiben('steiger_' + name, f(), guete)
