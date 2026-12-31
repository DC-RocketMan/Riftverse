"""Gemeinsame Farben und Stoffe der Lumora-Tiere (docs/lumora_tiere_stil.md)."""
import math

from geo import korn, mix, rausch, rgb

NACHT, TINTE, PETROL = rgb('#23152f'), rgb('#3b2752'), rgb('#2f7480')
KORALLE, PFIRSICH, CREME = rgb('#c9584f'), rgb('#eda070'), rgb('#f7d9a8')
TAGLINIE = rgb('#58aaa0')
MINT, TUERKIS, GOLD = rgb('#9dffe0'), rgb('#38f0d8'), rgb('#ffc24a')
MAGENTA, VIOLETT, ROSA = rgb('#ff5ad0'), rgb('#a070ff'), rgb('#ff9ad8')
HORN_D, HORN_H = rgb('#3a2f48'), rgb('#d8c4b8')


def matt(c, p, salz=2):
    """Leichtes Korn, damit große Flächen nicht wie Plastik wirken."""
    return c * (0.94 + 0.12 * korn(p, salz))


def stufen(h, *paare):
    """Farbe nach Höhe: (Grenze, Farbe) von unten nach oben, weich ineinander."""
    for (h0, c0), (h1, c1) in zip(paare, paare[1:]):
        if h <= h1:
            return mix(c0, c1, (h - h0) / (h1 - h0))
    return paare[-1][1]


def blattform(i, spitz=1.6, breit=0.6):
    """Blatt auf einer Fläche (Spitze oben): (v von der Spitze, Abstand zum Rand 0 bis 1) oder None außerhalb."""
    w, h = i['w'], i['h']
    v, u = (i['ty'] + .5) / h, (i['tx'] + .5) / w * 2 - 1
    halb = min(1.0, 0.2 + spitz * v ** 0.8) * (1 if v < breit else 1 - 1.1 * (v - breit))
    if abs(u) > halb:
        return None
    return v, abs(u) / halb, abs(u) < 1.0 / w


def blatt(innen, aussen, rippe, licht, spitze=MINT, tag=None):
    """Stoff für ein Leuchtblatt mit heller Mittelrippe."""
    def stoff(p, n, i):
        b = blattform(i)
        if b is None:
            return None, None
        v, rand, mitte = b
        if mitte:
            return (tag if tag is not None else mix(rippe, innen, 0.35)), licht * 0.95
        if v < 0.14:
            return spitze, spitze * 0.8
        return matt(mix(innen, aussen, (rand - 0.5) * 0.9 + (0.4 - v) * 0.6), p), None
    return stoff


def sterne(p, zelle=4.0, dichte=0.6, salz=7):
    """Leuchttupfen: höchstens einer je Würfel mit Kante `zelle`, unregelmäßig verteilt."""
    q = [math.floor(c / zelle) for c in p]
    if korn((q[0] + 0.5, q[1] + 0.5, q[2] + 0.5), salz) > dichte:
        return False
    return all(abs(p[k] - (q[k] + 0.25 + 0.5 * korn((q[k] + 0.5, q[(k + 1) % 3] + 0.5, k + 0.5), salz + 3)) * zelle) < 0.62 for k in range(3) if True)
