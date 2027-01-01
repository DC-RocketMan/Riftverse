"""Förderkorb (M13-16): offener Drahtkorb, 2,8 Blöcke breit und 3,2 hoch, mit Dach, Boden und Aufhängung."""
import math

from geo import Modell, korn, mix, rgb

ROST, DUNKEL, STAHL, GELB = rgb('#79452a'), rgb('#3f2317'), rgb('#716d6e'), rgb('#c99a37')
LICHT = rgb('#ffd070')


def metall(p, n, i):
    k = korn(p, 1)
    c = mix(STAHL, ROST, 0.25 + 0.75 * (k > 0.55))
    return mix(c, DUNKEL, 0.25 * korn(p, 2)), None


def rost(p, n, i):
    return mix(ROST, DUNKEL, 0.5 * korn(p, 3)), None


def boden(p, n, i):
    if abs(n[1]) > 0.5 and (int(math.floor(p[0])) % 4 == 0 or int(math.floor(p[2])) % 4 == 0):
        return mix(STAHL, DUNKEL, 0.2), None
    return mix(DUNKEL, ROST, 0.3 * korn(p, 4)), None


def kante(p, n, i):
    return (GELB if (int(math.floor(p[0] + p[2] + p[1])) % 8) < 4 else DUNKEL * 0.7), None


lampe = lambda p, n, i: (LICHT, LICHT * 0.9)


def bauen():
    m = Modell('foerderkorb', 4, 5)
    m.bone('korb', (0, 0, 0))
    m.box('korb', (-22, 0, -22), (44, 2, 44), boden, name='boden')
    m.box('korb', (-22, 46, -22), (44, 2, 44), rost, name='dach')
    for x in (-22, 20):
        for z in (-22, 20):
            m.box('korb', (x, 2, z), (2, 44, 2), metall, name='pfosten')
    # Rückwand und Vorderwand (z) aus Stangen, die Seiten (x) bleiben zum Ein- und Aussteigen offen
    for z in (-21.5, 20.5):
        for x in range(-16, 17, 8):
            m.box('korb', (x - 0.5, 2, z), (1, 44, 1), rost, name='stange')
        m.box('korb', (-20, 17, z - 0.2), (40, 2, 1.4), kante, name='gurt')
        m.box('korb', (-20, 34, z - 0.2), (40, 1.4, 1.4), metall, name='gurt2')
    for x in (-22.2, 20.2):
        m.box('korb', (x, 2, -20), (2, 1.6, 40), kante, name='schwelle')
        m.box('korb', (x, 40, -20), (2, 6, 40), kante, name='sturz')
    m.box('korb', (-3, 42, -3), (6, 4, 6), lampe, name='lampe')
    # Aufhängung und Seil
    for s in (-1, 1):
        m.stab('korb', (s * 16, 48, 0), (0, 60, 0), 2, 2, metall, 'buegel')
    m.box('korb', (-2, 58, -2), (4, 5, 4), metall, name='schloss')
    m.box('korb', (-0.75, 63, -0.75), (1.5, 70, 1.5), metall, name='seil')
    return m


if __name__ == '__main__':
    import sys
    m = bauen()
    m.packen(); m.malen()
    m.anim('stehen', 1.0, {'korb': {'rot': lambda t: (0, 0, 0)}}, bilder=1)
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.bild(s=6, mitte=(0, 30, 0), groesse=(500, 560)).save(sys.argv[1])
