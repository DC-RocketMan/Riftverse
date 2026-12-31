"""Gleitrochen (M12b-06): segelt in Schwärmen zwischen den schwebenden Bergen. Der Bauch leuchtet nachts wie eine Laterne."""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import CREME, GOLD, MINT, NACHT, TAGLINIE, TUERKIS, blatt, matt

TIEF, BLAU, LILA, SAUM = rgb('#1b2f5c'), rgb('#2c6a94'), rgb('#7a5ac0'), rgb('#e88ab8')
BAUCH = rgb('#cfe8dc')


def vorn(a):
    """Vorderkante des Flügels im Abstand a von der Mitte: geschwungen nach hinten gepfeilt."""
    return -12 + 1.0 * max(0, a - 5) * 0.12 + 0.0118 * max(0, a - 5) ** 2


def hinten(a):
    """Hinterkante: tiefer Bogen, der an der Spitze ausläuft."""
    t = max(0, a - 5) / 34
    return 11 - 13 * math.sin(min(1, t * 1.25) * math.pi / 2) + 11.5 * t ** 2.2


def haut(p, n, i):
    a = abs(p[0])
    if n[1] < -0.5:
        # Unterseite: hell, zwei geschwungene Leuchtadern laufen vom Bauch in die Flügelspitzen
        c = mix(BAUCH, rgb('#7ab8d0'), a / 34) * (0.96 + 0.08 * korn(p, 2))
        if a <= 5:
            r = math.hypot(p[0], p[2] + 1)
            return (GOLD, GOLD) if abs(r - 3.2) < 0.7 or r < 1.2 else (c, BAUCH * 0.22)
        mitte = (vorn(a) * 0.62 + hinten(a) * 0.38, vorn(a) * 0.25 + hinten(a) * 0.75)
        if min(abs(p[2] - q) for q in mitte) < 0.6:
            return mix(TAGLINIE, BAUCH, 0.3), TUERKIS
        return c, BAUCH * 0.22
    c = mix(TIEF, BLAU, a / 14) if a < 14 else mix(BLAU, LILA, (a - 14) / 15)
    if n[1] > 0.5 and a > 5:
        r = math.hypot((a - 15) * 0.8, p[2] - (vorn(a) + hinten(a)) / 2)
        if abs(r - 2.8) < 0.55:
            return TAGLINIE, TUERKIS * 0.8
    if n[1] > 0.5 and a < 0.8 and math.floor(p[2]) % 3 == 0:
        return TAGLINIE, MINT * 0.8
    return c * (0.96 + 0.08 * korn(p, 2)), None


def fluegel(p, n, i):
    """Flughaut: der Umriss ist aus der Fläche geschnitten, der Rand durchgehend rosa."""
    a = abs(p[0])
    if abs(n[1]) < 0.5 or not vorn(a) <= p[2] <= hinten(a) or a > 39:
        return None, None
    if p[2] > hinten(a) - 1.5 or a > 37:
        return SAUM * 0.95, SAUM * 0.4
    return haut(p, n, i)


def holm(p, n, i):
    """Kräftige Vorderkante."""
    return mix(TIEF, LILA, (abs(p[0]) - 5) / 30) * (0.96 + 0.08 * korn(p, 2)), None


def auge(p, n, i):
    if abs(n[0]) > 0.5 and i['ty'] > 0 and i['tx'] in (1,):
        return NACHT * 0.5, None
    return (GOLD, GOLD * 0.7) if abs(n[0]) > 0.5 else (matt(TIEF, p), None)


def flosse_rand(p, n, i):
    return SAUM * 0.9, SAUM * 0.35


def schwanzhaut(p, n, i):
    """Schmales Band auf einer waagerechten Fläche, läuft nach hinten spitz aus."""
    v = (p[2] - i['kasten'].von[2]) / i['kasten'].gr[2]
    u = abs((p[0] - i['kasten'].von[0]) / i['kasten'].gr[0] * 2 - 1) if not i['kasten'].rot else abs((i['tx'] + 0.5) / i['w'] * 2 - 1)
    if u > 0.62 * (1 - v) + 0.12:
        return None, None
    return (TAGLINIE, TUERKIS * 0.8) if v > 0.8 else (mix(BLAU, LILA, v * 1.2), LILA * 0.15)


flosse = blatt(BLAU, LILA, TUERKIS, TUERKIS * 0.8, SAUM, TAGLINIE)


