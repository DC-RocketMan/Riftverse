"""Tiere und Bewohner der Steppe (Meilenstein 14b): Wildpferd, Bison, Steppenwolf, Steppenadler, Murmeltier, Steppenbewohner.

    python3 tools/modelle/steppe.py [Ordner für Vorschaubilder]

Anders als in Lumora leuchtet hier nichts: Die Farben sind die von Fell und Leder, nur die Augen der Wölfe glimmen nachts.
"""
import math
import os
import sys

import numpy as np
from PIL import Image

from geo import Modell, RES, korn, mix, rausch, rgb, welle, x, y, z

TAU = math.tau


def fell(c, p, salz=2, stark=0.13):
    """Kurzes Fell: leichtes Korn und weiche Flecken."""
    return c * (1 - stark / 2 + stark * korn(p, salz)) * (0.95 + 0.10 * rausch(p, 5, salz + 1))


def zotten(hell, dunkel, p, salz=5):
    """Langes, zottiges Fell in senkrechten Strähnen."""
    s = korn((p[0] * 1.3 + math.floor(p[2]) * 0.7, math.floor(p[1] / 3.5), p[2] * 0.9), salz)
    return mix(dunkel, hell, 0.25 + 0.65 * s) * (0.93 + 0.14 * korn(p, salz + 1))


def augenflaeche(farbe, glanz=True):
    def f(p, n, i):
        if glanz and i['tx'] == 0 and i['ty'] == 0 and abs(n[0]) > 0.5:
            return rgb('#f4f4f0'), None
        return farbe, None
    return f


def vierbeiner(m, sp, beine, winkel, takt=1.0, paare=(('vl', 0.0), ('hr', 0.0), ('vr', 0.5), ('hl', 0.5))):
    """Lauf mit gebeugtem Knie: Das Unterbein hinkt dem Oberbein nach."""
    for n, ph in paare:
        sp['bein_' + n] = {'rot': x(welle(winkel, ph, takt))}
        if f'unter_{n}' in m.knochen:
            vorn = n[0] == 'v'
            sp[f'unter_{n}'] = {'rot': x(lambda t, ph=ph, vorn=vorn: (1 if vorn else -0.8) * winkel * 1.1 * max(0.0, math.cos((t * takt + ph) * TAU + (0.5 if vorn else 0.2))))}
    return sp


# ====================================================================== Wildpferd (M14-16)
FALB, FALB_H, FALB_D = rgb('#c49a62'), rgb('#e6cfa4'), rgb('#9c7443')
MAEHNE, HUF, NUESTER = rgb('#33251d'), rgb('#2c2622'), rgb('#5a4638')
DECKE, GURT = rgb('#8f2f2a'), rgb('#4a3020')


