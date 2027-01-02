"""Daten für Meilenstein 14b: Steppe und Doppelsonnen-Wüste (Dimensionen, Biome, Blöcke, Beute, Rezepte, Texte).

    python3 tools/daten/weite.py     (läuft auch am Ende von generate.py mit)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import (ASSETS, DATA, NS, write, rl, tex, block_model, blockstate, variant, loot_self, tag, item_from_block,  # noqa: E402
                      item_generated, werkbank_shaped, shaped_vanilla, shapeless_vanilla, cube_all, mood, machine)


def json_lesen(*pfad):
    with open(os.path.join(*pfad), encoding='utf-8') as fh:
        return json.load(fh)


# ------------------------------------------------------------------ Welten
LEER = {k: [] for k in ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature', 'water_creature', 'water_ambient', 'misc')}


def biom(name, farben, regen, warm, wasser=(), klang=None):
    spawner = {k: list(v) for k, v in LEER.items()}
    spawner['water_ambient'] = list(wasser)
    effekte = {**farben, 'mood_sound': mood()}
    write(os.path.join(DATA, NS, 'worldgen', 'biome', name + '.json'), {
        'has_precipitation': regen, 'temperature': warm, 'downfall': 0.3 if regen else 0.0, 'effects': effekte,
        'spawners': spawner, 'spawn_costs': {}, 'carvers': {'air': [], 'liquid': []}, 'features': []})


def welt(name, biome, licht=0.0, effekte='himmel', hoehe=384):
    write(os.path.join(DATA, NS, 'dimension_type', name + '.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': licht,
        'logical_height': hoehe, 'effects': rl(effekte), 'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': -64, 'height': hoehe, 'monster_spawn_light_level': 7, 'monster_spawn_block_light_limit': 0})
    write(os.path.join(DATA, NS, 'dimension', name + '.json'), {
        'type': rl(name), 'generator': {'type': rl('multiverse'), 'universe': name,
                                        'biome_source': {'type': rl('universe'), 'universe': name, 'biomes': [rl(b) for b in biome]}}})


def welten():
    fische = [{'type': 'minecraft:salmon', 'weight': 6, 'minCount': 1, 'maxCount': 3}, {'type': 'minecraft:cod', 'weight': 3, 'minCount': 1, 'maxCount': 3}]
    himmel = {'water_color': 0x4FA6D8, 'water_fog_color': 0x15445E}
    biom('steppe_gold', {'sky_color': 0x5FA8F2, 'fog_color': 0xD6E6F2, **himmel, 'grass_color': 0xD2C04A, 'foliage_color': 0xB0B84C}, True, 0.7, fische)
    biom('steppe_gruen', {'sky_color': 0x66ACF0, 'fog_color': 0xDCEBF2, **himmel, 'grass_color': 0xB2C24A, 'foliage_color': 0x98B44A}, True, 0.7, fische)
    biom('steppe_silber', {'sky_color': 0x74B2EA, 'fog_color': 0xE4ECEF, **himmel, 'grass_color': 0xC8CA84, 'foliage_color': 0xAEBA70}, True, 0.5, fische)
    wueste = {'water_color': 0x3FB0C0, 'water_fog_color': 0x12505A, 'grass_color': 0xB8A050, 'foliage_color': 0xA89848}
    biom('wueste_gold', {'sky_color': 0x6FB4E8, 'fog_color': 0xF2DDB4, **wueste}, False, 2.0)
    biom('wueste_kupfer', {'sky_color': 0x86B4DC, 'fog_color': 0xF0CDA0, **wueste}, False, 2.0)
    # Unterbiome: Steppe mit Tiefland und Hochland, Wüste mit fünf Landschaften. In der Wüste färbt die Grasfarbe den Sand.
    def steppe(name, gras, laub, himmel_=0x66ACF0, dunst=0xD8E6F0, warm=0.7):
        biom('steppe_' + name, {'sky_color': himmel_, 'fog_color': dunst, **himmel, 'grass_color': gras, 'foliage_color': laub}, True, warm, fische)
    steppe('jurtenebene', 0xB9BC5E, 0x9CA850, 0x6AA6F4, 0xDCE8F4)
    steppe('goldsteppe', 0xF0BC50, 0xC4A84A, 0x5C9CE0, 0xE6E2D6)
    steppe('grasmeer', 0xB4BE5A, 0x98AC4C, 0x6CA8EE, 0xE2E2E0)
    steppe('goldhuegel', 0xF2BE5E, 0xA8A85A, 0x5E9CDC, 0xDCE4EC)
    steppe('kiestal', 0xC2793A, 0x9A7A3E, 0x93AEC8, 0xCFD6DC, 0.3)
    steppe('felsgras', 0xDDB05E, 0xA89A58, 0x86AACC, 0xD6DCE0, 0.45)
    steppe('bergwiese', 0x8DAE4C, 0x7EA844, 0x72ACE8, 0xCFE0E8, 0.55)
    steppe('gebirge', 0x93A85C, 0x7E9650, 0x7CB0E8, 0xD2DEE8, 0.25)

    def duene(name, sand, laub, himmel_, dunst):
        biom('wueste_' + name, {'sky_color': himmel_, 'fog_color': dunst, 'water_color': 0x3FA8A8, 'water_fog_color': 0x12505A, 'grass_color': sand, 'foliage_color': laub}, False, 2.0)
    duene('duenenmeer', 0xF0A45C, 0xA89848, 0x8FB2D2, 0xEBC7A0)
    duene('rippelsand', 0xE39A4E, 0xA89848, 0x8AB0D4, 0xEEC898)
    duene('schlucht', 0xD08A52, 0x98904A, 0x94B0C8, 0xE2B07A)
    duene('rote_ebene', 0xE29474, 0xA08C50, 0xA4C2D6, 0xE8C6BC)
    duene('wadi', 0xEFCDA2, 0x98A656, 0x86BCDC, 0xEFE0C8)
    duene('oase', 0xB4C25C, 0x86A848, 0x86BCDC, 0xEFE0C8)
    welt('steppe', ['steppe_' + n for n in ('goldsteppe', 'jurtenebene', 'grasmeer', 'goldhuegel', 'kiestal', 'felsgras', 'bergwiese', 'gebirge', 'gold', 'gruen', 'silber')], effekte='weite', hoehe=528)
    welt('doppelsonnen_wueste', ['wueste_' + n for n in ('duenenmeer', 'rippelsand', 'schlucht', 'rote_ebene', 'wadi', 'oase', 'gold', 'kupfer')], effekte='doppelsonne')


# ------------------------------------------------------------------ Blöcke
def bloecke():
    item_generated('windgras')
    # Mit der Schere bekommt man immer den Halm, mit der Hand jeden vierten
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'windgras.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': rl('windgras'), 'conditions': [{'condition': 'minecraft:any_of', 'terms': [
                {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}},
                {'condition': 'minecraft:match_tool', 'predicate': {'items': '#minecraft:hoes'}}]}]},
            {'type': 'minecraft:item', 'name': rl('windgras'), 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.25}]}]}]}],
        'random_sequence': f'{NS}:blocks/windgras'})
    block_model('windgrasballen', 'minecraft:block/cube_column', {'end': tex('windgrasballen_top'), 'side': tex('windgrasballen_side')})
    block_model('windgrasballen_liegend', 'minecraft:block/cube_column_horizontal', {'end': tex('windgrasballen_top'), 'side': tex('windgrasballen_side')})
    blockstate('windgrasballen', {'axis=y': variant('windgrasballen'), 'axis=z': variant('windgrasballen_liegend', x=90),
                                  'axis=x': variant('windgrasballen_liegend', x=90, y=90)})
    item_from_block('windgrasballen')
    for n in ('jurtenfilz', 'jurtenborte', 'wurmstein'):
        cube_all(n)
    f = tex('jurtenfilz')
    block_model('jurtenfilz_stufe', 'minecraft:block/slab', {'bottom': f, 'top': f, 'side': f})
    block_model('jurtenfilz_stufe_oben', 'minecraft:block/slab_top', {'bottom': f, 'top': f, 'side': f})
    blockstate('jurtenfilz_stufe', {'type=bottom': variant('jurtenfilz_stufe'), 'type=top': variant('jurtenfilz_stufe_oben'), 'type=double': variant('jurtenfilz')})
    item_from_block('jurtenfilz_stufe')
    block_model('sonnenglas', 'minecraft:block/cube_all', {'all': tex('sonnenglas')}, render_type='minecraft:translucent')
    blockstate('sonnenglas', {'': variant('sonnenglas')})
    item_from_block('sonnenglas')
    for n in ('windgrasballen', 'jurtenfilz', 'jurtenborte', 'wurmstein', 'sonnenglas'):
        loot_self(n)
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'jurtenfilz_stufe.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': rl('jurtenfilz_stufe'), 'functions': [
            {'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [
                {'condition': 'minecraft:block_state_property', 'block': rl('jurtenfilz_stufe'), 'properties': {'type': 'double'}}]},
            {'function': 'minecraft:explosion_decay'}]}]}], 'random_sequence': f'{NS}:blocks/jurtenfilz_stufe'})
    tag('block', 'minecraft:mineable/hoe', ['windgrasballen'])
    tag('block', 'minecraft:mineable/pickaxe', ['wurmstein'])
    tag('block', 'minecraft:slabs', ['jurtenfilz_stufe'])
    tag('block', 'minecraft:sword_efficient', ['windgras'])
    tag('block', 'minecraft:replaceable_by_trees', ['windgras'])
    tag('item', 'minecraft:slabs', ['jurtenfilz_stufe'])
    tag('item', f'{NS}:biomasse', ['windgras', 'windgrasballen'])


PFLANZEN = ('agave', 'silberstrauch', 'salbei', 'horstgras', 'kurzgras')
FELSEN = ('canyonfels', 'canyonfels_hell', 'canyonfels_dunkel', 'rotfels', 'flechtenfels')


def kreuz(name, textur, getoent):
    """Gekreuzte Pflanze in acht Höhen: Auf dünnen Schichten steht sie bis zu sieben Achtel tiefer."""
    for t in range(8):
        y = -2 * t
        fl = {'texture': '#cross', 'uv': [0, 0, 16, 16], **({'tintindex': 0} if getoent else {})}
        dreh = {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45, 'rescale': True}
        block_model(f'{name}_tief_{t}', 'minecraft:block/block', {'particle': textur, 'cross': textur}, render_type='minecraft:cutout', ambientocclusion=False, elements=[
            {'from': [0.8, y, 8], 'to': [15.2, 16 + y, 8], 'rotation': dreh, 'shade': False, 'faces': {'north': fl, 'south': fl}},
            {'from': [8, y, 0.8], 'to': [8, 16 + y, 15.2], 'rotation': dreh, 'shade': False, 'faces': {'west': fl, 'east': fl}}])


def land():
    """Blöcke der großen Landschaften (tools/texturen/land.py)."""
    # Windgras und Landpflanzen in acht Höhen
    for p in range(8):
        kreuz(f'windgras_{p}', tex(f'windgras_{p}'), True)
    blockstate('windgras', {f'phase={p},tief={t}': variant(f'windgras_{p}_tief_{t}') for p in range(8) for t in range(8)})
    for n in PFLANZEN:
        kreuz(n, 'minecraft:block/short_grass' if n == 'kurzgras' else tex(n), n in ('horstgras', 'kurzgras'))
        blockstate(n, {f'tief={t}': variant(f'{n}_tief_{t}') for t in range(8)})
        write(os.path.join(ASSETS, 'models', 'item', n + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'minecraft:block/short_grass' if n == 'kurzgras' else tex(n)}})
        write(os.path.join(DATA, NS, 'loot_table', 'blocks', n + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
            {'type': 'minecraft:item', 'name': rl(n), 'conditions': [{'condition': 'minecraft:any_of', 'terms': [
                {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}, {'condition': 'minecraft:random_chance', 'chance': 0.25}]}]}]}],
            'random_sequence': f'{NS}:blocks/{n}'})

    def quader(name, hoch, oben, seite, unten, partikel):
        # Dünne Schichten ohne Kantenschatten: Die Stufen sollen verschwinden, die Form zeigt das Licht in der Farbe (Landschaft.relief)
        t = {'tintindex': 0}
        glatt = {'shade': False}
        seiten = {f: {'texture': '#seite', 'uv': [0, 16 - hoch, 16, 16], **t, **({'cullface': f} if True else {})} for f in ('north', 'south', 'east', 'west')}
        block_model(name, 'minecraft:block/block', {'oben': oben, 'seite': seite, 'unten': unten, 'particle': partikel}, ambientocclusion=False, elements=[
            {**glatt, 'from': [0, 0, 0], 'to': [16, hoch, 16], 'faces': {'up': {'texture': '#oben', **t, **({'cullface': 'up'} if hoch == 16 else {})},
                                                                'down': {'texture': '#unten', 'cullface': 'down', **t}, **seiten}}])
    s = tex('duenensand_seite')
    for i in range(16):
        quader(f'duenensand_{i}', 16, tex(f'duenensand_{i}'), s, s, s)
        for h in range(1, 8):
            quader(f'sandwehe_{h}_{i}', h * 2, tex(f'duenensand_{i}'), s, s, s)
    blockstate('duenensand', {f'teil={i}': variant(f'duenensand_{i}') for i in range(16)})
    blockstate('sandwehe', {f'schicht={h},teil={i}': variant(f'sandwehe_{h}_{i}') for h in range(1, 8) for i in range(16)})
    g = 'minecraft:block/grass_block_top'
    for h in range(1, 8):
        # Auch die Seiten sind Gras: Aus der Nähe sieht man eine dicke Narbe, aus der Ferne einen glatten Hang
        quader(f'grasnarbe_{h}', h * 2, g, g, 'minecraft:block/dirt', 'minecraft:block/dirt')
    for h in range(1, 8):
        quader(f'erdschicht_{h}', h * 2, *['minecraft:block/coarse_dirt'] * 4)
    blockstate('erdschicht', {f'schicht={h}': [variant(f'erdschicht_{h}', y=d) for d in (0, 90, 180, 270)] for h in range(1, 8)})
    item_from_block('erdschicht', 'erdschicht_2')
    blockstate('grasnarbe', {f'schicht={h}': [variant(f'grasnarbe_{h}', y=d) for d in (0, 90, 180, 270)] for h in range(1, 8)})
    item_from_block('duenensand', 'duenensand_0')
    item_from_block('sandwehe', 'sandwehe_2_0')
    item_from_block('grasnarbe', 'grasnarbe_2')
    loot_self('duenensand')
    for n, voll in (('sandwehe', 'duenensand'), ('grasnarbe', 'minecraft:dirt'), ('erdschicht', 'minecraft:coarse_dirt')):
        write(os.path.join(DATA, NS, 'loot_table', 'blocks', n + '.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
            {'type': 'minecraft:alternatives', 'children': [
                {'type': 'minecraft:item', 'name': rl(n), 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
                {'type': 'minecraft:item', 'name': rl(voll), 'conditions': [{'condition': 'minecraft:any_of', 'terms': [
                    {'condition': 'minecraft:block_state_property', 'block': rl(n), 'properties': {'schicht': {'min': '5', 'max': '7'}}}]}]}]}]}],
            'random_sequence': f'{NS}:blocks/{n}'})
    for n in FELSEN:
        cube_all(n)
        loot_self(n)
    for suffix, art in (('', 'cube_column'), ('_liegend', 'cube_column_horizontal')):
        block_model('dattelstamm' + suffix, 'minecraft:block/' + art, {'end': tex('dattelstamm_top'), 'side': tex('dattelstamm')})
    blockstate('dattelstamm', {'axis=y': variant('dattelstamm'), 'axis=z': variant('dattelstamm_liegend', x=90), 'axis=x': variant('dattelstamm_liegend', x=90, y=90)})
    item_from_block('dattelstamm')
    loot_self('dattelstamm')
    block_model('dattellaub', 'minecraft:block/cube_all', {'all': tex('dattellaub')}, render_type='minecraft:cutout_mipped')
    blockstate('dattellaub', {'': variant('dattellaub')})
    item_from_block('dattellaub')
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'dattellaub.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': rl('dattellaub'), 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}]}]},
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:stick', 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.05}]}]}],
        'random_sequence': f'{NS}:blocks/dattellaub'})
    tag('block', 'minecraft:sand', ['duenensand', 'sandwehe'])
    tag('item', 'minecraft:sand', ['duenensand'])
    tag('item', 'minecraft:smelts_to_glass', ['duenensand'])
    tag('item', 'c:sands', ['duenensand'])
    tag('block', 'minecraft:dirt', ['grasnarbe', 'erdschicht'])
    tag('block', 'minecraft:mineable/shovel', ['duenensand', 'sandwehe', 'grasnarbe', 'erdschicht'])
    tag('block', 'minecraft:mineable/pickaxe', list(FELSEN))
    tag('block', 'minecraft:mineable/axe', ['dattelstamm'])
    tag('block', 'minecraft:mineable/hoe', ['dattellaub'])
    tag('block', 'minecraft:logs_that_burn', ['dattelstamm'])
    tag('item', 'minecraft:logs_that_burn', ['dattelstamm'])
    tag('block', 'minecraft:leaves', ['dattellaub'])
    tag('block', 'minecraft:replaceable_by_trees', list(PFLANZEN))
    tag('block', 'minecraft:sword_efficient', list(PFLANZEN))
    tag('block', 'minecraft:animals_spawnable_on', ['grasnarbe', 'erdschicht'])


def mehr_bloecke():
    for n in SOLAR:
        block_model(n, 'minecraft:block/cube_bottom_top', {'top': tex(n + '_top'), 'bottom': tex('casing_t1_top'), 'side': tex(n + '_side')})
        blockstate(n, {f'active={a},facing={f}': variant(n) for f in ('north', 'east', 'south', 'west') for a in ('false', 'true')})
        item_from_block(n)
        loot_self(n)
    tag('block', 'minecraft:mineable/pickaxe', SOLAR)
    tag('block', 'minecraft:needs_stone_tool', SOLAR)
    # Erdhügel mit Loch: ein Kranz aus vier Wülsten um eine dunkle Öffnung
    t = {'texture': '#t'}
    alle = {f: t for f in ('north', 'south', 'east', 'west', 'up')}
    block_model('murmelbau', 'minecraft:block/block', {'t': tex('murmelbau'), 'particle': 'minecraft:block/dirt', 'd': 'minecraft:block/dirt'}, elements=[
        {'from': [1, 0, 1], 'to': [15, 1, 15], 'faces': {'up': {'texture': '#t', 'uv': [1, 1, 15, 15]}, **{f: {'texture': '#d'} for f in ('north', 'south', 'east', 'west')}}},
        {'from': [2, 1, 2], 'to': [14, 4, 5], 'faces': {f: {'texture': '#d'} for f in alle}},
        {'from': [2, 1, 11], 'to': [14, 3, 14], 'faces': {f: {'texture': '#d'} for f in alle}},
        {'from': [2, 1, 5], 'to': [5, 3, 11], 'faces': {f: {'texture': '#d'} for f in alle}},
        {'from': [11, 1, 5], 'to': [14, 3, 11], 'faces': {f: {'texture': '#d'} for f in alle}}])
    blockstate('murmelbau', {'': [variant('murmelbau'), variant('murmelbau', y=90), variant('murmelbau', y=180), variant('murmelbau', y=270)]})
    item_from_block('murmelbau')
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'murmelbau.json'), {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': 'minecraft:dirt'}]}], 'random_sequence': f'{NS}:blocks/murmelbau'})
    tag('block', 'minecraft:mineable/shovel', ['murmelbau'])
    for n in TIERE:
        write(os.path.join(ASSETS, 'models', 'item', n + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})


SOLAR = ['solarpanel', 'solarverbund_1', 'solarverbund_2', 'solarverbund_3', 'sonnenglas_panel']
TIERE = ['wildpferd', 'bison', 'steppenwolf', 'steppenadler', 'murmeltier', 'steppenbewohner']


def rezepte():
    # Wie in IndustrialCraft 2: Kohlestaub und Glas über einem Generator, dann immer acht zu einem
    werkbank_shaped('solarpanel', ['KGK', 'GKG', 'STS'], {'K': 'kohle_staub', 'G': 'minecraft:glass', 'S': 'basis_schaltkreis', 'T': 'tonnenreaktor'}, 'solarpanel', loetzinn=1)
    werkbank_shaped('solarverbund_1', ['PPP', 'PXP', 'PPP'], {'P': 'solarpanel', 'X': 'xenit_gehaeuse'}, 'solarverbund_1', loetzinn=1)
    werkbank_shaped('solarverbund_2', ['PPP', 'PXP', 'PPP'], {'P': 'solarverbund_1', 'X': 'umspanner'}, 'solarverbund_2', loetzinn=2)
    werkbank_shaped('solarverbund_3', ['PPP', 'PXP', 'PPP'], {'P': 'solarverbund_2', 'X': 'quanten_schaltkreis'}, 'solarverbund_3', loetzinn=3)
    werkbank_shaped('sonnenglas_panel', ['GGG', 'XPX', 'SBS'], {'G': 'sonnenglas', 'X': '#c:plates/xenit', 'P': 'solarpanel', 'S': 'xenit_spule', 'B': 'basis_schaltkreis'}, 'sonnenglas_panel', loetzinn=1)
    shapeless_vanilla('sand_aus_duenensand', ['duenensand'], 'minecraft:sand', 1)
    shapeless_vanilla('bretter_aus_dattelstamm', ['dattelstamm'], 'minecraft:jungle_planks', 4)
    shaped_vanilla('windgrasballen', ['WWW', 'WWW', 'WWW'], {'W': 'windgras'}, 'windgrasballen')
    shapeless_vanilla('windgras_aus_ballen', ['windgrasballen'], 'windgras', 9)
    shaped_vanilla('jurtenfilz', ['WGW', 'GWG', 'WGW'], {'W': '#minecraft:wool', 'G': 'windgras'}, 'jurtenfilz', 8)
    shaped_vanilla('jurtenfilz_stufe', ['FFF'], {'F': 'jurtenfilz'}, 'jurtenfilz_stufe', 6)
    shaped_vanilla('jurtenborte', ['FBF', 'FRF', 'FBF'], {'F': 'jurtenfilz', 'B': 'minecraft:blue_dye', 'R': 'minecraft:red_dye'}, 'jurtenborte', 6)


def stueck(name, lo, hi, gewicht=None, looting=False, bed=None):
    f = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    if looting:
        f.append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
    d = {'type': 'minecraft:item', 'name': rl(name), 'functions': f}
    if gewicht:
        d['weight'] = gewicht
    if bed:
        d['conditions'] = bed
    return d


def beute():
    def tier(name, *dinge):
        write(os.path.join(DATA, NS, 'loot_table', 'entities', name + '.json'), {
            'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [d]} for d in dinge], 'random_sequence': f'{NS}:entities/{name}'})
    tier('wildpferd', stueck('minecraft:leather', 0, 2, looting=True))
    tier('bison', stueck('minecraft:beef', 2, 5, looting=True), stueck('minecraft:leather', 1, 3, looting=True), stueck('minecraft:brown_wool', 0, 2))
    tier('steppenwolf', stueck('minecraft:bone', 0, 2, looting=True))
    tier('steppenadler', stueck('minecraft:feather', 1, 3, looting=True))
    tier('murmeltier', stueck('minecraft:rabbit_hide', 0, 1))
    tier('steppenbewohner')
    tier('sandwurm', stueck('minecraft:bone_block', 6, 12), stueck('sonnenglas', 8, 16), stueck('minecraft:diamond', 1, 3))

    def kiste(name, rollen, dinge):
        write(os.path.join(DATA, NS, 'loot_table', 'chests', name + '.json'), {
            'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': rollen[0], 'max': rollen[1]}, 'bonus_rolls': 0, 'entries': dinge}],
            'random_sequence': f'{NS}:chests/{name}'})
    kiste('jurte', (3, 6), [stueck('windgras', 4, 12, 10), stueck('minecraft:white_wool', 1, 4, 8), stueck('minecraft:leather', 1, 3, 7), stueck('minecraft:cooked_mutton', 1, 3, 7),
                            stueck('minecraft:arrow', 2, 8, 6), stueck('minecraft:string', 1, 4, 6), stueck('minecraft:milk_bucket', 1, 1, 3), stueck('minecraft:emerald', 1, 2, 3)])
    kiste('jurte_verlassen', (4, 8), [stueck('minecraft:bone', 1, 4, 9), stueck('minecraft:rotten_flesh', 1, 3, 7), stueck('minecraft:leather', 1, 4, 7), stueck('jurtenborte', 1, 4, 6),
                                      stueck('minecraft:iron_ingot', 1, 5, 6), stueck('minecraft:saddle', 1, 1, 4), stueck('minecraft:emerald', 1, 4, 4), stueck('minecraft:name_tag', 1, 1, 2),
                                      stueck('minecraft:iron_horse_armor', 1, 1, 2), stueck('minecraft:golden_horse_armor', 1, 1, 2), stueck('klopfstein', 1, 2, 3)])
    kiste('steinkreis', (4, 7), [stueck('minecraft:gold_ingot', 1, 5, 8), stueck('minecraft:emerald', 2, 5, 7), stueck('minecraft:amethyst_shard', 2, 6, 7), stueck('minecraft:bone', 2, 5, 7),
                                 stueck('minecraft:golden_carrot', 1, 4, 5), stueck('xenit_staub', 1, 4, 5), stueck('minecraft:golden_apple', 1, 1, 2), stueck('minecraft:diamond', 1, 2, 2),
                                 stueck('minecraft:experience_bottle', 2, 6, 5)])
    for n in ('hitze', 'verschluckt'):
        write(os.path.join(DATA, NS, 'damage_type', n + '.json'), {'exhaustion': 0.1, 'message_id': f'{NS}.{n}', 'scaling': 'never'})
    tag('damage_type', 'minecraft:bypasses_armor', ['hitze', 'verschluckt'])
    tag('damage_type', 'minecraft:no_knockback', ['hitze', 'verschluckt'])


def erfolge():
    for name, bild, art, krit, versteckt in (('herrin_der_herde', 'minecraft:saddle', 'goal', 'herde', False), ('wurmzeichen', 'minecraft:sand', 'task', 'gesehen', False),
                                             ('unverdaulich', 'sonnenglas', 'challenge', 'ausgespuckt', True)):
        write(os.path.join(DATA, NS, 'advancement', name + '.json'), {
            'parent': rl('etwas_zieht_dich') if name != 'unverdaulich' else rl('wurmzeichen'),
            'display': {'icon': {'id': rl(bild)}, 'title': {'translate': f'advancements.{NS}.{name}.title'}, 'description': {'translate': f'advancements.{NS}.{name}.description'},
                        'frame': art, 'show_toast': True, 'announce_to_chat': True, 'hidden': versteckt},
            'criteria': {krit: {'trigger': 'minecraft:impossible'}}})


TEXTE = {
    'universe.riftverse.steppe': ('Steppe', 'Steppe'), 'dimension.riftverse.steppe': ('Steppe', 'Steppe'),
    'universe.riftverse.doppelsonnen_wueste': ('Doppelsonnen-Wüste', 'Twin Sun Desert'), 'dimension.riftverse.doppelsonnen_wueste': ('Doppelsonnen-Wüste', 'Twin Sun Desert'),
    'biome.riftverse.steppe_gold': ('Goldene Steppe', 'Golden Steppe'), 'biome.riftverse.steppe_gruen': ('Grüne Steppe', 'Green Steppe'), 'biome.riftverse.steppe_silber': ('Silbergrassteppe', 'Silvergrass Steppe'),
    **{f'biome.riftverse.{k}': v for k, v in {
        'steppe_jurtenebene': ('Jurtenebene', 'Yurt Plains'), 'steppe_goldsteppe': ('Goldene Ebene', 'Golden Plains'), 'steppe_grasmeer': ('Grasmeer', 'Sea of Grass'), 'steppe_goldhuegel': ('Goldhügel', 'Golden Hills'),
        'steppe_kiestal': ('Kiestal', 'Gravel Valley'), 'steppe_felsgras': ('Felsgrasland', 'Rocky Tussock'), 'steppe_bergwiese': ('Bergwiesen', 'High Meadows'), 'steppe_gebirge': ('Steppengebirge', 'Steppe Mountains'),
        'wueste_duenenmeer': ('Dünenmeer', 'Dune Sea'), 'wueste_rippelsand': ('Rippelsand', 'Rippled Sands'), 'wueste_schlucht': ('Canyonland', 'Canyonlands'), 'wueste_rote_ebene': ('Rote Ebene', 'Red Plain'),
        'wueste_wadi': ('Trockental', 'Dry Valley'), 'wueste_oase': ('Oase', 'Oasis')}.items()},
    **{f'block.riftverse.{k}': v for k, v in {
        'duenensand': ('Dünensand', 'Dune Sand'), 'sandwehe': ('Sandwehe', 'Sand Drift'), 'grasnarbe': ('Grasnarbe', 'Turf'), 'erdschicht': ('Erdschicht', 'Dirt Layer'), 'canyonfels': ('Canyonfels', 'Canyon Rock'),
        'canyonfels_hell': ('Heller Canyonfels', 'Light Canyon Rock'), 'canyonfels_dunkel': ('Dunkler Canyonfels', 'Dark Canyon Rock'), 'rotfels': ('Rotfels', 'Red Rock'), 'flechtenfels': ('Flechtenfels', 'Lichen Rock'),
        'dattelstamm': ('Dattelpalmenstamm', 'Date Palm Log'), 'dattellaub': ('Dattelpalmenwedel', 'Date Palm Fronds'), 'agave': ('Agave', 'Agave'), 'silberstrauch': ('Silberstrauch', 'Silver Shrub'),
        'salbei': ('Salbeibusch', 'Sagebrush'), 'horstgras': ('Horstgras', 'Tussock Grass'), 'kurzgras': ('Kurzes Steppengras', 'Short Steppe Grass')}.items()},
    'biome.riftverse.wueste_gold': ('Goldenes Sandmeer', 'Golden Sand Sea'), 'biome.riftverse.wueste_kupfer': ('Kupfernes Sandmeer', 'Copper Sand Sea'),
    'halsband.riftverse.welt.steppe': ('So viel Platz. Renn. Worauf wartest du?', 'So much room. Run. What are you waiting for?'),
    'halsband.riftverse.welt.doppelsonnen_wueste': ('Geh leise. Nein, leiser. Noch leiser.', 'Walk softly. No, softer. Softer still.'),
    'block.riftverse.windgras': ('Windgras', 'Windgrass'), 'block.riftverse.windgrasballen': ('Windgrasballen', 'Windgrass Bale'),
    'block.riftverse.jurtenfilz': ('Jurtenfilz', 'Yurt Felt'), 'block.riftverse.jurtenfilz_stufe': ('Jurtenfilzstufe', 'Yurt Felt Slab'), 'block.riftverse.jurtenborte': ('Jurtenborte', 'Yurt Trim'),
    'block.riftverse.murmelbau': ('Murmeltierbau', 'Marmot Burrow'), 'block.riftverse.sonnenglas': ('Sonnenglas', 'Sunglass'), 'block.riftverse.wurmstein': ('Wurmstein', 'Wormstone'),
    'block.riftverse.solarpanel': ('Solarpanel', 'Solar Panel'), 'block.riftverse.solarverbund_1': ('Solarverbund I', 'Solar Array I'),
    'block.riftverse.solarverbund_2': ('Solarverbund II', 'Solar Array II'), 'block.riftverse.solarverbund_3': ('Solarverbund III', 'Solar Array III'),
    'block.riftverse.sonnenglas_panel': ('Sonnenglas-Solarpanel', 'Sunglass Solar Panel'),
    'gui.riftverse.sonnenlicht': ('Sonnenlicht', 'Sunlight'), 'tooltip.riftverse.solar_dunkel': ('Gerade kein Sonnenlicht', 'No sunlight right now'),
    'tooltip.riftverse.solar_wetter': ('Bei Regen ein Viertel, nachts und im Sandsturm nichts', 'A quarter in rain, nothing at night or in a sandstorm'),
    'entity.riftverse.wildpferd': ('Wildpferd', 'Wild Horse'), 'entity.riftverse.bison': ('Bison', 'Bison'), 'entity.riftverse.steppenwolf': ('Steppenwolf', 'Steppe Wolf'),
    'entity.riftverse.steppenadler': ('Steppenadler', 'Steppe Eagle'), 'entity.riftverse.murmeltier': ('Murmeltier', 'Marmot'), 'entity.riftverse.steppenbewohner': ('Steppenbewohner', 'Steppe Dweller'),
    'entity.riftverse.sandwurm': ('Sandwurm', 'Sandworm'),
    'item.riftverse.wildpferd_spawn_egg': ('Wildpferd-Spawn-Ei', 'Wild Horse Spawn Egg'), 'item.riftverse.bison_spawn_egg': ('Bison-Spawn-Ei', 'Bison Spawn Egg'),
    'item.riftverse.steppenwolf_spawn_egg': ('Steppenwolf-Spawn-Ei', 'Steppe Wolf Spawn Egg'), 'item.riftverse.steppenadler_spawn_egg': ('Steppenadler-Spawn-Ei', 'Steppe Eagle Spawn Egg'),
    'item.riftverse.murmeltier_spawn_egg': ('Murmeltier-Spawn-Ei', 'Marmot Spawn Egg'), 'item.riftverse.steppenbewohner_spawn_egg': ('Steppenbewohner-Spawn-Ei', 'Steppe Dweller Spawn Egg'),
    'beruf.riftverse.steppe.hirte': ('Hirte', 'Herder'), 'beruf.riftverse.steppe.reiter': ('Reiter', 'Rider'), 'beruf.riftverse.steppe.schmied': ('Schmied', 'Smith'), 'beruf.riftverse.steppe.schamanin': ('Schamanin', 'Shaman'),
    'steppe.riftverse.boese': ('%s will heute nichts mit dir zu tun haben', '%s wants nothing to do with you today'),
    'meldung.riftverse.steppe.herde': ('Das Leittier vertraut dir. %s Pferde folgen ihm', 'The lead horse trusts you. %s horses follow it'),
    'meldung.riftverse.wueste.sturm': ('Am Horizont steht eine Wand aus Sand', 'A wall of sand stands on the horizon'),
    'meldung.riftverse.wueste.hitze': ('Die Luft flimmert. Du brauchst Schatten', 'The air shimmers. You need shade'),
    'meldung.riftverse.wurm.verschluckt': ('Er hat dich verschluckt! Schlag um dich!', 'It swallowed you! Lash out!'),
    'meldung.riftverse.weite.fehler.wueste': ('Das geht nur in der Doppelsonnen-Wüste, auf Sand', 'This only works in the Twin Sun Desert, on sand'),
    'meldung.riftverse.weite.fehler.steppe': ('Das geht nur in der Steppe', 'This only works in the Steppe'),
    'death.attack.riftverse.hitze': ('%1$s ist unter zwei Sonnen verdurstet', '%1$s withered under two suns'), 'death.attack.riftverse.hitze.player': ('%1$s ist auf der Flucht vor %2$s in der Hitze umgekommen', '%1$s withered in the heat while escaping %2$s'),
    'death.attack.riftverse.verschluckt': ('%1$s wurde vom Sandwurm gefressen', '%1$s was eaten by the sandworm'), 'death.attack.riftverse.verschluckt.player': ('%1$s wurde vom Sandwurm gefressen', '%1$s was eaten by the sandworm'),
    'advancements.riftverse.herrin_der_herde.title': ('Der Herde voran', 'Lead the Herd'), 'advancements.riftverse.herrin_der_herde.description': ('Zähme das Leittier einer Wildpferdherde', 'Tame the lead horse of a wild herd'),
    'advancements.riftverse.wurmzeichen.title': ('Wurmzeichen', 'Wormsign'), 'advancements.riftverse.wurmzeichen.description': ('Etwas Großes kommt unter dem Sand auf dich zu', 'Something huge is coming for you beneath the sand'),
    'advancements.riftverse.unverdaulich.title': ('Unverdaulich', 'Indigestible'), 'advancements.riftverse.unverdaulich.description': ('Lass dich vom Sandwurm verschlucken und komm wieder heraus', 'Get swallowed by the sandworm and make it back out'),
    'info.riftverse.windgras': ('Wächst fast überall in der Steppe. Mit Schere oder Hacke gibt jeder Halm etwas, mit der Hand jeder vierte. Brennt im Biomasse-Kessel doppelt so lange wie andere Pflanzen, als Ballen neunmal so lang.',
        'Grows almost everywhere in the Steppe. Shears or a hoe always yield some, your hand one time in four. Burns twice as long as other plants in the biomass boiler, a bale nine times that.'),
    'info.riftverse.sonnenglas': ('Entsteht, wo in der Doppelsonnen-Wüste ein Blitz in den Sand schlägt, vor allem im Sandsturm. Alte Einschläge liegen überall im Sand.',
        'Forms where lightning strikes sand in the Twin Sun Desert, mostly during sandstorms. Old strikes lie scattered across the dunes.'),
    'info.riftverse.solarpanel': ('4 FE/t am Tag unter freiem Himmel, ohne Brennstoff. Regen lässt ein Viertel übrig, nachts kommt nichts. Acht Stück ergeben einen Solarverbund.',
        '4 FE/t by day under open sky, no fuel. A quarter remains in rain, nothing at night. Eight of them make a solar array.'),
    'info.riftverse.solarverbund_1': ('32 FE/t auf einem Block: so viel wie die acht Solarpanels darin.', '32 FE/t in one block: as much as the eight solar panels inside.'),
    'info.riftverse.solarverbund_2': ('256 FE/t auf einem Block: so viel wie acht Solarverbünde I. Achte auf die Spannungsstufe deiner Leitung.', '256 FE/t in one block: as much as eight Solar Arrays I. Mind the voltage tier of your cables.'),
    'info.riftverse.solarverbund_3': ('2.048 FE/t auf einem Block: so viel wie acht Solarverbünde II oder 512 einzelne Panels.', '2,048 FE/t in one block: as much as eight Solar Arrays II or 512 single panels.'),
    'info.riftverse.sonnenglas_panel': ('16 FE/t am Tag, in der Doppelsonnen-Wüste mit zwei Sonnen 32 FE/t. Im Sandsturm steht es still.', '16 FE/t by day, 32 FE/t under the two suns of the Twin Sun Desert. Stops during sandstorms.'),
}


def texte():
    for i, code in enumerate(('de_de', 'en_us')):
        p = os.path.join(ASSETS, 'lang', code + '.json')
        data = json_lesen(p)
        for k, v in TEXTE.items():
            data[k] = v[i]
        write(p, data)


def alles():
    welten()
    bloecke()
    land()
    mehr_bloecke()
    rezepte()
    beute()
    erfolge()
    texte()


if __name__ == '__main__':
    alles()
    print('Steppe und Wüste: fertig')
