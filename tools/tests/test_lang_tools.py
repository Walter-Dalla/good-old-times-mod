#!/usr/bin/env python3
"""Self-test of the lang tools: tools/check-lang.py, tools/union-lang.py and tools/finish-merge.sh.

Usage (from any folder):
    python3 -I tools/tests/test_lang_tools.py [case...]      (no argument: every case)

Each case runs the tool on a throwaway git repository in a temporary folder, with two small lang files;
datagen is a stand-in `scripts/gw`, Gradle never runs.
Exit 0 = every case passed, 1 = a case failed, 2 = unknown case name.
"""

import json
import os
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

TOOLS = Path(__file__).resolve().parent.parent
LANG = "src/main/resources/assets/good-old-times/lang/"
EN = LANG + "en_us.json"
PT = LANG + "pt_br.json"
GENERATED = "src/main/generated/data/table.json"
GENERATED_GONE = "src/main/generated/data/gone.json"
JAVA = "src/main/java/Block.java"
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

    def start_merge(self, ours, theirs, style="merge"):
        """Commit what `ours` and `theirs` write, each on its own branch, and start a merge that must conflict."""
        self.git("config", "merge.conflictStyle", style)
        self.git("checkout", "-q", "-b", "lane")
        theirs()
        self.commit("theirs")
        self.git("checkout", "-q", "main")
        ours()
        self.commit("ours")
        done = self.run("git", "merge", "--no-edit", "lane")
        expect((done.returncode, self.merging()), (1, True), "the merge stops on a conflict")

    def merging(self):
        return self.run("git", "rev-parse", "--verify", "--quiet", "MERGE_HEAD").returncode == 0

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


def union_ok(repository):
    ours = [("a", "A"), ("b", "B"), ("c", "C"), ("e", "E")]
    theirs = [("a", "A"), ("b", "B"), ("d", "D")]
    start = repository.git("rev-parse", "HEAD")
    for style in ("merge", "diff3"):
        repository.start_merge(lambda: repository.write_lang(ours), lambda: repository.write_lang(theirs), style)
        done = repository.python("union-lang.py")
        expect((done.returncode, done.stdout.splitlines()), (0, ["en_us.json: 5 keys", "pt_br.json: 5 keys"]), "union-lang, " + style)
        for path in (EN, PT):
            expect(repository.read(path), lang_text(ours + [("d", "D")]), "%s, %s" % (path, style))
        expect(repository.git("diff", "--name-only", "--diff-filter=U").splitlines(), [EN, PT], "nothing is staged, " + style)
        repository.git("merge", "--abort")
        repository.git("reset", "-q", "--hard", start)
        repository.git("branch", "-q", "-D", "lane")
    expect(repository.python("union-lang.py").returncode, 2, "no merge in progress")


def union_clash(repository):
    repository.start_merge(lambda: repository.write_lang([("a", "A"), ("b", "B"), ("c", "C")]),
                           lambda: repository.write_lang([("a", "A"), ("b", "B"), ("c", "another")], [("a", "A"), ("b", "B"), ("c", "C")]))
    before = [repository.read(path) for path in (EN, PT)]
    done = repository.python("union-lang.py", repository.root)
    expect((done.returncode, done.stdout), (1, "union-lang: en_us.json: the two sides clash, settle by hand: c\n"), "union-lang")
    expect([repository.read(path) for path in (EN, PT)], before, "the lang files")


def write_side(repository, name, files):
    """One side of a merge: the key `name` in both languages and the given files."""
    repository.write_lang([("a", "A"), ("b", "B"), (name, name)])
    for path, text in files.items():
        repository.write(path, text)


def finish_ok(repository):
    repository.write(GENERATED, "start\n")
    repository.write(GENERATED_GONE, "start\n")
    repository.commit("generated files")

    def ours():
        write_side(repository, "ours", {GENERATED: "ours\n"})
        (repository.root / GENERATED_GONE).unlink()

    repository.start_merge(ours, lambda: write_side(repository, "theirs", {GENERATED: "theirs\n", GENERATED_GONE: "theirs\n"}))
    sides = [repository.git("rev-parse", ref) for ref in ("HEAD", "MERGE_HEAD")]
    done = repository.run("bash", TOOLS / "finish-merge.sh", "--no-datagen")
    expect((done.returncode, done.stderr), (0, ""), "finish-merge")
    expect(done.stdout.splitlines()[-1], "MERGED " + repository.git("rev-parse", "HEAD"), "the last line")
    expect(repository.git("rev-parse", "HEAD^1", "HEAD^2").splitlines(), sides, "the parents of the merge")
    expect(repository.git("log", "-1", "--format=%s"), "Merge branch 'lane'", "the prepared message")
    expect(repository.git("status", "--porcelain"), "", "everything is committed")
    for path in (EN, PT):
        expect(list(json.loads(repository.read(path))), ["a", "b", "ours", "theirs"], path)
    expect(repository.read(GENERATED), "ours\n", "the generated file")
    expect((repository.root / GENERATED_GONE).exists(), False, "the generated file our side removed is there")
    expect(repository.run("bash", TOOLS / "finish-merge.sh", "--no-datagen").returncode, 2, "no merge in progress")


