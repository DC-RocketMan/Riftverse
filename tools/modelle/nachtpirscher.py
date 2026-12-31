"""Nachtpirscher (M12b-07): Raubtier der Nacht. Eulenaugen, Blattohren und ein Fell wie ein Sternenhimmel.

Vor dem Sprung erlöschen die Sterne (das macht der Renderer), nur die Augen leuchten weiter.
"""
import math

from geo import Modell, korn, mix, rgb, welle, x, y, z
from stil import HORN_H, MAGENTA, NACHT, VIOLETT, blatt, matt, sterne, stufen

SCHWARZ, PFLAUME, FLIEDER = rgb('#1c1436'), rgb('#3b2a68'), rgb('#7c5cae')
MOND = rgb('#c8fff0')
STERN_TAG = rgb('#b48ae0')


def fell(p, n, i):
    c = matt(stufen(p[1], (10, FLIEDER), (13.5, PFLAUME), (21, SCHWARZ)), p)
    if n[1] > -0.5 and sterne(p, 3.0, 0.62):
        return STERN_TAG, (MAGENTA if korn(p, 5) > 0.5 else VIOLETT)
    return c, None


def bein(p, n, i):
    c = matt(stufen(p[1], (1, SCHWARZ), (8, PFLAUME), (16, PFLAUME)), p)
    if abs(n[0]) > 0.5 and p[1] > 5 and sterne(p, 3.2, 0.5, 9):
        return STERN_TAG, VIOLETT
    return c, None


def kopf(p, n, i):
    c = matt(stufen(p[1], (16, FLIEDER), (19, PFLAUME), (24, SCHWARZ)), p)
    # heller Augenkranz wie ein Eulengesicht
    if n[2] < -0.5:
        r = math.hypot((abs(p[0]) - 2.7) * 0.8, p[1] - 21.4)
        if 1.2 < r < 2.4:
            c = matt(mix(FLIEDER, HORN_H, 0.35), p)
    return c, None


def schnauze(p, n, i):
    if n[2] < -0.5 and p[1] > 19.6 and abs(p[0]) < 1.1:
        return NACHT * 0.5, None
    return matt(mix(PFLAUME, FLIEDER, 0.6), p), None


def auge(p, n, i):
    """Schräge Schlitzaugen: außen hoch, innen tief."""
    if n[2] > -0.5:
        return SCHWARZ, None
    aussen = abs(p[0]) > 3.2
    if i['ty'] == 0 and not aussen:
        return SCHWARZ, None
    return MOND, MOND


def maul(p, n, i):
    if n[1] > 0.5:
        return rgb('#8a2a52'), None
    if n[2] < -0.5 and i['ty'] == 0:
        return HORN_H, None
    return matt(FLIEDER * 0.8, p), None


def zahn(p, n, i):
    return (HORN_H * 1.05, None) if (i['tx'] in (0, i['w'] - 1) or (i['tx'] % 2 == 0 and i['ty'] == 0)) else (None, None)


def klaue(p, n, i):
    """Drei leuchtende Krallen."""
    if i['tx'] % 2 == 1:
        return None, None
    return mix(HORN_H, MAGENTA, 0.6), MAGENTA


pfote = lambda p, n, i: (matt(SCHWARZ, p), None)
ohr = blatt(PFLAUME, SCHWARZ, FLIEDER, VIOLETT * 0.8, rgb('#ff9ad8'), FLIEDER)
kamm = blatt(rgb('#4a2a6a'), SCHWARZ, MAGENTA, MAGENTA, rgb('#ff9ad8'), rgb('#a05ab0'))

BEINE = [('vl', 4.4, -10.0), ('vr', -4.4, -10.0), ('hl', 3.8, 12.0), ('hr', -3.8, 12.0)]
KAMM = [(-12, 22.4, 7), (-6.5, 22.4, 9), (-1.5, 19.8, 7), (4, 19.8, 6)]


