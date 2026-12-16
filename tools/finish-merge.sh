#!/usr/bin/env bash
# Finish a merge in progress whose conflicts are only in the lang files and in src/main/generated.
#   tools/finish-merge.sh [--no-datagen]        (at the root of the worktree)
# Any other conflicted file: prints "BY HAND: <files>", exit 1, nothing touched.
# Otherwise: both sides of the lang files (tools/union-lang.py), our side of the generated files, datagen,
# the merge commit with its prepared message, datagen again (it must change nothing) and tools/check-lang.py
# against the commit before the merge. Last line: "MERGED <hash>".
# --no-datagen skips both datagen runs; the generated files then stay as merged, to be regenerated later.
# A failure before the commit leaves the merge in progress: fix the cause and run it again.
# Gradle output: build/finish-merge-datagen.log. Exit 2 = usage error.
set -eu

datagen=yes
case "$#:${1:-}" in
  0:) ;;
  1:--no-datagen) datagen=no ;;
  *) echo "usage: tools/finish-merge.sh [--no-datagen]" >&2; exit 2 ;;
esac
tools="$(cd "$(dirname "$0")" && pwd)"
lang=src/main/resources/assets/good-old-times/lang
generated=src/main/generated
log=build/finish-merge-datagen.log

[ -z "$(git rev-parse --show-prefix)" ] || { echo "finish-merge: run it at the root of the worktree" >&2; exit 2; }
git rev-parse --verify --quiet MERGE_HEAD >/dev/null || { echo "finish-merge: no merge in progress" >&2; exit 2; }

conflicted() {
  git -c core.quotePath=false diff --name-only --diff-filter=U -- "$@"
}

run_datagen() {
  mkdir -p build
  scripts/gw --fresh runDatagen -q >"$log" 2>&1 || { echo "finish-merge: runDatagen failed, see $log" >&2; exit 1; }
}

by_hand="$(conflicted . ":(exclude)$lang/en_us.json" ":(exclude)$lang/pt_br.json" ":(exclude)$generated")"
if [ -n "$by_hand" ]; then
  echo "BY HAND: ${by_hand//$'\n'/ }"
  exit 1
fi

if [ -n "$(conflicted "$lang")" ]; then
  python3 -I "$tools/union-lang.py" .
  git add -- "$lang/en_us.json" "$lang/pt_br.json"
fi

conflicted "$generated" | while IFS= read -r file; do
  if git cat-file -e ":2:$file" 2>/dev/null; then
    git checkout -q --ours -- "$file"
    git add -- "$file"
  else # our side does not have the file
    git rm -q --cached -- "$file"
    rm -f -- "$file"
  fi
done

if [ "$datagen" = yes ]; then
  run_datagen
  git add -- "$generated"
fi

git commit -q --no-edit

if [ "$datagen" = yes ]; then
  run_datagen
  if [ -n "$(git status --porcelain -- "$generated")" ]; then
    echo "finish-merge: merge committed, but a second runDatagen changes $generated:" >&2
    git status --porcelain -- "$generated" | sed -n 1,10p >&2
    exit 1
  fi
fi

python3 -I "$tools/check-lang.py" ORIG_HEAD
echo "MERGED $(git rev-parse HEAD)"
