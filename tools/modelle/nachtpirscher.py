"""Nachtpirscher (M12b-07): das große Raubtier der Nacht. Schwere Schultern, langer Kopf mit zwei Knochensicheln, Rückensegel.

Vor dem Sprung erlischt seine Leuchtzeichnung (das macht der Renderer), nur die Augen leuchten weiter. Wenige große
Flächen statt vieler Muster: Der Umriss soll Angst machen, nicht die Textur.
"""
import math

from geo import Modell, korn, mix, rgb, welle, x, y, z
from stil import stufen

TIEF, VIOLETT, BEERE, GLUT = rgb('#1b1338'), rgb('#3f2468'), rgb('#7a2c74'), rgb('#d8587a')
LICHT, LTAG, ROSA = rgb('#ff5ad0'), rgb('#c86ab8'), rgb('#ff9ad8')
KNOCHEN_D, KNOCHEN_H = rgb('#4a3c58'), rgb('#dccbc0')
AUGE = rgb('#7affd8')


def ruhig(c, p):
    """Sehr leichtes Korn: große ruhige Flächen."""
    return c * (0.97 + 0.06 * korn(p, 2))


def fell(p, n, i):
    c = ruhig(stufen(p[1], (14, GLUT), (17, BEERE), (21, VIOLETT), (27, TIEF)), p)
    # eine einzige Leuchtlinie von der Schulter bis zum Schwanz
    if abs(n[0]) > 0.5 and abs(p[1] - (24.4 - 0.05 * p[2])) < 0.6:
        return LTAG, LICHT
    return c, None


def schwanz(p, n, i):
    if abs(n[0]) > 0.5 and i['ty'] == i['h'] // 2:
        return LTAG, LICHT
    return ruhig(mix(TIEF, VIOLETT, 0.35), p), None


def kopf(p, n, i):
    if i['kasten'].name == 'schnauze' and n[2] < -0.5:
        # von vorne: dunkler Nasenrücken und zwei schräge Nüstern
        if i['ty'] in (1, 2) and i['tx'] in (1, 4):
            return TIEF * 0.6, None
        return ruhig(mix(TIEF, BEERE, i['ty'] / i['h']), p), None
    if i['kasten'].name == 'schnauze' and n[1] > 0.5:
        return ruhig(mix(VIOLETT, BEERE, max(0, (-p[2] - 34) / 12)), p), None
    return ruhig(stufen(p[1] + 0.35 * (p[2] + 32), (22, GLUT), (24, BEERE), (26.5, VIOLETT), (29.5, TIEF)), p), None


def sichel(p, n, i):
    t = max(0.0, min(1.0, (p[2] + 36) / 22))
    return (mix(KNOCHEN_H, LICHT, 0.75), LICHT) if t > 0.84 else (ruhig(mix(KNOCHEN_H, KNOCHEN_D, 0.5 - 0.4 * t), p), None)


def auge(p, n, i):
    # schräger Schlitz: vorn tief, hinten hoch
    if n[2] > 0.5 or abs(n[1]) > 0.5 or abs(n[0]) > 0.5 and i['ty'] == 0 and p[2] < -33:
        return TIEF, None
    return AUGE, AUGE * 0.7


def maul(p, n, i):
    if n[1] > 0.5:
        return ruhig(rgb('#b0365a'), p), GLUT * 0.25
    return ruhig(mix(BEERE, TIEF, 0.35), p), None


def zahn(p, n, i):
    """Lange Reißzähne außen, kurze dazwischen."""
    tx, w, h = i['tx'], i['w'], i['h']
    v = i['ty'] if i['kasten'].name == 'oben' else h - 1 - i['ty']
    lang = h if tx in (0, w - 1) or i['kasten'].name == 'seite' and tx == 0 else h // 2
    return (KNOCHEN_H * 1.08, None) if v < lang and (tx % 3 == 0 or tx == w - 1) else (None, None)


def bein(p, n, i):
    return ruhig(stufen(p[1], (3, TIEF), (13, VIOLETT), (20, BEERE), (27, VIOLETT)), p), None


def pfote(p, n, i):
    return ruhig(TIEF, p), None


def kralle(p, n, i):
    return (None, None) if i['tx'] % 2 else (mix(KNOCHEN_H, LICHT, 0.35), LICHT * 0.6)


def segel(p, n, i):
    """Haut zwischen einem Strahl vorn und dem Rücken: vorn hoch, nach hinten abfallend."""
    v, u = (i['ty'] + 0.5) / i['h'], (i['tx'] + 0.5) / i['w']
    if n[0] < 0:      # auf der Gegenseite läuft die Textur andersherum
        u = 1 - u
    ober = 0.72 * u ** 1.2
    if v < ober:
        return None, None
    if v < ober + 0.12:
        return ROSA * 0.92, LICHT * 0.9
    return ruhig(mix(GLUT, VIOLETT, v * 1.15), p), None


def faecher(p, n, i):
    v, u = (i['ty'] + 0.5) / i['h'], abs((i['tx'] + 0.5) / i['w'] * 2 - 1)
    if u > min(1, 0.15 + 1.5 * v) * (1 if v < 0.7 else 1 - 2.4 * (v - 0.7)):
        return None, None
    return (ROSA * 0.92, LICHT * 0.9) if v < 0.16 else (ruhig(mix(GLUT, VIOLETT, v * 1.2), p), None)


