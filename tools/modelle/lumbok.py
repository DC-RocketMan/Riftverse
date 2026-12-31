"""Lumbok (M12b-05): großer, glatthäutiger Grasfresser mit hohen Schultern und einem Mantel aus lebenden Blättern.

Der Mantel liegt in Ruhe an den Flanken an. Droht der Lumbok, stellt er ihn auf und wirkt doppelt so groß.
Der Lumbok legt den Stil der Lumora-Tiere fest (docs/lumora_tiere_stil.md).
"""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z

NACHT, TINTE, PETROL = rgb('#23152f'), rgb('#3b2752'), rgb('#2f7480')
KORALLE, PFIRSICH, CREME = rgb('#c9584f'), rgb('#eda070'), rgb('#f7d9a8')
TAGLINIE = rgb('#79c4b4')   # so sehen die Leuchtlinien am Tag aus
MINT, TUERKIS, GOLD = rgb('#9dffe0'), rgb('#38f0d8'), rgb('#ffc24a')
BLATT_D, BLATT, BLATT_R = rgb('#123c46'), rgb('#1f8a7a'), rgb('#e0567e')
HORN_D, HORN_H = rgb('#3a2f48'), rgb('#d8c4b8')


def zeichnung(p):
    """Leuchtzeichnung der Flanke: eine geschwungene Linie von der Schulter zur Hüfte, darunter eine Perlenreihe."""
    yy, zz = p[1], p[2]
    linie = 27.2 - 0.12 * (zz + 5) + 1.7 * math.sin((zz + 4) * 0.27)
    # Perlen: abwechselnd groß und klein
    k = math.floor(zz) % 6
    perle = abs(yy - linie + 3.0) < (1.0 if k in (0, 1) else 0.5) and k in (0, 1, 3)
    return abs(yy - linie), perle


def haut(p, n, i, hell=0.0, muster=True):
    """Glatte Haut: oben tintenblau, an den Flanken petrol, der Bauch glüht korallenrot. Darüber feine Leuchtlinien."""
    unten = 16.5 - 0.10 * (p[2] + 6)
    h = (p[1] - unten) / 16 + 0.09 * (rausch(p, 7, 3) - 0.5) + hell
    if h < 0.14:
        c = mix(CREME, PFIRSICH, (h + 0.12) / 0.26)
    elif h < 0.30:
        c = mix(PFIRSICH, KORALLE, (h - 0.14) / 0.16)
    elif h < 0.44:
        c = mix(KORALLE, PETROL, (h - 0.30) / 0.14)
    else:
        c = mix(PETROL, TINTE, (h - 0.50) / 0.34)
        c = mix(c, NACHT, (h - 0.90) / 0.35)
    c = c * (0.95 + 0.10 * korn(p, 2))
    if muster and h > 0.34 and abs(n[0]) > 0.3:
        d, tupfen = zeichnung(p)
        if d < 0.5 or tupfen:
            return TAGLINIE, TUERKIS * 0.9
        if d < 1.4:
            return c * 0.78, None
    elif muster and h > 0.95 and korn(p, 17) > 0.97:
        return MINT, MINT * 0.8
    return c, None


def kopfhaut(p, n, i):
    c, _ = haut((p[0], p[1] - 6 - 0.55 * (p[2] + 34), p[2]), n, i, 0.0, False)
    # eine Linie vom Auge zum Maul und Tupfen auf der Wange
    linie = 33.6 + 0.62 * (p[2] + 41)
    if abs(n[0]) > 0.3 and p[2] < -36 and abs(p[1] - linie + 1.6) < 0.55:
        return TAGLINIE, TUERKIS * 0.9
    if abs(n[0]) > 0.3 and -38 < p[2] < -31 and abs(p[1] - 34.4) < 2.2 and (math.floor(p[1]) + math.floor(p[2])) % 3 == 0 and math.floor(p[1]) % 2 == 0:
        return MINT, MINT * 0.7
    return c, None


def maske(p, n, i):
    """Knochiger Stirnschild: glatt, elfenbein bis violett, mit einer leuchtenden Mittelrinne."""
    c = mix(HORN_H, HORN_D, 0.15 + 0.55 * rausch(p, 4, 3) + abs(p[0]) * 0.05) * (0.95 + 0.1 * korn(p, 2))
    if abs(p[0]) < 0.6 and n[1] > 0.2:
        return mix(HORN_D, TAGLINIE, 0.6), TUERKIS * 0.6
    return c, None


def maul(p, n, i):
    c = mix(KORALLE, NACHT, 0.35 + 0.4 * rausch(p, 3, 4)) * (0.94 + 0.12 * korn(p, 2))
    return c, None


def nuester(p, n, i):
    return NACHT * 0.6, None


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