def bauen():
    m = Modell('gleitrochen', 6, 2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 7, 0), 'wurzel')
    # schlanker Rumpf: vorn breit, nach hinten spitz
    m.box('koerper', (-5, 5, -13), (10, 4, 13), haut, name='rumpf')
    m.box('koerper', (-3.5, 5.4, 0), (7, 3.4, 10), haut, name='rumpf')
    m.box('koerper', (-2.5, 8.4, -10), (5, 2, 15), haut, name='ruecken')
    m.stab('koerper', (0, 7, -12.5), (0, 6.4, -17), 7, 3, haut, 'kopf')
    m.paar('koerper', (3.8, 6.8, -15), (1.4, 2, 3), auge)
    for s, sn in ((1, 'l'), (-1, 'r')):
        # Kopflappen: nach vorn und innen geschwungen
        m.bone('lappen_' + sn, (s * 3.4, 6.6, -15), 'koerper')
        m.stab('lappen_' + sn, (s * 3.4, 6.6, -14.5), (s * 5, 6.2, -20), 2, 1.4, holm, 'lappen')
        m.stab('lappen_' + sn, (s * 5, 6.2, -20), (s * 3.6, 6, -24), 1.4, 1, flosse_rand, 'lappen')
        kn, q = 'koerper', lambda a, b: min(s * a, s * b)
        for k, (a, b, dick) in enumerate(((3, 16, 2.4), (16, 27, 1.8), (27, 39, 1.2))):
            name = f'fluegel{k + 1}_{sn}'
            m.bone(name, (s * a, 7, 0), kn)
            z0 = math.floor(vorn(a))
            z1 = math.ceil(max(hinten(a), hinten(b)))
            m.box(name, (q(a, b), 6.8, z0), (b - a, 0.5, z1 - z0), fluegel, name='haut')
            m.stab(name, (s * a, 7, vorn(a) + 0.8), (s * b, 7, vorn(b) + 0.8), dick, dick, holm, 'holm', ueber=0.3)
            kn = name
        m.bone('hflosse_' + sn, (s * 2.5, 7, 7), 'koerper', (0, s * 30, 0))
        m.box('hflosse_' + sn, (q(0.5, 5.5), 7, 7), (5, 0, 10), schwanzhaut, name='hflosse')
    m.bone('schwanz1', (0, 7, 9), 'koerper')
    m.box('schwanz1', (-1.5, 6, 8.5), (3, 2, 10), haut, name='schwanz')
    m.bone('schwanz2', (0, 7, 18), 'schwanz1')
    m.box('schwanz2', (-1, 6.4, 17.5), (2, 1.2, 12), haut, name='schwanz')
    # zwei lange Bänder am Ende
    m.bone('schwanz3', (0, 7, 28.5), 'schwanz2')
    for s in (1, -1):
        m.box('schwanz3', (s * 0.5 - 2, 7, 28), (4, 0, 20), schwanzhaut, rot=(0, s * 13, 0), pivot=(s * 0.5, 7, 28), name='band')
    animieren(m)
    m.packen()
    m.malen()
    return m


def animieren(m):
    tau = math.tau

    def flug(name, dauer, hub, nick, bilder=24):
        """Welle vom Körper zur Flügelspitze; der Körper hebt sich gegen den Schlag."""
        sp = {'koerper': {'pos': y(lambda t: -hub * 0.05 * math.sin(t * tau)), 'rot': x(lambda t: nick * math.cos(t * tau))},
              'lappen_l': {'rot': x(welle(8, 0.3))}, 'lappen_r': {'rot': x(welle(8, 0.3))},
              'hflosse_l': {'rot': z(welle(10, -0.3))}, 'hflosse_r': {'rot': z(welle(-10, -0.3))}}
        for k, (a, ph) in enumerate(((0.8, 0), (0.9, -0.12), (1.1, -0.24))):
            sp[f'fluegel{k + 1}_l'] = {'rot': z(lambda t, a=a, ph=ph: hub * a * math.sin((t + ph) * tau) + (3 if hub < 12 else 0))}
            sp[f'fluegel{k + 1}_r'] = {'rot': z(lambda t, a=a, ph=ph: -hub * a * math.sin((t + ph) * tau) - (3 if hub < 12 else 0))}
            sp[f'schwanz{k + 1}'] = {'rot': lambda t, k=k: (3 * math.sin((t - k * 0.1) * tau), 7 * math.sin((t * 1 - k * 0.14) * tau), 0)}
        m.anim(name, dauer, sp, bilder=bilder)

    flug('gleiten', 4.0, 7, 1.5)
    flug('schlagen', 1.7, 22, 4)
    # Schwanzhieb: holt aus und peitscht herum
    peitsche = lambda t, k: (-34 * math.sin(min(1, t / 0.45) * math.pi / 2) if t < 0.45 else -34 + 96 * min(1, (t - 0.45) / 0.18) if t < 0.8 else 62 * (1 - (t - 0.8) / 0.2)) * (0.5 + 0.35 * k)
    m.anim('hieb', 0.9, {**{f'schwanz{k + 1}': {'rot': y(lambda t, k=k: peitsche(max(0, t - k * 0.04), k))} for k in range(3)},
                         'koerper': {'rot': lambda t: (-8 * math.sin(t * math.pi), 24 * math.sin(t * tau), 14 * math.sin(t * math.pi))}}, schleife=False, bilder=22)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        from PIL import Image
        o = Image.new('RGB', (1320, 1080))
        for i, a in enumerate((dict(az=35, neig=25), dict(az=20, neig=60), dict(az=0, neig=5), dict(az=30, neig=-40), dict(az=30, neig=-40, nacht=True),
                               dict(az=150, neig=20), dict(az=40, neig=20, anim='schlagen', t=.25), dict(az=40, neig=20, anim='schlagen', t=.7), dict(az=40, neig=30, anim='hieb', t=.62))):
            a = {'anim': 'gleiten', **a}
            o.paste(m.bild(s=5.4, groesse=(440, 360), mitte=(0, 7, 8), **a), ((i % 3) * 440, (i // 3) * 360))
        o.save(sys.argv[1])
