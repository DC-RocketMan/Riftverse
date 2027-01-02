"""Klänge der Irischen Klippenwelt (Meilenstein 14d-1), von Grund auf berechnet: Brandung, Böe und das Heulen der Banshee.

    python3 tools/klang/klippen.py      (braucht numpy, scipy und ffmpeg)
"""
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from steiger import SR, hochpass, schreiben, tiefpass, zeit  # noqa: E402

rnd = np.random.default_rng(41)


def huelle(t, *punkte):
    return np.interp(t, [p[0] for p in punkte], [p[1] for p in punkte])


def brandung(nr):
    """Eine Welle rollt heran, bricht am Fels und läuft zischend ab."""
    t = zeit(5.2)
    w = rnd.normal(0, 1, len(t))
    grollen = tiefpass(w, 130) * 7 * huelle(t, (0, 0), (1.1, 0.55), (1.7, 1), (2.6, 0.5), (5.2, 0))
    bruch = tiefpass(hochpass(rnd.normal(0, 1, len(t)), 300), 2600) * huelle(t, (0, 0), (1.3, 0.12), (1.65, 1), (2.2, 0.5), (3.4, 0.14), (5.2, 0))
    zischen = hochpass(rnd.normal(0, 1, len(t)), 3200) * huelle(t, (0, 0), (1.6, 0.05), (2.2, 0.30), (3.6, 0.16), (5.2, 0)) * (1 + 0.35 * np.sin(t * 9 + nr))
    return grollen + bruch + zischen * 0.7


def boe():
    """Wind, der an der Kante pfeift."""
    t = zeit(2.8)
    f = 380 + 260 * np.sin(np.pi * t / 2.8) ** 2 + 40 * np.sin(t * 7)
    ph = 2 * np.pi * np.cumsum(f) / SR
    pfeifen = tiefpass(rnd.normal(0, 1, len(t)), 25) * 9 * (np.sin(ph) + 0.4 * np.sin(1.5 * ph))
    rauschen = tiefpass(hochpass(rnd.normal(0, 1, len(t)), 120), 900)
    return (rauschen * 1.5 + pfeifen * 0.22) * np.sin(np.pi * t / 2.8) ** 1.4


def banshee():
    """Klagender Ton, der hochzieht, bricht und abfällt; zwei Stimmen, die sich reiben."""
    t = zeit(4.2)
    ton = huelle(t, (0, 330), (0.5, 520), (1.4, 880), (1.9, 940), (2.2, 760), (3.0, 620), (4.2, 290))
    out = np.zeros(len(t))
    for verst, stark in ((1.0, 1.0), (1.026, 0.6), (0.5, 0.25)):
        zittern = 1 + 0.018 * np.sin(2 * np.pi * (5.2 + verst) * t) * huelle(t, (0, 0.2), (1, 1), (4.2, 1.6))
        ph = 2 * np.pi * np.cumsum(ton * verst * zittern) / SR
        for k, a in ((1, 1), (2, 0.45), (3, 0.30), (4, 0.12), (5, 0.10)):
            out += stark * a * np.sin(k * ph)
    atem = hochpass(tiefpass(rnd.normal(0, 1, len(t)), 3400), 700) * 0.5
    out = (out + atem) * huelle(t, (0, 0), (0.35, 0.5), (1.5, 1), (2.1, 0.85), (3.2, 0.5), (4.2, 0))
    # Hall wie zwischen alten Mauern
    hall = np.zeros(len(out) + int(SR * 1.4))
    hall[:len(out)] += out
    for i in range(46):
        d = int(SR * (0.03 + 1.3 * rnd.random() ** 1.6))
        hall[d:d + len(out)] += out * 0.16 * np.exp(-d / SR * 2.6) * rnd.choice((-1, 1))
    return tiefpass(hall, 5200)


if __name__ == '__main__':
    for i in range(3):
        schreiben(f'klippen_brandung_{i}', brandung(i), 2)
    schreiben('klippen_boe', boe(), 2)
    schreiben('klippen_banshee', banshee(), 3)
