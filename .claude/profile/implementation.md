# Profile of /wh:implementation

## Commands
build: `JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q` [ci: build.yml]
suite: `scripts/gw test -q` [build.gradle]
typecheck: `scripts/gw compileJava compileClientJava -q` [build.gradle]
service: —
health: —

## Build
The `build` key of § Commands; it also runs `test` [ci: build.yml]
First build in a new worktree downloads and prepares Minecraft into the worktree's `.gradle/` (about a minute) [session]
`check` (so `build` and CI) also runs `runGameTest`, the server gametests of `src/gametest/` (about 35 s more; where `/dev/shm` exists the test world lives in memory, one folder per checkout, removed after the run) [build.gradle: fabricApi.configureTests, loom.runs.gameTest]
A Java stack trace with `Failed to load eula.txt` before the gametest results is the expected vanilla EULA warning, not a failure; the verdict is `All <n> required tests passed` and the exit [retro core-foundation]

## Tests
Area: `scripts/gw test --tests "<filter>" -q` [gradle: test task]
Suite: the `suite` key of § Commands (JUnit 5, no game bootstrap: rules under test import no Minecraft class) [build.gradle]
Counts: the quiet run prints none; read the `tests`/`failures`/`errors` attributes of `build/test-results/test/*.xml`, e.g. `python3 -I -c "import glob,xml.etree.ElementTree as E;r=[E.parse(f).getroot() for f in glob.glob('build/test-results/test/*.xml')];print(*(sum(int(x.get(k)) for x in r) for k in ('tests','failures','errors')))"` [retro core-foundation, ic2-energy]
Closed tables: `Ic2MachineRecipeDataTest.table()` lists every macerating/extracting/compressing recipe file and `Ic2MaterialCraftingDataTest` every crafting recipe that makes a material; an item adding one of those recipes also adds its row (plan it under May touch) [retro ic2-rest crop-block]
Closed list of lang keys: `LogisticsLangTest` takes every key containing `logistics`; an item adding one puts it under May touch [retro technical-fixes tabs]
Closed lists of gametest and tag ids: `EntryPointsTest` compares the gametest `fabric.mod.json` and each mod's area list (`FORESTRY_AREA_GAMETESTS` …) by equality, and `MaterialsDataTest` the generic `c:ores`, `c:ingots`, `c:storage_blocks` tags; an item adding a gametest class or a generic-tag member puts that test file under May touch [retro forestry-core enricher, base]
Expected numbers of a ported rule: step the reference statements in `$HOME/.jdks/jdk-25.0.5.1+2/bin/jshell -q <file.jsh>` from the scratchpad, never rate × ticks [retro bc-energy]
A rule with an alternating step (a unit every second tick) is checked in a gametest over an even window, as a delta between two readings [retro forestry-core generator]
In-world, per item: `scripts/gw runGameTest -Pgametest=<GameTestClass> -q` runs only that class of `src/gametest/java/com/goodoldtimes/gametest/` (about 17 s); a value with `:` is the id glob itself, quoted (`'-Pgametest=good-old-times-gametest:forestry_*'`); a selection that matches no test fails the run [build.gradle: loom.runs.gameTest]
In-world, whole suite: only inside the `build` key (end of lane, integration tip, final QA), never filtered and never through `scripts/gw` [owner 2026-12-15]
`scripts/gw <gradle arguments>` is `./gradlew` with the JDK set. When the files git does not ignore and the arguments equal those of a green run in this checkout, it prints `gw: not run again, same files and arguments as the green run of <time> (--fresh forces it)` and exits 0: that line is the evidence, go on. A red is always run again [scripts/gw]
Test counts and anything else under `build/` are read only after a real run (`scripts/gw --fresh <arguments>`); `build`, `runClient` and the start-app commands stay on `./gradlew` [scripts/gw]
Never repeat a test or Gradle command when no file changed since its last run: its log in the scratchpad is the result [owner 2026-12-15]
A hopper only pulls from the block above: extraction from a side is tested through `ItemStorage.SIDED` [retro redpower-world alloy]
Damage enchantments show only with `makeMockServerPlayer(GameType)`; after `makeMockPlayer(GameType.CREATIVE)` the test calls `updatePlayerAbilities` [retro redpower-world tools, paint]
Gametests run near world x 12 000 000: floats in world coordinates lose precision there (an original float walk looped forever); a hung `runGameTest` = `jstack <pid of net.fabricmc.devlaunchinjector.Main>` [retro bc-builders-gates builder]
A gametest whose waits sum above 20 ticks sets `@GameTest(maxTicks = …)`, a compile-time constant (no `Math.max`) [retro bc-builders-gates gates, laser]
The gametest world is creative: a rule that reads `MinecraftServer.getDefaultGameType()` builds for free there; never flip the default (global, mock players follow it), use a non-saved per-block-entity test override [retro bc-builders-gates builder, agent_chat 09]
A gametest that measures MJ exactly settles the store first (one tick at 0 MJ), also after a reload: a stored MJ may be lost on the first tick [retro forestry-factory brewing]
A red test run: the quiet Gradle log shows only the count; `grep -B2 -A6 '<failure' build/test-results/test/TEST-<class>.xml` gives the test and assertion [retro bc-builders-gates rmarks, rbpt]
In `succeedWhen`/`thenWaitUntil`, check for null before using a value that is not ready yet: any exception other than a gametest assertion stops the server [retro logistics core]
No `ItemStack` (nor a key built from one) in a static field of a gametest class: the server stops at start, "Components not bound yet" [retro logistics qa-final-retest]
A gametest never releases a forced chunk (`setChunkForced(false)`): the framework shares them between tests, and the neighbours stall [retro logistics qa-final]
A gametest that writes a process-wide registration uses a value that changes no other test: a filtered green does not prove order independence [retro logistics bcitems]
A mod with several gametest lanes gets one package-private test kit class in the first of them; later lanes extend it instead of copying helpers [retro logistics modules]
A suspected flake: `python3 -I tools/repeat-gametest.py <Class> <n>`; when the plain runs stay green, write throwaway copies of the test that sweep the phase (one per tick offset, hundreds in one run) before repeating more; the fix is proven by that sweep, red before and green after; keep the whole game log (`build/run/gameTest/logs/latest.log`) of every red [retro technical-fixes ic2fix, logtests, enricher]
A gametest leaves nothing that still acts on its surroundings (hot reactor, lit explosive): the structures of a batch are about 15 blocks apart and stay until the batch ends [retro technical-fixes ic2fix]
A logistics gametest that breaks or mends a line asserts what left = what came + what was lost, never a fixed count: the pipes find a mended line up to 20 ticks apart [retro technical-fixes logtests]

