# Building and testing

Read when writing, running or repairing a test. Commands and the rest of the rules: `.claude/profile/implementation.md` § Tests.

## Build

- First build in a new worktree downloads and prepares Minecraft into the worktree's `.gradle/` (about a minute) [session]
- `check` (so `build`) also runs `runGameTest`, the server gametests of `src/gametest/` (about 35 s more; where `/dev/shm` exists the test world lives in memory, one folder per checkout, removed after the run) [build.gradle: fabricApi.configureTests, loom.runs.gameTest]
- A Java stack trace with `Failed to load eula.txt` before the gametest results is the expected vanilla EULA warning, not a failure; the verdict is `All <n> required tests passed` and the exit [retro core-foundation]

## Closed lists and expected numbers

- Closed tables: `Ic2MachineRecipeDataTest.table()` lists every macerating/extracting/compressing recipe file and `Ic2MaterialCraftingDataTest` every crafting recipe that makes a material; an item adding one of those recipes also adds its row (plan it under May touch) [retro ic2-rest crop-block]
- Closed list of lang keys: `LogisticsLangTest` takes every key containing `logistics`; an item adding one puts it under May touch [retro technical-fixes tabs]
- Closed lists of gametest and tag ids: `EntryPointsTest` compares the gametest `fabric.mod.json` and each mod's area list (`FORESTRY_AREA_GAMETESTS` …) by equality, and `MaterialsDataTest` the generic `c:ores`, `c:ingots`, `c:storage_blocks` tags; an item adding a gametest class or a generic-tag member puts that test file under May touch [retro forestry-core enricher, base]
- Expected numbers of a ported rule: step the reference statements in `$HOME/.jdks/jdk-25.0.5.1+2/bin/jshell -q <file.jsh>` from the scratchpad, never rate × ticks [retro bc-energy]

## Reading a result

- Counts: the quiet run prints none; read the `tests`/`failures`/`errors` attributes of `build/test-results/test/*.xml`, e.g. `python3 -I -c "import glob,xml.etree.ElementTree as E;r=[E.parse(f).getroot() for f in glob.glob('build/test-results/test/*.xml')];print(*(sum(int(x.get(k)) for x in r) for k in ('tests','failures','errors')))"` [retro core-foundation, ic2-energy]
- Development runs are silent: `build.gradle` sets `ALSOFT_DRIVERS=null` for every Loom run, `runClient` included (owner, 2026-12-22). To hear a sound, use the jar in the Windows profile, or take that line out for one run without committing it [QA-final-01]
- Test counts and anything else under `build/` are read only after a real run (`scripts/gw --fresh <arguments>`); `build`, `runClient` and the start-app commands stay on `./gradlew` [scripts/gw]
- Never repeat a test or Gradle command when no file changed since its last run: its log in the scratchpad is the result [owner 2026-12-15]
- A red test run: the quiet Gradle log shows only the count; `grep -B2 -A6 '<failure' build/test-results/test/TEST-<class>.xml` gives the test and assertion [retro bc-builders-gates rmarks, rbpt]
- A suspected flake: `python3 -I tools/repeat-gametest.py <Class> <n>`; when the plain runs stay green, write throwaway copies of the test that sweep the phase (one per tick offset, hundreds in one run) before repeating more; the fix is proven by that sweep, red before and green after; keep the whole game log (`build/run/gameTest/logs/latest.log`) of every red [retro technical-fixes ic2fix, logtests, enricher]

## Gametests

- A rule with an alternating step (a unit every second tick) is checked in a gametest over an even window, as a delta between two readings [retro forestry-core generator]
- A hopper only pulls from the block above: extraction from a side is tested through `ItemStorage.SIDED` [retro redpower-world alloy]
- Damage enchantments show only with `makeMockServerPlayer(GameType)`; after `makeMockPlayer(GameType.CREATIVE)` the test calls `updatePlayerAbilities` [retro redpower-world tools, paint]
- Gametests run near world x 12 000 000: floats in world coordinates lose precision there (an original float walk looped forever); a hung `runGameTest` = `jstack <pid of net.fabricmc.devlaunchinjector.Main>` [retro bc-builders-gates builder]
- A gametest whose waits sum above 20 ticks sets `@GameTest(maxTicks = …)`, a compile-time constant (no `Math.max`) [retro bc-builders-gates gates, laser]
- The gametest world is a desert (hot, arid): a test that depends on the biome sets it with `GameTestHelper.setBiome` and puts `Biomes.DESERT` back in a `finally` [forestry-finish]
- Generated terrain: the server takes its dimensions from `src/gametest/resources/data/minecraft/worldgen/world_preset/flat_all_dimensions.json`, the game's own file plus `good-old-times-gametest:real_end`, a real End; a real overworld is added the same way. Example: `ForestryHiveGameTests.theGeneratedEndHasHives` [forestry-finish qa-final]
- Clock and weather are one for the whole batch: a test that needs day, night or rain puts them back in the same tick (`ForestryBeeKit.atNoon`), and one that runs for many ticks survives another test's night [forestry-finish flow]
- A world-wide record (`BeeTracker`) is written by the tests beside: assert a delta within one tick, or something only this test makes [forestry-finish flow]
- A menu at disconnection: `player.disconnect()` then `PlayerList.remove(player)`; the player is saved before the menu closes, so what `removed()` changes is not in the save [forestry-finish analyzer]
- The gametest world is creative: a rule that reads `MinecraftServer.getDefaultGameType()` builds for free there; never flip the default (global, mock players follow it), use a non-saved per-block-entity test override [retro bc-builders-gates builder, agent_chat 09]
- A gametest that measures MJ exactly settles the store first (one tick at 0 MJ), also after a reload: a stored MJ may be lost on the first tick [retro forestry-factory brewing]
- In `succeedWhen`/`thenWaitUntil`, check for null before using a value that is not ready yet: any exception other than a gametest assertion stops the server [retro logistics core]
- No `ItemStack` (nor a key built from one) in a static field of a gametest class: the server stops at start, "Components not bound yet" [retro logistics qa-final-retest]
- A gametest never releases a forced chunk (`setChunkForced(false)`): the framework shares them between tests, and the neighbours stall [retro logistics qa-final]
- A gametest that writes a process-wide registration uses a value that changes no other test: a filtered green does not prove order independence [retro logistics bcitems]
- A mod with several gametest lanes gets one package-private test kit class in the first of them; later lanes extend it instead of copying helpers [retro logistics modules]
- A gametest leaves nothing that still acts on its surroundings (hot reactor, lit explosive): the structures of a batch are about 15 blocks apart and stay until the batch ends [retro technical-fixes ic2fix]
- A logistics gametest that breaks or mends a line asserts what left = what came + what was lost, never a fixed count: the pipes find a mended line up to 20 ticks apart [retro technical-fixes logtests]
- A test with `makeMockServerPlayerInLevel` that looks for entities near the player first moves the player into the structure (`player.snapTo(helper.absoluteVec(...))`): the mock is born at (0,0,0), in a chunk with no entity tick yet, red alone and green in the whole build [retro portalgun-devices]
