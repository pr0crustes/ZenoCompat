"""Lists the vanilla content a newer Minecraft has and an older one lacks, for a target's converters.

    python -I tools/port/vanilla_diff.py <older client jar> <older server jar> <newer client jar> <newer server jar> <out.json>

The jars are the ones Gradle's NeoForm runtime caches (~/.gradle/caches/neoformruntime/artifacts). Ids come from the
English language file (items, blocks, entity types, effects) and from the data packs inside the
server jars (tags and data pack registry entries). The output maps a registry to the paths only the newer version has.
"""
import io
import json
import sys
import zipfile

# built-in registries; data pack registries (enchantments, biomes...) come from the data packs
LANG = {'item': 'item', 'block': 'block', 'entity': 'entity_type', 'effect': 'mob_effect'}


def lang_ids(client):
    lang = json.loads(zipfile.ZipFile(client).read('assets/minecraft/lang/en_us.json'))
    out = {}
    for key in lang:
        parts = key.split('.')
        if len(parts) == 3 and parts[1] == 'minecraft' and parts[0] in LANG:
            out.setdefault(LANG[parts[0]], set()).add(parts[2])
    out['item'] |= out['block']   # block items; blocks without an item do not matter here
    return out


def data_ids(server):
    outer = zipfile.ZipFile(server)
    inner = [n for n in outer.namelist() if n.startswith('META-INF/versions/') and n.endswith('.jar')]
    jar = zipfile.ZipFile(io.BytesIO(outer.read(inner[0]))) if inner else outer
    out = {}
    for name in jar.namelist():
        if not name.startswith('data/minecraft/') or not name.endswith('.json'):
            continue
        parts = name[len('data/minecraft/'):-len('.json')].split('/')
        if parts[0] in ('advancement', 'recipe', 'loot_table', 'datapacks'):
            continue
        if parts[0] == 'tags':
            n = 3 if parts[1] == 'worldgen' else 2
        else:
            n = 2 if parts[0] == 'worldgen' else 1
        out.setdefault('/'.join(parts[:n]), set()).add('/'.join(parts[n:]))
    return out


def main(old_client, old_server, new_client, new_server, out_path):
    old, new = lang_ids(old_client), lang_ids(new_client)
    old.update(data_ids(old_server))
    for key, values in data_ids(new_server).items():
        new.setdefault(key, set()).update(values)
    diff = {k: sorted(v - old.get(k, set())) for k, v in sorted(new.items())}
    diff = {k: v for k, v in diff.items() if v}
    with open(out_path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(diff, f, indent=1, sort_keys=True)
        f.write('\n')
    print(f'{sum(map(len, diff.values()))} ids in {len(diff)} registries')


if __name__ == '__main__':
    main(*sys.argv[1:6])