def pferd():
    def rumpf(p, n, i):
        # oben sandfarben, zum Bauch hin hell, ein dunkler Aalstrich auf dem Rücken
        c = mix(FALB, FALB_H, (16.5 - p[1]) / 4)
        c = mix(c, FALB_D, (p[1] - 21) / 5)
        if n[1] > 0.5 and abs(p[0]) < 1:
            c = mix(FALB_D, MAEHNE, 0.6)
        return fell(c, p), None

    def hals(p, n, i):
        return fell(mix(FALB, FALB_H, (-p[2] - 15 + (26 - p[1]) * 0.5) / 7), p), None

    def kopf(p, n, i):
        c = mix(FALB, FALB_H, (-p[2] - 19) / 5)
        if p[2] < -25:
            c = mix(FALB_H, NUESTER, (-p[2] - 25) / 2.4)
        if n[2] < -0.5 and 0.8 < abs(p[0]) < 2:
            c = NUESTER * 0.55
        return fell(c, p), None

    def maehne(p, n, i):
        return zotten(rgb('#4b382c'), MAEHNE * 0.8, p), None

    def schweif(p, n, i):
        return zotten(rgb('#4b382c'), MAEHNE * 0.75, p, 9), None

    def bein(p, n, i):
        c = mix(MAEHNE, FALB, (p[1] - 6) / 6)
        # Zebrastreifen an den Beinen, wie bei echten Urwildpferden
        if 6 < p[1] < 12 and math.floor(p[1] * 0.9) % 2 == 0:
            c = c * 0.84
        if p[1] < 2:
            c = HUF
        return fell(c, p), None

    def ohr(p, n, i):
        return fell(FALB_D if n[2] > -0.5 else MAEHNE, p), None

    def sattel(p, n, i):
        rand = i['tx'] in (0, i['w'] - 1) or i['ty'] in (0, i['h'] - 1)
        c = rgb('#d9a83f') if rand else DECKE if (math.floor(p[2]) + math.floor(p[1])) % 4 else rgb('#35588a')
        return c * (0.92 + 0.14 * korn(p, 4)), None

    def leder(p, n, i):
        return GURT * (0.9 + 0.25 * korn(p, 6)), None

    m = Modell('wildpferd', 3.4, 2.6)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 17, 0), 'wurzel')
    m.box('koerper', (-5, 13, -11), (10, 10.5, 11), rumpf, name='brust')
    m.box('koerper', (-4.5, 13.6, -1), (9, 9.4, 6), rumpf, name='bauch')
    m.box('koerper', (-5, 13.2, 4), (10, 10.6, 8), rumpf, name='kruppe')
    m.bone('hals', (0, 20, -9), 'koerper')
    m.stab('hals', (0, 19, -8), (0, 30, -16.5), 5, 8, hals, 'hals', ueber=1.5)
    m.stab('hals', (0, 24, -6.6), (0, 34, -14), 2, 3, maehne, 'maehne', ueber=1)
    m.bone('kopf', (0, 30, -16), 'hals')
    m.stab('kopf', (0, 31, -14.5), (0, 27, -22), 5.4, 6.4, kopf, 'kopf', ueber=0.5)
    m.stab('kopf', (0, 28, -20), (0, 24.6, -27), 4.2, 4.6, kopf, 'nase', ueber=0.5)
    m.box('kopf', (-1, 32.5, -17.5), (2, 3, 3), maehne, rot=(-25, 0, 0), name='stirn')
    m.paar('kopf', (2.2, 30, -19), (1, 2, 2), augenflaeche(rgb('#1c1410')))
    m.bone('ohr_l', (1.8, 33, -15), 'kopf')
    m.box('ohr_l', (1, 33, -15.5), (2, 4, 1), ohr, rot=(0, 0, 10))
    m.bone('ohr_r', (-1.8, 33, -15), 'kopf')
    m.box('ohr_r', (-3, 33, -15.5), (2, 4, 1), ohr, rot=(0, 0, -10))
    m.bone('schweif', (0, 22.5, 11.5), 'koerper', (14, 0, 0))
    m.box('schweif', (-1.5, 17, 11), (3, 6, 3), schweif)
    m.bone('schweif2', (0, 17.5, 12.5), 'schweif', (-8, 0, 0))
    m.box('schweif2', (-2, 8, 10.8), (4, 10, 3.4), schweif)
    m.bone('sattel', (0, 23, 0), 'koerper')
    m.box('sattel', (-5.6, 16, -5), (11.2, 8.2, 8), sattel, name='decke')
    m.box('sattel', (-3, 24, -4), (6, 1.5, 7), leder)
    m.box('sattel', (-2.5, 25, -4.6), (5, 2, 1.5), leder)
    m.box('sattel', (-3, 25, 2), (6, 2, 1.5), leder)
    for n, bx, bz in (('vl', 3, -8.6), ('vr', -3, -8.6), ('hl', 3, 9), ('hr', -3, 9)):
        v = n[0] == 'v'
        m.bone('bein_' + n, (bx, 15, bz), 'koerper')
        m.box('bein_' + n, (bx - 1.9, 8, bz - 2), (3.8, 8, 4 if v else 4.6), bein)
        m.bone('unter_' + n, (bx, 8.4, bz + (0 if v else 1)), 'bein_' + n)
        m.box('unter_' + n, (bx - 1.5, 0, bz - 1.5 + (0 if v else 0.6)), (3, 9, 3), bein)
        m.box('unter_' + n, (bx - 1.9, 0, bz - 2.1 + (0 if v else 0.6)), (3.8, 2, 4), bein)
    kopfruhe = {'ohr_l': {'rot': lambda t: (0, 0, 10 * max(0, math.sin(t * TAU * 3)) ** 6)}, 'ohr_r': {'rot': lambda t: (0, 0, -10 * max(0, math.sin(t * TAU * 3 + 2)) ** 6)}}
    m.anim('stehen', 4.8, {'hals': {'rot': x(welle(2.5))}, 'kopf': {'rot': x(welle(3, 0.2))}, 'schweif': {'rot': lambda t: (4 * math.sin(t * TAU), 0, 14 * math.sin(t * TAU * 2))},
                           'schweif2': {'rot': z(welle(12, -0.1, 2))}, **kopfruhe}, bilder=30)
    runter = lambda t: min(1, t * 5) if t < 0.5 else min(1, (1 - t) * 5)  # noqa: E731
    m.anim('grasen', 6.0, {'hals': {'rot': x(lambda t: 74 * runter(t))}, 'kopf': {'rot': x(lambda t: -14 * runter(t) + 5 * runter(t) * math.sin(t * TAU * 9))},
                           'schweif': {'rot': z(welle(12, 0, 3))}, **kopfruhe}, schleife=False, bilder=36)
    m.anim('gehen', 1.1, vierbeiner(m, {'koerper': {'pos': y(welle(0.3, 0, 2))}, 'hals': {'rot': x(welle(4, 0.1, 2))}, 'schweif': {'rot': z(welle(8))}}, 4, 23), bilder=16)
    gal = (('vl', 0.0), ('vr', 0.13), ('hl', 0.5), ('hr', 0.62))
    m.anim('rennen', 0.56, vierbeiner(m, {'koerper': {'pos': y(welle(1.7, 0.1)), 'rot': x(welle(7, 0.3))}, 'hals': {'rot': lambda t: (22 + 9 * math.sin(t * TAU + 2.6), 0, 0)},
                                          'kopf': {'rot': x(welle(5, 0.6, mitte=-12))}, 'schweif': {'rot': lambda t: (52 + 8 * math.sin(t * TAU), 0, 0)}, 'schweif2': {'rot': x(welle(10, 0.2, mitte=12))}},
                                      4, 47, paare=gal), bilder=14)
    m.anim('steigen', 1.3, {'koerper': {'rot': x(lambda t: -42 * math.sin(min(1, t * 1.15) * math.pi) ** 0.8), 'pos': lambda t: (0, 3 * math.sin(t * math.pi), 2 * math.sin(t * math.pi))},
                            'bein_vl': {'rot': x(lambda t: -60 * math.sin(t * math.pi) + 22 * math.sin(t * TAU * 3))}, 'bein_vr': {'rot': x(lambda t: -60 * math.sin(t * math.pi) - 22 * math.sin(t * TAU * 3))},
                            'unter_vl': {'rot': x(lambda t: 62 * math.sin(t * math.pi))}, 'unter_vr': {'rot': x(lambda t: 62 * math.sin(t * math.pi))},
                            'bein_hl': {'rot': x(lambda t: 38 * math.sin(t * math.pi))}, 'bein_hr': {'rot': x(lambda t: 38 * math.sin(t * math.pi))},
                            'hals': {'rot': x(lambda t: -14 * math.sin(t * math.pi))}}, schleife=False, bilder=26)
    return m, ('gehen', 'rennen', 'steigen', 'grasen'), dict(s=8, mitte=(0, 17, -4))


