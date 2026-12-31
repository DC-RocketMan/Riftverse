"""Schleierqualle (M12b-08): schwebt durch Sporental und Gischtgärten. Der Schirm ist durchscheinend, im Inneren glüht ein Kern."""
import math

import numpy as np

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import GOLD, MAGENTA, MINT, ROSA, TUERKIS, VIOLETT

SCHIRM, RAND = rgb('#c890f0'), rgb('#ff9ad8')


def deck(c, a):
    return np.append(c, a)


def schirm(p, n, i):
    """Durchscheinend, mit Rippen von oben nach unten und hellem Saum."""
    c = mix(SCHIRM, rgb('#8a78e8'), (p[1] - 16) / 10)
    if n[1] < -0.5:
        return deck(c * 0.8, 60), None
    quer = p[0] if abs(n[2]) > 0.5 else p[2] if abs(n[0]) > 0.5 else None
    if p[1] < 17.2 and n[1] < 0.5:
        return deck(RAND, 215), MAGENTA * 0.7
    if quer is not None and abs(quer) % 4 < 1:
        return deck(mix(c, MINT, 0.4), 190), VIOLETT * 0.55
    if n[1] > 0.5 and (abs(p[0]) < 0.6 or abs(p[2]) < 0.6):
        return deck(mix(c, MINT, 0.5), 200), VIOLETT * 0.6
    return deck(c * (0.95 + 0.1 * korn(p, 3)), 120), None


def kern(p, n, i):
    v = rausch(p, 2.5, 4)
    return mix(ROSA, GOLD, v), mix(ROSA, GOLD, v) * 0.9


def saum(p, n, i):
    """Gewellter Schleier am Schirmrand."""
    tief = i['h'] * (0.55 + 0.4 * abs(math.sin(i['tx'] * 0.9 + 0.5)))
    if i['ty'] >= tief:
        return None, None
    ende = i['ty'] >= tief - 1.2
    return deck(RAND if ende else SCHIRM, 230 if ende else 150), (MAGENTA * 0.8 if ende else None)


def arm(p, n, i):
    """Krause Mundarme in der Mitte."""
    v = i['ty'] / i['h']
    halb = (i['w'] / 2) * (1 - 0.75 * v) * (0.7 + 0.3 * math.sin(i['ty'] * 1.3))
    if abs(i['tx'] + 0.5 - i['w'] / 2) > halb:
        return None, None
    return deck(mix(ROSA, SCHIRM, v), 200), ROSA * 0.35


def faden(p, n, i):
    """Dünne Nesselfäden mit Leuchtperlen."""
    if i['tx'] % 3 != 1:
        return None, None
    lang = i['h'] - (i['tx'] * 5) % 4 * (1 if i['kasten'].name == 'ende' else 0)
    if i['ty'] >= lang:
        return None, None
    if (i['ty'] + i['tx']) % 5 == 0:
        return MINT, TUERKIS
    return deck(mix(SCHIRM, TUERKIS, 0.3), 220), TUERKIS * 0.25


SEITEN = [('v', 0, -6.4, 0), ('h', 0, 6.4, 0), ('l', 6.4, 0, 1), ('r', -6.4, 0, 1)]


