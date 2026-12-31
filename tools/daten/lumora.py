"""Daten für Meilenstein 12 (Lumora): Biome, Dimension und Texte.

Aufruf aus dem Repo-Wurzelordner (läuft auch am Ende von generate.py mit):
    python3 tools/daten/lumora.py
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import ASSETS, DATA, NS, write, rl, spawn, mood, tex, block_model, blockstate, variant, loot_self, tag, item_from_block, item_generated, shaped_vanilla, shapeless_vanilla  # noqa: E402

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
            # Keine Minecraft-Monster (M12-10). Die Lumora-Tiere setzt LumoraBestand.java: Sie leben unter den Bergen, im Wasser
            # und in der Luft, das trifft Minecraft mit seinen Listen nicht.
            'spawners': {'monster': [], 'creature': [], 'ambient': [], 'axolotls': [], 'underground_water_creature': [],
                         'water_creature': [], 'water_ambient': [spawn('minecraft:tropical_fish', 10, 3, 6)], 'misc': []},
            'spawn_costs': {}, 'carvers': {'air': [], 'liquid': []}, 'features': []})
    write(os.path.join(DATA, NS, 'dimension_type', DIM + '.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0,
        # Unter den großen Bergen kommt kein Himmelslicht an; ohne Grundlicht wäre es dort am Tag stockdunkel
        'ambient_light': 0.12,
        'logical_height': 640, 'effects': rl(DIM), 'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': -64, 'height': 640, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
    write(os.path.join(DATA, NS, 'dimension', DIM + '.json'), {
        'type': rl(DIM),
        'generator': {'type': rl('multiverse'), 'universe': DIM,
                      'biome_source': {'type': rl('universe'), 'universe': DIM, 'biomes': [rl(n) for n in BIOME]}}})


# =============================================================================
# Blöcke (Meilenstein 12a)
# =============================================================================
LEUCHTEN = {'block_light': 15, 'sky_light': 15}
EINFACH = ['glockenbusch', 'dornenlicht', 'federbusch', 'sternenklee', 'kugelpilz', 'wirbelbluete', 'kristallrose',
           'tauglocke', 'schwebsamen', 'fangkelch']
HOCH = ['faecherfarn', 'laternengras', 'leuchtschilf', 'atemblatt', 'sonnenkelch', 'mondlilie']
HAENGEND = ['seufzerbluete', 'luftknolle', 'perlenranke', 'perlenranke_spitze', 'traenenranke', 'traenenranke_spitze',
            'lichtliane', 'lichtliane_spitze']
AUFSITZER = ['teppichflechte', 'funkenorchidee', 'wuergranke']
HOLZ = ['lumenholz', 'lumenholz_ader', 'schirmholz', 'wurzelholz', 'wurzelholz_ader', 'weidenholz', 'palmholz',
        'hoehenbirke_holz', 'riesenfarn_stamm', 'schirmling_stiel', 'sporenturm_stiel']
LAUB = ['lumenlaub', 'schirmlaub', 'schirmlaub_unterseite', 'traenenlaub', 'palmwedel', 'hoehenbirke_laub', 'farnwedel']
WUERFEL = ['schirmling_hut', 'schirmling_lamellen', 'sporenturm_kappe']
BF = ('false', 'true')


def kreuz(name, textur, leuchtet):
    extra = {'neoforge_data': LEUCHTEN} if leuchtet else {}
    flaeche = {'uv': [0, 0, 16, 16], 'texture': '#cross'}
    block_model(name, 'minecraft:block/block', {'cross': tex(textur), 'particle': tex(textur)},
                ambientocclusion=False, render_type='minecraft:cutout', elements=[
                    {'from': [0.8, 0, 8], 'to': [15.2, 16, 8], 'shade': False, **extra,
                     'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True},
                     'faces': {'north': flaeche, 'south': flaeche}},
                    {'from': [8, 0, 0.8], 'to': [8, 16, 15.2], 'shade': False, **extra,
                     'rotation': {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True},
                     'faces': {'west': flaeche, 'east': flaeche}}])


def flach(name, textur, leuchtet):
    """Flache Pflanze an der Nordseite des Blocks (wie Leuchtflechte); die Blockstates drehen sie."""
    extra = {'neoforge_data': LEUCHTEN} if leuchtet else {}
    f = {'uv': [0, 0, 16, 16], 'texture': '#t'}
    block_model(name, 'minecraft:block/block', {'t': tex(textur), 'particle': tex(textur)}, ambientocclusion=False,
                render_type='minecraft:cutout', elements=[{'from': [0, 0, 0.1], 'to': [16, 16, 0.1], 'shade': False, **extra,
                                                           'faces': {'north': f, 'south': f}}])


def item_tex(name, textur):
    write(os.path.join(ASSETS, 'models', 'item', name + '.json'), {
        'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:block/{textur}'}})


def an(l, a):
    return 'true' in (l, a)


def modelle():
    for n in EINFACH:
        kreuz(n, n, False)
        kreuz(n + '_an', n + '_an', True)
        blockstate(n, {f'angeregt={a},leuchtet={l}': variant(n + ('_an' if an(l, a) else '')) for l in BF for a in BF})
        item_tex(n, n + '_an')
    for n in HOCH:
        for h in ('unten', 'oben'):
            kreuz(f'{n}_{h}', f'{n}_{h}', False)
            kreuz(f'{n}_{h}_an', f'{n}_{h}_an', True)
        if n == 'faecherfarn':
            for h in ('unten', 'oben'):
                kreuz(f'faecherfarn_eingerollt_{h}', f'faecherfarn_eingerollt_{h}', False)
        v = {}
        for half, h in (('lower', 'unten'), ('upper', 'oben')):
            for l in BF:
                for a in BF:
                    if n == 'faecherfarn' and a == 'true':
                        m = f'faecherfarn_eingerollt_{h}'
                    else:
                        m = f'{n}_{h}' + ('_an' if an(l, a) else '')
                    v[f'angeregt={a},half={half},leuchtet={l}'] = variant(m)
        blockstate(n, v)
        item_tex(n, n + '_oben_an')
    for n in HAENGEND:
        beeren = n.startswith('perlenranke')
        kreuz(n, n, False)
        kreuz(n + '_an', n + '_an', True)
        if beeren:
            kreuz(n.replace('perlenranke', 'perlenranke') + '_beeren', n + '_beeren', False)
            kreuz(n + '_beeren_an', n + '_beeren_an', True)
        v = {}
        for b in BF:
            for l in BF:
                for a in BF:
                    m = n + ('_beeren' if beeren and b == 'true' else '') + ('_an' if an(l, a) else '')
                    v[f'angeregt={a},berries={b},leuchtet={l}'] = variant(m)
        blockstate(n, v)
        if not n.endswith('_spitze'):
            item_tex(n, n + '_an')
    # Flach: Teppichflechte, Funkenorchidee, Würgranke; FACING zeigt vom Träger weg
    dreh = {'south': (0, 0), 'west': (0, 90), 'north': (0, 180), 'east': (0, 270), 'down': (270, 0), 'up': (90, 0)}
    for n in AUFSITZER:
        flach(n, n, False)
        flach(n + '_an', n + '_an', True)
        v = {}
        for fa, (x, y) in dreh.items():
            for l in BF:
                for a in BF:
                    vv = variant(n + ('_an' if an(l, a) else ''), x, y)
                    vv['uvlock'] = True
                    v[f'angeregt={a},facing={fa},leuchtet={l}'] = vv
        blockstate(n, v)
        item_tex(n, n + '_an')
    # Pulsmoos: Teppich, tagsüber, nachts, angeregt
    for m, t in (('pulsmoos', 'pulsmoos'), ('pulsmoos_an', 'pulsmoos_an'), ('pulsmoos_hell', 'pulsmoos_hell')):
        block_model(m, 'minecraft:block/carpet', {'wool': tex(t)}, render_type='minecraft:cutout')
    blockstate('pulsmoos', {f'angeregt={a},leuchtet={l}': variant('pulsmoos_hell' if a == 'true' else 'pulsmoos_an' if l == 'true' else 'pulsmoos')
                            for l in BF for a in BF})
    item_from_block('pulsmoos')
    # Spiegelseerose: neun Teile, Teil 4 ist die Mitte
    for i in range(9):
        for s in ('', '_an'):
            t = f'spiegelseerose_{i}{s}'
            ff = {'uv': [0, 0, 16, 16], 'texture': '#t'}
            el = {'from': [0, 0.25, 0], 'to': [16, 0.25, 16], 'faces': {'up': ff, 'down': {**ff, 'uv': [0, 16, 16, 0]}}}
            if s:
                el['neoforge_data'] = LEUCHTEN
            block_model(t, 'minecraft:block/block', {'t': tex(t), 'particle': tex(t)}, ambientocclusion=False,
                        render_type='minecraft:cutout', elements=[el])
    blockstate('spiegelseerose', {f'angeregt={a},leuchtet={l},level={i}': variant(f'spiegelseerose_{i}' + ('_an' if an(l, a) else ''))
                                  for i in range(9) for l in BF for a in BF})
    item_tex('spiegelseerose', 'spiegelseerose_4_an')
    # Schleiertang
    kreuz('schleiertang', 'schleiertang', False)
    kreuz('schleiertang_an', 'schleiertang_an', True)
    blockstate('schleiertang', {f'angeregt={a},leuchtet={l}': variant('schleiertang' + ('_an' if an(l, a) else '')) for l in BF for a in BF})
    item_tex('schleiertang', 'schleiertang_an')
    # Holz
    for n in HOLZ:
        block_model(n, 'minecraft:block/cube_column', {'end': tex(n + '_top'), 'side': tex(n)})
        block_model(n + '_horizontal', 'minecraft:block/cube_column_horizontal', {'end': tex(n + '_top'), 'side': tex(n)})
        blockstate(n, {'axis=y': variant(n), 'axis=z': variant(n + '_horizontal', x=90), 'axis=x': variant(n + '_horizontal', x=90, y=90)})
        item_from_block(n)
    # Harzader: angezapft ist sie dunkel (M12b-16)
    block_model('lumenholz_ader_leer', 'minecraft:block/cube_column', {'end': tex('lumenholz_ader_top'), 'side': tex('lumenholz_ader_leer')})
    block_model('lumenholz_ader_leer_horizontal', 'minecraft:block/cube_column_horizontal', {'end': tex('lumenholz_ader_top'), 'side': tex('lumenholz_ader_leer')})
    blockstate('lumenholz_ader', {f'axis={a},voll={v}': variant('lumenholz_ader' + ('' if v == 'true' else '_leer') + ('' if a == 'y' else '_horizontal'),
                                                                x=0 if a == 'y' else 90, y=90 if a == 'x' else 0) for a in 'xyz' for v in BF})
    lumenharz_modelle()
    for n in LAUB:
        block_model(n, 'minecraft:block/leaves', {'all': tex(n)}, render_type='minecraft:cutout_mipped')
        blockstate(n, {'': variant(n)})
        item_from_block(n)
    for n in WUERFEL:
        block_model(n, 'minecraft:block/cube_all', {'all': tex(n)})
        blockstate(n, {'': variant(n)})
        item_from_block(n)
    # Fallwasser und Gischt
    block_model('fallwasser', 'minecraft:block/cube_all', {'all': tex('fallwasser')}, render_type='minecraft:translucent')
    blockstate('fallwasser', {'': variant('fallwasser')})
    write(os.path.join(ASSETS, 'models', 'block', 'gischt.json'), {'textures': {'particle': 'minecraft:block/water_still'}})
    blockstate('gischt', {'': variant('gischt')})
    write(os.path.join(ASSETS, 'models', 'block', 'gluehwuermchen.json'), {'textures': {'particle': 'minecraft:block/glowstone'}})
    blockstate('gluehwuermchen', {'': variant('gluehwuermchen')})
    write(os.path.join(ASSETS, 'models', 'item', 'perlenbeere.json'), {
        'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/perlenbeere'}})


def schere_oder_behutsam():
    return {'condition': 'minecraft:any_of', 'terms': [
        {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}},
        {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
            {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]}


def loot():
    for n in EINFACH + AUFSITZER + HOLZ + WUERFEL + ['pulsmoos', 'spiegelseerose', 'seufzerbluete', 'luftknolle',
                                                    'perlenranke', 'traenenranke', 'lichtliane']:
        loot_self(n)
    # Spitzen geben die Ranke
    for n in ('perlenranke', 'traenenranke', 'lichtliane'):
        write(os.path.join(DATA, NS, 'loot_table', 'blocks', n + '_spitze.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': rl(n)}],
                                                  'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
            'random_sequence': f'{NS}:blocks/{n}_spitze'})
    # Schleiertang nur mit Schere (wie Seegras)
    for n in ['schleiertang'] + LAUB:
        write(os.path.join(DATA, NS, 'loot_table', 'blocks', n + '.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
                {'type': 'minecraft:item', 'name': rl(n), 'conditions': [schere_oder_behutsam()]}]}],
            'random_sequence': f'{NS}:blocks/{n}'})
    # Hohe Pflanzen: nur die untere Hälfte gibt etwas
    for n in HOCH:
        write(os.path.join(DATA, NS, 'loot_table', 'blocks', n + '.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': rl(n),
                'conditions': [{'condition': 'minecraft:block_state_property', 'block': rl(n), 'properties': {'half': 'lower'}}]}],
                'conditions': [{'condition': 'minecraft:survives_explosion'}]}],
            'random_sequence': f'{NS}:blocks/{n}'})


    for n in ['lumenlampe_' + f for f in LAMPEN] + ['lumenfackel', 'leuchtteppich']:
        loot_self(n)
    # Tiere (Meilenstein 12b)
    tierbeute('lumbok', [('lumbok_haut', 1, 3), ('lumbok_fleisch', 2, 4)])
    tierbeute('gleitrochen', [('minecraft:phantom_membrane', 0, 2)])
    tierbeute('nachtpirscher', [('leuchtklaue', 1, 2)])
    tierbeute('schleierqualle', [('minecraft:slime_ball', 0, 2)])
    tierbeute('sumpflauerer', [('minecraft:glow_ink_sac', 1, 3), ('minecraft:leather', 0, 2)])
    tierbeute('klippenschwinge', [('minecraft:feather', 2, 5)])
    tierbeute('stachelroller', [('leuchtstachel', 2, 5)])
    tierbeute('glimmhuepfer', [('minecraft:glowstone_dust', 0, 1)])


def tierbeute(tier, dinge):
    """Beute eines Tiers; Plünderung erhöht die Menge. Brennt das Tier, ist das Fleisch gebraten."""
    pools = []
    for ding, lo, hi in dinge:
        f = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
             {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
              'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]
        if ding.endswith('_fleisch'):
            f.insert(1, {'function': 'minecraft:furnace_smelt', 'conditions': [{
                'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'flags': {'is_on_fire': True}}}]})
        pools.append({'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': ding if ':' in ding else rl(ding), 'functions': f}]})
    write(os.path.join(DATA, NS, 'loot_table', 'entities', tier + '.json'), {
        'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'{NS}:entities/{tier}'})


def rezepte():
    lumenharz_rezepte()
    for art, zeit in (('smelting', 200), ('smoking', 100), ('campfire_cooking', 600)):
        write(os.path.join(DATA, NS, 'recipe', 'lumora', f'lumbok_braten_{art}.json'), {
            'type': 'minecraft:' + art, 'category': 'food', 'cookingtime': zeit, 'experience': 0.35,
            'ingredient': {'item': rl('lumbok_fleisch')}, 'result': {'id': rl('lumbok_braten')}})


TIER_ITEMS = {'lumbok_haut': ('Lumbok-Haut', 'Lumbok Hide'), 'lumbok_fleisch': ('Rohes Lumbok-Fleisch', 'Raw Lumbok'),
              'lumbok_braten': ('Lumbok-Braten', 'Cooked Lumbok'), 'leuchtklaue': ('Leuchtklaue', 'Glow Claw'),
              'leuchtstachel': ('Leuchtstachel', 'Glow Quill')}
TIER_NAMEN = {'lumbok': ('Lumbok', 'Lumbok'), 'gleitrochen': ('Gleitrochen', 'Glider Ray'), 'nachtpirscher': ('Nachtpirscher', 'Night Stalker'),
              'schleierqualle': ('Schleierqualle', 'Veil Jelly'), 'sumpflauerer': ('Sumpflauerer', 'Marsh Lurker'),
              'klippenschwinge': ('Klippenschwinge', 'Cliffwing'), 'stachelroller': ('Stachelroller', 'Quill Roller'),
              'glimmhuepfer': ('Glimmhüpfer', 'Glimmer Hopper')}
# Was den Nachtpirscher vertreibt (Block und Item)
LICHT = ['minecraft:' + n for n in ('torch', 'lantern', 'soul_torch', 'soul_lantern', 'campfire', 'soul_campfire', 'glowstone', 'sea_lantern',
                                    'jack_o_lantern', 'end_rod', 'shroomlight', 'redstone_lamp')]


# ------------------------------------------------------------------ Lumenharz und was man daraus baut (M12b-16 bis 19)
LAMPEN = ['tuerkis', 'violett', 'magenta', 'gold']
DINGE = {'lumenharz': ('Lumenharz', 'Lumen Resin'), 'lumenlinse': ('Lumenlinse', 'Lumen Lens'), 'klauendolch': ('Klauendolch', 'Claw Dagger'),
         'herbarium': ('Herbarium', 'Herbarium')}
DING_BLOECKE = {'lumenlampe_tuerkis': ('Türkise Lumenlampe', 'Turquoise Lumen Lamp'), 'lumenlampe_violett': ('Violette Lumenlampe', 'Violet Lumen Lamp'),
                'lumenlampe_magenta': ('Magenta Lumenlampe', 'Magenta Lumen Lamp'), 'lumenlampe_gold': ('Goldene Lumenlampe', 'Golden Lumen Lamp'),
                'lumenfackel': ('Lumenfackel', 'Lumen Torch'), 'lumenfackel_wand': ('Lumenfackel', 'Lumen Torch'),
                'leuchtteppich': ('Leuchtteppich', 'Glow Carpet')}


def lumenharz_modelle():
    for n in ('lumenharz', 'lumenlinse', 'herbarium'):
        item_generated(n)
    item_generated('klauendolch', handheld=True)
    for f in LAMPEN:
        n = 'lumenlampe_' + f
        block_model(n, 'minecraft:block/cube_all', {'all': tex(n)})
        blockstate(n, {'': variant(n)})
        item_from_block(n)
    block_model('lumenfackel', 'minecraft:block/template_torch', {'torch': tex('lumenfackel')}, render_type='minecraft:cutout')
    block_model('lumenfackel_wand', 'minecraft:block/template_torch_wall', {'torch': tex('lumenfackel')}, render_type='minecraft:cutout')
    blockstate('lumenfackel', {'': variant('lumenfackel')})
    blockstate('lumenfackel_wand', {f'facing={d}': variant('lumenfackel_wand', y=y) for d, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270))})
    write(os.path.join(ASSETS, 'models', 'item', 'lumenfackel.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': tex('lumenfackel')}})
    block_model('leuchtteppich', 'minecraft:block/carpet', {'wool': tex('leuchtteppich')})
    blockstate('leuchtteppich', {'': variant('leuchtteppich')})
    item_from_block('leuchtteppich')


def lumenharz_rezepte():
    shapeless_vanilla('lumora/lumenlinse', ['lumenharz', 'lumenharz', 'minecraft:glass'], 'lumenlinse')
    for f, farbe in (('tuerkis', 'cyan'), ('violett', 'purple'), ('magenta', 'magenta')):
        shaped_vanilla('lumora/lumenlampe_' + f, [' G ', 'GHG', ' F '], {'G': 'minecraft:glass', 'H': 'lumenharz', 'F': f'minecraft:{farbe}_dye'}, 'lumenlampe_' + f, 2)
    shaped_vanilla('lumora/lumenfackel', ['H', 'S'], {'H': 'lumenharz', 'S': 'minecraft:stick'}, 'lumenfackel', 4)
    shapeless_vanilla('lumora/leder_aus_lumbok_haut', ['lumbok_haut'], 'minecraft:leather')
    shapeless_vanilla('lumora/leuchtteppich', ['lumbok_haut', 'lumbok_haut', 'lumenharz'], 'leuchtteppich', 3)
    shaped_vanilla('lumora/klauendolch', ['K ', 'KH', 'S '], {'K': 'leuchtklaue', 'H': 'lumenharz', 'S': 'minecraft:stick'}, 'klauendolch')
    shaped_vanilla('lumora/spektralpfeil_aus_leuchtstachel', ['L', 'S', 'F'], {'L': 'leuchtstachel', 'S': 'minecraft:stick', 'F': 'minecraft:feather'},
                   'minecraft:spectral_arrow', 4)
    shapeless_vanilla('lumora/herbarium', ['minecraft:book', 'lumenharz'], 'herbarium')
    # zweites Rezept für die Nachtsicht-Linse: Lumenlinse statt stabilisierter Linse
    write(os.path.join(DATA, NS, 'recipe', 'praezisions_montierer', 'modul_nachtsicht_linse_lumen.json'), {
        'type': rl('praezisions_montierer'), 'ingredients': [
            {'ingredient': {'item': rl('lumenlinse')}}, {'ingredient': {'item': rl('fluxstaub')}, 'count': 2},
            {'ingredient': {'item': 'minecraft:glowstone_dust'}, 'count': 4}, {'ingredient': {'item': rl('graphitplatte')}}],
        'result': {'id': rl('modul_nachtsicht_linse')}, 'time': 300})


# Herbarium: Name (nur wo es keinen Blocknamen gibt) und Fundort
FUNDORT = {
    'lumenbaum': ('Lumenbaum', 'Lumen Tree', 'Kronenwald, Farnschluchten', 'Crown Forest, Fern Gorges'),
    'schirmriese': ('Schirmriese', 'Umbrella Giant', 'Kronenwald, Blütenlichtungen', 'Crown Forest, Blossom Clearings'),
    'wurzelturm': ('Wurzelturm', 'Root Tower', 'Wurzelkathedrale', 'Root Cathedral'),
    'traenenweide': ('Tränenweide', 'Teardrop Willow', 'Leuchtsumpf', 'Glow Marsh'),
    'spiralpalme': ('Spiralpalme', 'Spiral Palm', 'Gischtgärten, Blütenlichtungen', 'Spray Gardens, Blossom Clearings'),
    'hoehenbirke': ('Höhenbirke', 'Summit Birch', 'oben auf den schwebenden Bergen', 'on top of the floating mountains'),
    'riesenfarn': ('Riesenfarn', 'Tree Fern', 'Farnschluchten', 'Fern Gorges'),
    'riesenschirmling': ('Riesenschirmling', 'Giant Parasol', 'Sporental', 'Spore Valley'),
    'sporenturm': ('Sporenturm', 'Spore Tower', 'Sporental', 'Spore Valley'),
    'glockenbusch': (None, None, 'überall', 'everywhere'), 'dornenlicht': (None, None, 'Wurzelkathedrale', 'Root Cathedral'),
    'federbusch': (None, None, 'Sporental', 'Spore Valley'), 'sternenklee': (None, None, 'überall', 'everywhere'),
    'kugelpilz': (None, None, 'überall, viele im Sporental', 'everywhere, many in the Spore Valley'),
    'wirbelbluete': (None, None, 'Blütenlichtungen', 'Blossom Clearings'), 'kristallrose': (None, None, 'oben auf den schwebenden Bergen', 'on top of the floating mountains'),
    'tauglocke': (None, None, 'Farnschluchten, Gischtgärten', 'Fern Gorges, Spray Gardens'), 'schwebsamen': (None, None, 'Blütenlichtungen', 'Blossom Clearings'),
    'fangkelch': (None, None, 'Leuchtsumpf', 'Glow Marsh'), 'faecherfarn': (None, None, 'Farnschluchten, Kronenwald', 'Fern Gorges, Crown Forest'),
    'laternengras': (None, None, 'überall', 'everywhere'), 'leuchtschilf': (None, None, 'an Ufern', 'on shores'),
    'atemblatt': (None, None, 'Wurzelkathedrale, Kronenwald', 'Root Cathedral, Crown Forest'), 'sonnenkelch': (None, None, 'Blütenlichtungen', 'Blossom Clearings'),
    'mondlilie': (None, None, 'Blütenlichtungen', 'Blossom Clearings'), 'seufzerbluete': (None, None, 'unter Überhängen und Farnwedeln der Farnschluchten', 'under overhangs and fronds in the Fern Gorges'),
    'luftknolle': (None, None, 'unter den schwebenden Bergen', 'beneath the floating mountains'), 'perlenranke': (None, None, 'an Lumenbäumen', 'on lumen trees'),
    'traenenranke': (None, None, 'an Tränenweiden im Leuchtsumpf', 'on teardrop willows in the Glow Marsh'), 'lichtliane': (None, None, 'an Lumenbäumen und unter den Bergen', 'on lumen trees and beneath the mountains'),
    'pulsmoos': (None, None, 'überall', 'everywhere'), 'teppichflechte': (None, None, 'auf Steinen', 'on stones'),
    'funkenorchidee': (None, None, 'an Baumstämmen', 'on tree trunks'), 'wuergranke': (None, None, 'an Wurzeltürmen', 'on root towers'),
    'spiegelseerose': (None, None, 'auf stillem Wasser im Leuchtsumpf', 'on still water in the Glow Marsh'), 'schleiertang': (None, None, 'unter Wasser im Leuchtsumpf', 'under water in the Glow Marsh'),
}
DING_TEXTE = {
    'tooltip.riftverse.wip': ('Work in Progress: Werte und Aussehen können sich noch ändern', 'Work in progress: stats and looks may still change'),
    'item.riftverse.lumenharz.info': ('Mit der Axt aus Harzadern gezapft', 'Tapped from resin veins with an axe'),
    'item.riftverse.lumenlinse.info': ('Bündelt Licht. Ersetzt die stabilisierte Linse in der Nachtsicht-Linse', 'Focuses light. Replaces the stabilized lens in the night vision lens'),
    'block.riftverse.lumenlampe_tuerkis.info': ('Leuchtet ohne Strom', 'Glows without power'),
    'block.riftverse.lumenlampe_violett.info': ('Leuchtet ohne Strom', 'Glows without power'),
    'block.riftverse.lumenlampe_magenta.info': ('Leuchtet ohne Strom', 'Glows without power'),
    'block.riftverse.lumenlampe_gold.info': ('Belohnung für ein volles Herbarium', 'Reward for a complete herbarium'),
    'block.riftverse.lumenfackel.info': ('Hält Nachtpirscher 12 Blöcke weit fern', 'Keeps night stalkers 12 blocks away'),
    'item.riftverse.klauendolch.info': ('Nachts %s Schaden mehr', '%s more damage at night'),
    'item.riftverse.herbarium.info': ('Klicke Lumora-Pflanzen damit an. In die Luft geklickt, öffnet es sich', 'Click Lumora plants with it. Click the air to open it'),
    'herbarium.riftverse.stand': ('%s von %s', '%s of %s'), 'herbarium.riftverse.neu': ('Neu im Herbarium: %s (%s von %s)', 'New in the herbarium: %s (%s of %s)'),
    'herbarium.riftverse.schon': ('%s hast du schon', 'You already have %s'), 'herbarium.riftverse.unbekannt': ('Noch nicht gefunden', 'Not found yet'),
    'herbarium.riftverse.fertig': ('Dein Herbarium ist voll! Eine goldene Lumenlampe liegt in deinem Inventar.', 'Your herbarium is complete! A golden lumen lamp is in your inventory.'),
    'meldung.riftverse.sporennacht': ('Die Sporen steigen auf. Heute Nacht leuchtet der ganze Wald, und mehr Augen als sonst.', 'The spores are rising. Tonight the whole forest glows, and more eyes than usual.'),
}


def tier_modelle():
    for n in TIER_ITEMS:
        write(os.path.join(ASSETS, 'models', 'item', n + '.json'), {
            'parent': 'minecraft:item/generated', 'textures': {'layer0': f'{NS}:item/{n}'}})
    for n in TIER_NAMEN:
        write(os.path.join(ASSETS, 'models', 'item', n + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})


def tags():
    tag('entity_type', 'minecraft:can_breathe_under_water', ['sumpflauerer'])
    tag('item', 'riftverse:vertreibt_nachtpirscher', LICHT + ['lumenfackel'] + ['lumenlampe_' + f for f in LAMPEN])
    tag('item', 'minecraft:swords', ['klauendolch'])
    tag('block', 'minecraft:wool_carpets', ['leuchtteppich'])
    tag('item', 'minecraft:wool_carpets', ['leuchtteppich'])
    tag('block', 'riftverse:vertreibt_nachtpirscher', LICHT + ['lumenlampe_' + f for f in LAMPEN] + ['minecraft:wall_torch', 'minecraft:soul_wall_torch', 'minecraft:fire', 'minecraft:lava'])
    tag('item', 'minecraft:meat', ['lumbok_fleisch', 'lumbok_braten'])
    tag('block', 'minecraft:climbable', ['lichtliane', 'lichtliane_spitze', 'fallwasser', 'riesenfarn_stamm'])
    tag('block', 'minecraft:leaves', LAUB)
    tag('item', 'minecraft:leaves', LAUB)
    holz = [n for n in HOLZ if not n.startswith(('schirmling', 'sporenturm'))]
    tag('block', 'minecraft:logs_that_burn', holz)
    tag('item', 'minecraft:logs_that_burn', holz)
    tag('block', 'minecraft:mineable/axe', HOLZ + WUERFEL)
    tag('block', 'minecraft:mineable/hoe', LAUB + ['pulsmoos'])
    tag('block', 'minecraft:small_flowers', ['wirbelbluete', 'kristallrose', 'tauglocke'])
    tag('item', 'minecraft:small_flowers', ['wirbelbluete', 'kristallrose', 'tauglocke'])
    tag('block', 'minecraft:tall_flowers', ['sonnenkelch', 'mondlilie'])
    tag('item', 'minecraft:tall_flowers', ['sonnenkelch', 'mondlilie'])


NAMEN = {
    'glockenbusch': ('Glockenbusch', 'Bellbush'), 'dornenlicht': ('Dornenlicht', 'Thornlight'),
    'federbusch': ('Federbusch', 'Featherbush'), 'sternenklee': ('Sternenklee', 'Starclover'),
    'kugelpilz': ('Kugelpilz', 'Orb Shroom'), 'wirbelbluete': ('Wirbelblüte', 'Swirlbloom'),
    'kristallrose': ('Kristallrose', 'Crystal Rose'), 'tauglocke': ('Tauglocke', 'Dewbell'),
    'schwebsamen': ('Schwebsamen', 'Driftseed'), 'fangkelch': ('Fangkelch', 'Snarecup'),
    'faecherfarn': ('Fächerfarn', 'Fan Fern'), 'laternengras': ('Laternengras', 'Lantern Grass'),
    'leuchtschilf': ('Leuchtschilf', 'Glow Reed'), 'atemblatt': ('Atemblatt', 'Breathleaf'),
    'sonnenkelch': ('Sonnenkelch', 'Suncup'), 'mondlilie': ('Mondlilie', 'Moon Lily'),
    'seufzerbluete': ('Seufzerblüte', 'Sighbloom'), 'luftknolle': ('Luftknolle', 'Air Bulb'),
    'perlenranke': ('Perlenranke', 'Pearlvine'), 'perlenranke_spitze': ('Perlenranke', 'Pearlvine'),
    'traenenranke': ('Tränenranke', 'Teardrop Vine'), 'traenenranke_spitze': ('Tränenranke', 'Teardrop Vine'),
    'lichtliane': ('Lichtliane', 'Light Liana'), 'lichtliane_spitze': ('Lichtliane', 'Light Liana'),
    'pulsmoos': ('Pulsmoos', 'Pulse Moss'), 'teppichflechte': ('Teppichflechte', 'Carpet Lichen'),
    'funkenorchidee': ('Funkenorchidee', 'Spark Orchid'), 'wuergranke': ('Würgranke', 'Strangler Vine'),
    'spiegelseerose': ('Spiegelseerose', 'Mirror Lily Pad'), 'schleiertang': ('Schleiertang', 'Veil Kelp'),
    'lumenholz': ('Lumenholz', 'Lumen Log'), 'lumenholz_ader': ('Lumenholz mit Harzader', 'Lumen Log with Resin Vein'),
    'lumenlaub': ('Lumenlaub', 'Lumen Leaves'), 'schirmholz': ('Schirmholz', 'Umbrella Log'),
    'schirmlaub': ('Schirmlaub', 'Umbrella Leaves'), 'schirmlaub_unterseite': ('Violettes Schirmlaub', 'Violet Umbrella Leaves'),
    'wurzelholz': ('Wurzelholz', 'Root Log'), 'wurzelholz_ader': ('Wurzelholz mit Bernsteinader', 'Root Log with Amber Vein'),
    'weidenholz': ('Weidenholz', 'Willow Log'), 'traenenlaub': ('Tränenlaub', 'Teardrop Leaves'),
    'palmholz': ('Spiralpalmenholz', 'Spiral Palm Log'), 'palmwedel': ('Palmwedel', 'Palm Fronds'),
    'hoehenbirke_holz': ('Höhenbirkenholz', 'Summit Birch Log'), 'hoehenbirke_laub': ('Höhenbirkenlaub', 'Summit Birch Leaves'),
    'riesenfarn_stamm': ('Riesenfarnstamm', 'Tree Fern Trunk'), 'farnwedel': ('Farnwedel', 'Fern Fronds'),
    'schirmling_hut': ('Riesenschirmling-Hut', 'Giant Parasol Cap'), 'schirmling_lamellen': ('Leuchtlamellen', 'Glowing Gills'),
    'schirmling_stiel': ('Riesenschirmling-Stiel', 'Giant Parasol Stem'), 'sporenturm_stiel': ('Sporenturm-Stiel', 'Spore Tower Stem'),
    'sporenturm_kappe': ('Sporenturm-Kappe', 'Spore Tower Cap'), 'fallwasser': ('Fallwasser', 'Falling Water'),
    'gischt': ('Gischt', 'Spray'), 'gluehwuermchen': ('Glühwürmchenschwarm', 'Firefly Swarm'),
}


def bloecke():
    modelle()
    tier_modelle()
    loot()
    rezepte()
    tags()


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
        for name, (de, en) in NAMEN.items():
            data[f'block.{NS}.{name}'] = de if code == 'de_de' else en
        i2 = 0 if code == 'de_de' else 1
        for name, v in TIER_ITEMS.items():
            data[f'item.{NS}.{name}'] = v[i2]
        for name, v in DINGE.items():
            data[f'item.{NS}.{name}'] = v[i2]
        for name, v in DING_BLOECKE.items():
            data[f'block.{NS}.{name}'] = v[i2]
        for key, v in DING_TEXTE.items():
            data[key] = v[i2]
        for name, v in FUNDORT.items():
            data[f'herbarium.{NS}.{name}'] = v[i2] or NAMEN[name][i2]
            data[f'herbarium.{NS}.{name}.ort'] = v[2 + i2]
        for name, v in TIER_NAMEN.items():
            data[f'entity.{NS}.{name}'] = v[i2]
            data[f'item.{NS}.{name}_spawn_egg'] = v[i2] + ('-Spawn-Ei' if i2 == 0 else ' Spawn Egg')
        data[f'item.{NS}.perlenbeere'] = 'Perlenbeere' if code == 'de_de' else 'Pearlberry'

        write(p, data)


def alles():
    welt()
    bloecke()
    texte()


if __name__ == '__main__':
    alles()
    print('Lumora: fertig')
