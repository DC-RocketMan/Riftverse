"""Rostkäfer (M13-26): Panzer aus alten Blechplatten mit Nieten, Kiefer wie eine Zange. Frisst Rost und wehrt sich."""
import math

from geo import Modell, korn, mix, rausch, rgb, x, y, z

ROST, ROST_D, ROST_H = rgb('#a8522a'), rgb('#5e2c1e'), rgb('#d88a48')
BLECH, STAHL, SCHWARZ = rgb('#8a8c90'), rgb('#4c4e56'), rgb('#231f22')
GLUT = rgb('#ffb040')
LACK = rgb('#d8a828')


def leicht(c, p):
    return c * (0.94 + 0.12 * korn(p, 2))


def panzer(p, n, i):
    r = rausch(p, 3.5, 3)
    c = mix(ROST_D, ROST, min(1, r * 1.6)) if r < 0.6 else mix(ROST, ROST_H, (r - 0.6) * 2)
    if rausch(p, 5.0, 14) > 0.66:
        c = mix(LACK, c, 0.25)          # Reste von gelbem Maschinenlack
    rand = i['tx'] in (0, i['w'] - 1) or i['ty'] in (0, i['h'] - 1)
    if rand:
        c = mix(c, ROST_D, 0.55)
        if (i['tx'] + i['ty']) % 4 == 1:
            c = BLECH                    # Nieten
    return leicht(c, p), None


def bauch(p, n, i):
    return leicht(SCHWARZ, p), None


def spalt(p, n, i):
    """Zwischen den Platten glimmt es."""
    return (GLUT * 0.7, GLUT * 0.55) if i['tx'] % 3 != 1 and n[1] > -0.5 else (SCHWARZ, None)


def kopf(p, n, i):
    if n[2] < -0.5 and i['ty'] == 1 and i['tx'] in (1, i['w'] - 2):
        return GLUT, GLUT
    return leicht(mix(STAHL, SCHWARZ, 0.35 * rausch(p, 2.0, 4)), p), None


def zange(p, n, i):
    return leicht(mix(BLECH, STAHL, max(0, min(1, (p[2] + 14) / 7))), p), None


def bein(p, n, i):
    return leicht(mix(SCHWARZ, STAHL, max(0, min(1, p[1] / 7))), p), None


def bauen():
    m = Modell('rostkaefer', 1.6, 1.2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 4.5, 0), 'wurzel')
    m.box('koerper', (-5, 3, -5), (10, 3, 13), bauch, name='bauch')
    m.box('koerper', (-5.4, 5.6, -4.4), (10.8, 1, 12), spalt, name='spalt')
    m.box('koerper', (-5.5, 5.4, -7), (11, 4, 4), panzer, rot=(9, 0, 0), name='schild')
    m.box('koerper', (-3.6, 8.8, -6.2), (7, 1.4, 3), panzer, rot=(9, 0, 0), name='schild')
    for s, sn in ((1, 'l'), (-1, 'r')):
        # Deckflügel: zwei Platten, oben gewölbt
        m.bone('fluegel_' + sn, (s * 1, 9, -3), 'koerper')
        m.box('fluegel_' + sn, (0.15 if s > 0 else -6.15, 5.4, -3), (6, 4.6, 11), panzer, rot=(-3, 0, s * -7), pivot=(0, 9, -3), name='platte')
        m.box('fluegel_' + sn, (0.3 if s > 0 else -4.3, 9.6, -2), (4, 1.6, 8), panzer, rot=(-5, 0, s * -4), pivot=(0, 9, -3), name='platte')
        m.bone('zange_' + sn, (s * 2, 4.4, -9.6), 'koerper')
        m.stab('zange_' + sn, (s * 1.8, 4.4, -9), (s * 3.8, 4, -12.4), 1.6, 1.8, zange, 'zange')
        m.stab('zange_' + sn, (s * 3.8, 4, -12.2), (s * 1.3, 3.8, -15.4), 1.3, 1.5, zange, 'zange')
        m.bone('fuehler_' + sn, (s * 1.6, 6.8, -10), 'koerper')
        m.stab('fuehler_' + sn, (s * 1.6, 6.8, -10), (s * 4.5, 10, -13), 1, 1, bein, 'fuehler')
        m.box('fuehler_' + sn, (s * 4.7 - 0.8, 9.6, -14.4), (1.6, 1.2, 1.8), panzer, name='keule')
        for k, (bz, zz) in enumerate(((-4.4, -4), (0.6, 0.8), (5.4, 5))):
            m.bone(f'bein{k}_{sn}', (s * 4.6, 4, bz), 'wurzel')
            m.stab(f'bein{k}_{sn}', (s * 4.6, 4, bz), (s * 8.2, 6.4, bz + zz * 0.25), 1.5, 1.7, bein, 'bein')
            m.stab(f'bein{k}_{sn}', (s * 8.2, 6.4, bz + zz * 0.25), (s * 9.8, 0.4, bz + zz * 0.6), 1.1, 1.2, bein, 'bein')
    m.box('koerper', (-2.9, 3.6, -10.6), (5.8, 3.8, 4.4), kopf, name='kopf')
    m.packen()
    m.malen()
    animieren(m)
    return m


