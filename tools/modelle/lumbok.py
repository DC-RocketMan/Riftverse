"""Lumbok (M12b-05): sechsbeiniger Grasfresser mit einem leuchtenden Moosgarten auf dem Rücken."""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z

FELL_D, FELL, FELL_H = rgb('#3f2636'), rgb('#7a4757'), rgb('#a56a72')
BAUCH, SAND = rgb('#d9b894'), rgb('#c0906f')
MOOS_D, MOOS, MOOS_H = rgb('#1f5236'), rgb('#2f7a48'), rgb('#58a860')
HORN_D, HORN, HORN_H = rgb('#8d8068'), rgb('#c9bb98'), rgb('#efe6cc')
TUERKIS, GOLD, SCHWARZ = rgb('#48f0d0'), rgb('#ffc24a'), rgb('#1c1218')


def fell(p, n, i):
    """Fell: oben dunkel, unten sandfarben, mit senkrechten Strähnen und einer Reihe leuchtender Tupfen an der Flanke."""
    h = (p[1] - 9) / 17
    c = mix(BAUCH, FELL, (h - 0.06 - 0.05 * math.sin(p[2] * 0.9)) * 5.0)
    c = mix(c, FELL_D, (h - 0.62) * 1.7)
    st = rausch((p[0] * 2.2, p[1] * 0.45, p[2] * 2.2), 2.0, 3)
    c = c * (0.86 + 0.26 * st) * (0.95 + 0.1 * korn(p, 5))
    # Tigerstreifen, die vom Rücken herunterlaufen
    if 0.25 < h and math.sin(p[2] * 0.95 + 1.6 * math.sin(p[1] * 0.35)) > 0.66 and rausch(p, 5, 11) > 0.28:
        c = mix(c, FELL_D, 0.72)
    # Licht auf den schrägen Kanten
    if n[1] > 0.5:
        c = c * 1.08
    g = None
    if abs(n[0]) > 0.5 and 'rumpf' in i['kasten'].name:
        linie = 17.5 + 1.8 * math.sin(p[2] * 0.42)
        d = abs(p[1] - linie)
        if d < 0.9 and math.floor(p[2]) % 4 < 2:
            c, g = mix(TUERKIS, FELL, 0.35), TUERKIS * 0.85
    return c, g


def moos(p, n, i):
    v = rausch(p, 2.4, 21)
    c = mix(MOOS_D, MOOS_H, v * 1.15) * (0.88 + 0.24 * korn(p, 7))
    g = None
    if korn(p, 9) > 0.965:
        c, g = rgb('#a8ffd8'), TUERKIS * 0.8
    # der Rand franst aus: an den Seiten fehlen unten einzelne Pixel
    if n[1] == 0 and i['h'] > 1 and i['ty'] == i['h'] - 1 and korn(p, 13) > 0.5:
        return None, None
    return c, g


def halme(p, n, i):
    """Grasbüschel mit leuchtenden Spitzen (gekreuzte Flächen)."""
    tx, ty, w, h = i['tx'], i['ty'], i['w'], i['h']
    lang = h - 1 - int(3.2 * abs(math.sin(tx * 2.3 + w)))
    if tx % 2 == 1 and ty > h * 0.6 or tx % 2 == 0 and h - ty <= lang:
        spitze = tx % 2 == 0 and h - ty >= lang - 1
        return (mix(MOOS_H, TUERKIS, 0.5), TUERKIS) if spitze and tx % 4 == 0 else (mix(MOOS_D, MOOS_H, (h - ty) / h), None)
    return None, None


def knolle(p, n, i):
    c = mix(rgb('#b8783a'), GOLD, 0.35 + 0.65 * korn(p, 3))
    return c, GOLD * (0.65 + 0.3 * korn(p, 3))


def stiel(p, n, i):
    return rgb('#d8d0a8') * (0.9 + 0.15 * korn(p, 1)), None


