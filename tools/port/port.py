"""Builds a mod's source for an older platform from its 26.1 source.

    python port.py generate --target neoforge-1.21.1 --mod <mod root> --version <version dir> --out <dir>
    python port.py record-patch --version <version dir> --out <dir> <path>...
    python port.py accept-override --mod <mod root> --version <version dir> <path>...
    python port.py convert --target neoforge-1.21.1 --src <resources dir> --out <dir>

`generate` writes <out>/java and <out>/resources:

1. Java files of the mod's src/main/java inside the version's scope (scope.txt) are rewritten with the target's
   rules (rules/<target>.py) and the version's own rules (<version>/rules.py, optional).
2. <version>/patches/<path>.patch (unified diffs against the rewritten file) are applied; a patch that no longer
   fits fails the build: the 26.1 file changed under it.
3. <version>/overrides/<path> replace or add whole files. An override of a 26.1 file records that file's hash in its
   first line (`// port-base: <sha1>`); when the 26.1 file changes the build fails until the override is reviewed
   and `accept-override` records the new hash.
4. Resources inside the scope are copied, with the target's converters (converters/<target>.py) and the version's
   own convert(rel, data) for JSON (<version>/convert.py, optional; returning None drops the file); files in
   <version>/resources are added last.

`convert` runs only the target's resource converters over a whole resources directory (no scope, no version
files): the library's tests decode its output with the older version's codecs.

`record-patch` turns hand edits made in <out>/java into patches (it diffs against the rewrite before patches).
"""
import argparse
import difflib
import hashlib
import importlib.util
import os
import re
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
OVERRIDE_HEADER = re.compile(r'^// port-base: ([0-9a-f]{40})\s*$')


class PortError(Exception):
    pass


# ---------------------------------------------------------------- loading

def load_module(path, name):
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def apply_version_tables(converters, own):
    """Tables a version's convert.py may define for the target's data converters:
    RENAMED_IDS = {'ns:old': 'ns:new'}: vanilla ids the target lacks and their equals. They join the target's table,
    which is applied to every data file before the absent ids are dropped (convert() runs after that, too late).
    VANILLA_SHAPED_RECIPES = {'ns:type'}: the mod's own recipe types whose JSON has the fields of a vanilla recipe (key,
    ingredients, result...): their ingredients and results are converted like a vanilla recipe's."""
    table = getattr(own, 'RENAMED_IDS', None)
    if table:
        converters.RENAMED_IDS.update(table)
    types = getattr(own, 'VANILLA_SHAPED_RECIPES', None)
    if types and hasattr(converters, 'VANILLA_RECIPES'):
        converters.VANILLA_RECIPES.update(types)


def target_module(kind, target):
    path = os.path.join(HERE, kind, target.replace('-', '_').replace('.', '_') + '.py')
    if not os.path.exists(path):
        raise PortError(f'no {kind} for target {target}: {path}')
    return load_module(path, f'{kind}_{target}')


def glob_regex(pattern):
    out = ''
    i = 0
    while i < len(pattern):
        if pattern.startswith('**/', i):
            out += '(?:.*/)?'
            i += 3
        elif pattern.startswith('**', i):
            out += '.*'
            i += 2
        elif pattern[i] == '*':
            out += '[^/]*'
            i += 1
        elif pattern[i] == '?':
            out += '[^/]'
            i += 1
        else:
            out += re.escape(pattern[i])
            i += 1
    return re.compile(out + r'\Z')


class Scope:
    """scope.txt: lines `java <glob>` / `resources <glob>`, `!` before a glob excludes; later lines win."""

    def __init__(self, path):
        self.rules = {'java': [], 'resources': []}
        if not os.path.exists(path):
            raise PortError(f'missing scope file {path}')
        with open(path, encoding='utf-8') as f:
            lines = f.read().split('\n')
        for n, line in enumerate(lines, 1):
            line = line.split('#', 1)[0].strip()
            if not line:
                continue
            kind, _, glob = line.partition(' ')
            glob = glob.strip()
            if kind not in self.rules or not glob:
                raise PortError(f'{path}:{n}: expected "java <glob>" or "resources <glob>"')
            exclude = glob.startswith('!')
            self.rules[kind].append((not exclude, glob_regex(glob.lstrip('!'))))

    def includes(self, kind, rel):
        result = False
        for include, regex in self.rules[kind]:
            if regex.match(rel):
                result = include
        return result


