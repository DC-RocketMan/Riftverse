"""Sumpflauerer (M12b-09): liegt wie eine bewachsene Insel im Leuchtsumpf. Nur der Leuchtköder verrät ihn."""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import CREME, GOLD, KORALLE, MINT, NACHT, TAGLINIE, TUERKIS, blatt, matt, sterne, stufen

SCHLAMM, OLIV, MOOS, HELL = rgb('#2e3626'), rgb('#56663a'), rgb('#3f7a42'), rgb('#6aa850')
BAUCH = rgb('#b8a870')
RACHEN = rgb('#a83a5a')


def haut(p, n, i):
    c = stufen(p[1] + 2.4 * (rausch(p, 5, 3) - 0.5), (1, BAUCH), (4, OLIV), (8, SCHLAMM))
    if n[1] > 0.5 and rausch((p[0], 0, p[2]), 4, 8) > 0.55:
        c = mix(c, MOOS, 0.7)
    if n[1] > -0.5 and p[1] > 3 and sterne(p, 4.0, 0.45, 4):
        return TAGLINIE, TUERKIS * 0.8
    return matt(c, p), None


def moos(p, n, i):
    c = mix(MOOS, HELL, rausch(p, 3, 5)) * (0.9 + 0.2 * korn(p, 4))
    if n[1] > 0.5 and korn(p, 9) > 0.955:
        return rgb('#ff9ad8'), rgb('#ff9ad8') * 0.7
    return c, None


def schilf(p, n, i):
    """Leuchtschilf auf dem Rücken: Tarnung."""
    if i['tx'] % 3 != 1:
        return None, None
    lang = i['h'] - (i['tx'] * 7) % 5
    v = i['h'] - i['ty']
    if v > lang:
        return None, None
    return (TAGLINIE, TUERKIS) if v > lang - 2 else (matt(mix(MOOS, HELL, v / lang), p), None)


def oberkiefer(p, n, i):
    if n[1] < -0.5:
        return matt(RACHEN, p), None
    if p[1] < 4.2:      # helle Lippe
        return matt(mix(BAUCH, OLIV, 0.3), p), None
    return haut(p, n, i)


def unterkiefer(p, n, i):
    if n[1] > 0.5:
        return matt(RACHEN * 0.9, p), None
    return matt(mix(BAUCH, OLIV, 0.25), p), None


def zaehne(p, n, i):
    # lange und kurze Zähne im Wechsel, nach unten oder oben spitz
    k = i['tx'] % 3
    hoch = i['h'] if i['tx'] % 6 < 3 else i['h'] - 1
    ty = i['ty'] if i['kasten'].name == 'oben' else i['h'] - 1 - i['ty']
    if k == 2 or ty >= hoch or (k == 1 and ty >= hoch - 1):
        return None, None
    return CREME, None


def auge(p, n, i):
    if n[1] > 0.5 or n[1] < -0.5:
        return SCHLAMM, None
    if i['tx'] in (1, 2) and i['ty'] in (1, 2) and (i['tx'] == 1 or n[2] < -0.5) and i['ty'] == 1:
        return NACHT * 0.4, None
    return (GOLD, GOLD * 0.8) if i['ty'] > 0 else (SCHLAMM, None)


stiel = lambda p, n, i: (matt(mix(SCHLAMM, TAGLINIE, (p[1] - 10) / 12), p), None)
koeder = lambda p, n, i: (mix(GOLD, CREME, korn(p, 3)), mix(GOLD, CREME, korn(p, 3)))
lappen = blatt(rgb('#e88a50'), KORALLE, GOLD, GOLD, GOLD, CREME)
flosse = blatt(OLIV, SCHLAMM, TUERKIS, TUERKIS * 0.8, MINT, TAGLINIE)
bein = lambda p, n, i: (matt(stufen(p[1], (0, SCHLAMM), (5, OLIV)), p), None)


