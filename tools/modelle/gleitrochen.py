"""Gleitrochen (M12b-06): segelt in Schwärmen zwischen den schwebenden Bergen. Der Bauch leuchtet nachts wie eine Laterne."""
import math

from geo import Modell, korn, mix, rausch, rgb, welle, x, y, z
from stil import CREME, GOLD, MINT, NACHT, TAGLINIE, TUERKIS, blatt, matt

TIEF, BLAU, LILA, SAUM = rgb('#1b2f5c'), rgb('#2c6a94'), rgb('#7a5ac0'), rgb('#e88ab8')
BAUCH = rgb('#cfe8dc')


def haut(p, n, i):
    a = abs(p[0])
    if n[1] < -0.5:
        # Unterseite: hell, mit Leuchtadern, die vom Bauch in die Flügel laufen
        c = matt(mix(BAUCH, rgb('#8ac8d0'), a / 34), p)
        ader = abs((p[2] + 1) * 0.9 - 3.2 * math.sin(a * 0.22) - 4.2 * round(((p[2] + 1) * 0.9 - 3.2 * math.sin(a * 0.22)) / 4.2)) < 0.55
        if a > 5 and ader:
            return mix(TAGLINIE, BAUCH, 0.3), TUERKIS
        if a <= 5:
            r = math.hypot(p[0], p[2] + 1)
            if abs(r - 3.5) < 0.6 or r < 1.2:
                return GOLD, GOLD
        return c, BAUCH * 0.22
    c = mix(TIEF, BLAU, a / 15) if a < 15 else mix(BLAU, LILA, (a - 15) / 14)
    # heller Saum an der Vorder- und Hinterkante
    if abs(n[2]) > 0.5 or a > 31:
        return matt(SAUM, p), SAUM * 0.35
    if n[1] > 0.5:
        # große Ringe auf den Flügeln, helle Punktreihe auf dem Rücken
        r = math.hypot(a - 14, p[2] + 1.5)
        if abs(r - 3.2) < 0.55:
            return TAGLINIE, TUERKIS * 0.8
        if a < 0.8 and math.floor(p[2]) % 3 == 0:
            return TAGLINIE, MINT * 0.8
    return matt(c, p), None


def auge(p, n, i):
    if abs(n[0]) > 0.5 and i['ty'] > 0 and i['tx'] in (1,):
        return NACHT * 0.5, None
    return (GOLD, GOLD * 0.7) if abs(n[0]) > 0.5 else (matt(TIEF, p), None)


flosse = blatt(BLAU, LILA, TUERKIS, TUERKIS * 0.8, SAUM, TAGLINIE)


def bauen():
    m = Modell('gleitrochen', 6, 2)
    m.bone('wurzel', (0, 0, 0))
    m.bone('koerper', (0, 7, 0), 'wurzel')
    m.box('koerper', (-5, 5, -11), (10, 4, 21), haut, name='rumpf')
    m.box('koerper', (-3, 8.6, -8), (6, 1.4, 14), haut, name='ruecken')
    m.box('koerper', (-4, 5.4, -15), (8, 3, 5), haut, name='kopf')
    m.paar('koerper', (3.4, 7, -14), (1.4, 2, 3), auge)
    for s, sn in ((1, 'l'), (-1, 'r')):
        # Kopflappen wie zwei kleine Paddel
        m.bone('lappen_' + sn, (s * 3, 6.6, -14.5), 'koerper', (0, s * -10, 0))
        m.box('lappen_' + sn, (min(s * 2, s * 4), 5.6, -20), (2, 1, 6), haut, name='lappen')
        # Flügel in drei Gliedern
        kn, q = 'koerper', lambda a, b: min(s * a, s * b)
        for k, (a, b, z0, tief, dick) in enumerate(((5, 15, -10, 17, 2), (15, 25, -7, 13, 2), (25, 34, -3, 9, 1))):
            name = f'fluegel{k + 1}_{sn}'
            m.bone(name, (s * a, 7, 0), kn)
            m.box(name, (q(a - 0.2, b), 7 - dick / 2, z0), (b - a + 0.2, dick, tief), haut, name='fluegel')
            kn = name
        m.bone('hflosse_' + sn, (s * 3, 7, 9), 'koerper', (0, s * 26, 0))
        m.box('hflosse_' + sn, (q(1.5, 6.5), 7, 9), (5, 0, 8), haut, name='hflosse')
    m.bone('schwanz1', (0, 7, 9.5), 'koerper')
    m.box('schwanz1', (-1.5, 6, 9), (3, 2, 9), haut, name='schwanz')
    m.bone('schwanz2', (0, 7, 17.5), 'schwanz1')
    m.box('schwanz2', (-1, 6.4, 17), (2, 1.2, 12), haut, name='schwanz')
    m.bone('schwanz3', (0, 7, 28.5), 'schwanz2')
    m.box('schwanz3', (-0.5, 6.5, 28), (1, 1, 11), haut, name='schwanz')
    m.box('schwanz3', (0, 7, 36), (0, 9, 6), flosse, rot=(-84, 0, 0), pivot=(0, 7, 37), name='schwanzblatt')
    animieren(m)
    m.packen()
    m.malen()
    return m


