"""Daten für Meilenstein 11c (mehr Details in vier Welten): die Sonderbiome und ihre Namen.

Die Biome hängen hinten an die Biomliste der Dimensionen an; vorne bleiben die Grundbiome, damit die Auswahl der
Grundbiome gleich bleibt (siehe UniverseBiomeSource). Aufruf aus dem Repo-Wurzelordner (läuft auch am Ende von
generate.py mit):
    python3 tools/daten/welten_11c.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import ASSETS, DATA, NS, write, rl, spawn, biome  # noqa: E402

# Sonderbiom: (Dimension, Niederschlag, Farben, Monster, Tiere, Temperatur, deutscher Name, englischer Name)
SKY = [spawn('minecraft:phantom', 20, 1, 2), spawn('minecraft:skeleton', 40, 1, 2), spawn('minecraft:spider', 30, 1, 2)]
SKY_TIERE = [spawn('minecraft:sheep', 8, 2, 3), spawn('minecraft:chicken', 8, 2, 4)]
TOX = [spawn('minecraft:slime', 60, 1, 3), spawn('minecraft:zombie', 40, 2, 3), spawn('minecraft:spider', 30, 1, 2),
       spawn('minecraft:witch', 10, 1, 1)]
FROESCHE = [spawn('minecraft:frog', 10, 2, 4)]
SPIEGEL = [spawn('minecraft:skeleton', 40, 1, 2), spawn('minecraft:stray', 30, 1, 2), spawn('minecraft:enderman', 10, 1, 1)]
SPIEGEL_TIERE = [spawn('minecraft:rabbit', 6, 1, 2), spawn('minecraft:fox', 4, 1, 2)]

SONDER = {
    # Niedriggravitation: Inselarten
    'schwebe_wald': ('niedriggravitation', True,
                     {'sky_color': 0x8FCFEA, 'fog_color': 0xDCF2E8, 'water_color': 0x5AB0E8, 'water_fog_color': 0x2A6AB0,
                      'grass_color': 0x6FB85A, 'foliage_color': 0x4F9A40}, SKY, SKY_TIERE, 0.7, 'Schwebewald', 'Floating Woods'),
    'schwebe_fels': ('niedriggravitation', False,
                     {'sky_color': 0xA8B8D0, 'fog_color': 0xD8DCE4, 'water_color': 0x6A90C0, 'water_fog_color': 0x30507A,
                      'grass_color': 0x9AA88A, 'foliage_color': 0x7A8A70}, SKY, SKY_TIERE, 0.5, 'Felsschollen', 'Rock Floes'),
    'schwebe_kristall': ('niedriggravitation', False,
                         {'sky_color': 0xC0B0F8, 'fog_color': 0xEEE4FF, 'water_color': 0x9A8BFF, 'water_fog_color': 0x5A4AB0,
                          'grass_color': 0xA8B8E8, 'foliage_color': 0x8A98D0}, SKY, SKY_TIERE, 0.6, 'Kristallschollen', 'Crystal Floes'),
    'schwebe_see': ('niedriggravitation', True,
                    {'sky_color': 0x88C8FF, 'fog_color': 0xE0F0FF, 'water_color': 0x3FA0FF, 'water_fog_color': 0x1A5AA0,
                     'grass_color': 0x8AD890, 'foliage_color': 0x6AC070}, SKY, SKY_TIERE, 0.8, 'Teichinseln', 'Pond Isles'),
    # Spiegelwelt
    'spiegel_prisma': ('spiegelwelt', True,
                       {'sky_color': 0xC8D8FF, 'fog_color': 0xF4F8FF, 'water_color': 0xB8D8FF, 'water_fog_color': 0x6A8AC0,
                        'grass_color': 0xB8D0C8, 'foliage_color': 0x98B0A8}, SPIEGEL, SPIEGEL_TIERE, 0.3, 'Prismenfeld', 'Prism Field'),
    'spiegel_glasseen': ('spiegelwelt', True,
                         {'sky_color': 0xB0E0FF, 'fog_color': 0xEAF8FF, 'water_color': 0xA0E8FF, 'water_fog_color': 0x5AA0C8,
                          'grass_color': 0xB0D8D0, 'foliage_color': 0x90B8B0}, SPIEGEL, SPIEGEL_TIERE, 0.0, 'Glasseen', 'Glass Lakes'),
    # Toxische Welt
    'toxisch_totwald': ('toxische_welt', True,
                        {'sky_color': 0x98A060, 'fog_color': 0xA0A070, 'water_color': 0x9AB830, 'water_fog_color': 0x5A7010,
                         'grass_color': 0x8A8A40, 'foliage_color': 0x6A6A30}, TOX, FROESCHE, 0.7, 'Toter Wald', 'Dead Forest'),
    'toxisch_knochen': ('toxische_welt', False,
                        {'sky_color': 0xD0C890, 'fog_color': 0xE0D8B0, 'water_color': 0xC8D850, 'water_fog_color': 0x8A9A20,
                         'grass_color': 0xB8B070, 'foliage_color': 0x9A9050}, TOX, [], 1.0, 'Knochenbecken', 'Bone Basin'),
    'toxisch_schleim': ('toxische_welt', True,
                        {'sky_color': 0x80C860, 'fog_color': 0x90D070, 'water_color': 0x7AE040, 'water_fog_color': 0x3A8A10,
                         'grass_color': 0x6AC040, 'foliage_color': 0x4AA030}, TOX, FROESCHE, 0.8, 'Schleimgrotten', 'Slime Grottoes'),
}


def welt():
    for name, (dim, regen, farben, monster, tiere, temp, _, _) in SONDER.items():
        biome(name, regen, farben, monster, tiere, temperature=temp)
    # Die Sonderbiome hinten an die Biomlisten der Dimensionen und der gezüchteten Universen hängen
    for dim in sorted({v[0] for v in SONDER.values()} | {'gezuechtet'}):
        p = os.path.join(DATA, NS, 'dimension', dim + '.json')
        with open(p, encoding='utf-8') as fh:
            d = json.load(fh)
        liste = d['generator']['biome_source']['biomes']
        for name, v in SONDER.items():
            if (dim == 'gezuechtet' or v[0] == dim) and rl(name) not in liste:
                liste.append(rl(name))
        write(p, d)


def texte():
    for code, i in (('de_de', 6), ('en_us', 7)):
        p = os.path.join(ASSETS, 'lang', code + '.json')
        with open(p, encoding='utf-8') as fh:
            data = json.load(fh)
        for name, v in SONDER.items():
            data[f'biome.{NS}.{name}'] = v[i]
        write(p, data)


def alles():
    welt()
    texte()


if __name__ == '__main__':
    alles()
    print('Meilenstein 11c: fertig')