def halshaut(p, n, i):
    c, _ = haut((p[0], p[1] - 0.42 * (-p[2] - 18), p[2]), n, i, 0.02, False)
    mitte = 31.0 + 0.36 * (-p[2] - 18)
    if abs(n[0]) > 0.3:
        if abs(p[1] - mitte) < 0.55:
            return TAGLINIE, TUERKIS * 0.9
        if abs(p[1] - mitte + 2.4) < 0.6 and math.floor(p[2]) % 3 == 0:
            return TAGLINIE, MINT * 0.8
    return c, None


def bein(p, n, i):
    c = mix(NACHT, PETROL, (p[1] - 1) / 17) * (0.94 + 0.12 * korn(p, 2))
    if abs(n[0]) < 0.3 and n[2] > 0.3 or n[0] * p[0] < -0.3:      # Innen- und Rückseite warm
        c = mix(c, KORALLE, 0.5 * min(1, max(0, (p[1] - 7) / 10)))
    if abs(p[1] - 4.8) < 0.55:
        return TAGLINIE, TUERKIS * 0.9
    if n[0] * p[0] > 0.3:
        # Ringe auf Schulter und Schenkel, darunter lösen sie sich in Perlen auf
        m0 = (22.5, -12.6) if p[2] < 0 else (20.5, 11.0)
        r = math.hypot(p[1] - m0[0], (p[2] - m0[1]) * 1.15)
        if abs(r - 3.4) < 0.5 or r < 0.9:
            return TAGLINIE, TUERKIS * 0.9
        if 6 < p[1] < m0[0] - 5 and abs(p[2] - i['kasten'].mitte_z(p[1])) < 0.55 and math.floor(p[1]) % 3 == 0:
            return TAGLINIE, MINT * 0.8
    return c, None


def zehe(p, n, i):
    return mix(HORN_D * 0.7, HORN_H, 0.15 + 0.12 * p[1]) * (0.92 + 0.16 * korn(p, 3)), None


def blatt(p, n, i):
    """Ein Mantelblatt: spitz zulaufend, mit leuchtender Mittelrippe und Adern, der Rand rosa."""
    # Fläche in der z-y-Ebene: ty = 0 ist die Spitze oben
    w, h = i['w'], i['h']
    v = (i['ty'] + 0.5) / h                # 0 Spitze, 1 Ansatz
    u = (i['tx'] + 0.5) / w * 2 - 1        # −1 bis 1 quer
    halb = min(1.0, 0.16 + 1.5 * v ** 0.8) * (1 if v < 0.62 else 1 - 1.25 * (v - 0.62))
    if abs(u) > halb:
        return None, None
    rand = abs(u) / halb
    c = mix(mix(BLATT, BLATT_D, v * 1.1), BLATT_R, (rand - 0.45) * 1.3 + (0.45 - v) * 0.9) * (0.93 + 0.14 * korn(p, 2))
    if abs(u) < 1.0 / w:
        return mix(TAGLINIE, MINT, 1 - v), TUERKIS * 0.95
    ader = (i['ty'] + int(abs(u) * w * 0.5)) % 4 == 0
    if ader and rand < 0.8:
        return mix(c, TAGLINIE, 0.4), TUERKIS * 0.4
    if v < 0.16:
        return MINT, MINT * 0.8
    return c, (BLATT_R * 0.35 if rand > 0.8 else None)


def laterne(p, n, i):
    k = korn(p, 3)
    return mix(rgb('#d8743a'), GOLD, 0.3 + 0.7 * k), GOLD * (0.65 + 0.3 * k)


def schwanzhaut(p, n, i):
    return haut((p[0], p[1] + 5, p[2]), n, i, 0.0, False)


def bartel(p, n, i):
    s = max(0.0, min(1.0, (25 - p[1]) / 9))
    return mix(KORALLE, TUERKIS, s), (TUERKIS * s if s > 0.45 else None)


# Mantel: (z, Ansatzhöhe, Breite, Länge) von vorn nach hinten
MANTEL = [(-19, 35.5, 9, 11), (-14, 38.2, 11, 17), (-8, 37.2, 12, 19), (-2, 35.0, 11, 18), (4, 32.6, 10, 15), (9.5, 30.6, 9, 12), (14, 29, 7, 9)]
BEINE = [('vl', 7.0, -13.0), ('vr', -7.0, -13.0), ('hl', 5.8, 12.0), ('hr', -5.8, 12.0)]


