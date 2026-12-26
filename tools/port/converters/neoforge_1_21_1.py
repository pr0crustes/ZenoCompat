"""26.1 -> 1.21.1 resource conversion: item model definitions, block and item models, GeckoLib asset paths, and data
packs (recipes, advancements, loot tables, worldgen, tags, conditions, structure templates).
Ingredients inside a mod's own recipe types are left to zenocompat.RecipeCodecs, which reads both formats."""
import gzip
import io
import json
import math
import os
import re
import shutil
import struct

ITEM_DEF = re.compile(r'^assets/([^/]+)/items/(.+)\.json$')
GECKO = re.compile(r'^assets/([^/]+)/geckolib/(models|animations)/(.+)$')
BIOME = re.compile(r'^data/[^/]+/worldgen/biome/.+\.json$')
DIMENSION_TYPE = re.compile(r'^data/[^/]+/dimension_type/.+\.json$')
TAG = re.compile(r'^data/[^/]+/tags/.+\.json$')
MODEL = re.compile(r'^assets/[^/]+/models/.+\.json$')
DATA = re.compile(r'^data/[^/]+/(.+)\.json$')
STRUCTURE_NBT = re.compile(r'^data/[^/]+/structures?/.+\.nbt$')
ANGLES = (-45.0, -22.5, 0.0, 22.5, 45.0)

# hook set by port.py: a version's own convert(rel, data) -> data for JSON resources, or None
extra = None


def _sibling(name):
    """A helper module next to this file (port.py loads converters by path, so they are not importable by name)."""
    import importlib.util
    spec = importlib.util.spec_from_file_location(f'_port_{name}', os.path.join(os.path.dirname(__file__), name + '.py'))
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def _write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def _models_in(node, out):
    if isinstance(node, dict):
        for k, v in node.items():
            if k == 'model' and isinstance(v, str):
                out.append(v)
            else:
                _models_in(v, out)
    elif isinstance(node, list):
        for v in node:
            _models_in(v, out)
    return out


TINTS = {}   # namespace -> {item id: [tint source JSON]}, written by finish()


def _first_model_node(node):
    """The first node with a `model` string (the model that `_models_in` finds first)."""
    if isinstance(node, dict):
        if isinstance(node.get('model'), str):
            return node
        for v in node.values():
            found = _first_model_node(v)
            if found is not None:
                return found
    elif isinstance(node, list):
        for v in node:
            found = _first_model_node(v)
            if found is not None:
                return found
    return None


def _display_select(node):
    """A 26.1 `minecraft:select` item model on the display context, else None."""
    if isinstance(node, dict) and node.get('type') == 'minecraft:select' and node.get('property') == 'minecraft:display_context':
        return node
    return None


def display_transforms(node, is_flat=lambda model: False, own=None):
    """A 26.1 item model that picks its model by display context (gui, ground, in hand...) as NeoForge's
    `separate_transforms` model: the fallback is the base, each case a perspective. A case that names the item's own
    model file (`own`, `ns:item/name`: the file this model replaces) is given `<name>_flat`, where the converter copies
    it. None for other item models."""
    select = _display_select(node)
    if select is None:
        return None

    def parent(model):
        return {'parent': model + '_flat' if model == own else model}

    cases = {}
    for case in select.get('cases', []):
        refs = _models_in(case.get('model'), [])
        when = case.get('when')
        for context in [when] if isinstance(when, str) else when or []:
            if refs and context not in cases:
                cases[context] = refs[0]
    base = _models_in(select.get('fallback'), [])
    if not base and not cases:
        return None
    result = {'loader': 'neoforge:separate_transforms'}
    if 'gui' in cases and is_flat(cases['gui']):
        result['gui_light'] = 'front'
    result['base'] = parent(base[0] if base else next(iter(cases.values())))
    result['perspectives'] = {context: parent(model) for context, model in cases.items()}
    return result


def ns_name(rel):
    """`ns:item/name` of the item model file `assets/<ns>/models/item/<name>.json` ('' for other files)."""
    m = re.match(r'^assets/([^/]+)/models/item/([^/]+)\.json$', rel)
    return f'{m.group(1)}:item/{m.group(2)}' if m else ''


def using_item(node):
    """A 26.1 `minecraft:condition` item model on `minecraft:using_item` whose two branches are plain models:
    (model while not in use, model while in use), else None. 1.21.1 has the same switch as a model override on the
    `zenocompat:using_item` item property (registered by the library)."""
    if not (isinstance(node, dict) and node.get('type') == 'minecraft:condition' and node.get('property') == 'minecraft:using_item'):
        return None
    off, on = node.get('on_false'), node.get('on_true')
    if all(isinstance(n, dict) and n.get('type') == 'minecraft:model' and isinstance(n.get('model'), str) for n in (off, on)):
        return off['model'], on['model']
    return None


def has_component(node):
    """A 26.1 `minecraft:condition` item model on `minecraft:has_component`: (component id, on_true node, on_false node),
    else None. 1.21.1 has the same switch as a model override on the item property
    `zenocompat:has_component/<namespace>/<path>` (registered by the library for every data component type)."""
    if not (isinstance(node, dict) and node.get('type') == 'minecraft:condition' and node.get('property') == 'minecraft:has_component'
            and isinstance(node.get('component'), str) and node.get('on_true') and node.get('on_false')):
        return None
    component = node['component'] if ':' in node['component'] else 'minecraft:' + node['component']
    return component, node['on_true'], node['on_false']


def _branch_model(node, is_flat, own):
    """One branch of a component condition as a 1.21.1 item model body: a display context select as
    `separate_transforms`, a plain model as a model with that parent, else None."""
    transforms = display_transforms(node, is_flat, own)
    if transforms is not None:
        return transforms
    refs = _models_in(node, [])
    if refs:
        return {'parent': refs[0] + '_flat' if refs[0] == own else refs[0]}
    return None


