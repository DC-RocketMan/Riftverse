"""Der Steiger (S-01 bis S-04): der Zwölfte aus dem Bunker. 3,5 Blöcke groß, dürr, kreideweißes Gesicht, Hände wie Werkzeug.

Drei Gesichter zur Auswahl: `maske` (glatt, zu breiter Mund), `klage` (Kiefer hängt viel zu tief, Kohletränen) und `verkehrt`
(ein richtiges Gesicht, nur falsch herum). Das Modell ist größer gezeichnet und im Spiel auf 0,7 verkleinert, damit das
Gesicht genug Bildpunkte hat.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, x, y, z

KREIDE, KREIDE_S, KREIDE_T = rgb('#ece9e2'), rgb('#bdb7b0'), rgb('#857d7c')
NICHTS, RUSS = rgb('#070608'), rgb('#1d1a1d')
JACKE, JACKE_D, JACKE_H = rgb('#35302d'), rgb('#1b1819'), rgb('#564b40')
STAUB, KNOCHEN, BLUT = rgb('#8a7c6a'), rgb('#d9cfb8'), rgb('#4a1a1c')
MESSING, MESSING_D = rgb('#d6a640'), rgb('#6a4a18')
SCHIMMER = 0.13


def blass(p, salz=0):
    c = mix(KREIDE_S, KREIDE, 0.55 + 0.45 * rausch(p, 5.0, salz))
    return c * (0.975 + 0.05 * korn(p, 3))


def haut(p, n, i):
    """Haut an Hals und Händen: nach unten hin schwarz vor Kohle."""
    t = max(0, min(1, (p[1] - 12) / 12)) if p[1] < 40 else max(0, min(1, (p[1] - 60) / 4))
    return mix(RUSS, blass(p), 0.25 + 0.75 * t), None


def jacke(p, n, i):
    c = mix(JACKE_D, JACKE, rausch(p, 4.0, 2) * 1.1)
    if p[1] > 55 and n[1] > -0.5:
        c = mix(c, STAUB, 0.5 * rausch(p, 2.5, 7))        # Staub auf den Schultern
    vorn = n[2] < -0.5
    if vorn and abs(p[0]) < 0.6:
        return NICHTS, None                               # Knopfleiste, offen
    if vorn and abs(abs(p[0]) - 1.6) < 0.5 and int(p[1]) % 5 == 0:
        return MESSING_D, None
    # Saum zerfetzt
    if i['kasten'].name == 'saum':
        if i['ty'] > i['h'] * (0.35 + 0.65 * korn((math.floor(p[0]), 0, math.floor(p[2])), 5)):
            return None, None
    if rausch(p, 2.2, 12) > 0.8:
        c = mix(c, JACKE_H, 0.5)
    return c * (0.93 + 0.14 * korn(p, 1)), None


def hose(p, n, i):
    c = mix(JACKE_D, RUSS, 0.5)
    if p[1] < 14:
        c = mix(c, STAUB, 0.35 * rausch(p, 2.5, 3))
    return c * (0.9 + 0.2 * korn(p, 4)), None


def finger(p, n, i):
    """Die Finger sind vorn bis auf den Knochen abgewetzt."""
    t = 1 - i['ty'] / max(1, i['h']) if abs(n[1]) < 0.5 else 0
    if p[1] < 9.5:
        return KNOCHEN * (0.85 + 0.2 * korn(p, 2)), None
    if p[1] < 11.5:
        return mix(BLUT, RUSS, korn(p, 6)), None
    return mix(RUSS, blass(p), 0.3 + 0.2 * korn(p, 8)), None


def marke(p, n, i):
    """Angelaufene Messingmarke mit der 12, tief eingeschlagen."""
    bild = ('1.222', '1...2', '1.222', '1.2..', '1.222')
    c = mix(MESSING_D, MESSING, 0.25 + 0.5 * rausch(p, 2.0, 4))
    if n[2] < -0.5 and 1 <= i['ty'] <= 5 and 1 <= i['tx'] <= 5 and bild[i['ty'] - 1][i['tx'] - 1] != '.':
        return mix(c, NICHTS, 0.8), None
    return c, None


def gesicht(art):
    def stoff(p, n, i):
        c = blass(p, 1)
        u, v, a = p[0], p[1] - 72.5, abs(p[0])       # Mitte des Gesichts
        # Hinterkopf und Seiten verschwinden im Ruß, das Gesicht wirkt wie aufgesetzt
        if abs(n[2]) < 0.5 or n[2] > 0.5:
            t = max(0, min(1, (p[2] + 5.4) / 3.4))
            c = mix(c, RUSS, t)
            if n[1] < -0.5:
                c = mix(c, RUSS, 0.6)
            return c, c * SCHIMMER * (1 - t)
        if art == 'verkehrt':
            v = -v - 0.5
        # eingefallene Schläfen und Wangen
        if a > 3.6 and v > 3.5 or a > 2.6 and -5.5 < v < -1.0 and a + 0.35 * v > 1.8:
            c = mix(c, KREIDE_T, 0.33)
        if art == 'maske':
            # zwei kleine Löcher, viel zu weit offen; kein Nasenloch, ein haarfeiner Mund, der um die Wangen herumläuft
            if 1.0 < a < 3.0 and 0 < v < 3:
                return (NICHTS, None) if not (v > 2 and a > 2) else (mix(c, NICHTS, 0.65), None)
            if 0.5 < a < 3.6 and -1 < v < 4:
                c = mix(c, KREIDE_T, 0.42)
            mund = -4.4 + (1.0 if a > 3 else 0) + (1.0 if a > 4 else 0)
            if abs(v - mund) < 0.51:
                return (NICHTS if 2 < a else mix(NICHTS, c, 0.28)), None
            if 0 < mund - v < 1.5 and a < 3:
                c = mix(c, KREIDE_T, 0.3)
        elif art == 'klage':
            # große, nach außen hängende Höhlen und Kohletränen; das Maul ist ein eigener Schacht darunter
            r = math.hypot((a - 2.6) / 1.95, (v - 1.6 + 0.45 * (a - 2.6)) / 2.0)
            if r < 1:
                return NICHTS, None
            if r < 1.45:
                c = mix(c, KREIDE_T, 0.75)
            if 2 < a < 3 and -4.5 + (2 if u > 0 else 0) < v < 0 or u > 3 and a < 4 and -3.5 < v < 0:
                return mix(RUSS, c, 0.3), None
            if a < 1 and -3 < v < -2:
                return mix(NICHTS, c, 0.25), None    # Nasenloch
            if v > 3 and a < 3 and int(p[1]) % 2 == 0:
                c = mix(c, KREIDE_T, 0.3)            # hochgezogene Stirn
        else:
            # Ein ruhiges, fast freundliches Gesicht, nur steht es auf dem Kopf
            if 1.0 < a < 4.0 and 1 < v < 3 and not (v > 2 and a > 3):
                return NICHTS, None
            if 1.0 < a < 4.0 and 4 < v < 5:
                return mix(RUSS, c, 0.45), None      # Brauen
            if 1.0 < a < 4.0 and 0 < v < 1:
                c = mix(c, KREIDE_T, 0.5)            # Tränensäcke
            if u > 0 and a < 1 and -2 < v < 3:
                c = mix(c, KREIDE_T, 0.5)            # Nasenschatten, nur auf einer Seite
            if a < 2 and -3 < v < -2:
                c = mix(c, KREIDE_T, 0.9) if a < 1 else mix(NICHTS, c, 0.3)
            if -5 < v < -4 and a < 2 or -4 < v < -3 and 2 < a < 3:
                return mix(NICHTS, c, 0.12), None
            if -6 < v < -5 and a < 2:
                c = mix(c, BLUT, 0.22)
        return c, c * SCHIMMER
    return stoff


def kiefer(p, n, i):
    if n[1] > 0.5:
        return NICHTS, None
    c = blass(p, 1)
    t = max(0, min(1, (p[2] + 5.4) / 3.4)) if n[2] > -0.5 else 0
    if n[1] < -0.5:
        t = 0.7
    return mix(c, RUSS, t), c * SCHIMMER * (1 - t)


def schlund(p, n, i):
    return NICHTS, None


def maulhaut(p, n, i):
    """Haut, die sich über die Mundwinkel spannt, an den Rändern eingerissen."""
    c = mix(KREIDE_S, KREIDE_T, korn(p, 5))
    if p[2] > -4.6:
        c = mix(c, RUSS, 0.7)
    return c, c * SCHIMMER * 0.6


def bauen(art='maske'):
    m = Modell('steiger_' + art, 3, 4)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 36, 0), 'wurzel')
    m.box('koerper', (-3.5, 35, -2), (7, 4, 4), hose, name='becken')
    m.box('koerper', (-3, 38, -2), (6, 8, 4), jacke, name='taille')
    m.box('koerper', (-5, 45, -2.5), (10, 14, 5), jacke, rot=(6, 0, 0), pivot=(0, 45, 0), name='brust')
    m.box('koerper', (-6.5, 56.5, -3.6), (13, 3, 5), jacke, rot=(6, 0, 0), pivot=(0, 45, 0), name='schultern')
    m.box('koerper', (-4.5, 27, -2.8), (9, 13, 0.2), jacke, name='saum')
    m.box('koerper', (-4.5, 25, 2.6), (9, 15, 0.2), jacke, name='saum')
    for s in (1, -1):
        m.box('koerper', (s * 4.3 - 0.1, 26, -2.6), (0.2, 14, 5), jacke, name='saum')
    # Marke hängt an der Brust, etwas schief
    m.bone('marke', (2.8, 53.5, -4.2), 'koerper', (0, 0, -5))
    m.box('marke', (-0.8, 48, -4.5), (7, 7, 0.4), marke, name='marke')
    # Hals, Kopf: Stirn schmaler als die Schläfen, darunter ein spitzes Kinn
    m.bone('hals', (0, 59, -1.5), 'koerper')
    m.stab('hals', (0, 58.5, -1.2), (0, 66.5, -1.6), 3, 3, haut, 'hals')
    m.bone('kopf', (0, 65, -2.2), 'hals')
    stoff = gesicht(art)
    m.box('kopf', (-4, 78, -6.6), (8, 2, 8), stoff, name='stirn')
    m.box('kopf', (-5, 70, -7), (10, 8, 9), stoff, name='kopf')
    if art == 'klage':
        m.box('kopf', (-4, 68, -7), (8, 2, 8), stoff, name='wange')
        m.box('kopf', (-3, 60, -6.2), (6, 9, 4), schlund, name='maul')
        m.bone('kiefer', (0, 69, -1), 'kopf')
        m.box('kiefer', (-4, 58.5, -7), (8, 2, 6), kiefer, name='kiefer')
        m.box('kiefer', (-3, 57, -6.8), (6, 2, 5), kiefer, name='kinn')
        for s in (1, -1):
            m.box('kiefer', (min(s * 3, s * 4), 60, -6.9), (1, 9, 5), maulhaut, name='haut')
    else:
        m.box('kopf', (-4, 67, -7), (8, 3, 8), stoff, name='wange')
        m.box('kopf', (-3, 65, -6.8), (6, 2, 7), stoff, name='kinn')
    for s, sn in ((1, 'l'), (-1, 'r')):
        a, b, c = (s * 6.6, 58, -1.6), (s * 8.2, 40, 1.6), (s * 7.6, 22.5, -2.2)
        m.bone('arm_' + sn, a, 'koerper')
        m.stab('arm_' + sn, a, b, 3, 3, jacke, 'arm')
        m.bone('unterarm_' + sn, b, 'arm_' + sn)
        m.stab('unterarm_' + sn, b, c, 2.4, 2.4, jacke, 'arm')
        m.bone('hand_' + sn, c, 'unterarm_' + sn)
        m.box('hand_' + sn, (s * 7.6 - 1, 17.5, -4.2), (2, 5, 4), haut, name='hand')
        for k in range(4):
            fz = -4.2 + k * 1.15
            m.box('hand_' + sn, (s * 7.6 - 0.5, 6.5 + (0, -1, -0.5, 1)[k], fz), (1, 12, 1), finger, rot=((k - 1.5) * 4, 0, 0), pivot=(s * 7.6, 18, fz), name='finger')
        m.box('hand_' + sn, (s * 7.6 - s * 1.6 - 0.5, 11, -4.4), (1, 8, 1), finger, rot=(10, 0, s * 12), pivot=(s * 7, 19, -4), name='finger')
        a, b, c = (s * 2.1, 36, 0), (s * 2.5, 18.5, -1.2), (s * 2.3, 1.5, 1)
        m.bone('bein_' + sn, a, 'wurzel')
        m.stab('bein_' + sn, a, b, 2.8, 3, hose, 'bein')
        m.bone('knie_' + sn, b, 'bein_' + sn)
        m.stab('knie_' + sn, b, c, 2.2, 2.4, hose, 'bein')
        m.box('knie_' + sn, (s * 2.3 - 1.5, 0, -4), (3, 2, 7), hose, name='schuh')
    m.packen()
    m.malen()
    animieren(m, art)
    return m


def animieren(m, art):
    S = lambda t, n=1, ph=0.0: math.sin(math.tau * (n * t + ph))
    weich = lambda t, a, b: (lambda u: u * u * (3 - 2 * u))(max(0.0, min(1.0, (t - a) / (b - a))))
    # Er steht einfach da. Nur die Finger bewegen sich, und einmal kippt der Kopf
    kipp = lambda t: weich(t, 0.45, 0.5) * (1 - weich(t, 0.9, 0.97))
    an = {'kopf': {'rot': lambda t: (4, 0, 21 * kipp(t))},
          'hand_l': {'rot': lambda t: (3 * S(t, 3), 0, 2 * S(t, 2))}, 'hand_r': {'rot': lambda t: (3 * S(t, 3, 0.4), 0, 2 * S(t, 2, 0.3))},
          'marke': {'rot': z(lambda t: 2.5 * S(t, 2))}}
    if art == 'klage':
        an['kiefer'] = {'rot': x(lambda t: 2 * S(t, 2)), 'pos': y(lambda t: -1.2 * kipp(t))}
    m.anim('stehen', 8.0, an, bilder=64)


if __name__ == '__main__':
    for a in ('maske', 'klage', 'verkehrt'):
        m = bauen(a)
        m.schreiben()
        print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
