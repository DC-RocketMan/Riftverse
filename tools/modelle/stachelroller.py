"""Stachelroller (M12b-11): rollt sich bei Gefahr zu einer Kugel aus Farnstacheln ein. Wer ihn dann anfasst, sticht sich."""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import CREME, MINT, NACHT, PFIRSICH, TAGLINIE, TUERKIS, matt, stufen

FARN_D, FARN, FARN_H = rgb('#1f4a3a'), rgb('#3f8a5a'), rgb('#8ad080')
GESICHT, NASE = rgb('#d8a878'), rgb('#5a3040')
KLEIN = 0.001


def panzer(p, n, i):
    """Schuppen aus Farnblättern: Reihen, die nach unten heller werden."""
    reihe = math.floor((p[1] + p[2] * 0.4) / 2.5)
    quer = math.floor(p[0] + (reihe % 2) * 1.5) % 3
    c = mix(FARN_D, FARN, 0.35 + 0.5 * korn((reihe + 0.5, quer + 0.5, 0.5), 3))
    if quer == 0:
        c = c * 0.82
    return matt(c, p), None


def bauch(p, n, i):
    return matt(mix(GESICHT, CREME, 0.3), p), None


def stacheln(p, n, i):
    """Reihe spitzer Stacheln mit leuchtender Spitze."""
    tx, v = i['tx'], i['h'] - i['ty']
    k = tx % 3
    lang = i['h'] - (tx // 3 * 5) % 3
    if k == 2 or v > lang or (k == 1 and v > lang * 0.45):
        return None, None
    if v > lang - 2:
        return MINT, TUERKIS
    return matt(mix(FARN, FARN_H, v / lang), p), None


def kranz(p, n, i):
    """Strahlenkranz für die eingerollte Kugel: Stacheln nach allen Seiten."""
    dx, dy = i['tx'] + 0.5 - i['w'] / 2, i['ty'] + 0.5 - i['h'] / 2
    r, w = math.hypot(dx, dy), math.atan2(dy, dx)
    f = (w / math.tau * 14) % 1
    spitze = i['w'] / 2 - (1.6 if int(w / math.tau * 14) % 2 else 0)
    breite = max(0.12, 0.42 * (1 - (r - 5) / (spitze - 5)))
    if r < 5 or r > spitze or abs(f - 0.5) > breite:
        return None, None
    return (MINT, TUERKIS) if r > spitze - 1.8 else (matt(mix(FARN, FARN_H, (r - 5) / 5), p), None)


def kopf(p, n, i):
    if p[1] > 7.6 and n[2] > -0.5 or n[1] > 0.5:
        return panzer(p, n, i)
    return matt(GESICHT, p), None


def ruessel(p, n, i):
    return (NASE, None) if n[2] < -0.5 else (matt(mix(GESICHT, PFIRSICH, 0.4), p), None)


def auge(p, n, i):
    return (rgb('#ffffff'), None) if i['tx'] == 0 and i['ty'] == 0 and abs(n[0]) > 0.5 else (NACHT * 0.5, None)


ohr = lambda p, n, i: (matt(PFIRSICH if n[2] < -0.5 else GESICHT, p), None)
bein = lambda p, n, i: (matt(stufen(p[1], (0, NASE), (2, GESICHT)), p), None)


def bauen():
    m = Modell('stachelroller', 1.8, 1.4)
    m.bone('wurzel', (0, 0, 0))
    m.bone('lauf', (0, 0, 0), 'wurzel')
    m.bone('koerper', (0, 6, 0), 'lauf')
    m.box('koerper', (-4.5, 3.4, -5), (9, 7, 11), panzer, name='panzer')
    m.box('koerper', (-3.5, 2.6, -4.6), (7, 2, 10), bauch, name='bauch')
    for k, (kz, h) in enumerate(((-4, 6), (-0.8, 7), (2.4, 7), (5.4, 6))):
        m.bone(f'stachel{k}', (0, 10, kz), 'koerper', (-46, 0, 0))
        m.box(f'stachel{k}', (-5.5, 9, kz), (11, h, 0), stacheln, name='stacheln')
    for s in (1, -1):
        m.bone('seite_' + ('l' if s > 0 else 'r'), (s * 4.4, 8, 0), 'koerper', (0, 0, -s * 62))
        m.box('seite_' + ('l' if s > 0 else 'r'), (s * 4.4, 7.4, -4.5), (0, 6, 10), stacheln, name='stacheln')
    m.bone('kopf', (0, 6, -4.6), 'koerper')
    m.box('kopf', (-3, 3.8, -9), (6, 5, 5), kopf, name='kopf')
    m.stab('kopf', (0, 5.4, -8.6), (0, 4.2, -12.4), 2, 2, ruessel, 'ruessel')
    m.paar('kopf', (2.3, 6, -8.4), (1, 2, 2), auge)
    m.paar('kopf', (2, 8, -6.6), (2.4, 3, 1), ohr, rot=(0, 0, -20))
    m.bone('schwanz', (0, 5, 5.6), 'koerper', (-16, 0, 0))
    m.box('schwanz', (-2, 3.4, 5.4), (4, 3, 5), panzer, name='schwanz')
    m.box('schwanz', (-1, 3.8, 10), (2, 2, 4), panzer, name='schwanz')
    for name, bx, bz in (('vl', 3, -3.4), ('vr', -3, -3.4), ('hl', 3, 3.8), ('hr', -3, 3.8)):
        m.bone('bein_' + name, (bx, 3.6, bz), 'lauf')
        m.box('bein_' + name, (bx - 1.2, 0, bz - 1.6), (2.4, 4, 3), bein, name='bein')
    # eingerollt: sonst winzig klein und unsichtbar
    m.bone('kugel', (0, 6.5, 0), 'wurzel')
    m.box('kugel', (-4.5, 2, -4.5), (9, 9, 9), panzer, name='kugel')
    m.box('kugel', (-4.5, 2, -4.5), (9, 9, 9), panzer, rot=(45, 0, 0), inflate=-0.4, name='kugel')
    for w in ((0, 90, 0), (0, 60, 0), (0, 120, 0), (0, 0, 0), (0, 30, 0), (0, 150, 0)):
        m.box('kugel', (-9, -2.5, 0), (18, 18, 0), kranz, rot=w, pivot=(0, 6.5, 0), name='kranz')
    m.box('kugel', (-9, 6.5, -9), (18, 0, 18), kranz, name='kranz')
    animieren(m)
    m.packen()
    m.malen()
    return m


def animieren(m):
    tau = math.tau
    gross, winzig = (lambda t: (1, 1, 1)), (lambda t: (KLEIN, KLEIN, KLEIN))
    offen = {'kugel': {'gr': winzig}}
    m.anim('stehen', 3.6, {**offen, 'koerper': {'gr': lambda t: (1 + 0.02 * math.sin(t * tau * 2), 1 + 0.02 * math.sin(t * tau * 2), 1)},
                           'kopf': {'rot': lambda t: (8 * math.sin(t * tau) + 3 * math.sin(t * tau * 8), 14 * math.sin(t * tau), 0)}, 'schwanz': {'rot': y(welle(10))},
                           **{f'stachel{k}': {'rot': x(welle(4, -k * 0.1))} for k in range(4)}}, bilder=30)
    sp = {**offen, 'koerper': {'rot': z(welle(4)), 'pos': y(welle(0.3, 0, 2))}, 'kopf': {'rot': x(welle(5, 0.1, 2))}, 'schwanz': {'rot': y(welle(12))},
          **{f'stachel{k}': {'rot': x(welle(6, -k * 0.1, 2))} for k in range(4)}}
    for n, ph in (('vl', 0), ('hr', 0), ('vr', 0.5), ('hl', 0.5)):
        sp['bein_' + n] = {'rot': x(welle(34, ph))}
    m.anim('gehen', 0.7, sp, bilder=14)
    m.anim('kugel', 2.0, {'lauf': {'gr': winzig}, 'kugel': {'gr': lambda t: (1 + 0.03 * math.sin(t * tau),) * 3}}, bilder=8)
    m.anim('rollen', 0.6, {'lauf': {'gr': winzig}, 'kugel': {'gr': gross, 'rot': x(lambda t: 360 * t), 'pos': y(lambda t: 1.2 * abs(math.sin(t * math.pi)))}}, bilder=12)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('gehen', 'kugel', 'rollen'), s=13, mitte=(0, 7, 0), ruhe='stehen')
