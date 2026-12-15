#!/usr/bin/env python3
"""Imports the three songs of the original MusicBox jar into the mod's sounds folder.

The owner's decision (2026-12-13, docs/modpack/musicbox.md § Músicas): the music
box plays the game's disc songs plus the three files of the original jar. Sounds
of the original material are reused (docs/modpack/README.md, rule for the
original material); the game plays only Ogg Vorbis, so the two .ogg files are
copied byte for byte and the .wav is converted with sox (quality 5).
Python 3 standard library plus /usr/bin/sox (built with vorbis).

Usage (from the repository root, or any folder):
    python3 -I tools/import-musicbox-sounds.py --jar <mod_MusicBox.zip>

The jar is under .reference/ftb-retro/original/mods/ of the main checkout (an
agent worktree has none, so pass the main checkout's absolute path).
"""

import argparse
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

SOX = "/usr/bin/sox"
REPO = Path(__file__).resolve().parent.parent
TARGET = REPO / "src/main/resources/assets/good-old-times/sounds/musicbox"

# Entry inside the jar -> file under sounds/musicbox/.
COPIED = {
    "stillalive.ogg": "still_alive.ogg",
    "wantyougone.ogg": "want_you_gone.ogg",
}
CONVERTED = {
    "OOT_Secret.wav": "oot_secret.ogg",
}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--jar", required=True, type=Path, help="the original mod_MusicBox.zip")
    args = parser.parse_args()
    if not args.jar.is_file():
        print(f"missing jar: {args.jar}", file=sys.stderr)
        return 1
    TARGET.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(args.jar) as jar:
        for entry, name in COPIED.items():
            (TARGET / name).write_bytes(jar.read(entry))
            print(f"copied {entry} -> {name}")
        with tempfile.TemporaryDirectory() as scratch:
            for entry, name in CONVERTED.items():
                source = Path(scratch) / entry
                source.write_bytes(jar.read(entry))
                subprocess.run([SOX, str(source), "-C", "5", str(TARGET / name)], check=True)
                print(f"converted {entry} -> {name}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