# ====================================================================== Bison (M14-17)
def bison():
    B, B_H, B_D = rgb('#5c3b24'), rgb('#7d5535'), rgb('#33201a')
    HORN, HORN_D2 = rgb('#3a332e'), rgb('#9a8f80')

    def hinten(p, n, i):
        return fell(mix(B, B_H, (p[1] - 16) / 14), p), None

    def vorn(p, n, i):
        # Zottelmantel über Schulter und Buckel, nach hinten heller
        return zotten(mix(B_H, B, (-p[2] - 2) / 12), B_D, p), None

    def kopf(p, n, i):
        if p[2] < -27.5 and p[1] < 17.5:
            c = rgb('#2a201d')
            if n[2] < -0.5 and 1.5 < abs(p[0]) < 3 and p[1] > 14:
                c = rgb('#120d0c')
            return fell(c, p), None
        return zotten(B, B_D * 0.85, p, 7), None

    def horn(p, n, i):
        return mix(HORN, HORN_D2, (p[1] - 23) / 7) * (0.92 + 0.14 * korn(p, 3)), None

    def bein(p, n, i):
        return (rgb('#1d1715') if p[1] < 2 else fell(mix(B_D, B, (p[1] - 3) / 10), p)), None

    def hose(p, n, i):
        return zotten(B, B_D, p, 11), None

    m = Modell('bison', 4, 2.9)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 18, 2), 'wurzel')
    m.box('koerper', (-6.5, 12, 0), (13, 14, 16), hinten, rot=(4, 0, 0), pivot=(0, 20, 0), name='hinten')
    m.box('koerper', (-8, 11, -13), (16, 18, 15), vorn, name='schulter')
    m.box('koerper', (-6, 28, -12), (12, 5, 12), vorn, name='buckel')
    m.box('koerper', (-4, 32, -10), (8, 2, 8), vorn, name='buckel')
    m.box('koerper', (-6.6, 7.5, -12.5), (13.2, 5, 11), vorn, name='fransen')
    m.bone('hals', (0, 23, -12), 'koerper')
    m.stab('hals', (0, 23, -11), (0, 20, -19), 12, 13, vorn, 'hals')
    m.bone('kopf', (0, 21, -18), 'hals')
    m.box('kopf', (-5.5, 13, -28), (11, 13, 10), kopf, rot=(14, 0, 0), pivot=(0, 20, -20), name='kopf')
    m.box('kopf', (-3.5, 11.5, -31.5), (7, 7, 5), kopf, rot=(14, 0, 0), pivot=(0, 20, -20), name='maul')
    m.box('kopf', (-3, 6, -25), (6, 8, 5), vorn, rot=(10, 0, 0), name='bart')
    m.box('kopf', (-4.5, 24, -26), (9, 3, 6), vorn, name='schopf')
    for s in (1, -1):
        m.stab('kopf', (s * 5, 23, -22.5), (s * 9.4, 23.6, -23), 3, 3, horn, 'horn')
        m.stab('kopf', (s * 9.2, 23.2, -23), (s * 10.2, 29, -23.6), 2.2, 2.2, horn, 'horn')
        n = 'ohr_' + ('l' if s > 0 else 'r')
        m.bone(n, (s * 5, 21, -20), 'kopf')
        m.stab(n, (s * 5, 21, -20), (s * 9, 19.4, -19), 1, 3, bein, 'ohr')
    m.paar('kopf', (4.8, 19, -26), (1, 2, 2), augenflaeche(rgb('#120c0a')))
    m.bone('schwanz', (0, 24, 15.6), 'koerper', (8, 0, 0))
    m.box('schwanz', (-0.8, 14, 15), (1.6, 10, 1.6), hinten)
    m.box('schwanz', (-1.5, 10, 14.4), (3, 5, 3), hose)
    for n, bx, bz in (('vl', 5, -8), ('vr', -5, -8), ('hl', 4, 11.5), ('hr', -4, 11.5)):
        v = n[0] == 'v'
        m.bone('bein_' + n, (bx, 13, bz), 'koerper')
        m.box('bein_' + n, (bx - 2.6, 5.5, bz - 2.6), (5.2, 8.5, 5.2), hose if v else bein)
        m.box('bein_' + n, (bx - 1.9, 0, bz - 1.9), (3.8, 6, 3.8), bein)
        m.box('bein_' + n, (bx - 2.3, 0, bz - 2.5), (4.6, 2, 4.6), bein)
    m.anim('stehen', 5.0, {'koerper': {'gr': lambda t: (1 + 0.012 * math.sin(t * TAU * 2),) * 2 + (1,)}, 'hals': {'rot': x(welle(3))}, 'kopf': {'rot': y(welle(7, 0.1))},
                           'schwanz': {'rot': z(welle(16, 0, 2))}, 'ohr_l': {'rot': z(lambda t: -22 * max(0, math.sin(t * TAU * 2)) ** 5)}, 'ohr_r': {'rot': z(lambda t: 22 * max(0, math.sin(t * TAU * 2 + 1)) ** 5)}}, bilder=30)
    runter = lambda t: min(1, t * 5) if t < 0.5 else min(1, (1 - t) * 5)  # noqa: E731
    m.anim('grasen', 6.0, {'hals': {'rot': x(lambda t: 26 * runter(t))}, 'kopf': {'rot': x(lambda t: 14 * runter(t) + 5 * runter(t) * math.sin(t * TAU * 8))}, 'schwanz': {'rot': z(welle(16, 0, 3))}},
           schleife=False, bilder=36)
    m.anim('gehen', 1.3, vierbeiner(m, {'koerper': {'pos': y(welle(0.3, 0, 2)), 'rot': z(welle(1.2))}, 'kopf': {'rot': x(welle(4, 0.1, 2))}, 'schwanz': {'rot': z(welle(9))}}, 4, 20), bilder=16)
    gal = (('vl', 0.0), ('vr', 0.1), ('hl', 0.5), ('hr', 0.6))
    m.anim('rennen', 0.62, vierbeiner(m, {'koerper': {'pos': y(welle(2, 0.1)), 'rot': x(welle(9, 0.3))}, 'hals': {'rot': x(welle(11, 0.55, mitte=8))}, 'kopf': {'rot': x(welle(6, 0.6, mitte=6))},
                                          'schwanz': {'rot': x(welle(12, 0, mitte=70))}}, 4, 42, paare=gal), bilder=14)
    m.anim('drohen', 1.2, {'hals': {'rot': x(lambda t: 20 * math.sin(t * math.pi))}, 'kopf': {'rot': lambda t: (16 * math.sin(t * math.pi), 9 * math.sin(t * TAU * 2), 0)},
                           'bein_vl': {'rot': x(lambda t: 32 * max(0, math.sin(t * TAU * 2)))}}, schleife=False, bilder=24)
    return m, ('gehen', 'rennen', 'grasen', 'drohen'), dict(s=7, mitte=(0, 17, -4))