def bauen():
    m = Modell('lumbok', 5, 3.6)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 26, 0), 'wurzel')
    m.schlauch('koerper', [(23.5, 18, 2.6, 3), (24.5, 14, 5.2, 6), (24.8, 6, 6.2, 7), (25.5, -2, 7.4, 8.6), (27.5, -10, 8.4, 10.4),
                           (29.5, -17, 7.4, 9), (30.5, -21, 5.2, 7)], haut, 'rumpf')
    # Schulterblätter und Hüfte als weiche Muskelwülste
    for s in (1, -1):
        m.stab('koerper', (s * 6.6, 34, -15), (s * 7.4, 23, -12.5), 4, 9, haut, 'schulter', kante=0.3)
        m.stab('koerper', (s * 4.6, 28.5, 12.5), (s * 5.8, 20, 11), 4, 8, haut, 'huefte', kante=0.3)
    # Hals: lang und kräftig, trägt den Kopf tief vor der Brust
    m.bone('hals', (0, 31, -19), 'koerper')
    m.schlauch('hals', [(30.8, -18, 5.4, 7), (32.6, -24, 4.3, 5.8), (34.2, -30, 3.7, 5.0), (34.4, -34, 3.5, 4.4)], halshaut, 'hals')
    m.bone('kehle', (0, 27.5, -23), 'hals')
    m.schlauch('kehle', [(27.2, -19.5, 1.6, 1.4), (26.4, -23, 2.6, 2.4), (28.0, -28, 2.2, 1.9), (30.0, -32, 1.3, 1.2)], kehlsack, 'kehlsack')
    m.bone('kopf', (0, 34, -33), 'hals')
    m.schlauch('kopf', [(35.0, -32, 3.6, 4.6), (34.0, -37, 4.2, 4.6), (31.6, -42, 3.2, 3.5), (28.8, -47, 2.6, 2.6)], kopfhaut, 'kopf')
    m.stab('kopf', (0, 28.6, -46.2), (0, 26.6, -49.6), 6, 4.2, maul, 'maul', kante=0.25)
    m.paar('kopf', (1.4, 28.6, -50.2), (1, 1, 2), nuester, rot=(30, 0, 0))
    # Stirnschild: läuft vom Nasenrücken über den Schädel nach hinten
    m.stab('kopf', (0, 39.6, -33), (0, 37.6, -39.5), 6, 2, maske, 'schild')
    m.stab('kopf', (0, 37.8, -39), (0, 32.6, -46), 4, 2, maske, 'schild')
    m.paar('kopf', (3.5, 34.0, -40.6), (1, 3, 4), auge, rot=(18, 0, 0))
    m.paar('kopf', (3.3, 37.2, -40.8), (1.5, 1, 5), maske, rot=(18, 0, 0))
    m.bone('kiefer', (0, 30.6, -37), 'kopf')
    m.stab('kiefer', (0, 29.6, -36), (0, 25.4, -47.4), 4.4, 2.2, maul, 'kiefer')
    for s in (1, -1):
        m.stab('kiefer', (s * 1.8, 25.6, -46), (s * 2.6, 20.5, -46.5), 1, 1, bartel, 'bartel')
        m.stab('kiefer', (s * 2.6, 20.5, -46.5), (s * 2.9, 16.5, -44.8), 1, 1, bartel, 'bartel')
        # Hörner: schwingen wie eine Leier nach hinten außen und dann nach vorn oben
        bahn = [((2.6, 38.5, -35), 3.4), ((5.6, 42.5, -30.5), 3), ((9.2, 45.8, -28.4), 2.4), ((11.6, 49.6, -29.4), 1.9), ((12.0, 53.4, -32.4), 1.3), ((11.2, 55.6, -35.4), 1)]
        for (a, d), (b, _) in zip(bahn, bahn[1:]):
            m.stab('kopf', (s * a[0], a[1], a[2]), (s * b[0], b[1], b[2]), d, d, horn, 'horn', ueber=0.5)
        # Ohren: schmale Blätter
        sn = 'l' if s > 0 else 'r'
        m.bone('ohr_' + sn, (s * 3.8, 36.5, -33), 'kopf')
        m.stab('ohr_' + sn, (s * 3.6, 36.5, -33), (s * 8.4, 35.2, -28.6), 2.6, 1, haut, 'ohr')
        m.stab('ohr_' + sn, (s * 8.0, 35.3, -29), (s * 10.6, 33.8, -26.4), 1.4, 1, haut, 'ohr')
    # Mantel aus Blättern: liegt schräg an, zum Drohen stellt er sich auf
    for k, (pz, py, w, l) in enumerate(MANTEL):
        for s, sn in ((1, 'l'), (-1, 'r')):
            b = f'blatt{k}_{sn}'
            m.bone(b, (s * 1.8, py, pz), 'koerper', (0, 0, s * RUHE[k]))
            m.box(b, (s * 1.8, py - 1, pz - w / 2), (0, l, w), blatt, rot=(-34, 0, 0), pivot=(s * 1.8, py, pz), name='blatt')
    # Beine: vorn hoch und kräftig, hinten mit Sprunggelenk
    for name, bx, bz in BEINE:
        a = 1 if bx > 0 else -1
        vorn = name[0] == 'v'
        if vorn:
            p = [(bx, 27, bz), (bx + a * 0.6, 16.5, bz + 2.6), (bx + a * 0.2, 6, bz + 0.2)]
        else:
            p = [(bx, 24, bz), (bx + a * 0.6, 15.5, bz - 3.4), (bx + a * 0.2, 7.5, bz + 3.4)]
        fuss = (p[2][0], 1.6, bz - (0.6 if vorn else -1.6))
        m.bone('bein_' + name, p[0], 'wurzel')
        # Oberschenkel in zwei Stufen, oben breit und nach unten schlank
        halb = tuple((q + r) / 2 for q, r in zip(p[0], p[1]))
        m.stab('bein_' + name, p[0], halb, 5.6, 8.6 if vorn else 9.6, bein, 'bein', kante=0.3)
        m.stab('bein_' + name, halb, p[1], 4.8, 6 if vorn else 6.4, bein, 'bein', kante=0.3)
        m.bone('knie_' + name, p[1], 'bein_' + name)
        m.stab('knie_' + name, p[1], p[2], 3.6, 4.2, bein, 'bein', kante=0.28)
        m.bone('fuss_' + name, p[2], 'knie_' + name)
        m.stab('fuss_' + name, p[2], fuss, 3.2, 3.4, bein, 'bein')
        fx, fz = fuss[0], fuss[2]
        for q in (-1, 1):
            m.box('fuss_' + name, (fx + q * 1.35 - 1.2, 0, fz - 4.2), (2.4, 2.2, 5), zehe, rot=(0, -q * 9, 0), pivot=(fx, 0, fz), name='zehe')
        m.box('fuss_' + name, (fx - 1, 0.6, fz + 1), (2, 1.6, 2.4), zehe, name='zehe')
    # Schwanz: lang, am Ende drei Laternen
    m.bone('schwanz1', (0, 24, 17), 'koerper')
    m.schlauch('schwanz1', [(24.0, 16.5, 2.8, 3.0), (22.6, 21, 2.0, 2.2), (20.2, 26, 1.5, 1.6)], schwanzhaut, 'schwanz')
    m.bone('schwanz2', (0, 20.4, 25.6), 'schwanz1')
    m.stab('schwanz2', (0, 20.4, 25.4), (0, 16.8, 31), 2, 2, schwanzhaut, 'schwanz')
    m.stab('schwanz2', (0, 16.8, 31), (0, 15.0, 36), 1.4, 1.4, schwanzhaut, 'schwanz')
    m.bone('quaste', (0, 15, 36), 'schwanz2')
    for (px, py, pz, g) in ((0, 14, 38, 3), (1.6, 12.6, 35.6, 2), (-1.6, 12.2, 36.8, 2)):
        m.box('quaste', (px - g / 2, py - g / 2, pz - g / 2), (g, g, g), laterne, rot=(20, 30, 10), name='laterne')
    m.box('quaste', (0, 12.5, 37), (0, 9, 6), blatt, rot=(-100, 0, 0), pivot=(0, 14, 38), name='blatt')
    animieren(m)
    m.packen()
    m.malen()
    return m


