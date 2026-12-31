"""Lumbok (M12b-05): großer, glatthäutiger Grasfresser mit hohen Schultern und einem Mantel aus lebenden Blättern.

Der Mantel liegt in Ruhe an den Flanken an. Droht der Lumbok, stellt er ihn auf und wirkt doppelt so groß.
Der Lumbok legt den Stil der Lumora-Tiere fest (docs/lumora_tiere_stil.md): wenige klare Kästen, starker Umriss.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z

NACHT, TINTE, PETROL = rgb('#23152f'), rgb('#3b2752'), rgb('#2f7480')
KORALLE, PFIRSICH, CREME = rgb('#c9584f'), rgb('#eda070'), rgb('#f7d9a8')
TAGLINIE = rgb('#58aaa0')   # so sehen die Leuchtlinien am Tag aus
MINT, TUERKIS, GOLD = rgb('#9dffe0'), rgb('#38f0d8'), rgb('#ffc24a')
BLATT_D, BLATT, BLATT_R = rgb('#123c46'), rgb('#1f8a7a'), rgb('#e0567e')
HORN_D, HORN_H = rgb('#3a2f48'), rgb('#d8c4b8')


def haut(p, n, i, h0=18.0, muster=True):
    h = (p[1] - h0 + 0.10 * (p[2] + 6)) / 16
    c = PFIRSICH if h < 0.10 else KORALLE if h < 0.24 else mix(PETROL, TINTE, (h - 0.45) / 0.35)
    c = c * (0.94 + 0.12 * korn(p, 2))
    if muster and abs(n[0]) > 0.5:
        linie = 27.5 - 0.12 * (p[2] + 5) + 1.6 * math.sin((p[2] + 4) * 0.27)
        if abs(p[1] - linie) < 0.5 or (abs(p[1] - linie + 3) < 1.0 and math.floor(p[2]) % 6 in (0, 1)):
            return TAGLINIE, TUERKIS * 0.9
    return c, None


def halshaut(p, n, i):
    c, _ = haut((p[0], p[1] - 0.35 * (-p[2] - 18), p[2]), n, i, 20, False)
    if abs(n[0]) > 0.5 and abs(p[1] - 31.5 - 0.3 * (-p[2] - 18)) < 0.55: return TAGLINIE, TUERKIS * 0.9
    return c, None


def kopfhaut(p, n, i):
    m = 34 + 0.6 * (p[2] + 37)
    if abs(n[0]) > 0.5 and p[2] < -40.5 and abs(p[1] - m) < 0.6: return TAGLINIE, TUERKIS * 0.9
    c = TINTE if p[1] > m + 0.5 else mix(PETROL, TINTE, 0.2) if p[1] > m - 3 else KORALLE * 0.8
    if n[2] < -0.5 and p[2] < -46: 
        c = KORALLE * 0.7
        if 1 < abs(p[0]) < 2.2 and 28.2 < p[1] < 30: c = NACHT * 0.6
    return c * (0.94 + 0.12 * korn(p, 2)), None


def maske(p, n, i):
    """Knochiger Stirnschild: glatt, elfenbein bis violett, mit einer leuchtenden Mittelrinne."""
    c = mix(HORN_H, HORN_D, 0.15 + 0.55 * rausch(p, 4, 3) + abs(p[0]) * 0.05) * (0.95 + 0.1 * korn(p, 2))
    if abs(p[0]) < 0.6 and n[1] > 0.2:
        return mix(HORN_D, TAGLINIE, 0.6), TUERKIS * 0.6
    return c, None


def maul(p, n, i):
    c = mix(KORALLE, NACHT, 0.35 + 0.4 * rausch(p, 3, 4)) * (0.94 + 0.12 * korn(p, 2))
    return c, None


def horn(p, n, i):
    # von der Wurzel (dunkel) zur Spitze (leuchtend), mit Wachstumsringen
    t = max(0.0, min(1.0, (p[1] - 35) / 19))
    ring = 0.82 if math.floor(p[1] * 0.9 + p[2] * 0.5) % 3 == 0 else 1.0
    c = mix(HORN_D, HORN_H, t * 1.3) * ring
    if t > 0.72:
        s = (t - 0.72) / 0.28
        return mix(c, TUERKIS, s), TUERKIS * (0.25 + 0.7 * s)
    return c, None


def auge(p, n, i):
    if abs(n[0]) < 0.5:
        return NACHT, None
    tx, ty, w, h = i['tx'], i['ty'], i['w'], i['h']
    if tx in (0, w - 1) and ty == h - 1:      # nach unten schmaler
        return NACHT * 0.8, None
    if tx in (1, 2) and ty == 1:      # waagerechte Pupille wie bei einer Ziege
        return NACHT * 0.35, None
    return mix(rgb('#e07a2a'), GOLD, 1 - ty / h), GOLD * 0.75


def kehlsack(p, n, i):
    """Durchscheinender Kehlsack, von innen beleuchtet."""
    v = rausch(p, 2.6, 41)
    c = mix(PFIRSICH, GOLD, v)
    if abs(v - 0.5) < 0.07:
        return KORALLE, KORALLE * 0.4
    return c, mix(PFIRSICH, GOLD, v) * (0.35 + 0.45 * v)


def bein(p, n, i):
    c = mix(NACHT, PETROL, (p[1] - 1) / 18) * (0.94 + 0.12 * korn(p, 2))
    if abs(p[1] - 4.8) < 0.55: return TAGLINIE, TUERKIS * 0.9
    if n[0] * p[0] > 0.3 and i['kasten'].name == 'schenkel':
        m0 = (22.0, -12) if p[2] < 0 else (20.5, 11.0)
        r = math.hypot(p[1] - m0[0], p[2] - m0[1])
        if abs(r - 2.7) < 0.55: return TAGLINIE, TUERKIS * 0.9
    return c, None


def zehe(p, n, i):
    return mix(HORN_D * 0.7, HORN_H, 0.15 + 0.12 * p[1]) * (0.92 + 0.16 * korn(p, 3)), None


def blatt(p, n, i):
    w, h = i['w'], i['h']; v = (i['ty'] + .5) / h; u = (i['tx'] + .5) / w * 2 - 1
    halb = min(1.0, 0.2 + 1.6 * v ** 0.8) * (1 if v < 0.6 else 1 - 1.1 * (v - 0.6))
    if abs(u) > halb: return None, None
    if abs(u) < 1.0 / w: return TAGLINIE, TUERKIS * 0.95
    if v < 0.14: return MINT, MINT * 0.8
    r = abs(u) / halb
    return mix(mix(BLATT, BLATT_D, v * 1.1), BLATT_R, (r - 0.6) * 0.9 + (0.4 - v) * 0.7) * (0.95 + 0.1 * korn(p, 2)), None


def laterne(p, n, i):
    k = korn(p, 3)
    return mix(rgb('#d8743a'), GOLD, 0.3 + 0.7 * k), GOLD * (0.65 + 0.3 * k)


def bartel(p, n, i):
    s = max(0.0, min(1.0, (25 - p[1]) / 9))
    return mix(KORALLE, TUERKIS, s), (TUERKIS * s if s > 0.45 else None)


def schwanzhaut(p, n, i):
    return mix(TINTE, PETROL, (p[2] - 14) / 14) * (0.94 + 0.12 * korn(p, 2)), None


# Mantel: (z, Ansatzhöhe, Breite, Länge, Abstand von der Mitte) von vorn nach hinten und die Ruhelage der Blätter (Neigung nach außen in Grad)
MANTEL = [(-13, 35.4, 11, 14, 7.8), (-7, 35.2, 13, 17, 7.8), (-1, 32.6, 13, 15, 5.8), (6, 33.2, 11, 13, 5.6), (12, 33.4, 9, 11, 5.2)]
RUHE = [142, 146, 146, 144, 138]
BEINE = [('vl', 6.6, -13.0), ('vr', -6.6, -13.0), ('hl', 5.4, 12.0), ('hr', -5.4, 12.0)]


def bauen():
    m = Modell('lumbok', 5, 3.6)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 26, 0), 'wurzel')
    m.box('koerper', (-6, 19, -7), (12, 13, 23), haut, rot=(-5, 0, 0), pivot=(0, 25, -7), name='rumpf')
    m.box('koerper', (-7.5, 18.5, -20), (15, 18, 15), haut, name='rumpf')
    m.box('koerper', (-4.5, 35.5, -18), (9, 3, 13), haut, name='rumpf')
    m.bone('hals', (0, 31, -19), 'koerper')
    m.stab('hals', (0, 30, -18), (0, 33.6, -33), 8, 10, halshaut, 'hals')
    m.bone('kehle', (0, 27.5, -23), 'hals')
    m.stab('kehle', (0, 24.6, -20.5), (0, 26.8, -28), 5, 3, kehlsack, 'kehlsack')
    m.bone('kopf', (0, 34, -33), 'hals')
    m.box('kopf', (-4.5, 30, -41), (9, 9, 9), kopfhaut, rot=(12, 0, 0), pivot=(0, 34, -33), name='kopf')
    m.stab('kopf', (0, 33, -39), (0, 28.0, -49), 6, 6, kopfhaut, 'kopf')
    m.stab('kopf', (0, 41.2, -32.5), (0, 33.6, -46.5), 5, 2, maske, 'schild')
    m.paar('kopf', (3.9, 33.0, -40), (1, 3, 4), auge, rot=(12, 0, 0), pivot=(3.9, 34, -33))
    m.bone('kiefer', (0, 30.6, -37), 'kopf')
    m.stab('kiefer', (0, 28.6, -37), (0, 24.8, -46.5), 4, 2, maul, 'kiefer')
    for s, sn in ((1, 'l'), (-1, 'r')):
        m.stab('kiefer', (s * 1.8, 25, -45.5), (s * 2.6, 17.5, -45.2), 1, 1, bartel, 'bartel')
        b = [((2.8, 38, -35), 3), ((8.0, 44.5, -29), 3), ((11.4, 49.6, -29.4), 2), ((11.4, 55.4, -34), 1)]
        for (a, d), (e, _) in zip(b, b[1:]):
            m.stab('kopf', (s * a[0], a[1], a[2]), (s * e[0], e[1], e[2]), d, d, horn, 'horn', ueber=0.5)
        m.bone('ohr_' + sn, (s * 3.8, 36.5, -33), 'kopf')
        m.stab('ohr_' + sn, (s * 4, 36, -33), (s * 10, 34.4, -28), 3, 1, haut, 'ohr')
    for k, (pz, py, w, l, ab) in enumerate(MANTEL):
        for s, sn in ((1, 'l'), (-1, 'r')):
            b = f'blatt{k}_{sn}'
            m.bone(b, (s * ab, py, pz), 'koerper', (0, 0, s * RUHE[k]))
            m.box(b, (s * ab, py - 1, pz - w / 2), (0, l, w), blatt, rot=(-34, 0, 0), pivot=(s * ab, py, pz), name='blatt')
    for name, bx, bz in BEINE:
        v = name[0] == 'v'
        p = [(bx, 27, bz), (bx, 15.5, bz + 1.5), (bx, 5.5, bz)] if v else [(bx, 25, bz), (bx, 15, bz - 3), (bx, 7, bz + 3)]
        m.bone('bein_' + name, p[0], 'wurzel')
        m.stab('bein_' + name, p[0], p[1], 5, 8, bein, 'schenkel')
        m.bone('knie_' + name, p[1], 'bein_' + name)
        m.stab('knie_' + name, p[1], p[2], 4, 4, bein, 'bein')
        m.bone('fuss_' + name, p[2], 'knie_' + name)
        fz = bz if v else bz + 1.6
        m.stab('fuss_' + name, p[2], (bx, 1.5, fz), 3.4, 3.4, bein, 'bein')
        m.box('fuss_' + name, (bx - 2.5, 0, fz - 4), (5, 2, 7), zehe, name='zehe')
    m.bone('schwanz1', (0, 26, 15), 'koerper')
    m.stab('schwanz1', (0, 27, 14), (0, 21, 25), 4, 4, schwanzhaut, 'schwanz')
    m.bone('schwanz2', (0, 21, 25), 'schwanz1')
    m.stab('schwanz2', (0, 21, 24.6), (0, 15.6, 35), 2, 2, schwanzhaut, 'schwanz')
    m.bone('quaste', (0, 15, 36), 'schwanz2')
    m.box('quaste', (-1.5, 12.8, 34.5), (3, 3, 3), laterne, name='laterne')
    m.box('quaste', (0, 12.5, 37), (0, 9, 7), blatt, rot=(-100, 0, 0), pivot=(0, 14, 38), name='blatt')
    animieren(m)
    m.packen()
    m.malen()
    return m


def mantel(f):
    """Bewegt alle Blätter: f(k, t) → Aufrichtung in Grad (positiv = nach oben)."""
    sp = {}
    for k in range(len(MANTEL)):
        sp[f'blatt{k}_l'] = {'rot': z(lambda t, k=k: -f(k, t))}
        sp[f'blatt{k}_r'] = {'rot': z(lambda t, k=k: f(k, t))}
    return sp


def rampe(t, auf, ab):
    s = max(0.0, min(1, t / auf, (1 - t) / ab))
    return s * s * (3 - 2 * s)


def animieren(m):
    tau = math.tau
    # Stehen: atmen, der Mantel wogt von vorn nach hinten, der Kehlsack pulst
    m.anim('stehen', 4.0, {
        'koerper': {'gr': lambda t: (1 + 0.014 * math.sin(t * tau * 2), 1 + 0.012 * math.sin(t * tau * 2), 1)},
        'hals': {'rot': x(welle(2.4, 0.2, 1, 7))},
        'kehle': {'gr': lambda t: (1 + 0.10 * math.sin(t * tau * 2), 1 + 0.12 * math.sin(t * tau * 2), 1)},
        'ohr_l': {'rot': z(lambda t: 5 * math.sin(t * tau) + (18 * math.sin((t - 0.6) / 0.12 * math.pi) if 0.6 < t < 0.72 else 0))},
        'ohr_r': {'rot': z(lambda t: -5 * math.sin(t * tau) - (18 * math.sin((t - 0.3) / 0.12 * math.pi) if 0.3 < t < 0.42 else 0))},
        'schwanz1': {'rot': y(welle(8))}, 'schwanz2': {'rot': y(welle(13, -0.15))}, 'quaste': {'rot': y(welle(16, -0.3))},
        **mantel(lambda k, t: 4 * math.sin((t - k * 0.09) * tau))}, bilder=32)

    def gang(name, dauer, hub, knie, wippen, phasen, auf, nick):
        sp = {'koerper': {'pos': y(lambda t: wippen * math.sin(t * tau * 2)), 'rot': lambda t: (nick * math.sin((t + 0.1) * tau), 0, 1.5 * math.sin(t * tau))},
              'hals': {'rot': x(welle(3.4, 0.2, 2, 6 if auf < 30 else 22))},
              'ohr_l': {'rot': z(welle(7, 0.1, 2))}, 'ohr_r': {'rot': z(welle(-7, 0.1, 2))},
              'schwanz1': {'rot': lambda t: (10 if auf > 30 else 0, 11 * math.sin(t * tau), 0)}, 'schwanz2': {'rot': y(welle(15, -0.15))},
              'quaste': {'rot': y(welle(16, -0.3))},
              **mantel(lambda k, t: auf + 5 * math.sin((t * 2 - k * 0.12) * tau))}
        for n, _, _ in BEINE:
            ph, v = phasen[n], n[0] == 'v'
            sp['bein_' + n] = {'rot': x(welle(hub, ph))}
            beuge = lambda t, ph=ph: max(0.0, math.cos((t + ph) * tau))
            # vorn knickt das Karpalgelenk nach hinten, hinten faltet sich das Sprunggelenk
            sp['knie_' + n] = {'rot': x(lambda t, b=beuge, v=v: (knie if v else knie * 0.7) * b(t))}
            sp['fuss_' + n] = {'rot': x(lambda t, b=beuge, v=v: (knie * 0.7 if v else -knie * 0.2) * b(t))}
        m.anim(name, dauer, sp, bilder=20)

    gang('gehen', 1.5, 19, 34, 0.5, {'hl': 0.0, 'vl': 0.25, 'hr': 0.5, 'vr': 0.75}, 4, 0.8)
    gang('rennen', 0.6, 40, 58, 2.0, {'hl': 0.0, 'hr': 0.12, 'vl': 0.5, 'vr': 0.62}, 95, 5)

    # Fressen: der lange Hals senkt sich bis ins Gras
    m.anim('fressen', 3.0, {'hals': {'rot': x(lambda t: 50 * rampe(t, 0.2, 0.18))}, 'kopf': {'rot': x(lambda t: 2 * rampe(t, 0.2, 0.18))},
                            'koerper': {'rot': x(lambda t: 4 * rampe(t, 0.2, 0.18))},
                            'kiefer': {'rot': x(lambda t: (7 + 7 * math.sin(t * tau * 7)) if 0.15 < t < 0.9 else 0)},
                            'schwanz1': {'rot': y(welle(10))}, 'quaste': {'rot': y(welle(16, -0.2))},
                            **mantel(lambda k, t: 3 * math.sin((t * 2 - k * 0.09) * tau))}, schleife=False, bilder=36)

    # Drohen: der Mantel fährt von vorn nach hinten hoch und zittert, die Hörner zeigen nach vorn, ein Vorderbein scharrt
    m.anim('drohen', 1.2, {'hals': {'rot': x(lambda t: 26 * rampe(t, 0.2, 0.1))}, 'kopf': {'rot': x(lambda t: 22 * rampe(t, 0.2, 0.1))},
                           'koerper': {'rot': x(lambda t: 5 * rampe(t, 0.2, 0.1))},
                           'kehle': {'gr': lambda t: (1 + 0.5 * rampe(t, 0.2, 0.1), 1 + 0.5 * rampe(t, 0.2, 0.1), 1)},
                           'bein_vl': {'rot': x(lambda t: 24 * math.sin(t * tau * 3))},
                           'knie_vl': {'rot': x(lambda t: 34 * max(0, math.cos(t * tau * 3)))},
                           'ohr_l': {'rot': z(lambda t: -20)}, 'ohr_r': {'rot': z(lambda t: 20)},
                           'schwanz1': {'rot': x(lambda t: -34 * rampe(t, 0.2, 0.1))},
                           **mantel(lambda k, t: (RUHE[k] - 20) * rampe(max(0, t - k * 0.02), 0.16, 0.1) + 2.5 * math.sin(t * tau * 9 + k))},
           schleife=False, bilder=36)
    m.anim('stoss', 0.5, {'hals': {'rot': x(lambda t: 30 * math.sin(min(1, t * 2.2) * math.pi / 2) - 62 * max(0, t - 0.4) * (1 - t) * 4)},
                          'kopf': {'rot': x(lambda t: 20 * math.sin(min(1, t * 2.2) * math.pi / 2) - 20 * max(0, (t - 0.55) / 0.45))},
                          'koerper': {'pos': z(lambda t: -4 * math.sin(t * math.pi))},
                          **mantel(lambda k, t: 95 * math.sin(t * math.pi))}, schleife=False, bilder=12)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('gehen', 'fressen', 'drohen'), s=5.6, mitte=(0, 27, -6))
