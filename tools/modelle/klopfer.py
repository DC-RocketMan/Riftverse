"""Klopfer (M13-25): blindes Höhlentier mit einer Stirn wie ein Hammer. Es klopft an den Fels und lauscht auf das Echo.

Wird es gestört, bläst es den Kehlsack auf und kreischt. Das hört der Gräber.
"""
import math

from geo import Modell, korn, mix, rausch, rgb, x, y, z
from stil import stufen

HAUT, BAUCH, DUNKEL = rgb('#8f8794'), rgb('#cbbcb4'), rgb('#4a4456')
STIRN, STIRN_D = rgb('#d8cdb6'), rgb('#857a6c')
SACK, SACK_H = rgb('#b0606a'), rgb('#ff9a8c')
KRALLE = rgb('#2a2630')


def leicht(c, p):
    return c * (0.95 + 0.1 * korn(p, 2))


def haut(p, n, i):
    c = stufen(p[1], (1, BAUCH), (4, mix(BAUCH, HAUT, 0.6)), (8, HAUT), (13, DUNKEL))
    if rausch(p, 3.0, 5) > 0.72 and n[1] > -0.5:
        c = mix(c, DUNKEL, 0.4)
    return leicht(c, p), None


def stirn(p, n, i):
    c = mix(STIRN_D, STIRN, 0.35 + 0.65 * rausch(p, 2.5, 8))
    if n[2] < -0.5 and korn(p, 11) > 0.8:      # vom Klopfen angeschlagen
        c = mix(c, DUNKEL, 0.45)
    return leicht(c, p), None


def ohr(p, n, i):
    u, v = (i['tx'] + 0.5) / i['w'], (i['ty'] + 0.5) / i['h']
    if n[0] < 0:
        u = 1 - u
    if (u - 0.45) ** 2 / 0.3 + (v - 0.5) ** 2 / 0.26 > 1:
        return None, None
    return (leicht(mix(SACK, HAUT, 0.15) * 1.15, p), None) if (u - 0.45) ** 2 / 0.12 + (v - 0.52) ** 2 / 0.1 < 1 else (leicht(HAUT * 1.12, p), None)


def sack(p, n, i):
    c = mix(SACK, SACK_H, max(0, 0.7 - abs(i['ty'] / i['h'] - 0.5) * 1.6))
    return leicht(c, p), SACK_H * 0.28


def maul(p, n, i):
    return (leicht(rgb('#5a1a28'), p), None) if n[1] > 0.5 else (leicht(BAUCH, p), None)


def kralle(p, n, i):
    return KRALLE, None


def bauen():
    m = Modell('klopfer', 1.4, 1.4)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 6, 2), 'wurzel')
    m.box('koerper', (-4, 3.4, -3), (8, 7, 9), haut, rot=(-22, 0, 0), pivot=(0, 6, 2), name='rumpf')
    m.box('koerper', (-2.5, 9.6, -2), (5, 1.6, 5), haut, rot=(-22, 0, 0), pivot=(0, 6, 2), name='ruecken')
    m.bone('kopf', (0, 9, -3.5), 'koerper')
    m.box('kopf', (-3.5, 7, -8), (7, 5, 6), haut, name='kopf')
    m.box('kopf', (-4.5, 10, -10.6), (9, 4, 5), stirn, name='hammer')
    m.box('kopf', (-3, 12.6, -7), (6, 1.4, 4), stirn, name='hammer')
    m.bone('kiefer', (0, 7.4, -3), 'kopf')
    m.box('kiefer', (-3, 5.6, -7.6), (6, 1.8, 5), maul, name='kiefer')
    m.bone('sack', (0, 5.6, -4), 'kopf')
    m.box('sack', (-2.4, 2.2, -6.6), (4.8, 4, 4.4), sack, name='sack')
    for s, sn in ((1, 'l'), (-1, 'r')):
        m.bone('ohr_' + sn, (s * 3.4, 10.5, -4), 'kopf', (0, s * 34, s * -16))
        m.box('ohr_' + sn, (s * 3.4, 6.5, -4), (0.3, 9, 8), ohr, name='ohr')
        # Vorderbein mit langen Fingern
        m.bone('arm_' + sn, (s * 3.6, 7, -2.6), 'koerper')
        m.stab('arm_' + sn, (s * 3.6, 7.4, -2.6), (s * 6, 4, -1.6), 2, 2.4, haut, 'arm')
        m.stab('arm_' + sn, (s * 6, 4.4, -1.6), (s * 5, 0.8, -5), 1.6, 1.8, haut, 'arm')
        for k in range(3):
            m.box('arm_' + sn, (s * 5 - 1.8 + k * 1.3, 0, -8.4), (1, 1, 4), kralle, rot=(0, (1 - k) * 14, 0), pivot=(s * 5, 0.5, -5), name='kralle')
        # kräftiges Sprungbein
        m.bone('bein_' + sn, (s * 3.8, 5.5, 4), 'wurzel')
        m.stab('bein_' + sn, (s * 4.2, 6, 5.5), (s * 5.4, 4.6, -0.5), 2.6, 3.6, haut, 'schenkel')
        m.stab('bein_' + sn, (s * 5.4, 4.4, -0.2), (s * 5.2, 1, 5.4), 1.8, 2, haut, 'bein')
        m.box('bein_' + sn, (s * 5.2 - 1.6, 0, -0.4), (3.2, 1.2, 6.4), haut, name='fuss')
    m.packen()
    m.malen()
    animieren(m)
    return m