def has_component_models(node, is_flat=lambda model: False, own=None):
    """The model files of a component condition: (model of the false branch with the override to the true branch,
    model of the true branch), the second one is written as `<own>_on`; None for other item models."""
    cond = has_component(node)
    if cond is None:
        return None
    component, on_true, on_false = cond
    on, off = _branch_model(on_true, is_flat, own), _branch_model(on_false, is_flat, own)
    if on is None or off is None:
        return None
    ns, _, path = component.partition(':')
    off['overrides'] = [{'predicate': {f'zenocompat:has_component/{ns}/{path}': 1}, 'model': (own or '') + '_on'}]
    return off, on


def _definition_of(model_rel, path):
    """The 26.1 item definition file belonging to the item model `assets/<ns>/models/item/<name>.json`, or None."""
    m = re.match(r'^assets/([^/]+)/models/item/([^/]+)\.json$', model_rel)
    if not m:
        return None
    root = path.replace('\\', '/')[:-len(model_rel)]
    definition = f'{root}assets/{m.group(1)}/items/{m.group(2)}.json'
    return definition if os.path.exists(definition) else None


def _model_is_flat(assets_dir, model):
    """True when the model file's parent is the generated flat item model."""
    ns, _, name = model.rpartition(':')
    file = os.path.join(assets_dir, ns or 'minecraft', 'models', name + '.json')
    try:
        parent = json.load(open(file, encoding='utf-8')).get('parent', '')
    except (OSError, ValueError):
        return False
    return parent.split(':')[-1] in ('item/generated', 'item/handheld', 'item/handheld_rod')


def fluid_container(node):
    """A 26.1 `neoforge:fluid_container` item model (buckets) as the 1.21.1 item model with the same loader, else None."""
    if not isinstance(node, dict) or node.get('type') != 'neoforge:fluid_container':
        return None
    model = {'parent': 'neoforge:item/default', 'loader': 'neoforge:fluid_container'}
    for key, value in node.items():
        if key != 'type':
            model[key] = value
    return model


def hex_color(value):
    return int(value.lstrip('#'), 16) if isinstance(value, str) else value


def sound(sound_id):
    return {'sound_id': sound_id}   # a direct sound event: needs no registry entry


def biome(src, rel='a biome'):
    a = src.get('attributes', {})
    if not a and 'sky_color' in src.get('effects', {}):
        return src   # already 1.21.1
    effects = {
        'sky_color': hex_color(a.get('minecraft:visual/sky_color', '#78a7ff')),
        'fog_color': hex_color(a.get('minecraft:visual/fog_color', '#c0d8ff')),
        'water_color': hex_color(src.get('effects', {}).get('water_color', '#3f76e4')),
        'water_fog_color': hex_color(a.get('minecraft:visual/water_fog_color', src.get('effects', {}).get('water_fog_color', '#050533'))),
    }
    for key in ('foliage_color', 'grass_color', 'grass_color_modifier'):
        if key in src.get('effects', {}):
            effects[key] = hex_color(src['effects'][key]) if key != 'grass_color_modifier' else src['effects'][key]
    particles = a.get('minecraft:visual/ambient_particles') or []
    if particles:   # 1.21.1 has one ambient particle per biome: the most frequent
        p = dict(max(particles, key=lambda e: e['probability']))
        if len(particles) > 1:
            REPORT.append(f'{rel}: ambient particles reduced to the most frequent one ({len(particles)} on 26.1, 1 on 1.21.1)')
        options = dict(p['particle'])
        if options['type'] in ('minecraft:dust', 'dust') and isinstance(options.get('color'), int):
            c = options['color']   # an int on 26.1, an RGB vector on 1.21.1
            options['color'] = [((c >> 16) & 255) / 255, ((c >> 8) & 255) / 255, (c & 255) / 255]
        effects['particle'] = {'options': options, 'probability': p['probability']}
    sounds = a.get('minecraft:audio/ambient_sounds', {})
    if 'loop' in sounds:
        effects['ambient_sound'] = sound(sounds['loop'])
    if 'mood' in sounds:
        m = sounds['mood']
        effects['mood_sound'] = {'sound': sound(m['sound']), 'tick_delay': m['tick_delay'],
                                 'block_search_extent': m['block_search_extent'], 'offset': m['offset']}
    if 'additions' in sounds:
        effects['additions_sound'] = {'sound': sound(sounds['additions']['sound']), 'tick_chance': sounds['additions']['tick_chance']}
    music = a.get('minecraft:audio/background_music', {}).get('default')
    if music:
        effects['music'] = {'sound': sound(music['sound']), 'min_delay': music['min_delay'],
                            'max_delay': music['max_delay'], 'replace_current_music': False}
    carvers = src.get('carvers', [])
    return {
        'has_precipitation': src.get('has_precipitation', False),
        'temperature': src['temperature'],
        **({'temperature_modifier': src['temperature_modifier']} if 'temperature_modifier' in src else {}),
        'downfall': src['downfall'],
        'effects': effects,
        'spawners': src.get('spawners', {}),
        'spawn_costs': src.get('spawn_costs', {}),
        'carvers': {'air': carvers} if isinstance(carvers, list) and carvers else (carvers if isinstance(carvers, dict) else {}),
        'features': src.get('features', []),
    }


