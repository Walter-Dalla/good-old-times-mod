# Profile of /wh:implementation

## Commands
build: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` [build.gradle]
suite: `scripts/gw test -q` [build.gradle]
typecheck: `scripts/gw compileJava compileClientJava -q` [build.gradle]
service: —
health: —

## Build
The `build` key of § Commands; it also runs `test` [build.gradle]

## Tests
Area: `scripts/gw test --tests "<filter>" -q` [gradle: test task]
Suite: the `suite` key of § Commands (JUnit 5, no game bootstrap: rules under test import no Minecraft class) [build.gradle]
In-world, per item: `scripts/gw runGameTest -Pgametest=<GameTestClass> -q` runs only that class of `src/gametest/java/com/goodoldtimes/gametest/` (about 17 s); a value with `:` is the id glob itself, quoted (`'-Pgametest=good-old-times-gametest:forestry_*'`); a selection that matches no test fails the run [build.gradle: loom.runs.gameTest] In-world, whole suite: only inside the `build` key (end of lane, integration tip, final QA), never filtered and never through `scripts/gw` [owner 2026-12-15] A lane that touches `src/gametest/` ends with the `build` key, a mechanical one included: a class the loader cannot create breaks every gametest [retro forestry-cultivation]
`scripts/gw <gradle arguments>` is `./gradlew` with the JDK set. When the files git does not ignore and the arguments equal those of a green run in this checkout, it prints `gw: not run again, same files and arguments as the green run of <time> (--fresh forces it)` and exits 0: that line is the evidence, go on. A red is always run again [scripts/gw]
In the client: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 DISPLAY=:0 ./gradlew runClientGameTest -Pclientgametest=<Class>[,<Class>] -q` (in the background; opens a window on the owner's screen; without the property every class runs, about 13 min). Its classes test the view through the portals (the three `PortalView*ClientTest`, about 13 min) and the drawing of the microblocks (`MicroDrawClientTest`), so it runs **only when the portals or the microblock drawing changed**, each group by its own grep over `git diff --name-only <base>...<tip>`: portals, `grep -E '/Portal(View|Renderer|Block|Network|Travel|Plane|Colour|Channel)[A-Za-z]*\.java$|/gametest/client/PortalView'`, runs `-Pclientgametest=PortalViewClientTest,PortalViewCostClientTest,PortalViewCasesClientTest`; microblocks, `grep -E '/client/redpower/Micro[A-Za-z]*\.java$|/redpower/micro/MicroGeometry\.java$|/client/redpower/RedPowerMicroClient\.java$|/gametest/client/MicroDraw'`, runs `-Pclientgametest=MicroDrawClientTest`. Neither prints = not run, in no lane and not in final QA, and that is not a gap to report (owner 2026-12-23). When one prints, its group runs: once at the end of the lane that changed them, after every item compiles and passes JUnit, and once in final QA; again only after a code change that explains the failure; a red proof is announced on the board before it starts. Green = exit 0 **and** the result files under `build/run/clientGameTest/` written by this run with no `=fail` [owner 2026-12-22 and 2026-12-23, retro portalgun-view, owner 2026-12-24]
`docs/harness/testing.md` — read before writing or repairing a test: gametest traps, closed tables a new id or recipe must join, reading counts and red runs [retros]

## Checks
The `typecheck` key — per item [build.gradle] The `build` key — end of lane and final QA [build.gradle]
`docs/harness/checks.md` — the other checks, each with when it runs (datagen drift, textures, sprites, copied texts, lang, tool tests): read before an item's Acceptance, at the end of a lane and in final QA, which runs every one marked final QA [retros]

## Disposable service
—

## Contract
Registry ids (`<modid>:<path>` of blocks, items, block entities, menus, recipe types), saved block-entity and component data, recipe JSON formats and `src/main/resources/fabric.mod.json`: changing one breaks existing worlds [owner] No contract fixture yet: `—`

## Union files
`src/main/resources/assets/*/lang/*.json` `src/main/resources/fabric.mod.json` [owner]
`src/main/generated/**` — never hand-merged: on conflict take either side and re-run `runDatagen`, then add the result [retro ic2-machines]; `tools/finish-merge.sh`, run at the worktree root, finishes a merge whose conflicts are only lang and generated files [retro forestry-cultivation]

## Protected files
`CLAUDE.md`, `.claude/`, `docs/fabric-delta/`, `docs/design/`, `docs/harness/`, `docs/modpack/README.md`, `docs/GLOSSARIO.md`, `gradle.properties`, `scripts/` [owner]

## Enricher reading
Prebuilt plan: `docs/plans/<slug>/` is the committed copy of a plan made by `/wh:plan` (analysis, plan, lane files, `api.md`, marker `consolidated`). When `.impl/<slug>/` is missing (other machine, cleaned folder), restore it before `intake.sh`: `mkdir -p .impl && cp -r docs/plans/<slug> .impl/<slug>`; `plan_state.sh check` then says FRESH or STALE against the marker's BASE and a STALE plan goes through the REFRESH of `PLANNED.md`. Its Decisions were the owner's answers: no question is asked again. The run's closing-docs commit deletes `docs/plans/<slug>/` [owner 2026-12-13]
Always: `CLAUDE.md`, `docs/OBJETIVO.md`, `docs/fabric-delta/README.md`, `docs/design/energia.md`, `docs/modpack/ids.md` (id table and the rules for each new run) [CLAUDE.md; retro core-foundation]
Run that registers items: `docs/modpack/equivalent-exchange-2.md` § Itens do projeto sem valor no pacote (only raw material gets an EMC value) and § Como uma execução nova acrescenta os seus itens [retro redpower-microblocks]
Client class shared by lanes (one result line per case): the Acceptance runs it with `;`, not `&&`, before the `grep` of its own line, because the class exits 1 for any other lane's case [retro redpower-microblocks]
Task touches an API area: the version file of that area in `docs/fabric-delta/`, then `scripts/mc-api.sh` [CLAUDE.md] Task recreates original behaviour: the mod's folder in `.reference/ftb-retro/decompiled-named/`, read as spec; the plan states behaviour in its own words, never pasted code [docs/modpack/README.md]
Lane size here: ≤ 5 items and ≤ 12 files per lane, and no `Exception:` for size alone; split instead (a dev's context grows to a median 180k over ~114 turns, and each turn re-reads it: cost grows with the square of the lane) [token review 2026-12-12] Each lane header says `Kind: mechanical` (only data JSON, lang, textures, models, `ids.md` rows, recipes as data, registration lists copied from the plan) or `Kind: structural` (rules, block entities, menus, renderers, mixins, anything with a design choice); the kind picks the model in § Models [token review 2026-12-12]
`docs/harness/planning.md` — always, by the enricher before the plan and by the code QA: what a plan states for each ported block, rule, tick, screen, renderer and recipe, and how it cites the reference [retros]
Ported mod, before sizing: ask what rule the player sees behind the classes and take the first level that serves: the game already does it; data (component, table, tag); one engine with parameters; a script that extracts it from the reference; hand-written code. The plan names the level of each system [smart-strategies 2026-12-16]
Ported pure rule (placement, recipe, signal, table): its Acceptance compares it with the original by running both. Slice the reference methods at run time into a temp folder, with stubs, compile, and count differences over exhaustive or random input; nothing of the reference enters the repository. Model: `tools/oracle/`. Plant at least three wrong rules and show that the comparison catches them [smart-strategies 2026-12-16]
Table of the original (species, values, recipes, sprite indexes): extracted by script, which fails on any line it does not know; never typed by hand. Models: `tools/extract/ee2-emc.py` and `tools/extract/forestry-bees.py` [smart-strategies 2026-12-16]
Game rules of 1.2.5 are read in `minecraft-1.2.5-forge`, with Forge in it, and each Forge hook the mod uses is followed to its caller [P-081, P-082]
Before porting a class, show that it runs in the pack: it is registered, something calls it, and the names it reflects on exist in the pack's version of the other mod. Three cases found dead: the EE2 portal device, the EE2 values for Forestry, the RedPower gate converters [smart-strategies 2026-12-16]
Single player of 1.2.5 may tick the same object twice (server and client hook): check how many times per tick the original rule runs before writing a duration [smart-strategies 2026-12-16]
A modern method with the old name is checked by what it returns in the Nether, in the End, at night and from inside a full block, not by its name (`canSeeSky`, `isBrightOutside`) [smart-strategies 2026-12-16]
"Nothing changes for the player" cites the reference lines compared. Each plan ends with its most dangerous case, and an agent that did not write the plan attacks it before the first wave [smart-strategies 2026-12-16: 53 wrong statements in 13 analyses, found only by that review]

## Visual or e2e QA
— (`./gradlew runClient` opens a window through WSLg on software rendering; manual, the owner's) [session]

## Closing docs
API difference found: `docs/fabric-delta/` in the same commit as the fix [CLAUDE.md] Design decision or open point: `docs/design/` [docs] Behaviour spec of an original mod: `docs/modpack/` [docs/modpack/README.md]
Glossary: `docs/GLOSSARIO.md` [docs] Feature map: `docs/features/README.md` and the file of each mod the run touched (`/wh:feature-docs`) [docs]
Plan concluded: the "Situação" column of the rows it closes in `docs/OBJETIVO.md` [docs/OBJETIVO.md] Changelog: —

## Report
`docs/reports/<date>-<slug>.md` [default]

## Models
Structurer: `sonnet`. Enricher: `fable`. Mechanical lane (`Kind: mechanical`): `sonnet`. Structural lane: `opus`. Code QA: `sonnet`. Final QA: `opus` [owner, token review 2026-12-12]

## Worktree commands
All lanes share one scratchpad: every file there goes in a subfolder named after the lane [retro pending-061-103]
Commit and push of an item in one call: write the message (id first, trailers last) to a file in the scratchpad, then `/home/walter/good-old-times/scripts/commit-item.sh <message-file> <path>...` (stages only the paths named, refuses `master`, prints `<hash> <branch> pushed`); no separate `git add`/`git status`/`git log` round trips around it [token review 2026-12-12: ~30% of dev Bash calls were git/board protocol] Run it from the worktree (`cd <worktree> && …/commit-item.sh …`: it uses the cwd's git); multi-line Java edits go through Edit or a patch script in the scratchpad run by path, never `python3 -c` with Java quotes [retro forestry-core rules, engines]
Index of the worktree: `scripts/worktree-index.sh`, run once in the worktree before editing, in place of the `codegraph init -y .` the dev instructions name: it copies the main checkout's index and syncs it (about 2 s against 10 s). `commit-item.sh` syncs that index after each commit: no `codegraph sync` by hand [owner 2026-12-15]
commit-item.sh exits 6 on a staged line that adds isLoaded( under src/main/java: use hasChunkAt(pos) and commit again [P-091]
