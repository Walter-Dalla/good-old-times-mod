#!/usr/bin/env bash
# Copies a legacy modpack instance into the git-ignored .reference/ftb-retro/ and
# decompiles every mod there, for local study of the original behaviour only.
# Nothing under .reference/ may be committed: the originals are third-party works.
# The instance is the Prism Launcher one (the folder with mmc-pack.json). Minecraft with Forge
# is built here, plain Minecraft plus the instance's Forge jar mod: launcher jars named
# after Forge may hold plain Minecraft.
#   scripts/decompile-modpack.sh "<Prism instance dir>" ["<plain Minecraft 1.2.5 client jar>"]
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
inst="${1:?Prism instance dir}"; game="$inst/minecraft"
vanilla="${2:-$inst/../../libraries/com/mojang/minecraft/1.2.5/minecraft-1.2.5-client.jar}"
[ -f "$inst/mmc-pack.json" ] && [ -d "$game/mods" ] || { echo "not a Prism instance: $inst" >&2; exit 1; }
[ -f "$vanilla" ] || { echo "plain Minecraft jar not found: $vanilla" >&2; exit 1; }
: "${JAVA_HOME:=$(ls -d "$HOME"/.jdks/jdk-25* 2>/dev/null | head -1)}"
out="$root/.reference/ftb-retro"; tools="$root/.reference/tools"
vf="$tools/vineflower-1.12.0.jar"
mkdir -p "$out/original" "$out/decompiled" "$out/logs" "$tools"
[ -s "$vf" ] || curl -fsSL -m 120 -o "$vf" \
  https://repo1.maven.org/maven2/org/vineflower/vineflower/1.12.0/vineflower-1.12.0.jar

for d in mods config redpower buildcraft resources; do
  rm -rf "$out/original/$d"
  [ -d "$game/$d" ] && cp -r "$game/$d" "$out/original/"
done
cp "$game"/*.props "$game"/options.txt "$inst/mmc-pack.json" "$out/original/" 2>/dev/null
rm -rf "$out/original/jarmods" "$out/original/minecraft"
mkdir -p "$out/original/jarmods" "$out/original/minecraft"

# Prism stores jar mods under ids; patches/*.json holds their names. Forge goes into the
# Minecraft jar, the others are mods of their own.
python3 -I - "$inst" "$vanilla" "$out/original" <<'PY' || exit 1
import glob, json, os, shutil, sys, zipfile

inst, vanilla, original = sys.argv[1:]
MARK = "forge/MinecraftForge.class"
forge = None
for patch in sorted(glob.glob(os.path.join(glob.escape(inst), "patches", "*.json"))):
    with open(patch, encoding="utf-8") as f:
        jar_mods = json.load(f).get("jarMods", [])
    for mod in jar_mods:
        src = os.path.join(inst, "jarmods", os.path.basename(mod["MMC-filename"]))
        with zipfile.ZipFile(src) as z:
            is_forge = MARK in z.namelist()
        if is_forge:
            forge = src
        else:
            name = os.path.basename(mod["MMC-displayname"])
            shutil.copyfile(src, os.path.join(original, "jarmods", name + ".zip"))
if forge is None:
    sys.exit("no Forge jar mod in the instance")
with zipfile.ZipFile(vanilla) as plain, zipfile.ZipFile(forge) as patch:
    if MARK in plain.namelist():
        sys.exit("the plain Minecraft jar already holds Forge: " + vanilla)
    shutil.copyfile(vanilla, os.path.join(original, "minecraft", "minecraft-1.2.5-vanilla.jar"))
    entries = {}
    for z in (plain, patch):
        for info in z.infolist():
            if not info.is_dir() and not info.filename.startswith("META-INF/"):
                entries[info.filename] = z.read(info)
out = os.path.join(original, "minecraft", "minecraft-1.2.5-forge.jar")
with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
    for name, data in entries.items():
        z.writestr(name, data)
PY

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
