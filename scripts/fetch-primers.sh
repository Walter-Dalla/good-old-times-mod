#!/usr/bin/env bash
# Downloads the NeoForged vanilla migration primers (CC BY 4.0, by ChampionAsh5357)
# into the git-ignored .reference/primers/ so they can be grepped offline.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
base="https://raw.githubusercontent.com/ChampionAsh5357/neoforged-github"
mkdir -p "$root/.reference/primers"
fetch() { curl -fsSL -m 60 -o "$root/.reference/primers/$1.md" "$base/$2/primers/$1/index.md" && echo "ok $1"; }
fetch 26.1 update/26.1
fetch 26.2 port/26.2
fetch 26.3 port/26.3
fetch 26.4 port/26.4