def dimension_type(src):
    a = src.get('attributes')
    if a is None:
        return src   # already 1.21.1
    bed = a.get('minecraft:gameplay/bed_rule', {})
    return {
        'ultrawarm': a.get('minecraft:gameplay/water_evaporates', False),
        'natural': a.get('minecraft:gameplay/natural', False),
        'piglin_safe': a.get('minecraft:gameplay/piglins_zombify', True) is False,
        'bed_works': bed.get('can_sleep', 'always') != 'never',
        'respawn_anchor_works': a.get('minecraft:gameplay/respawn_anchor_works', False),
        'has_raids': a.get('minecraft:gameplay/can_start_raid', True),
        'has_skylight': src['has_skylight'],
        'has_ceiling': src['has_ceiling'],
        'coordinate_scale': src['coordinate_scale'],
        'ambient_light': src['ambient_light'],
        # 26.1 fixes the clock through timelines; 1.21.1 needs a time: midnight
        **({'fixed_time': 18000} if src.get('has_fixed_time') else {}),
        'logical_height': src['logical_height'],
        'height': src['height'],
        'min_y': src['min_y'],
        'infiniburn': src['infiniburn'],
        'effects': a.get('neoforge:custom_skybox', 'minecraft:overworld'),
        'monster_spawn_light_level': src['monster_spawn_light_level'],
        'monster_spawn_block_light_limit': src['monster_spawn_block_light_limit'],
    }


def model(src, rel='a model'):
    """26.1 block and item models: texture objects, rotation on several axes and free angles do not exist on 1.21.1.
    Texture objects become their sprite (force_translucent becomes NeoForge's render_type). An element rotation 1.21.1
    cannot say becomes the root transform of a part of its own, in NeoForge's composite model."""
    textures = src.get('textures')
    if isinstance(textures, dict):
        for key, value in list(textures.items()):
            if isinstance(value, dict):
                textures[key] = value['sprite']
                if value.get('force_translucent') and 'render_type' not in src:
                    src['render_type'] = 'minecraft:translucent'
    parts = {}   # transform -> the elements it turns; None: the ones 1.21.1 takes as they are
    for element in src.get('elements', []):
        emission = element.get('light_emission')
        if isinstance(emission, int) and emission > 0:
            # an emitting element: NeoForge's per-face light (the quads are lit at least that much)
            for face in element.get('faces', {}).values():
                data = face.setdefault('neoforge_data', {})
                data.setdefault('block_light', emission)
                data.setdefault('sky_light', emission)
        transform = None
        r = element.get('rotation')
        if isinstance(r, dict):
            angles = {r['axis']: r['angle']} if 'axis' in r else {a: r.get(a, 0) for a in 'xyz'}
            turned = [a for a in 'xyz' if angles.get(a, 0)]
            if len(turned) <= 1 and all(angles[a] in ANGLES for a in turned):
                if 'axis' not in r:
                    axis = turned[0] if turned else 'y'
                    element['rotation'] = {'origin': r.get('origin', [8, 8, 8]), 'axis': axis,
                                           'angle': float(angles.get(axis, 0)),
                                           **({'rescale': r['rescale']} if 'rescale' in r else {})}
            else:
                transform = json.dumps(_element_transform(angles, r.get('origin', [8, 8, 8]), r.get('rescale', False)))
                # a rotation of nothing: without one 1.21.1 re-squares a turned face to its bounding box
                element['rotation'] = {'origin': [8, 8, 8], 'axis': 'y', 'angle': 0.0}
        parts.setdefault(transform, []).append(element)
    if set(parts) - {None}:
        if 'loader' in src:
            REPORT.append(f'{rel}: element rotations dropped, the model has its own loader')
            return src
        children = {}
        for i, (transform, elements) in enumerate(parts.items()):
            child = {'textures': dict(src.get('textures', {})), 'elements': elements}
            for key in ('render_type', 'ambientocclusion'):
                if key in src:
                    child[key] = src[key]
            if transform is not None:
                child['transform'] = json.loads(transform)
            children[f'part{i}'] = child
        del src['elements']
        src['loader'] = 'neoforge:composite'
        src['children'] = children
    return src


def _element_transform(angles, origin, rescale):
    """NeoForge's root transform for an element rotation of 26.1: about origin, x first, then y, then z."""
    x, y, z = (math.radians(angles.get(a, 0)) / 2 for a in 'xyz')

    def mul(a, b):
        ax, ay, az, aw = a
        bx, by, bz, bw = b
        return (aw * bx + ax * bw + ay * bz - az * by, aw * by - ax * bz + ay * bw + az * bx,
                aw * bz + ax * by - ay * bx + az * bw, aw * bw - ax * bx - ay * by - az * bz)

    q = mul((0, 0, math.sin(z), math.cos(z)), mul((0, math.sin(y), 0, math.cos(y)), (math.sin(x), 0, 0, math.cos(x))))
    transform = {'origin': [round(v / 16, 6) for v in origin], 'rotation': [round(v, 7) for v in q]}
    if rescale:
        # 26.1 stretches each axis so that its largest component keeps its length
        qx, qy, qz, qw = q
        columns = ((1 - 2 * (qy * qy + qz * qz), 2 * (qx * qy + qz * qw), 2 * (qx * qz - qy * qw)),
                   (2 * (qx * qy - qz * qw), 1 - 2 * (qx * qx + qz * qz), 2 * (qy * qz + qx * qw)),
                   (2 * (qx * qz + qy * qw), 2 * (qy * qz - qx * qw), 1 - 2 * (qx * qx + qy * qy)))
        transform['scale'] = [round(1 / max(abs(v) for v in column), 6) for column in columns]
    return transform


def tag(src, registry=None):
    """Entries outside the minecraft namespace become optional: a port builds only some of a mod's content, and one
    missing entry would drop the whole tag on load. So do vanilla entries that 1.21.1 lacks (registry: the tag's
    registry, e.g. `item` or `worldgen/biome`)."""
    def optional(entry):
        if isinstance(entry, str):
            ref = entry.lstrip('#')
            if ':' in ref and not ref.startswith('minecraft:') or registry and absent(registry, entry):
                return {'id': entry, 'required': False}
        return entry
    if isinstance(src.get('values'), list):
        src['values'] = [optional(e) for e in src['values']]
    return src



# ---------------------------------------------------------------- data packs

