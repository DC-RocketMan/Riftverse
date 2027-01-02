"""Tiere und Bewohner der Irischen Klippenwelt (Meilenstein 14d-1): Papageitaucher, Klippenrind, Hirtenhund, Klippenbewohner, Banshee.

    python3 tools/modelle/klippen.py [Ordner für Vorschaubilder] [nur diese …]
"""
import math
import os
import sys

from PIL import Image

from geo import RES, Modell, korn, mix, rausch, rgb, welle, x, y, z
from steppe import TAU, augenflaeche, fell, vierbeiner, zotten


# ====================================================================== Papageitaucher
def papageitaucher():
    S, W, O = rgb('#22242a'), rgb('#eceae4'), rgb('#ee7a22')

    def leib(p, n, i):
        weiss = n[2] < -0.3 and p[1] < 8.6 or p[1] < 3.2 or abs(p[0]) < 1.9 and p[2] < -1.2 and p[1] < 8.6
        return (W if weiss else S) * (0.93 + 0.12 * korn(p, 2)), None

    def kopf(p, n, i):
        # schwarze Kappe, weiße Wangen mit einem dunklen Strich hinter dem Auge
        if p[1] > 12.6 or n[2] > 0.5 or abs(p[0]) < 0.6 and n[2] < -0.5:
            return S * (0.95 + 0.1 * korn(p, 3)), None
        return W * (0.94 + 0.08 * korn(p, 3)), None

    def auge(p, n, i):
        return rgb('#141414'), None

    def schnabel(p, n, i):
        u = -p[2]
        c = rgb('#4c5a70') if u < 3.9 else rgb('#f0c84a') if u < 4.5 else O if u < 6.2 else rgb('#d2431e')
        return c * (0.95 + 0.08 * korn(p, 1)), None

    def fluegel(p, n, i):
        if p[2] > 2.6 - 0.1 * abs(p[0]) and korn(p, 5) < 0.35:
            return None, None
        return (mix(S, W, 0.35) if n[1] < -0.5 else S) * (0.9 + 0.16 * korn(p, 4)), None

    def fuss(p, n, i):
        return O * (0.9 + 0.14 * korn(p, 2)), None

    m = Modell('papageitaucher', 1.2, 1.1)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 4, 0), 'wurzel')
    m.box('koerper', (-2.5, 2, -2), (5, 7, 5), leib, name='leib')
    m.box('koerper', (-2, 1.6, -1.6), (4, 1, 4), leib)
    m.box('koerper', (-1.5, 2.4, 3), (3, 1, 2), lambda p, n, i: (S, None), rot=(20, 0, 0), name='schwanz')
    m.bone('kopf', (0, 9, 0), 'koerper')
    m.box('kopf', (-2, 9, -2.4), (4, 4.6, 4.4), kopf, name='kopf')
    m.box('kopf', (-0.8, 9.6, -5.4), (1.6, 3, 3), schnabel, name='schnabel')
    m.box('kopf', (-0.6, 9.9, -6.6), (1.2, 2, 1.4), schnabel)
    m.paar('kopf', (1.4, 11.6, -1.6), (1, 1, 1), auge)
    for s, n in ((1, 'l'), (-1, 'r')):
        m.bone('fluegel_' + n, (s * 2.4, 8, 0), 'koerper')
        m.box('fluegel_' + n, (2.4 if s > 0 else -9.4, 7.4, -1.4), (7, 1, 4.4), fluegel, name='fluegel')
        m.bone('bein_' + n, (s * 1.2, 2, 0.4), 'wurzel')
        m.box('bein_' + n, (s * 1.2 - 0.4, 0, 0), (0.9, 2, 0.9), fuss)
        m.box('bein_' + n, (s * 1.2 - 1, 0, -1.8), (2, 0.5, 2.4), fuss)

    def angelegt(w=0.0):
        return {'fluegel_l': {'rot': lambda t: (0, -8, 84 - w * abs(math.sin(t * TAU)))}, 'fluegel_r': {'rot': lambda t: (0, 8, -84 + w * abs(math.sin(t * TAU)))}}
    m.anim('stehen', 3.0, {**angelegt(), 'kopf': {'rot': lambda t: (6 * math.sin(t * TAU * 2), 34 * math.sin(t * TAU), 0)}, 'koerper': {'pos': y(welle(0.1, 0, 2))}}, bilder=20)
    m.anim('gehen', 0.5, {**angelegt(6), 'koerper': {'rot': z(welle(10))}, 'bein_l': {'rot': x(welle(34))}, 'bein_r': {'rot': x(welle(-34))}, 'kopf': {'rot': x(welle(5, 0, 2))}}, bilder=12)
    # schwirrender Flug: kurze Flügel, sehr schnelle Schläge, der Körper liegt waagrecht
    m.anim('fliegen', 0.22, {'koerper': {'rot': x(lambda t: 72)}, 'kopf': {'rot': x(lambda t: -66)}, 'bein_l': {'rot': lambda t: (78, 0, -14), 'pos': lambda t: (0, 1.2, 1.4)}, 'bein_r': {'rot': lambda t: (78, 0, 14), 'pos': lambda t: (0, 1.2, 1.4)},
                              'fluegel_l': {'rot': lambda t: (0, 0, -6 + 46 * math.sin(t * TAU))}, 'fluegel_r': {'rot': lambda t: (0, 0, 6 - 46 * math.sin(t * TAU))}}, bilder=8)
    return m, ('gehen', 'fliegen'), dict(s=20, mitte=(0, 7, 0))