def bauen():
    m = Modell('nachtpirscher', 4, 2.2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 15, 0), 'wurzel')
    m.box('koerper', (-5, 11, -15), (10, 12, 12), fell, name='brust')
    m.box('koerper', (-4, 12.5, -3), (8, 7.8, 11), fell, name='bauch')
    m.box('koerper', (-4.4, 11.6, 7), (8.8, 9, 8), fell, name='huefte')
    for k, (kz, ky, l) in enumerate(KAMM):
        m.bone(f'kamm{k}', (0, ky, kz), 'koerper', (-58, 0, 0))
        m.box(f'kamm{k}', (0, ky - 1, kz - 2.5), (0, l + 1, 5), kamm, name='kamm')
    m.bone('hals', (0, 18, -13), 'koerper')
    m.stab('hals', (0, 18, -12), (0, 19.8, -20), 7, 8, fell, 'hals')
    m.bone('kopf', (0, 20, -19), 'hals')
    m.box('kopf', (-5, 16.8, -27), (10, 7.4, 8), kopf, name='kopf')
    m.box('kopf', (-2.8, 17.0, -31), (5.6, 3.6, 5), schnauze, name='schnauze')
    m.box('kopf', (-2.5, 15.4, -30.8), (5, 2, 0), zahn, name='zaehne')
    m.box('kopf', (1.2, 20.4, -27.5), (3, 2, 1), auge, name='auge')
    m.box('kopf', (-4.2, 20.4, -27.5), (3, 2, 1), auge, name='auge')
    m.bone('kiefer', (0, 17, -21), 'kopf')
    m.box('kiefer', (-2.4, 15.2, -30.2), (4.8, 1.8, 9), maul, name='kiefer')
    for s, sn in ((1, 'l'), (-1, 'r')):
        m.bone('ohr_' + sn, (s * 4, 23, -21), 'kopf', (-52, 0, s * 24))
        m.box('ohr_' + sn, (s * 4 - 2, 22.4, -21), (4, 9, 0), ohr, name='ohr')
    for name, bx, bz in BEINE:
        v = name[0] == 'v'
        p = [(bx, 16.5, bz), (bx, 9, bz + 1.6), (bx, 3, bz - 0.4)] if v else [(bx, 17, bz - 1), (bx, 9.5, bz - 2.6), (bx, 4.5, bz + 2.4)]
        m.bone('bein_' + name, p[0], 'wurzel')
        m.stab('bein_' + name, p[0], p[1], 4, 5.6 if v else 6.4, bein, 'schenkel')
        m.bone('knie_' + name, p[1], 'bein_' + name)
        m.stab('knie_' + name, p[1], p[2], 3, 3.4, bein, 'bein')
        m.bone('fuss_' + name, p[2], 'knie_' + name)
        fz = p[2][2] - (0 if v else 1.4)
        if not v:
            m.stab('fuss_' + name, p[2], (bx, 1.4, fz), 2.8, 2.8, bein, 'bein')
        m.box('fuss_' + name, (bx - 2.2, 0, fz - 3.2), (4.4, 2.6, 5), pfote, name='pfote')
        m.box('fuss_' + name, (bx - 2.5, 0, fz - 4.8), (5, 0, 2), klaue, name='klaue')
        m.box('fuss_' + name, (bx - 2.5, 0.1, fz - 3.4), (5, 2, 0), klaue, rot=(-24, 0, 0), name='klaue')
    m.bone('schwanz1', (0, 18.5, 14), 'koerper', (-14, 0, 0))
    m.box('schwanz1', (-1.6, 17, 14), (3.2, 3.2, 10), fell, name='schwanz')
    m.bone('schwanz2', (0, 18.6, 23.5), 'schwanz1', (18, 0, 0))
    m.box('schwanz2', (-1.1, 17.4, 23), (2.2, 2.2, 10), fell, name='schwanz')
    m.bone('schwanz3', (0, 18.5, 32.5), 'schwanz2', (14, 0, 0))
    m.box('schwanz3', (0, 18.5, 32), (0, 9, 6), kamm, rot=(-80, 0, 0), pivot=(0, 18.5, 32.5), name='schwanzblatt')
    m.box('schwanz3', (-3, 18.5, 32), (6, 9, 0), kamm, rot=(-80, 0, 0), pivot=(0, 18.5, 32.5), name='schwanzblatt')
    animieren(m)
    m.packen()
    m.malen()
    return m


def rampe(t, auf, ab):
    s = max(0.0, min(1, t / auf, (1 - t) / ab))
    return s * s * (3 - 2 * s)


def kaemme(f):
    return {f'kamm{k}': {'rot': x(lambda t, k=k: f(k, t))} for k in range(len(KAMM))}


