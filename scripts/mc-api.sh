#!/usr/bin/env bash
# Offline lookup of the real Minecraft / Fabric API surface used by this project.
#   scripts/mc-api.sh find <NamePart>          classes whose simple name contains NamePart
#   scripts/mc-api.sh show <SimpleOrFqn> [re]  public+protected members (optionally filtered by regex)
#   scripts/mc-api.sh code <SimpleOrFqn> <method>  bytecode of every overload (nested: Outer$Inner or Outer.Inner)
#   scripts/mc-api.sh data <path>              a data or asset file of the jars (a path ending in / lists what is under it)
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
# Full class name of a short, nested or full name; a full name may also be an impl or mixin class.
resolve() {
  local re="${1//$/.}"
  re="${re//./[.\$]}"
  grep -m1 -E "^${re}$" "$idx/classes.tsv" && return
  grep -E "\.${re}$" "$idx/classes.tsv" | grep -v -E '\.(impl|mixin)\.' | sed -n 1p
}
cmd="${1:-}"; name="${2:-}"
case "$cmd" in
  find)
    grep -i -E "(^|\.)[^.]*${name}[^.]*$" "$idx/classes.tsv" | grep -v -E '\.(impl|mixin)\.' || echo "no class matches '$name'"
    ;;
  show)
    fqn="$(resolve "$name" || true)"
    if [ -z "$fqn" ]; then
      [[ "$name" == *.* ]] || { echo "ABSENT: no class named '$name' in Minecraft or Fabric API for this version"; exit 1; }
      fqn="$name"
    fi
    "$JAVA_HOME/bin/javap" -cp "$(paste -sd: "$idx/jars.txt")" -protected "$fqn" | grep -E "${3:-.}"
    ;;
  code)
    method="${3:-}"
    [ -n "$name" ] && [ -n "$method" ] || { echo "usage: mc-api.sh code <SimpleOrFqn> <method>" >&2; exit 2; }
    fqn="$(resolve "$name" || true)"
    [ -n "$fqn" ] || { echo "ABSENT: no class named '$name' in Minecraft or Fabric API for this version"; exit 1; }
    # A member starts at two spaces of indentation and ends at a blank line (the last one at the closing brace).
    "$JAVA_HOME/bin/javap" -cp "$(paste -sd: "$idx/jars.txt")" -c -p "$fqn" | METHOD="$method" awk '
      /^  [^ ]/ { on = index($0, " " ENVIRON["METHOD"] "(") > 0; if (on) found = 1 }
      /^}/ { on = 0 }
      on { print }
      /^$/ { on = 0 }
      END { exit !found }' || { echo "ABSENT: no method named '$method' in $fqn"; exit 1; }
    ;;
  data)
    [ -n "$name" ] || { echo "usage: mc-api.sh data <path>" >&2; exit 2; }
    python3 -I - "$idx/jars.txt" "$name" <<'PY'
import signal, sys, zipfile
signal.signal(signal.SIGPIPE, signal.SIG_DFL)  # "data <path> | head" ends quietly
path = sys.argv[2]
under = set()
for jar in open(sys.argv[1]).read().split("\n"):
    if not jar:
        continue
    with zipfile.ZipFile(jar) as z:
        names = z.namelist()
        if path.endswith("/"):
            under.update(n for n in names if n.startswith(path) and not n.endswith("/"))
        elif path in names:
            sys.stdout.buffer.write(z.read(path))
            sys.exit(0)
if not under:
    print(f"ABSENT: no entry '{path}' in the Minecraft or Fabric API jars for this version")
    sys.exit(1)
print("\n".join(sorted(under)))
PY
    ;;
  *)
    sed -n '2,7p' "$0"; exit 2
    ;;
esac