# ====================================================================== Klippenrind
def rind():
    S, B, H = rgb('#1f1c1c'), rgb('#3a2c26'), rgb('#d8cfb8')

    def leib(p, n, i):
        c = mix(S, B, 0.5 * rausch(p, 6, 4) + (0.25 if p[1] > 20 else 0))
        return zotten(c * 1.15, c * 0.75, p), None

    def kopf(p, n, i):
        if p[2] < -24.2:
            return rgb('#6a5c58') * (0.9 + 0.16 * korn(p, 3)), None
        return fell(mix(S, B, 0.3), p), None

    def horn(p, n, i):
        return mix(H, rgb('#3c342c'), (abs(p[0]) - 6) / 3) * (0.94 + 0.1 * korn(p, 1)), None

    def bein(p, n, i):
        return (rgb('#141212') if p[1] < 2 else fell(S * 1.1, p)), None

    m = Modell('klippenrind', 2.6, 2.0)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 16, 0), 'wurzel')
    m.box('koerper', (-6, 10.5, -10), (12, 12, 20), leib, name='rumpf')
    m.box('koerper', (-5, 9.6, -7), (10, 2, 15), leib, name='bauch')
    m.box('koerper', (-2, 8.6, 4), (4, 2, 5), lambda p, n, i: (rgb('#8c6a66') * (0.9 + 0.15 * korn(p, 2)), None), name='euter')
    m.bone('kopf', (0, 21, -10), 'koerper')
    m.stab('kopf', (0, 19, -9), (0, 21.5, -14.5), 7, 8, leib, 'hals')
    m.box('kopf', (-3.6, 17.6, -21.5), (7.2, 7.6, 7.6), kopf, name='kopf')
    m.box('kopf', (-2.8, 17, -25.6), (5.6, 5, 4.6), kopf, name='maul')
    m.box('kopf', (-2.6, 24.4, -19), (5.2, 2, 4.4), leib, name='schopf')
    m.paar('kopf', (3, 21.6, -20.6), (1, 1.2, 1.4), augenflaeche(rgb('#120e0c')))
    m.paar('kopf', (3.4, 23.4, -17.6), (4, 1.3, 1.3), horn, rot=(0, 0, 14))
    m.paar('kopf', (6.9, 24, -17.8), (1, 3, 1), horn)
    m.paar('kopf', (3.4, 21.2, -16.6), (3.6, 2, 1), lambda p, n, i: (fell(S * 1.2, p), None), rot=(0, -14, -12))
    m.bone('schweif', (0, 21, 10), 'koerper', (8, 0, 0))
    m.box('schweif', (-0.6, 10.5, 9.9), (1.2, 10.8, 1.2), leib)
    m.box('schweif', (-1.1, 7.4, 9.5), (2.2, 4, 2.2), leib)
    for n, bx, bz in (('vl', 3.6, -7), ('vr', -3.6, -7), ('hl', 3.6, 7.4), ('hr', -3.6, 7.4)):
        m.bone('bein_' + n, (bx, 11, bz), 'koerper')
        m.box('bein_' + n, (bx - 1.9, 5, bz - 2), (3.8, 7, 4), bein)
        m.bone('unter_' + n, (bx, 5.6, bz), 'bein_' + n)
        m.box('unter_' + n, (bx - 1.5, 0, bz - 1.5), (3, 6, 3), bein)
    m.anim('stehen', 4.0, {'koerper': {'gr': lambda t: (1 + 0.012 * math.sin(t * TAU * 2),) * 2 + (1,)}, 'kopf': {'rot': lambda t: (3 * math.sin(t * TAU), 10 * math.sin(t * TAU), 0)}, 'schweif': {'rot': z(welle(13, 0, 2))}}, bilder=20)
    m.anim('gehen', 1.15, vierbeiner(m, {'koerper': {'pos': y(welle(0.3, 0, 2))}, 'kopf': {'rot': x(welle(4, 0, 2, 4))}, 'schweif': {'rot': z(welle(7))}}, 4, 22), bilder=16)
    m.anim('grasen', 4.2, {'kopf': {'rot': lambda t: (62 * min(1, 4 * math.sin(t * math.pi)) + 4 * math.sin(t * TAU * 6), 6 * math.sin(t * TAU * 2), 0)}}, schleife=False, bilder=30)
    return m, ('gehen', 'grasen'), dict(s=11, mitte=(0, 13, -3))


