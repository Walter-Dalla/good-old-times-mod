# core-foundation · common foundation for the 12 mods · 2026-12-11 · impl/core-foundation · PR on GitHub
Run 1 of `docs/PLANO-MESTRE.md` (pending P-016). Lanes:
base: DONE · 3 items · f18e45f (W1: entry points, texture modules, block registrar and single tag writer)
tin: DONE · 3 items · df339c8 (W2: tin and bronze, tin generation, id table)

Final QA at bd2fcdb: 126 JUnit tests green, 16 of 16 gametests, `runDatagen` with no drift, `gen-textures.py --check` → `textures OK: 20`, build with no new warning.

## Errors
- No red test, check or lint at any merge; both lane merges were clean (no conflict).
- API difference found by the lanes: `docs/fabric-delta/26.4.md` described worldgen with `OreConfiguration`, `ConfiguredFeature` and `AddFeaturesBiomeModifier`, absent from the 26.4 API. Corrected in eca7b0f (ore feature, placed feature, `BiomeModifiers.addFeatures`, async `buildRegistry`, one tag provider per registry, no tin/bronze/silver conventional constants) and d4176b1 (rows in the quick table of `docs/fabric-delta/README.md`).

## Open items
- **Visual check by the owner** → P-042: the four new textures, the creative-tab order, tin drops and smelting, and how much tin generates in a new world.
- **P-001 and P-010** still say `status: open` though PR #4 landed them: the owner closes them (`status: done`, move to `pending/done/`).
- Enricher decisions the owner may review (not asked): call order of the 14 entry points (Core, IronChests, Ic2, AdvancedMachines, CompactSolars, BuildCraft, LogisticsPipes, Forestry, RedPower, WirelessRedstone, EnderStorage, PortalGun, MusicBox, Ee2), which is also the creative-tab order; tin ore also smelts in the blast furnace and gives 0.7 experience (1.2.5 had neither); the IC2 pass uses mean 25.5 because today's provider truncates where the original rounded.
- Owner answers (2026-12-11): bronze is the ingot only, with no recipe until `ic2-machines`; tin at the original absolute heights, stone only, no deepslate block; tin ore needs a stone pickaxe.
- Rule for later runs (contract): a `<Mod>Data` with ores queues its worldgen with one line in `CoreData`'s static initializer (Fabric runs `buildRegistry` before `onInitializeDataGenerator`), and every id a run registers gets a row in `docs/modpack/ids.md` (`IdsDocTest` turns red otherwise).

## Consultations
— (no consultation)

## QA
| Id | Type | Severity | Where | Evidence | Fix |
|---|---|---|---|---|---|
| QA-base-01 | risk | low | `CoreData.java` tag queues | Static queues, filled in `addProviders` and read in `addTags`; fine for one datagen run per JVM, and repeated entries are deduplicated | recorded, no change |
| QA-base-02 | risk | low | `CoreBlocks.java` `MINED` | Unsynchronized static list; registration is single-threaded | recorded, no change |
| QA-tin-01 | risk | low | `CoreGameTests` tin vein tests | The test box stays filled with stone or deepslate when an assertion fails before the final clean-up | recorded, optional (`finally`) |
| QA-final-01 | standard | low | `docs/fabric-delta/README.md` quick table | No old → new rows for the ore feature and the biome modifier | fixed in d4176b1 (checked by reading the table; no code) |