# Registries 26.1 reads from data packs that 1.21.1 does not (or keeps built in): their files and tags are dropped.
DROPPED_REGISTRIES = {
    'timeline', 'world_clock', 'dialog', 'test_environment', 'test_instance', 'trade_set', 'villager_trade',
    'trial_spawner', 'cat_variant', 'cat_sound_variant', 'chicken_variant', 'chicken_sound_variant', 'cow_variant',
    'cow_sound_variant', 'frog_variant', 'pig_variant', 'pig_sound_variant', 'wolf_sound_variant',
    'zombie_nautilus_variant', 'instrument',
}
# Vanilla ids renamed since 1.21.1
RENAMED_IDS = {'minecraft:iron_chain': 'minecraft:chain'}
# Vanilla content 26.1 has and 1.21.1 lacks, by registry (written by tools/port/vanilla_diff.py)
ABSENT_FILE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'neoforge_1_21_1_absent.json')
_absent = None
# what the conversion dropped or approximated, printed by finish()
REPORT = []


def absent(registry, ref):
    """Whether a vanilla id (or #tag) of a registry does not exist on 1.21.1."""
    global _absent
    if _absent is None:
        with open(ABSENT_FILE, encoding='utf-8') as f:
            _absent = {k: set(v) for k, v in json.load(f).items()}
    if not isinstance(ref, str):
        return False
    is_tag = ref.startswith('#')
    ref = ref.lstrip('#')
    if not ref.startswith('minecraft:'):
        return False
    return ref[len('minecraft:'):] in _absent.get(('tags/' if is_tag else '') + registry, ())
VANILLA_RECIPES = {
    'minecraft:crafting_shaped', 'minecraft:crafting_shapeless', 'minecraft:smelting', 'minecraft:blasting',
    'minecraft:smoking', 'minecraft:campfire_cooking', 'minecraft:stonecutting', 'minecraft:smithing_transform',
    'minecraft:smithing_trim',
}
TEXT_COMPONENTS = ('minecraft:item_name', 'minecraft:custom_name')
# Data components 26.1 has and 1.21.1 lacks (net.minecraft.core.component.DataComponents of both versions)
NEW_COMPONENTS = {'minecraft:' + c for c in (
    'additional_trade_cost attack_range axolotl/variant blocks_attacks break_sound cat/collar cat/sound_variant '
    'cat/variant chicken/sound_variant chicken/variant consumable cow/sound_variant cow/variant damage_resistant '
    'damage_type death_protection dye enchantable equippable fox/variant frog/variant glider horse/variant item_model '
    'kinetic_weapon llama/variant minimum_attack_charge mooshroom/variant painting/variant parrot/variant '
    'piercing_weapon pig/sound_variant pig/variant potion_duration_scale provides_banner_patterns '
    'provides_trim_material rabbit/variant repairable salmon/size sheep/color shulker/color swing_animation '
    'tooltip_display tooltip_style tropical_fish/base_color tropical_fish/pattern tropical_fish/pattern_color '
    'use_cooldown use_effects use_remainder villager/variant weapon wolf/collar wolf/sound_variant wolf/variant '
    'zombie_nautilus/variant').split()}
# NeoForge ingredient types whose fields hold ingredients
NESTED_INGREDIENTS = {'neoforge:compound': ('children', 'ingredients'), 'neoforge:difference': ('base', 'subtracted'),
                      'neoforge:intersection': ('children',)}
# 1.21.1 accepts a block state's surface only through the initial density: above this value a cell is solid
SURFACE_THRESHOLD = 0.390625


def data_file(rel, data):
    """A 26.1 data pack JSON file as 1.21.1 reads it, or None to drop it."""
    parts = DATA.match(rel).group(1).split('/')
    registry = parts[0] if parts[0] != 'worldgen' else '/'.join(parts[:2])
    if parts[0] == 'tags':
        tag_registry = '/'.join(parts[1:3]) if parts[1] == 'worldgen' else parts[1]
        return None if tag_registry in DROPPED_REGISTRIES else tag(renamed(data), tag_registry)
    if registry in DROPPED_REGISTRIES:
        return None
    data = renamed(data)
    data = custom_ingredients(data)
    data = conditions(data)
    data = components_in(data)
    if registry == 'recipe':
        data = recipe(data)
        missing = vanilla_items_absent(data)
        if missing:
            REPORT.append(f'{rel}: dropped, uses {", ".join(missing)}')
            return None
    elif registry == 'advancement':
        data = advancement(data)
    elif registry == 'loot_table':
        data = loot_table(rel, data)
    elif registry == 'worldgen/biome':
        data = biome_content(rel, biome(data, rel))
    elif registry == 'dimension_type':
        data = dimension_type(data)
    elif registry == 'worldgen/configured_feature':
        data = configured_feature(rel, data)
    elif registry == 'worldgen/noise_settings':
        data = noise_settings(data)
    return data


def _map(node, fn):
    """Applies fn to every object and list of a JSON tree, children first."""
    if isinstance(node, dict):
        return fn({k: _map(v, fn) for k, v in node.items()})
    if isinstance(node, list):
        return fn([_map(v, fn) for v in node])
    return fn(node)


def renamed(data):
    def rename(node):
        if isinstance(node, str):
            ref = node[1:] if node.startswith('#') else node
            if ref in RENAMED_IDS:
                return node.replace(ref, RENAMED_IDS[ref])
        return node
    return _map(data, rename)


def ingredient(node):
    """A vanilla 26.1 ingredient (an id, a #tag or a list of ids) in the 1.21.1 object form."""
    if isinstance(node, str):
        return {'tag': node[1:]} if node.startswith('#') else {'item': node}
    if isinstance(node, list):
        return [ingredient(e) for e in node]
    return node


def component_predicate(patch):
    """26.1 components ingredients match a component patch; 1.21.1 matches a component predicate, which cannot
    require a component to be absent: `!` entries are dropped."""
    if not isinstance(patch, dict):
        return patch
    return {k: v for k, v in patch.items() if not k.startswith('!')}