def animieren(m):
    tau = math.tau

    def flug(name, dauer, hub, nick, bilder=24):
        """Welle vom Körper zur Flügelspitze; der Körper hebt sich gegen den Schlag."""
        sp = {'koerper': {'pos': y(lambda t: -hub * 0.05 * math.sin(t * tau)), 'rot': x(lambda t: nick * math.cos(t * tau))},
              'lappen_l': {'rot': x(welle(8, 0.3))}, 'lappen_r': {'rot': x(welle(8, 0.3))},
              'hflosse_l': {'rot': z(welle(10, -0.3))}, 'hflosse_r': {'rot': z(welle(-10, -0.3))}}
        for k, (a, ph) in enumerate(((0.8, 0), (0.9, -0.12), (1.1, -0.24))):
            sp[f'fluegel{k + 1}_l'] = {'rot': z(lambda t, a=a, ph=ph: hub * a * math.sin((t + ph) * tau) + (3 if hub < 12 else 0))}
            sp[f'fluegel{k + 1}_r'] = {'rot': z(lambda t, a=a, ph=ph: -hub * a * math.sin((t + ph) * tau) - (3 if hub < 12 else 0))}
            sp[f'schwanz{k + 1}'] = {'rot': lambda t, k=k: (3 * math.sin((t - k * 0.1) * tau), 7 * math.sin((t * 1 - k * 0.14) * tau), 0)}
        m.anim(name, dauer, sp, bilder=bilder)

    flug('gleiten', 4.0, 7, 1.5)
    flug('schlagen', 1.7, 22, 4)
    # Schwanzhieb: holt aus und peitscht herum
    peitsche = lambda t, k: (-34 * math.sin(min(1, t / 0.45) * math.pi / 2) if t < 0.45 else -34 + 96 * min(1, (t - 0.45) / 0.18) if t < 0.8 else 62 * (1 - (t - 0.8) / 0.2)) * (0.5 + 0.35 * k)
    m.anim('hieb', 0.9, {**{f'schwanz{k + 1}': {'rot': y(lambda t, k=k: peitsche(max(0, t - k * 0.04), k))} for k in range(3)},
                         'koerper': {'rot': lambda t: (-8 * math.sin(t * math.pi), 24 * math.sin(t * tau), 14 * math.sin(t * math.pi))}}, schleife=False, bilder=22)


if __name__ == '__main__':
    import sys
    m = bauen()
    m.schreiben()
    print(m.name, m.tw, 'x', m.th, len([k for b in m.reihen for k in b.kaesten]), 'Kästen')
    if len(sys.argv) > 1:
        from PIL import Image
        o = Image.new('RGB', (1320, 1080))
        for i, a in enumerate((dict(az=35, neig=25), dict(az=20, neig=60), dict(az=0, neig=5), dict(az=30, neig=-40), dict(az=30, neig=-40, nacht=True),
                               dict(az=150, neig=20), dict(az=40, neig=20, anim='schlagen', t=.25), dict(az=40, neig=20, anim='schlagen', t=.7), dict(az=40, neig=30, anim='hieb', t=.62))):
            a = {'anim': 'gleiten', **a}
            o.paste(m.bild(s=6, groesse=(440, 360), mitte=(0, 7, 5), **a), ((i % 3) * 440, (i // 3) * 360))
        o.save(sys.argv[1])
