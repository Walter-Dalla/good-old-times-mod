#!/usr/bin/env bash
# Commit and push one plan item in a single call (stages only the files named).
#   scripts/commit-item.sh <message-file> <path>...
# <message-file>: the full commit message (id first, trailers at the end), written to the
# scratchpad beforehand. Pushes the current branch to origin with upstream.
# When the checkout has a CodeGraph index, syncs it after the commit (a failed sync is ignored).
# Prints one line: "<short hash> <branch> pushed" or the failing step's output.
# Exits 6, leaving the index as it is, when a staged line under src/main/java adds isLoaded( (no added
# line: removing one passes). A moved line counts as added: commit it with `git commit` by hand.
set -euo pipefail
msg="${1:?usage: commit-item.sh <message-file> <path>...}"; shift
[ "$#" -gt 0 ] || { echo "commit-item: no paths given" >&2; exit 2; }
[ -s "$msg" ] || { echo "commit-item: message file empty or missing: $msg" >&2; exit 2; }
branch="$(git branch --show-current)"
case "$branch" in master|1.20.1|feature/*|"") echo "commit-item: refusing on '$branch'" >&2; exit 3;; esac
git add -- "$@"
git diff --cached --quiet && { echo "commit-item: nothing staged" >&2; exit 4; }
# An added line starts with one "+" ("+++" is the file header). grep reads all input: -q would break the pipe.
if git diff --cached --no-color --no-ext-diff -U0 -- ':(top)src/main/java' | grep -E '^\+([^+].*)?isLoaded\(' >/dev/null; then
  echo "commit-item: a new isLoaded( in src/main/java; use hasChunkAt(pos): isLoaded(pos) is false outside the height of the world (LoadedCheckTest)" >&2
  exit 6
fi
git commit -q -F "$msg"
top="$(git rev-parse --show-toplevel)"
if [ -f "$top/.codegraph/codegraph.db" ] && command -v codegraph >/dev/null 2>&1; then
  timeout 30 codegraph sync -q "$top" >/dev/null 2>&1 || true
fi
if ! out="$(git push -q -u origin "$branch" 2>&1)"; then
  echo "commit-item: committed $(git rev-parse --short HEAD) but push failed:" >&2; echo "$out" >&2; exit 5
fi
echo "$(git rev-parse --short HEAD) $branch pushed"
