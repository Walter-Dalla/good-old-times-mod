#!/usr/bin/env python3
"""Lists the names of the words of the original system disk of RedPower 2, and nothing else of it.

Reads redforth.img of the modpack copy under .reference/ and writes tools/redpower-forth/words.txt: one name per line,
from the newest word to the oldest, the order in which the word WORDS shows them.
Run it from any folder: python3 -I tools/extract/redpower-forth-words.py [--reference <dir>] [--check]

--check writes nothing and exits 1 when the list differs. <dir> holds decompiled-named/ (default
<repo>/.reference/ftb-retro; an agent worktree has none, so pass the main checkout's folder); when it is absent the
script says so and exits 0. Python 3 standard library only.

Where the list begins and how a header is made was learned by typing into the running system: "VOCAB U." gives the cell
with the newest word, "' DUP U." and "' DUP >NAME U." give a word and its name. A header is a zero, the name, a zero, one
byte and the address of the word before; the word follows. The script stops when the list does not end at 0, when a name
is not made of printable characters, and when the cell it began at is not the one the word VOCAB stands for.
"""
import argparse
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
IMAGE = "decompiled-named/RedPowerControl-2.0pr5b2/eloraam/control/redforth.img"
LIST = ROOT / "tools/redpower-forth/words.txt"
# Where the boot program puts the disk in the memory, and the cell of VOCAB.
LOADED_AT = 0x500
NEWEST = 4293
# What is before the cell of a variable, from the start of its word.
VARIABLE = 3


def names(image):
    def word(address):
        at = address - LOADED_AT
        if not 0 <= at <= len(image) - 2:
            sys.exit("redpower-forth-words.py: outside the image: %d" % address)
        return image[at] | image[at + 1] << 8

    found = {}
    newest = here = word(NEWEST)
    while here:
        end = here - 4 - LOADED_AT
        start = image.rfind(b"\0", 0, end) + 1
        name = image[start:end]
        if end < 1 or image[end] != 0 or not name or not all(33 <= letter < 127 for letter in name):
            sys.exit("redpower-forth-words.py: no header before %d" % here)
        name = name.decode("ascii")
        if name in found:
            sys.exit("redpower-forth-words.py: twice in the list: " + name)
        found[name] = here
        older = word(here - 2)
        if older >= here:
            sys.exit("redpower-forth-words.py: the list goes forward at " + name)
        here = older
    if found.get("VOCAB") != NEWEST - VARIABLE:
        sys.exit("redpower-forth-words.py: %d is not the cell of VOCAB, the list from %d is not to be trusted" % (NEWEST, newest))
    return list(found)


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--reference", type=Path, default=ROOT / ".reference/ftb-retro")
    parser.add_argument("--check", action="store_true")
    options = parser.parse_args()
    if not options.reference.is_dir():
        print("redpower-forth-words: %s is absent, nothing done" % options.reference)
        return 0
    found = names((options.reference / IMAGE).read_bytes())
    text = "".join(name + "\n" for name in found)
    if options.check:
        same = LIST.is_file() and LIST.read_text() == text
        print("forth words %s: %d" % ("OK" if same else "differ from " + str(LIST), len(found)))
        return 0 if same else 1
    LIST.write_text(text)
    print("%s: %d words" % (LIST, len(found)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
