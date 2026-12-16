#!/usr/bin/env python3
"""Remaps the legacy modpack jars from obfuscated Minecraft 1.2.5 names to readable
ones (Ornithe Feather mappings) and decompiles the result, for local study only.

Run scripts/decompile-modpack.sh first: it fills .reference/ftb-retro/original/.
Output goes to the git-ignored .reference/ftb-retro/{remapped,decompiled-named}/.
"""
import glob
import os
import re
import shutil
import subprocess
import sys
import urllib.request
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
REF = os.path.join(ROOT, ".reference")
OUT = os.path.join(REF, "ftb-retro")
TOOLS = os.path.join(REF, "tools")
JAVA = os.path.join(
    os.environ.get("JAVA_HOME") or sorted(glob.glob(os.path.expanduser("~/.jdks/jdk-25*")))[0],
    "bin", "java")
ORNITHE = "https://maven.ornithemc.net/releases/net/ornithemc"
DOWNLOADS = {
    "vineflower-1.12.0.jar":
        "https://repo1.maven.org/maven2/org/vineflower/vineflower/1.12.0/vineflower-1.12.0.jar",
    "tiny-remapper-fat.jar":
        "https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.15.0/tiny-remapper-0.15.0-fat.jar",
    "mappings/feather-mergedv2.jar":
        ORNITHE + "/feather-gen2/1.2.5%2Bbuild.2/feather-gen2-1.2.5%2Bbuild.2-mergedv2.jar",
}
MINECRAFT = os.path.join(OUT, "original", "minecraft", "minecraft-1.2.5-forge.jar")
CONFLICT = re.compile(r"METHODs \S+/\[(?P<members>[^\]]+)\]\S* -> (?P<target>\S+)")


def fetch_tools():
    for name, url in DOWNLOADS.items():
        path = os.path.join(TOOLS, name)
        if not os.path.exists(path):
            os.makedirs(os.path.dirname(path), exist_ok=True)
            urllib.request.urlretrieve(url, path)
    tiny = os.path.join(TOOLS, "mappings", "feather-1.2.5.tiny")
    # Always extracted again: remap() renames methods in this file.
    with zipfile.ZipFile(os.path.join(TOOLS, "mappings", "feather-mergedv2.jar")) as z:
        with open(tiny, "wb") as f:
            f.write(z.read("mappings/mappings.tiny"))
    return tiny


def rename_target(tiny, official, target):
    """Gives a vanilla method a distinct readable name when a mod already uses `target`."""
    changed = 0
    lines = open(tiny).read().split("\n")
    for i, line in enumerate(lines):
        cols = line.split("\t")
        # method line: "", "m", desc, intermediary, clientOfficial, serverOfficial, named
        if len(cols) >= 7 and cols[1] == "m" and cols[4] == official and cols[6] == target:
            cols[6] = target + "_mc"
            lines[i] = "\t".join(cols)
            changed += 1
    open(tiny, "w").write("\n".join(lines))
    return changed


def remap(src, dest, tiny):
    for _ in range(40):
        if os.path.exists(dest):
            os.remove(dest)
        run = subprocess.run(
            [JAVA, "-jar", os.path.join(TOOLS, "tiny-remapper-fat.jar"), "--renameinvalidlocals",
             src, dest, tiny, "clientOfficial", "named", MINECRAFT],
            capture_output=True, text=True)
        if run.returncode == 0:
            return True
        fixed = 0
        for match in CONFLICT.finditer(run.stdout + run.stderr):
            for member in match.group("members").split(", "):
                if "/" in member:  # "<owner>/<official name>" is the vanilla side
                    fixed += rename_target(tiny, member.rsplit("/", 1)[1], match.group("target"))
        if not fixed:
            sys.stderr.write((run.stdout + run.stderr)[-1500:])
            return False
    return False


def decompile(jar, dest):
    shutil.rmtree(dest, ignore_errors=True)
    os.makedirs(dest)
    log = os.path.join(OUT, "logs", os.path.basename(dest) + ".named.log")
    with open(log, "w") as f:
        code = subprocess.run(
            [JAVA, "-Xmx4g", "-jar", os.path.join(TOOLS, "vineflower-1.12.0.jar"), "--silent", jar, dest],
            stdout=f, stderr=subprocess.STDOUT).returncode
    count = sum(name.endswith(".java") for _, _, names in os.walk(dest) for name in names)
    return code == 0, count


def jar_from_dir(directory, dest):
    with zipfile.ZipFile(dest, "w") as z:
        for base, _, names in os.walk(directory):
            for name in names:
                full = os.path.join(base, name)
                z.write(full, os.path.relpath(full, directory))


def main():
    tiny = fetch_tools()
    for sub in ("remapped", "decompiled-named", "logs", "loose-jars"):
        os.makedirs(os.path.join(OUT, sub), exist_ok=True)
    original = os.path.join(OUT, "original")
    sources = []
    for pattern in ("mods/*.zip", "mods/*.jar", "jarmods/*.zip", "jarmods/*.jar"):
        sources += sorted(glob.glob(os.path.join(original, pattern)))
    for directory in sorted(glob.glob(os.path.join(original, "mods", "*", ""))):
        loose = os.path.join(OUT, "loose-jars", os.path.basename(directory.rstrip("/")) + ".jar")
        jar_from_dir(directory, loose)
        sources.append(loose)
    sources.append(MINECRAFT)
    for src in sources:
        name = re.sub(r"[^A-Za-z0-9._-]+", "_", re.sub(r"\.(zip|jar)$", "", os.path.basename(src)))
        remapped = os.path.join(OUT, "remapped", name + ".jar")
        with open(tiny, "rb") as f:
            names = f.read()
        if not remap(src, remapped, tiny):
            with open(tiny, "wb") as f:  # a failed jar must not rename methods for the next ones
                f.write(names)
            print(f"FAIL remap     {name}")
            continue
        ok, count = decompile(remapped, os.path.join(OUT, "decompiled-named", name))
        print(f"{'ok  ' if ok else 'FAIL'} {name} ({count} java files)")


if __name__ == "__main__":
    main()