# ====================================================================== Hirtenhund
def hund():
    S, W, T = rgb('#1e1d1f'), rgb('#eeeae2'), rgb('#9a6a3c')

    def leib(p, n, i):
        # weißer Kragen und weiße Brust, sonst schwarz
        c = W if p[2] < -5.6 + 1.2 * rausch(p, 3, 8) or p[1] < 7.6 and p[2] < 0 else S
        return zotten(c * 1.06, c * 0.82, p), None

    def kopf(p, n, i):
        blesse = abs(p[0]) < 0.9 and p[2] < -11
        if p[2] < -17.6 and p[1] > 13:
            return rgb('#0f0e0e'), None
        if p[2] < -14.8 or blesse:
            return fell(W, p), None
        if 1.2 < abs(p[0]) and p[1] > 15.4 and p[2] < -14 and n[2] < -0.5:
            return fell(T, p), None
        return fell(S if p[1] > 12.9 else T, p), None

    def ohr(p, n, i):
        return fell(S if p[1] < 19.4 else T * 0.7, p), None

    def bein(p, n, i):
        return fell(W if p[1] < 3.6 else S, p), None

    def rute(p, n, i):
        return (fell(W, p) if p[2] > 15.4 else zotten(S * 1.25, S * 0.8, p, 9)), None

    m = Modell('hirtenhund', 2.0, 1.5)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 10, 0), 'wurzel')
    m.box('koerper', (-3.2, 6.8, -8), (6.4, 7.4, 8), leib, name='brust')
    m.box('koerper', (-2.7, 7.4, -1), (5.4, 6, 8.6), leib, name='bauch')
    m.bone('kopf', (0, 12.6, -7.5), 'koerper')
    m.stab('kopf', (0, 11.8, -6.8), (0, 13.8, -10.4), 5, 5.4, leib, 'hals')
    m.box('kopf', (-2.6, 12, -14.4), (5.2, 5.4, 5), kopf, name='kopf')
    m.box('kopf', (-1.3, 12.1, -18), (2.6, 2.6, 4), kopf, name='schnauze')
    m.paar('kopf', (1.7, 14.9, -14.7), (1, 1, 1), augenflaeche(rgb('#4a2c14'), False))
    m.bone('kiefer', (0, 12.3, -14.2), 'kopf')
    m.box('kiefer', (-1, 11.3, -17.4), (2, 1, 3.6), lambda p, n, i: (rgb('#d87a80') if n[1] > 0.5 else W, None), name='kiefer')
    m.paar('kopf', (1, 17, -12), (2, 2.4, 1), ohr, rot=(0, 0, -10))
    m.paar('kopf', (1.3, 19, -12.9), (1.5, 1, 1.4), ohr, rot=(24, 0, -10))
    m.bone('rute', (0, 12.4, 7.4), 'koerper', (-34, 0, 0))
    m.box('rute', (-1.1, 11, 7.2), (2.2, 2.4, 5), rute)
    m.box('rute', (-1.5, 10.6, 11.6), (3, 3.2, 6), rute)
    for n, bx, bz in (('vl', 1.8, -5.8), ('vr', -1.8, -5.8), ('hl', 1.7, 5.8), ('hr', -1.7, 5.8)):
        m.bone('bein_' + n, (bx, 8.4, bz), 'koerper')
        m.box('bein_' + n, (bx - 1.1, 3.8, bz - 1.3), (2.2, 5.2, 2.6 if n[0] == 'v' else 3.2), bein)
        m.bone('unter_' + n, (bx, 4.3, bz), 'bein_' + n)
        m.box('unter_' + n, (bx - 0.9, 0, bz - 0.9), (1.8, 4.7, 1.8), bein)
        m.box('unter_' + n, (bx - 1.1, 0, bz - 1.8), (2.2, 1.1, 2.7), bein)
    m.anim('stehen', 2.6, {'kopf': {'rot': lambda t: (2 * math.sin(t * TAU), 14 * math.sin(t * TAU), 0)}, 'kiefer': {'rot': x(lambda t: 14 + 5 * math.sin(t * TAU * 5))}, 'rute': {'rot': y(welle(20, 0, 4))}}, bilder=30)
    m.anim('gehen', 0.7, vierbeiner(m, {'koerper': {'pos': y(welle(0.25, 0, 2))}, 'kopf': {'rot': x(welle(3, 0, 2, 4))}, 'rute': {'rot': y(welle(12))}}, 4, 28), bilder=14)
    gal = (('vl', 0.0), ('vr', 0.1), ('hl', 0.45), ('hr', 0.55))
    m.anim('rennen', 0.42, vierbeiner(m, {'koerper': {'pos': y(welle(1.0, 0.1)), 'rot': x(welle(7, 0.3))}, 'kopf': {'rot': x(welle(5, 0.6, mitte=10))}, 'rute': {'rot': x(welle(7, 0.2, mitte=26))}}, 4, 52, paare=gal), bilder=12)
    # geduckt und starr: So treibt er die Schafe mit dem Blick
    m.anim('lauern', 2.4, {'koerper': {'pos': lambda t: (0, -2.4, 0), 'rot': x(lambda t: 6)}, 'kopf': {'rot': x(lambda t: -2 + welle(2)(t))}, 'rute': {'rot': x(lambda t: -20)},
                           **{'bein_' + n: {'rot': x(lambda t, v=n[0] == 'v': -34 if v else 40)} for n in ('vl', 'vr', 'hl', 'hr')},
                           **{'unter_' + n: {'rot': x(lambda t, v=n[0] == 'v': 58 if v else -62)} for n in ('vl', 'vr', 'hl', 'hr')}}, bilder=12)
    m.anim('bellen', 0.5, {'kopf': {'rot': x(lambda t: -22 * math.sin(t * math.pi))}, 'kiefer': {'rot': x(lambda t: 34 * math.sin(t * math.pi))}}, schleife=False, bilder=10)
    return m, ('gehen', 'rennen', 'lauern'), dict(s=13, mitte=(0, 9, -2))


