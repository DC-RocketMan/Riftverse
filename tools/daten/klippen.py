"""Daten für Meilenstein 14d-1: Irische Klippenwelt (Dimension, Biome, Blöcke, Beute, Rezepte, Texte).

    python3 tools/daten/klippen.py     (läuft auch am Ende von generate.py mit)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import (ASSETS, DATA, NS, write, rl, tex, block_model, blockstate, variant, loot_self, tag, item_from_block,  # noqa: E402
                      item_generated, shaped_vanilla, shapeless_vanilla, cube_all, machine, werkbank_shaped)
from weite import biom, welt, json_lesen, kreuz, stueck  # noqa: E402


def welten():
    fische = [{'type': 'minecraft:salmon', 'weight': 5, 'minCount': 2, 'maxCount': 5}, {'type': 'minecraft:cod', 'weight': 8, 'minCount': 3, 'maxCount': 6}]
    meer = {'water_color': 0x2F6E78, 'water_fog_color': 0x0E2C34}
    # Gras in vielen Grüntönen: satt auf der Weide, gelblich an den Klippen, kühl im Nebel
    def insel(name, gras, laub, himmel, dunst, warm=0.5, **mehr):
        biom('klippen_' + name, {'sky_color': himmel, 'fog_color': dunst, **{**meer, **mehr}, 'grass_color': gras, 'foliage_color': laub}, True, warm, fische)
    insel('hochklippe', 0x94A24A, 0x7C9444, 0x8FB0C4, 0xC9D6D9)
    insel('weideland', 0x74A83C, 0x5E8E38, 0x86B2D6, 0xCBD9DE)
    insel('heckenland', 0x80B440, 0x4E7E34, 0x72AEE6, 0xCFE0EA)
    insel('bachtal', 0x98AC4A, 0x5A8038, 0x84B0D2, 0xCCDADF)
    insel('nebelberge', 0x6E9450, 0x56804A, 0xA4B8BE, 0xC6D0D0, 0.4)
    insel('leuchtturmkap', 0x6A8C42, 0x5C8040, 0x98AEB8, 0xC4CED2, 0.4)
    insel('moenchsinsel', 0x76963E, 0x5E843C, 0xA0B2BA, 0xC2CCD0, 0.4)
    insel('felsnadeln', 0x8E9C44, 0x748A40, 0x94AEBA, 0xC6D2D6, 0.4)
    insel('meer', 0x86A046, 0x6E8C40, 0x8CB0C6, 0xC8D6DB)
    welt('klippenwelt', ['klippen_' + n for n in ('weideland', 'hochklippe', 'heckenland', 'bachtal', 'nebelberge', 'leuchtturmkap', 'moenchsinsel', 'felsnadeln', 'meer')],
         effekte='weite', hoehe=448)


PFLANZEN = ('binsen', 'heidekraut', 'klippengold', 'schafgarbe', 'rotklee', 'stechginster')
WUERFEL = ('klippenfels', 'klippenfels_hell', 'klippenfels_dunkel', 'klippenfels_moos', 'bruchstein', 'kalkputz', 'reet', 'torf')


def treppe(name, textur):
    t = {'bottom': tex(textur), 'top': tex(textur), 'side': tex(textur)}
    for endung, eltern in (('', 'stairs'), ('_innen', 'inner_stairs'), ('_aussen', 'outer_stairs')):
        block_model(name + endung, 'minecraft:block/' + eltern, t)
    w = {}
    dreh = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
    for f, y in dreh.items():
        for half in ('bottom', 'top'):
            for form in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                q = y
                if form.endswith('left') and half == 'bottom' or form.endswith('right') and half == 'top':
                    q = y + (270 if half == 'bottom' else 90)
                v = {'model': rl('block/' + name + ('' if form == 'straight' else '_innen' if form.startswith('inner') else '_aussen'))}
                if half == 'top':
                    v['x'] = 180
                if q % 360:
                    v['y'] = q % 360
                if half == 'top' or q % 360:
                    v['uvlock'] = True
                w[f'facing={f},half={half},shape={form}'] = v
    blockstate(name, w)
    item_from_block(name)
    loot_self(name)


def stufe(name, textur):
    t = {'bottom': tex(textur), 'top': tex(textur), 'side': tex(textur)}
    block_model(name, 'minecraft:block/slab', t)
    block_model(name + '_oben', 'minecraft:block/slab_top', t)
    blockstate(name, {'type=bottom': variant(name), 'type=top': variant(name + '_oben'), 'type=double': variant(textur)})
    item_from_block(name)
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', name + '.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': rl(name), 'functions': [
            {'function': 'minecraft:set_count', 'count': 2, 'add': False, 'conditions': [
                {'condition': 'minecraft:block_state_property', 'block': rl(name), 'properties': {'type': 'double'}}]},
            {'function': 'minecraft:explosion_decay'}]}]}], 'random_sequence': f'{NS}:blocks/{name}'})


def bloecke():
    for n in WUERFEL:
        cube_all(n)
        if n != 'torf':
            loot_self(n)
    # Nasser Torf zerfällt beim Stechen in Ziegel; mit Behutsamkeit bekommt man den Block
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'torf.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': rl('torf'), 'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'predicates': {
                'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
            {'type': 'minecraft:item', 'name': rl('torfziegel'), 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 2, 'max': 4}},
                                                                            {'function': 'minecraft:explosion_decay'}]}]}]}],
        'random_sequence': f'{NS}:blocks/torf'})
    treppe('bruchstein_treppe', 'bruchstein')
    treppe('reet_treppe', 'reet')
    stufe('bruchstein_stufe', 'bruchstein')
    stufe('reet_stufe', 'reet')
    # Trockenmauer
    w = {'wall': tex('trockenmauer')}
    block_model('trockenmauer_pfosten', 'minecraft:block/template_wall_post', w)
    block_model('trockenmauer_seite', 'minecraft:block/template_wall_side', w)
    block_model('trockenmauer_seite_hoch', 'minecraft:block/template_wall_side_tall', w)
    block_model('trockenmauer_inventar', 'minecraft:block/wall_inventory', w)
    teile = [{'when': {'up': 'true'}, 'apply': {'model': rl('block/trockenmauer_pfosten')}}]
    for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for hoch, m in (('low', 'seite'), ('tall', 'seite_hoch')):
            a = {'model': rl('block/trockenmauer_' + m), 'uvlock': True}
            if y:
                a['y'] = y
            teile.append({'when': {f: hoch}, 'apply': a})
    write(os.path.join(ASSETS, 'blockstates', 'trockenmauer.json'), {'multipart': teile})
    item_from_block('trockenmauer', 'trockenmauer_inventar')
    loot_self('trockenmauer')
    # Torfstapel
    t = {'end': tex('torfstapel_top'), 'side': tex('torfstapel_side')}
    block_model('torfstapel', 'minecraft:block/cube_column', t)
    block_model('torfstapel_liegend', 'minecraft:block/cube_column_horizontal', t)
    blockstate('torfstapel', {'axis=y': variant('torfstapel'), 'axis=z': variant('torfstapel_liegend', x=90), 'axis=x': variant('torfstapel_liegend', x=90, y=90)})
    item_from_block('torfstapel')
    loot_self('torfstapel')
    for n in PFLANZEN:
        kreuz(n, tex(n), False)
        blockstate(n, {f'tief={k}': variant(f'{n}_tief_{k}') for k in range(8)})
        write(os.path.join(ASSETS, 'models', 'item', n + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': tex(n)}})
        loot_self(n)
    # Leuchtfeuer: schlanker Glaszylinder
    write(os.path.join(ASSETS, 'models', 'block', 'leuchtfeuer.json'), {
        'parent': 'minecraft:block/block', 'textures': {'t': tex('leuchtfeuer'), 'particle': tex('leuchtfeuer')}, 'elements': [
            {'from': [3, 0, 3], 'to': [13, 16, 13], 'shade': False, 'faces': {s: {'texture': '#t', 'uv': [0, 0, 16, 16]} for s in ('north', 'south', 'east', 'west', 'up', 'down')}}]})
    blockstate('leuchtfeuer', {'': variant('leuchtfeuer')})
    item_from_block('leuchtfeuer')
    loot_self('leuchtfeuer')
    machine('windrad', 1)
    loot_self('windrad')
    item_generated('torfziegel')
    item_generated('ruderboot')
    for n in ('papageitaucher', 'klippenrind', 'hirtenhund', 'klippenbewohner', 'banshee'):
        write(os.path.join(ASSETS, 'models', 'item', n + '_spawn_egg.json'), {'parent': 'minecraft:item/template_spawn_egg'})
    stein = ['klippenfels', 'klippenfels_hell', 'klippenfels_dunkel', 'klippenfels_moos', 'trockenmauer', 'bruchstein', 'bruchstein_treppe', 'bruchstein_stufe', 'kalkputz', 'windrad']
    tag('block', 'minecraft:mineable/pickaxe', stein)
    tag('block', 'minecraft:mineable/shovel', ['torf', 'torfstapel'])
    tag('block', 'minecraft:mineable/hoe', ['reet', 'reet_treppe', 'reet_stufe'])
    tag('block', 'minecraft:walls', ['trockenmauer'])
    tag('block', 'minecraft:stairs', ['bruchstein_treppe', 'reet_treppe'])
    tag('block', 'minecraft:slabs', ['bruchstein_stufe', 'reet_stufe'])
    tag('block', 'minecraft:dirt', ['torf'])
    tag('block', 'minecraft:replaceable_by_trees', list(PFLANZEN))
    tag('item', 'minecraft:walls', ['trockenmauer'])
    tag('item', 'minecraft:stairs', ['bruchstein_treppe', 'reet_treppe'])
    tag('item', 'minecraft:slabs', ['bruchstein_stufe', 'reet_stufe'])
    tag('item', 'minecraft:stone_tool_materials', ['klippenfels', 'klippenfels_hell', 'klippenfels_dunkel'])
    tag('item', 'minecraft:stone_crafting_materials', ['klippenfels', 'klippenfels_hell', 'klippenfels_dunkel'])
    tag('item', f'{NS}:biomasse', [*PFLANZEN, 'torfziegel'])
    # Brenndauer in Ticks: Kohle hat 1.600, ein Torfziegel das Fünffache
    write(os.path.join(DATA, 'neoforge', 'data_maps', 'item', 'furnace_fuels.json'), {'values': {
        rl('torfziegel'): {'burn_time': 8000}, rl('torfstapel'): {'burn_time': 80000}}})


def rezepte():
    shaped_vanilla('torfstapel', ['TTT', 'TTT', 'TTT'], {'T': 'torfziegel'}, 'torfstapel')
    shapeless_vanilla('torfziegel_aus_stapel', ['torfstapel'], 'torfziegel', 9)
    shapeless_vanilla('bruchstein', ['klippenfels', 'klippenfels_hell'], 'bruchstein', 2)
    shaped_vanilla('bruchstein_treppe', ['B  ', 'BB ', 'BBB'], {'B': 'bruchstein'}, 'bruchstein_treppe', 4)
    shaped_vanilla('bruchstein_stufe', ['BBB'], {'B': 'bruchstein'}, 'bruchstein_stufe', 6)
    shaped_vanilla('trockenmauer', ['BBB', 'BBB'], {'B': 'bruchstein'}, 'trockenmauer', 6)
    shaped_vanilla('kalkputz', ['BBB', 'BKB', 'BBB'], {'B': 'bruchstein', 'K': 'minecraft:bone_meal'}, 'kalkputz', 8)
    shaped_vanilla('reet', ['ZZ', 'ZZ'], {'Z': 'minecraft:sugar_cane'}, 'reet', 2)
    shaped_vanilla('reet_treppe', ['B  ', 'BB ', 'BBB'], {'B': 'reet'}, 'reet_treppe', 4)
    shaped_vanilla('reet_stufe', ['BBB'], {'B': 'reet'}, 'reet_stufe', 6)
    shaped_vanilla('leuchtfeuer', ['GKG', 'GLG', 'GKG'], {'G': 'minecraft:glass', 'K': '#c:ingots/copper', 'L': 'minecraft:glowstone'}, 'leuchtfeuer')
    shaped_vanilla('ruderboot', ['L L', 'PTP', 'PPP'], {'L': 'minecraft:stick', 'P': '#minecraft:planks', 'T': 'torfziegel'}, 'ruderboot')
    werkbank_shaped('windrad', ['EEE', 'SGS', 'BTB'], {'E': '#c:plates/iron', 'S': 'minecraft:stick', 'G': 'kurbel_dynamo', 'B': '#c:plates/bronze', 'T': 'basis_schaltkreis'}, 'windrad', loetzinn=1)


def beute():
    def tier(name, *dinge):
        write(os.path.join(DATA, NS, 'loot_table', 'entities', name + '.json'), {
            'type': 'minecraft:entity', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [d]} for d in dinge], 'random_sequence': f'{NS}:entities/{name}'})
    tier('papageitaucher', stueck('minecraft:feather', 0, 2, looting=True))
    tier('klippenrind', stueck('minecraft:beef', 1, 3, looting=True), stueck('minecraft:leather', 0, 2, looting=True))
    tier('hirtenhund')
    tier('klippenbewohner')
    tier('banshee', stueck('minecraft:phantom_membrane', 0, 1, looting=True), stueck('minecraft:white_wool', 1, 3))

    def kiste(name, rollen, dinge):
        write(os.path.join(DATA, NS, 'loot_table', 'chests', name + '.json'), {
            'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': rollen[0], 'max': rollen[1]}, 'bonus_rolls': 0, 'entries': dinge}],
            'random_sequence': f'{NS}:chests/{name}'})
    kiste('klippenhaus', (3, 6), [stueck('torfziegel', 2, 8, 10), stueck('minecraft:white_wool', 1, 5, 9), stueck('minecraft:bread', 1, 4, 8), stueck('minecraft:potato', 2, 6, 8), stueck('minecraft:cooked_cod', 1, 4, 6),
                                  stueck('minecraft:string', 1, 5, 6), stueck('minecraft:emerald', 1, 2, 3), stueck('minecraft:shears', 1, 1, 2), stueck('minecraft:milk_bucket', 1, 1, 3)])
    kiste('abtei', (4, 7), [stueck('minecraft:gold_ingot', 1, 5, 8), stueck('minecraft:emerald', 1, 5, 7), stueck('minecraft:bone', 2, 6, 8), stueck('minecraft:candle', 1, 4, 7), stueck('minecraft:experience_bottle', 2, 6, 5),
                            stueck('minecraft:bell', 1, 1, 2), stueck('minecraft:golden_apple', 1, 1, 2), stueck('minecraft:diamond', 1, 2, 2), stueck('xenit_staub', 1, 4, 5), stueck('minecraft:book', 1, 3, 6)])
    kiste('leuchtturm', (3, 6), [stueck('minecraft:lantern', 1, 3, 8), stueck('minecraft:cooked_cod', 2, 5, 8), stueck('torfziegel', 3, 9, 8), stueck('minecraft:spyglass', 1, 1, 3), stueck('minecraft:compass', 1, 1, 4),
                                 stueck('minecraft:iron_ingot', 1, 5, 6), stueck('minecraft:lead', 1, 2, 5), stueck('minecraft:emerald', 1, 3, 4)])
    kiste('moenchsinsel', (4, 8), [stueck('minecraft:book', 1, 4, 9), stueck('minecraft:gold_nugget', 4, 14, 8), stueck('minecraft:honey_bottle', 1, 3, 6), stueck('minecraft:candle', 1, 4, 7), stueck('minecraft:emerald', 2, 6, 6),
                                   stueck('minecraft:amethyst_shard', 1, 5, 5), stueck('minecraft:diamond', 1, 2, 2), stueck('minecraft:name_tag', 1, 1, 3), stueck('xenit_staub', 2, 5, 5)])


def erfolge():
    for name, bild, art, krit in (('klippenkante', 'klippengold', 'task', 'kante'), ('leuchtturmwaerter', 'leuchtfeuer', 'task', 'oben'), ('heulen_in_der_nacht', 'minecraft:bell', 'goal', 'entkommen')):
        write(os.path.join(DATA, NS, 'advancement', name + '.json'), {
            'parent': rl('etwas_zieht_dich'),
            'display': {'icon': {'id': rl(bild)}, 'title': {'translate': f'advancements.{NS}.{name}.title'}, 'description': {'translate': f'advancements.{NS}.{name}.description'},
                        'frame': art, 'show_toast': True, 'announce_to_chat': True, 'hidden': False},
            'criteria': {krit: {'trigger': 'minecraft:impossible'}}})


TEXTE = {
    'universe.riftverse.klippenwelt': ('Irische Klippenwelt', 'Irish Cliffs'), 'dimension.riftverse.klippenwelt': ('Irische Klippenwelt', 'Irish Cliffs'),
    **{f'biome.riftverse.klippen_{k}': v for k, v in {
        'hochklippe': ('Hohe Klippen', 'High Cliffs'), 'weideland': ('Weideland', 'Pastures'), 'heckenland': ('Heckenland', 'Hedgerow Country'), 'bachtal': ('Bachtal', 'Brook Valley'),
        'nebelberge': ('Nebelberge', 'Misty Mountains'), 'leuchtturmkap': ('Leuchtturmkap', 'Lighthouse Cape'), 'moenchsinsel': ('Mönchsinsel', 'Monks\' Isle'),
        'felsnadeln': ('Felsnadeln', 'Sea Stacks'), 'meer': ('Klippenmeer', 'Cliff Sea')}.items()},
    **{f'block.riftverse.{k}': v for k, v in {
        'klippenfels': ('Klippenfels', 'Cliff Rock'), 'klippenfels_hell': ('Heller Klippenfels', 'Light Cliff Rock'), 'klippenfels_dunkel': ('Dunkler Klippenfels', 'Dark Cliff Rock'),
        'klippenfels_moos': ('Bemooster Klippenfels', 'Mossy Cliff Rock'), 'trockenmauer': ('Trockenmauer', 'Drystone Wall'), 'bruchstein': ('Bruchsteinmauerwerk', 'Rubble Masonry'),
        'bruchstein_treppe': ('Bruchsteintreppe', 'Rubble Stairs'), 'bruchstein_stufe': ('Bruchsteinstufe', 'Rubble Slab'), 'kalkputz': ('Kalkputz', 'Limewash'), 'reet': ('Reet', 'Thatch'),
        'reet_treppe': ('Reettreppe', 'Thatch Stairs'), 'reet_stufe': ('Reetstufe', 'Thatch Slab'), 'torf': ('Torf', 'Peat'), 'torfstapel': ('Torfstapel', 'Peat Stack'), 'binsen': ('Binsen', 'Rushes'),
        'heidekraut': ('Heidekraut', 'Heather'), 'klippengold': ('Klippengold', 'Cliffgold'), 'schafgarbe': ('Schafgarbe', 'Yarrow'), 'rotklee': ('Rotklee', 'Red Clover'), 'stechginster': ('Stechginster', 'Gorse'),
        'leuchtfeuer': ('Leuchtfeuer', 'Lighthouse Lamp'), 'windrad': ('Windrad', 'Wind Turbine')}.items()},
    'item.riftverse.torfziegel': ('Torfziegel', 'Peat Brick'), 'item.riftverse.ruderboot': ('Ruderboot', 'Rowing Boat'),
    'entity.riftverse.papageitaucher': ('Papageitaucher', 'Puffin'), 'entity.riftverse.klippenrind': ('Klippenrind', 'Cliff Cow'), 'entity.riftverse.hirtenhund': ('Hirtenhund', 'Sheepdog'),
    'entity.riftverse.klippenbewohner': ('Klippenbewohner', 'Cliff Dweller'), 'entity.riftverse.banshee': ('Banshee', 'Banshee'), 'entity.riftverse.ruderboot': ('Ruderboot', 'Rowing Boat'),
    'item.riftverse.papageitaucher_spawn_egg': ('Papageitaucher-Spawn-Ei', 'Puffin Spawn Egg'), 'item.riftverse.klippenrind_spawn_egg': ('Klippenrind-Spawn-Ei', 'Cliff Cow Spawn Egg'),
    'item.riftverse.hirtenhund_spawn_egg': ('Hirtenhund-Spawn-Ei', 'Sheepdog Spawn Egg'), 'item.riftverse.klippenbewohner_spawn_egg': ('Klippenbewohner-Spawn-Ei', 'Cliff Dweller Spawn Egg'),
    'item.riftverse.banshee_spawn_egg': ('Banshee-Spawn-Ei', 'Banshee Spawn Egg'),
    'beruf.riftverse.klippen.hirte': ('Hirte', 'Shepherd'), 'beruf.riftverse.klippen.torfstecher': ('Torfstecher', 'Peat Cutter'), 'beruf.riftverse.klippen.fischer': ('Fischer', 'Fisher'),
    'beruf.riftverse.klippen.weberin': ('Weber', 'Weaver'),
    'halsband.riftverse.welt.klippenwelt': ('Riecht nach Schaf, Salz und Regen. Bleib von der Kante weg.', 'Smells of sheep, salt and rain. Stay away from the edge.'),
    'meldung.riftverse.klippen.boe': ('Eine Böe! Schleichen gibt dir Halt', 'A gust! Sneak to hold your ground'),
    'meldung.riftverse.klippen.banshee': ('Sie hat dich bemerkt. Lauf!', 'She has noticed you. Run!'),
    'meldung.riftverse.klippen.hund': ('Der Hirtenhund folgt dir jetzt und treibt deine Schafe zusammen', 'The sheepdog follows you now and gathers your sheep'),
    'meldung.riftverse.klippen.strom': ('Die Strömung wird zu stark. Dahinter ist nur noch offenes Meer', 'The current is too strong. Beyond lies only open sea'),
    'meldung.riftverse.weite.fehler.klippen': ('Das geht nur in der Irischen Klippenwelt', 'This only works in the Irish Cliffs'),
    'untertitel.riftverse.klippen.brandung': ('Brandung rauscht', 'Surf crashes'), 'untertitel.riftverse.klippen.boe': ('Eine Böe pfeift', 'A gust whistles'),
    'untertitel.riftverse.klippen.banshee': ('Banshee heult', 'Banshee wails'),
    'gui.riftverse.wind': ('Wind', 'Wind'), 'tooltip.riftverse.windrad_kein_platz': ('Der Rotor braucht vor sich 5 × 5 freie Blöcke', 'The rotor needs 5 × 5 free blocks in front of it'),
    'tooltip.riftverse.windrad_zu_tief': ('Hier unten weht kein Wind', 'No wind down here'), 'tooltip.riftverse.windrad_hoehe': ('Je höher, desto mehr. Regen und Sturm bringen Extraschub', 'The higher, the more. Rain and storms add extra'),
    'info.riftverse.torf': ('Liegt in dunklen Flecken in den Mooren der Irischen Klippenwelt, vor allem in Nebelbergen und Bachtälern. Gibt zwei bis vier Torfziegel.', 'Lies in dark patches in the bogs of the Irish Cliffs, mostly in the Misty Mountains and brook valleys. Yields two to four peat bricks.'),
    'info.riftverse.torfziegel': ('Brennt fünfmal so lange wie Kohle: 40 Gegenstände je Ziegel, ein Stapel aus neun zehnmal so viel. Geht auch im Biomasse-Kessel, dort zehnmal so lange wie eine Pflanze.', 'Burns five times as long as coal: 40 items per brick, a stack of nine ten times that. Also works in the biomass boiler, ten times as long as a plant.'),
    'info.riftverse.windrad': ('Strom aus Wind, Tag und Nacht in jeder Welt. Es zählt die Höhe: unter Y 40 nichts, ab Y 220 bis 36 FE/t im Sturm und etwa 13 FE/t bei ruhigem Wetter. Der Rotor braucht vor sich 5 × 5 freie Blöcke.',
        'Power from wind, day and night in every world. Height counts: nothing below Y 40, from Y 220 up to 36 FE/t in a storm and about 13 FE/t in calm weather. The rotor needs 5 × 5 free blocks in front of it.'),
    'info.riftverse.ruderboot': ('Gut anderthalbmal so schnell wie ein gewöhnliches Boot. Die Fischer der Klippenwelt verkaufen es, oder du baust es mit einem Torfziegel zum Abdichten.', 'About one and a half times as fast as an ordinary boat. Fishers in the Irish Cliffs sell it, or you build one with a peat brick for sealing.'),
    'advancements.riftverse.klippenkante.title': ('Nicht hinunterschauen', 'Don\'t Look Down'), 'advancements.riftverse.klippenkante.description': ('Steh an der Kante einer Klippe, die hundert Blöcke ins Meer fällt', 'Stand at the edge of a cliff that drops a hundred blocks into the sea'),
    'advancements.riftverse.leuchtturmwaerter.title': ('Licht über dem Meer', 'Light over the Sea'), 'advancements.riftverse.leuchtturmwaerter.description': ('Steig nachts auf die Galerie eines Leuchtturms', 'Climb to the gallery of a lighthouse at night'),
    'advancements.riftverse.heulen_in_der_nacht.title': ('Ein Heulen in der Nacht', 'A Wail in the Night'), 'advancements.riftverse.heulen_in_der_nacht.description': ('Entkomme einer Banshee, die dich verfolgt', 'Escape a banshee that is hunting you'),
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
    rezepte()
    beute()
    erfolge()
    texte()


if __name__ == '__main__':
    alles()
    print('Klippenwelt: fertig')
