# Navigating the repository

Read before a long exploration or work in an agent worktree. The essentials: `.claude/profile/_common.md` § Navigation.

- Minecraft 1.2.5 with the pack's Forge (what the mods ran on): `.reference/ftb-retro/decompiled-named/minecraft-1.2.5-forge/`; Forge's own classes in `.reference/ftb-retro/decompiled-named/minecraft-1.2.5-forge/forge/` [docs/modpack/README.md]
- Original files are cited by their real path under `.reference/ftb-retro/decompiled-named/<mod folder>/`, checked with `ls`/`find`, never a short alias such as an ES or MB folder [retro storage-music: 3 lanes]
- With RTK, `tail`/`head` take `-n <k>`, never `-<k>` (the wrapped form rejects it) [retro storage-music es-chest, es-items, mb-sounds]
- Large docs are read by section, never whole: `docs/modpack/ids.md` (400 lines; read Parte 1 and only your mod's `###` section), `docs/modpack/<mod>*.md`, `.impl/<slug>/ANALYSIS.md` and the plugin's `ENVIRONMENT.md`: `grep -n '^#' <file>` then `sed -n <a>,<b>p` [token review 2026-12-12: devs `cat` these whole, 400+ times in 4 runs]
- Gradle output stays out of the context: always `-q`, output to a scratchpad log (`<cmd> > <scratchpad>/<lane>/gradle.log 2>&1; echo exit=$?`, one folder per lane: parallel lanes share the scratchpad: the verdict is the exit); on failure read only the first error block of the log (`grep -m1 -A20 -E 'error:|FAILED' <log>`), never rerun to see it [token review 2026-12-12; retro ic2-rest reactor]
- The MCP tool `codegraph_explore` reads the main checkout's index, so it shows `master`; in a worktree with its own index (`scripts/worktree-index.sh`) the CLI with `-p .` shows the run's code up to the last commit, and code not committed yet is read with `Read`/`grep` [retro ic2-rest orchestrator; owner 2026-12-15]
- Vanilla migration primers: `.reference/primers/26.x.md` (`scripts/fetch-primers.sh` restores them) [docs/fabric-delta/README.md]
- Project code whose symbol is known: `codegraph node -p . <Class.method>` (the method with its callers; a file range is `codegraph node -p . -f <file> --offset <line> --limit <lines>`); `codegraph explore -p . "<question>"` only to discover how something works: one explore returns 15 000 to 25 000 characters, one node about 1 800 [owner 2026-12-15]
- Original mods under `.reference/` are not indexed: list the methods first with `grep -nE '^ {3}[a-zA-Z].*\) *(throws [A-Za-z., ]+)?\{$' <file>` (22 585 characters become 397 on `RedPowerBase.java`), then read only the method's range (`sed -n <a>,<b>p <file>`); `rtk read -l aggressive` keeps only the imports of a decompiled file, never use it there [measured 2026-12-15]
- A lane file is read once; an item is read again by its heading (`sed -n '/^## <id> /,/^## /p' <lane file>`), never the whole file [owner 2026-12-15]
- In an agent worktree RTK is typed by the agent (`rtk read`, `rtk grep`, `rtk ls`), no hook rewrites commands there, and git is never run through `rtk` [owner 2026-12-15]
