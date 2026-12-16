#!/usr/bin/env python3
"""Check the two lang files: valid JSON, no repeated key, same keys in both, no key lost since a commit.

Usage (from the root of the checkout):
    python3 -I tools/check-lang.py [--root <dir>] [--removed <key,key>] <base-ref>

`<base-ref>` is the commit whose keys must all still be there; `--removed` names those taken out on purpose.
One line per problem (`invalid`, `duplicate`, `only in en_us`, `only in pt_br`, `lost`) and exit 1;
`lang OK: <n> keys` and exit 0 when there is none; exit 2 on a usage error (unknown base, not a git checkout).
"""

import argparse
import json
import subprocess
import sys
from pathlib import Path

LANG = "src/main/resources/assets/good-old-times/lang/"
LANGUAGES = ("en_us", "pt_br")


def read_keys(text):
    """The keys of a lang file in file order, repeated ones included; ValueError when it is not a JSON object."""
    objects = []

    def keep(pairs):
        objects.append([key for key, _ in pairs])
        return dict(pairs)

    if not isinstance(json.loads(text, object_pairs_hook=keep), dict):
        raise ValueError("not a JSON object")
    return objects[-1]


def git(root, *arguments):
    return subprocess.run(["git", "-C", str(root), *arguments], capture_output=True)


def base_keys(root, ref, language):
    """The keys `ref` has for the language; none when the file did not exist there."""
    path = "./" + LANG + language + ".json"
    if not git(root, "ls-tree", ref, "--", path).stdout:
        return set()
    shown = git(root, "show", ref + ":" + path)
    if shown.returncode != 0:
        raise ValueError(shown.stderr.decode("utf-8", "replace").strip())
    return set(read_keys(shown.stdout.decode("utf-8")))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--root", type=Path, default=Path("."), help="root of the checkout (default: current directory)")
    parser.add_argument("--removed", default="", help="keys taken out on purpose, separated by commas")
    parser.add_argument("base", metavar="base-ref")
    options = parser.parse_args()
    if git(options.root, "rev-parse", "--verify", "--quiet", "--end-of-options", options.base + "^{commit}").returncode != 0:
        parser.error("no commit %r in %s" % (options.base, options.root))
    removed = {key.strip() for key in options.removed.split(",")}

    problems = []
    keys = {}
    for language in LANGUAGES:
        try:
            listed = read_keys((options.root / LANG / (language + ".json")).read_text(encoding="utf-8"))
        except (OSError, ValueError) as error:
            problems.append("invalid %s: %s" % (language, error))
            continue
        keys[language] = set(listed)
        problems += ["duplicate %s: %s" % (language, key) for key in sorted(keys[language]) if listed.count(key) > 1]
        try:
            before = base_keys(options.root, options.base, language)
        except ValueError as error:
            parser.error("%s.json of %s cannot be read: %s" % (language, options.base, error))
        problems += ["lost %s: %s" % (language, key) for key in sorted(before - keys[language] - removed)]
    if len(keys) == 2:
        english, portuguese = (keys[language] for language in LANGUAGES)
        problems += ["only in en_us: " + key for key in sorted(english - portuguese)]
        problems += ["only in pt_br: " + key for key in sorted(portuguese - english)]
    if problems:
        print("\n".join(problems))
        return 1
    print("lang OK: %d keys" % len(keys["en_us"]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