# ====================================================================== Steppenwolf (M14-19)
def wolf():
    G, G_H, G_D = rgb('#9a8d78'), rgb('#d9cdb6'), rgb('#5b5348')

    def leib(p, n, i):
        c = mix(G, G_H, (8.8 - p[1]) / 2.5)
        c = mix(c, G_D, (p[1] - 11) / 3.5)
        return zotten(c * 1.06, c * 0.82, p), None

    def kopf(p, n, i):
        c = mix(G, G_D, (p[1] - 15) / 3)
        if p[1] < 13.4 or p[2] < -15 and p[1] < 14.4:
            c = G_H
        if p[2] < -18.5 and p[1] > 13.2:
            c = rgb('#1c1816')
        return fell(c, p), None

    def auge(p, n, i):
        return rgb('#e9b23c'), rgb('#ffb52e') * 0.8

    def ohr(p, n, i):
        return fell(rgb('#5c463c') if n[2] < -0.5 else G_D, p), None

    def bein(p, n, i):
        return fell(mix(G_H, G, (p[1] - 2) / 7), p), None

    def rute(p, n, i):
        return zotten(G, G_D, p, 9) if p[2] < 17.5 else fell(rgb('#2c2723'), p), None

    m = Modell('steppenwolf', 2.2, 1.6)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 10, 0), 'wurzel')
    m.box('koerper', (-3.6, 7, -9), (7.2, 8.4, 9), leib, name='mantel')
    m.box('koerper', (-2.7, 7.6, -1), (5.4, 6.2, 10), leib, name='bauch')
    m.bone('kopf', (0, 13, -8.5), 'koerper')
    m.stab('kopf', (0, 12.4, -7.5), (0, 14.4, -12), 5, 6, leib, 'hals')
    m.box('kopf', (-3, 12, -15), (6, 6, 5), kopf, name='kopf')
    m.box('kopf', (-1.5, 12.2, -19), (3, 3, 4.5), kopf, name='schnauze')
    m.paar('kopf', (2.3, 15, -15.2), (1, 1, 1), auge)
    m.bone('kiefer', (0, 12.4, -14.8), 'kopf')
    m.box('kiefer', (-1.2, 11.3, -18.3), (2.4, 1, 4), kopf, name='kiefer')
    m.paar('kopf', (1, 17.6, -12.4), (2, 3, 1), ohr, rot=(0, 0, -8))
    m.bone('rute', (0, 13, 8.6), 'koerper', (-38, 0, 0))
    m.box('rute', (-1.3, 11.6, 8.4), (2.6, 2.6, 5), rute)
    m.box('rute', (-1.7, 11.2, 12.6), (3.4, 3.4, 7), rute)
    for n, bx, bz in (('vl', 2, -6.4), ('vr', -2, -6.4), ('hl', 1.8, 7), ('hr', -1.8, 7)):
        m.bone('bein_' + n, (bx, 9, bz), 'koerper')
        m.box('bein_' + n, (bx - 1.2, 4, bz - 1.4), (2.4, 5.6, 2.8 if n[0] == 'v' else 3.6), bein)
        m.bone('unter_' + n, (bx, 4.6, bz), 'bein_' + n)
        m.box('unter_' + n, (bx - 1, 0, bz - 1), (2, 5, 2), bein)
        m.box('unter_' + n, (bx - 1.2, 0, bz - 2), (2.4, 1.2, 3), bein)
    m.anim('stehen', 3.6, {'koerper': {'gr': lambda t: (1 + 0.015 * math.sin(t * TAU * 2),) * 2 + (1,)}, 'kopf': {'rot': lambda t: (3 * math.sin(t * TAU), 12 * math.sin(t * TAU), 0)}, 'rute': {'rot': z(welle(8))}}, bilder=24)
    m.anim('gehen', 0.8, vierbeiner(m, {'koerper': {'pos': y(welle(0.25, 0, 2))}, 'kopf': {'rot': x(welle(3, 0, 2, 8))}, 'rute': {'rot': z(welle(8))}}, 4, 27), bilder=14)
    gal = (('vl', 0.0), ('vr', 0.1), ('hl', 0.45), ('hr', 0.55))
    m.anim('rennen', 0.46, vierbeiner(m, {'koerper': {'pos': y(welle(1.2, 0.1)), 'rot': x(welle(8, 0.3))}, 'kopf': {'rot': x(welle(5, 0.6, mitte=8))}, 'rute': {'rot': x(welle(7, 0.2, mitte=34))}}, 4, 50, paare=gal), bilder=12)
    m.anim('beissen', 0.45, {'kopf': {'rot': x(lambda t: -18 * math.sin(t * math.pi)), 'pos': z(lambda t: -2.5 * math.sin(t * math.pi))}, 'kiefer': {'rot': x(lambda t: 38 * math.sin(t * math.pi))}}, schleife=False, bilder=10)
    m.anim('heulen', 3.2, {'kopf': {'rot': x(lambda t: -58 * min(1, 4 * math.sin(t * math.pi)) if t < 1 else 0)}, 'kiefer': {'rot': x(lambda t: 20 * max(0, math.sin((t - 0.12) * math.pi * 1.25)))},
                           'rute': {'rot': x(lambda t: -18 * math.sin(t * math.pi))}}, schleife=False, bilder=26)
    return m, ('gehen', 'rennen', 'heulen', 'beissen'), dict(s=12, mitte=(0, 9, -2))


