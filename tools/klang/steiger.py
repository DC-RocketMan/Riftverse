"""Klänge des Steigers (Meilenstein 13c), von Grund auf berechnet: keine Aufnahmen, keine fremden Melodien.

    python3 tools/klang/steiger.py      (braucht numpy und ffmpeg)

- steiger_leise: eine verstimmte Spieluhr, deren Feder abläuft, darunter ein tiefer Atemton
- steiger_kampf: derselbe Anfang, aber als stampfende Maschine mit schrillen Streichern
- steiger_atem, steiger_schrei: kurze Geräusche
"""
import os
import subprocess

import numpy as np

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


def kampf():
    bpm = 148
    b = 60 / bpm
    lang = b * 64
    x = np.zeros(int(lang * SR))
    # Stampfen: Kolben und Eisen
    def kolben():
        t = zeit(0.35)
        return np.sin(2 * np.pi * (44 * t + 60 * (1 - np.exp(-t * 28)) / 28 * 2)) * np.exp(-t * 11)
    def eisen(f):
        t = zeit(0.5)
        return sum(np.sin(2 * np.pi * f * k * t + k) * np.exp(-t * (9 + 3 * k)) for k in (1, 1.47, 2.09, 2.56, 3.71)) / 3 + hochpass(rnd.normal(size=len(t)), 3000) * np.exp(-t * 60) * 0.5
    for i in range(64):
        einmischen(x, kolben(), i * b, 1.0 if i % 4 in (0, 3) else 0.65)
        if i % 4 == 2:
            einmischen(x, eisen(310 if i % 8 == 2 else 268), i * b, 0.38)
        einmischen(x, hochpass(rnd.normal(size=int(SR * 0.05)), 5000) * np.linspace(1, 0, int(SR * 0.05)) ** 2, (i + 0.5) * b, 0.16)
    # Bass: wie eine Säge, zwei Töne im Halbtonabstand
    for i in range(128):
        h = -24 + (0 if i % 16 < 10 else 1) + (-2 if i // 32 == 3 else 0)
        t = zeit(b / 2 * 0.9)
        f = hz(h)
        y = sum(np.sin(2 * np.pi * f * k * t) / k for k in range(1, 9)) * np.exp(-t * 5)
        einmischen(x, tiefpass(y, 700), i * b / 2, 0.42 if i % 2 == 0 else 0.26)
    # Streicher: Cluster, die hochkriechen
    t = np.arange(len(x)) / SR
    for k, h in enumerate((12, 13, 18, 19)):
        gleit = hz(h) * (1 + 0.06 * ((t / (b * 32)) % 1))
        ph = 2 * np.pi * np.cumsum(gleit) / SR
        y = sum(np.sin(ph * n + n * k) / n for n in range(1, 6))
        tremolo = 0.55 + 0.45 * np.sign(np.sin(2 * np.pi * t / b * 2 + k))
        huelle = np.minimum(1, ((t / (b * 32)) % 1) * 3) * np.minimum(1, (1 - (t / (b * 32)) % 1) * 12)
        x += y * tiefpass(tremolo, 30) * huelle * 0.055
    # Die Spieluhr, doppelt so schnell und falsch
    for i in range(64):
        h = MELODIE[i % 16]
        if h is not None and i // 16 != 1:
            einmischen(x, zinke(h + (1 if i // 16 == 3 else 0), 1.0, rnd.normal(0, 22)), i * b, 0.34)
    return np.tanh(hall(x, 7, 0.5, 0.22) * 0.9)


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
    os.makedirs(AUS, exist_ok=True)
    x = x / np.max(np.abs(x)) * 0.86
    p = subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                        '-ar', '32000', '-c:a', 'libvorbis', '-q:a', str(guete), os.path.join(AUS, name + '.ogg')], input=(x * 32767).astype('<i2').tobytes())
    p.check_returncode()
    print(name, round(len(x) / SR, 1), 's', os.path.getsize(os.path.join(AUS, name + '.ogg')) // 1024, 'KB')


if __name__ == '__main__':
    schreiben('steiger_leise', leise(), 1)
    schreiben('steiger_kampf', kampf(), 2)
    schreiben('steiger_atem', atem(), 1)
    schreiben('steiger_schrei', schrei(), 2)
