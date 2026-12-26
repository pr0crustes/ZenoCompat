#!/usr/bin/env bash
# Local CI: the library, the port tool, and the older-version builds of the mods that port with it.
#
#   tools/ci.sh [--gametests] [--mod <checkout>[::<gradle -P options>]]...
#
# Without --mod it checks the sibling checkouts ../ZenoFactory and ../ZenoNightmareLand that have versions/.
# Each mod's versions/<v>/ builds against THIS checkout (-Pzenocompat.dir). --gametests also runs each build's
# runGameTestServer (headless; no client). The library tests also convert and decode each mod's 26.1 data. Every Gradle call runs under a timeout. Exits non-zero on the first failure.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GAMETESTS=0
MODS=()
while [ $# -gt 0 ]; do
    case "$1" in
        --gametests) GAMETESTS=1 ;;
        --mod) shift; MODS+=("$1") ;;
        *) echo "unknown argument: $1" >&2; exit 2 ;;
    esac
    shift
done
if [ ${#MODS[@]} -eq 0 ]; then
    for m in "$ROOT/../ZenoFactory" "$ROOT/../ZenoNightmareLand"; do
        [ -d "$m/versions" ] && MODS+=("$m")
    done
fi

if [ -z "${JAVA_HOME:-}" ] && [ -d "/c/Program Files/Java/jdk-21.0.1" ]; then
    export JAVA_HOME="/c/Program Files/Java/jdk-21.0.1"
fi
PY=python
command -v python >/dev/null || PY=python3

step() { printf '\n=== %s\n' "$*"; }

step "port tool tests"
(cd "$ROOT" && "$PY" -I tools/port/test_port.py)

# The mods' 26.1 data, converted and decoded with the 1.21.1 codecs by the library's DataConversionTest.
DATA=""
for spec in "${MODS[@]+"${MODS[@]}"}"; do
    res="${spec%%::*}/src/main/resources"
    [ -d "$res" ] && DATA="${DATA:+$DATA,}$res"
done

step "library build and unit tests${DATA:+ (with the mod data)}"
(cd "$ROOT" && timeout 1800 ./gradlew build ${DATA:+"-Pport.data=$DATA"} --console=plain -q)

for spec in "${MODS[@]+"${MODS[@]}"}"; do
    dir="${spec%%::*}"
    opts=""
    [ "$spec" != "$dir" ] && opts="${spec#*::}"
    found=0
    for v in "$dir"/versions/*/; do
        [ -f "$v/build.gradle" ] || continue
        found=1
        rel="versions/$(basename "$v")"
        step "$(basename "$dir") $rel: compile"
        # shellcheck disable=SC2086
        (cd "$dir" && timeout 1800 ./gradlew -p "$rel" compileJava "-Pzenocompat.dir=$ROOT" $opts --console=plain -q)
        if [ $GAMETESTS -eq 1 ]; then
            step "$(basename "$dir") $rel: game tests"
            log="$(mktemp)"
            # shellcheck disable=SC2086
            if ! (cd "$dir" && timeout 900 ./gradlew -p "$rel" runGameTestServer "-Pzenocompat.dir=$ROOT" $opts --console=plain >"$log" 2>&1); then
                grep -E "Error loading|failed|FAILED|Exception" "$log" | grep -v '^\s*at ' | head -30
                echo "game tests failed (log: $log)" >&2
                exit 1
            fi
            grep -E "required tests passed|tests? (passed|failed)" "$log" | tail -2
        fi
    done
    if [ $found -eq 0 ]; then
        echo "no versions/<v>/build.gradle in $dir" >&2
        exit 1
    fi
done

step "all checks passed"