## Checks
The `typecheck` key — per item [build.gradle]
The `build` key — end of lane and final QA [ci: build.yml]
In final QA `build` already covers `suite` and `typecheck` (it compiles both source sets and runs `test` and `runGameTest`): run `build` once and read the test XML counts [retro addons-chests qa-final]
`scripts/mc-api.sh show <Class>` — before using any Minecraft or Fabric API not already used in `src/` [CLAUDE.md]
`rm -rf src/main/generated/.cache && scripts/gw --fresh runDatagen -q >/dev/null && test -z "$(git status --porcelain src/main/generated)"` — one command (without the `rm`, datagen trusts the hashes of the committed `.cache` and skips a generated file edited by hand; the folder comes back identical), run after committing the generated files (staged files read as a diff), verdict = exit (0 = generated data matches the code); any item touching `src/client/` or datagen (it boots the client entrypoint) and final QA [session, retro ic2-machines]
`python3 -I tools/gen-textures.py --check` — any item touching textures, and final QA; pass = `textures OK: <n>` [retro ic2-energy]
`python3 -I tools/import-original-textures.py --check` — any item touching the Iron Chests textures, and final QA; pass = `original textures OK: <n>`; where `.reference/` is missing it only says so and exits 0 [P-058]
`python3 -I tools/cut-sprites.py --reference /home/walter/good-old-times/.reference/ftb-retro --check` — any item touching copied original sprites, and final QA; pass = `sprites OK: <n>` (local only: `.reference/` is not in git, CI cannot run it) [retro bc-builders-gates assets]
`python3 -I tools/check-copied-texts.py --reference /home/walter/good-old-times/.reference/ftb-retro --check` — any item touching `en_us.json`, and final QA; pass = `copied texts OK: <n> values checked` (local only: without `.reference/` it says so and exits 0) [retro technical-fixes checks]
`python3 -I tools/check-lang.py <main>` — after a merge that touched the lang files, and final QA; pass = `lang OK: <n> keys`; a key removed on purpose goes in `--removed` [retro technical-fixes langtools]
`python3 -I tools/tests/test_gen_simple.py` and `python3 -I tools/tests/test_lang_tools.py` — any item touching `tools/gen-simple.py`, or the lang and merge tools: neither `build` nor CI runs them [retro technical-fixes gensimple, langtools]
A lane that registers a block or item runs the datagen check above before its end and commits `src/main/generated` (declare `src/main/generated/**` in its Owns); the orchestrator reruns it at the integration tip before each wave [retro bc-builders-gates clienta, laser, orchestrator]
Item with generated files: `runDatagen`, `commit-item.sh`, then the Acceptance (its datagen check reads `git status`); absence of generated data is tested by file (`find <dir> -name '*.json'`), never by folder [retro redpower-world alloydata, shell]
Final QA after hand-resolved lang merges: both lang files parse, no duplicate key, en_us and pt_br have the same keys, no key of `<main>` or of a lane commit lost [retro bc-builders-gates qa-final]

