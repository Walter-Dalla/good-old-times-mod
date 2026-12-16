#!/usr/bin/env bash
# Finish a merge in progress whose conflicts are only in the lang files and in src/main/generated.
#   tools/finish-merge.sh [--no-datagen] [--decided <key,key>]        (at the root of the worktree)
# Any other conflicted file: prints "BY HAND: <files>", exit 1, nothing touched.
# Otherwise: the lang files resolved and checked against both sides, in conflict or not (tools/union-lang.py),
# our side of the conflicted generated files, datagen, the merge commit with its prepared message and datagen
# again (it must change nothing). Last line: "MERGED <hash>".
# --decided names the lang keys a person settled after union-lang.py reported them as a clash.
# --no-datagen skips both datagen runs; the generated files then stay as merged, to be regenerated later.
# A failure before the commit leaves the merge in progress: fix the cause and run it again.
# Gradle output: build/finish-merge-datagen.log. Exit 2 = usage error.
set -euo pipefail

datagen=yes
decided=
while [ "$#" -gt 0 ]; do
  case "$#:$1" in
    *:--no-datagen) datagen=no; shift ;;
    1:--decided) echo "finish-merge: --decided needs the keys" >&2; exit 2 ;;
    *:--decided) decided="$2"; shift 2 ;;
    *) echo "usage: tools/finish-merge.sh [--no-datagen] [--decided <key,key>]" >&2; exit 2 ;;
  esac
done
tools="$(cd "$(dirname "$0")" && pwd)"
lang=src/main/resources/assets/good-old-times/lang
generated=src/main/generated
log=build/finish-merge-datagen.log

[ -z "$(git rev-parse --show-prefix)" ] || { echo "finish-merge: run it at the root of the worktree" >&2; exit 2; }
git rev-parse --verify --quiet MERGE_HEAD >/dev/null || { echo "finish-merge: no merge in progress" >&2; exit 2; }

conflicted() {
  git -c core.quotePath=false diff --name-only --diff-filter=U -- "$@"
}

# Datagen skips a file whose hash in the committed .cache is the one it would write, without looking at the
# file itself: after a merge the two may disagree, so the cache goes first and every file is written again.
# When datagen fails the cache is put back. The argument says in what state that leaves the merge.
run_datagen() {
  local kept=build/finish-merge-cache
  mkdir -p build
  rm -rf "$kept"
  if [ -d "$generated/.cache" ]; then mv "$generated/.cache" "$kept"; fi
  if ! scripts/gw --fresh runDatagen -q >"$log" 2>&1; then
    if [ -d "$kept" ]; then
      rm -rf "$generated/.cache"
      mv "$kept" "$generated/.cache"
    fi
    echo "finish-merge: runDatagen failed, see $log; $1" >&2
    exit 1
  fi
  rm -rf "$kept"
}

by_hand="$(conflicted . ":(exclude)$lang/en_us.json" ":(exclude)$lang/pt_br.json" ":(exclude)$generated")"
if [ -n "$by_hand" ]; then
  echo "BY HAND: ${by_hand//$'\n'/ }"
  exit 1
fi

python3 -I "$tools/union-lang.py" --decided="$decided" .
git add -- "$lang/en_us.json" "$lang/pt_br.json"

# Each git answer goes to a variable first: a git that fails inside a test or a pipe would go unseen.
files="$(conflicted "$generated")"
while IFS= read -r file; do
  [ -n "$file" ] || continue
  ours="$(git ls-files --stage -- "$file" | sed -n '/^[0-9]* [0-9a-f]* 2\t/p')"
  if [ -n "$ours" ]; then
    git checkout -q --ours -- "$file"
    git add -- "$file"
  else # our side does not have the file
    git rm -q --cached -- "$file"
    rm -f -- "$file"
  fi
done <<<"$files"

if [ "$datagen" = yes ]; then
  run_datagen "the merge is not committed: fix the cause and run this again"
  git add -- "$generated"
fi

git commit -q --no-edit

if [ "$datagen" = yes ]; then
  run_datagen "the merge is already committed ($(git rev-parse HEAD)), only the check that datagen changes nothing is missing"
  changed="$(git status --porcelain -- "$generated")"
  if [ -n "$changed" ]; then
    echo "finish-merge: merge committed, but a second runDatagen changes $generated:" >&2
    sed -n 1,10p <<<"$changed" >&2
    exit 1
  fi
fi

echo "MERGED $(git rev-parse HEAD)"
