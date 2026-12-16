#!/usr/bin/env python3
"""Fails when an English text of the mod is equal to a text of the original mods.

The project never copies original texts (docs/modpack/README.md). Every value of
4 words or more in en_us.json is compared, ignoring case and runs of white
space, with the strings of the modpack copy under .reference/ (git-ignored, only
in the main checkout):
- every double-quoted literal of decompiled-named/**/*.java;
- every line, and every value after "=", of the .lang, .properties and .txt
  entries of the .zip and .jar archives under original/.
Keys starting with item. or block. are exempt: a thing keeps its name.
Python 3 standard library only.

Usage (from any folder):
    python3 -I tools/check-copied-texts.py --check  exit 1, with one line
                                                    "<key> = <value>" per copied text
    --reference <dir>  the ftb-retro folder (default: .reference/ftb-retro of
                       this checkout; a worktree has none, pass the main one)
Without the reference folder (CI) it says so and exits 0.
"""

import argparse
import json
import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANG = ROOT / "src/main/resources/assets/good-old-times/lang/en_us.json"
MIN_WORDS = 4
EXEMPT_KEYS = ("item.", "block.")
ARCHIVES = (".zip", ".jar")
TEXT_ENTRIES = (".lang", ".properties", ".txt")

LITERAL = re.compile(r'"((?:[^"\\\n]|\\.)*)"')
ESCAPE = re.compile(r"\\(.)")
ESCAPED_SPACE = {"n": " ", "r": " ", "t": " "}


def normalized(text):
    return " ".join(text.lower().split())


def java_strings(folder):
    for file in folder.rglob("*.java"):
        for match in LITERAL.finditer(file.read_text(encoding="utf-8", errors="replace")):
            yield ESCAPE.sub(lambda m: ESCAPED_SPACE.get(m.group(1), m.group(1)), match.group(1))


def archive_strings(folder):
    for file in folder.rglob("*"):
        if file.suffix.lower() not in ARCHIVES or not file.is_file():
            continue
        with zipfile.ZipFile(file) as archive:
            for name in archive.namelist():
                if not name.lower().endswith(TEXT_ENTRIES):
                    continue
                for line in archive.read(name).decode("utf-8", "replace").splitlines():
                    yield line
                    if "=" in line:
                        yield line.split("=", 1)[1]


def main():
    parser = argparse.ArgumentParser(description="Finds texts of the original mods copied into en_us.json.")
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro", help="the ftb-retro folder")
    parser.add_argument("--check", action="store_true", required=True, help="compare and exit 1 on a copied text")
    reference = parser.parse_args().reference

    if not reference.is_dir():
        print(f"copied texts not checked: no reference folder {reference}")
        return 0

    sources = {"decompiled-named": java_strings, "original": archive_strings}
    originals = set()
    for folder, strings in sources.items():
        found = {normalized(text) for text in strings(reference / folder)}
        if not found:
            print(f"no original text found in {reference / folder}", file=sys.stderr)
            return 1
        originals |= found

    texts = json.loads(LANG.read_text(encoding="utf-8"))
    checked = {key: value for key, value in texts.items()
               if not key.startswith(EXEMPT_KEYS) and len(value.split()) >= MIN_WORDS}
    copied = {key: value for key, value in checked.items() if normalized(value) in originals}
    for key, value in copied.items():
        print(f"{key} = {value}")
    if copied:
        return 1
    print(f"copied texts OK: {len(checked)} values checked")
    return 0


if __name__ == "__main__":
    sys.exit(main())