# ====================================================================== Klippenbewohner
# Pullover, Weste oder Schürze, Hose oder Rock: je Beruf ein eigenes Bild
KLEIDER = [('#e4dcc4', '#5c5138', '#4a4640'), ('#4a5a3a', '#3a2c22', '#3c3630'), ('#2f4258', '#c8b27a', '#2c2e34'), ('#8c3434', '#e6dfd0', '#4c5a44')]


def bewohner(nr=0):
    WOLLE, WESTE, HOSE = (rgb(c) for c in KLEIDER[nr])
    HAUT, HAAR = rgb('#dcac8c'), rgb(('#a8542a', '#5c3a22', '#c8bfb0', '#b4602c')[nr])
    LEDER = rgb('#3c2a1e')

    def strick(p, n, i):
        # Zopfmuster: helle Stränge mit dunklen Gräben dazwischen
        u = math.floor(p[0] if abs(n[0]) < 0.5 else p[2]) % 4
        v = math.floor(p[1] + (1 if u in (1, 2) else 0)) % 3
        return WOLLE * (0.82 if u == 3 else 1.02 if v else 0.92) * (0.96 + 0.07 * korn(p, 2)), None

    def weste(p, n, i):
        if n[2] < -0.5 and abs(p[0]) < 1.4:
            return strick(p, n, i)
        return WESTE * (0.9 + 0.16 * korn(p, 4)), None

    def hose(p, n, i):
        c = LEDER if p[1] < 4.6 else HOSE
        return c * (0.88 + 0.18 * korn(p, 3)), None

    def rock(p, n, i):
        karo = (math.floor(p[0] + 20) % 4 == 0) or (math.floor(p[1]) % 4 == 0)
        return HOSE * (0.72 if karo else 1.0) * (0.93 + 0.12 * korn(p, 3)), None

    def kopf(p, n, i):
        c = HAUT
        if n[2] < -0.5:
            px, py = math.floor(p[0]), math.floor(p[1])
            if py == 27:
                if px in (-3, 2):
                    return rgb('#f4efe6'), None
                if px in (-2, 1):
                    return rgb('#3a6a5c'), None
            if py == 28 and px in (-3, -2, 1, 2):
                return HAAR * 0.85, None
            if py == 24 and -2 <= px <= 1:
                return HAUT * 0.66, None
            if py in (25, 26) and abs(p[0]) > 1.6:
                # rote Wangen und Sommersprossen
                c = mix(HAUT, rgb('#d0543c'), 0.34 if korn(p, 7) < 0.4 else 0.2)
        elif p[1] > 27 or n[2] > 0.5:
            return HAAR * (0.86 + 0.28 * korn(p, 3)), None
        return c * (0.97 + 0.06 * korn(p, 2)), None

    def muetze(p, n, i):
        fisch = (math.floor(p[0]) + math.floor(p[2])) % 3
        return rgb('#6a6456') * (0.78 if fisch == 0 else 1.02) * (0.94 + 0.1 * korn(p, 5)), None

    def tuch(p, n, i):
        return mix(WOLLE, rgb('#3c5a4a'), 0.75) * (0.86 + 0.2 * korn(p, 5)), None

    def bart(p, n, i):
        return zotten(HAAR * 1.15, HAAR * 0.75, p, 3), None

    def aermel(p, n, i):
        return (HAUT * (0.95 + 0.1 * korn(p, 2)), None) if p[1] < 13.8 else strick(p, n, i)

    m = Modell('klippenbewohner', 1.4, 2.2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 12, 0), 'wurzel')
    m.box('koerper', (-4, 12, -2), (8, 12, 4), strick, inflate=0.15, name='pullover')
    m.box('koerper', (-4, 13, -2), (8, 10, 4), weste, inflate=0.45, name='weste')
    m.box('koerper', (-3, 22.8, -2.4), (6, 2, 4.8), strick, inflate=0.2, name='kragen')
    m.bone('rock', (0, 13, 0), 'koerper')
    m.box('rock', (-4, 2.4, -2.6), (8, 11, 5.2), rock, inflate=0.5, name='rock')
    m.bone('kopf', (0, 24, 0), 'koerper')
    m.box('kopf', (-4, 24, -4), (8, 8, 8), kopf, name='kopf')
    m.box('kopf', (-1, 25, -5), (2, 2, 1), lambda p, n, i: (HAUT * 0.92, None))
    m.bone('hut_fell', (0, 31, 0), 'kopf')
    m.box('hut_fell', (-4, 30.6, -4), (8, 2, 8), muetze, inflate=0.55, name='muetze')
    m.box('hut_fell', (-3.8, 30.4, -6.4), (7.6, 1, 2.6), muetze, name='schirm')
    m.bone('hut_spitz', (0, 31, 0), 'kopf')
    m.box('hut_spitz', (-4, 26.5, -3.2), (8, 6, 7.4), tuch, inflate=0.5, name='kopftuch')
    m.box('hut_spitz', (-2, 22.4, -3.6), (4, 2, 1), tuch, name='knoten')
    m.bone('bart', (0, 24, -4), 'kopf')
    m.box('bart', (-3.4, 22, -4.8), (6.8, 4, 1.2), bart)
    m.paar('bart', (3.2, 24, -4.4), (1, 4, 3), bart)
    m.bone('zoepfe', (0, 26, 0), 'kopf')
    m.box('zoepfe', (-3.6, 17, 3.2), (7.2, 11, 1.6), bart, name='haar')
    for s, n in ((1, 'l'), (-1, 'r')):
        m.bone('arm_' + n, (s * 5.4, 22, 0), 'koerper')
        m.box('arm_' + n, (4.3 if s > 0 else -8.3, 12, -2), (4, 12, 4), aermel, inflate=0.1, name='arm')
        m.bone('bein_' + n, (s * 2, 12, 0), 'wurzel')
        m.box('bein_' + n, (0 if s > 0 else -4, 0, -2), (4, 12, 4), hose, name='bein')
        m.box('bein_' + n, (0 if s > 0 else -4, 0, -3.2), (4, 2, 2), hose, name='spitze')
    ruhig = {'arm_l': {'rot': z(welle(1.6, 0, 1, -3))}, 'arm_r': {'rot': z(welle(1.6, 0, 1, 3))}}
    m.anim('stehen', 3.4, {**ruhig, 'kopf': {'rot': y(welle(5))}, 'koerper': {'pos': y(welle(0.12, 0, 2))}}, bilder=20)
    m.anim('gehen', 0.95, {'bein_l': {'rot': x(welle(28))}, 'bein_r': {'rot': x(welle(-28))}, 'arm_l': {'rot': x(welle(-26))}, 'arm_r': {'rot': x(welle(26))},
                           'rock': {'rot': x(welle(4, 0, 2)), 'gr': lambda t: (1, 1, 1.12 + 0.16 * abs(math.sin(t * TAU)))}, 'koerper': {'pos': y(welle(0.3, 0, 2))}}, bilder=16)
    m.anim('winken', 1.6, {'arm_r': {'rot': lambda t: (0, 0, min(1, 5 * math.sin(t * math.pi)) * (-148 + 16 * math.sin(t * TAU * 3)))}, 'kopf': {'rot': z(welle(4))}}, schleife=False, bilder=24)
    m.anim('reden', 2.0, {'arm_r': {'rot': lambda t: (-38 * math.sin(t * math.pi) - 9 * math.sin(t * TAU * 2), 0, 0)}, 'arm_l': {'rot': lambda t: (-24 * math.sin(t * math.pi) + 9 * math.sin(t * TAU * 2), 0, 0)},
                          'kopf': {'rot': x(welle(5, 0, 2))}}, schleife=False, bilder=20)
    return m, ('gehen', 'winken', 'reden'), dict(s=9, mitte=(0, 20, 0))


