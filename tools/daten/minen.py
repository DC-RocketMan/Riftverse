"""Daten für Meilenstein 13 (Verlassene Minen): Biome, Dimension, Blöcke, Beute, Rezepte und Texte.

    python3 tools/daten/minen.py     (läuft auch am Ende von generate.py mit)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import (ASSETS, DATA, NS, ALL_DIRS, HORIZONTAL, write, rl, mood, tex, block_model, blockstate, variant, loot_self, tag,  # noqa: E402
                      item_from_block, item_generated, shaped_vanilla, shapeless_vanilla, cube_all, machine_recipe2, loot_ore)
from bridges_inn import treppen, stufe
from lumora import kreuz  # noqa: E402

DIM = 'verlassene_minen'
# Name: (Himmel, Nebel, Wasser, Wassernebel, Partikel, Wahrscheinlichkeit, Dauerklang, Zusatzklang, deutsch, englisch)
# Von oben nach unten wird die Luft kälter und dunkler (M13-05)
WIND, TIEFE = 'minecraft:ambient.basalt_deltas', 'minecraft:ambient.soul_sand_valley'
BIOME = {
    'minen_grubenrand': (0xCFAE8C, 0xBE9068, 0x4A8A8A, 0x18383A, 'minecraft:white_ash', 0.0035, WIND, WIND, 'Grubenrand', 'Pit Edge'),
    'minen_halden': (0xCF9C6C, 0xB98050, 0x5A7A70, 0x1C302C, 'minecraft:white_ash', 0.0060, WIND, WIND, 'Abraumhalden', 'Spoil Heaps'),
    'minen_stumpfwald': (0xC9AC8A, 0xA98A68, 0x4A6A58, 0x182820, 'minecraft:ash', 0.0040, WIND, WIND, 'Stumpfwald', 'Stump Forest'),
    'minen_rostsee': (0xD89A68, 0xC07A48, 0x35E0C0, 0x0C5A50, 'minecraft:ash', 0.0025, WIND, WIND, 'Rostsee', 'Rust Lake'),
    'minen_siedlung': (0xCFAE8C, 0xB88C66, 0x4A8A8A, 0x18383A, 'minecraft:white_ash', 0.0025, WIND, WIND, 'Arbeitersiedlung', 'Workers\' Settlement'),
    'minen_terrassen': (0xC89A70, 0xA0714A, 0x3A7A80, 0x123034, 'minecraft:white_ash', 0.0050, WIND, WIND, 'Terrassen', 'Terraces'),
    'minen_sohle': (0x8A8A86, 0x4C5458, 0x1F6A78, 0x08262E, 'minecraft:ash', 0.0040, TIEFE, TIEFE, 'Sohle', 'Pit Floor'),
    'minen_schlund': (0x20303A, 0x0C161C, 0x143A44, 0x040E12, 'minecraft:warped_spore', 0.0030, TIEFE, TIEFE, 'Schlund', 'The Maw'),
}


def welt():
    for name, (himmel, nebel, wasser, wnebel, teil, wk, dauer, zusatz, _, _) in BIOME.items():
        write(os.path.join(DATA, NS, 'worldgen', 'biome', name + '.json'), {
            'has_precipitation': False, 'temperature': 1.1, 'downfall': 0.0,
            'effects': {'sky_color': himmel, 'fog_color': nebel, 'water_color': wasser, 'water_fog_color': wnebel,
                        'grass_color': 0x8A7A48, 'foliage_color': 0x7A6A40, 'mood_sound': mood(),
                        'ambient_sound': dauer + '.loop', 'additions_sound': {'sound': zusatz + '.additions', 'tick_chance': 0.0045},
                        'particle': {'options': {'type': teil}, 'probability': wk}},
            # Keine Minecraft-Monster (M13-07)
            'spawners': {k: [] for k in ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature', 'water_creature',
                                         'water_ambient', 'misc')},
            'spawn_costs': {}, 'carvers': {'air': [], 'liquid': []}, 'features': []})
    write(os.path.join(DATA, NS, 'dimension_type', DIM + '.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.04,
        'logical_height': 448, 'effects': rl(DIM), 'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': -192, 'height': 448, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0})
    write(os.path.join(DATA, NS, 'dimension', DIM + '.json'), {
        'type': rl(DIM), 'generator': {'type': rl('multiverse'), 'universe': DIM,
                                       'biome_source': {'type': rl('universe'), 'universe': DIM, 'biomes': [rl(n) for n in BIOME]}}})


# ------------------------------------------------------------------ Blöcke
LEUCHTEN = {'block_light': 15, 'sky_light': 15}
BLECHE = ['rostblech', 'maschinenblech', 'stahlblech']
WAND = {'kratzspuren': 'kratzspuren', 'stempeluhr': 'stempeluhr', 'dienstplan': 'aushang_0', 'zettel': 'aushang_1', 'warnplakat': 'aushang_2'}
# Modelle, die auf dem Boden stehen, für alle sechs Richtungen gedreht
AUFRECHT = {'up': (0, 0), 'down': (180, 0), 'north': (90, 0), 'east': (90, 90), 'south': (90, 180), 'west': (90, 270)}
BF = ('false', 'true')


def kasten(von, bis, textur, leuchtet=False, flaechen='north south east west up down'):
    return {'from': von, 'to': bis, **({'neoforge_data': LEUCHTEN, 'shade': False} if leuchtet else {}),
            'faces': {f: {'texture': textur} for f in flaechen.split()}}


def modelle():
    for n in BLECHE + ['warnstreifen', 'rostschotter', 'tiefenerz']:
        cube_all(n)
    for n in BLECHE:
        treppen(n + '_treppe', n)
        stufe(n + '_stufe', n, n)
    block_model('stahltraeger', 'minecraft:block/cube_column', {'end': tex('stahltraeger_top'), 'side': tex('stahltraeger')})
    block_model('stahltraeger_horizontal', 'minecraft:block/cube_column_horizontal', {'end': tex('stahltraeger_top'), 'side': tex('stahltraeger')})
    blockstate('stahltraeger', {'axis=y': variant('stahltraeger'), 'axis=z': variant('stahltraeger_horizontal', x=90),
                                'axis=x': variant('stahltraeger_horizontal', x=90, y=90)})
    item_from_block('stahltraeger')
    block_model('gitterrost', 'minecraft:block/block', {'t': tex('gitterrost'), 'r': tex('stahlblech'), 'particle': tex('stahlblech')},
                render_type='minecraft:cutout', elements=[
                    {'from': [0, 14, 0], 'to': [16, 16, 16], 'faces': {
                        'up': {'texture': '#t'}, 'down': {'texture': '#t'},
                        **{f: {'texture': '#r', 'uv': [0, 6, 16, 8], 'cullface': f} for f in ('north', 'south', 'east', 'west')}}}])
    blockstate('gitterrost', {'': variant('gitterrost')})
    item_from_block('gitterrost')
    # Gitter wie Eisengitter
    teile = ('post_ends', 'post', 'cap', 'cap_alt', 'side', 'side_alt')
    for t in teile:
        block_model('rostgitter_' + t, 'minecraft:block/iron_bars_' + t,
                    {'bars': tex('rostgitter'), 'edge': tex('rostgitter'), 'particle': tex('rostgitter')}, render_type='minecraft:cutout_mipped')
    aus = {'north': 'false', 'east': 'false', 'south': 'false', 'west': 'false'}
    write(os.path.join(ASSETS, 'blockstates', 'rostgitter.json'), {'multipart': [
        {'apply': variant('rostgitter_post_ends')}, {'when': aus, 'apply': variant('rostgitter_post')},
        {'when': {**aus, 'north': 'true'}, 'apply': variant('rostgitter_cap')}, {'when': {**aus, 'east': 'true'}, 'apply': variant('rostgitter_cap', y=90)},
        {'when': {**aus, 'south': 'true'}, 'apply': variant('rostgitter_cap_alt')}, {'when': {**aus, 'west': 'true'}, 'apply': variant('rostgitter_cap_alt', y=90)},
        {'when': {'north': 'true'}, 'apply': variant('rostgitter_side')}, {'when': {'east': 'true'}, 'apply': variant('rostgitter_side', y=90)},
        {'when': {'south': 'true'}, 'apply': variant('rostgitter_side_alt')}, {'when': {'west': 'true'}, 'apply': variant('rostgitter_side_alt', y=90)}]})
    block_item('rostgitter')
    # Lampe im Drahtkorb und Warnleuchte
    for n, breit, hoch in (('grubenlampe', 5, 9), ('warnleuchte', 4, 6)):
        for s in ('', '_an'):
            a, b = 8 - breit, 8 + breit
            block_model(n + s, 'minecraft:block/block', {'l': tex(n + s), 'm': tex('stahlblech'), 'particle': tex('stahlblech')}, render_type='minecraft:cutout',
                        elements=[kasten([a, 0, a], [b, 2, b], '#m'), kasten([a + 1, 2, a + 1], [b - 1, hoch, b - 1], '#l', bool(s))])
        blockstate(n, {f'an={an},facing={f}': variant(n + ('_an' if an == 'true' else ''), x=x, y=y) for an in BF for f, (x, y) in AUFRECHT.items()})
        item_from_block(n)
    for s in ('', '_an'):
        block_model('flutlicht' + s, 'minecraft:block/block', {'v': tex('flutlicht_front' + s), 's': tex('stahlblech'), 'particle': tex('stahlblech')}, elements=[
            {'from': [0, 0, 1], 'to': [16, 16, 13], 'faces': {f: {'texture': '#s'} for f in ('south', 'east', 'west', 'up', 'down')}},
            {'from': [0, 0, 1], 'to': [16, 16, 1], **({'neoforge_data': LEUCHTEN, 'shade': False} if s else {}), 'faces': {'north': {'texture': '#v'}}},
            {'from': [0, 14, 0], 'to': [16, 16, 1], 'faces': {f: {'texture': '#s'} for f in ('north', 'up', 'down', 'east', 'west')}}])
    blockstate('flutlicht', {f'an={an},facing={f}': variant('flutlicht' + ('_an' if an == 'true' else ''), x=x, y=y) for an in BF for f, (x, y) in ALL_DIRS.items()})
    item_from_block('flutlicht')
    for s in ('', '_an'):
        block_model('foerderband' + s, 'minecraft:block/cube', {'up': tex('foerderband_top' + s), 'down': tex('stahlblech'), 'particle': tex('foerderband_side'),
                                                               **{f: tex('foerderband_side') for f in ('north', 'south', 'east', 'west')}})
        block_model('brecher' + s, 'minecraft:block/cube', {'up': tex('brecher_top'), 'down': tex('stahlblech'), 'particle': tex('brecher_side'), 'north': tex('brecher_front' + s),
                                                           **{f: tex('brecher_side') for f in ('south', 'east', 'west')}})
    for n in ('foerderband', 'brecher'):
        blockstate(n, {f'an={an},facing={f}': variant(n + ('_an' if an == 'true' else ''), y=y) for an in BF for f, y in HORIZONTAL.items()})
        item_from_block(n)
    for i in range(6):
        block_model(f'grubengenerator_{i}', 'minecraft:block/orientable', {'top': tex('stahlblech'), 'side': tex('grubengenerator_side'), 'front': tex(f'grubengenerator_front_{i}')})
    blockstate('grubengenerator', {f'facing={f},stufe={i}': variant(f'grubengenerator_{i}', y=y) for f, y in HORIZONTAL.items() for i in range(6)})
    block_model('seilrolle', 'minecraft:block/block', {'t': tex('stahlblech'), 'particle': tex('stahlblech')}, elements=[kasten([5, 5, 5], [11, 11, 11], '#t')])
    blockstate('seilrolle', {'': variant('seilrolle')})
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'seilrolle.json'), {'type': 'minecraft:block', 'pools': []})
    block_model('schaufelrad', 'minecraft:block/cube_all', {'all': tex('stahlblech')})
    blockstate('schaufelrad', {'': variant('schaufelrad')})
    kreuz('blindschirm', 'blindschirm', True)
    blockstate('blindschirm', {'': variant('blindschirm')})
    block_item('blindschirm')
    # Gleis
    for s in ('', '_an'):
        for teil, eltern in (('', 'rail_flat'), ('_raised_ne', 'template_rail_raised_ne'), ('_raised_sw', 'template_rail_raised_sw')):
            block_model('grubengleis' + s + teil, 'minecraft:block/' + eltern, {'rail': tex('grubengleis' + s)}, render_type='minecraft:cutout')
    form = {'north_south': ('', 0), 'east_west': ('', 90), 'ascending_east': ('_raised_ne', 90), 'ascending_west': ('_raised_sw', 90),
            'ascending_north': ('_raised_ne', 0), 'ascending_south': ('_raised_sw', 0)}
    blockstate('grubengleis', {f'powered={p},shape={k}': variant('grubengleis' + ('_an' if p == 'true' else '') + t, y=y) for p in BF for k, (t, y) in form.items()})
    block_item('grubengleis')
    # Bilder an der Wand
    for n, t in WAND.items():
        f = {'uv': [0, 0, 16, 16], 'texture': '#t'}
        block_model(n, 'minecraft:block/block', {'t': tex(t), 'particle': tex(t)}, ambientocclusion=False, render_type='minecraft:cutout',
                    elements=[{'from': [0, 0, 0.15], 'to': [16, 16, 0.15], 'shade': False, 'faces': {'north': f, 'south': f}}])
        blockstate(n, {f'facing={d}': variant(n, y=y) for d, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270), ('up', 0), ('down', 0))})
        block_item(n, t)
    tuer()
    for n in ('keilriemen', 'rohes_tiefenerz', 'bunkertuer'):
        item_generated(n)


def block_item(n, textur=None):
    write(os.path.join(ASSETS, 'models', 'item', n + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': tex(textur or n)}})


def tuer():
    t = {'bottom': tex('bunkertuer_unten'), 'top': tex('bunkertuer_oben')}
    for h in ('bottom', 'top'):
        for seite in ('left', 'right'):
            for offen in ('', '_open'):
                block_model(f'bunkertuer_{h}_{seite}{offen}', f'minecraft:block/door_{h}_{seite}{offen}', t, render_type='minecraft:cutout')
    v = {}
    for i, f in enumerate(('east', 'south', 'west', 'north')):
        for half, h in (('lower', 'bottom'), ('upper', 'top')):
            for sch in ('left', 'right'):
                for o in BF:
                    dreh = i * 90 + (0 if o == 'false' else 90 if sch == 'left' else 270)
                    for p in BF:
                        v[f'facing={f},half={half},hinge={sch},open={o},powered={p}'] = variant(f'bunkertuer_{h}_{sch}' + ('_open' if o == 'true' else ''), y=dreh % 360)
    blockstate('bunkertuer', v)


# ------------------------------------------------------------------ Beute, Tags, Rezepte
SELBST = [n + e for n in BLECHE for e in ('', '_treppe')] + ['stahltraeger', 'warnstreifen', 'gitterrost', 'rostgitter', 'rostschotter', 'grubenlampe', 'flutlicht',
                                                            'warnleuchte', 'foerderband', 'grubengleis', 'brecher', 'blindschirm'] + list(WAND)


def loot():
    for n in SELBST:
        loot_self(n)
    for n in BLECHE:
        write(os.path.join(DATA, NS, 'loot_table', 'blocks', n + '_stufe.json'), {
            'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': rl(n + '_stufe'), 'functions': [
                {'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [
                    {'condition': 'minecraft:block_state_property', 'block': rl(n + '_stufe'), 'properties': {'type': 'double'}}]},
                {'function': 'minecraft:explosion_decay'}]}]}], 'random_sequence': f'{NS}:blocks/{n}_stufe'})
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'bunkertuer.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': rl('bunkertuer'), 'conditions': [
            {'condition': 'minecraft:block_state_property', 'block': rl('bunkertuer'), 'properties': {'half': 'lower'}}]}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]}], 'random_sequence': f'{NS}:blocks/bunkertuer'})
    loot_ore('tiefenerz', 'rohes_tiefenerz')

    def ding(name, gewicht, von=1, bis=1):
        return {'type': 'minecraft:item', 'name': rl(name), 'weight': gewicht, 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': von, 'max': bis}}]}

    def notiz(n):
        return {'type': 'minecraft:item', 'name': 'minecraft:written_book', 'weight': 1, 'functions': [{'function': 'minecraft:set_components', 'components': {
            'minecraft:written_book_content': {'title': f'Notiz {n}', 'author': '?', 'pages': [json.dumps({'translate': f'notiz.riftverse.minen.{n}.text'})], 'resolved': True},
            'minecraft:item_name': json.dumps({'translate': f'notiz.riftverse.minen.{n}.titel'})}}]}

    truhe = [ding('keilriemen', 14), ding('kupferdraht', 12, 2, 8), ding('eisen_platte', 12, 1, 4), ding('minecraft:coal', 14, 3, 10), ding('rohes_tiefenerz', 14, 2, 6),
             ding('minecraft:iron_pickaxe', 3), ding('minecraft:torch', 8, 2, 8), ding('minecraft:bread', 8, 1, 3), ding('minecraft:tnt', 3, 1, 3), ding('zinn_huelse', 5, 1, 3),
             ding('grubenhelm', 4), ding('minecraft:redstone', 6, 2, 6), ding('klopfstein', 8, 2, 5), ding('filzsohlen', 5)]
    fass = [ding('minecraft:coal', 12, 1, 4), ding('minecraft:bread', 6), ding('minecraft:rotten_flesh', 6, 1, 2), ding('minecraft:string', 8, 1, 3), ding('minecraft:leather', 8, 1, 2),
            ding('minecraft:rail', 8, 2, 6), ding('minecraft:iron_nugget', 10, 2, 8), ding('minecraft:glass_bottle', 6), ding('kupferdraht', 5, 1, 3), ding('keilriemen', 2), ding('klopfstein', 4, 1, 2)]
    for name, dinge, von, bis, chance in (('minen_kiste', truhe, 3, 6, 0.4), ('minen_fass', fass, 1, 3, 0.05)):
        write(os.path.join(DATA, NS, 'loot_table', 'chests', name + '.json'), {'type': 'minecraft:chest', 'pools': [
            {'rolls': {'type': 'minecraft:uniform', 'min': von, 'max': bis}, 'bonus_rolls': 0, 'entries': dinge},
            {'rolls': 1, 'bonus_rolls': 0, 'entries': [notiz(n) for n in range(1, 13)], 'conditions': [{'condition': 'minecraft:random_chance', 'chance': chance}]}]})


def leben():
    """Tiere, Beute und Ausrüstung (Meilenstein 13b)."""
    from lumora import tierbeute
    tierbeute('graeber', [('rohes_tiefenerz', 12, 20), ('minecraft:bone', 4, 8), ('minecraft:diamond', 2, 4)])
    tierbeute('klopfer', [('minecraft:bone', 0, 1)])
    tierbeute('rostkaefer', [('minecraft:iron_nugget', 2, 6), ('rohes_tiefenerz', 0, 1)])
    tierbeute('lampenmotte', [('minecraft:glowstone_dust', 0, 1)])
    for n in ('graeber', 'klopfer', 'rostkaefer', 'lampenmotte'):
        write(os.path.join(ASSETS, 'models', 'item', n + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    for n in ('grubenhelm', 'filzsohlen', 'klopfstein'):
        item_generated(n)
    write(os.path.join(ASSETS, 'blockstates', 'helmlicht.json'), {'variants': {'': {'model': 'minecraft:block/air'}}})
    shaped_vanilla('minen/grubenhelm', ['IGI', 'IKI'], {'I': 'eisen_platte', 'G': 'grubenlampe', 'K': 'kupferdraht'}, 'grubenhelm')
    shaped_vanilla('minen/filzsohlen', ['W W', 'L L'], {'W': '#minecraft:wool', 'L': 'minecraft:leather'}, 'filzsohlen')
    shaped_vanilla('minen/klopfstein', ['SF', 'FS'], {'S': 'minecraft:cobbled_deepslate', 'F': 'minecraft:flint'}, 'klopfstein', 4)
    tag('item', 'riftverse:rostkaefer_futter', ['minecraft:iron_nugget', 'minecraft:iron_ingot', 'minecraft:raw_iron', 'minecraft:iron_bars', 'minecraft:rail', 'minecraft:chain',
        'minecraft:bucket', 'rohes_tiefenerz', 'rostblech', 'rostgitter', 'eisen_platte', 'eisen_staub', 'alien_schrott', 'schrottplatte'])
    tag('block', 'riftverse:rostkaefer_knabbert', ['rostblech', 'rostblech_treppe', 'rostblech_stufe', 'rostgitter', 'rostschotter', 'gitterrost', 'minecraft:rail', 'minecraft:iron_block'])
    tag('item', 'minecraft:head_armor', ['grubenhelm'])
    write(os.path.join(DATA, NS, 'advancement', 'graeber_besiegt.json'), {
        'parent': rl('strom_wieder_an'), 'display': {'icon': {'id': rl('klopfstein')}, 'title': {'translate': 'advancements.riftverse.graeber_besiegt.title'},
            'description': {'translate': 'advancements.riftverse.graeber_besiegt.description'}, 'frame': 'challenge', 'show_toast': True, 'announce_to_chat': True, 'hidden': True},
        'criteria': {'besiegt': {'trigger': 'minecraft:impossible'}}})


def tags():
    metall = [n + e for n in BLECHE for e in ('', '_treppe', '_stufe')] + ['stahltraeger', 'warnstreifen', 'gitterrost', 'rostgitter', 'grubenlampe', 'flutlicht', 'warnleuchte',
                                                                          'foerderband', 'grubengleis', 'brecher', 'bunkertuer', 'stempeluhr', 'tiefenerz']
    tag('block', 'minecraft:mineable/pickaxe', metall)
    tag('block', 'minecraft:mineable/shovel', ['rostschotter'])
    tag('block', 'minecraft:needs_stone_tool', ['tiefenerz'])
    tag('block', 'minecraft:rails', ['grubengleis'])
    tag('item', 'minecraft:rails', ['grubengleis'])
    tag('block', 'minecraft:doors', ['bunkertuer'])
    for art in ('block', 'item'):
        tag(art, 'minecraft:stairs', [n + '_treppe' for n in BLECHE])
        tag(art, 'minecraft:slabs', [n + '_stufe' for n in BLECHE])
        tag(art, 'c:ores', ['tiefenerz'])
        tag(art, 'c:ores/tiefenerz', ['tiefenerz'])
    tag('item', 'c:raw_materials', ['rohes_tiefenerz'])
    tag('item', 'c:raw_materials/tiefenerz', ['rohes_tiefenerz'])


def rezepte():
    shaped_vanilla('minen/keilriemen', [' L ', 'LSL', ' L '], {'L': 'minecraft:leather', 'S': 'minecraft:string'}, 'keilriemen')
    shaped_vanilla('minen/stahlblech', ['PP', 'PP'], {'P': 'eisen_platte'}, 'stahlblech', 8)
    shapeless_vanilla('minen/rostblech', ['stahlblech', 'stahlblech', 'stahlblech', 'stahlblech', 'minecraft:orange_dye'], 'rostblech', 4)
    shapeless_vanilla('minen/maschinenblech', ['stahlblech', 'stahlblech', 'stahlblech', 'stahlblech', 'minecraft:yellow_dye'], 'maschinenblech', 4)
    shapeless_vanilla('minen/warnstreifen', ['stahlblech', 'stahlblech', 'minecraft:yellow_dye', 'minecraft:black_dye'], 'warnstreifen', 2)
    shaped_vanilla('minen/stahltraeger', ['B', 'B', 'B'], {'B': 'stahlblech'}, 'stahltraeger', 6)
    shaped_vanilla('minen/gitterrost', ['NNN', 'NNN'], {'N': 'minecraft:iron_nugget'}, 'gitterrost', 4)
    shapeless_vanilla('minen/rostgitter', ['minecraft:iron_bars', 'minecraft:iron_bars', 'minecraft:iron_bars', 'minecraft:iron_bars', 'minecraft:orange_dye'], 'rostgitter', 4)
    for n in BLECHE:
        shaped_vanilla(f'minen/{n}_treppe', ['B  ', 'BB ', 'BBB'], {'B': n}, n + '_treppe', 4)
        shaped_vanilla(f'minen/{n}_stufe', ['BBB'], {'B': n}, n + '_stufe', 6)
    shaped_vanilla('minen/grubenlampe', ['NNN', 'NGN', 'NRN'], {'N': 'minecraft:iron_nugget', 'G': 'minecraft:glowstone', 'R': 'minecraft:redstone'}, 'grubenlampe', 2)
    shaped_vanilla('minen/flutlicht', ['BGB', 'GLG', 'BGB'], {'B': 'stahlblech', 'G': 'minecraft:glass', 'L': 'grubenlampe'}, 'flutlicht')
    shaped_vanilla('minen/warnleuchte', ['G', 'L'], {'G': 'minecraft:red_stained_glass', 'L': 'grubenlampe'}, 'warnleuchte')
    shaped_vanilla('minen/foerderband', ['LLL', 'BRB'], {'L': 'minecraft:leather', 'B': 'stahlblech', 'R': 'minecraft:redstone'}, 'foerderband', 6)
    shaped_vanilla('minen/grubengleis', ['P P', 'PKP', 'P P'], {'P': 'eisen_platte', 'K': 'kupferdraht'}, 'grubengleis', 8)
    # Mischerz: alle drei Erdmetalle auf einmal (M13-28)
    machine_recipe2('erzmuehle', 'rohes_tiefenerz', [('rohes_tiefenerz', 1)], 'eisen_staub', 1, 150, [('kupfer_staub', 1, 1.0), ('zinn_staub', 1, 1.0)])
    machine_recipe2('erzmuehle', 'tiefenerz', [('tiefenerz', 1)], 'eisen_staub', 1, 150, [('kupfer_staub', 1, 1.0), ('zinn_staub', 1, 1.0)])
    write(os.path.join(DATA, NS, 'advancement', 'strom_wieder_an.json'), {
        'parent': rl('etwas_zieht_dich'), 'display': {'icon': {'id': rl('grubenlampe')}, 'title': {'translate': 'advancements.riftverse.strom_wieder_an.title'},
            'description': {'translate': 'advancements.riftverse.strom_wieder_an.description'}, 'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': False},
        'criteria': {'strom': {'trigger': 'minecraft:impossible'}}})


# ------------------------------------------------------------------ Texte
BLOCKNAMEN = {
    'rostblech': ('Rostblech', 'Rusty Plating'), 'maschinenblech': ('Maschinenblech', 'Machine Plating'), 'stahlblech': ('Altes Stahlblech', 'Old Steel Plating'),
    'rostblech_treppe': ('Rostblechtreppe', 'Rusty Plating Stairs'), 'maschinenblech_treppe': ('Maschinenblechtreppe', 'Machine Plating Stairs'),
    'stahlblech_treppe': ('Stahlblechtreppe', 'Old Steel Stairs'), 'rostblech_stufe': ('Rostblechstufe', 'Rusty Plating Slab'),
    'maschinenblech_stufe': ('Maschinenblechstufe', 'Machine Plating Slab'), 'stahlblech_stufe': ('Stahlblechstufe', 'Old Steel Slab'),
    'stahltraeger': ('Stahlträger', 'Steel Girder'), 'warnstreifen': ('Warnstreifen', 'Hazard Stripes'), 'gitterrost': ('Gitterrost', 'Metal Grate'),
    'rostgitter': ('Rostgitter', 'Rusty Bars'), 'rostschotter': ('Rostschotter', 'Rusty Gravel'), 'tiefenerz': ('Tiefenerz', 'Deep Ore'),
    'seilrolle': ('Seilrolle', 'Cable Anchor'), 'grubenlampe': ('Grubenlampe', 'Mine Lamp'), 'flutlicht': ('Flutlicht', 'Floodlight'), 'warnleuchte': ('Warnleuchte', 'Warning Light'),
    'foerderband': ('Förderband', 'Conveyor Belt'), 'grubengleis': ('Grubengleis', 'Mine Rail'), 'brecher': ('Brecher', 'Ore Crusher'),
    'bunkertuer': ('Bunkertür', 'Bunker Door'), 'grubengenerator': ('Grubengenerator', 'Mine Generator'), 'schaufelrad': ('Schaufelrad', 'Bucket Wheel'),
    'blindschirm': ('Blindschirm', 'Blindcap'), 'kratzspuren': ('Kratzspuren', 'Claw Marks'), 'stempeluhr': ('Stempeluhr', 'Time Clock'), 'dienstplan': ('Dienstplan', 'Duty Roster'),
    'zettel': ('Zettel', 'Note'), 'warnplakat': ('Warnplakat', 'Warning Poster')}
ITEMNAMEN = {'grubenhelm': ('Grubenhelm', 'Mining Helmet'), 'filzsohlen': ('Filzsohlen', 'Felt Soles'), 'klopfstein': ('Klopfstein', 'Knocking Stone'),
             'graeber_spawn_egg': ('Gräber-Spawn-Ei', 'Digger Spawn Egg'), 'klopfer_spawn_egg': ('Klopfer-Spawn-Ei', 'Knocker Spawn Egg'),
             'rostkaefer_spawn_egg': ('Rostkäfer-Spawn-Ei', 'Rust Beetle Spawn Egg'), 'lampenmotte_spawn_egg': ('Lampenmotten-Spawn-Ei', 'Lamp Moth Spawn Egg'), 'keilriemen': ('Keilriemen', 'V-Belt'), 'rohes_tiefenerz': ('Rohes Tiefenerz', 'Raw Deep Ore'), 'bunkertuer': ('Bunkertür', 'Bunker Door')}
GRUBEN = [('Grube Barbara', 'Barbara Pit'), ('Grube Frieda', 'Frieda Pit'), ('Grube Hermine', 'Hermine Pit'), ('Grube Walburga', 'Walburga Pit'), ('Grube Irmgard', 'Irmgard Pit')]
TEXTE = {
    'universe.riftverse.verlassene_minen': ('Verlassene Minen', 'Abandoned Mines'),
    'dimension.riftverse.verlassene_minen': ('Verlassene Minen', 'Abandoned Mines'),
    'einzigartig.riftverse.verlassene_minen.erster_besuch': ('Unter dir gähnt eine Grube, so tief, dass unten schon die Nacht beginnt. Die Maschinen stehen still. Mitten in der Schicht.',
        'A pit yawns beneath you, so deep that night has already begun at the bottom. The machines stand still. In the middle of a shift.'),
    'einzigartig.riftverse.verlassene_minen.rueckkehr.1': ('Der Bagger hat auf dich gewartet.', 'The excavator has been waiting for you.'),
    'einzigartig.riftverse.verlassene_minen.rueckkehr.2': ('Irgendwo knarrt Metall. Sonst ist es still.', 'Somewhere metal creaks. Otherwise it is silent.'),
    'einzigartig.riftverse.verlassene_minen.rueckkehr.3': ('Alle Uhren zeigen 3:17.', 'Every clock reads 3:17.'),
    'einzigartig.riftverse.verlassene_minen.rueckkehr.4': ('Rost auf den Lippen. Du bist wieder in den Minen.', 'Rust on your lips. You are back in the mines.'),
    'halsband.riftverse.welt.verlassene_minen': ('Hier riecht es nach Eisen. Und ganz unten riecht es nach etwas anderem.', 'It smells of iron here. And far below it smells of something else.'),
    'entity.riftverse.graeber': ('Der Gräber', 'The Digger'), 'entity.riftverse.klopfer': ('Klopfer', 'Knocker'),
    'entity.riftverse.rostkaefer': ('Rostkäfer', 'Rust Beetle'), 'entity.riftverse.lampenmotte': ('Lampenmotte', 'Lamp Moth'),
    'entity.riftverse.klopfstein': ('Klopfstein', 'Knocking Stone'), 'block.riftverse.helmlicht': ('Helmlicht', 'Helmet Light'),
    'item.riftverse.grubenhelm.info': ('Die Lampe leuchtet dorthin, wohin du schaust', 'The lamp shines where you look'),
    'item.riftverse.klopfstein.info': ('Laut, wo er aufschlägt. Jeder dritte zerspringt', 'Loud where it lands. One in three shatters'),
    'item.riftverse.filzsohlen.info': ('Rechtsklick klebt sie unter deine Stiefel. Schritte sind dann viel leiser', 'Right-click sticks them under your boots. Steps become much quieter'),
    'item.riftverse.filzsohlen.barfuss': ('Zieh erst Stiefel an', 'Put on boots first'),
    'item.riftverse.filzsohlen.schon': ('Unter deinen Stiefeln klebt schon Filz', 'Your boots already have felt soles'),
    'item.riftverse.filzsohlen.dran': ('%s: Filzsohlen angebracht', '%s: felt soles attached'),
    'item.riftverse.filzsohlen.unter': ('Mit Filzsohlen', 'With felt soles'),
    'meldung.riftverse.minen.nur_im_schlund': ('Das geht nur unten im Schlund', 'This only works down in the Maw'),
    'meldung.riftverse.minen.kein_platz': ('Hier ist kein Platz für ihn', 'There is no room for it here'),
    'meldung.riftverse.minen.graeber_warnung': ('Er hat dich gehört', 'It has heard you'),
    'meldung.riftverse.minen.graeber_rufen': ('Er ist da', 'It is here'),
    'meldung.riftverse.minen.graeber_ruhe': ('Es ist still', 'It is quiet'),
    'meldung.riftverse.minen.graeber_nachfolger': ('Der Nachfolger ist da', 'The successor has come'),
    'meldung.riftverse.graeber.besiegt.1': ('Der Gräber ist tot. Zum ersten Mal ist es im Schlund wirklich still.', 'The Digger is dead. For the first time it is truly quiet in the Maw.'),
    'meldung.riftverse.graeber.besiegt.2': ('Auch der Nachfolger liegt still. Irgendwo tief unten klopft es trotzdem.', 'The successor lies still too. Yet somewhere far below, something knocks.'),
    'meldung.riftverse.graeber.nachfolger': ('Tief unten hat wieder etwas angefangen zu graben. Es sucht jemanden.', 'Far below, something has started digging again. It is looking for someone.'),
    'meldung.riftverse.graeber.rache': ('Es erkennt dich an deinen Schritten.', 'It knows you by your footsteps.'),
    'advancements.riftverse.graeber_besiegt.title': ('Jetzt ist Ruhe', 'Quiet at Last'),
    'advancements.riftverse.graeber_besiegt.description': ('Der Gräber im Schlund ist besiegt', 'The Digger in the Maw has been defeated'),
    'entity.riftverse.foerderkorb': ('Förderkorb', 'Mine Cage'),
    'meldung.riftverse.minen.kein_strom': ('Kein Strom. Alles steht still.', 'No power. Nothing moves.'),
    'meldung.riftverse.minen.nur_dort': ('Das geht nur in den Verlassenen Minen', 'This only works in the Abandoned Mines'),
    'meldung.riftverse.minen.strom_an': ('Strom an', 'power on'),
    'meldung.riftverse.minen.strom_aus': ('Strom aus', 'power off'),
    'meldung.riftverse.minen.tuer': ('Die Tür hängt am Strom der Grube. Sie rührt sich nicht.', 'The door runs on the pit\'s power. It does not move.'),
    'meldung.riftverse.minen.korb': ('Vorwärts fährt hoch, rückwärts hinunter, Schleichen steigt aus', 'Forward goes up, backward goes down, sneak to get off'),
    'meldung.riftverse.minen.brecher': ('Der Brecher läuft. Klicke mit Erz in der Hand', 'The crusher is running. Click with ore in your hand'),
    'meldung.riftverse.generator.platten': ('Das Gehäuse ist aufgerissen. Es fehlen %s Eisenplatten', 'The casing is torn open. It needs %s iron plates'),
    'meldung.riftverse.generator.draht': ('Die Wicklung ist durchgebrannt. Es fehlen %s Kupferdraht', 'The winding has burned out. It needs %s copper wires'),
    'meldung.riftverse.generator.riemen': ('Der Riemen ist gerissen. Es fehlt %s Keilriemen', 'The belt has snapped. It needs %s V-belt'),
    'meldung.riftverse.generator.kohle': ('Der Kessel ist leer. Es fehlen %s Kohle', 'The boiler is empty. It needs %s coal'),
    'meldung.riftverse.generator.bereit': ('Alles ist drin. Lege mit leerer Hand den Schalter um', 'Everything is in. Flip the switch with an empty hand'),
    'meldung.riftverse.generator.laeuft': ('Der Generator läuft', 'The generator is running'),
    'meldung.riftverse.strom.untertitel': ('Der Strom ist wieder da', 'The power is back'),
    'advancements.riftverse.strom_wieder_an.title': ('Es werde Licht', 'Let There Be Light'),
    'advancements.riftverse.strom_wieder_an.description': ('Bring den Generator einer Grube wieder zum Laufen', 'Get the generator of a pit running again'),
    'minen.riftverse.kratzer.1': ('Tiefe Rillen im Metall. Von innen.', 'Deep grooves in the metal. From the inside.'),
    'minen.riftverse.kratzer.2': ('Vier Spuren nebeneinander, jede breiter als deine Hand.', 'Four marks side by side, each wider than your hand.'),
    'minen.riftverse.kratzer.3': ('Hier wollte jemand hinaus. Oder etwas.', 'Someone wanted out of here. Or something.'),
    'minen.riftverse.uhr.1': ('Die Uhr steht. 3:17.', 'The clock has stopped. 3:17.'),
    'minen.riftverse.dienstplan.1': ('Nachtschicht: Hollerbach, Kranz, Wieser, Petz. Vier Namen, keiner hat ausgestempelt.', 'Night shift: Hollerbach, Kranz, Wieser, Petz. Four names, none clocked out.'),
    'minen.riftverse.dienstplan.2': ('Ab Mittwoch sind alle Zeilen leer.', 'From Wednesday on every line is blank.'),
    'minen.riftverse.dienstplan.3': ('Sohle 3: bis auf Weiteres nur zu zweit. Darunter von Hand: „zu viert“. Darunter: „gar nicht“.', 'Level 3: until further notice only in pairs. Below, by hand: "in fours". Below that: "not at all".'),
    'minen.riftverse.dienstplan.4': ('Sprengungen ab sofort verboten. Eine Begründung steht nicht dabei.', 'Blasting is forbidden as of now. No reason is given.'),
    'minen.riftverse.zettel.1': ('„Wer singt da unten in der Pause? Bitte lassen.“', '"Who is singing down there during breaks? Please stop."'),
    'minen.riftverse.zettel.2': ('„Schuhe aus vor der Treppe. Kein Witz.“', '"Shoes off before the stairs. Not a joke."'),
    'minen.riftverse.zettel.3': ('„Suche Mitfahrer nach Hause. Heute noch.“', '"Looking for a ride home. Today."'),
    'minen.riftverse.zettel.4': ('„Lampe flackert zweimal: stehen bleiben. Dreimal: nicht mehr atmen.“', '"Lamp flickers twice: stand still. Three times: stop breathing."'),
    'minen.riftverse.zettel.5': ('„Kantine bleibt offen. Es kommt nur keiner mehr.“', '"The canteen stays open. It is just that nobody comes anymore."'),
    'minen.riftverse.zettel.6': ('„Ich habe den Bohrer abgestellt. Es hat weitergebohrt.“', '"I switched off the drill. The drilling went on."'),
    'minen.riftverse.warnplakat.1': ('ACHTUNG! Helmpflicht auf allen Sohlen', 'CAUTION! Helmets required on all levels'),
    'minen.riftverse.warnplakat.2': ('RUHE BEWAHREN. Das „Bewahren“ hat jemand durchgestrichen.', 'KEEP QUIET AND CARRY ON. Someone has crossed out everything after "quiet".'),
    'minen.riftverse.warnplakat.3': ('Letzter Unfall vor 0 Tagen', 'Days since last accident: 0'),
}
# Entwürfe (M13-18): David schreibt sie später um. Reihenfolge = Verlauf der Geschichte.
NOTIZEN = [
    ('Schichtbuch, Sohle 1', 'Shift Log, Level 1', 'Gute Schicht. 41 Loren, kein Ausfall. Wieser sagt, das Erz wird nach unten hin besser. Je tiefer, desto mehr. Der Alte will bis zum Sommer auf Sohle 3 sein.',
     'Good shift. 41 carts, no breakdowns. Wieser says the ore gets better further down. The deeper, the more. The old man wants to reach level 3 by summer.'),
    ('Brief nach Hause', 'Letter Home', 'Liebe Mama, hier ist alles groß. Der Bagger ist so groß wie unser halbes Dorf. Abends sitzen wir oben auf dem Ausleger und schauen hinunter. Man sieht den Boden nicht.',
     'Dear Mum, everything here is huge. The excavator is as big as half our village. In the evening we sit on the boom and look down. You cannot see the bottom.'),
    ('Werkstattzettel', 'Workshop Slip', 'Bohrkopf zum dritten Mal gewechselt. Die Meißel sind nicht stumpf, sie sind abgebissen. Ich weiß, wie das klingt. Kommt her und seht sie euch an.',
     'Changed the drill head for the third time. The teeth are not worn, they are bitten off. I know how that sounds. Come and look at them.'),
    ('Notiz im Helm', 'Note in a Helmet', 'Wenn wir den Bohrer abstellen, klopft es. Kranz klopft zurück, zum Spaß. Gestern hat es zuerst geklopft.',
     'When we stop the drill, there is knocking. Kranz knocks back, for fun. Yesterday it knocked first.'),
    ('Meldung an die Leitung', 'Report to Management', 'Auf Sohle 3 fehlen seit Dienstag zwei Mann. Kein Steinschlag, kein Gas. Ihre Lampen lagen ordentlich nebeneinander. Ich bitte um Erlaubnis, die Sohle zu schließen.',
     'Two men have been missing on level 3 since Tuesday. No rockfall, no gas. Their lamps were lying neatly side by side. I request permission to close the level.'),
    ('Antwort der Leitung', 'Reply from Management', 'Abgelehnt. Die Zahlen von Sohle 3 sind die besten, die wir je hatten.', 'Denied. The figures from level 3 are the best we have ever had.'),
    ('Aus einem Tagebuch', 'From a Diary', 'Es sieht nicht. Petz stand eine Armlänge davor und hat die Luft angehalten. Es hat den Kopf gedreht, hin und her, wie ein Hund, der etwas hört. Dann ist Petz der Hammer aus der Hand gerutscht.',
     'It cannot see. Petz stood an arm\'s length away and held his breath. It turned its head back and forth, like a dog hearing something. Then the hammer slipped from Petz\'s hand.'),
    ('Regeln für unten', 'Rules for Below', '1. Schleichen. 2. Nicht reden. 3. Wenn die Lampen flackern, wirf etwas weit weg. 4. Dann lauf nach oben. Es kommt nicht nach oben. Noch nicht.',
     '1. Sneak. 2. Do not talk. 3. If the lamps flicker, throw something far away. 4. Then run up. It does not come up. Not yet.'),
    ('Im Bunker geschrieben', 'Written in the Bunker', 'Wir sind elf. Die Tür hält. Wir haben Brot für vier Tage. Hollerbach sagt, wir sind sicher, solange wir leise sind. Er sagt es sehr leise.',
     'There are eleven of us. The door holds. We have bread for four days. Hollerbach says we are safe as long as we are quiet. He says it very quietly.'),
    ('Im Bunker, später', 'In the Bunker, Later', 'Es war die ganze Zeit mit drin.', 'It was in here with us all along.'),
    ('Funkprotokoll, 3:17 Uhr', 'Radio Log, 3:17', '„Hier Leitstand. Wer hat den Strom abgestellt?“ – „Ich. Es hört die Maschinen. Es ist wegen der Maschinen gekommen. Schaltet nie wieder etwas ein. Hört ihr? Nie wied“',
     '"Control room here. Who cut the power?" – "I did. It hears the machines. It came because of the machines. Never switch anything on again. Do you hear me? Never ag"'),
    ('Zettel an der Kapelle', 'Note at the Chapel', 'Heilige Barbara, wir haben zu tief gegraben. Wir haben die Tür nicht aufgemacht. Wir waren die Tür.',
     'Saint Barbara, we dug too deep. We did not open the door. We were the door.'),
]


def texte():
    for i, code in enumerate(('de_de', 'en_us')):
        p = os.path.join(ASSETS, 'lang', code + '.json')
        with open(p, encoding='utf-8') as fh:
            data = json.load(fh)
        for name, v in BIOME.items():
            data[f'biome.{NS}.{name}'] = v[8 + i]
        for name, v in BLOCKNAMEN.items():
            data[f'block.{NS}.{name}'] = v[i]
        for name, v in ITEMNAMEN.items():
            data[f'item.{NS}.{name}'] = v[i]
        for key, v in TEXTE.items():
            data[key] = v[i]
        for n, v in enumerate(GRUBEN):
            data[f'grube.{NS}.{n}'] = v[i]
        for n, v in enumerate(NOTIZEN, 1):
            data[f'notiz.{NS}.minen.{n}.titel'] = v[i]
            data[f'notiz.{NS}.minen.{n}.text'] = v[2 + i]
        write(p, data)


def alles():
    welt()
    modelle()
    loot()
    tags()
    rezepte()
    leben()
    texte()


if __name__ == '__main__':
    alles()
    print('Verlassene Minen: fertig')