## Disposable service
—

## Contract
Registry ids (`<modid>:<path>` of blocks, items, block entities, menus, recipe types), saved block-entity and component data, recipe JSON formats and `src/main/resources/fabric.mod.json`: changing one breaks existing worlds [owner]
No contract fixture yet: `—`

## Union files
`src/main/resources/assets/*/lang/*.json` `src/main/resources/fabric.mod.json` [owner]
`src/main/generated/**` — never hand-merged: on conflict take either side and re-run `runDatagen`, then add the result [retro ic2-machines]
Conflict only in lang and generated files: `tools/finish-merge.sh` at the root of the worktree resolves, regenerates, checks and commits (last line `MERGED <hash>`); `BY HAND:` = another file is in conflict, nothing touched; a merge with several bases is finished by hand [retro technical-fixes langtools]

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
Ported block entity: list each field the original initializes at construction (and each state a tick reads through a getter, with who writes it) and whether the pure rule keeps that initial value; also whether it drops its inventory on break and the saved keys as the original writes them (an overwrite or a key never read back is flagged) [retro addons-chests am-block, am-rule; bc-builders-gates table, rmarks]
Block entity that fronts shared or global storage (the ender chest): the plan says `clearContent()` is a no-op, so no caller (`Clearable`) empties the shared inventory through one block [retro storage-music es-chest QA-01]
Ported block and rule, beyond the block entity: every field set at placement (orientation, owner) and each transform the original renderer applies by it, as a block-state property or a save key (and whether block-state x/y rotations can express it; a turn in degrees states its sense); for each tick hook, whether it writes the field or only returns a value and who reads the return, and a floor or cap only where the code has one; each slot's item automation and accepted items (the original `Slot` subclass, or "any"); harvest tool; 1.2.5 `setBlastResistance(r)` written as today's 3r/5 [retro forestry-core enricher, rules, engines, generator, finish, base, orchestrator]
Ported class: list its superclass chain and every method it inherits or overrides, and grep each hook name of the API base class (e.g. every public method of `BptBlock`) across all mods of the pack before sizing the rules [retro bc-builders-gates enricher]
Ported rule: each number, limit, face or target the plan states cites the reference statement it comes from, followed to its caller in the 1.2.5 game code, and says whether it bounds the whole rule or one step; a pure rule already planned is cited by its method, not restated [retro redpower-world rworld, tools, plants, stone]
PLAN § Close lists every doc line the run makes false: `grep -rn "ainda não\|até lá" docs/` beside the mod's name; a gauge's arithmetic is planned only in the `*Geometry` class, never also in the rule [retro redpower-world qa-final]
RedPower: `CoreLib.rotToSide(rot)` is not the visible front; derive the front from the renderer and state each automated face relative to it [retro redpower-world ralloy]
Worn item that must not be repaired (it has a crafting remainder): no `minecraft:max_damage`, own wear bar; check `RepairItemRecipe`, grindstone and anvil. The original durability number is kept as the game durability (one use fewer than in 1.2.5), said in the spec [retro redpower-world paint, rmisc]
Every item of a recipe or criterion is named by its full id (`minecraft:bricks`), each tag named is checked in the game data, and a "class not found" of `api.md` is resolved with `mc-api.sh find` before the lanes start [retro redpower-world alloydata, alloy, tools]
Ported screen: list every string the original draws and give each a lang key in a data lane of the same or an earlier wave; a value that depends on server-only state (neighbour inventories, recipes, machine state) reaches the screen through the menu's synced data or the update tag, never computed on the client [retro bc-builders-gates clientb, clientc, table, orchestrator]
Renderer or screen item: its arithmetic (stage→sheet, flame/gauge rows, clamps, fallbacks) lives in a pure `*Geometry` class with a JUnit test, and a menu with packed data slots gets a gametest reading each accessor back (a value above 65535 included); both in the item's Acceptance [retro forestry-core orchestrator: 4 of 6 code QAs asked for them]
Every new `c:` tag gets a `tag.<kind>.c.<path>` name in PLAN § Names, both languages [retro forestry-core base]
Names and descriptions in the plan are written by the enricher in our own words, both languages; never "take it from the original" (original texts are never copied) [retro bc-builders-gates enricher, QA-datasil-01]
Mixin item: paste into `api.md` the `javap -c` lines of the target call (owner class of the INVOKE), beside its signature [retro addons-chests cables]
Plain blocks and items (a cube block or a flat item with names, loot, one recipe, tags and id rows): the plan gives the item a table and the dev runs `python3 -I tools/gen-simple.py <table.json>`, which writes the registration class, its `*Data` class, its `*DataTest`, the lang lines and the `ids.md` rows once; the rest of the item is written by hand over those files (table format: the header of `tools/gen-simple.py`; `tab` is a name of `CoreCreativeTab.Tab`; `--names-only` writes only names and id rows) [owner 2026-12-15]

