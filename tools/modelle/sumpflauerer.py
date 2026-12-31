"""Sumpflauerer (M12b-09): kauert im Leuchtsumpf, bis nur noch Moosrücken und Leuchtköder herausschauen.

Kommt jemand näher, richtet er sich auf: Buckel, Pranken, Kiemenkragen und ein Unterkiefer voller langer Zähne. Wenige
große Flächen, damit der Umriss wirkt.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import CREME, GOLD, blatt, blattform, stufen

TEICH, TANNE, GRUEN = rgb('#0f2a34'), rgb('#1f5a52'), rgb('#3f9468')
GLUT, BERNSTEIN = rgb('#d8683a'), rgb('#f0b050')
MOOS, MOOS_H = rgb('#3f7a42'), rgb('#7ab850')
RACHEN = rgb('#8a1f4a')
LICHT, LTAG = rgb('#38f0c0'), rgb('#58b898')


def ruhig(c, p):
    return c * (0.97 + 0.06 * korn(p, 2))


def flecken(p, abstand=7.0, r=1.5):
    """Wenige große runde Leuchtflecken in Reihe."""
    q = p[2] / abstand
    return math.hypot((q - round(q)) * abstand, p[1] - 17.5 - 0.6 * math.sin(p[2])) < r


def haut(p, n, i):
    c = ruhig(stufen(p[1], (8, BERNSTEIN), (11, GLUT), (13.5, GRUEN), (18, TANNE), (23, TEICH)), p)
    return (LTAG, LICHT) if abs(n[0]) > 0.5 and flecken(p) else (c, None)


def schwanzhaut(p, n, i):
    return ruhig(stufen(p[1], (9, GRUEN), (13, TANNE), (17, TEICH)), p), None


def moos(p, n, i):
    return mix(MOOS, MOOS_H, rausch(p, 4, 5)) * (0.92 + 0.16 * korn(p, 4)), None


def kopf(p, n, i):
    if n[1] < -0.5:
        return ruhig(RACHEN, p), None
    return ruhig(stufen(p[1], (15, GRUEN), (18, TANNE), (22, TEICH)), p), None


def kiefer(p, n, i):
    if n[1] > 0.5:
        # der Rachen glüht von hinten
        t = max(0, min(1, (p[2] + 30) / 16))
        return mix(RACHEN, BERNSTEIN, t * 0.8), BERNSTEIN * t * 0.8
    return ruhig(stufen(p[1], (7, BERNSTEIN), (9.5, GLUT), (12, TANNE)), p), None


def auge(p, n, i):
    if n[1] > 0.5 or i['ty'] == 0 and p[2] < -21:
        return TEICH, None
    return GOLD, GOLD


def zaehne(p, n, i):
    """Lange, ungleiche Spieße mit Lücken."""
    tx, w, h = i['tx'], i['w'], i['h']
    v = i['ty'] if i['kasten'].name == 'oben' else h - 1 - i['ty']
    lang = (h, 0, 0, h - 2, 0, 0)[tx % 6] if i['kasten'].gr[0] == 0 else (h, 0, h - 2, 0, h - 1, 0)[tx % 6]
    if tx == w - 1:
        lang = h
    return (CREME * (1.0 if v < h - 1 else 0.9), None) if v < lang else (None, None)


def kralle(p, n, i):
    return (None, None) if i['tx'] % 2 else (CREME, None)


def kragen(p, n, i):
    """Kiemenblätter am Hals: außen Glut, Rippe und Rand leuchten."""
    b = blattform(i, 2.2, 0.7)
    if b is None:
        return None, None
    v, rand, mitte = b
    if mitte or v < 0.12:
        return BERNSTEIN, BERNSTEIN * 0.9
    return ruhig(mix(GLUT, RACHEN, v), p), GLUT * 0.15


bein = lambda p, n, i: (ruhig(stufen(p[1], (1, TEICH), (8, TANNE), (17, GRUEN)), p), None)
stiel = lambda p, n, i: (ruhig(mix(TANNE, LTAG, (i['ty'] / i['h'])), p), None)
koeder = lambda p, n, i: (mix(GOLD, CREME, korn(p, 3)), mix(GOLD, CREME, korn(p, 3)))
lappen = blatt(rgb('#e88a50'), GLUT, GOLD, GOLD, GOLD, CREME)
flosse = blatt(GRUEN, TEICH, LICHT, LICHT * 0.9, LICHT, LTAG)

BEINE = [('vl', 7.5, -5.0), ('vr', -7.5, -5.0), ('hl', 6, 11.0), ('hr', -6, 11.0)]


def bauen():
    m = Modell('sumpflauerer', 5, 2.6)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 15, 2), 'wurzel')
    m.box('koerper', (-8, 9, -9), (16, 14, 14), haut, rot=(8, 0, 0), pivot=(0, 15, -2), name='brust')
    m.box('koerper', (-6.5, 9.5, 3), (13, 10.6, 12), haut, rot=(-10, 0, 0), pivot=(0, 15, 6), name='huefte')
    m.box('koerper', (-6, 22, -8), (12, 2, 12), moos, rot=(8, 0, 0), pivot=(0, 15, -2), name='moos')
    # Rückenflosse aus drei großen Blättern
    for k, (kz, ky, l) in enumerate(((-5, 23, 12), (2, 22, 11), (9, 19, 8))):
        m.bone(f'rueck{k}', (0, ky, kz), 'koerper', (-50, 0, 0))
        m.box(f'rueck{k}', (0, ky - 1, kz - 3), (0, l, 6), flosse, name='flosse')
    # Kopf: hoch getragen, der Unterkiefer steht vor
    m.bone('kopf', (0, 17, -8), 'koerper')
    m.box('kopf', (-7, 15, -22), (14, 8, 15), kopf, name='kopf')
    m.box('kopf', (-5.5, 15, -28), (11, 5, 7), kopf, name='schnauze')
    m.box('kopf', (-5.5, 11, -27.8), (11, 4, 0), zaehne, name='oben')
    for s in (1, -1):
        m.box('kopf', (s * 5.6 - 1.5, 20, -23), (3, 3, 5), auge, rot=(0, 0, 0), name='auge')
    m.bone('kiefer', (0, 14.5, -10), 'koerper')
    m.box('kiefer', (-6.5, 8.6, -30), (13, 4, 21), kiefer, name='kiefer')
    m.box('kiefer', (-6.5, 12.4, -29.8), (13, 6, 0), zaehne, name='unten')
    for s in (1, -1):
        m.box('kiefer', (s * 6.4, 12.4, -29.8), (0, 5, 12), zaehne, name='unten')
        # Kiemenkragen: liegt an, spreizt sich beim Drohen
        sn = 'l' if s > 0 else 'r'
        for k, (ky, w, l) in enumerate(((19, -58, 13), (14, -96, 11))):
            m.bone(f'kragen{k}_{sn}', (s * 7, ky, -7.5), 'koerper', (0, s * 58, s * w * -1))
            m.box(f'kragen{k}_{sn}', (s * 7 - 3, ky, -7.5), (6, l, 0), kragen, name='kragen')
    m.bone('koeder1', (0, 23, -14), 'kopf', (-14, 0, 0))
    m.box('koeder1', (-0.5, 22.5, -14.5), (1, 12, 1), stiel, name='stiel')
    m.bone('koeder2', (0, 34, -14), 'koeder1', (74, 0, 0))
    m.box('koeder2', (-0.5, 33.6, -14.5), (1, 14, 1), stiel, name='stiel')
    m.bone('koeder3', (0, 47, -14), 'koeder2', (66, 0, 0))
    m.box('koeder3', (-2, 46.6, -16), (4, 4, 4), koeder, name='koeder')
    m.box('koeder3', (0, 49.6, -17), (0, 6, 6), lappen, name='lappen')
    # Schwanz mit breiter Ruderflosse
    m.bone('schwanz1', (0, 14, 13), 'koerper')
    m.box('schwanz1', (-4, 9.5, 13), (8, 8, 11), schwanzhaut, rot=(6, 0, 0), pivot=(0, 14, 13), name='schwanz')
    m.bone('schwanz2', (0, 13, 23), 'schwanz1')
    m.box('schwanz2', (-2.5, 10, 22), (5, 5, 12), schwanzhaut, name='schwanz')
    m.bone('schwanz3', (0, 12.5, 33), 'schwanz2')
    m.box('schwanz3', (0, 12.5, 29), (0, 16, 11), flosse, rot=(-88, 0, 0), pivot=(0, 12.5, 33), name='flosse')
    # Pranken: Oberarm nach außen, Unterarm senkrecht
    for name, bx, bz in BEINE:
        s, v = (1 if bx > 0 else -1), name[0] == 'v'
        ex = bx + s * 4.5
        m.bone('bein_' + name, (bx, 15, bz), 'koerper')
        m.stab('bein_' + name, (bx, 15, bz), (ex, 10, bz + 1), 7 if v else 6, 7, bein, 'arm')
        m.bone('knie_' + name, (ex, 10, bz + 1), 'bein_' + name)
        m.box('knie_' + name, (ex - 2.5, 1, bz - 1.5), (5, 10, 5), bein, name='arm')
        m.box('knie_' + name, (ex - 3.5, 0, bz - 5), (7, 3, 8), bein, name='pranke')
        m.box('knie_' + name, (ex - 3.5, 0.2, bz - 8), (7, 0, 4), kralle, name='kralle')
        m.box('knie_' + name, (ex - 3.5, 0, bz - 6), (7, 3, 0), kralle, rot=(-36, 0, 0), name='kralle')
    animieren(m)
    m.packen()
    m.malen()
    return m


def rampe(t, auf, ab):
    s = max(0.0, min(1, t / auf, (1 - t) / ab))
    return s * s * (3 - 2 * s)


def geduckt(f, schritt=None):
    """Haltung zwischen aufgerichtet (0) und tief kauernd (1): Der Körper sinkt, die Oberarme gehen nach oben, die Pranken
    bleiben am Boden. `f(t)` gibt die Tiefe an, `schritt(name, t)` dreht das Bein um die Hochachse."""
    sp = {'koerper': {'pos': y(lambda t: -7 * f(t))}}
    for n, bx, _ in BEINE:
        s = 1 if bx > 0 else -1
        w = lambda t, n=n: schritt(n, t) if schritt else 0
        sp['bein_' + n] = {'rot': lambda t, s=s, w=w: (0, w(t), -s * 66 * f(t))}
        sp['knie_' + n] = {'rot': lambda t, s=s: (0, 0, s * 66 * f(t))}
    return sp


def animieren(m):
    tau = math.tau
    winken = lambda a: {'koeder1': {'rot': lambda t: (3 * a * math.sin(t * tau), 0, 5 * a * math.sin(t * tau * 2))},
                        'koeder2': {'rot': lambda t: (6 * a * math.sin((t - 0.1) * tau * 2), 0, 7 * a * math.sin((t - 0.08) * tau * 2))},
                        'koeder3': {'rot': lambda t: (12 * a * math.sin((t - 0.2) * tau * 2), 0, 0)}}
    kragen = lambda f: {f'kragen{k}_{q}': {'rot': (lambda t, k=k: (0, -30 * f(t), -14 * f(t))) if q == 'l' else (lambda t, k=k: (0, 30 * f(t), 14 * f(t)))}
                        for k in range(2) for q in 'lr'}
    # Lauern: tief im Wasser, nur der Köder bewegt sich
    m.anim('stehen', 4.0, {**geduckt(lambda t: 1), 'koerper': {'pos': y(lambda t: -7 + 0.25 * math.sin(t * tau)), 'rot': x(lambda t: 3)},
                           'kiefer': {'rot': x(lambda t: 2 + 1.5 * math.sin(t * tau))}, 'schwanz1': {'rot': lambda t: (4, 5 * math.sin(t * tau), 0)},
                           'schwanz2': {'rot': lambda t: (4, 8 * math.sin((t - 0.15) * tau), 0)}, 'schwanz3': {'rot': y(welle(10, -0.3))}, **winken(1)}, bilder=32)

    def gang(name, dauer, hub, schlag, tief, bilder=16):
        ph = {'vl': 0, 'hr': 0.05, 'vr': 0.5, 'hl': 0.55}
        sp = geduckt(lambda t: tief, lambda n, t: (1 if n[1] == 'l' else -1) * hub * math.sin((t + ph[n]) * tau))
        for n, _, _ in BEINE:      # das Bein hebt sich beim Vorschwingen
            alt = sp['bein_' + n]['rot']
            sp['bein_' + n] = {'rot': alt, 'pos': y(lambda t, n=n: 2.2 * max(0, math.cos((t + ph[n]) * tau)))}
        sp['koerper'] = {'pos': y(lambda t: -7 * tief + 0.4 * math.sin(t * tau * 2)), 'rot': y(welle(schlag * 0.4))}
        m.anim(name, dauer, {**sp, 'kopf': {'rot': y(welle(-schlag * 0.3))}, 'kiefer': {'rot': y(welle(-schlag * 0.3))}, 'schwanz1': {'rot': y(welle(schlag, -0.1))},
                             'schwanz2': {'rot': y(welle(schlag * 1.4, -0.25))}, 'schwanz3': {'rot': y(welle(schlag * 1.6, -0.4))}, **winken(1.6)}, bilder=bilder)

    gang('gehen', 1.1, 26, 9, 0.35)
    gang('schwimmen', 1.0, 18, 16, 0.7)
    # Drohen: richtet sich aus dem Wasser auf, reißt das Maul auf, der Kragen spreizt sich
    f = lambda t: rampe(t, 0.3, 0.08)
    m.anim('drohen', 0.9, {**geduckt(lambda t: 1 - f(t)), 'kopf': {'rot': x(lambda t: -30 * f(t))}, 'kiefer': {'rot': x(lambda t: 20 * f(t))},
                           'koerper': {'pos': y(lambda t: -7 * (1 - f(t))), 'rot': x(lambda t: -7 * f(t))}, 'koeder1': {'rot': x(lambda t: -26 * f(t))},
                           **{f'rueck{k}': {'rot': x(lambda t, k=k: 34 * f(t))} for k in range(3)}, **kragen(f),
                           'schwanz1': {'rot': y(welle(12, 0, 2))}, 'schwanz2': {'rot': y(welle(16, -0.1, 2))}}, schleife=False, bilder=22)
    auf = lambda t: math.sin(min(1, t / 0.45) * math.pi)
    m.anim('biss', 0.5, {'kopf': {'rot': x(lambda t: -44 * auf(t) + (8 * math.sin((t - 0.45) / 0.55 * math.pi) if t > 0.45 else 0))},
                         'kiefer': {'rot': x(lambda t: 24 * auf(t))}, 'koerper': {'pos': z(lambda t: -6 * math.sin(t * math.pi)), 'rot': x(lambda t: 6 * math.sin(t * math.pi))},
                         'koeder1': {'rot': x(lambda t: -40 * math.sin(t * math.pi))}, **kragen(lambda t: math.sin(t * math.pi)),
                         **{'bein_v' + q: {'rot': x(lambda t: -50 * math.sin(t * math.pi))} for q in 'lr'}}, schleife=False, bilder=14)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        from PIL import Image
        o = Image.new('RGB', (1320, 1080))
        for i, a in enumerate((dict(az=40, neig=14, anim='gehen'), dict(az=80, neig=8, anim='gehen'), dict(az=0, neig=6, anim='gehen'), dict(az=40, neig=18, anim='stehen'),
                               dict(az=85, neig=6, anim='stehen'), dict(az=40, neig=14, anim='gehen', nacht=True), dict(az=40, neig=10, anim='drohen', t=.55), dict(az=80, neig=8, anim='drohen', t=.55), dict(az=70, neig=8, anim='biss', t=.22))):
            o.paste(m.bild(s=6, groesse=(440, 360), mitte=(0, 18, -2), **a), ((i % 3) * 440, (i // 3) * 360))
        o.save(sys.argv[1])