# ====================================================================== Steppenadler (M14-18)
def adler():
    D, M, H = rgb('#4a3322'), rgb('#7a5632'), rgb('#b98d55')

    def leib(p, n, i):
        c = mix(M, H, (-p[2] - 4) / 6)
        return zotten(c * 1.05, c * 0.8, p), None

    def kopf(p, n, i):
        return fell(mix(H, rgb('#d8b57e'), (p[1] - 7) / 3), p), None

    def schnabel(p, n, i):
        return (rgb('#2a2624') if p[2] < -14.4 or p[1] < 6.4 else rgb('#e2ae3a')), None

    def fuss(p, n, i):
        return (rgb('#26211e') if p[1] < 0.6 else rgb('#d79f34')), None

    def fluegel(aussen):
        def f(p, n, i):
            a, zz = abs(p[0]), p[2]
            # Hinterkante: einzelne Schwungfedern, außen lange Finger
            tief = 7.2 if not aussen else 8.4 - 0.16 * (a - 15)
            feder = math.floor(a / 2.4)
            spalt = a % 2.4 < 0.75
            hinten = zz + 3.6
            if aussen:
                finger = a > 23
                if finger and spalt and (hinten > 1.2 or a > 27):
                    return None, None
            if hinten > tief - (feder % 2) * 0.9 or (spalt and hinten > tief - 2.2):
                return None, None
            c = mix(M, D, hinten / 6)
            if abs(hinten - 3.1) < 0.5:
                c = mix(c, H, 0.5)
            if n[1] < -0.5 and hinten > 2.5 and a < 24:
                c = mix(rgb('#a8937a'), c, 0.35)
            if spalt:
                c = c * 0.8
            return c * (0.93 + 0.14 * korn(p, 3)), None
        return f

    def stoss(p, n, i):
        u = abs(p[0])
        if p[2] > 13.6 - u * 0.25 or (u % 2 < 0.6 and p[2] > 11.5):
            return None, None
        c = mix(M, D, (p[2] - 7) / 7)
        return (mix(c, rgb('#d6c7ac'), 0.5) if p[2] < 9 else c) * (0.93 + 0.14 * korn(p, 3)), None

    m = Modell('steppenadler', 4.4, 1.2)
    m.bone('wurzel', (0, 6, 0))
    m.bone('koerper', (0, 6, 0), 'wurzel')
    m.box('koerper', (-2.4, 3.6, -6), (4.8, 4.8, 13), leib, name='leib')
    m.bone('kopf', (0, 7, -6), 'koerper')
    m.box('kopf', (-1.9, 5.4, -10.4), (3.8, 4, 5), kopf, name='kopf')
    m.box('kopf', (-0.9, 6, -13), (1.8, 2, 3), schnabel, name='schnabel')
    m.box('kopf', (-0.5, 5.2, -13.6), (1, 2, 1), schnabel, name='haken')
    m.paar('kopf', (1.2, 7.4, -9.8), (1, 1, 1), augenflaeche(rgb('#e8b020'), False))
    m.bone('stoss', (0, 6, 6.5), 'koerper')
    m.box('stoss', (-4, 6, 6), (8, 1, 8), stoss, name='stoss')
    for s, n in ((1, 'l'), (-1, 'r')):
        m.bone('fluegel_' + n, (s * 2, 7.6, -2), 'koerper')
        m.box('fluegel_' + n, (2 if s > 0 else -15, 7, -3.6), (13, 1, 8), fluegel(False), name='fluegel')
        m.bone('hand_' + n, (s * 15, 7.6, -2), 'fluegel_' + n)
        m.box('hand_' + n, (15 if s > 0 else -31, 7, -3.6), (16, 1, 9), fluegel(True), name='hand')
        m.bone('fuss_' + n, (s * 1.3, 4, 2), 'koerper')
        m.box('fuss_' + n, (s * 1.3 - 0.8, 1, 1.4), (1.6, 3, 1.6), leib)
        m.box('fuss_' + n, (s * 1.3 - 1, 0, 0), (2, 1, 3), fuss)
    def schlag(amp, hand, mitte=0.0):
        return {'fluegel_l': {'rot': z(lambda t: -(mitte + amp * math.sin(t * TAU)))}, 'fluegel_r': {'rot': z(lambda t: mitte + amp * math.sin(t * TAU))},
                'hand_l': {'rot': z(lambda t: hand * math.cos(t * TAU) * 1.0)}, 'hand_r': {'rot': z(lambda t: -hand * math.cos(t * TAU))}}
    an = {'fuss_l': {'rot': x(lambda t: 70)}, 'fuss_r': {'rot': x(lambda t: 70)}}
    m.anim('segeln', 5.0, {**schlag(3, 3, 7), **an, 'stoss': {'rot': z(welle(7))}, 'kopf': {'rot': lambda t: (8, 16 * math.sin(t * TAU * 2), 0)}}, bilder=24)
    m.anim('fliegen', 0.8, {**schlag(30, 24, 4), **an, 'koerper': {'pos': y(lambda t: -1.2 * math.sin(t * TAU))}}, bilder=16)
    m.anim('sturz', 1.0, {'fluegel_l': {'rot': lambda t: (0, -52, -14)}, 'fluegel_r': {'rot': lambda t: (0, 52, 14)}, 'hand_l': {'rot': lambda t: (0, -34, 0)}, 'hand_r': {'rot': lambda t: (0, 34, 0)},
                          'fuss_l': {'rot': x(lambda t: -30)}, 'fuss_r': {'rot': x(lambda t: -30)}}, bilder=6)
    return m, ('segeln', 'fliegen', 'sturz'), dict(s=8, mitte=(0, 6, 0), ruhe='segeln')


