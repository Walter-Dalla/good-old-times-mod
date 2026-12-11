#!/usr/bin/env bash
# Copies a legacy modpack instance into the git-ignored .reference/ftb-retro/ and
# decompiles every mod there, for local study of the original behaviour only.
# Nothing under .reference/ may be committed: the originals are third-party works.
#   scripts/decompile-modpack.sh "<instance dir>" "<minecraft versions dir>"
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
inst="${1:?instance dir}"; versions="${2:?versions dir}"
: "${JAVA_HOME:=$(ls -d "$HOME"/.jdks/jdk-25* 2>/dev/null | head -1)}"
out="$root/.reference/ftb-retro"; tools="$root/.reference/tools"
vf="$tools/vineflower-1.12.0.jar"
mkdir -p "$out/original" "$out/decompiled" "$out/logs" "$tools"
[ -s "$vf" ] || curl -fsSL -m 120 -o "$vf" \
  https://repo1.maven.org/maven2/org/vineflower/vineflower/1.12.0/vineflower-1.12.0.jar

for d in mods jarmods config redpower buildcraft resources; do
  [ -d "$inst/$d" ] && cp -r "$inst/$d" "$out/original/"
done
cp "$inst"/*.props "$inst"/*.json "$inst"/options.txt "$out/original/" 2>/dev/null
mkdir -p "$out/original/minecraft"
cp "$versions/1.2.5/1.2.5.jar.orig" "$out/original/minecraft/minecraft-1.2.5-vanilla.jar" 2>/dev/null
cp "$versions/forge-3.3.8.153/forge-3.3.8.153.jar" "$out/original/minecraft/minecraft-1.2.5-forge.jar" 2>/dev/null

decompile() { # <input jar or dir> <name>
  local dest="$out/decompiled/$2"
  rm -rf "$dest"; mkdir -p "$dest"
  if "$JAVA_HOME/bin/java" -Xmx4g -jar "$vf" --silent "$1" "$dest" > "$out/logs/$2.log" 2>&1; then
    echo "ok   $2 ($(find "$dest" -name '*.java' | wc -l) java files)"
  else
    echo "FAIL $2 (see logs/$2.log)"
  fi
}
cd "$out/original"
for f in mods/*.zip mods/*.jar jarmods/*.zip jarmods/*.jar minecraft/*.jar; do
  [ -f "$f" ] || continue
  name="$(basename "$f" | sed -E 's/\.(zip|jar)$//; s/[^A-Za-z0-9._-]+/_/g')"
  decompile "$f" "$name"
done
for d in mods/*/; do
  [ -d "$d" ] && decompile "$d" "$(basename "$d")"
done