def horn(p, n, i):
    r = rausch((p[0] * 0.5, p[1] * 0.5, p[2] * 0.5), 1.0, 31)
    c = mix(HORN_D, HORN_H, 0.25 + 0.6 * r)
    if (math.floor(p[0] * 1.0 + p[1]) % 3) == 0:
        c = c * 0.86
    return c, None


def hornspitze(p, n, i):
    t = (-p[2] - 30) / 8   # nach vorn immer heller
    return mix(HORN_H, TUERKIS, 0.15 + 0.6 * t), TUERKIS * max(0.0, min(0.9, 0.1 + t))


def kiefer(p, n, i):
    c = mix(BAUCH, rgb('#b58a78'), 0.35 + 0.3 * rausch(p, 3, 8))
    return c * (0.85 if n[1] < 0 else 0.97) * (0.95 + 0.1 * korn(p, 2)), None


def gesicht(p, n, i):
    c, _ = fell((p[0], p[1] + 2, p[2]), n, i)
    # helle Blesse und sandige Wangen
    if abs(p[0]) < 1.6 and n[1] > -0.5:
        c = mix(c, BAUCH, 0.75)
    if p[1] < 14:
        c = mix(c, BAUCH, 0.55)
    return c * (0.95 + 0.1 * korn(p, 4)), None


def schnauze(p, n, i):
    c = mix(rgb('#b58a78'), rgb('#d8b49a'), rausch(p, 3, 8)) * (0.94 + 0.12 * korn(p, 2))
    if n[2] < -0.5:
        c = mix(c, rgb('#6e4a4e'), 0.45)
        if 1.4 < abs(p[0]) < 3.2 and 12.2 < p[1] < 14.2:   # Nüstern
            return SCHWARZ, None
    return c, None


def auge(p, n, i):
    if abs(n[0]) < 0.5:
        return FELL_D, None
    tx, ty, w = i['tx'], i['ty'], i['w']
    if w == 2:   # kleines Nebenauge
        return (GOLD, GOLD * 0.8) if (tx + ty) % 2 == 0 else (rgb('#b06a20'), GOLD * 0.35)
    if tx in (0, w - 1) and ty in (0, w - 1):
        return FELL_D * 0.7, None
    if tx in (1, 2) and ty in (1, 2):   # Pupille mit Glanzpunkt
        return (rgb('#fff6dc'), rgb('#fff6dc') * 0.8) if ty == 1 and p[2] < -27.5 else (SCHWARZ, None)
    return mix(rgb('#c9782a'), GOLD, 0.2 + 0.8 * (ty / w)), GOLD * 0.55


def brauen(p, n, i):
    return FELL_D * (0.8 + 0.2 * korn(p, 4)), None


def bartel(p, n, i):
    if i['tx'] % 2 == 1 or i['ty'] > i['h'] - 1 - i['tx']:
        return None, None
    s = i['ty'] / i['h']
    return mix(rgb('#b58a78'), TUERKIS, s), (TUERKIS * 0.9 if s > 0.55 else None)


def kelch(p, n, i):
    return MOOS_H * (0.8 + 0.25 * korn(p, 8)), None


def moosbart(p, n, i):
    if i['ty'] >= i['h'] * (0.35 + 0.65 * abs(math.sin(i['tx'] * 1.45 + 0.6))):
        return None, None
    ende = i['ty'] >= i['h'] * (0.35 + 0.65 * abs(math.sin(i['tx'] * 1.45 + 0.6))) - 1 and i['tx'] % 3 == 1
    return (mix(MOOS_H, TUERKIS, 0.6), TUERKIS * 0.8) if ende else (mix(MOOS_H, MOOS_D, i['ty'] / i['h']) * (0.9 + 0.2 * korn(p, 7)), None)


