"""Der Gräber (M13-19): riesig, blind, bleich. Er lebt im Schlund und hört alles.

Wenige große Formen: gebeugter Brustkorb, viel zu lange Arme mit Grabklauen, ein glatter Schädel ohne Augen, ein Maul, das zu
weit nach hinten reicht, ein Stern aus Tastfingern an der Schnauze und ein Fächer aus Tasthaaren, der sich zum Geräusch dreht.
Vor der Brust hängen zwei dünne Arme, die einmal jemandem gehört haben könnten.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, x, y, z

HAUT, SCHATTEN, TIEF = rgb('#ddd3c8'), rgb('#a8979a'), rgb('#5b4a58')
ADER, WUND = rgb('#8a6a86'), rgb('#9a3a44')
KLAUE, KLAUE_H = rgb('#1c181c'), rgb('#6b5f5c')
KNOCHEN, SCHLUND = rgb('#efe6d2'), rgb('#4a0f18')
TAST, TASTM = rgb('#a8f0dc'), rgb('#9fb0a4')


def bleich(c, p):
    return c * (0.96 + 0.08 * korn(p, 2))


def haut(p, n, i):
    """Bleiche, dünne Haut: oben hell, unten im Schatten, darunter schimmern Adern."""
    t = max(0, min(1, (p[1] - 16) / 26))
    c = mix(SCHATTEN, HAUT, t)
    if n[1] < -0.5:
        c = mix(c, TIEF, 0.5)
    a = abs(rausch(p, 7.0, 3) - 0.5)
    if a < 0.028 and n[1] < 0.5:
        c = mix(c, ADER, 0.55)
    return bleich(c, p), None


def brust(p, n, i):
    c, g = haut(p, n, i)
    # Rippen zeichnen sich ab
    if abs(n[0]) > 0.5 and p[1] < 42:
        r = (p[2] + 0.45 * p[1]) % 4.6
        if r < 1.1:
            c = mix(c, TIEF, 0.42)
        elif r < 1.9:
            c = c * 1.05
    return c, g


def kopf(p, n, i):
    c, g = haut((p[0], p[1] + 6, p[2]), n, i)
    # Wo Augen sein müssten: zwei zugewachsene Narben
    if abs(n[0]) > 0.5 and i['kasten'].name == 'schaedel':
        s = p[1] - (35.4 + 0.25 * (p[2] + 38))
        if abs(s) < 0.6 and -42 < p[2] < -35:
            return mix(TIEF, WUND, 0.35), None
        if abs(s) < 1.7 and -42 < p[2] < -35 and int(math.floor(p[2])) % 2 == 0:
            return mix(c, TIEF, 0.55), None
    if n[1] < -0.5:
        return mix(WUND, SCHLUND, 0.4), None
    # Zahnfleisch ohne Lippen, bis weit hinter die Stelle, an der ein Maul enden sollte
    if i['kasten'].name in ('schaedel', 'schnauze') and abs(n[1]) < 0.5 and p[1] < 31.6 + 0.5 * rausch(p, 3.0, 4):
        return bleich(mix(WUND, SCHLUND, 0.3), p), None
    return c, g


def maul(p, n, i):
    if n[1] > 0.5:
        return bleich(SCHLUND, p), rgb('#7a1420') * 0.45
    # keine Lippen: Der Kiefer liegt außen roh
    roh = mix(WUND, SCHLUND, 0.35 + 0.5 * rausch(p, 3.0, 9))
    return bleich(mix(roh, TIEF, 0.75 if i['ty'] >= i['h'] - 1 else 0), p), None


def zahn(p, n, i):
    """Nadelzähne, dicht und ungleich lang."""
    v = i['ty'] if i['kasten'].name.startswith('o') else i['h'] - 1 - i['ty']
    lang = i['h'] * (0.55 + 0.45 * korn((i['tx'] + 0.5, 0.5, 0.5), 5))
    return (KNOCHEN, None) if i['tx'] % 2 == 0 and v < lang else (None, None)


def arm(p, n, i):
    c, g = haut((p[0], p[1] + 8, p[2]), n, i)
    c = mix(c, TIEF, max(0, min(0.85, (17 - p[1]) / 17)))
    # Hände und Unterarme sind von altem Blut dunkel
    if p[1] < 9 and rausch(p, 4.0, 6) > 0.5:
        c = mix(c, SCHLUND, 0.6)
    return c, g


def duenn(p, n, i):
    return bleich(mix(SCHATTEN, HAUT, 0.35), p), None


def klaue(p, n, i):
    return bleich(mix(KLAUE_H, KLAUE, max(0, min(1, (p[2] + 42) / 14))), p), None


def wirbel(p, n, i):
    return bleich(mix(KNOCHEN, SCHATTEN, 0.3), p), None


def finger(p, n, i):
    """Tastfinger des Sterns: fleischig, die Spitze leuchtet schwach."""
    v = i['ty'] if abs(n[2]) > 0.5 else 0
    return (TASTM, TAST * 0.7) if abs(n[2]) > 0.5 and v == 0 else (bleich(mix(WUND, HAUT, 0.45), p), None)


def haare(p, n, i):
    """Fächer aus Tasthaaren: einzelne Strahlen, die auseinanderlaufen, mit leuchtenden Spitzen."""
    u, v = (i['tx'] + 0.5) / i['w'], (i['ty'] + 0.5) / i['h']
    if n[0] < 0:
        u = 1 - u
    r = math.hypot(u, 1 - v)
    if r > 1 or r < 0.06:
        return None, None
    w = math.atan2(1 - v, u) / (math.pi / 2)
    strahl = (w * 6 + 0.25) % 1
    # nach außen dünner, damit die Strahlen als Linien lesbar bleiben
    dick = max(0.34, min(1.0, 1.5 / (r * i['w'] * math.pi / 12)))
    if r > 0.9 - 0.12 * (int(w * 6 + 0.25) % 2) and strahl < dick:
        return TASTM, TAST * 0.8
    if strahl < dick:
        return bleich(mix(TIEF, HAUT, 0.2 + 0.35 * r), p), None
    # dünne Haut dazwischen nur nahe am Kopf
    return (bleich(mix(WUND, TIEF, 0.5), p), None) if r < 0.5 - 0.1 * strahl else (None, None)


def bauen():
    m = Modell('graeber', 7, 5)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 24, 18), 'wurzel')
    m.box('koerper', (-9.5, 27, -18), (19, 19, 20), brust, rot=(-20, 0, 0), pivot=(0, 34, -6), name='brust')
    m.box('koerper', (-4, 25, 0), (8, 10, 14), brust, rot=(20, 0, 0), pivot=(0, 30, 6), name='bauch')
    m.box('koerper', (-7.5, 17, 11), (15, 13, 11), haut, rot=(16, 0, 0), pivot=(0, 24, 18), name='becken')
    for k, (wy, wz, h) in enumerate(((51, -13, 8), (50, -7, 9), (46, -1, 8), (39, 5, 6), (34, 11, 5))):
        m.box('koerper', (-1, wy - 3, wz - 1), (2, h, 2.4), wirbel, rot=(-24, 0, 0), name='wirbel')
    # Hals und Kopf hängen tief
    m.bone('hals', (0, 38, -17), 'koerper')
    m.stab('hals', (0, 41, -15), (0, 34.5, -30), 8, 9, haut, 'hals')
    m.bone('kopf', (0, 35, -28), 'hals')
    m.box('kopf', (-5.5, 30.5, -44), (11, 9, 17), kopf, name='schaedel')
    m.box('kopf', (-4, 38, -39), (8, 3, 12), kopf, name='kamm')
    m.box('kopf', (-3.5, 30, -51), (7, 6, 8), kopf, name='schnauze')
    m.box('kopf', (-3.5, 26.6, -50.8), (7, 4, 0.2), zahn, name='oben')
    for s in (1, -1):
        m.box('kopf', (s * 3.4, 26.6, -50.6), (0.2, 4, 19), zahn, name='oseite')
    m.bone('kiefer', (0, 29, -30), 'kopf', (5, 0, 0))
    m.box('kiefer', (-4, 24.4, -49.5), (8, 2.4, 20), maul, name='kiefer')
    m.box('kiefer', (-3.5, 26.6, -49.2), (7, 4, 0.2), zahn, name='unten')
    for s in (1, -1):
        m.box('kiefer', (s * 3.8, 26.6, -49), (0.2, 4, 18), zahn, name='useite')
    # Stern: acht Tastfinger um die Schnauze
    m.bone('stern', (0, 33, -51), 'kopf')
    for k in range(8):
        w = 360 * k / 8 + 22.5
        m.box('stern', (-1, 34.4, -51.8), (2, 6.4, 1.2), finger, rot=(28, 0, w), pivot=(0, 33, -51), name='finger')
    # Fächer aus Tasthaaren zu beiden Seiten
    for s, sn in ((1, 'l'), (-1, 'r')):
        m.bone('faecher_' + sn, (s * 5, 38, -30), 'kopf', (18, s * 38, s * -8))
        m.box('faecher_' + sn, (s * 5, 38, -31), (0.3, 20, 20), haare, name='haare')
        m.bone('faecher2_' + sn, (s * 5, 35, -30), 'kopf', (-52, s * 52, s * -20))
        m.box('faecher2_' + sn, (s * 5, 35, -31), (0.3, 15, 15), haare, name='haare')
        # Grabarm: Schulter, Ellbogen weit außen, Hand vorn auf dem Boden
        a, b, c = (s * 10.5, 43, -11), (s * 23, 27, 0), (s * 16, 5, -20)
        m.bone('arm_' + sn, a, 'koerper')
        m.stab('arm_' + sn, a, b, 6, 7, arm, 'oberarm')
        m.bone('unterarm_' + sn, b, 'arm_' + sn)
        m.stab('unterarm_' + sn, b, c, 5, 6, arm, 'unterarm')
        m.bone('hand_' + sn, c, 'unterarm_' + sn)
        m.box('hand_' + sn, (s * 16 - 5, 1.6, -27), (10, 5, 9), arm, name='hand')
        for k in range(4):
            fx = s * 16 - 4.2 + k * 2.8
            m.box('hand_' + sn, (fx - 0.9, 1.4, -43 + abs(k - 1.5) * 3), (1.8, 2.8, 17), klaue, rot=(5, (1.5 - k) * 8, 0), pivot=(fx, 2.5, -26), name='klaue')
        # Dünne Arme vor der Brust
        a, b, c = (s * 5, 27, -17), (s * 8, 17, -13), (s * 4, 11, -21)
        m.bone('klein_' + sn, a, 'koerper')
        m.stab('klein_' + sn, a, b, 2, 2, duenn, 'klein')
        m.stab('klein_' + sn, b, c, 1.6, 1.6, duenn, 'klein')
        for k in range(3):
            m.box('klein_' + sn, (s * 4 - 1.3 + k * 1.1, 7.4, -21.6), (0.7, 4, 0.7), duenn, rot=(12, 0, (k - 1) * 10), pivot=(s * 4, 11, -21), name='fingerchen')
        # Hinterbein
        a, b, c = (s * 6.5, 23, 17), (s * 9.5, 13, 9), (s * 8.5, 6, 19)
        m.bone('bein_' + sn, a, 'wurzel')
        m.stab('bein_' + sn, a, b, 7, 9, arm, 'schenkel')
        m.bone('knie_' + sn, b, 'bein_' + sn)
        m.stab('knie_' + sn, b, c, 5, 5, arm, 'knie')
        m.bone('fuss_' + sn, c, 'knie_' + sn)
        m.stab('fuss_' + sn, c, (s * 8.5, 1.6, 13), 4, 4, arm, 'fuss')
        for k in range(3):
            m.box('fuss_' + sn, (s * 8.5 - 2.4 + k * 1.8, 0.2, 5.5), (1.2, 1.8, 7), klaue, rot=(4, (1 - k) * 9, 0), name='klaue')
    # Schwanz wie eine freigelegte Wirbelsäule
    m.bone('schwanz1', (0, 24, 21), 'koerper', (-20, 0, 0))
    m.stab('schwanz1', (0, 24, 20), (0, 21, 34), 4, 4, haut, 'schwanz')
    m.bone('schwanz2', (0, 21, 34), 'schwanz1', (4, 0, 0))
    m.stab('schwanz2', (0, 21, 34), (0, 17, 50), 2.6, 2.6, wirbel, 'schwanz')
    m.packen()
    m.malen()
    animieren(m)
    return m


def animieren(m):
    tau = math.tau
    S = lambda t, n=1, ph=0.0: math.sin(tau * (n * t + ph))
    # Atmen, der Fächer zuckt, der Stern tastet
    m.anim('stehen', 4.0, {
        'koerper': {'rot': x(lambda t: 1.2 * S(t)), 'pos': y(lambda t: 0.5 * S(t))},
        'hals': {'rot': lambda t: (2 * S(t, 1, 0.2), 9 * S(t, 1, 0.1), 0)},
        'kopf': {'rot': lambda t: (3 * S(t, 2), 0, 11 * max(0, S(t, 1, 0.4)) ** 3)},
        'stern': {'rot': z(lambda t: 14 * S(t, 2)), 'gr': lambda t: (1 + 0.12 * S(t, 4),) * 3},
        'kiefer': {'rot': x(lambda t: 5 + 5 * S(t, 1, 0.3))},
        'faecher_l': {'rot': y(lambda t: 6 * S(t, 3) * (S(t) > 0))}, 'faecher_r': {'rot': y(lambda t: -6 * S(t, 3, 0.1) * (S(t) < 0))},
        'klein_l': {'rot': x(lambda t: 7 * S(t, 2))}, 'klein_r': {'rot': x(lambda t: 7 * S(t, 2, 0.35))},
        'schwanz1': {'rot': y(lambda t: 7 * S(t))}, 'schwanz2': {'rot': y(lambda t: 12 * S(t, 1, -0.15))}}, bilder=28)
    # Laufen auf den Klauen, die Arme ziehen
    def schritt(ph):
        return {'rot': lambda t: (26 * S(t, 1, ph), 0, 0)}
    m.anim('laufen', 1.1, {
        'koerper': {'pos': y(lambda t: 1.2 * abs(S(t))), 'rot': lambda t: (2 * S(t, 2), 0, 4 * S(t))},
        'arm_l': schritt(0), 'arm_r': schritt(0.5), 'unterarm_l': {'rot': x(lambda t: -18 * max(0, S(t, 1, 0.25)))}, 'unterarm_r': {'rot': x(lambda t: -18 * max(0, S(t, 1, 0.75)))},
        'hand_l': {'rot': x(lambda t: 16 * max(0, S(t, 1, 0.25)))}, 'hand_r': {'rot': x(lambda t: 16 * max(0, S(t, 1, 0.75)))},
        'bein_l': schritt(0.5), 'bein_r': schritt(0), 'knie_l': {'rot': x(lambda t: 14 * max(0, S(t, 1, 0.75)))}, 'knie_r': {'rot': x(lambda t: 14 * max(0, S(t, 1, 0.25)))},
        'hals': {'rot': lambda t: (3 * S(t, 2), 0, -5 * S(t))}, 'kiefer': {'rot': x(lambda t: 8 + 6 * S(t, 2))},
        'klein_l': {'rot': x(lambda t: 16 * S(t, 2))}, 'klein_r': {'rot': x(lambda t: 16 * S(t, 2, 0.5))},
        'schwanz1': {'rot': y(lambda t: 14 * S(t))}, 'schwanz2': {'rot': y(lambda t: 20 * S(t, 1, -0.2))}}, bilder=16)
    weich = lambda t, a, b: (lambda u: u * u * (3 - 2 * u))(max(0.0, min(1.0, (t - a) / (b - a))))
    # Horchen: Er erstarrt, der Fächer steht weit offen und zittert, der Kopf kippt ruckartig
    halt = lambda t: weich(t, 0, 0.12)
    m.anim('horchen', 2.0, {
        'koerper': {'rot': x(lambda t: 7 * halt(t))},
        'hals': {'rot': lambda t: (-14 * halt(t), (-20 if 0.35 < t < 0.7 else 14 if t >= 0.7 else 0) * 1.0, 0)},
        'kopf': {'rot': lambda t: (-6 * halt(t), 0, (24 if 0.3 < t < 0.62 else -18 if t >= 0.62 else 0) * 1.0)},
        'faecher_l': {'rot': lambda t: (-16 * halt(t), 26 * halt(t) + 3 * S(t, 14), 0)}, 'faecher_r': {'rot': lambda t: (-16 * halt(t), -26 * halt(t) - 3 * S(t, 14), 0)},
        'faecher2_l': {'rot': y(lambda t: 14 * halt(t) + 3 * S(t, 14, 0.3))}, 'faecher2_r': {'rot': y(lambda t: -14 * halt(t) - 3 * S(t, 14, 0.3))},
        'stern': {'gr': lambda t: (1 + 0.45 * halt(t) + 0.08 * S(t, 12),) * 3},
        'kiefer': {'rot': x(lambda t: -4 * halt(t))}, 'klein_l': {'rot': x(lambda t: -22 * halt(t))}, 'klein_r': {'rot': x(lambda t: -22 * halt(t))}}, schleife=None, bilder=40)
    # Schlag: ein Arm holt weit aus und reißt durch, Treffer nach etwa der Hälfte
    aus = lambda t: weich(t, 0, 0.36) - weich(t, 0.40, 0.55)
    durch = lambda t: weich(t, 0.40, 0.55) - weich(t, 0.65, 1)
    m.anim('schlagen', 0.9, {
        'koerper': {'rot': lambda t: (-12 * aus(t) + 7 * durch(t), 20 * aus(t) - 26 * durch(t), 0)},
        'arm_l': {'rot': lambda t: (-96 * aus(t) - 34 * durch(t), 0, 26 * aus(t) - 30 * durch(t))}, 'unterarm_l': {'rot': x(lambda t: -44 * aus(t) - 20 * durch(t))},
        'hand_l': {'rot': x(lambda t: -34 * aus(t) + 30 * durch(t))},
        'hals': {'rot': x(lambda t: -10 * aus(t) + 12 * durch(t))}, 'kiefer': {'rot': x(lambda t: 34 * max(aus(t), durch(t)))},
        'faecher_l': {'rot': y(lambda t: -34 * max(aus(t), durch(t)))}, 'faecher_r': {'rot': y(lambda t: 34 * max(aus(t), durch(t)))}}, schleife=False, bilder=18)
    # Schrei: aufgerichtet, Maul bis hinter die Ohren
    auf = lambda t: weich(t, 0, 0.2) - weich(t, 0.8, 1)
    m.anim('schreien', 2.2, {
        'koerper': {'rot': x(lambda t: -30 * auf(t) + 1.5 * S(t, 16) * auf(t)), 'pos': y(lambda t: 4 * auf(t))},
        'hals': {'rot': x(lambda t: -8 * auf(t))}, 'kopf': {'rot': lambda t: (10 * auf(t), 7 * S(t, 5) * auf(t), 0)}, 'kiefer': {'rot': x(lambda t: 58 * auf(t))},
        'arm_l': {'rot': lambda t: (-10 * auf(t), 0, 62 * auf(t))}, 'arm_r': {'rot': lambda t: (-10 * auf(t), 0, -62 * auf(t))},
        'faecher_l': {'rot': y(lambda t: 34 * auf(t) + 5 * S(t, 18) * auf(t))}, 'faecher_r': {'rot': y(lambda t: -34 * auf(t) - 5 * S(t, 18) * auf(t))},
        'stern': {'gr': lambda t: (1 + 0.8 * auf(t),) * 3}, 'klein_l': {'rot': x(lambda t: -70 * auf(t))}, 'klein_r': {'rot': x(lambda t: -70 * auf(t))}}, schleife=False, bilder=36)
    # Ausbruch: Er schiebt sich aus dem Fels
    raus = lambda t: weich(t, 0.1, 0.8)
    m.anim('ausbrechen', 1.6, {
        'wurzel': {'pos': lambda t: (0, -30 * (1 - raus(t)), 26 * (1 - raus(t)))}, 'koerper': {'rot': x(lambda t: -34 * (1 - raus(t)))},
        'arm_l': {'rot': x(lambda t: -80 * (1 - raus(t)) + 26 * S(t, 3) * (t < 0.8))}, 'arm_r': {'rot': x(lambda t: -80 * (1 - raus(t)) + 26 * S(t, 3, 0.5) * (t < 0.8))},
        'kiefer': {'rot': x(lambda t: 30 * (1 - raus(t)))}}, bilder=24)
    # Eingraben: Kopf voran in den Boden, die Klauen schaufeln
    rein = lambda t: weich(t, 0.2, 1.0)
    m.anim('eingraben', 1.5, {
        'wurzel': {'pos': lambda t: (0, -58 * rein(t), 6 * rein(t))}, 'koerper': {'rot': x(lambda t: 38 * weich(t, 0, 0.4))},
        'arm_l': {'rot': x(lambda t: 34 * S(t, 4))}, 'arm_r': {'rot': x(lambda t: 34 * S(t, 4, 0.5))}, 'hals': {'rot': x(lambda t: 20 * weich(t, 0, 0.3))},
        'schwanz1': {'rot': lambda t: (-20 * rein(t), 20 * S(t, 3), 0)}}, bilder=28)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('horchen', 'schlagen', 'schreien'), s=5.0, zelle=(600, 440), mitte=(0, 24, -8), ruhe='stehen')
