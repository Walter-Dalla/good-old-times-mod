#!/usr/bin/env bash
# Offline lookup of the real Minecraft / Fabric API surface used by this project.
#   scripts/mc-api.sh find <NamePart>          classes whose simple name contains NamePart
#   scripts/mc-api.sh show <SimpleOrFqn> [re]  public+protected members (optionally filtered by regex)
# Reads the jars Gradle already downloaded; run ./gradlew build once before using it.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
: "${JAVA_HOME:=$(ls -d "$HOME"/.jdks/jdk-25* 2>/dev/null | head -1)}"
idx="$root/.reference/api-index"
mkdir -p "$idx"
if [ ! -s "$idx/classes.tsv" ] || [ "$root/gradle.properties" -nt "$idx/classes.tsv" ]; then
  { find "$root/.gradle/loom-cache" -name 'minecraft-*.jar' ! -name '*sources*'
    find "$HOME/.gradle/caches/modules-2" -name 'fabric-*.jar' ! -name '*sources*'; } > "$idx/jars.txt"
  python3 -I - "$idx/jars.txt" "$idx/classes.tsv" <<'PY'
import sys, zipfile
with open(sys.argv[2], "w") as out:
    for jar in open(sys.argv[1]).read().split("\n"):
        if not jar:
            continue
        for name in zipfile.ZipFile(jar).namelist():
            if name.endswith(".class"):
                out.write(name[:-6].replace("/", ".") + "\n")
PY
  sort -u -o "$idx/classes.tsv" "$idx/classes.tsv"
fi
cmd="${1:-}"; name="${2:-}"
case "$cmd" in
  find)
    grep -i -E "(^|\.)[^.]*${name}[^.]*$" "$idx/classes.tsv" | grep -v -E '\.(impl|mixin)\.' || echo "no class matches '$name'"
    ;;
  show)
    fqn="$name"
    if [[ "$name" != *.* ]]; then
      fqn="$(grep -E "(^|\.)${name//$/\\$}$" "$idx/classes.tsv" | grep -v -E '\.(impl|mixin)\.' | head -1 || true)"
      [ -n "$fqn" ] || { echo "ABSENT: no class named '$name' in Minecraft or Fabric API for this version"; exit 1; }
    fi
    "$JAVA_HOME/bin/javap" -cp "$(paste -sd: "$idx/jars.txt")" -protected "$fqn" | grep -E "${3:-.}"
    ;;
  *)
    sed -n '2,5p' "$0"; exit 2
    ;;
esac