def finish_by_hand(repository):
    repository.write(JAVA, "start\n")
    repository.write(GENERATED, "start\n")
    repository.commit("a Java file")
    repository.start_merge(lambda: write_side(repository, "ours", {JAVA: "ours\n", GENERATED: "ours\n"}),
                           lambda: write_side(repository, "theirs", {JAVA: "theirs\n", GENERATED: "theirs\n"}))
    head = repository.git("rev-parse", "HEAD")
    before = repository.git("status", "--porcelain"), [repository.read(path) for path in (EN, PT, JAVA, GENERATED)]
    done = repository.run("bash", TOOLS / "finish-merge.sh", "--no-datagen")
    expect((done.returncode, done.stdout), (1, "BY HAND: %s\n" % JAVA), "finish-merge")
    expect((repository.merging(), repository.git("rev-parse", "HEAD")), (True, head), "the merge is still in progress")
    after = repository.git("status", "--porcelain"), [repository.read(path) for path in (EN, PT, JAVA, GENERATED)]
    expect(after, before, "nothing is touched")


def finish_datagen(repository):
    """With datagen: what it writes is in the merge commit, and a run that fails or never settles is an error."""
    def merge_with(datagen):
        start = repository.git("rev-parse", "HEAD")
        repository.write("scripts/gw", "#!/bin/sh\necho noise\n" + datagen)
        (repository.root / "scripts/gw").chmod(0o755)
        repository.write(GENERATED, "start\n")
        repository.write(".gitignore", "build/\n")
        repository.commit("datagen")
        repository.start_merge(lambda: write_side(repository, "ours", {GENERATED: "ours\n"}),
                               lambda: write_side(repository, "theirs", {GENERATED: "theirs\n"}))
        done = repository.run("bash", TOOLS / "finish-merge.sh")
        outcome = done.returncode, "MERGED" in done.stdout, "noise" in done.stdout + done.stderr, repository.merging()
        committed = None if repository.merging() else repository.git("show", "HEAD:" + GENERATED)
        repository.git("reset", "-q", "--hard", start)
        repository.git("branch", "-q", "-D", "lane")
        return outcome, committed

    expect(merge_with("echo $* > %s\n" % GENERATED), ((0, True, False, False), "--fresh runDatagen -q"), "a datagen that settles")
    expect(merge_with("echo again >> %s\n" % GENERATED), ((1, False, False, False), "ours\nagain"), "a datagen that never settles")
    expect(merge_with("exit 1\n"), ((1, False, False, True), None), "a datagen that fails")


def finish_git_fails(repository):
    """A git diff that fails on the generated files stops the script: they are never skipped in silence."""
    repository.write(GENERATED, "start\n")
    repository.write("scripts/gw", "#!/bin/sh\n")
    (repository.root / "scripts/gw").chmod(0o755)
    repository.commit("a generated file and a datagen that changes nothing")
    repository.start_merge(lambda: write_side(repository, "ours", {GENERATED: "ours\n"}),
                           lambda: write_side(repository, "theirs", {GENERATED: "theirs\n"}))
    with tempfile.TemporaryDirectory() as folder:
        stand_in = Path(folder) / "git"
        stand_in.write_text('#!/bin/sh\ncase "$*" in *"diff --name-only"*"-- src/main/generated") exit 128 ;; esac\n'
                            'exec "%s" "$@"\n' % shutil.which("git"), encoding="utf-8")
        stand_in.chmod(0o755)
        done = repository.run("env", "PATH=%s%s%s" % (folder, os.pathsep, os.environ["PATH"]),
                              "bash", TOOLS / "finish-merge.sh")
    expect((done.returncode, "MERGED" in done.stdout, repository.merging()), (128, False, True), "finish-merge")
    expect(repository.git("diff", "--name-only", "--diff-filter=U"), GENERATED, "the file is still in conflict")


CASES = {case.__name__: case for case in (check_ok, check_duplicate, check_parity, check_lost, check_removed_allowed,
                                          union_ok, union_clash, finish_ok, finish_by_hand, finish_datagen,
                                          finish_git_fails)}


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
