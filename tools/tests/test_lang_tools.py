#!/usr/bin/env python3
"""Self-test of the lang tools: tools/check-lang.py.

Usage (from any folder):
    python3 -I tools/tests/test_lang_tools.py [case...]      (no argument: every case)

Each case runs the tool on a throwaway git repository in a temporary folder, with two small lang files.
Exit 0 = every case passed, 1 = a case failed, 2 = unknown case name.
"""

import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path

TOOLS = Path(__file__).resolve().parent.parent
LANG = "src/main/resources/assets/good-old-times/lang/"
EN = LANG + "en_us.json"
PT = LANG + "pt_br.json"
# The owner's git settings (signing, hooks, conflict style) stay out of the throwaway repositories,
# and so do the variables git sets when this runs from a hook.
ENVIRONMENT = {name: value for name, value in os.environ.items() if not name.startswith("GIT_")}
ENVIRONMENT.update(GIT_CONFIG_GLOBAL=os.devnull, GIT_CONFIG_SYSTEM=os.devnull)


class Failure(Exception):
    pass


def expect(actual, expected, what):
    if actual != expected:
        raise Failure("%s: expected %r, got %r" % (what, expected, actual))


def lang_text(entries):
    """A lang file as the repository writes it: one key per line, tabs, pairs as given (repeats included)."""
    lines = ["\t%s: %s" % (json.dumps(key), json.dumps(value, ensure_ascii=False)) for key, value in entries]
    return "{\n" + ",\n".join(lines) + "\n}\n"


class Repository:
    """A throwaway repository whose first commit has the keys `a` and `b` in both languages."""

    def __init__(self, folder):
        self.root = Path(folder)
        self.git("init", "-q", "-b", "main")
        self.git("config", "user.name", "test")
        self.git("config", "user.email", "test@localhost")
        self.write_lang([("a", "A"), ("b", "B")])
        self.commit("start")

    def run(self, *command):
        return subprocess.run([str(part) for part in command], cwd=self.root, env=ENVIRONMENT, capture_output=True,
                              text=True, encoding="utf-8")

    def git(self, *arguments):
        done = self.run("git", *arguments)
        if done.returncode != 0:
            raise Failure("git %s failed: %s" % (" ".join(arguments), done.stderr.strip()))
        return done.stdout.strip()

    def python(self, tool, *arguments):
        return self.run(sys.executable, "-I", TOOLS / tool, *arguments)

    def write(self, path, text):
        (self.root / path).parent.mkdir(parents=True, exist_ok=True)
        (self.root / path).write_bytes(text.encode("utf-8"))

    def read(self, path):
        return (self.root / path).read_bytes().decode("utf-8")

    def write_lang(self, english, portuguese=None):
        self.write(EN, lang_text(english))
        self.write(PT, lang_text(english if portuguese is None else portuguese))

    def commit(self, message):
        self.git("add", "-A")
        self.git("commit", "-q", "-m", message)

    def check(self, code, output, *arguments):
        done = self.python("check-lang.py", *arguments)
        expect((done.returncode, done.stdout.splitlines()), (code, output), "check-lang " + " ".join(arguments))


def check_ok(repository):
    repository.check(0, ["lang OK: 2 keys"], "HEAD")
    repository.write_lang([("a", "A"), ("b", "B"), ("c", "C")])
    repository.check(0, ["lang OK: 3 keys"], "HEAD")
    repository.check(2, [], "no-such-ref")
    repository.check(2, [])


def check_duplicate(repository):
    repository.write_lang([("a", "A"), ("b", "B"), ("a", "A")], [("a", "A"), ("b", "B")])
    repository.check(1, ["duplicate en_us: a"], "HEAD")
    repository.write(EN, "{\n<<<<<<< HEAD\n}\n")
    done = repository.python("check-lang.py", "HEAD")
    expect((done.returncode, done.stdout.startswith("invalid en_us: ")), (1, True), "a file that is not JSON")


def check_parity(repository):
    repository.write_lang([("a", "A"), ("b", "B"), ("c", "C")], [("a", "A"), ("b", "B"), ("d", "D")])
    repository.check(1, ["only in en_us: c", "only in pt_br: d"], "HEAD")


def check_lost(repository):
    repository.write_lang([("a", "A")])
    repository.check(1, ["lost en_us: b", "lost pt_br: b"], "HEAD")
    repository.commit("without b")
    repository.check(0, ["lang OK: 1 keys"], "HEAD")
    repository.check(1, ["lost en_us: b", "lost pt_br: b"], "HEAD~1")


def check_removed_allowed(repository):
    repository.write_lang([("c", "C")])
    repository.check(1, ["lost en_us: a", "lost pt_br: a"], "--removed", "b", "HEAD")
    repository.check(0, ["lang OK: 1 keys"], "--removed", "a,b", "HEAD")


CASES = {case.__name__: case for case in (check_ok, check_duplicate, check_parity, check_lost, check_removed_allowed)}


def main():
    names = sys.argv[1:] or list(CASES)
    unknown = [name for name in names if name not in CASES]
    if unknown:
        print("unknown case: %s (cases: %s)" % (", ".join(unknown), ", ".join(CASES)), file=sys.stderr)
        return 2
    failed = 0
    for name in names:
        with tempfile.TemporaryDirectory() as folder:
            try:
                CASES[name](Repository(folder))
                print("ok      " + name)
            except Failure as failure:
                failed += 1
                print("FAILED  %s: %s" % (name, failure))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