def custom_ingredients(data):
    """NeoForge custom ingredients and fluid ingredients name their type with `neoforge:ingredient_type` on 26.1 and
    `type` on 1.21.1; ingredients nested in NeoForge's own types become objects."""
    def fix(node):
        if not isinstance(node, dict) or 'neoforge:ingredient_type' not in node or 'type' in node:
            return node
        kind = node['neoforge:ingredient_type']
        if kind == 'neoforge:custom_display':   # 1.21.1 has no custom display: the ingredient without it
            return ingredient(node['base'])
        out = {'type': kind}
        for key, value in node.items():
            if key == 'neoforge:ingredient_type':
                continue
            if key in NESTED_INGREDIENTS.get(kind, ()):
                value = ingredient(value)
            elif key == 'components' and kind == 'neoforge:components':
                value = component_predicate(value)
            out[key] = value
        return out
    return _map(data, fix)


def condition(c):
    if not isinstance(c, dict):
        return c
    kind = c.get('type')
    if kind == 'neoforge:always':
        return {'type': 'neoforge:true'}
    if kind == 'neoforge:never':
        return {'type': 'neoforge:false'}
    if kind == 'neoforge:registered' and c.get('registry', 'minecraft:item') in ('item', 'minecraft:item'):
        return {'type': 'neoforge:item_exists', 'item': c['value']}
    if kind == 'neoforge:tag_empty' and c.get('registry', 'minecraft:item') in ('item', 'minecraft:item'):
        return {'type': 'neoforge:tag_empty', 'tag': c['tag']}
    if kind == 'neoforge:not':
        return {**c, 'value': condition(c['value'])}
    if kind in ('neoforge:and', 'neoforge:or'):
        return {**c, 'values': [condition(v) for v in c['values']]}
    return c


def conditions(data):
    """NeoForge load conditions: `always`/`never` are `true`/`false` on 1.21.1, an item `registered` is `item_exists`.
    Conditions on other registries have no 1.21.1 form and stay as they are (the file then fails to load)."""
    if isinstance(data, dict) and isinstance(data.get('neoforge:conditions'), list):
        data['neoforge:conditions'] = [condition(c) for c in data['neoforge:conditions']]
    return data


def text_json(value):
    """1.21.1 item name components hold text as a JSON string; 26.1 holds the text component itself."""
    return value if isinstance(value, str) and value[:1] in ('{', '[', '"') else json.dumps(value)


def components(patch):
    """Item components in the 1.21.1 shape. Components 1.21.1 lacks are dropped, except the ones it expresses
    another way: hidden tooltips and fire resistance."""
    out = {}
    for key, value in patch.items():
        if key == 'minecraft:tooltip_display' and isinstance(value, dict):
            if value.get('hide_tooltip'):
                out['minecraft:hide_tooltip'] = {}
            elif value.get('hidden_components'):
                out['minecraft:hide_additional_tooltip'] = {}
            continue
        if key == 'minecraft:damage_resistant' and isinstance(value, dict) and value.get('types') == '#minecraft:is_fire':
            out['minecraft:fire_resistant'] = {}
            continue
        if key.lstrip('!') in NEW_COMPONENTS:
            REPORT.append(f'dropped item component {key} (1.21.1 has none)')
            continue
        if key == 'minecraft:custom_model_data' and isinstance(value, dict):
            # 1.21.1 keeps one int: the first float, else the first colour (code that reads getColor(0) on 26.1
            # reads value() on 1.21.1), else nothing
            floats = value.get('floats') or []
            colors = value.get('colors') or []
            if floats:
                out[key] = int(floats[0])
            elif colors and isinstance(colors[0], int):
                out[key] = colors[0]
            continue
        if key in TEXT_COMPONENTS:
            value = text_json(value)
        elif key == 'minecraft:lore' and isinstance(value, list):
            value = [text_json(v) for v in value]
        out[key] = value
    return out


def components_in(data):
    def fix(node):
        if isinstance(node, dict) and isinstance(node.get('components'), dict) \
                and all(':' in k for k in node['components']):
            node['components'] = components(node['components'])
        return node
    return _map(data, fix)


def vanilla_items_absent(data):
    """The vanilla items and item tags a recipe names that 1.21.1 lacks."""
    out = []
    def visit(node):
        if isinstance(node, dict):
            for key, value in node.items():
                if key in ('item', 'id', 'items') and isinstance(value, str) and absent('item', value):
                    out.append(value)
                elif key == 'tag' and isinstance(value, str) and absent('item', '#' + value):
                    out.append('#' + value)
                else:
                    visit(value)
        elif isinstance(node, list):
            for value in node:
                visit(value)
    visit(data)
    return sorted(set(out))


def loot_table(rel, data):
    """Item and tag entries naming vanilla content 1.21.1 lacks are removed (the pool keeps the others)."""
    def keep(entry):
        if not isinstance(entry, dict):
            return True
        kind = entry.get('type')
        if kind == 'minecraft:item' and absent('item', entry.get('name')) \
                or kind == 'minecraft:tag' and absent('item', '#' + str(entry.get('name'))):
            REPORT.append(f'{rel}: removed loot entry {entry.get("name")}')
            return False
        if isinstance(entry.get('children'), list):
            entry['children'] = [c for c in entry['children'] if keep(c)]
        return True
    for pool in data.get('pools', []):
        if isinstance(pool.get('entries'), list):
            pool['entries'] = [e for e in pool['entries'] if keep(e)]
    return data


def biome_content(rel, data):
    """Placed features and spawns of vanilla content 1.21.1 lacks are left out."""
    for i, step in enumerate(data.get('features', [])):
        if isinstance(step, list):
            kept = [f for f in step if not absent('worldgen/placed_feature', f)]
            if len(kept) != len(step):
                REPORT.append(f'{rel}: removed features {sorted(set(step) - set(kept))}')
            data['features'][i] = kept
    for group, spawns in data.get('spawners', {}).items():
        if isinstance(spawns, list):
            kept = [e for e in spawns if not absent('entity_type', e.get('type'))]
            if len(kept) != len(spawns):
                REPORT.append(f'{rel}: removed {group} spawns of entities 1.21.1 lacks')
            data['spawners'][group] = kept
    return data