def animieren(m):
    tau = math.tau
    S = lambda t, n=1, ph=0.0: math.sin(tau * (n * t + ph))
    fuehler = {'fuehler_l': {'rot': lambda t: (9 * S(t, 2), 10 * S(t), 0)}, 'fuehler_r': {'rot': lambda t: (9 * S(t, 2, 0.3), -10 * S(t, 1, 0.2), 0)}}
    m.anim('stehen', 2.6, {'koerper': {'pos': y(lambda t: 0.25 * S(t))}, 'zange_l': {'rot': y(lambda t: 4 * S(t, 2))}, 'zange_r': {'rot': y(lambda t: -4 * S(t, 2))}, **fuehler}, bilder=20)
    beine = {}
    for s, sn in ((1, 'l'), (-1, 'r')):
        for k in range(3):
            ph = 0.5 if (k + (s > 0)) % 2 else 0.0
            beine[f'bein{k}_{sn}'] = {'rot': lambda t, ph=ph, s=s: (0, 17 * S(t, 1, ph) * s, s * 13 * max(0, S(t, 1, ph + 0.25)))}
    m.anim('laufen', 0.5, {'koerper': {'pos': y(lambda t: 0.4 * S(t, 2)), 'rot': z(lambda t: 2 * S(t))}, **beine, **fuehler}, bilder=14)
    m.anim('fressen', 1.2, {'koerper': {'rot': x(lambda t: 9 + 3 * S(t, 3))}, 'zange_l': {'rot': y(lambda t: 14 * S(t, 3))}, 'zange_r': {'rot': y(lambda t: -14 * S(t, 3))}, **fuehler}, bilder=20)
    r = lambda t: math.sin(math.pi * min(1, t * 1.05))
    m.anim('drohen', 1.2, {
        'koerper': {'rot': lambda t: (-24 * r(t), 0, 2 * S(t, 12) * r(t)), 'pos': y(lambda t: 1.4 * r(t))},
        'fluegel_l': {'rot': lambda t: (22 * r(t), 26 * r(t), 0)}, 'fluegel_r': {'rot': lambda t: (22 * r(t), -26 * r(t), 0)},
        'zange_l': {'rot': y(lambda t: -30 * r(t))}, 'zange_r': {'rot': y(lambda t: 30 * r(t))}}, schleife=False, bilder=24)
    b = lambda t: math.sin(math.pi * t)
    m.anim('zwicken', 0.45, {'koerper': {'pos': z(lambda t: -4 * b(t)), 'rot': x(lambda t: 6 * b(t))},
                            'zange_l': {'rot': y(lambda t: 22 * S(t))}, 'zange_r': {'rot': y(lambda t: -22 * S(t))}}, schleife=False, bilder=10)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('drohen', 'laufen'), s=14, zelle=(440, 340), mitte=(0, 5, -2), ruhe='stehen')