def bein(p, n, i):
    c = mix(rgb('#5a3a46'), FELL_H, (p[1] - 2) / 14) * (0.88 + 0.22 * rausch((p[0] * 2, p[1] * 0.5, p[2] * 2), 2, 6))
    g = None
    if 5 <= p[1] < 6:
        c, g = mix(TUERKIS, FELL, 0.45), TUERKIS * 0.55
    return c, g


def huf(p, n, i):
    return mix(rgb('#3a2c30'), rgb('#6a5a52'), (p[1]) / 3) * (0.9 + 0.2 * korn(p, 2)), None


def fransen(p, n, i):
    """Zottel an Bauch, Hals und Fesseln."""
    tief = int(i['h'] * (0.55 + 0.45 * abs(math.sin(i['tx'] * 1.9))))
    if i['ty'] >= tief:
        return None, None
    return mix(SAND, BAUCH, i['ty'] / i['h']) * (0.86 + 0.24 * korn(p, 6)), None


def ohr(p, n, i):
    if n[1] < 0:
        return rgb('#d49a92') * (0.92 + 0.12 * korn(p, 2)), None
    return mix(FELL_D, FELL, korn(p, 3)), None


def quaste(p, n, i):
    tx, ty, w, h = i['tx'], i['ty'], i['w'], i['h']
    rand = abs(tx - w / 2 + 0.5) / (w / 2)
    if rand > 0.95 - 0.75 * (ty / h) ** 2 and korn(p, 5) > 0.2 or (tx + ty) % 5 == 4:
        return None, None
    s = ty / h
    return mix(FELL_D, TUERKIS, max(0, s - 0.45) * 1.6), (TUERKIS * (s - 0.45) * 1.6 if s > 0.55 else None)


BEINE = [('vl', 5.2, -11.0), ('vr', -5.2, -11.0), ('ml', 5.8, 0.5), ('mr', -5.8, 0.5), ('hl', 5.0, 11.5), ('hr', -5.0, 11.5)]