# ====================================================================== Murmeltier (M14-18)
def murmeltier():
    F, F_H, F_D = rgb('#b58a50'), rgb('#e0c08a'), rgb('#6e4e2e')

    def leib(p, n, i):
        c = mix(F, F_H, (3.5 - p[1]) / 2.5)
        return zotten(c * 1.05, c * 0.84, p), None

    def kopf(p, n, i):
        c = F
        if p[2] < -8.6 and p[1] > 5.4:
            c = F_D
        if p[2] < -10.2:
            c = F_H if p[1] < 5 else rgb('#2a1d16') if abs(p[0]) < 1 and p[1] > 5.6 else F_D
        return fell(c, p), None

    def zahn(p, n, i):
        return rgb('#f4ead0'), None

    bein = lambda p, n, i: (fell(mix(F_D, F, p[1] / 3), p), None)  # noqa: E731
    m = Modell('murmeltier', 1.2, 1.1)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 2, 4), 'wurzel')
    m.box('koerper', (-3.5, 1, -2), (7, 6, 8), leib, name='hinten')
    m.box('koerper', (-3, 1.2, -5.4), (6, 5.4, 4), leib, name='vorn')
    m.bone('kopf', (0, 5, -5), 'koerper')
    m.box('kopf', (-2.5, 3.2, -9.6), (5, 4.6, 5), kopf, name='kopf')
    m.box('kopf', (-1.5, 3.4, -11), (3, 2.6, 2), kopf, name='nase')
    m.box('kopf', (-0.6, 2.6, -10.9), (1.2, 1.2, 0.6), zahn, name='zahn')
    m.paar('kopf', (1.9, 5.8, -8.6), (1, 1, 1), augenflaeche(rgb('#140e0a'), False))
    m.paar('kopf', (1.6, 7.2, -6.4), (1.4, 1.2, 1), bein)
    m.bone('schwanz', (0, 3, 6), 'koerper', (20, 0, 0))
    m.box('schwanz', (-1.2, 2.4, 5.6), (2.4, 2, 5), lambda p, n, i: (zotten(F_D, F_D * 0.6, p), None))
    for n, bx, bz in (('vl', 2, -3.6), ('vr', -2, -3.6), ('hl', 2.4, 3.6), ('hr', -2.4, 3.6)):
        m.bone('bein_' + n, (bx, 2.6, bz), 'koerper')
        m.box('bein_' + n, (bx - 1, 0, bz - 1.4), (2, 3, 2.6), bein)
    hoch = {'koerper': {'rot': x(lambda t: -72), 'pos': lambda t: (0, 0.6, 0)}, 'kopf': {'rot': lambda t: (62, 22 * math.sin(t * TAU) ** 3, 0)}, 'bein_hl': {'rot': x(lambda t: 72)}, 'bein_hr': {'rot': x(lambda t: 72)},
            'bein_vl': {'rot': x(lambda t: 34)}, 'bein_vr': {'rot': x(lambda t: 34)}, 'schwanz': {'rot': x(lambda t: 52)}}
    m.anim('stehen', 3.0, {'kopf': {'rot': lambda t: (6 * math.sin(t * TAU * 2), 18 * math.sin(t * TAU), 0)}, 'schwanz': {'rot': x(welle(10, 0, 2))}}, bilder=20)
    m.anim('wachen', 4.0, hoch, bilder=24)
    m.anim('gehen', 0.42, vierbeiner(m, {'koerper': {'pos': y(welle(0.5, 0, 2)), 'rot': x(welle(5, 0, 2))}, 'schwanz': {'rot': x(welle(12, 0, 2))}}, 4, 38), bilder=12)
    m.anim('pfeifen', 0.7, {**hoch, 'kopf': {'rot': x(lambda t: 62 - 30 * math.sin(t * math.pi))}}, schleife=False, bilder=10)
    return m, ('wachen', 'gehen', 'pfeifen'), dict(s=20, mitte=(0, 5, 0))