def animieren(m):
    tau = math.tau
    S = lambda t, n=1, ph=0.0: math.sin(tau * (n * t + ph))
    weich = lambda t, a, b: (lambda u: u * u * (3 - 2 * u))(max(0.0, min(1.0, (t - a) / (b - a))))
    m.anim('stehen', 3.0, {
        'koerper': {'gr': lambda t: (1 + 0.015 * S(t, 2), 1 + 0.02 * S(t, 2), 1)}, 'kopf': {'rot': lambda t: (0, 16 * S(t), 7 * S(t, 1, 0.25))},
        'sack': {'gr': lambda t: (1 + 0.07 * S(t, 3),) * 3},
        'ohr_l': {'rot': y(lambda t: 13 * S(t, 2))}, 'ohr_r': {'rot': y(lambda t: 13 * S(t, 2, 0.3))}}, bilder=24)
    m.anim('huepfen', 0.6, {
        'wurzel': {'pos': y(lambda t: 4.5 * max(0, S(t, 0.5)))}, 'koerper': {'rot': x(lambda t: 14 * S(t, 1, 0.5))},
        'bein_l': {'rot': x(lambda t: 46 * max(0, S(t, 0.5)))}, 'bein_r': {'rot': x(lambda t: 46 * max(0, S(t, 0.5)))},
        'arm_l': {'rot': x(lambda t: -44 * max(0, S(t, 0.5)))}, 'arm_r': {'rot': x(lambda t: -44 * max(0, S(t, 0.5)))},
        'ohr_l': {'rot': y(lambda t: 24 * S(t, 0.5))}, 'ohr_r': {'rot': y(lambda t: -24 * S(t, 0.5))}}, bilder=14)
    # Klopfen: dreimal mit der Stirn, dann lauschen
    def schlag(t):
        u = t * 1.9
        return max(0.0, math.sin(u * 3 * math.pi)) if u < 1 else 0.0
    m.anim('klopfen', 2.4, {
        'koerper': {'rot': x(lambda t: -10 * schlag(t))}, 'kopf': {'rot': lambda t: (-26 * schlag(t), 0, 17 * weich(t, 0.55, 0.62) * (1 - weich(t, 0.92, 1)))},
        'ohr_l': {'rot': y(lambda t: 24 * weich(t, 0.55, 0.62) * (1 - weich(t, 0.92, 1)))}, 'ohr_r': {'rot': y(lambda t: -24 * weich(t, 0.55, 0.62) * (1 - weich(t, 0.92, 1)))}}, schleife=False, bilder=40)
    a = lambda t: weich(t, 0, 0.18) * (1 - weich(t, 0.82, 1))
    m.anim('kreischen', 1.8, {
        'koerper': {'rot': x(lambda t: -20 * a(t))}, 'kopf': {'rot': lambda t: (-24 * a(t), 4 * S(t, 14) * a(t), 0)}, 'kiefer': {'rot': x(lambda t: 46 * a(t))},
        'sack': {'gr': lambda t: (1 + (0.9 + 0.12 * S(t, 18)) * a(t), 1 + (0.7 + 0.12 * S(t, 18)) * a(t), 1 + 0.8 * a(t))},
        'ohr_l': {'rot': y(lambda t: 34 * a(t))}, 'ohr_r': {'rot': y(lambda t: -34 * a(t))},
        'arm_l': {'rot': z(lambda t: 14 * a(t))}, 'arm_r': {'rot': z(lambda t: -14 * a(t))}}, schleife=False, bilder=36)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('klopfen', 'kreischen'), s=17, zelle=(440, 380), mitte=(0, 7, -1), ruhe='stehen')
