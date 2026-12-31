"""Klippenschwinge (M12b-10): Raubvogel der schwebenden Berge. Zwei große Schwingen und zwei kleine an den Beinen.

Gefiedert wie ein Vogel, in Schiefer, Creme und Glutorange. Kreist erst, schreit und stößt dann herab.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import CREME, GOLD, NACHT, matt, stufen

SCHIEFER, STAHL, GLUT, SAND = rgb('#2c3a4e'), rgb('#53708a'), rgb('#f0803a'), rgb('#e8d4b0')
SCHNABEL = rgb('#e8b048')


def gefieder(p, n, i):
    """Rücken schiefergrau, Brust cremefarben mit dunklen Tropfen."""
    c = stufen(p[1], (6, SAND), (8.6, SAND), (10, STAHL), (13, SCHIEFER))
    if p[1] < 9 and (math.floor(p[0]) + 2 * math.floor(p[2] / 1.5)) % 5 == 0 and korn(p, 4) > 0.4:
        c = SCHIEFER * 1.2
    return matt(c, p), None


def kopf(p, n, i):
    if abs(n[0]) > 0.5 and abs(p[1] - 13.4) < 1.2:      # dunkler Zügel durchs Auge
        return matt(NACHT, p), None
    return matt(SAND if p[1] < 13.4 else GLUT if n[1] > 0.5 or p[1] > 15 else SAND, p), None


def auge(p, n, i):
    return (NACHT * 0.5, None) if i['tx'] == 1 and i['ty'] == 1 else (GOLD, GOLD * 0.9)


schnabel = lambda p, n, i: (matt(mix(SCHNABEL, NACHT, (-p[2] - 22) / 7), p), None)
arm = lambda p, n, i: (matt(SCHIEFER if n[1] > -0.5 else SAND, p), None)
ast = lambda p, n, i: (matt(SCHNABEL * 0.9, p), None)


def federn(p, n, i):
    """Schwungfedern: Finger an der Hinterkante, Binden aus Creme und Glut, Leuchtpunkte an den Spitzen."""
    if i['kasten'].name == 'spitze':
        quer, laenge = p[2], abs(p[0]) - 27
        v = laenge / 11
        finger = math.floor(p[2] + 20) % 3
        if v > 1 - 0.12 * abs(math.floor((p[2] + 7) / 3)) - (0.25 if finger == 2 else 0) or finger == 2 and v > 0.35:
            return None, None
        c = mix(SCHIEFER, NACHT, v)
        return (GLUT, GLUT * 0.8) if v > 0.72 and finger == 1 else (matt(c, p), None)
    v = i['kasten'].tiefe(p[2])      # 0 am Arm, 1 an der Hinterkante
    finger = math.floor(abs(p[0])) % 4
    if v > 0.86 and finger == 3 or v > 0.94 and finger in (0, 2):
        return None, None
    c = mix(STAHL, SCHIEFER, v * 1.6) if v < 0.5 else SAND if v < 0.62 else SCHIEFER if v < 0.8 else GLUT
    if n[1] < -0.5:
        c = mix(c, SAND, 0.45)
    if v >= 0.8 and finger == 1:
        return GLUT, GLUT * 0.7
    return matt(c, p), None


def haube(p, n, i):
    v = i['ty'] / i['h']
    if abs(i['tx'] + .5 - i['w'] / 2) > i['w'] / 2 * (0.35 + v) or (i['ty'] + i['tx']) % 4 == 3 and v < 0.6:
        return None, None
    return (GOLD, GOLD * 0.8) if v < 0.2 else (matt(mix(GLUT, SCHIEFER, v * 0.7), p), None)


def bauen():
    m = Modell('klippenschwinge', 6, 2.5)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 10, 0), 'wurzel')
    m.box('koerper', (-3.5, 6.5, -8), (7, 7, 11), gefieder, name='brust')
    m.box('koerper', (-2.5, 7.6, 2.5), (5, 5, 8), gefieder, name='bauch')
    m.bone('hals', (0, 11, -7), 'koerper')
    m.stab('hals', (0, 10.6, -6.5), (0, 13, -13.4), 5, 5, gefieder, 'hals')
    m.bone('kopf', (0, 13, -13), 'hals')
    m.box('kopf', (-3, 10.6, -19), (6, 5.4, 7), kopf, name='kopf')
    m.paar('kopf', (2.4, 12.6, -18.2), (1, 2, 2), auge)
    m.box('kopf', (-1.5, 11.6, -24), (3, 2.6, 5.4), schnabel, name='schnabel')
    m.box('kopf', (-1, 9.6, -25), (2, 3.6, 2), schnabel, name='haken')
    m.bone('kiefer', (0, 11.6, -18), 'kopf')
    m.box('kiefer', (-1.2, 10.6, -22.6), (2.4, 1, 5), schnabel, name='kiefer')
    m.bone('haube', (0, 15.4, -13.6), 'kopf', (-64, 0, 0))
    m.paar('haube', (0.2, 15, -13.6), (3, 9, 0), haube, rot=(0, 0, -16), pivot=(0, 15, -13.6))
    for s, sn in ((1, 'l'), (-1, 'r')):
        q = lambda a, b, s=s: min(s * a, s * b)
        # große Schwinge: Oberarm, Unterarm, Handfedern
        m.bone('schwinge1_' + sn, (s * 3.2, 12, -5), 'koerper')
        m.box('schwinge1_' + sn, (q(3, 15), 11, -7), (12, 2, 3), arm, name='arm')
        m.box('schwinge1_' + sn, (q(3, 15), 11.9, -4), (12, 0, 12), federn, name='federn')
        m.bone('schwinge2_' + sn, (s * 15, 12, -5), 'schwinge1_' + sn)
        m.box('schwinge2_' + sn, (q(15, 27), 11.2, -7.6), (12, 1.6, 3), arm, name='arm')
        m.box('schwinge2_' + sn, (q(15, 27), 11.9, -4.6), (12, 0, 13), federn, name='federn')
        m.bone('schwinge3_' + sn, (s * 27, 12, -5), 'schwinge2_' + sn)
        m.box('schwinge3_' + sn, (q(27, 38), 11.9, -8), (11, 0, 14), federn, name='spitze')
        # kleine Schwinge am Bein
        m.bone('bein_' + sn, (s * 2.4, 8.4, 5), 'koerper', (0, 0, s * -16))
        m.box('bein_' + sn, (q(2, 10), 7.6, 4), (8, 1.6, 2.4), arm, name='arm')
        m.box('bein_' + sn, (q(3, 11), 8.3, 6.4), (8, 0, 8), federn, name='federn')
        m.bone('kralle_' + sn, (s * 2.2, 7.4, 2), 'koerper')
        m.stab('kralle_' + sn, (s * 2.2, 8, 1.6), (s * 2.2, 5.6, 6), 1.4, 1.4, ast, 'fang')
        m.box('kralle_' + sn, (s * 2.2 - 1.5, 5, 5.4), (3, 1, 3), ast, name='fang')
    m.bone('schwanz', (0, 10, 10), 'koerper')
    m.box('schwanz', (-1.5, 9, 9.6), (3, 2.4, 6), gefieder, name='schwanz')
    for k, w in enumerate((-20, 0, 20)):
        m.bone(f'steuer{k}', (0, 10.2, 14), 'schwanz', (0, w, 0))
        m.box(f'steuer{k}', (-2.5, 10.2 + 0.05 * k, 14), (5, 0, 13), federn, name='steuer')
    for b in m.reihen:      # Hinterkante für die Binden merken
        for k in b.kaesten:
            k.tiefe = lambda pz, k=k: (pz - k.von[2]) / k.gr[2]
    animieren(m)
    m.packen()
    m.malen()
    return m


def animieren(m):
    tau = math.tau
    angelegt = {'kralle_l': {'rot': x(lambda t: 0)}, 'kralle_r': {'rot': x(lambda t: 0)}}

    def flug(name, dauer, hub, bilder=24, heben=5):
        sp = {**angelegt, 'koerper': {'pos': y(lambda t: -hub * 0.05 * math.sin(t * tau)), 'rot': lambda t: (1.5 * math.cos(t * tau), 0, 2 * math.sin(t * tau) if hub < 12 else 0)},
              'hals': {'rot': x(welle(2, 0.2))}, 'schwanz': {'rot': x(welle(4, -0.2))}, 'haube': {'rot': x(welle(4, 0.1))}}
        for k, (a, ph) in enumerate(((1.0, 0), (0.9, -0.12), (1.0, -0.22))):
            w = lambda t, a=a, ph=ph, k=k: hub * a * math.sin((t + ph) * tau) + (heben if k == 0 else -heben * 0.5)
            sp[f'schwinge{k + 1}_l'], sp[f'schwinge{k + 1}_r'] = {'rot': z(w)}, {'rot': z(lambda t, w=w: -w(t))}
        sp['bein_l'], sp['bein_r'] = {'rot': z(lambda t: 0.5 * hub * math.sin((t - 0.2) * tau))}, {'rot': z(lambda t: -0.5 * hub * math.sin((t - 0.2) * tau))}
        for k in range(3):
            sp[f'steuer{k}'] = {'rot': y(lambda t, k=k: (k - 1) * 5 * math.sin(t * tau))}
        m.anim(name, dauer, sp, bilder=bilder)

    flug('kreisen', 4.0, 4, heben=9)
    flug('schlagen', 0.8, 34, bilder=16)
    # Sturzflug: Schwingen angelegt, Krallen nach vorn, der Körper zittert im Wind
    m.anim('sturz', 0.4, {'koerper': {'rot': lambda t: (4, 0, 1.6 * math.sin(t * tau))}, 'haube': {'rot': x(lambda t: -14 + 3 * math.sin(t * tau * 2))},
                          'schwinge1_l': {'rot': lambda t: (0, -46, 16 + 2 * math.sin(t * tau))}, 'schwinge1_r': {'rot': lambda t: (0, 46, -16 - 2 * math.sin(t * tau))},
                          'schwinge2_l': {'rot': lambda t: (0, -16, 0)}, 'schwinge2_r': {'rot': lambda t: (0, 16, 0)},
                          'schwinge3_l': {'rot': lambda t: (0, -10, 0)}, 'schwinge3_r': {'rot': lambda t: (0, 10, 0)},
                          'bein_l': {'rot': lambda t: (0, -40, 0)}, 'bein_r': {'rot': lambda t: (0, 40, 0)},
                          'kralle_l': {'rot': x(lambda t: -112)}, 'kralle_r': {'rot': x(lambda t: -112)},
                          'steuer0': {'rot': y(lambda t: 14)}, 'steuer1': {'rot': y(lambda t: 0)}, 'steuer2': {'rot': y(lambda t: -14)}}, bilder=8)
    f = lambda t: math.sin(min(1, t * 1.1) * math.pi)
    m.anim('schrei', 1.1, {'hals': {'rot': x(lambda t: -16 * f(t))}, 'kopf': {'rot': x(lambda t: -14 * f(t))}, 'kiefer': {'rot': x(lambda t: 32 * f(t))},
                           'haube': {'rot': x(lambda t: 58 * f(t))}}, schleife=False, bilder=22)
    m.anim('krallen', 0.5, {'kralle_l': {'rot': x(lambda t: -120 * f(t))}, 'kralle_r': {'rot': x(lambda t: -120 * f(t))},
                            'kopf': {'rot': x(lambda t: 26 * math.sin(t * tau))}, 'kiefer': {'rot': x(lambda t: 26 * f(t))}}, schleife=False, bilder=12)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        from PIL import Image
        o = Image.new('RGB', (1320, 1080))
        for i, a in enumerate((dict(az=35, neig=25), dict(az=20, neig=60), dict(az=0, neig=5), dict(az=30, neig=-40), dict(az=30, neig=20, nacht=True),
                               dict(az=150, neig=20), dict(az=40, neig=15, anim='schlagen', t=.25), dict(az=60, neig=15, anim='sturz', t=.2), dict(az=60, neig=15, anim='schrei', t=.5, s=9))):
            a = {'anim': 'kreisen', 's': 5.4, **a}
            o.paste(m.bild(groesse=(440, 360), mitte=(0, 11, 0), **a), ((i % 3) * 440, (i // 3) * 360))
        o.save(sys.argv[1])