def walk(root):
    for d, _, files in os.walk(root):
        for f in files:
            p = os.path.join(d, f)
            yield os.path.relpath(p, root).replace('\\', '/'), p


def read(path):
    with open(path, encoding='utf-8') as f:
        return f.read()


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)


def sha1(text):
    return hashlib.sha1(text.replace('\r\n', '\n').encode('utf-8')).hexdigest()


# ---------------------------------------------------------------- rewrite and patches

def rewrite(text, rules):
    """Applies (regex, replacement) rules in order; a rule may also be a function from text to text."""
    for rule in rules:
        if callable(rule):
            text = rule(text)
        else:
            pattern, repl = rule
            text = re.sub(pattern, repl, text, flags=re.M)
    return text


HUNK = re.compile(r'^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@')


def apply_patch(text, patch, name):
    """Applies a unified diff strictly: every context and removed line must match (the hunk may move up to 200 lines)."""
    lines = text.split('\n')
    hunks = []
    current = None
    for line in patch.split('\n'):
        m = HUNK.match(line)
        if m:
            current = {'start': int(m.group(1)) - 1, 'old': [], 'new': []}
            hunks.append(current)
        elif current is not None and line[:1] in (' ', '-', '+'):
            if line[0] in ' -':
                current['old'].append(line[1:])
            if line[0] in ' +':
                current['new'].append(line[1:])
        elif current is not None and line.startswith('\\'):
            continue
    offset = 0
    for h in hunks:
        want = h['start'] + offset
        found = None
        for delta in range(0, 201):
            for at in (want - delta, want + delta):
                if 0 <= at <= len(lines) - len(h['old']) and lines[at:at + len(h['old'])] == h['old']:
                    found = at
                    break
            if found is not None:
                break
        if found is None:
            raise PortError(f'patch {name} no longer fits (hunk at line {h["start"] + 1}): the 26.1 file changed; '
                            f'redo the edit on the new rewrite and record the patch again')
        lines[found:found + len(h['old'])] = h['new']
        offset += found - want + len(h['new']) - len(h['old'])
    return '\n'.join(lines)


def make_patch(before, after, rel):
    diff = difflib.unified_diff(before.split('\n'), after.split('\n'), 'a/' + rel, 'b/' + rel, n=3, lineterm='')
    return '\n'.join(diff) + '\n'


# ---------------------------------------------------------------- commands

def generate(args):
    mod, version, out = os.path.abspath(args.mod), os.path.abspath(args.version), os.path.abspath(args.out)
    scope = Scope(os.path.join(version, 'scope.txt'))
    rules = list(target_module('rules', args.target).RULES)
    own_rules = os.path.join(version, 'rules.py')
    if os.path.exists(own_rules):
        rules += load_module(own_rules, 'version_rules').RULES
    java_out, pristine, res_out = os.path.join(out, 'java'), os.path.join(out, 'pristine'), os.path.join(out, 'resources')
    for d in (java_out, pristine, res_out):
        shutil.rmtree(d, ignore_errors=True)

    src_java = os.path.join(mod, 'src', 'main', 'java')
    sources = {}
    for rel, path in walk(src_java):
        if rel.endswith('.java') and scope.includes('java', rel):
            sources[rel] = read(path)
            text = rewrite(sources[rel], rules)
            write(os.path.join(pristine, rel), text)
            write(os.path.join(java_out, rel), text)

    errors = []
    patches = os.path.join(version, 'patches')
    applied = 0
    if os.path.isdir(patches):
        for rel, path in walk(patches):
            target = rel[:-len('.patch')]
            dst = os.path.join(java_out, target)
            if not os.path.exists(dst):
                errors.append(f'patch {rel}: {target} is not in the scope (or no longer exists)')
                continue
            try:
                write(dst, apply_patch(read(dst), read(path), rel))
                applied += 1
            except PortError as e:
                errors.append(str(e))

    overrides = os.path.join(version, 'overrides')
    replaced = added = 0
    if os.path.isdir(overrides):
        for rel, path in walk(overrides):
            text = read(path)
            first = text.split('\n', 1)[0]
            m = OVERRIDE_HEADER.match(first)
            original = os.path.join(src_java, rel)
            if os.path.exists(original):
                if not m:
                    errors.append(f'override {rel} replaces a 26.1 file but has no "// port-base: <sha1>" first line '
                                  f'(run accept-override after reviewing it)')
                elif m.group(1) != sha1(read(original)):
                    errors.append(f'override {rel} is stale: the 26.1 file changed since it was written; port the change '
                                  f'into the override, then run accept-override')
                replaced += 1
            else:
                added += 1
            if m:
                text = text.split('\n', 1)[1] if '\n' in text else ''
            write(os.path.join(java_out, rel), text)

    if errors:
        raise PortError('\n'.join(errors))

    converters = target_module('converters', args.target)
    own_convert = os.path.join(version, 'convert.py')
    converters.extra = None
    if os.path.exists(own_convert):
        own = load_module(own_convert, 'version_convert')
        converters.extra = own.convert
        apply_version_tables(converters, own)
    src_res = os.path.join(mod, 'src', 'main', 'resources')
    copied = 0
    for rel, path in walk(src_res):
        if scope.includes('resources', rel):
            converters.copy_resource(rel, path, res_out)
            copied += 1
    converters.finish(src_res, res_out, scope)
    res_overrides = os.path.join(version, 'resources')
    if os.path.isdir(res_overrides):
        for rel, path in walk(res_overrides):
            os.makedirs(os.path.dirname(os.path.join(res_out, rel)), exist_ok=True)
            shutil.copyfile(path, os.path.join(res_out, rel))
            copied += 1
    print(f'port {args.target}: {len(sources)} java files rewritten, {applied} patches, '
          f'{replaced} overrides replacing and {added} adding files, {copied} resources')