Every machine ported in a run: the plan states, before the first wave, one criterion for what a world reload keeps (default: the work goes on where it stopped, owner 2026-12-15) and one for what a pipe fills, each compared with the original [retro forestry-factory orchestrator, enricher, rcraft, rliquid]
A blanket slot rule ("outputs take nothing by hand") is checked slot by slot against what the rule reads from that slot: one slot may be both product and container input [retro forestry-factory screensb, orchestrator]
Ported tick: the plan quotes the order of the whole tick chain from the reference, superclass first, and the return of each branch of the work step, the starting and the last one included [retro forestry-factory machine, rcraft, rliquid, enricher]
A helper the ported class calls (neighbour search, recipe match) is opened, and its faces, order, filters and inputs are cited, never inferred from its name [retro forestry-factory workshop, rcraft, rbrew]
A new recipe format lists under May touch the tests that walk every recipe file (`grep -rln 'getAsJsonObject("result")' src/test`) [retro forestry-factory brewing]
Ported rule, reach: cite EVERY caller, in the reference, of the state or method the rule stands for (grep the symbol), and compare its reach (neighbours or whole network) with the planned accessor [retro logistics enricher, basic, rrequest]
A ported rule that receives a predicate, returns a sentinel (null, false, unknown) or names an entry face says what the reference method behind it checks, what each caller does with the sentinel, and which callee interprets the face [retro logistics rchassis, rroute, transport]
Ported screen: list its widgets with positions, what its close key does, which screen it returns to, and the scale of each graph (low end, high end, labels) [retro logistics enricher, chassis, rlogic]
An action planned "on load", "on join" or on an event names the hook that runs it and who owns that file [retro logistics craft, chassis]
A plan of three waves or more has a flow gametest lane in the wave where the first whole flow exists, with a crowd case and a save-and-load case: the bugs between lanes are in no lane's diff [retro logistics orchestrator, qa-final]
A claim "the original never does X" cites the line that prevents it and a grep showing that its guard is ever set [retro logistics orchestrator]
When a run saves work the original forgot, list every state that work depends on and what the original repaired by forgetting: the one saved without the other never heals [retro logistics fixfinal]
A contract that later lanes consume is planned as an interface sketch in the lane that makes it: who owns an argument after the call, nullability, when each hook runs [retro logistics enricher]
An item's Acceptance names only tests that compile with that item and the ones before it; the lane header names the sections of `api.md` and `26.4.md` it needs [retro logistics request, core]
An Acceptance that asserts absence (`! git grep`) is run against the names the item itself creates and the legitimate uses left; a new check names the fault it must fail on, and the dev shows that red once [retro technical-fixes enricher, clientb, clientc]
An item that changes a lang value or removes an id greps the old value (both languages) or the id over `src/` and all of `docs/`, and puts every hit under May touch [retro technical-fixes checks, tabsend, enricher]
An item that limits or caches a lookup says what is decided on the stale answer, and its gametest acts inside the window [retro technical-fixes qa-final]
A fact about who creates, reads or writes something (the mod of a material, a field reached by reflection) cites the opened line [retro technical-fixes tabs, redpower, enricher]
A tool that wraps a Gradle task has one Acceptance step with the real command: a stand-in hid the datagen cache [retro technical-fixes langtools, enricher]
A plan that reads what a neighbour holds checks, per block named, whether its storage shows it (`InsertionOnlyStorage`, `SingleSlotStorage`); "is the neighbour loaded" is `hasChunkAt`, never `isLoaded` [retro logistics supply, enricher]