def item_stack(node):
    """26.1 item stack templates may be a bare id; 1.21.1 stacks are objects."""
    return {'id': node} if isinstance(node, str) else node


def recipe(data):
    if data.get('type') not in VANILLA_RECIPES:
        return data
    if isinstance(data.get('key'), dict):
        data['key'] = {k: ingredient(v) for k, v in data['key'].items()}
    for key in ('ingredient', 'template', 'base', 'addition'):
        if key in data:
            data[key] = ingredient(data[key])
    if isinstance(data.get('ingredients'), list):
        data['ingredients'] = [ingredient(v) for v in data['ingredients']]
    if 'result' in data:
        data['result'] = item_stack(data['result'])
    return data


def advancement(data):
    display = data.get('display')
    if isinstance(display, dict):
        if 'icon' in display:
            display['icon'] = item_stack(display['icon'])
        background = display.get('background')
        if isinstance(background, str) and not background.endswith('.png'):
            ns, _, path = background.rpartition(':')   # 26.1 names the texture, 1.21.1 its file
            display['background'] = f'{ns or "minecraft"}:textures/{path}.png'
    return data


def _provider_then(provider):
    """The block a 26.1 rule based provider places in the usual case: its first rule's, else its fallback."""
    if isinstance(provider, dict) and provider.get('type') == 'minecraft:rule_based_state_provider':
        rules = provider.get('rules') or []
        return rules[0]['then'] if rules else provider.get('fallback')
    return provider


# 26.1 feature types 1.21.1 lacks, and the library's (zenocompat.worldgen) that take their config unchanged.
LIBRARY_FEATURES = {'minecraft:block_blob': 'zenocompat:block_blob', 'minecraft:spike': 'zenocompat:spike',
                    'minecraft:fallen_tree': 'zenocompat:fallen_tree'}


def configured_feature(rel, data):
    """Features 26.1 added or reshaped. `block_blob`, `spike` and `fallen_tree` become the library's features of the
    same name (the config is the same, see zenocompat.worldgen)."""
    kind, config = data.get('type'), data.get('config', {})
    if kind in LIBRARY_FEATURES:
        return {'type': LIBRARY_FEATURES[kind], 'config': config}
    if kind == 'minecraft:simple_block':
        config.pop('schedule_tick', None)
    if kind == 'minecraft:disk':
        # 1.21.1 disks take a rule based provider (not a registered provider type): fallback and rules
        provider = config.get('state_provider')
        if isinstance(provider, dict) and provider.get('type') == 'minecraft:rule_based_state_provider':
            config['state_provider'] = {'fallback': provider.get('fallback') or _provider_then(provider),
                                        'rules': provider.get('rules', [])}
        elif isinstance(provider, dict) and 'type' in provider:
            config['state_provider'] = {'fallback': provider, 'rules': []}
    if kind == 'minecraft:tree' and 'below_trunk_provider' in config:
        below = config.pop('below_trunk_provider')
        rule_based = isinstance(below, dict) and below.get('type') == 'minecraft:rule_based_state_provider'
        # 1.21.1 replaces the block under the trunk unless it is already dirt; force_dirt replaces it always
        config['dirt_provider'] = _provider_then(below)
        config['force_dirt'] = not rule_based
    return data


def noise_settings(data):
    """26.1 routers give the preliminary surface level as a height (`find_top_surface` searches a density for it);
    1.21.1 gives a density and searches it for the first cell above SURFACE_THRESHOLD."""
    router = data.get('noise_router', {})
    if 'preliminary_surface_level' not in router:
        return data
    level = router.pop('preliminary_surface_level')
    if isinstance(level, dict) and level.get('type') == 'minecraft:find_top_surface':
        density = {'type': 'minecraft:add', 'argument1': SURFACE_THRESHOLD, 'argument2': level['density']}
    else:   # a height: the density height - y + threshold is above the threshold below that height
        low = data['noise']['min_y']
        high = low + data['noise']['height']
        gradient = {'type': 'minecraft:y_clamped_gradient', 'from_y': low, 'to_y': high,
                    'from_value': SURFACE_THRESHOLD - low, 'to_value': SURFACE_THRESHOLD - high}
        density = {'type': 'minecraft:add', 'argument1': level, 'argument2': gradient}
    router['initial_density_without_jaggedness'] = density
    return data


# ---------------------------------------------------------------- structure templates (NBT)

DATA_VERSION = 3955   # Minecraft 1.21.1. 1.21.1 runs no data fixers on a template from a newer version.
END, BYTE, SHORT, INT, LONG, FLOAT, DOUBLE, BYTE_ARRAY, STRING, LIST, COMPOUND, INT_ARRAY, LONG_ARRAY = range(13)


class Tag:
    """An NBT value with its type: compounds are dicts of Tags, lists are (element type, [Tags])."""
    __slots__ = ('type', 'value')

    def __init__(self, type, value):
        self.type, self.value = type, value

    def __eq__(self, other):
        return isinstance(other, Tag) and (self.type, self.value) == (other.type, other.value)

    def __repr__(self):
        return f'Tag({self.type}, {self.value!r})'


_SCALARS = {BYTE: '>b', SHORT: '>h', INT: '>i', LONG: '>q', FLOAT: '>f', DOUBLE: '>d'}