## Problems found
- `docs/design/energia.md` still lists copper as undecided, though `docs/OBJETIVO.md` decided to use the game's copper (protected doc: the owner's).
- `scripts/mc-api.sh` answers ABSENT for classes that exist only under `.impl.`, and fails with a bare `find` error in a fresh worktree until a first `./gradlew compileJava` (protected: the owner's; retro rows 2 and 5).

## Cost
| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| wh:impl-enrich · Enrich core-foundation plan | claude-fable-5-2 | 54 | 116 | 255199 | 9057177 | 74506 | 31% |
| wh:impl-dev · Lane tin (W2) | claude-opus-5-5 | 83 | 168 | 179660 | 10434302 | 66603 | 30% |
| orchestrator (main session) | claude-opus-5-5 | 61 | 144 | 150439 | 6460190 | 22505 | 18% |
| wh:impl-dev · Lane base (W1) | claude-opus-5-5 | 44 | 88 | 111330 | 3355628 | 37093 | 13% |
| wh:impl-qa · Final QA core-foundation | claude-opus-5-5 | 20 | 40 | 79546 | 1039345 | 9296 | 4% |
| wh:impl-qa · Code QA lane tin | claude-sonnet-5-5 | 6 | 12 | 63663 | 204507 | 2593 | 2% |
| wh:impl-qa · Code QA lane base | claude-sonnet-5-5 | 9 | 18 | 48328 | 286223 | 3285 | 2% |
| Total | | 277 | 586 | 888165 | 30837372 | 215881 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 6 | 12 | 64700 | 234769 | 1704 | 3% |
| 2 Enrich | 13 | 34 | 37535 | 943505 | 4274 | 3% |
| 3 Execute | 16 | 42 | 17109 | 1818252 | 5162 | 4% |
| 4 Code QA | 11 | 22 | 12744 | 1328164 | 4934 | 3% |
| 5 Final QA | 8 | 18 | 10573 | 1102221 | 2823 | 3% |
| 6 Close | 7 | 16 | 7778 | 1033279 | 3608 | 2% |

## Consolidated retro
| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Information access | enricher, tin, orchestrator: `docs/fabric-delta/26.4.md` described worldgen by data with classes absent from 26.4 and said nothing of the one-tag-provider rule; the real shape took about ten lookups and a prototype | Worldgen and datagen facts in `26.4.md` and the README quick table | **applied** (eca7b0f, d4176b1) |
| 2 | medium | Tool economy | enricher: `scripts/mc-api.sh` drops `.impl.`/`.mixin.` classes, so an impl class reads as ABSENT | `scripts/mc-api.sh`: print `IMPL ONLY: <fqn>` when only impl classes match | owner (protected) |
| 3 | medium | Automatic check | enricher: the plan dictated a `GeneratedTagsTest` assertion ("five chests first") that the next lane was bound to break; seen only at the W2 wave | wh `RISKS.md`: check plan-dictated tests against the later items of the plan | owner, outside the repo (wh plugin) |
| 4 | medium | Tool economy | enricher: the RTK hook rewrote `cat`/`grep` after the permission review twice | Enricher prompt: type the `rtk` form (or `Read`) from the first call | owner, outside the repo (wh plugin) |
| 5 | medium | Information access | tin: `scripts/mc-api.sh` failed in a fresh worktree until a first `compileJava`; values and call order needed `javap -c` by hand | `scripts/mc-api.sh`: a clear "run compileJava once" message, and a `code <Class>` mode over `javap -c -p` | owner (protected) |
| 6 | medium | Steering doc | orchestrator: `/wh:implementation` with no argument took all 41 open pending files, although the master plan releases only run 1; P-001 and P-010 still open | Close P-001/P-010; `intake.sh` with no argument and many open files should ask | owner (pending files) / wh plugin |
| 7 | low | Steering doc | orchestrator: rules for later runs (static worldgen queue, one `getName()` per provider, id rows) live only in `docs/modpack/ids.md` | Profile § Enricher reading: `docs/modpack/ids.md` under "Always" | **applied** (profile, this commit) |
| 8 | low | Profile | qa-final, base: the quiet suite prints no counts; `runGameTest` prints an expected eula stack trace that reads like an error | Profile § Tests: where the counts are; § Build: the eula trace is expected | **applied** (profile, this commit) |
| 9 | low | Steering doc | enricher: P-016 pointed the tin numbers at package folders; world generation lives in the mod's root class | `docs/modpack/README.md`: one line saying so | owner (protected) |
| 10 | low | Automatic check | enricher: `plan_lint.sh` counted machine-written `src/main/generated/` toward the lane ceiling (94 files) | A "generated folders" profile line that `plan_lint.sh` skips | owner (wh plugin) |
| 11 | low | Code standard | tin: "append only" on the JSON lang files still edits the previous last line (comma) | Profile § Union files: allow the comma edit | owner (profile rule) |
| 12 | low | Tool economy | tin: items 4 and 5 rerun `runDatagen` and gametests, which `build` reruns at lane end; orchestrator: one 39.5 KB read of plan and lanes | Last item's Acceptance = full `build`; orchestrator reads only the lane headers | owner (wh plugin) |
| 13 | low | Tooling | base: a line-number `sed -i` deletion left a stray `}`; 48 files from one pattern were made with a throwaway generator in the worktree | `ENVIRONMENT.md`: print the lines around a cut; name the generator pattern | owner (wh plugin) |