# ====================================================================== Steppenbewohner (M14-21)
MAENTEL = [('#2f5f8f', '#d9a83f'), ('#8f3330', '#e0c070'), ('#4f6b3a', '#c9a050'), ('#5a3f78', '#e6d3a0')]


def bewohner(nr=0):
    STOFF, BORTE = (rgb(c) for c in MAENTEL[nr])
    HAUT, HAAR = rgb('#c98f66'), rgb('#241a16')
    FILZ, PELZ, LEDER = rgb('#e6dcc6'), rgb('#8a6a48'), rgb('#4a3222')

    def mantel(p, n, i):
        c = STOFF * (0.9 + 0.16 * korn(p, 2)) * (0.94 + 0.1 * rausch(p, 4, 3))
        # schräger Verschluss von der Mitte zur rechten Schulter, Borte am Saum
        if n[2] < -0.5 and p[1] > 14 and abs(p[0] + 1.5 - (p[1] - 18) * 0.55) < 0.8:
            c = BORTE
        if p[1] < 5.2:
            c = BORTE if p[1] < 4 or math.floor(p[0] + p[2]) % 2 else STOFF * 0.7
        return c, None

    def guertel(p, n, i):
        if n[2] < -0.5 and abs(p[0]) < 1.2:
            return rgb('#e0b64a') * (0.9 + 0.2 * korn(p, 1)), None
        return mix(BORTE, rgb('#c8682c'), 0.7) * (0.88 + 0.2 * korn(p, 4)), None

    def kopf(p, n, i):
        c = HAUT
        if n[2] < -0.5:
            px, py = math.floor(p[0]), math.floor(p[1])
            if py == 27:
                if px in (-3, 2):
                    return rgb('#f2ece2'), None
                if px in (-2, 1):
                    return rgb('#2b1b12'), None
            if py == 28 and px in (-3, -2, 1, 2):
                return HAAR, None
            if py == 24 and -2 <= px <= 1:
                return HAUT * 0.66, None
            if py in (25, 26) and abs(p[0]) > 2:
                c = mix(HAUT, rgb('#c8503c'), 0.28)     # vom Wind gerötete Wangen
        elif p[1] > 27 or n[2] > 0.5:
            return HAAR * (0.9 + 0.3 * korn(p, 3)), None
        return c * (0.96 + 0.08 * korn(p, 2)), None

    def nase(p, n, i):
        return HAUT * 0.9, None

    def pelz(p, n, i):
        return zotten(PELZ * 1.15, PELZ * 0.7, p), None

    def kappe(p, n, i):
        return (BORTE if p[1] > 35.5 else STOFF * (0.86 + 0.2 * korn(p, 5))), None

    def spitz(p, n, i):
        return (mix(rgb('#b5402f'), BORTE, 0.2) if math.floor(p[1]) % 3 else BORTE) * (0.92 + 0.14 * korn(p, 5)), None

    def aermel(p, n, i):
        if p[1] < 13.8:
            return HAUT * (0.95 + 0.1 * korn(p, 2)), None
        return (BORTE if p[1] < 15.6 else STOFF * (0.86 + 0.18 * korn(p, 2))), None

    def stiefel(p, n, i):
        c = LEDER if p[1] > 1 else LEDER * 0.6
        if 5.5 < p[1] < 6.6:
            c = BORTE
        return c * (0.9 + 0.2 * korn(p, 2)), None

    def bart(p, n, i):
        return zotten(rgb('#a8a097'), rgb('#77706a'), p, 3), None

    def zopf(p, n, i):
        return (rgb('#c8682c') if p[1] < 17.4 else HAAR * (1.0 + 0.5 * (math.floor(p[1]) % 2))), None

    m = Modell('steppenbewohner', 1.4, 2.3)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 12, 0), 'wurzel')
    m.box('koerper', (-4, 12, -2), (8, 12, 4), mantel, inflate=0.3, name='mantel')
    m.box('koerper', (-4, 13, -2), (8, 2, 4), guertel, inflate=0.55, name='guertel')
    m.box('koerper', (-4, 22.4, -2.2), (8, 2, 4.4), pelz, inflate=0.5, name='kragen')
    m.bone('rock', (0, 13, 0), 'koerper')
    m.box('rock', (-4, 3.4, -2.4), (8, 10, 4.8), mantel, inflate=0.45, name='rock')
    m.bone('kopf', (0, 24, 0), 'koerper')
    m.box('kopf', (-4, 24, -4), (8, 8, 8), kopf, name='kopf')
    m.box('kopf', (-1, 25, -5), (2, 2, 1), nase)
    m.bone('hut_fell', (0, 31, 0), 'kopf')
    m.box('hut_fell', (-4, 29.6, -4), (8, 3, 8), pelz, inflate=0.7, name='krempe')
    m.box('hut_fell', (-3.5, 33, -3.5), (7, 3, 7), kappe, name='kappe')
    m.box('hut_fell', (-0.5, 36, -0.5), (1, 2, 1), lambda p, n, i: (rgb('#c8402f'), None))
    m.paar('hut_fell', (4, 24.4, -2), (1.4, 6, 4), pelz)
    m.bone('hut_spitz', (0, 31, 0), 'kopf')
    m.box('hut_spitz', (-4, 29.8, -4), (8, 2, 8), pelz, inflate=0.55, name='krempe')
    m.box('hut_spitz', (-3.2, 32, -3.2), (6.4, 4, 6.4), spitz)
    m.box('hut_spitz', (-2, 36, -2), (4, 4, 4), spitz)
    m.box('hut_spitz', (-0.8, 40, -0.8), (1.6, 3, 1.6), lambda p, n, i: (BORTE, None))
    m.bone('bart', (0, 24, -4), 'kopf')
    m.box('bart', (-2, 20, -4.9), (4, 5, 1), bart)
    m.bone('zoepfe', (0, 26, 0), 'kopf')
    m.paar('zoepfe', (3.4, 16, -3.6), (1.6, 10, 1.6), zopf)
    for s, n in ((1, 'l'), (-1, 'r')):
        m.bone('arm_' + n, (s * 5.4, 22, 0), 'koerper')
        m.box('arm_' + n, (4.3 if s > 0 else -8.3, 12, -2), (4, 12, 4), aermel, inflate=0.1, name='arm')
        m.bone('bein_' + n, (s * 2, 12, 0), 'wurzel')
        m.box('bein_' + n, (0 if s > 0 else -4, 0, -2), (4, 11, 4), stiefel, name='bein')
        m.box('bein_' + n, (0 if s > 0 else -4, 0, -3.4), (4, 2, 2), stiefel, name='spitze')
    ruhig = {'arm_l': {'rot': z(welle(1.6, 0, 1, -3))}, 'arm_r': {'rot': z(welle(1.6, 0, 1, 3))}}
    m.anim('stehen', 3.4, {**ruhig, 'kopf': {'rot': y(welle(5))}, 'koerper': {'pos': y(welle(0.12, 0, 2))}}, bilder=20)
    m.anim('gehen', 0.95, {'bein_l': {'rot': x(welle(28))}, 'bein_r': {'rot': x(welle(-28))}, 'arm_l': {'rot': x(welle(-26))}, 'arm_r': {'rot': x(welle(26))},
                           'rock': {'rot': x(welle(4, 0, 2)), 'gr': lambda t: (1, 1, 1.12 + 0.16 * abs(math.sin(t * TAU)))}, 'koerper': {'pos': y(welle(0.3, 0, 2))}}, bilder=16)
    m.anim('winken', 1.6, {'arm_r': {'rot': lambda t: (0, 0, min(1, 5 * math.sin(t * math.pi)) * (-148 + 16 * math.sin(t * TAU * 3)))}, 'kopf': {'rot': z(welle(4))}}, schleife=False, bilder=24)
    m.anim('reden', 2.0, {'arm_r': {'rot': lambda t: (-38 * math.sin(t * math.pi) - 9 * math.sin(t * TAU * 2), 0, 0)}, 'arm_l': {'rot': lambda t: (-24 * math.sin(t * math.pi) + 9 * math.sin(t * TAU * 2), 0, 0)},
                          'kopf': {'rot': x(welle(5, 0, 2))}}, schleife=False, bilder=20)
    return m, ('gehen', 'winken', 'reden'), dict(s=9, mitte=(0, 20, 0))


def main():
    ziel = sys.argv[1] if len(sys.argv) > 1 else None
    nur = sys.argv[2:]
    for bau in (pferd, bison, wolf, adler, murmeltier, bewohner):
        if nur and bau.__name__ not in nur:
            continue
        m, anims, art = bau()
        m.packen()
        m.malen()
        m.schreiben()
        print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
        if bau is bewohner:
            # dieselbe Figur in vier Manteltönen, einer je Beruf
            for nr in range(1, len(MAENTEL)):
                v, _, _ = bewohner(nr)
                v.packen()
                v.malen()
                Image.fromarray(v.grund).save(os.path.join(RES, 'textures', 'entity', f'steppenbewohner_{nr}.png'))
        if ziel:
            m.tafel(os.path.join(ziel, m.name + '.png'), anims, **{'ruhe': 'stehen', **art})


if __name__ == '__main__':
    main()