def _read(f, kind):
    if kind in _SCALARS:
        fmt = _SCALARS[kind]
        return struct.unpack(fmt, f.read(struct.calcsize(fmt)))[0]
    if kind == STRING:
        n = struct.unpack('>H', f.read(2))[0]
        return f.read(n).decode('utf-8', 'surrogatepass')   # modified UTF-8 is close enough for ids and text
    if kind in (BYTE_ARRAY, INT_ARRAY, LONG_ARRAY):
        n = struct.unpack('>i', f.read(4))[0]
        fmt = {BYTE_ARRAY: 'b', INT_ARRAY: 'i', LONG_ARRAY: 'q'}[kind]
        return list(struct.unpack(f'>{n}{fmt}', f.read(n * struct.calcsize(fmt))))
    if kind == LIST:
        element, n = struct.unpack('>bi', f.read(5))
        return element, [Tag(element, _read(f, element)) for _ in range(n)]
    if kind == COMPOUND:
        out = {}
        while True:
            child = f.read(1)[0]
            if child == END:
                return out
            name = _read(f, STRING)
            out[name] = Tag(child, _read(f, child))
    raise ValueError(f'bad NBT tag type {kind}')


def _write(f, kind, value):
    if kind in _SCALARS:
        f.write(struct.pack(_SCALARS[kind], value))
    elif kind == STRING:
        b = value.encode('utf-8', 'surrogatepass')
        f.write(struct.pack('>H', len(b)) + b)
    elif kind in (BYTE_ARRAY, INT_ARRAY, LONG_ARRAY):
        fmt = {BYTE_ARRAY: 'b', INT_ARRAY: 'i', LONG_ARRAY: 'q'}[kind]
        f.write(struct.pack(f'>i{len(value)}{fmt}', len(value), *value))
    elif kind == LIST:
        element, items = value
        f.write(struct.pack('>bi', element, len(items)))
        for item in items:
            _write(f, element, item.value)
    elif kind == COMPOUND:
        for name, child in value.items():
            f.write(bytes([child.type]))
            _write(f, STRING, name)
            _write(f, child.type, child.value)
        f.write(bytes([END]))
    else:
        raise ValueError(f'bad NBT tag type {kind}')


def read_nbt(raw):
    """The root compound of an NBT file (gzipped or not), as (name, {name: Tag})."""
    if raw[:2] == b'\x1f\x8b':
        raw = gzip.decompress(raw)
    f = io.BytesIO(raw)
    if f.read(1)[0] != COMPOUND:
        raise ValueError('NBT root is not a compound')
    return _read(f, STRING), _read(f, COMPOUND)


def write_nbt(name, root):
    f = io.BytesIO()
    f.write(bytes([COMPOUND]))
    _write(f, STRING, name)
    _write(f, COMPOUND, root)
    return gzip.compress(f.getvalue(), mtime=0)


def nbt_to_json(tag):
    """An NBT text component (26.1 stores text as NBT) as the JSON value 1.21.1 parses."""
    if tag.type == COMPOUND:
        if list(tag.value) == ['']:   # an element of a list of mixed types, wrapped in a compound
            return nbt_to_json(tag.value[''])
        return {k: nbt_to_json(v) for k, v in tag.value.items()}
    if tag.type == LIST:
        return [nbt_to_json(v) for v in tag.value[1]]
    if tag.type == BYTE and tag.value in (0, 1):
        return bool(tag.value)
    return tag.value


def text_tag(tag):
    """26.1 keeps text components as NBT (a plain string is literal text); 1.21.1 keeps them as a JSON string."""
    if tag.type == STRING and tag.value[:1] in ('{', '[', '"'):
        return tag   # already JSON
    return Tag(STRING, json.dumps(nbt_to_json(tag), separators=(',', ':')))


EQUIPMENT_HANDS = ('mainhand', 'offhand')
EQUIPMENT_ARMOR = ('feet', 'legs', 'chest', 'head')


def entity_nbt(nbt):
    """Entity data saved by 26.1: one `equipment` compound, where 1.21.1 has hand, armor and body item lists."""
    eq = nbt.pop('equipment', None)
    if eq is not None:
        slots = eq.value
        nbt['HandItems'] = Tag(LIST, (COMPOUND, [slots.get(s, Tag(COMPOUND, {})) for s in EQUIPMENT_HANDS]))
        nbt['ArmorItems'] = Tag(LIST, (COMPOUND, [slots.get(s, Tag(COMPOUND, {})) for s in EQUIPMENT_ARMOR]))
        if 'body' in slots:
            nbt['body_armor_item'] = slots['body']
    if 'CustomName' in nbt:
        nbt['CustomName'] = text_tag(nbt['CustomName'])
    for key in ('Passengers',):
        if key in nbt and nbt[key].type == LIST:
            for p in nbt[key].value[1]:
                entity_nbt(p.value)
    return nbt


def block_entity_nbt(nbt):
    if 'CustomName' in nbt:
        nbt['CustomName'] = text_tag(nbt['CustomName'])
    for side in ('front_text', 'back_text'):   # signs
        text = nbt.get(side)
        if text is not None and 'messages' in text.value:
            element, lines = text.value['messages'].value
            text.value['messages'] = Tag(LIST, (STRING, [text_tag(line) for line in lines]))
    return nbt


def structure_template(raw):
    """A 26.1 structure template for 1.21.1: renamed blocks, entity equipment and text in the 1.21.1 shape, and
    DataVersion 1.21.1 (it would skip the data fixers anyway). Blocks 1.21.1 does not have load as air."""
    name, root = read_nbt(raw)
    palettes = []
    if 'palette' in root:
        palettes.append(root['palette'].value[1])
    if 'palettes' in root:
        palettes.extend(p.value[1] for p in root['palettes'].value[1])
    for palette in palettes:
        for state in palette:
            block = state.value.get('Name')
            if block is not None and block.value in RENAMED_IDS:
                state.value['Name'] = Tag(STRING, RENAMED_IDS[block.value])
    for block in root.get('blocks', Tag(LIST, (COMPOUND, []))).value[1]:
        if 'nbt' in block.value:
            block_entity_nbt(block.value['nbt'].value)
    for entity in root.get('entities', Tag(LIST, (COMPOUND, []))).value[1]:
        if 'nbt' in entity.value:
            entity_nbt(entity.value['nbt'].value)
    root['DataVersion'] = Tag(INT, DATA_VERSION)
    return write_nbt(name, root)


