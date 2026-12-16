# Common profile

## Clone
— (the current checkout, on WSL2: `/home/walter/good-old-times`) [session]

## Toolchain
Java 25 is not on `PATH`: prefix every Gradle command with `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2` [CLAUDE.md]
Build tool: the wrapper, `./gradlew` (Gradle 9.8.2, Loom 1.19) [gradle/wrapper/gradle-wrapper.properties]
Python: `python3 -I`; no `unzip` and no passwordless `sudo` on this machine (use `tar` or Python) [session]
Windows files are reachable under `/mnt/c/` [docs/modpack/README.md]

## Git
Main branch: `master` [git]
PR remote: `origin`, GitHub repo Walter-Dalla/good-old-times-mod (https, `gh` credential) [git]
Protected: `master` (PR or the owner's explicit order), `1.20.1` and `feature/*` (old 1.20.1 implementation, history only, never changed) [owner]
Shared checkout: `git branch --show-current` before committing or switching; work in a worktree [template]

## Ports
— (the mod has no network service; `runServer` would use Minecraft's `25565` and needs the owner's EULA) [session]

## Navigation
`.codegraph/` present: CodeGraph first for Java code (the global hook blocks `grep`/`cat` on it until CodeGraph is called; `node` or `explore`, see below); `.md`, `.reference/` and data files with `Read` (rtk caps `cat` output) [retro bc-energy]
Real Minecraft/Fabric API surface: `scripts/mc-api.sh find <NamePart>` and `scripts/mc-api.sh show <Class> [regex]`; `ABSENT` = not in 26.4; in an agent worktree run the main checkout's copy, `/home/walter/good-old-times/scripts/mc-api.sh` (the worktree has no `.gradle/loom-cache` until its first compile) [docs/fabric-delta/README.md, retro ic2-energy]
`.reference/` is git-ignored and exists only in the main checkout: a worktree reads `/home/walter/good-old-times/.reference/` [docs/modpack/README.md]
Original behaviour (read-only spec): `.reference/ftb-retro/decompiled-named/<mod>/` [docs/modpack/README.md]
Minecraft 1.2.5 with the pack's Forge (what the mods ran on): `.reference/ftb-retro/decompiled-named/minecraft-1.2.5-forge/`; Forge's own classes in its `forge/` folder [docs/modpack/README.md]
Original files are cited by their real path under `.reference/ftb-retro/decompiled-named/<mod folder>/`, checked with `ls`/`find`, never a short alias such as an ES or MB folder [retro storage-music: 3 lanes]
With RTK, `tail`/`head` take `-n <k>`, never `-<k>` (the wrapped form rejects it) [retro storage-music es-chest, es-items, mb-sounds]
Large docs are read by section, never whole: `docs/modpack/ids.md` (400 lines; read Parte 1 and only your mod's `###` section), `docs/modpack/<mod>*.md`, `.impl/<slug>/ANALYSIS.md` and the plugin's `ENVIRONMENT.md`: `grep -n '^#' <file>` then `sed -n <a>,<b>p` [token review 2026-12-12: devs `cat` these whole, 400+ times in 4 runs]
Gradle output stays out of the context: always `-q`, output to a scratchpad log (`<cmd> > <scratchpad>/<lane>/gradle.log 2>&1; echo exit=$?`, one folder per lane: parallel lanes share the scratchpad: the verdict is the exit); on failure read only the first error block of the log (`grep -m1 -A20 -E 'error:|FAILED' <log>`), never rerun to see it [token review 2026-12-12; retro ic2-rest reactor]
The MCP tool `codegraph_explore` reads the main checkout's index, so it shows `master`; in a worktree with its own index (`scripts/worktree-index.sh`) the CLI with `-p .` shows the run's code up to the last commit, and code not committed yet is read with `Read`/`grep` [retro ic2-rest orchestrator; owner 2026-12-15]
Vanilla migration primers: `.reference/primers/26.x.md` (`scripts/fetch-primers.sh` restores them) [docs/fabric-delta/README.md]
Project code whose symbol is known: `codegraph node -p . <Class.method>` (the method with its callers; a file range is `codegraph node -p . -f <file> --offset <line> --limit <lines>`); `codegraph explore -p . "<question>"` only to discover how something works: one explore returns 15 000 to 25 000 characters, one node about 1 800 [owner 2026-12-15]
Original mods under `.reference/` are not indexed: list the methods first with `grep -nE '^ {3}[a-zA-Z].*\) *(throws [A-Za-z., ]+)?\{$' <file>` (22 585 characters become 397 on `RedPowerBase.java`), then read only the method's range (`sed -n <a>,<b>p <file>`); `rtk read -l aggressive` keeps only the imports of a decompiled file, never use it there [measured 2026-12-15]
A lane file is read once; an item is read again by its heading (`sed -n '/^## <id> /,/^## /p' <lane file>`), never the whole file [owner 2026-12-15]
In an agent worktree RTK is typed by the agent (`rtk read`, `rtk grep`, `rtk ls`), no hook rewrites commands there, and git is never run through `rtk` [owner 2026-12-15]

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
The original modpack, source of `.reference/ftb-retro/`, is the Prism Launcher instance `Feed The Beast Retro SSP` (path in `docs/modpack/README.md`): read-only [owner 2026-12-15]
The Windows instances under `/mnt/c/Users/walter/curseforge/` are read-only, except the mods folder of the `good-old-times` profile, where `start-app` copies the mod jar [owner]
The Minecraft server EULA (the eula file under `run/`) is accepted only by the owner [session]
No file outside the repo and the scratchpad (exception: the `good-old-times` profile's mods folder above); no secrets [template]
