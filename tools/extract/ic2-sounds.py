#!/usr/bin/env python3
"""Pairs the sound files of the original IndustrialCraft 2 with the ones the mod has.

Usage (from the repository root, or any folder):
    python3 -I tools/extract/ic2-sounds.py [--reference <dir>]

<dir> holds original/mods/ and decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree
has none, so pass the main checkout's folder). When it is absent the script says so and exits 0.

A file of the archive pairs with the file of sounds/ic2/ that has the same content; what is left pairs by
name (case, "_" and "-" ignored) and is marked "a conferir", because equal names do not prove equal sounds.
Three lists are printed: paired, in the archive only, ours only. Beside each file of the archive, the classes
of the original mods (all of decompiled-named/) that name it in a text; "no class" = no code can play it.
The reasons are in docs/modpack/industrialcraft-2-sons.md. Python 3 standard library only.
"""

import argparse
import hashlib
import re
import sys
import zipfile
from pathlib import Path, PurePosixPath

REPO = Path(__file__).resolve().parent.parent.parent
DEFAULT_REFERENCE = REPO / ".reference/ftb-retro"
OURS = REPO / "src/main/resources/assets/good-old-times/sounds/ic2"
ARCHIVE = "original/mods/industrialcraft-2-client_1.95b.jar"
SOURCES = "decompiled-named"
SOUND_FOLDER = "ic2/sounds/"
SOUND_SUFFIXES = (".ogg", ".wav", ".mus")


def digest(content):
    return hashlib.sha256(content).hexdigest()


def plain(name):
    """The file name without its extension, letters and digits only, in lower case."""
    return re.sub(r"[^a-z0-9]", "", PurePosixPath(name).stem.lower())


def archive_sounds(archive):
    """Path in the archive -> content hash, in the order of the paths."""
    with zipfile.ZipFile(archive) as jar:
        return {name: digest(jar.read(name)) for name in sorted(jar.namelist()) if name.lower().endswith(SOUND_SUFFIXES)}


def pair(theirs, ours):
    """(path in the archive -> (our file, whether the contents are equal)) for every pair found."""
    pairs = {}
    free = dict(ours)
    for name, content in theirs.items():
        match = next((own for own, own_content in free.items() if own_content == content), None)
        if match:
            pairs[name] = (match, True)
            del free[match]
    for name in theirs:
        match = None if name in pairs else next((own for own in free if plain(own) == plain(name)), None)
        if match:
            pairs[name] = (match, False)
            del free[match]
    return pairs


def players(sources, theirs):
    """Path in the archive -> the classes with a text equal to that file's path under the sound folder."""
    texts = {name: name.removeprefix(SOUND_FOLDER) for name in theirs}
    found = {name: set() for name in theirs}
    for source in sorted(sources.rglob("*.java")):
        literals = set(re.findall(r'"([^"\n]*\.(?:ogg|wav|mus))"', source.read_text(encoding="utf-8", errors="replace")))
        for name, text in texts.items():
            if text in literals:
                found[name].add(source.stem)
    return found


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with original/ and decompiled-named/")
    options = parser.parse_args()
    if not options.reference.is_dir():
        print(f"no reference at {options.reference}: nothing compared")
        return 0
    archive, sources = options.reference / ARCHIVE, options.reference / SOURCES
    for needed in (archive, sources):
        if not needed.exists():
            print(f"missing in the reference: {needed}", file=sys.stderr)
            return 1
    theirs = archive_sounds(archive)
    ours = {path.name: digest(path.read_bytes()) for path in sorted(OURS.iterdir()) if path.suffix in SOUND_SUFFIXES}
    pairs = pair(theirs, ours)
    named_by = players(sources, theirs)

    def line(name, *more):
        return "\t".join([name.removeprefix(SOUND_FOLDER), *more, ", ".join(sorted(named_by[name])) or "no class"])

    print(f"paired: {len(pairs)}")
    for name in (name for name in theirs if name in pairs):
        own, equal = pairs[name]
        print("  " + line(name, own if equal else f"{own} (by name, a conferir)"))
    alone = [name for name in theirs if name not in pairs]
    print(f"in the archive only: {len(alone)}")
    for name in alone:
        print("  " + line(name))
    paired_ours = {own for own, _ in pairs.values()}
    rest = [own for own in ours if own not in paired_ours]
    print(f"ours only: {len(rest)}")
    for own in rest:
        print("  " + own)
    return 0


if __name__ == "__main__":
    sys.exit(main())