# ====================================================================== Banshee
def banshee():
    KLEID, HAUT, HAAR = rgb('#8c9ca0'), rgb('#b8c8c4'), rgb('#dfe6e4')
    GLUT = rgb('#a8f0e0')

    def kleid(p, n, i):
        # unten zerfetzt: Bahnen verschieden lang, dazwischen nichts
        bahn = math.floor(p[0] if abs(n[0]) < 0.5 else p[2])
        ende = 1.0 + 7.5 * korn((bahn, 3, 1 if abs(n[0]) < 0.5 else 5), 3)
        if p[1] < ende:
            return None, None
        t = min(1, max(0, (p[1] - 2) / 20))
        falte = 0.84 if bahn % 3 == 0 else 1.0
        return mix(KLEID * 0.55, KLEID, t) * falte * (0.92 + 0.12 * korn(p, 2)), GLUT * (0.16 * (1 - t))

    def kopf(p, n, i):
        if n[2] < -0.5:
            px, py = math.floor(p[0]), math.floor(p[1])
            if py in (28, 29) and px in (-3, -2, 1, 2):
                return rgb('#0c1414'), GLUT * 0.9 if py == 28 and px in (-2, 1) else rgb('#0c1414')
            if py == 27 and px in (-3, 2):
                return HAUT * 0.55, None
            if py in (24, 25, 26) and -1 <= px <= 0:
                return rgb('#101818'), None
        elif p[1] > 27 or n[2] > 0.5 or abs(n[0]) > 0.5 and p[2] > -2:
            return HAAR * (0.8 + 0.26 * korn(p, 3)), None
        return HAUT * (0.94 + 0.1 * korn(p, 2)), GLUT * 0.05

    def haar(lang):
        def f(p, n, i):
            s = math.floor(p[0] * 1.0 + p[2] * 0.7)
            if p[1] < lang + 8 * korn((s, 1, 2), 9):
                return None, None
            return HAAR * (0.66 + 0.36 * korn((s, math.floor(p[1] / 4), 0), 4)), GLUT * 0.10
        return f

    def arm(p, n, i):
        if p[1] < 11.2:
            return HAUT * (0.8 + 0.1 * korn(p, 2)), GLUT * 0.12
        if p[1] < 14 and korn((math.floor(p[0]), 0, math.floor(p[2])), 6) < 0.5:
            return None, None
        return KLEID * (0.82 + 0.16 * korn(p, 2)), None

    m = Modell('banshee', 1.8, 2.6)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 14, 0), 'wurzel')
    m.box('koerper', (-3.5, 13, -1.8), (7, 11, 3.6), kleid, name='leib')
    m.bone('rock', (0, 14, 0), 'koerper')
    m.box('rock', (-4.5, 0, -3), (9, 15, 6), kleid, name='rock')
    m.box('rock', (-5.5, 0, -4), (11, 9, 8), kleid, name='saum')
    m.bone('kopf', (0, 24, 0), 'koerper')
    m.box('kopf', (-4, 24, -4), (8, 8, 8), kopf, name='kopf')
    m.bone('kiefer', (0, 24.5, -2), 'kopf')
    m.box('kiefer', (-2, 22.8, -4), (4, 1.6, 3), lambda p, n, i: (HAUT * 0.8, None), name='kiefer')
    m.bone('haar', (0, 31, 2), 'kopf')
    m.box('haar', (-4.6, 8, 3.4), (9.2, 24, 1.4), haar(8), name='haar')
    m.paar('haar', (3.6, 12, -2.6), (1.2, 20, 6.4), haar(13))
    m.box('haar', (-4.3, 31.6, -4.3), (8.6, 1.2, 8.8), haar(0), name='scheitel')
    for s, n in ((1, 'l'), (-1, 'r')):
        m.bone('arm_' + n, (s * 4.6, 22.6, 0), 'koerper')
        m.box('arm_' + n, (3.5 if s > 0 else -6.5, 9.5, -1.5), (3, 14, 3), arm, name='arm')
        for k in range(3):
            m.box('arm_' + n, ((3.5 if s > 0 else -6.5) + k, 6.6, -1 + 0.4 * k), (0.8, 3.4, 0.8), arm, name='finger')
    wehen = {'haar': {'rot': lambda t: (16 + 7 * math.sin(t * TAU), 0, 5 * math.sin(t * TAU * 2))}, 'rock': {'rot': lambda t: (9 + 5 * math.sin(t * TAU + 1), 0, 4 * math.sin(t * TAU))}}
    m.anim('schweben', 3.0, {**wehen, 'koerper': {'pos': y(welle(1.4))}, 'arm_l': {'rot': lambda t: (-12 + 6 * math.sin(t * TAU), 0, -8)}, 'arm_r': {'rot': lambda t: (-12 - 6 * math.sin(t * TAU), 0, 8)}, 'kopf': {'rot': z(welle(7))}}, bilder=24)
    m.anim('jagen', 1.0, {'haar': {'rot': lambda t: (46 + 9 * math.sin(t * TAU), 0, 6 * math.sin(t * TAU * 2))}, 'rock': {'rot': lambda t: (34 + 8 * math.sin(t * TAU + 1), 0, 0)}, 'koerper': {'rot': x(lambda t: 16), 'pos': y(welle(0.8))},
                          'arm_l': {'rot': lambda t: (-96 + 8 * math.sin(t * TAU), 10, 0)}, 'arm_r': {'rot': lambda t: (-96 - 8 * math.sin(t * TAU), -10, 0)}, 'kopf': {'rot': x(lambda t: -14)}, 'kiefer': {'rot': x(lambda t: 26)}}, bilder=14)
    m.anim('heulen', 3.0, {'kopf': {'rot': x(lambda t: -44 * min(1, 4 * math.sin(t * math.pi)) if t < 1 else 0)}, 'kiefer': {'rot': x(lambda t: 46 * max(0, math.sin(t * math.pi)))}, 'arm_l': {'rot': lambda t: (-30 * math.sin(t * math.pi), 0, -66 * math.sin(t * math.pi))},
                           'arm_r': {'rot': lambda t: (-30 * math.sin(t * math.pi), 0, 66 * math.sin(t * math.pi))}, 'haar': {'rot': x(lambda t: 30 * math.sin(t * math.pi))}}, schleife=False, bilder=24)
    return m, ('schweben', 'jagen', 'heulen'), dict(s=9, mitte=(0, 18, 0), ruhe='schweben')


def main():
    ziel = sys.argv[1] if len(sys.argv) > 1 else None
    nur = sys.argv[2:]
    for bau in (papageitaucher, rind, hund, bewohner, banshee):
        if nur and bau.__name__ not in nur:
            continue
        m, anims, art = bau()
        m.packen()
        m.malen()
        m.schreiben()
        print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
        if bau is bewohner:
            for nr in range(1, len(KLEIDER)):
                v, _, _ = bewohner(nr)
                v.packen()
                v.malen()
                Image.fromarray(v.grund).save(os.path.join(RES, 'textures', 'entity', f'klippenbewohner_{nr}.png'))
        if ziel:
            m.tafel(os.path.join(ziel, m.name + '.png'), anims, **{'ruhe': 'stehen', **art})


if __name__ == '__main__':
    main()