## Visual or e2e QA
— (`./gradlew runClient` opens a window through WSLg on software rendering; manual, the owner's) [session]

## Closing docs
API difference found: `docs/fabric-delta/` in the same commit as the fix [CLAUDE.md]
Design decision or open point: `docs/design/` [docs]
Behaviour spec of an original mod: `docs/modpack/` [docs/modpack/README.md]
A spec line that weakens a behaviour cites the decision that accepted it; with none, it is a QUESTION, not a doc line [retro technical-fixes qa-final]
Glossary: `docs/GLOSSARIO.md` [docs]
Plan concluded: the "Situação" column of the rows it closes in `docs/OBJETIVO.md` [docs/OBJETIVO.md]
Feature map: `docs/features/README.md` and the file of each mod the run touched (`/wh:feature-docs`) [docs]
Changelog: —

## Report
`docs/reports/<date>-<slug>.md` [default]

## Models
Structurer: `sonnet`. Enricher: `fable`. Mechanical lane (`Kind: mechanical`): `sonnet`. Structural lane: `opus`. Code QA: `sonnet`. Final QA: `opus` [owner, token review 2026-12-12]

## Worktree commands
Commit and push of an item in one call: write the message (id first, trailers last) to a file in the scratchpad, then `/home/walter/good-old-times/scripts/commit-item.sh <message-file> <path>...` (stages only the paths named, refuses `master`, prints `<hash> <branch> pushed`); no separate `git add`/`git status`/`git log` round trips around it [token review 2026-12-12: ~30% of dev Bash calls were git/board protocol]
Run it from the worktree (`cd <worktree> && …/commit-item.sh …`: it uses the cwd's git); multi-line Java edits go through Edit or a patch script in the scratchpad run by path, never `python3 -c` with Java quotes [retro forestry-core rules, engines]
Index of the worktree: `scripts/worktree-index.sh`, run once in the worktree before editing, in place of the `codegraph init -y .` the dev instructions name: it copies the main checkout's index and syncs it (about 2 s against 10 s). `commit-item.sh` syncs that index after each commit: no `codegraph sync` by hand [owner 2026-12-15]