def template_blocks(raw):
    """The block ids a structure template's palettes name: what a port must check exists on the older version."""
    _, root = read_nbt(raw)
    out = set()
    for key in ('palette', 'palettes'):
        if key in root:
            stack = [root[key]]
            while stack:
                t = stack.pop()
                if t.type == LIST:
                    stack.extend(t.value[1])
                elif t.type == COMPOUND and 'Name' in t.value:
                    out.add(t.value['Name'].value)
    return out


def copy_resource(rel, path, out):
    m = ITEM_DEF.match(rel)
    if m:
        # 1.21.1 has no item model definitions (1.21.4+): the item model points at the definition's model
        ns, name = m.groups()
        own = os.path.join(os.path.dirname(path), '..', 'models', 'item', name + '.json')
        definition = json.load(open(path, encoding='utf-8'))
        container = fluid_container(definition.get('model'))
        if container is not None:
            _write_json(os.path.join(out, f'assets/{ns}/models/item/{name}.json'), container)
            return
        first = _first_model_node(definition.get('model'))
        if first is not None and first.get('tints'):
            TINTS.setdefault(ns, {})[f'{ns}:{name}'] = first['tints']
        assets_dir = os.path.dirname(os.path.dirname(os.path.dirname(path)))
        in_use = using_item(definition.get('model'))
        if in_use is not None and not os.path.exists(own):
            _write_json(os.path.join(out, f'assets/{ns}/models/item/{name}.json'),
                        {'parent': in_use[0], 'overrides': [{'predicate': {'zenocompat:using_item': 1}, 'model': in_use[1]}]})
            return
        flat = lambda model: _model_is_flat(assets_dir, model)
        conditional = has_component_models(definition.get('model'), flat, f'{ns}:item/{name}')
        if conditional is not None:
            _write_json(os.path.join(out, f'assets/{ns}/models/item/{name}.json'), conditional[0])
            _write_json(os.path.join(out, f'assets/{ns}/models/item/{name}_on.json'), conditional[1])
            return
        transforms = display_transforms(definition.get('model'), flat, f'{ns}:item/{name}')
        if transforms is not None:
            _write_json(os.path.join(out, f'assets/{ns}/models/item/{name}.json'), transforms)
            return
        refs = _models_in(definition, [])
        if refs and not os.path.exists(own) and refs[0] != f'{ns}:item/{name}':
            _write_json(os.path.join(out, f'assets/{ns}/models/item/{name}.json'), {'parent': refs[0]})
        return
    m = GECKO.match(rel)
    if m:
        ns, kind, rest = m.groups()   # GeckoLib 4 reads geo/ and animations/
        rel = f'assets/{ns}/{"geo" if kind == "models" else "animations"}/{rest}'
    dst = os.path.join(out, rel)
    if STRUCTURE_NBT.match(rel):
        with open(path, 'rb') as f:
            raw = f.read()
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        with open(dst, 'wb') as f:
            f.write(structure_template(raw))
        return
    if MODEL.match(rel):
        definition = _definition_of(rel, path)
        node = json.load(open(definition, encoding='utf-8')).get('model') if definition else None
        select = _display_select(node)
        cond = has_component(node)
        if cond is not None and (_display_select(cond[1]) or _display_select(cond[2])):
            select = node   # the definition's branches are written under the item's name (see above)
        if select is not None:
            # The definition's display context models are written under this name (see above). The file itself is kept
            # as <name>_flat when the definition uses it, else dropped.
            ns, name = re.match(r'^assets/([^/]+)/models/item/([^/]+)\.json$', rel).groups()
            if f'{ns}:item/{name}' not in _models_in(select, []):
                return
            rel = rel[:-len('.json')] + '_flat.json'
            dst = os.path.join(out, rel)
    if rel.endswith('.json') and (DATA.match(rel) or MODEL.match(rel) or extra):
        data = json.load(open(path, encoding='utf-8'))
        if MODEL.match(rel):
            data = model(data, rel)
            definition = _definition_of(rel, path)
            in_use = using_item(json.load(open(definition, encoding='utf-8')).get('model')) if definition else None
            if in_use is not None and in_use[0] == f'{ns_name(rel)}':
                data['overrides'] = [{'predicate': {'zenocompat:using_item': 1}, 'model': in_use[1]}]
        elif DATA.match(rel):
            data = data_file(rel, data)
        if data is not None and extra:
            data = extra(rel, data)
        if data is not None:
            _write_json(dst, data)
        return
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copyfile(path, dst)


def finish(src_res, out, scope):
    """Writes the item tint lists and block model render types, and prints what the data conversion dropped or
    approximated."""
    for ns, items in TINTS.items():
        _write_json(os.path.join(out, f'assets/{ns}/zenocompat/item_tints.json'), items)
    TINTS.clear()
    render_types = _sibling('render_types')
    jar = render_types.vanilla_resources_jar()
    if jar is None:
        print('neoforge-1.21.1 render types: no vanilla resources jar (build this library once); models drawn only '
              'with vanilla textures are left solid')
    counts = render_types.apply(out, jar)
    if counts:
        print('neoforge-1.21.1 render types: ' + ', '.join(f'{n} {k}' for k, n in sorted(counts.items())))
    if REPORT:
        lines = {}
        for line in REPORT:
            lines[line] = lines.get(line, 0) + 1
        print(f'neoforge-1.21.1 data conversion: {len(REPORT)} changes that lose content:')
        for line, count in lines.items():
            print('  ' + line + (f' ({count} times)' if count > 1 else ''))
        REPORT.clear()