def bauen():
    m = Modell('lumbok', 4, 2.4)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 16, 0), 'wurzel')
    def rumpf(z0, lang, halb, unten, oben, name):
        """Ein Rumpfstück mit abgeschrägten Kanten: schmaler hoher Kern und ein breiter Gürtel."""
        hoch = oben - unten
        m.box('koerper', (-halb + 2, unten, z0), (2 * halb - 4, hoch, lang), fell, name='rumpf ' + name)
        m.box('koerper', (-halb, unten + 3, z0 + 0.5), (2 * halb, hoch - 6, lang - 1), fell, name='rumpf guertel ' + name)
    rumpf(-16, 12, 9, 8.5, 26, 'brust')
    rumpf(-5, 12, 8, 9.5, 25, 'mitte')
    rumpf(6, 10, 7.5, 10.5, 24, 'hinten')
    m.box('koerper', (-5, 25, -15), (10, 3, 9), fell, name='buckel')
    # Zottel am Bauch und an der Brust
    m.paar('koerper', (6.4, 5, -14), (0, 5, 27), fransen)
    m.box('koerper', (-6, 5, -15.4), (12, 6, 0), fransen)
    # Moosgarten
    m.bone('garten', (0, 24, 0), 'koerper')
    m.box('garten', (-8, 22.6, -7), (16, 3, 14), moos, name='moos')
    m.box('garten', (-6, 25.4, -6), (12, 2, 11), moos, name='moos')
    m.box('garten', (-7, 21.4, 7), (14, 3, 8), moos, name='moos')
    m.box('garten', (-6, 26.6, -14.6), (12, 2, 8), moos, name='moos')
    for (px, py, pz, gr) in ((-3, 28, -11, 7), (4, 28, -8, 6), (-4.5, 27, 0, 8), (3.5, 27, 3, 7), (-3, 24, 11, 6), (3.5, 24, 10, 7)):
        for w in (45, -45):
            m.box('garten', (px - 3.5, py, pz), (7, gr, 0), halme, rot=(0, w, 0), pivot=(px, py, pz))
    # Moosbart, der über die Flanken hängt
    m.paar('garten', (8.2, 19, -6), (0, 5, 12), moosbart)
    m.paar('garten', (7.2, 18, 7), (0, 5, 8), moosbart)
    # Laternenknollen: gebogener Stiel, die Knolle hängt vorn dran
    for (px, py, pz, h, dreh, gr) in ((1.5, 28.4, -10, 6, 20, 3), (-3.5, 27.2, -2, 5, 160, 3), (4.5, 27.2, 1, 4, -60, 2),
                                      (-1, 24.2, 11, 5, 200, 3), (-4.5, 28.4, -13, 3, 110, 2)):
        pv = (px, py, pz)
        m.box('garten', (px - 0.5, py, pz - 0.5), (1, h, 1), stiel, rot=(0, dreh, 0), pivot=pv)
        m.box('garten', (px - 0.5, py + h - 1, pz - 3.5), (1, 1, 3), stiel, rot=(0, dreh, 0), pivot=pv)
        m.box('garten', (px - 1, py + h - 1.6, pz - 4.5), (2, 1, 2), kelch, rot=(0, dreh, 0), pivot=pv, inflate=0.25)
        m.box('garten', (px - gr / 2, py + h - 1.6 - gr, pz - 3.5 - gr / 2), (gr, gr, gr), knolle, rot=(0, dreh, 0), pivot=pv)
    # Hals und Kopf
    m.bone('hals', (0, 18, -14), 'koerper')
    m.box('hals', (-5, 12, -22), (10, 11, 9), fell, rot=(12, 0, 0), pivot=(0, 17, -15), name='hals')
    m.box('hals', (-4, 7, -19), (8, 6, 0), fransen)
    m.bone('kopf', (0, 16, -21), 'hals')
    m.box('kopf', (-5, 12, -30), (10, 8.5, 9), gesicht, name='schaedel')
    m.box('kopf', (-4, 11.5, -35), (8, 7, 6), gesicht, name='nasenruecken')
    m.box('kopf', (-5.5, 11, -38), (11, 5, 5), schnauze, name='schnauze')
    m.box('kopf', (-4, 15.2, -37.6), (8, 2, 4), schnauze, name='nase')
    m.paar('kopf', (4.5, 15, -29.5), (1, 4, 4), auge)
    m.paar('kopf', (4.4, 18, -24.6), (1, 2, 2), auge)
    m.paar('kopf', (4.2, 19, -30.3), (1.6, 1, 5), brauen)
    # Barteln am Maul
    m.paar('kopf', (5.6, 7, -37), (0, 5, 3), bartel)
    m.bone('kiefer', (0, 11.5, -25), 'kopf')
    m.box('kiefer', (-4.5, 9.6, -36.5), (9, 2, 6), kiefer, name='kiefer')
    m.box('kiefer', (-3.5, 10, -30.5), (7, 2, 6), kiefer, name='kiefer')
    # Hörner: breit nach außen, dann nach vorn und oben
    for s, sn in ((1, 'l'), (-1, 'r')):
        def q(vx, w):
            return vx if s > 0 else -vx - w
        m.box('kopf', (q(3.5, 6), 19, -27), (6, 4, 4), horn, rot=(0, 0, s * 18), pivot=(s * 3.5, 21, -25), name='horn')
        m.box('kopf', (q(8.6, 3), 20.4, -31), (3, 3, 7), horn, rot=(-18, s * 14, 0), pivot=(s * 10, 22, -26), name='horn')
        m.box('kopf', (q(9.6, 2), 23, -34), (2, 2, 4), hornspitze, rot=(-36, s * 6, 0), pivot=(s * 10.6, 23.5, -31), name='spitze')
        m.box('kopf', (q(10.1, 1), 23.5, -38), (1, 1, 4), hornspitze, rot=(-46, s * 2, 0), pivot=(s * 10.6, 23.2, -31.5), name='spitze')
        m.bone('ohr_' + sn, (s * 4.8, 16.5, -22.8), 'kopf', (0, s * -24, s * -26))
        m.box('ohr_' + sn, (q(4.8, 5), 16, -24.8), (5, 1, 4), ohr, name='ohr')
        m.box('ohr_' + sn, (q(9.8, 4), 16, -24.3), (4, 1, 3), ohr, name='ohr')
    # sechs Beine mit Knie
    for name, bx, bz in BEINE:
        a = 1 if bx > 0 else -1
        m.bone('bein_' + name, (bx, 14, bz), 'wurzel')
        m.box('bein_' + name, (bx - 3 + a * 0.4, 9, bz - 3.5), (6, 6, 7), bein, name='keule')
        m.box('bein_' + name, (bx - 2.6 + a * 0.4, 15, bz - 2.5), (5, 2, 5), bein, name='keule')
        m.box('bein_' + name, (bx - 2.5, 5.5, bz - 2.5), (5, 4, 5), bein)
        m.bone('fuss_' + name, (bx, 6.5, bz), 'bein_' + name)
        m.box('fuss_' + name, (bx - 2, 2, bz - 2), (4, 5, 4), bein)
        m.box('fuss_' + name, (bx - 2.5, 0, bz - 3), (5, 2, 5), huf)
        m.box('fuss_' + name, (bx - 3, 1, bz + 2.2), (6, 4, 0), fransen)
    # Schwanz
    m.bone('schwanz1', (0, 21, 15.5), 'koerper', (-38, 0, 0))
    m.box('schwanz1', (-1.5, 19.5, 15), (3, 3, 8), fell, name='schwanz')
    m.bone('schwanz2', (0, 21, 22.5), 'schwanz1', (-22, 0, 0))
    m.box('schwanz2', (-1, 20, 22), (2, 2, 7), fell, name='schwanz')
    m.bone('quaste', (0, 21, 28.5), 'schwanz2')
    m.box('quaste', (-3.5, 21, 28), (7, 0, 9), quaste_flach)
    m.box('quaste', (0, 17.5, 28), (0, 7, 9), quaste_flach)
    animieren(m)
    m.packen()
    m.malen()
    return m


