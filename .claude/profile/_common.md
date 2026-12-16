# Common profile

## Clone
— (the current checkout, on WSL2: `/home/walter/good-old-times`) [session]

## Toolchain
Java 25 is not on `PATH`: prefix every Gradle command with `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2` [CLAUDE.md] Build tool: the wrapper, `./gradlew` (Gradle 9.8.2, Loom 1.19) [gradle/wrapper/gradle-wrapper.properties]
Python: `python3 -I`; no `unzip` and no passwordless `sudo` on this machine (use `tar` or Python) [session] Windows files are reachable under `/mnt/c/` [docs/modpack/README.md]

## Git
Main branch: `master` [git] PR remote: `origin`, GitHub repo Walter-Dalla/good-old-times-mod (https, `gh` credential) [git]
Protected: `master` (PR or the owner's explicit order), `1.20.1` and `feature/*` (old 1.20.1 implementation, history only, never changed) [owner]
Shared checkout: `git branch --show-current` before committing or switching; work in a worktree [template]

## Ports
— (the mod has no network service; `runServer` would use Minecraft's `25565` and needs the owner's EULA) [session]

## Navigation
`.codegraph/` present: CodeGraph first for Java code (the global hook blocks `grep`/`cat` on it until CodeGraph is called; `node` or `explore`, see below); `.md`, `.reference/` and data files with `Read` (rtk caps `cat` output) [retro bc-energy]
Real Minecraft/Fabric API surface: `scripts/mc-api.sh find <NamePart>` and `scripts/mc-api.sh show <Class> [regex]`; `ABSENT` = not in 26.4; in an agent worktree run the main checkout's copy, `/home/walter/good-old-times/scripts/mc-api.sh` (the worktree has no `.gradle/loom-cache` until its first compile) [docs/fabric-delta/README.md, retro ic2-energy]
`.reference/` is git-ignored and exists only in the main checkout: a worktree reads `/home/walter/good-old-times/.reference/` [docs/modpack/README.md] Original behaviour (read-only spec): `.reference/ftb-retro/decompiled-named/<mod>/` [docs/modpack/README.md]
`docs/harness/navigation.md` — read before a long exploration, reading the original mods, or working in an agent worktree: reading large docs by section, CodeGraph in a worktree, RTK limits, quiet Gradle output [retros]

## Docs
`CLAUDE.md` — map and base rules (behaviour fidelity, modpack version, modern technique) [CLAUDE.md]
`docs/OBJETIVO.md` — goal, mods to recreate, status of each ("Situação") and decisions taken [CLAUDE.md]
`docs/fabric-delta/README.md` — API delta 26.1→26.4, old-name → new-name table; one file per version beside it [docs]
`docs/modpack/README.md` — source modpack inventory, extracted settings, rule for the original material [docs]
`docs/design/energia.md` — energy decisions and open points [docs]
`docs/GLOSSARIO.md` — glossary [docs]
`docs/features/README.md` — feature map: one file per recreated mod with code, the others only in the index [docs]

## Secrets
— (the mod has no development secret: no `.env`, no key, no token; the game runs on an offline development account) [session]

## Limits
Original code and texts (lang files, descriptions) under `.reference/` are never committed, quoted at length or copied into `src/`; original textures (sprites) and sounds are reused, copied into `src/main/resources/assets/good-old-times/` and adapted only as the 26.4 format needs (owner, 2026-12-13) [docs/modpack/README.md]
The original modpack, source of `.reference/ftb-retro/`, is the Prism Launcher instance `Feed The Beast Retro SSP` (path in `docs/modpack/README.md`): read-only [owner 2026-12-15] The Windows instances under `/mnt/c/Users/walter/curseforge/` are read-only, except the mods folder of the `good-old-times` profile, where `start-app` copies the mod jar [owner]
The Minecraft server EULA (the eula file under `run/`) is accepted only by the owner [session]
No file outside the repo and the scratchpad (exception: the `good-old-times` profile's mods folder above); no secrets [template]