# Ruhelage der Mantelblätter (Neigung nach außen in Grad) und wie weit sie sich zum Drohen aufrichten
RUHE = [92, 101, 110, 118, 120, 116, 108]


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
    gang('rennen', 0.6, 40, 58, 2.0, {'hl': 0.0, 'hr': 0.12, 'vl': 0.5, 'vr': 0.62}, 52, 5)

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
                           **mantel(lambda k, t: (RUHE[k] - 24) * rampe(max(0, t - k * 0.02), 0.16, 0.1) + 2.5 * math.sin(t * tau * 9 + k))},
           schleife=False, bilder=36)
    m.anim('stoss', 0.5, {'hals': {'rot': x(lambda t: 30 * math.sin(min(1, t * 2.2) * math.pi / 2) - 62 * max(0, t - 0.4) * (1 - t) * 4)},
                          'kopf': {'rot': x(lambda t: 20 * math.sin(min(1, t * 2.2) * math.pi / 2) - 20 * max(0, (t - 0.55) / 0.45))},
                          'koerper': {'pos': z(lambda t: -4 * math.sin(t * math.pi))},
                          **mantel(lambda k, t: 60 * math.sin(t * math.pi))}, schleife=False, bilder=12)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('gehen', 'fressen', 'drohen'), s=5.6, mitte=(0, 27, -6))