def quaste_flach(p, n, i):
    # läuft nach hinten (z) auf eine Spitze zu und leuchtet dort
    s = (p[2] - 28) / 9
    quer = abs(p[0]) + abs(p[1] - 21)
    if quer > 3.6 * (0.35 + 1.5 * s) * (1.25 - s) + 0.3 or korn(p, 5) > 0.9:
        return None, None
    return mix(FELL_D, TUERKIS, (s - 0.3) * 1.3), (TUERKIS * min(0.9, (s - 0.3) * 1.4) if s > 0.42 else None)


def animieren(m):
    # Stehen: atmen, Ohren zucken, Schwanz pendelt
    ruhe = {'koerper': {'gr': lambda t: (1 + 0.012 * math.sin(t * math.tau * 2), 1 + 0.016 * math.sin(t * math.tau * 2), 1)},
            'garten': {'rot': z(welle(0.8, 0.1))},
            'hals': {'rot': x(welle(2.2, 0.2))},
            'kiefer': {'rot': x(lambda t: 1.6 + 1.6 * math.sin(t * math.tau * 3))},
            'ohr_l': {'rot': z(lambda t: 6 * math.sin(t * math.tau) + (16 * math.sin((t - 0.6) / 0.12 * math.pi) if 0.6 < t < 0.72 else 0))},
            'ohr_r': {'rot': z(lambda t: -6 * math.sin(t * math.tau) - (16 * math.sin((t - 0.3) / 0.12 * math.pi) if 0.3 < t < 0.42 else 0))},
            'schwanz1': {'rot': y(welle(9))}, 'schwanz2': {'rot': y(welle(14, -0.15))}, 'quaste': {'rot': y(welle(16, -0.3))}}
    m.anim('stehen', 4.0, ruhe, bilder=32)

    # Gehen: Wellengang der sechs Beine, von hinten nach vorn
    def gang(dauer, hub, name, knie, wippen, phasen, bilder=16):
        sp = {'koerper': {'pos': y(lambda t: wippen * abs(math.sin(t * math.tau))), 'rot': lambda t: (0, 0, 1.4 * math.sin(t * math.tau))},
              'hals': {'rot': x(welle(3.0, 0.15, 2))}, 'garten': {'rot': z(welle(1.8, 0.15))},
              'ohr_l': {'rot': z(welle(7, 0.1, 2))}, 'ohr_r': {'rot': z(welle(-7, 0.1, 2))},
              'schwanz1': {'rot': y(welle(12))}, 'schwanz2': {'rot': y(welle(16, -0.15))}, 'quaste': {'rot': y(welle(16, -0.3))}}
        for n, _, _ in BEINE:
            ph = phasen[n]
            sp['bein_' + n] = {'rot': x(welle(hub, ph))}
            # Das Knie beugt sich nur, wenn das Bein nach vorn schwingt
            sp['fuss_' + n] = {'rot': x(lambda t, ph=ph: knie * max(0.0, math.cos((t + ph) * math.tau)))}
        m.anim(name, dauer, sp, bilder=bilder)

    gang(1.2, 22, 'gehen', 30, 0.5, {'hl': 0.0, 'ml': 0.33, 'vl': 0.66, 'hr': 0.5, 'mr': 0.83, 'vr': 0.16})
    gang(0.55, 40, 'rennen', 48, 2.0, {'hl': 0.0, 'hr': 0.1, 'ml': 0.35, 'mr': 0.45, 'vl': 0.68, 'vr': 0.78})

    # Fressen: Kopf senken, kauen
    def senken(t):
        return 38 * min(1, t / 0.18, (1 - t) / 0.15)
    m.anim('fressen', 3.0, {'hals': {'rot': x(senken)}, 'kopf': {'rot': x(lambda t: 0.3 * senken(t))},
                            'kiefer': {'rot': x(lambda t: (7 + 7 * math.sin(t * math.tau * 7)) if 0.15 < t < 0.9 else 0)},
                            'schwanz1': {'rot': y(welle(10))}, 'quaste': {'rot': y(welle(16, -0.2))}}, schleife=False, bilder=36)

    # Drohen: senkt die Hörner und scharrt mit dem Vorderbein, dann erst kommt der Sturm
    m.anim('drohen', 1.2, {'hals': {'rot': x(lambda t: 26 * min(1, t / 0.2, (1 - t) / 0.1))}, 'koerper': {'rot': x(lambda t: 4 * min(1, t / 0.2, (1 - t) / 0.1))},
                           'bein_vl': {'rot': x(lambda t: 26 * math.sin(t * math.tau * 3))},
                           'fuss_vl': {'rot': x(lambda t: 26 * max(0, math.cos(t * math.tau * 3)))},
                           'ohr_l': {'rot': z(lambda t: 26)}, 'ohr_r': {'rot': z(lambda t: -26)},
                           'schwanz1': {'rot': x(lambda t: 40 * min(1, t / 0.2, (1 - t) / 0.1))}}, schleife=False, bilder=24)
    # Stoß mit den Hörnern
    m.anim('stoss', 0.5, {'hals': {'rot': x(lambda t: 30 * math.sin(min(1, t * 2.2) * math.pi / 2) - 62 * max(0, t - 0.4) * (1 - t) * 4)},
                          'koerper': {'pos': z(lambda t: -4 * math.sin(t * math.pi))}}, schleife=False, bilder=12)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('gehen', 'fressen', 'drohen'), s=7.2, mitte=(0, 16, -6))