def bauen():
    m = Modell('schleierqualle', 2.5, 2.5)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 18, 0), 'wurzel')
    m.bone('kern', (0, 18, 0), 'koerper')
    m.box('kern', (-2.5, 15.5, -2.5), (5, 5, 5), kern, name='kern')
    m.bone('arme', (0, 16, 0), 'koerper')
    m.box('arme', (-3, 4, 0), (6, 12, 0), arm, rot=(0, 45, 0), pivot=(0, 10, 0), name='arm')
    m.box('arme', (-3, 4, 0), (6, 12, 0), arm, rot=(0, -45, 0), pivot=(0, 10, 0), name='arm')
    for n, px, pz, quer in SEITEN:
        m.bone('faden_' + n, (px * 0.86, 16, pz * 0.86), 'koerper')
        m.bone('fadenende_' + n, (px * 0.86, 7, pz * 0.86), 'faden_' + n)
        for teil, name, y0, h in (('faden_', 'faden', 7, 9), ('fadenende_', 'ende', -3, 10)):
            von, gr = ((px * 0.86, y0, -5), (0, h, 10)) if quer else ((-5, y0, pz * 0.86), (10, h, 0))
            m.box(teil + n, von, gr, faden, name=name)
    m.bone('schirm', (0, 18, 0), 'koerper')
    m.box('schirm', (-7, 16, -7), (14, 5, 14), schirm, name='schirm')
    m.box('schirm', (-5.5, 21, -5.5), (11, 3, 11), schirm, name='schirm')
    m.box('schirm', (-3, 24, -3), (6, 1.4, 6), schirm, name='schirm')
    for n, px, pz, quer in SEITEN:
        s = 1 if px + pz > 0 else -1
        ax, az = px * 7 / 6.4, pz * 7 / 6.4
        m.bone('saum_' + n, (ax, 16.4, az), 'schirm', (0, 0, -s * 14) if quer else (s * 14, 0, 0))
        von, gr = ((ax, 11.4, -7), (0, 5, 14)) if quer else ((-7, 11.4, az), (14, 5, 0))
        m.box('saum_' + n, von, gr, saum, name='saum')
    animieren(m)
    m.packen()
    m.malen()
    return m


def animieren(m):
    tau = math.tau

    def schweben(name, dauer, kraft, bilder=24):
        """Der Schirm zieht sich zusammen und stößt das Tier nach oben, die Fäden schwingen nach."""
        zug = lambda t: max(0.0, math.sin(t * tau)) ** 1.4
        sp = {'koerper': {'pos': y(lambda t: kraft * 1.6 * math.sin((t - 0.18) * tau)), 'rot': lambda t: (2 * math.sin(t * tau), 0, 2 * math.cos(t * tau))},
              'schirm': {'gr': lambda t: (1 - 0.13 * kraft * zug(t), 1 + 0.12 * kraft * zug(t), 1 - 0.13 * kraft * zug(t))},
              'kern': {'gr': lambda t: (1 + 0.1 * math.sin(t * tau * 2),) * 3},
              'arme': {'rot': lambda t: (6 * math.sin((t - 0.2) * tau), 12 * math.sin(t * tau), 0)}}
        for n, px, pz, quer in SEITEN:
            s = 1 if px + pz > 0 else -1
            o = 0.13 * (quer * 2 + s)
            f = (lambda g: lambda t: (0, 0, g(t))) if quer else (lambda g: lambda t: (g(t), 0, 0))
            v = -s if quer else s
            sp['saum_' + n] = {'rot': f(lambda t, v=v: v * (10 * kraft * math.sin((t - 0.1) * tau) + 4))}
            sp['faden_' + n] = {'rot': f(lambda t, v=v, o=o: v * (7 * kraft * math.sin((t - 0.25) * tau) + 3) + 3 * math.sin((t + o) * tau))}
            sp['fadenende_' + n] = {'rot': f(lambda t, v=v, o=o: v * 9 * kraft * math.sin((t - 0.4) * tau) + 6 * math.sin((t + o - 0.15) * tau))}
        m.anim(name, dauer, sp, bilder=bilder)

    schweben('schweben', 3.2, 1.0)
    # Nesseln: die Fäden spreizen sich, der Kern pocht
    f = lambda t: math.sin(min(1, t * 1.2) * math.pi)
    sp = {'schirm': {'gr': lambda t: (1 + 0.22 * f(t), 1 - 0.18 * f(t), 1 + 0.22 * f(t))}, 'kern': {'gr': lambda t: (1 + 0.5 * f(t),) * 3}}
    for n, px, pz, quer in SEITEN:
        v = (-1 if px + pz > 0 else 1) if quer else (1 if px + pz > 0 else -1)
        for teil, a in (('faden_', 42), ('fadenende_', 20)):
            sp[teil + n] = {'rot': (lambda t, v=v, a=a: (0, 0, v * a * f(t))) if quer else (lambda t, v=v, a=a: (v * a * f(t), 0, 0))}
    m.anim('nesseln', 0.7, sp, schleife=False, bilder=14)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('schweben', 'nesseln'), s=11, mitte=(0, 11, 0), ruhe='schweben')
