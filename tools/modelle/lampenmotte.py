"""Lampenmotte (M13-27): aschgrauer Falter mit einem Glühfaden im Hinterleib und Flügeln wie altes Pergament.

Sie sammelt sich an brennenden Lampen. Fliegen alle auf einmal weg, ist der Gräber unterwegs.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, x, y, z

STAUB, ASCHE, HELL = rgb('#8a7c6c'), rgb('#4e463f'), rgb('#d8c8a4')
GLUT, GLAS = rgb('#ffcf6a'), rgb('#ffe9b0')


def pelz(p, n, i):
    return mix(ASCHE, STAUB, 0.3 + 0.7 * korn(p, 3)), None


def birne(p, n, i):
    faden = i['ty'] % 2 == 0 and abs(n[1]) < 0.5
    return (GLAS, GLUT) if faden else (GLUT, GLUT * 0.75)


def fluegel(p, n, i):
    u, v = (i['tx'] + 0.5) / i['w'], (i['ty'] + 0.5) / i['h']
    if p[0] < 0:
        u = 1 - u
    if i['kasten'].name == 'hinten':
        if (u / 0.95) ** 2 + ((v - 0.35) / 0.62) ** 2 > 1:
            return None, None
    elif v < 0.55 * (1 - u) ** 1.5 or v > 1.05 - 0.5 * max(0, u - 0.55) - (0.12 if int(u * 9) % 2 else 0):
        return None, None
    r = math.hypot(u - 0.62, v - 0.55)
    if r < 0.13:
        return GLAS * 0.95, GLUT * 0.7
    if r < 0.21:
        return ASCHE * 0.8, None
    c = mix(STAUB, HELL, 0.25 + 0.6 * abs(math.sin(u * 9)))
    if v < 0.55 * (1 - u) ** 1.5 + 0.09 or u > 0.93:
        c = ASCHE
    return c * (0.95 + 0.1 * korn(p, 4)), None


def fuehler(p, n, i):
    v = i['ty']
    return (HELL, None) if i['tx'] == i['w'] // 2 or v % 2 == 0 else (None, None)


def bauen():
    m = Modell('lampenmotte', 1.2, 0.8)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 4, 0), 'wurzel')
    m.box('koerper', (-1.5, 2.6, -2.4), (3, 3, 4), pelz, name='brust')
    m.box('koerper', (-1.1, 3, -4.2), (2.2, 2.2, 2), pelz, name='kopf')
    m.bone('leib', (0, 4, 1.4), 'koerper')
    m.box('leib', (-1.2, 2.6, 1.4), (2.4, 2.4, 5), birne, rot=(-12, 0, 0), pivot=(0, 4, 1.4), name='birne')
    m.box('leib', (-1.4, 2.4, 1.2), (2.8, 2.8, 1.2), pelz, rot=(-12, 0, 0), pivot=(0, 4, 1.4), name='kragen')
    for s, sn in ((1, 'l'), (-1, 'r')):
        m.bone('fluegel_' + sn, (s * 1.2, 5, -1), 'koerper')
        m.box('fluegel_' + sn, (1.2 if s > 0 else -11.2, 5, -5), (10, 0.3, 8), fluegel, name='vorn')
        m.bone('fluegel2_' + sn, (s * 1.2, 4.7, 1), 'koerper')
        m.box('fluegel2_' + sn, (1.2 if s > 0 else -8.2, 4.7, 0), (7, 0.3, 7), fluegel, name='hinten')
        m.box('koerper', (0.2 if s > 0 else -3.2, 4.6, -4), (3, 5, 0.2), fuehler, rot=(40, 0, s * -12), pivot=(s * 0.8, 4.6, -4), name='fuehler')
    m.packen()
    m.malen()
    animieren(m)
    return m


def animieren(m):
    S = lambda t, n=1, ph=0.0: math.sin(math.tau * (n * t + ph))
    def flug(a, ph=0.0):
        return {'fluegel_l': {'rot': z(lambda t: 12 + a * S(t, 2))}, 'fluegel_r': {'rot': z(lambda t: -12 - a * S(t, 2))},
                'fluegel2_l': {'rot': z(lambda t: 8 + a * 0.8 * S(t, 2, -0.08))}, 'fluegel2_r': {'rot': z(lambda t: -8 - a * 0.8 * S(t, 2, -0.08))}}
    m.anim('fliegen', 0.4, {'koerper': {'pos': y(lambda t: -0.5 * S(t, 2)), 'rot': x(lambda t: -12)}, 'leib': {'rot': x(lambda t: 5 * S(t, 2))}, **flug(48)}, bilder=16)
    # Sitzen: Flügel dachförmig, manchmal ein Zucken
    zuck = lambda t: max(0, S(t, 6)) * (0.7 < t < 0.87)
    m.anim('sitzen', 3.0, {
        'koerper': {'pos': y(lambda t: -2.4)}, 'fluegel_l': {'rot': lambda t: (0, 26, 12 - 40 * zuck(t))}, 'fluegel_r': {'rot': lambda t: (0, -26, -12 + 40 * zuck(t))},
        'fluegel2_l': {'rot': lambda t: (0, 18, 9 - 30 * zuck(t))}, 'fluegel2_r': {'rot': lambda t: (0, -18, -9 + 30 * zuck(t))}, 'leib': {'gr': lambda t: (1 + 0.05 * S(t, 2),) * 3}}, bilder=48)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('fliegen', 'sitzen'), s=20, zelle=(440, 320), mitte=(0, 4, 0), ruhe='fliegen')
