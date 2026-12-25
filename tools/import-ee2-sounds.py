#!/usr/bin/env python3
"""Imports the sounds of the original Equivalent Exchange 2 jar into the mod's sounds folder.

Sounds of the original material are reused (docs/modpack/README.md, rule for the
original material). The originals are already Ogg Vorbis, so they are copied byte
for byte. Only the sounds the mod plays are listed. Python 3 standard library only.

Usage (from the repository root, or any folder):
    python3 -I tools/import-ee2-sounds.py --jar <EE2ClientV1.4.6.7.jar>          write the files
    python3 -I tools/import-ee2-sounds.py --jar <EE2ClientV1.4.6.7.jar> --check  exit 1 if a committed
                                                                                 file differs or is missing

The jar is under .reference/ftb-retro/original/mods/ of the main checkout (an
agent worktree has none, so pass the main checkout's absolute path).
"""

import argparse
import sys
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
TARGET = REPO / "src/main/resources/assets/good-old-times/sounds/ee2"

# Names under ee/sound/ in the jar and under sounds/ee2/.
NAMES = ("transmute", "chargetick", "flash", "break", "heal", "destruct", "gust", "kinesis", "launch", "nova",
         "philball", "tock", "wall", "waterball", "wind")


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--jar", required=True, type=Path, help="the original EE2ClientV1.4.6.7.jar")
    parser.add_argument("--check", action="store_true", help="compare with the committed files instead of writing")
    args = parser.parse_args()
    if not args.jar.is_file():
        print(f"missing jar: {args.jar}", file=sys.stderr)
        return 1
    stale = []
    with zipfile.ZipFile(args.jar) as jar:
        for name in NAMES:
            data = jar.read(f"ee/sound/{name}.ogg")
            path = TARGET / f"{name}.ogg"
            if args.check:
                if not path.is_file() or path.read_bytes() != data:
                    stale.append(path.name)
                continue
            TARGET.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
            print(f"copied ee/sound/{name}.ogg")
    if args.check:
        for name in stale:
            print(f"differs: {name}", file=sys.stderr)
        if stale:
            return 1
        print(f"ee2 sounds OK: {len(NAMES)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
