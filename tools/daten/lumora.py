"""Daten für Meilenstein 12 (Lumora): Biome, Dimension und Texte.

Aufruf aus dem Repo-Wurzelordner (läuft auch am Ende von generate.py mit):
    python3 tools/daten/lumora.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import ASSETS, DATA, NS, write, rl, spawn, mood  # noqa: E402

DIM = 'lumora'

# Alle Lumora-Biome teilen den dunkeltürkisen Nebel (M12-09); Himmel, Gras und Partikel unterscheiden sich je Region.
# Name: (Himmel, Nebel, Wasser, Wassernebel, Gras, Laub, Partikel, Wahrscheinlichkeit, Regen, deutsch, englisch)
BIOME = {
    'lumora_kronenwald': (0x63B8C8, 0x24706E, 0x2FC8C0, 0x0C4448, 0x3FA850, 0x2E9A48,
                          'minecraft:spore_blossom_air', 0.0030, True, 'Kronenwald', 'Canopy Forest'),
    'lumora_farnschluchten': (0x5AA8B8, 0x2A6E66, 0x3AD0B8, 0x0E4A44, 0x48B060, 0x38A050,
                              'minecraft:spore_blossom_air', 0.0050, True, 'Farnschluchten', 'Fern Gorges'),
    'lumora_sporental': (0x8A80C8, 0x4A3C78, 0x7A6AE0, 0x2A2060, 0x6A9A70, 0x5A8A68,
                         'minecraft:portal', 0.0060, True, 'Sporental', 'Spore Vale'),
    'lumora_bluetenlichtungen': (0x78C8E0, 0x3A8A88, 0x40C8E0, 0x10485A, 0x6AC860, 0x4AB050,
                                 'minecraft:cherry_leaves', 0.0020, True, 'Blütenlichtungen', 'Blossom Glades'),
    'lumora_leuchtsumpf': (0x4A8C9A, 0x1A504E, 0x103A38, 0x041818, 0x3A8A50, 0x2A7A40,
                           'minecraft:warped_spore', 0.0050, True, 'Leuchtsumpf', 'Glow Marsh'),
    'lumora_wurzelkathedrale': (0x5A98A0, 0x204E4A, 0x2AA8A0, 0x0A3A38, 0x4A9048, 0x3A7A3A,
                                'minecraft:mycelium', 0.0040, True, 'Wurzelkathedrale', 'Root Cathedral'),
    'lumora_gischtgaerten': (0x80D0E8, 0x4A9AA0, 0x50E0E8, 0x186068, 0x50C070, 0x40B060,
                             'minecraft:splash', 0.0080, True, 'Gischtgärten', 'Spray Gardens'),
    'lumora_berggarten': (0x88D8F0, 0x5AA8B0, 0x48C8F0, 0x185870, 0x68C070, 0x50A860,
                          'minecraft:white_ash', 0.0015, False, 'Berggarten', 'Summit Gardens'),
}


def welt():
    for name, (himmel, nebel, wasser, wnebel, gras, laub, teil, wk, regen, _, _) in BIOME.items():
        write(os.path.join(DATA, NS, 'worldgen', 'biome', name + '.json'), {
            'has_precipitation': regen, 'temperature': 0.9 if regen else 0.6, 'downfall': 0.9 if regen else 0.3,
            'effects': {'sky_color': himmel, 'fog_color': nebel, 'water_color': wasser, 'water_fog_color': wnebel,
                        'grass_color': gras, 'foliage_color': laub, 'mood_sound': mood(),
                        'particle': {'options': {'type': teil}, 'probability': wk},
                        'music': {'sound': 'minecraft:music.overworld.jungle', 'min_delay': 12000, 'max_delay': 24000,
                                  'replace_current_music': False}},
            # Keine Minecraft-Monster (M12-10); die Lumora-Kreaturen kommen in Meilenstein 12b
            'spawners': {'monster': [], 'creature': [], 'ambient': [], 'axolotls': [], 'underground_water_creature': [],
                         'water_creature': [], 'water_ambient': [spawn('minecraft:tropical_fish', 10, 3, 6)], 'misc': []},
            'spawn_costs': {}, 'carvers': {'air': [], 'liquid': []}, 'features': []})
    write(os.path.join(DATA, NS, 'dimension_type', DIM + '.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.0,
        'logical_height': 640, 'effects': rl(DIM), 'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': -64, 'height': 640, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
    write(os.path.join(DATA, NS, 'dimension', DIM + '.json'), {
        'type': rl(DIM),
        'generator': {'type': rl('multiverse'), 'universe': DIM,
                      'biome_source': {'type': rl('universe'), 'universe': DIM, 'biomes': [rl(n) for n in BIOME]}}})


DE = {
    'universe.riftverse.lumora': 'Lumora',
    'dimension.riftverse.lumora': 'Lumora',
    'einzigartig.riftverse.lumora.erster_besuch': 'Über dir hängen Berge im Himmel. Wasser stürzt von ihren Rändern und zerstäubt, bevor es den Wald erreicht.',
    'einzigartig.riftverse.lumora.rueckkehr.1': 'Die Berge schweben noch, wo du sie gelassen hast.',
    'einzigartig.riftverse.lumora.rueckkehr.2': 'Lumora leuchtet für dich.',
    'einzigartig.riftverse.lumora.rueckkehr.3': 'Irgendwo rauscht ein Wasserfall ins Leere.',
    'einzigartig.riftverse.lumora.rueckkehr.4': 'Der Wald atmet. Willkommen zurück.',
    'halsband.riftverse.welt.lumora': 'Die Berge fliegen! Und warum leuchtet alles?',
}
EN = {
    'universe.riftverse.lumora': 'Lumora',
    'dimension.riftverse.lumora': 'Lumora',
    'einzigartig.riftverse.lumora.erster_besuch': 'Mountains hang in the sky above you. Water pours from their edges and turns to mist before it reaches the forest.',
    'einzigartig.riftverse.lumora.rueckkehr.1': 'The mountains still float where you left them.',
    'einzigartig.riftverse.lumora.rueckkehr.2': 'Lumora glows for you.',
    'einzigartig.riftverse.lumora.rueckkehr.3': 'Somewhere a waterfall roars into nothing.',
    'einzigartig.riftverse.lumora.rueckkehr.4': 'The forest breathes. Welcome back.',
    'halsband.riftverse.welt.lumora': 'The mountains are flying! And why is everything glowing?',
}


def texte():
    for code, tab, i in (('de_de', DE, 9), ('en_us', EN, 10)):
        p = os.path.join(ASSETS, 'lang', code + '.json')
        with open(p, encoding='utf-8') as fh:
            data = json.load(fh)
        data.update(tab)
        for name, v in BIOME.items():
            data[f'biome.{NS}.{name}'] = v[i]
        write(p, data)


def alles():
    welt()
    texte()


if __name__ == '__main__':
    alles()
    print('Lumora: fertig')
