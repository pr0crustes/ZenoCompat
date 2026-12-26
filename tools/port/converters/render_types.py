"""Block model render types for 1.21.1.

26.1 picks a block quad's chunk layer from its sprite: a texel with alpha 0 makes the region cutout, one with alpha
between 1 and 254 makes it translucent, otherwise it is solid. 1.21.1 renders every block solid unless the block or
its model names a render type. This pass reads the textures each block model's faces use (through its parents, the
mod's own and vanilla's) and writes NeoForge's `render_type` into the models that need one.
"""
import glob
import json
import os
import struct
import zipfile
import zlib

SOLID, CUTOUT, TRANSLUCENT = 0, 1, 2
NAMES = {SOLID: 'minecraft:solid', CUTOUT: 'minecraft:cutout', TRANSLUCENT: 'minecraft:translucent'}
DEFAULT_UV = {  # face -> element coordinate axes giving its default UV (u axis, v axis, v flipped)
    'down': (0, 2), 'up': (0, 2), 'north': (0, 1), 'south': (0, 1), 'west': (2, 1), 'east': (2, 1),
}


# --- PNG ------------------------------------------------------------------------------------------------------------

def _paeth(a, b, c):
    p = a + b - c
    pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
    return a if pa <= pb and pa <= pc else (b if pb <= pc else c)


def read_alpha(raw):
    """(width, height, alpha rows) of an 8-bit, non-interlaced PNG; None if the format is not handled."""
    if raw[:8] != b'\x89PNG\r\n\x1a\n':
        return None
    pos, idat, trns = 8, [], None
    width = height = depth = ctype = interlace = None
    while pos < len(raw):
        length, kind = struct.unpack('>I4s', raw[pos:pos + 8])
        body = raw[pos + 8:pos + 8 + length]
        pos += 12 + length
        if kind == b'IHDR':
            width, height, depth, ctype, _, _, interlace = struct.unpack('>IIBBBBB', body)
        elif kind == b'tRNS':
            trns = body
        elif kind == b'IDAT':
            idat.append(body)
        elif kind == b'IEND':
            break
    if depth != 8 or interlace != 0 or ctype not in (0, 2, 3, 4, 6):
        return None
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[ctype]
    stride = width * channels
    data = zlib.decompress(b''.join(idat))
    rows, prev, i = [], bytearray(stride), 0
    for _ in range(height):
        f = data[i]
        line = bytearray(data[i + 1:i + 1 + stride])
        i += 1 + stride
        for x in range(stride):
            a = line[x - channels] if x >= channels else 0
            b = prev[x]
            c = prev[x - channels] if x >= channels else 0
            if f == 1:
                line[x] = (line[x] + a) & 255
            elif f == 2:
                line[x] = (line[x] + b) & 255
            elif f == 3:
                line[x] = (line[x] + ((a + b) >> 1)) & 255
            elif f == 4:
                line[x] = (line[x] + _paeth(a, b, c)) & 255
        prev = line
        if ctype in (4, 6):
            rows.append(bytes(line[channels - 1::channels]))
        elif ctype == 3:
            rows.append(bytes(trns[p] if trns and p < len(trns) else 255 for p in line))
        else:
            rows.append(bytes([255]) * width)   # gray/RGB: a tRNS color key is not used by block textures
    return width, height, rows


