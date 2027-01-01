"""Daten für Meilenstein 14a: Himmel (dimension_type), Weiße Ebene, Leerfaser und Tarnumhang.

    python3 tools/daten/himmel.py     (läuft auch am Ende von generate.py mit)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from generate import ASSETS, DATA, NS, write, rl, tex, block_model, blockstate, variant, loot_self, tag, item_from_block, item_generated, werkbank_shaped  # noqa: E402

DIM = 'weisse_ebene'
# Diese Welten zeichnen ihren Himmel nach dem Himmelsbild ihres Universums (M14-03 bis M14-06)
EIGENER_HIMMEL = ['schrottwelt', 'kristallwelt', 'toxische_welt', 'niedriggravitation', 'zeitdilatation', 'organische_welt', 'hochgravitation', 'leere_welt', 'gezuechtet']


def himmel():
    for name in EIGENER_HIMMEL:
        p = os.path.join(DATA, NS, 'dimension_type', name + '.json')
        with open(p, encoding='utf-8') as fh:
            d = json.load(fh)
        d['effects'] = rl('himmel')
        write(p, d)


def welt():
    write(os.path.join(DATA, NS, 'worldgen', 'biome', 'weisses_nichts.json'), {
        'has_precipitation': False, 'temperature': 0.8, 'downfall': 0.0,
        # keine Musik, kein Umgebungsklang, kein Höhlengeräusch: Die Stille ist der Effekt (M14-08)
        'effects': {'sky_color': 0xFFFFFF, 'fog_color': 0xFFFFFF, 'water_color': 0xF2F6FA, 'water_fog_color': 0xFFFFFF, 'grass_color': 0xF4F4F4, 'foliage_color': 0xF4F4F4},
        'spawners': {k: [] for k in ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature', 'water_creature', 'water_ambient', 'misc')},
        'spawn_costs': {}, 'carvers': {'air': [], 'liquid': []}, 'features': []})
    write(os.path.join(DATA, NS, 'dimension_type', DIM + '.json'), {
        'ultrawarm': False, 'natural': True, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
        'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 1.0,
        'logical_height': 384, 'effects': rl(DIM), 'infiniburn': '#minecraft:infiniburn_overworld',
        'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0, 'fixed_time': 6000})
    write(os.path.join(DATA, NS, 'dimension', DIM + '.json'), {
        'type': rl(DIM), 'generator': {'type': rl('multiverse'), 'universe': DIM,
                                       'biome_source': {'type': rl('universe'), 'universe': DIM, 'biomes': [rl('weisses_nichts')]}}})


def bloecke():
    # Ohne Schattierung und voll hell: Man sieht keine Kante, auch nicht am Rand eines Lochs. Nur die Mitte des Bilds, damit am
    # Horizont keine Nachbarfarben aus dem Texturatlas durchblitzen
    for n in ('leergrund', 'schwarzer_wuerfel'):
        flaeche = lambda f: {'texture': '#t', 'cullface': f, 'uv': [4, 4, 12, 12]}  # noqa: E731
        block_model(n, 'minecraft:block/block', {'t': tex(n), 'particle': tex(n)}, ambientocclusion=False, elements=[
            {'from': [0, 0, 0], 'to': [16, 16, 16], 'shade': False, 'neoforge_data': {'block_light': 15, 'sky_light': 15},
             'faces': {f: flaeche(f) for f in ('north', 'south', 'east', 'west', 'up', 'down')}}])
        blockstate(n, {'': variant(n)})
        item_from_block(n)
    for n in ('leerfaser', 'tarnumhang'):
        item_generated(n)
    loot_self('leergrund')
    write(os.path.join(DATA, NS, 'loot_table', 'blocks', 'schwarzer_wuerfel.json'), {
        'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': rl('schwarzer_wuerfel'), 'conditions': [
                {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [{'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]},
            {'type': 'minecraft:item', 'name': rl('leerfaser'), 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.4}]}]}]}],
        'random_sequence': f'{NS}:blocks/schwarzer_wuerfel'})
    tag('block', 'minecraft:mineable/shovel', ['leergrund'])
    tag('block', 'minecraft:mineable/pickaxe', ['schwarzer_wuerfel'])
    tag('item', 'minecraft:chest_armor', ['tarnumhang'])
    # 27 Blöcke geben im Schnitt knapp elf Fasern: ein Würfel, ein Umhang
    werkbank_shaped('tarnumhang', ['F F', 'FLF', 'FFF'], {'F': 'leerfaser', 'L': 'minecraft:leather_chestplate'}, 'tarnumhang')
    p = os.path.join(ASSETS, 'sounds.json')
    with open(p, encoding='utf-8') as fh:
        klang = json.load(fh)
    klang['weiss.herz'] = {'sounds': [f'minecraft:mob/warden/heartbeat_{i}' for i in range(1, 5)], 'subtitle': 'untertitel.riftverse.weiss.herz'}
    write(p, klang)
    write(os.path.join(DATA, NS, 'advancement', 'etwas_im_nichts.json'), {
        'parent': rl('etwas_zieht_dich'), 'display': {'icon': {'id': rl('leerfaser')}, 'title': {'translate': 'advancements.riftverse.etwas_im_nichts.title'},
            'description': {'translate': 'advancements.riftverse.etwas_im_nichts.description'}, 'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': True},
        'criteria': {'faser': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': rl('leerfaser')}]}}}})


TEXTE = {
    'universe.riftverse.weisse_ebene': ('Weiße Ebene', 'White Plain'), 'dimension.riftverse.weisse_ebene': ('Weiße Ebene', 'White Plain'),
    'biome.riftverse.weisses_nichts': ('Nichts', 'Nothing'),
    'halsband.riftverse.welt.weisse_ebene': ('Ich höre mich nicht. Sag was. Bitte.', 'I cannot hear myself. Say something. Please.'),
    'block.riftverse.leergrund': ('Leergrund', 'Blank Ground'), 'block.riftverse.schwarzer_wuerfel': ('Schwarzer Würfel', 'Black Cube'),
    'item.riftverse.leerfaser': ('Leerfaser', 'Void Fibre'), 'item.riftverse.tarnumhang': ('Tarnumhang', 'Cloak of Absence'),
    'item.riftverse.tarnumhang.info': ('Kreaturen bemerken dich erst aus einem Viertel der Entfernung', 'Creatures only notice you at a quarter of the distance'),
    'untertitel.riftverse.weiss.herz': ('Dein Herz schlägt', 'Your heart beats'),
    'meldung.riftverse.himmel.finsternis': ('Etwas schiebt sich vor die Sonne', 'Something is moving in front of the sun'),
    'meldung.riftverse.himmel.sternschnuppen': ('Heute Nacht fallen die Sterne', 'Tonight the stars are falling'),
    'meldung.riftverse.himmel.finsternis.bald': ('Gleich verschwindet die Sonne. Schau nach oben', 'The sun is about to vanish. Look up'),
    'meldung.riftverse.himmel.sternschnuppen.bald': ('Gleich fallen die Sterne. Schau nach oben', 'The stars are about to fall. Look up'),
    'meldung.riftverse.himmel.info': ('%s: %s Monde, %s Planeten, %s Sternbilder. Sonnenfinsternis in %s Tagen, Sternschnuppennacht in %s Tagen',
        '%s: %s moons, %s planets, %s constellations. Solar eclipse in %s days, meteor shower in %s days'),
    'meldung.riftverse.himmel.fehler.kein_himmel': ('Hier gibt es keinen eigenen Himmel', 'This place has no sky of its own'),
    'meldung.riftverse.himmel.fehler.typ': ('Diesen Universumstyp gibt es nicht', 'There is no such universe type'),
    'meldung.riftverse.himmel.fehler.kein_wuerfel': ('Hier ist kein Würfel', 'There is no cube here'),
    'meldung.riftverse.weiss.wuerfel': ('Da vorne ist etwas', 'There is something ahead'),
    'meldung.riftverse.reise': ('%s (%s)', '%s (%s)'),
    'advancements.riftverse.etwas_im_nichts.title': ('Etwas im Nichts', 'Something in Nothing'),
    'advancements.riftverse.etwas_im_nichts.description': ('Finde in der Weißen Ebene das Einzige, was es dort gibt', 'Find the only thing there is in the White Plain'),
    'info.riftverse.leerfaser': ('Leerfaser steckt in den schwarzen Würfeln der Weißen Ebene, etwa einer pro 2000 × 2000 Blöcke. Wird dein Herzschlag lauter, bist du auf dem richtigen Weg.',
        'Void fibre is found in the black cubes of the White Plain, about one per 2000 × 2000 blocks. If your heartbeat gets louder, you are heading the right way.'),
}


def texte():
    for i, code in enumerate(('de_de', 'en_us')):
        p = os.path.join(ASSETS, 'lang', code + '.json')
        with open(p, encoding='utf-8') as fh:
            data = json.load(fh)
        for k, v in TEXTE.items():
            data[k] = v[i]
        write(p, data)


def alles():
    himmel()
    welt()
    bloecke()
    texte()


if __name__ == '__main__':
    alles()
    print('Himmel und Weiße Ebene: fertig')