def record_patch(args):
    version, out = os.path.abspath(args.version), os.path.abspath(args.out)
    for rel in args.paths:
        rel = rel.replace('\\', '/')
        before = os.path.join(out, 'pristine', rel)
        after = os.path.join(out, 'java', rel)
        if not os.path.exists(before):
            raise PortError(f'{rel} is not a rewritten file (run generate first; new files go to overrides/)')
        patch_path = os.path.join(version, 'patches', rel + '.patch')
        a, b = read(before), read(after)
        if a == b:
            if os.path.exists(patch_path):
                os.remove(patch_path)
                print('removed', patch_path)
            continue
        write(patch_path, make_patch(a, b, rel))
        print('recorded', patch_path)


def accept_override(args):
    mod, version = os.path.abspath(args.mod), os.path.abspath(args.version)
    for rel in args.paths:
        rel = rel.replace('\\', '/')
        original = os.path.join(mod, 'src', 'main', 'java', rel)
        path = os.path.join(version, 'overrides', rel)
        if not os.path.exists(original) or not os.path.exists(path):
            raise PortError(f'{rel}: needs both the 26.1 file and the override')
        text = read(path)
        if OVERRIDE_HEADER.match(text.split('\n', 1)[0]):
            text = text.split('\n', 1)[1]
        write(path, f'// port-base: {sha1(read(original))}\n' + text)
        print('accepted', path)


def convert(args):
    converters = target_module('converters', args.target)
    converters.extra = None
    src, out = os.path.abspath(args.src), os.path.abspath(args.out)
    count = 0
    for rel, path in walk(src):
        converters.copy_resource(rel, path, out)
        count += 1
    converters.finish(src, out, None)
    print(f'convert {args.target}: {count} resources')


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest='command', required=True)
    g = sub.add_parser('generate')
    g.add_argument('--target', required=True)
    g.add_argument('--mod', required=True)
    g.add_argument('--version', required=True)
    g.add_argument('--out', required=True)
    r = sub.add_parser('record-patch')
    r.add_argument('--version', required=True)
    r.add_argument('--out', required=True)
    r.add_argument('paths', nargs='+')
    a = sub.add_parser('accept-override')
    a.add_argument('--mod', required=True)
    a.add_argument('--version', required=True)
    a.add_argument('paths', nargs='+')
    c = sub.add_parser('convert')
    c.add_argument('--target', required=True)
    c.add_argument('--src', required=True)
    c.add_argument('--out', required=True)
    args = parser.parse_args(argv)
    try:
        {'generate': generate, 'record-patch': record_patch, 'accept-override': accept_override,
         'convert': convert}[args.command](args)
    except PortError as e:
        print('PORT FAILED:\n' + str(e), file=sys.stderr)
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