def bauen():
    m = Modell('sumpflauerer', 4.5, 2.2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 5, 4), 'wurzel')
    m.box('koerper', (-8, 1.5, -6), (16, 8, 19), haut, name='rumpf')
    m.box('koerper', (-6.5, 9, -4), (13, 2, 14), moos, name='moos')
    for px, pz, h in ((-3, -1, 9), (3.5, 4, 8)):
        for w in (45, -45):
            m.box('koerper', (px - 3, 10.6, pz), (6, h, 0), schilf, rot=(0, w, 0), pivot=(px, 10.6, pz), name='schilf')
    # Riesiger flacher Kopf
    m.bone('kopf', (0, 5, -6), 'koerper')
    m.box('kopf', (-9, 3.5, -20), (18, 5.5, 14), oberkiefer, name='kopf')
    m.box('kopf', (-9, 1.2, -19.9), (18, 3, 0), zaehne, name='oben')
    m.paar('kopf', (8.9, 1.2, -20), (0, 3, 12), zaehne)
    m.paar('kopf', (4, 7.6, -14), (4, 4, 4), auge)
    m.bone('koeder1', (0, 9, -10), 'kopf', (-20, 0, 0))
    m.box('koeder1', (-0.5, 8.6, -10.5), (1, 11, 1), stiel, name='stiel')
    m.bone('koeder2', (0, 19.2, -10), 'koeder1', (72, 0, 0))
    m.box('koeder2', (-0.5, 19, -10.5), (1, 9, 1), stiel, name='stiel')
    m.bone('koeder3', (0, 27.6, -10), 'koeder2', (60, 0, 0))
    m.box('koeder3', (-1.5, 27.4, -11.5), (3, 3, 3), koeder, name='koeder')
    m.box('koeder3', (0, 29.4, -12.5), (0, 5, 5), lappen, name='lappen')
    m.bone('kiefer', (0, 3, -7), 'koerper')
    m.box('kiefer', (-8.4, 0.4, -19.4), (16.8, 2.6, 13), unterkiefer, name='kiefer')
    m.box('kiefer', (-8, 2.8, -18.6), (16, 2, 0), zaehne, name='unten')
    # Schwanz mit Flosse
    m.bone('schwanz1', (0, 5, 12), 'koerper')
    m.box('schwanz1', (-5, 2, 12), (10, 6, 9), haut, name='schwanz')
    m.bone('schwanz2', (0, 5, 20.5), 'schwanz1')
    m.box('schwanz2', (-3, 2.6, 20), (6, 4, 10), haut, name='schwanz')
    m.bone('schwanz3', (0, 5, 29.5), 'schwanz2')
    m.box('schwanz3', (0, 4.6, 27), (0, 12, 9), flosse, rot=(-84, 0, 0), pivot=(0, 4.6, 29), name='flosse')
    for name, bx, bz in (('vl', 8, -2), ('vr', -8, -2), ('hl', 7.4, 9), ('hr', -7.4, 9)):
        s = 1 if bx > 0 else -1
        m.bone('bein_' + name, (bx, 4.5, bz), 'koerper')
        m.box('bein_' + name, (bx - 1 if s > 0 else bx - 4, 2, bz - 2), (5, 4, 4), bein, name='bein')
        m.box('bein_' + name, (bx + s * 3.4 - 2, 0, bz - 3.6), (4, 3, 6), bein, name='fuss')
        m.box('bein_' + name, (bx + s * 3.4 - 3, 0.2, bz - 6), (6, 0, 4), lambda p, n, i: (matt(HELL, p), None) if (i['tx'] % 2 == 0 or i['ty'] > 1) else (None, None), name='schwimmhaut')
    animieren(m)
    m.packen()
    m.malen()
    return m


def rampe(t, auf, ab):
    s = max(0.0, min(1, t / auf, (1 - t) / ab))
    return s * s * (3 - 2 * s)


def animieren(m):
    tau = math.tau
    winken = lambda a: {'koeder1': {'rot': lambda t: (3 * a * math.sin(t * tau), 0, 5 * a * math.sin(t * tau * 2))},
                        'koeder2': {'rot': lambda t: (6 * a * math.sin((t - 0.1) * tau * 2), 0, 7 * a * math.sin((t - 0.08) * tau * 2))},
                        'koeder3': {'rot': lambda t: (12 * a * math.sin((t - 0.2) * tau * 2), 0, 0)}}
    m.anim('stehen', 4.0, {'koerper': {'gr': lambda t: (1 + 0.01 * math.sin(t * tau), 1 + 0.02 * math.sin(t * tau), 1)},
                           'kiefer': {'rot': x(lambda t: 1.5 + 1.5 * math.sin(t * tau))}, 'schwanz1': {'rot': y(welle(5))}, 'schwanz2': {'rot': y(welle(8, -0.15))},
                           'schwanz3': {'rot': y(welle(10, -0.3))}, **winken(1)}, bilder=32)

    def gang(name, dauer, hub, schlag, bilder=16):
        sp = {'koerper': {'rot': y(welle(schlag * 0.4)), 'pos': y(welle(0.3, 0, 2))}, 'kopf': {'rot': y(welle(-schlag * 0.3))},
              'schwanz1': {'rot': y(welle(schlag, -0.1))}, 'schwanz2': {'rot': y(welle(schlag * 1.4, -0.25))}, 'schwanz3': {'rot': y(welle(schlag * 1.6, -0.4))}, **winken(1.6)}
        for n, ph in (('vl', 0), ('hr', 0.05), ('vr', 0.5), ('hl', 0.55)):
            s = 1 if n[1] == 'l' else -1
            sp['bein_' + n] = {'rot': lambda t, ph=ph, s=s: (0, s * hub * math.sin((t + ph) * tau), s * 0.5 * hub * max(0, math.cos((t + ph) * tau)))}
        m.anim(name, dauer, sp, bilder=bilder)

    gang('gehen', 1.3, 26, 9)
    gang('schwimmen', 1.0, 14, 16)
    # Drohen: Kopf hoch, Maul auf, der Köder blinkt vor dem Rachen
    f = lambda t: rampe(t, 0.25, 0.1)
    m.anim('drohen', 0.9, {'kopf': {'rot': x(lambda t: -26 * f(t))}, 'kiefer': {'rot': x(lambda t: 14 * f(t))}, 'koerper': {'rot': x(lambda t: -5 * f(t))},
                           'koeder1': {'rot': x(lambda t: -24 * f(t))}, 'schwanz1': {'rot': y(welle(12, 0, 3))}, 'schwanz2': {'rot': y(welle(16, -0.1, 3))}}, schleife=False, bilder=20)
    m.anim('biss', 0.5, {'kopf': {'rot': x(lambda t: -40 * math.sin(min(1, t / 0.4) * math.pi) + (6 * math.sin((t - 0.4) / 0.6 * math.pi) if t > 0.4 else 0))},
                         'kiefer': {'rot': x(lambda t: 18 * math.sin(min(1, t / 0.4) * math.pi))},
                         'koerper': {'pos': z(lambda t: -5 * math.sin(t * math.pi))}, 'koeder1': {'rot': x(lambda t: -36 * math.sin(t * math.pi))}}, schleife=False, bilder=14)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('gehen', 'drohen', 'biss'), s=7.4, mitte=(0, 11, 2), ruhe='stehen')
