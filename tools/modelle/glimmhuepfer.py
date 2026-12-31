"""Glimmhüpfer (M12b-12): kleiner Hüpfer mit Blattohren und einer Laterne am Schwanz. Beute des Nachtpirschers."""
import math

from geo import Modell, korn, mix, rgb, welle, x, y, z
from stil import CREME, GOLD, MINT, NACHT, blatt, matt, sterne

LIMETTE, WALD, BAUCH = rgb('#9ac84a'), rgb('#3f7a4a'), rgb('#f0e8b0')


def fell(p, n, i):
    h = p[1]
    c = matt(BAUCH if h < 3.2 or n[1] < -0.5 else mix(LIMETTE, WALD, (h - 4) / 5), p)
    if n[1] > -0.5 and h > 4 and sterne(p, 2.6, 0.6):
        return CREME, GOLD * 0.9
    return c, None


def kopf(p, n, i):
    if n[2] < -0.5:
        if p[1] < 6.6:
            return matt(BAUCH, p), None
        if abs(p[0]) < 0.6 and p[1] < 7.6:
            return rgb('#d86a7a'), None
    return matt(mix(LIMETTE, WALD, (p[1] - 7) / 5), p), None


def auge(p, n, i):
    if abs(n[0]) < 0.5 and n[2] > -0.5:
        return WALD, None
    if abs(n[0]) > 0.5 and i['ty'] == 0 and p[2] < -6.2:      # ein Glanzpunkt, nur von der Seite
        return rgb('#ffffff'), rgb('#ffffff') * 0.6
    return NACHT * 0.5, None


bein = lambda p, n, i: (matt(mix(WALD, LIMETTE, p[1] / 6), p), None)
lampe = lambda p, n, i: (mix(rgb('#e8a030'), GOLD, korn(p, 3)), GOLD * (0.75 + 0.25 * korn(p, 3)))
stiel = lambda p, n, i: (matt(WALD, p), None)
ohr = blatt(LIMETTE, WALD, MINT, GOLD * 0.8, GOLD, rgb('#e8f0a0'))


def bauen():
    m = Modell('glimmhuepfer', 1.2, 1.2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 4, 2), 'wurzel')
    m.box('koerper', (-3, 2, -3), (6, 5.4, 7), fell, rot=(-12, 0, 0), pivot=(0, 4, 2), name='rumpf')
    m.bone('kopf', (0, 6.6, -2), 'koerper')
    m.box('kopf', (-3, 5, -7), (6, 5, 5), kopf, name='kopf')
    m.paar('kopf', (2.2, 7, -7.3), (1.2, 2, 2), auge)
    for s, sn in ((1, 'l'), (-1, 'r')):
        m.bone('ohr_' + sn, (s * 2, 9.6, -3.4), 'kopf', (-34, 0, s * 20))
        m.box('ohr_' + sn, (s * 2 - 2.5, 9.2, -3.4), (5, 7, 0), ohr, name='ohr')
        m.bone('hbein_' + sn, (s * 3, 4, 2.4), 'koerper')
        m.box('hbein_' + sn, (s * 3.4 - 1.2, 1.4, 0), (2.4, 4, 4.6), bein, name='schenkel')
        m.bone('hfuss_' + sn, (s * 3.4, 1.4, 4), 'hbein_' + sn)
        m.box('hfuss_' + sn, (s * 3.4 - 1, 0, -1.4), (2, 1.2, 6), bein, name='fuss')
        m.bone('vbein_' + sn, (s * 2, 3, -2), 'koerper')
        m.box('vbein_' + sn, (s * 2 - 0.8, 0, -3), (1.6, 3.4, 1.6), bein, name='vbein')
    m.bone('schwanz', (0, 5.4, 4), 'koerper')
    m.stab('schwanz', (0, 5.4, 3.8), (0, 9.4, 7.4), 1, 1, stiel, 'stiel')
    m.box('schwanz', (-1.5, 9, 6.4), (3, 3, 3), lampe, name='lampe')
    animieren(m)
    m.packen()
    m.malen()
    return m


def animieren(m):
    tau = math.tau
    m.anim('stehen', 3.0, {
        'koerper': {'gr': lambda t: (1 + 0.03 * math.sin(t * tau * 3), 1 + 0.03 * math.sin(t * tau * 3), 1)},
        'kopf': {'rot': lambda t: (4 * math.sin(t * tau), 16 * (math.sin((t - 0.4) / 0.2 * math.pi) if 0.4 < t < 0.6 else 0), 0)},
        'ohr_l': {'rot': z(lambda t: 14 * math.sin((t - 0.7) / 0.1 * math.pi) if 0.7 < t < 0.8 else 0)},
        'ohr_r': {'rot': z(lambda t: -14 * math.sin((t - 0.15) / 0.1 * math.pi) if 0.15 < t < 0.25 else 0)},
        'schwanz': {'rot': lambda t: (6 * math.sin(t * tau * 2), 0, 10 * math.sin(t * tau))}}, bilder=30)
    # Hüpfen: ein Bogen je Schleife
    auf = lambda t: math.sin(t * math.pi)
    m.anim('huepfen', 0.45, {
        'koerper': {'pos': y(lambda t: 4.5 * auf(t)), 'rot': x(lambda t: -26 * math.cos(t * math.pi))},
        'kopf': {'rot': x(lambda t: 16 * math.cos(t * math.pi))},
        **{'hbein_' + q: {'rot': x(lambda t: 58 * auf(t) - 6)} for q in 'lr'}, **{'hfuss_' + q: {'rot': x(lambda t: 44 * auf(t))} for q in 'lr'},
        **{'vbein_' + q: {'rot': x(lambda t: -44 * auf(t))} for q in 'lr'},
        'ohr_l': {'rot': x(lambda t: -26 * auf(t))}, 'ohr_r': {'rot': x(lambda t: -26 * auf(t))}, 'schwanz': {'rot': x(lambda t: 24 * math.cos(t * math.pi))}}, bilder=12)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        m.tafel(sys.argv[1], ('huepfen',), s=17, mitte=(0, 7, 0), ruhe='stehen')
