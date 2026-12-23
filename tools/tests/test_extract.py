#!/usr/bin/env python3
"""Self-test of the extractors in tools/extract/.

Usage (from any folder):
    python3 -I tools/tests/test_extract.py [--reference <dir>] [case...]      (no case: every case)

<dir> holds decompiled-named/ (default <repo>/.reference/ftb-retro; an agent worktree has none, so pass the
main checkout's folder). A case whose input is not on this machine says so and is skipped. Exit 0 = every
case passed or was skipped, 1 = a case failed (the reason is printed), 2 = unknown case name.
"""

import argparse
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent.parent
DEFAULT_REFERENCE = REPO / ".reference/ftb-retro"
BEES = REPO / "tools/extract/forestry-bees.py"
FORESTRY = "decompiled-named/forestry-client-A-1.4.4.5-FTB/forestry"


class Failure(Exception):
    pass


class Skip(Exception):
    pass


def expect(what, got, wanted):
    if got != wanted:
        raise Failure(f"{what}: got {got}, expected {wanted}")


def execute(script, *arguments):
    return subprocess.run([sys.executable, "-I", str(script), *map(str, arguments)], capture_output=True, text=True)


def run(script, *arguments):
    done = execute(script, *arguments)
    if done.returncode:
        raise Failure(f"{script.name} exited {done.returncode}: {done.stderr.strip()[-600:]}")
    return done.stdout


def without_reference(script, folder, *arguments):
    """The script says so and exits 0, writing nothing, where .reference/ is missing."""
    out = folder / "nothing"
    printed = run(script, "--reference", folder / "absent", *arguments, out)
    expect(f"{script.name} lines without a reference", len(printed.splitlines()), 1)
    expect(f"{script.name} wrote without a reference", out.exists(), False)


def bees(options, folder):
    without_reference(BEES, folder)
    if not options.reference.is_dir():
        raise Skip(f"no reference at {options.reference}")
    first, second = folder / "bees-1.json", folder / "bees-2.json"
    run(BEES, "--reference", options.reference, first)
    run(BEES, "--reference", options.reference, second)
    counts = {key: len(value) for key, value in json.loads(first.read_text(encoding="utf-8")).items()}
    expect("counts", counts, {"species": 32, "alleles": 66, "mutations": 40, "never_registered": 5, "hives": 6, "climate": 23})
    expect("same bytes in two runs", first.read_bytes() == second.read_bytes(), True)

    # a statement the parser does not know, put at the start of a table method, is an error and not a silent loss
    shutil.copytree(options.reference / FORESTRY, folder / "changed" / FORESTRY)
    table = folder / "changed" / FORESTRY / "apiculture/genetics/SpeciesTemplates.java"
    text = table.read_text(encoding="utf-8")
    head = "getDefaultTemplate() {\n"
    expect("places to put the unknown statement", text.count(head), 1)
    table.write_text(text.replace(head, head + "      unknownStatement();\n"), encoding="utf-8")
    failed = execute(BEES, "--reference", folder / "changed", folder / "changed.json")
    expect("an unknown statement fails", failed.returncode != 0 and "unknownStatement" in failed.stderr, True)


CASES = {"bees": bees}


def main(argv):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--reference", type=Path, default=DEFAULT_REFERENCE, help="folder with decompiled-named/")
    parser.add_argument("cases", nargs="*", metavar="case", help=", ".join(CASES))
    options = parser.parse_args(argv)
    unknown = [name for name in options.cases if name not in CASES]
    if unknown:
        print(f"unknown case: {', '.join(unknown)} (known: {', '.join(CASES)})", file=sys.stderr)
        return 2
    failed = 0
    for name in options.cases or CASES:
        with tempfile.TemporaryDirectory() as folder:
            try:
                CASES[name](options, Path(folder))
                print(f"ok   {name}")
            except Skip as reason:
                print(f"skip {name}: {reason}")
            except Failure as reason:
                failed += 1
                print(f"FAIL {name}: {reason}", file=sys.stderr)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
