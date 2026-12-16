#!/usr/bin/env python3
"""Resolve the lang conflicts of a merge in progress by keeping the lines of both sides.

Usage (from the root of the checkout, or with its folder as the argument):
    python3 -I tools/union-lang.py [<worktree>]

Each conflict block of en_us.json and pt_br.json becomes our lines followed by theirs (a line both sides have
is kept once) and the commas are repaired. The files are written only when each one is exactly the union of
HEAD and MERGE_HEAD, no key has two values or appears twice, and both languages have the same keys.
Otherwise nothing is written, the keys concerned are printed and the exit is 1: a key that one side removed
or gave a new value is resolved by hand. Nothing is staged or committed. Exit 2 = usage error.
"""

import argparse
import json
import re
import subprocess
import sys
from pathlib import Path

LANG = "src/main/resources/assets/good-old-times/lang/"
LANGUAGES = ("en_us", "pt_br")


class Refused(Exception):
    pass


def read_entries(text, what):
    """The entries of a lang file; Refused when it is not a JSON object or repeats a key."""
    objects = []

    def keep(pairs):
        objects.append(pairs)
        return dict(pairs)

    try:
        entries = json.loads(text, object_pairs_hook=keep)
    except ValueError as error:
        raise Refused("%s is not valid JSON: %s" % (what, error))
    if not isinstance(entries, dict):
        raise Refused("%s is not a JSON object" % what)
    keys = [key for key, _ in objects[-1]]
    refuse_keys("%s repeats" % what, {key for key in keys if keys.count(key) > 1})
    return entries


def refuse_keys(problem, keys):
    if keys:
        raise Refused("%s: %s" % (problem, ", ".join(sorted(keys))))


def read_side(root, ref, language):
    shown = subprocess.run(["git", "-C", str(root), "show", "%s:./%s%s.json" % (ref, LANG, language)], capture_output=True)
    if shown.returncode != 0:
        raise Refused("%s.json of %s cannot be read: %s" % (language, ref, shown.stderr.decode("utf-8", "replace").strip()))
    return read_entries(shown.stdout.decode("utf-8"), "%s.json of %s" % (language, ref))


def keep_both_sides(text):
    """The text with every conflict block replaced by our lines, then those of theirs that ours does not have."""
    kept = []
    ours = set()
    part = None  # inside a conflict block: "ours", "base" (diff3 styles only) or "theirs"
    for line in text.splitlines(keepends=True):
        if line.startswith("<<<<<<< "):
            part, ours = "ours", set()
        elif part == "ours" and line.startswith("||||||| "):
            part = "base"
        elif part in ("ours", "base") and line.rstrip("\n") == "=======":
            part = "theirs"
        elif part == "theirs" and line.startswith(">>>>>>> "):
            part = None
        elif part != "base":
            entry = line.strip().rstrip(",")
            if part == "ours":
                ours.add(entry)
            if part != "theirs" or entry not in ours:
                kept.append(line)
    return "".join(kept)


def repair_commas(text):
    """One comma between two entries, none after the last."""
    text = re.sub(r'"[ \t]*\n(\s*")', r'",\n\1', text)
    return re.sub(r'",(\s*\n\s*\})', r'"\1', text)


def resolve(root, language):
    """The path, resolved text and entries of one language."""
    path = root / LANG / (language + ".json")
    try:
        text = repair_commas(keep_both_sides(path.read_bytes().decode("utf-8")))
    except (OSError, UnicodeDecodeError) as error:
        raise Refused("%s.json cannot be read: %s" % (language, error))
    ours, theirs = (read_side(root, ref, language) for ref in ("HEAD", "MERGE_HEAD"))
    refuse_keys("%s.json has two values for" % language, {key for key in ours.keys() & theirs.keys() if ours[key] != theirs[key]})
    merged = read_entries(text, "the merged %s.json" % language)
    union = {**ours, **theirs}
    refuse_keys("the merged %s.json is not the union of both sides" % language,
                {key for key in merged.keys() | union.keys() if merged.get(key) != union.get(key)})
    return path, text, merged


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("worktree", nargs="?", type=Path, default=Path("."), help="default: current directory")
    root = parser.parse_args().worktree
    merging = subprocess.run(["git", "-C", str(root), "rev-parse", "--verify", "--quiet", "MERGE_HEAD"], capture_output=True)
    if merging.returncode != 0:
        parser.error("no merge in progress in %s" % root)
    try:
        resolved = [resolve(root, language) for language in LANGUAGES]
        english, portuguese = (entries.keys() for _, _, entries in resolved)
        refuse_keys("only one language has", english ^ portuguese)
    except Refused as refused:
        print("union-lang: %s" % refused)
        return 1
    for path, text, entries in resolved:
        path.write_bytes(text.encode("utf-8"))
        print("%s: %d keys" % (path.name, len(entries)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