def animieren(m):
    tau = math.tau
    m.anim('stehen', 4.0, {
        'koerper': {'gr': lambda t: (1 + 0.012 * math.sin(t * tau * 2), 1 + 0.014 * math.sin(t * tau * 2), 1)},
        'hals': {'rot': x(welle(2, 0.2))}, 'schwanz1': {'rot': y(welle(12))}, 'schwanz2': {'rot': y(welle(18, -0.15))}, 'schwanz3': {'rot': y(welle(20, -0.3))},
        'ohr_l': {'rot': z(lambda t: 18 * math.sin((t - 0.6) / 0.1 * math.pi) if 0.6 < t < 0.7 else 0)},
        'ohr_r': {'rot': z(lambda t: -18 * math.sin((t - 0.25) / 0.1 * math.pi) if 0.25 < t < 0.35 else 0)},
        **kaemme(lambda k, t: 5 * math.sin((t - k * 0.1) * tau))}, bilder=32)

    def gang(name, dauer, hub, knie, tief, nick, phasen, kopf, kamm_auf):
        sp = {'koerper': {'pos': y(lambda t: -tief + 0.35 * math.sin(t * tau * 2)), 'rot': lambda t: (nick * math.sin((t + 0.1) * tau), 2.5 * math.sin(t * tau), 0)},
              'hals': {'rot': x(welle(2.5, 0.2, 2, kopf))}, 'kopf': {'rot': x(lambda t: -kopf * 0.6)},
              'schwanz1': {'rot': lambda t: (0, 10 * math.sin(t * tau), 0)}, 'schwanz2': {'rot': y(welle(16, -0.15))}, 'schwanz3': {'rot': y(welle(18, -0.3))},
              **kaemme(lambda k, t: kamm_auf + 4 * math.sin((t * 2 - k * 0.12) * tau))}
        beuge0 = tief * 5.5
        for n, _, _ in BEINE:
            ph, v = phasen[n], n[0] == 'v'
            b = lambda t, ph=ph: max(0.0, math.cos((t + ph) * tau))
            # geduckt: Oberschenkel nach vorn, Knie eingeknickt, damit die Pfoten am Boden bleiben
            sp['bein_' + n] = {'rot': x(lambda t, ph=ph, v=v: hub * math.sin((t + ph) * tau) + (-beuge0 if v else -beuge0)), 'pos': y(lambda t: -tief * 0.55)}
            sp['knie_' + n] = {'rot': x(lambda t, b=b, v=v: beuge0 * 1.7 + knie * b(t))}
            sp['fuss_' + n] = {'rot': x(lambda t, b=b, v=v: -beuge0 * 0.7 + (knie * 0.5 if v else -knie * 0.2) * b(t))}
        m.anim(name, dauer, sp, bilder=20)

    gang('gehen', 1.4, 20, 30, 0.6, 0.6, {'hl': 0.0, 'vl': 0.25, 'hr': 0.5, 'vr': 0.75}, 8, 0)
    gang('schleichen', 1.9, 17, 26, 2.6, 0.4, {'hl': 0.0, 'vl': 0.25, 'hr': 0.5, 'vr': 0.75}, 16, -12)
    gang('rennen', 0.5, 46, 56, 0.8, 8, {'hl': 0.0, 'hr': 0.1, 'vl': 0.5, 'vr': 0.6}, 6, -14)

    # Fauchen: duckt sich, reißt das Maul auf, Kamm und Ohren stehen ab
    f = lambda t: rampe(t, 0.18, 0.12)
    m.anim('fauchen', 1.1, {
        'koerper': {'pos': y(lambda t: -2.4 * f(t)), 'rot': x(lambda t: 5 * f(t))}, 'hals': {'rot': x(lambda t: 10 * f(t))},
        'kopf': {'rot': lambda t: (-16 * f(t), 0, 2.5 * math.sin(t * tau * 8) * f(t))}, 'kiefer': {'rot': x(lambda t: 30 * f(t))},
        'ohr_l': {'rot': z(lambda t: 40 * f(t))}, 'ohr_r': {'rot': z(lambda t: -40 * f(t))},
        'schwanz1': {'rot': lambda t: (-20 * f(t), 14 * math.sin(t * tau * 3), 0)}, 'schwanz3': {'rot': y(welle(26, 0, 3))},
        **{'bein_' + n: {'rot': x(lambda t: -14 * f(t)), 'pos': y(lambda t: -1.3 * f(t))} for n, _, _ in BEINE},
        **{'knie_' + n: {'rot': x(lambda t: 24 * f(t))} for n, _, _ in BEINE}, **{'fuss_' + n: {'rot': x(lambda t: -10 * f(t))} for n, _, _ in BEINE},
        **kaemme(lambda k, t: 52 * rampe(max(0, t - k * 0.02), 0.16, 0.12))}, schleife=False, bilder=28)
    # Sprung: gestreckt durch die Luft, die Krallen voran
    s = lambda t: math.sin(min(1, t * 1.15) * math.pi)
    m.anim('sprung', 0.8, {
        'koerper': {'rot': x(lambda t: -20 * s(t) + 14 * max(0, t - 0.7) / 0.3)}, 'kiefer': {'rot': x(lambda t: 34 * s(t))}, 'kopf': {'rot': x(lambda t: -8 * s(t))},
        **{'bein_v' + q: {'rot': x(lambda t: -78 * s(t))} for q in 'lr'}, **{'knie_v' + q: {'rot': x(lambda t: 16 * s(t))} for q in 'lr'},
        **{'bein_h' + q: {'rot': x(lambda t: 56 * s(t))} for q in 'lr'}, 'schwanz1': {'rot': x(lambda t: 22 * s(t))}, **kaemme(lambda k, t: -16 * s(t))}, schleife=False, bilder=16)
    m.anim('biss', 0.45, {'hals': {'rot': x(lambda t: 24 * math.sin(t * math.pi))}, 'kiefer': {'rot': x(lambda t: 40 * math.sin(min(1, t * 2) * math.pi))},
                          'bein_vl': {'rot': x(lambda t: -46 * math.sin(t * math.pi))}, 'knie_vl': {'rot': x(lambda t: 20 * math.sin(t * math.pi))}}, schleife=False, bilder=10)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    m.schreiben_teil('auge', 'augen')      # die Augen leuchten auch, wenn die Sterne erlöschen
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('gehen', 'schleichen', 'rennen', 'fauchen', 'sprung'), s=7, mitte=(0, 13, 0), ruhe='stehen')