def classify(alpha, region=None):
    """Layer of the texels in region (u0, v0, u1, v1 in 0..16, any order), over every animation frame."""
    width, height, rows = alpha
    u0, v0, u1, v1 = region or (0, 0, 16, 16)
    u0, u1 = sorted((u0, u1))
    v0, v1 = sorted((v0, v1))
    frame = width   # animated textures are vertical strips of square frames
    x0, x1 = int(u0 / 16 * width), max(int(u0 / 16 * width) + 1, int(-(-u1 / 16 * width // 1)))
    y0, y1 = int(v0 / 16 * frame), max(int(v0 / 16 * frame) + 1, int(-(-v1 / 16 * frame // 1)))
    x1, y1 = min(x1, width), min(y1, frame)
    result = SOLID
    for top in range(0, max(height, 1), frame):
        for y in range(top + y0, min(top + y1, height)):
            for a in rows[y][x0:x1]:
                if a == 0:
                    result = max(result, CUTOUT)
                elif a != 255:
                    return TRANSLUCENT
    return result


# --- models ---------------------------------------------------------------------------------------------------------

class Resources:
    """The converted mod resources (out) over the vanilla 1.21.1 resources jar."""

    def __init__(self, out, vanilla_jar):
        self.out = out
        self.jar = zipfile.ZipFile(vanilla_jar) if vanilla_jar else None
        self.models, self.alphas = {}, {}

    def _read(self, ns, path):
        own = os.path.join(self.out, 'assets', ns, path)
        if os.path.exists(own):
            with open(own, 'rb') as f:
                return f.read()
        if self.jar is not None and ns == 'minecraft':
            try:
                return self.jar.read(f'assets/{ns}/{path}')
            except KeyError:
                return None
        return None

    def model(self, ref):
        ns, path = _split(ref)
        key = f'{ns}:{path}'
        if key not in self.models:
            raw = self._read(ns, f'models/{path}.json')
            self.models[key] = json.loads(raw) if raw else None
        return self.models[key]

    def alpha(self, ref):
        ns, path = _split(ref)
        key = f'{ns}:{path}'
        if key not in self.alphas:
            raw = self._read(ns, f'textures/{path}.png')
            self.alphas[key] = read_alpha(raw) if raw else None
        return self.alphas[key]


def _split(ref):
    ns, _, path = ref.partition(':') if ':' in ref else ('minecraft', '', ref)
    return ns, path


def _chain(res, ref):
    """The model and its parents, nearest first."""
    out, seen = [], set()
    while ref and ref not in seen and not ref.startswith('builtin/'):
        seen.add(ref)
        data = res.model(ref)
        if data is None:
            break
        out.append((ref, data))
        ref = data.get('parent')
    return out


def _texture(textures, name):
    seen = set()
    while name.startswith('#') and name not in seen:
        seen.add(name)
        name = textures.get(name[1:], name)
        if isinstance(name, dict):
            name = name.get('sprite', '')
    return None if name.startswith('#') else name


def layer_of(res, ref):
    """Layer of a block model from its faces; None when it cannot tell (no elements or no readable texture)."""
    chain = _chain(res, ref)
    textures, elements = {}, None
    for _, data in reversed(chain):
        for k, v in data.get('textures', {}).items():
            textures[k] = v
    for _, data in chain:
        if 'elements' in data:
            elements = data['elements']
            break
        if data.get('loader') == 'neoforge:composite':
            elements = [e for child in data.get('children', {}).values() for e in child.get('elements', [])]
            break
    if not elements:
        return None
    result, known = SOLID, False
    for element in elements:
        lo, hi = element.get('from', [0, 0, 0]), element.get('to', [16, 16, 16])
        for face, spec in element.get('faces', {}).items():
            tex = _texture(textures, spec.get('texture', ''))
            alpha = res.alpha(tex) if tex else None
            if alpha is None:
                continue
            known = True
            region = spec.get('uv')
            if region is None and face in DEFAULT_UV:
                a, b = DEFAULT_UV[face]
                region = (lo[a], 16 - hi[b], hi[a], 16 - lo[b]) if b == 1 else (lo[a], lo[b], hi[a], hi[b])
            result = max(result, classify(alpha, region))
            if result == TRANSLUCENT:
                return result
    return result if known else None


def apply(out, vanilla_jar):
    """Writes render_type into the block models under out that need one. Returns {layer name: count}."""
    res = Resources(out, vanilla_jar)
    files = sorted(glob.glob(os.path.join(out, 'assets', '*', 'models', 'block', '**', '*.json'), recursive=True))
    refs = {}
    for f in files:
        rel = os.path.relpath(f, os.path.join(out, 'assets')).replace(os.sep, '/')
        ns, _, path = rel.partition('/models/')
        refs[f'{ns}:{path[:-len(".json")]}'] = f
    layers = {ref: layer_of(res, ref) for ref in refs}
    chains = {ref: _chain(res, ref) for ref in refs}
    named = {ref for ref, chain in chains.items() if any('render_type' in data for _, data in chain)}
    counts = {}
    for ref, f in refs.items():
        if ref in named:
            continue   # named by the mod (or by an earlier conversion step)
        layer = layers[ref]
        # an own parent that gets a render type here passes it down: a solid child then needs its own
        parent_layer = next((layers[r] for r, _ in chains[ref][1:] if r in refs and r not in named and layers[r]), None)
        if layer is None or (layer == SOLID and not parent_layer):
            continue
        data = res.model(ref)
        data['render_type'] = NAMES[layer]
        for child in data.get('children', {}).values():   # a composite's parts have their own
            child['render_type'] = NAMES[layer]
        with open(f, 'w', encoding='utf-8', newline='\n') as fh:
            json.dump(data, fh, indent=2)
            fh.write('\n')
        counts[NAMES[layer]] = counts.get(NAMES[layer], 0) + 1
    return counts


def vanilla_resources_jar():
    """The 1.21.1 vanilla resources jar of this checkout's library build, if it has been set up."""
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
    found = glob.glob(os.path.join(root, 'neoforge-1.21.1', 'build', 'moddev', 'artifacts', '*client-extra*.jar'))
    return found[0] if found else None