BEINE = [('vl', 5.4, -11.0), ('vr', -5.4, -11.0), ('hl', 4.2, 14.0), ('hr', -4.2, 14.0)]
KAMM = [(-13, 29, 12, 9), (-4, 27, 13, 10), (6, 26, 9, 9)]


def bauen():
    m = Modell('nachtpirscher', 5, 3)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 21, 0), 'wurzel')
    m.box('koerper', (-6, 14.5, -19), (12, 15, 15), fell, rot=(-5, 0, 0), pivot=(0, 21, -10), name='brust')
    m.box('koerper', (-4, 17, -5), (8, 9.6, 13), fell, name='bauch')
    m.box('koerper', (-4.6, 16, 7), (9.2, 11, 10), fell, rot=(6, 0, 0), pivot=(0, 21, 12), name='huefte')
    for k, (kz, ky, l, w) in enumerate(KAMM):
        m.bone(f'kamm{k}', (0, ky, kz), 'koerper', (-34, 0, 0))
        m.box(f'kamm{k}', (0, ky - 2, kz - 1), (0, l + 1, w), segel, name='segel')
    m.bone('hals', (0, 24, -17), 'koerper')
    m.stab('hals', (0, 23.5, -15), (0, 26, -26), 7, 9, kopf, 'hals')
    m.bone('kopf', (0, 26, -25), 'hals')
    m.box('kopf', (-4, 23, -35), (8, 7, 10), kopf, name='kopf')
    m.stab('kopf', (0, 25.6, -34), (0, 23.4, -45), 6, 4.6, kopf, 'schnauze')
    for s in (1, -1):
        m.box('kopf', (s * 3.9 - 1, 25.6, -35.6), (2, 2, 4), auge, rot=(12, 0, 0), name='auge')
        m.stab('kopf', (s * 2.8, 29.4, -34), (s * 5.8, 35, -23), 3, 3, sichel, 'sichel')
        m.stab('kopf', (s * 5.8, 35, -23), (s * 4.4, 42, -16), 2, 2, sichel, 'sichel')
        m.box('kopf', (s * 2.9, 17.8, -44.4), (0, 4, 8), zahn, rot=(11, 0, 0), pivot=(0, 22, -40), name='seite')
    m.box('kopf', (-3, 17.4, -44.6), (6, 4, 0), zahn, name='oben')
    m.bone('kiefer', (0, 23, -29), 'kopf')
    m.stab('kiefer', (0, 21.6, -28), (0, 19.0, -43), 5, 2.4, maul, 'kiefer')
    m.box('kiefer', (-2.5, 19.4, -42.6), (5, 3, 0), zahn, name='unten')
    for name, bx, bz in BEINE:
        v = name[0] == 'v'
        p = [(bx, 25, bz), (bx, 14, bz + 3.4), (bx, 3, bz - 0.4)] if v else [(bx, 24, bz - 1), (bx, 14, bz - 5), (bx, 7, bz + 3)]
        m.bone('bein_' + name, p[0], 'wurzel')
        m.stab('bein_' + name, p[0], p[1], 5, 8 if v else 9, bein, 'schenkel')
        m.bone('knie_' + name, p[1], 'bein_' + name)
        m.stab('knie_' + name, p[1], p[2], 4, 4.4, bein, 'bein')
        m.bone('fuss_' + name, p[2], 'knie_' + name)
        fz = bz - 0.6 if v else bz + 0.8
        if not v:
            m.stab('fuss_' + name, p[2], (bx, 1.6, fz), 3, 3.2, bein, 'bein')
        m.box('fuss_' + name, (bx - 3, 0, fz - 4), (6, 3, 7), pfote, name='pfote')
        m.box('fuss_' + name, (bx - 2.5, 0.2, fz - 7), (5, 0, 4), kralle, name='kralle')
        m.box('fuss_' + name, (bx - 2.5, 0, fz - 5), (5, 3, 0), kralle, rot=(-40, 0, 0), name='kralle')
    m.bone('schwanz1', (0, 24, 16), 'koerper', (-16, 0, 0))
    m.box('schwanz1', (-2, 22, 15), (4, 4, 14), schwanz, name='schwanz')
    m.bone('schwanz2', (0, 24, 28), 'schwanz1', (22, 0, 0))
    m.box('schwanz2', (-1.5, 22.5, 27), (3, 3, 14), schwanz, name='schwanz')
    m.bone('schwanz3', (0, 24, 40), 'schwanz2', (8, 0, 0))
    m.box('schwanz3', (0, 23, 35), (0, 16, 10), faecher, rot=(-80, 0, 0), pivot=(0, 24, 40), name='faecher')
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
        'schwanz1': {'rot': lambda t: (-20 * f(t), 14 * math.sin(t * tau * 3), 0)}, 'schwanz3': {'rot': y(welle(26, 0, 3))},
        **{'bein_' + n: {'rot': x(lambda t: -14 * f(t)), 'pos': y(lambda t: -1.3 * f(t))} for n, _, _ in BEINE},
        **{'knie_' + n: {'rot': x(lambda t: 24 * f(t))} for n, _, _ in BEINE}, **{'fuss_' + n: {'rot': x(lambda t: -10 * f(t))} for n, _, _ in BEINE},
        **kaemme(lambda k, t: 26 * rampe(max(0, t - k * 0.02), 0.16, 0.12))}, schleife=False, bilder=28)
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
        m.tafel(sys.argv[1], ('gehen', 'schleichen', 'rennen', 'fauchen', 'sprung'), s=5.6, mitte=(0, 20, -2), ruhe='stehen')
