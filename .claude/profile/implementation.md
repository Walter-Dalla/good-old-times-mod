# Profile of /wh:implementation

## Commands
build: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` [ci: build.yml]
suite: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test -q` [build.gradle]
typecheck: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew compileJava compileClientJava -q` [build.gradle]
service: —
health: —

## Build
The `build` key of § Commands; it also runs `test` [ci: build.yml]
First build in a new worktree downloads and prepares Minecraft into the worktree's `.gradle/` (about a minute) [session]
`check` (so `build` and CI) also runs `runGameTest`, the server gametests of `src/gametest/` (about 40 s more) [build.gradle: fabricApi.configureTests]
A Java stack trace with `Failed to load eula.txt` before the gametest results is the expected vanilla EULA warning, not a failure; the verdict is `All <n> required tests passed` and the exit [retro core-foundation]

## Tests
Area: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test --tests "<filter>" -q` [gradle: test task]
Suite: the `suite` key of § Commands (JUnit 5, no game bootstrap: rules under test import no Minecraft class) [build.gradle]
Counts: the quiet run prints none; read the `tests`/`failures`/`errors` attributes of `build/test-results/test/*.xml`, e.g. `python3 -I -c "import glob,xml.etree.ElementTree as E;r=[E.parse(f).getroot() for f in glob.glob('build/test-results/test/*.xml')];print(*(sum(int(x.get(k)) for x in r) for k in ('tests','failures','errors')))"` [retro core-foundation, ic2-energy]
Closed tables: `Ic2MachineRecipeDataTest.table()` lists every macerating/extracting/compressing recipe file and `Ic2MaterialCraftingDataTest` every crafting recipe that makes a material; an item adding one of those recipes also adds its row (plan it under May touch) [retro ic2-rest crop-block]
Expected numbers of a ported rule: step the reference statements in `$HOME/.jdks/jdk-25.0.5.1+2/bin/jshell -q <file.jsh>` from the scratchpad, never rate × ticks [retro bc-energy]
In-world: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew runGameTest -q`, tests in `src/gametest/java/com/goodoldtimes/gametest/` [build.gradle]

## Checks
The `typecheck` key — per item [build.gradle]
The `build` key — end of lane and final QA [ci: build.yml]
In final QA `build` already covers `suite` and `typecheck` (it compiles both source sets and runs `test` and `runGameTest`): run `build` once and read the test XML counts [retro addons-chests qa-final]
`scripts/mc-api.sh show <Class>` — before using any Minecraft or Fabric API not already used in `src/` [CLAUDE.md]
`JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew runDatagen -q >/dev/null && test -z "$(git status --porcelain src/main/generated)"` — one command, run after committing the generated files (staged files read as a diff), verdict = exit (0 = generated data matches the code); any item touching `src/client/` or datagen (it boots the client entrypoint) and final QA [session, retro ic2-machines]
`python3 -I tools/gen-textures.py --check` — any item touching textures, and final QA; pass = `textures OK: <n>` [retro ic2-energy]

## Disposable service
—

## Contract
Registry ids (`<modid>:<path>` of blocks, items, block entities, menus, recipe types), saved block-entity and component data, recipe JSON formats and `src/main/resources/fabric.mod.json`: changing one breaks existing worlds [owner]
No contract fixture yet: `—`

## Union files
`src/main/resources/assets/*/lang/*.json` `src/main/resources/fabric.mod.json` [owner]
`src/main/generated/**` — never hand-merged: on conflict take either side and re-run `runDatagen`, then add the result [retro ic2-machines]

## Protected files
`CLAUDE.md`, `.claude/`, `docs/fabric-delta/`, `docs/design/`, `docs/modpack/README.md`, `docs/GLOSSARIO.md`, `gradle.properties`, `scripts/` [owner]

## Enricher reading
Prebuilt plan: `docs/plans/<slug>/` is the committed copy of a plan made by `/wh:plan` (analysis, plan, lane files, `api.md`, marker `consolidated`). When `.impl/<slug>/` is missing (other machine, cleaned folder), restore it before `intake.sh`: `mkdir -p .impl && cp -r docs/plans/<slug> .impl/<slug>`; `plan_state.sh check` then says FRESH or STALE against the marker's BASE and a STALE plan goes through the REFRESH of `PLANNED.md`. Its Decisions were the owner's answers: no question is asked again. The run's closing-docs commit deletes `docs/plans/<slug>/` [owner 2026-12-13]
Always: `CLAUDE.md`, `docs/OBJETIVO.md`, `docs/fabric-delta/README.md`, `docs/design/energia.md`, `docs/modpack/ids.md` (id table and the rules for each new run) [CLAUDE.md; retro core-foundation]
New ids: each new id of the plan is checked against `docs/modpack/ids.md` Parte 1 rule 2 (a generic noun takes the mod prefix) and `grep`ed in `src/test` for file filters by suffix [retro ic2-rest miner]
Task touches an API area: the version file of that area in `docs/fabric-delta/`, then `scripts/mc-api.sh` [CLAUDE.md]
Task recreates original behaviour: the mod's folder in `.reference/ftb-retro/decompiled-named/`, read as spec; the plan states behaviour in its own words, never pasted code [docs/modpack/README.md]
Also the mod's registration hooks (fuel, ore, recipe registrations in the main mod class) and the pack's config values in `.reference/ftb-retro/original/config/`: a default in code may be overridden there [retro ic2-machines]
Rendering in the world: `.reference/primers/26.4.md` first [docs/fabric-delta/26.4.md]
Lane size here: ≤ 5 items and ≤ 12 files per lane, and no `Exception:` for size alone; split instead (a dev's context grows to a median 180k over ~114 turns, and each turn re-reads it: cost grows with the square of the lane) [token review 2026-12-12]
Each lane header says `Kind: mechanical` (only data JSON, lang, textures, models, `ids.md` rows, recipes as data, registration lists copied from the plan) or `Kind: structural` (rules, block entities, menus, renderers, mixins, anything with a design choice); the kind picks the model in § Models [token review 2026-12-12]
API sheet: while planning, run `scripts/mc-api.sh show <Class> <regex>` once for every Minecraft/Fabric class the lanes will call and not yet used in `src/`, and write the signatures (filtered to the members needed) to `.impl/<slug>/api.md`, one `## <Class>` section each; lane files point to it. Devs read `api.md` first and call `mc-api.sh` only for what it lacks [token review 2026-12-12: 389 mc-api calls in 4 runs, many repeated across lanes]
Ported block entity: list each field the original initializes at construction (and each state a tick reads through a getter, with who writes it) and whether the pure rule keeps that initial value [retro addons-chests am-block, am-rule]
Mixin item: paste into `api.md` the `javap -c` lines of the target call (owner class of the INVOKE), beside its signature [retro addons-chests cables]

## Visual or e2e QA
— (`./gradlew runClient` opens a window through WSLg on software rendering; manual, the owner's) [session]

## Closing docs
API difference found: `docs/fabric-delta/` in the same commit as the fix [CLAUDE.md]
Design decision or open point: `docs/design/` [docs]
Behaviour spec of an original mod: `docs/modpack/` [docs/modpack/README.md]
Glossary: `docs/GLOSSARIO.md` [docs]
Plan concluded: the "Situação" column of the rows it closes in `docs/OBJETIVO.md` [docs/OBJETIVO.md]
Feature map: — (created with the first feature, `/wh:adopt sources`)
Changelog: —

## Report
`docs/reports/<date>-<slug>.md` [default]

## Models
Structurer: `sonnet`. Enricher: `fable`. Mechanical lane (`Kind: mechanical`): `sonnet`. Structural lane: `opus`. Code QA: `sonnet`. Final QA: `opus` [owner, token review 2026-12-12]

## Worktree commands
Commit and push of an item in one call: write the message (id first, trailers last) to a file in the scratchpad, then `/home/walter/good-old-times/scripts/commit-item.sh <message-file> <path>...` (stages only the paths named, refuses `master`, prints `<hash> <branch> pushed`); no separate `git add`/`git status`/`git log` round trips around it [token review 2026-12-12: ~30% of dev Bash calls were git/board protocol]
