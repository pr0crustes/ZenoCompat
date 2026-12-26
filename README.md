# ZenoCompat

A compatibility library that lets mods written for Minecraft 26.1 run on Minecraft 1.21.1 (NeoForge). It adds no blocks, items or other content.

**[Report a bug](../../issues/new?template=bug_report.yml)** · [Known bugs](../../issues) · [For developers](#for-developers) · [License](#license)

## Do I need to install it?

No. The 1.21.1 versions of [ZenoFactory](../../../ZenoFactory) and [ZenoNightmareLand](../../../ZenoNightmareLand) carry it inside their own jars, and the game loads it from there. When both are installed, it loads only one copy, the newest. The 26.1.2 versions do not use it.

If you have a separate `zenocompat` jar in your `mods` folder from an older version, remove it once every mod that uses it is updated. The game prefers the separate jar, even when the one inside the mods is newer.

## Reporting a bug

Most problems belong to the mod where you see them, even on 1.21.1.

| The problem is | Report it in |
|---|---|
| The game does not start, and the error names `zenocompat` | this repository |
| A crash report with `zenocompat` near the top of the stack trace | this repository |
| Items, fluids or energy do not move between a ZenoFactory machine and another mod, only on 1.21.1 | this repository |
| Machines, multiblocks, power, ore processing, pipes, power armor | [ZenoFactory](../../../ZenoFactory) |
| The Nightmare Land: its biomes, structures, creatures, bosses and items | [ZenoNightmareLand](../../../ZenoNightmareLand) |

If you are not sure, report it in the mod's repository. It can be moved.

1. Update the mods that use ZenoCompat to their latest releases, or to the newest ones your modpack allows.
2. Search the [existing issues](../../issues?q=is%3Aissue), closed ones included. If your bug is there, add your details to that issue.
3. Fill in the [bug report form](../../issues/new?template=bug_report.yml). It asks for versions, modpack, steps and the game log, because most bugs in modded Minecraft cannot be found without them.

**Where the log is:** `logs/latest.log` in the folder of your Minecraft instance. Copy it before you start the game again, because each start replaces it. Crash reports are in `crash-reports/`. On a dedicated server, send the server's log too.

**Before you attach a log:** issues are public. Remove server addresses and anything else you do not want to share. Do not attach your launcher's own log, because it can contain your login token.

Not accepted for now: feature requests, requests to port other mods, and pull requests.

## For developers

ZenoCompat keeps one source, written for 26.1, and generates the 1.21.1 build from it. It has two parts.

| Part | Folder | What it does |
|---|---|---|
| Library | `neoforge-1.21.1/` | Implements the 26.1 API on 1.21.1. Mods include this jar in their own |
| Port tool | `tools/port/` | Rewrites a mod's 26.1 code and data for 1.21.1. It runs only at build time |

### What the library covers

- **Transfer API:** resource handlers, transactions and snapshot journals. Adapters connect them to the item, fluid and energy handlers of other 1.21.1 mods, in both directions.
- **Saving:** `ValueInput` and `ValueOutput`, and saved data.
- **Items and data:** item and fluid stack templates, armor materials, equippable items, tooltips, fuel values, and recipe codecs that read 26.1 ingredients.
- **Base classes with the 26.1 methods:** blocks, block entities, items, armor, menus, screens, entities and mob effects.
- **Client:** the GUI extractor, and GeckoLib 5's render-state entity renderers over GeckoLib 4. GeckoLib is needed only by mods that use those renderers.
- **World generation:** the 26.1 features that 1.21.1 lacks.

### How a port works

The mod keeps a `versions/1.21.1/` folder, a small Gradle project with only what differs from 26.1:

```
versions/1.21.1/
  build.gradle, settings.gradle, gradle.properties
  scope.txt        which 26.1 files are built: `java <glob>`, `resources <glob>`, `!` excludes
  rules.py         optional: rewrite rules for this mod only
  convert.py       optional: changes to this mod's JSON files
  patches/         small edits to rewritten files, as unified diffs
  overrides/       whole files that replace a 26.1 file or add a new one
  resources/       resources only this version has
```

`port.py generate` builds the 1.21.1 source in this order:

1. It rewrites the Java files in scope with the 1.21.1 rules, then with the mod's own `rules.py`.
2. It applies the patches. A patch that no longer fits fails the build.
3. It applies the overrides. Each one records the hash of the 26.1 file it replaces, so the build also fails when that file changes, until the override is reviewed.
4. It converts the resources: models, item definitions, recipes, advancements, loot tables, tags, world generation and structures. It prints every conversion that loses content, so read that list when the data changes.

```
python tools/port/port.py generate --target neoforge-1.21.1 --mod <mod> --version <mod>/versions/1.21.1 --out <output folder>
python tools/port/port.py record-patch --version <mod>/versions/1.21.1 --out <output folder> <file>...
python tools/port/port.py accept-override --mod <mod> --version <mod>/versions/1.21.1 <file>...
```

- `record-patch` turns an edit made in `<output folder>/java` into a patch.
- `accept-override` marks an override as reviewed after its 26.1 file changed.
- `python tools/port/port.py --help` describes every command.

### Building

You need Java 21 and Python 3.

```
./gradlew build
```

This compiles the library, runs its unit tests and writes the jar to `neoforge-1.21.1/build/libs/`. Each release is built from the commit tagged with its version. Versions follow [Semantic Versioning](https://semver.org) from 1.0.0 on.

A mod can use a checkout of this repository directly, from the `settings.gradle` of its 1.21.1 project:

```groovy
includeBuild('<path to ZenoCompat>') {
    dependencySubstitution {
        substitute module('zenocompat:zenocompat-neoforge-1.21.1') using project(':neoforge-1.21.1')
    }
}
```

Or run `./gradlew publishToMavenLocal` and depend on `zenocompat:zenocompat-neoforge-1.21.1`.

To include the library in the mod's jar, as ZenoFactory does, declare it with ModDevGradle's `jarJar`:

```groovy
jarJar(implementation('zenocompat:zenocompat-neoforge-1.21.1:<version>'))
```

### Checks

| Command | What it checks |
|---|---|
| `python -I tools/port/test_port.py` | The port tool |
| `./gradlew test -Pport.data=<mod>/src/main/resources` | A mod's data: converts it and reads it with the 1.21.1 codecs |
| `bash tools/ci.sh --mod <mod>` | All of the above, and that the mod compiles for 1.21.1. `--gametests` also runs the mod's game tests on a server without a window |

## License

[GNU LGPL 2.1 only](LICENSE). The Transfer API classes are based on [NeoForge](https://github.com/neoforged/NeoForge), copyright (c) NeoForged and contributors. [NOTICE](NOTICE) lists the work of others.
