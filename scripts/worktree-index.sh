#!/usr/bin/env bash
# Give this worktree its own CodeGraph index: copy the main checkout's and sync it (about 2 s;
# indexing from zero takes about 10 s). Run it inside the worktree; running it again only syncs.
#   scripts/worktree-index.sh
# Prints one line: "worktree-index: copied|synced|built <folder>".
set -euo pipefail
command -v codegraph >/dev/null 2>&1 || { echo "worktree-index: codegraph not installed, nothing to do"; exit 0; }
top="$(git rev-parse --show-toplevel)"
main="$(dirname "$(git rev-parse --path-format=absolute --git-common-dir)")"
[ "$top" != "$main" ] || { echo "worktree-index: this is the main checkout, run it in a worktree" >&2; exit 2; }
cd "$top"
if [ -f .codegraph/codegraph.db ]; then
  codegraph sync -q . >/dev/null
  echo "worktree-index: synced $top"
elif [ -f "$main/.codegraph/codegraph.db" ]; then
  mkdir -p .codegraph
  [ ! -f "$main/.codegraph/.gitignore" ] || cp "$main/.codegraph/.gitignore" .codegraph/
  # The main index is live (a daemon writes it): sqlite's backup copies a consistent state.
  python3 -I - "$main/.codegraph/codegraph.db" .codegraph/codegraph.db.tmp <<'PY'
import sqlite3, sys
source, target = (sqlite3.connect(path) for path in sys.argv[1:3])
with target:
    source.backup(target)
target.close()
source.close()
PY
  mv .codegraph/codegraph.db.tmp .codegraph/codegraph.db
  codegraph sync -q . >/dev/null
  echo "worktree-index: copied $top"
else
  codegraph init -y . >/dev/null
  echo "worktree-index: built $top"
fi
