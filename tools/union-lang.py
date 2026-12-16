#!/usr/bin/env python3
"""Resolve the lang conflicts of a merge in progress and check the merged lang files, conflict or not.

Usage (from the root of the checkout, or with its folder as the argument):
    python3 -I tools/union-lang.py [--decided <key,key>] [<worktree>]

What the merge must give is decided key by key against the merge base of HEAD and MERGE_HEAD: what only one
side added, removed or reworded is taken, what both did alike is taken, and anything else is a clash for a person.
Each conflict block of en_us.json and pt_br.json becomes our lines followed by theirs, without those the rule
leaves out, and the commas are repaired. The files are written only when both hold exactly the expected
entries, with no key repeated, and both languages have the same keys. Otherwise nothing is written, the keys
concerned are printed and the exit is 1; so it is, with no key, when the merge has several bases. After a person settles a clash in the files, `--decided` names its keys:
they keep what the files say (a key that does not clash is refused there). Nothing is staged or committed. Exit 2 = usage error (no merge in progress).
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


def refuse_keys(problem, keys):
    if keys:
        raise Refused("%s: %s" % (problem, ", ".join(sorted(keys))))


def read_entries(text, what, repeats_allowed=False):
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
    if not repeats_allowed:
        refuse_keys("%s repeats" % what, {key for key in keys if keys.count(key) > 1})
    return entries


def git(root, *arguments):
    """What git prints; Refused when it fails."""
    done = subprocess.run(["git", "-C", str(root), *arguments], capture_output=True)
    if done.returncode != 0:
        raise Refused("git %s failed: %s" % (" ".join(arguments), done.stderr.decode("utf-8", "replace").strip()))
    return done.stdout.decode("utf-8")


def read_commit(root, commit, language):
    """The entries a commit has; a key it repeats counts with its last value, as in the game."""
    return read_entries(git(root, "show", "%s:./%s%s.json" % (commit, LANG, language)), "%s.json of %s" % (language, commit), True)


def merge_base(root):
    """The merge base, "" when the histories share no commit; Refused when there are several."""
    found = subprocess.run(["git", "-C", str(root), "merge-base", "--all", "HEAD", "MERGE_HEAD"], capture_output=True)
    if found.returncode not in (0, 1):
        raise Refused("git merge-base failed: %s" % found.stderr.decode("utf-8", "replace").strip())
    bases = found.stdout.decode("utf-8").split()
    if len(bases) > 1:
        raise Refused("the merge has several bases (%s): resolve the lang files and commit the merge by hand" % ", ".join(bases))
    return "".join(bases)


def read_base(root, base, language):
    """The entries of the merge base; none when there is no base or the file did not exist yet."""
    if not base or not git(root, "ls-tree", base, "--", "./%s%s.json" % (LANG, language)):
        return {}
    return read_commit(root, base, language)


def expected_entries(base, ours, theirs):
    """What the merge must hold, and the keys that clash: a side that left a key as in `base` follows the other."""
    expected = {}
    clashes = set()
    for key in base.keys() | ours.keys() | theirs.keys():
        before, our, their = base.get(key), ours.get(key), theirs.get(key)  # None: the key is not there
        if our != their and before not in (our, their):
            clashes.add(key)
        value = their if our == before else our
        if value is not None:
            expected[key] = value
    return expected, clashes


def left_out(line, expected, decided):
    """Whether a line of a conflict block is an entry that the merge must not hold."""
    try:
        entry = json.loads("{" + line.strip().rstrip(",") + "}")
    except ValueError:
        return False
    return any(key not in decided and expected.get(key) != value for key, value in entry.items())


def keep_both_sides(text, expected, decided):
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
        elif part is None:
            kept.append(line)
        elif part != "base" and not left_out(line, expected, decided):
            entry = line.strip().rstrip(",")
            if part == "ours":
                ours.add(entry)
            if part == "ours" or entry not in ours:
                kept.append(line)
    return "".join(kept)


def repair_commas(text):
    """One comma between two entries, none after the last."""
    text = re.sub(r'"[ \t]*\n(\s*")', r'",\n\1', text)
    return re.sub(r'",(\s*\n\s*\})', r'"\1', text)


def compare(root, language, base):
    """The expected entries and the clashes of one language."""
    ours, theirs = (read_commit(root, commit, language) for commit in ("HEAD", "MERGE_HEAD"))
    return expected_entries(read_base(root, base, language), ours, theirs)


def resolve(root, language, expected, clashes, decided):
    """The path, resolved text and entries of one language."""
    path = root / LANG / (language + ".json")
    refuse_keys("%s.json: the two sides clash, settle by hand" % language, clashes - decided)
    try:
        text = repair_commas(keep_both_sides(path.read_bytes().decode("utf-8"), expected, decided))
    except (OSError, UnicodeDecodeError) as error:
        raise Refused("%s.json cannot be read: %s" % (language, error))
    merged = read_entries(text, "the merged %s.json" % language)
    refuse_keys("the merged %s.json lost" % language, expected.keys() - merged.keys() - decided)
    refuse_keys("the merged %s.json still has" % language, merged.keys() - expected.keys() - decided)
    refuse_keys("the merged %s.json has another value for" % language,
                {key for key in merged.keys() & expected.keys() - decided if merged[key] != expected[key]})
    return path, text, merged


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--decided", default="", help="keys a person settled in the files, separated by commas")
    parser.add_argument("worktree", nargs="?", type=Path, default=Path("."), help="default: current directory")
    options = parser.parse_args()
    root = options.worktree
    merging = subprocess.run(["git", "-C", str(root), "rev-parse", "--verify", "--quiet", "MERGE_HEAD"], capture_output=True)
    if merging.returncode != 0:
        parser.error("no merge in progress in %s" % root)
    decided = {key.strip() for key in options.decided.split(",")} - {""}
    try:
        base = merge_base(root)
        compared = {language: compare(root, language, base) for language in LANGUAGES}
        # A clash of one language may need the other changed too, so its key counts as decided in both.
        refuse_keys("--decided names keys that do not clash", decided.difference(*(clashes for _, clashes in compared.values())))
    except Refused as refused:
        print("union-lang: %s" % refused)
        return 1
    resolved = []
    problems = []
    for language, (expected, clashes) in compared.items():
        try:
            resolved.append(resolve(root, language, expected, clashes, decided))
        except Refused as refused:
            problems.append(str(refused))
    if not problems:
        english, portuguese = (entries.keys() for _, _, entries in resolved)
        if english != portuguese:
            problems.append("only one language has: " + ", ".join(sorted(english ^ portuguese)))
    if problems:
        print("\n".join("union-lang: " + problem for problem in problems))
        return 1
    for path, text, entries in resolved:
        path.write_bytes(text.encode("utf-8"))
        print("%s: %d keys" % (path.name, len(entries)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
