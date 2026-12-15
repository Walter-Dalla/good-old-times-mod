# Forestry 1.4.4.5-FTB, part 2 of 5 (processing machines and liquids) · 2026-12-15 · impl/forestry-factory · PR on GitHub

Recreates the `factory` package of Forestry: eight machines, five liquids, cans and capsules, machine recipes as data, and the hooks into the engines and BuildCraft, over the plan `docs/plans/forestry-factory/` (P-027). The plan held the owner's decisions; one question was asked during the run.
18 lanes, 70 items, 4 waves, all landed with their Acceptance at exit 0. W1: base, shell, assets, rliquid, rbrew, rcraft. W2: liquids, recipes, machine, rgeom. W3: fuels, bchooks, bottler, mclient, brewing, workshop. W4: screensa, screensb.

## Errors
- No test, build or check failure remains.
- Merge conflicts: only generated files (`mineable/pickaxe.json` and the datagen `.cache`), rebuilt with `runDatagen`; the final QA found no other hand-resolved hunk.
- Fixed at integration: the moistener refused a water bucket by hand (acb2a14a). The shared slot layout closes every product slot, and in the moistener that slot also takes the water containers. The code QA missed it and a gametest pinned the wrong behaviour; lane screensb found it in the original container.
- The plan was stale at the start (10 moved files) and was refreshed before wave 1.

## Open items
- The owner's visual check: nobody saw the eight machines, the screens or the items drawn in the game → P-076
- Fidelity choices, low risks and code debts (repeated render and gametest helpers) → P-077
- Recipes that need bees → P-029; recipes that need other Forestry parts and two IC2 integrations (8 bog earth from a water cell, water and lava cells in BuildCraft's combustion engine) → P-030
- Decisions taken without the owner, each written in the specs: product slots take nothing by hand; first recipe by id; containers of other mods no longer fill the biogas engine and the bio generator (part 1 accepted them); a gauge tooltip that 1.2.5 did not have; the six plain items sit after the containers in the creative tab → P-077
- New saved formats: ids of the Forestry sections of `docs/modpack/ids.md`, the block entity keys in § Campos of the three specs, seven machine recipe formats (`recipe/forestry_<machine>/`). Nothing existing changed; `EngineFuel` gained `BIOFUEL`, last.
- Secrets scan skipped in every QA: `gitleaks` is not installed.

## Consultations
- rcraft forestry-factory-19 · what a reload keeps, and which liquid a pipe may put in · every machine resumes where it stopped (owner); pipes as each original `fill` · impact other lanes · enricher and owner
- liquids forestry-factory-24 · a filled can with no room in the inventory · nothing happens, as in the original · impact item · orchestrator
- machine forestry-factory-27 · order of a tick, and how to ask the biome for rain · work step first; biome query apart from the weather · impact lane · orchestrator
- bottler forestry-factory-41 · shared slot code that the bottler never calls · proved by a test subclass · impact item · orchestrator
- brewing forestry-factory-45 · two recipes more in the test pack · yes · impact item · orchestrator
- workshop forestry-factory-48 · sides the carpenter pulls from · the four horizontal ones, skipping MJ receivers · impact item · orchestrator
- brewing forestry-factory-46 · two IC2 data tests that expect an object in `result` · read it only when it is one · impact item · orchestrator

## QA
Code QA: one per lane, 18. Two high findings, both from the reload decision that came after the code: QA-rbrew-01 (0a741743) and QA-rbrew-02 (ba69b681), fixed and retested.
- Also fixed: QA-shell-01 (2133fcff), QA-shell-02 (39d0d23c), QA-rliquid-02 (5eb93f60), QA-rbrew-03 and 04 (93351f48), QA-liquids-02 (18ffa83c), QA-bchooks-01 (0be8f3f6), QA-screensb-01 (acb2a14a).
- Closed by a later lane: QA-rcraft-01, QA-rcraft-02, QA-recipes-02, QA-machine-02. Glossary of QA-machine-01: in the closing docs.
- Recorded: QA-rliquid-01, QA-liquids-01, QA-recipes-01, QA-fuels-01, QA-fuels-03, QA-mclient-01, QA-workshop-01 (P-077). Nothing to do: QA-fuels-02, QA-liquids-03, QA-rgeom-01, QA-mclient-02, QA-brewing-01, QA-screensb-02.

Final QA at 96c94c5a: `build` exit 0 with 3539 unit tests and 896 game tests, datagen clean, 794 textures and 497 sprites checked, 855 lang keys in both languages. One medium and five low findings, all fixed: QA-final-01 (1345b442, shift-click now tops up the same item in any slot first), QA-final-04 (ec3d9148), QA-final-02, 03, 05 and 06 (b295dae2).
Retest at b295dae2: QA-final-01 and QA-final-04 fixed, nothing back; `build` exit 0 with 3537 unit tests and 898 game tests, datagen clean. The commits after it touch only documents and the profile.
Not covered: how anything looks (P-076).

Deeper review, only if the owner wants it: `/code-review ultra <PR number>` (multi-agent in the cloud, billed).

## Problems found
- Containers of the original's IC2 cells have no path into our engines (`PluginIC2`, BuildCraft's IC2 submodule); no plan had them → P-030
- The totals line of `docs/PLANO-MESTRE.md` counted finished runs; corrected in the closing docs.

## Cost
| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-5 | 185 | 458 | 739359 | 41080653 | 112940 | 24% |
| wh:impl-enrich · Refresh the forestry-factory plan | claude-fable-5-2 | 59 | 128 | 475498 | 9652153 | 65468 | 9% |
| wh:impl-dev · Lane workshop (W3) | claude-opus-5-5 | 28 | 58 | 301668 | 5755351 | 86889 | 6% |
| wh:impl-dev · Lane rbrew (W1) | claude-opus-5-5 | 23 | 50 | 389861 | 3076987 | 62188 | 6% |
| wh:impl-dev · Lane brewing (W3) | claude-opus-5-5 | 28 | 62 | 248475 | 4803183 | 73783 | 5% |
| wh:impl-dev · Lane machine (W2) | claude-opus-5-5 | 25 | 52 | 257022 | 4078492 | 67786 | 5% |
| wh:impl-dev · Lane rliquid (W1) | claude-opus-5-5 | 20 | 44 | 351321 | 2372500 | 50220 | 5% |
| wh:impl-dev · Lane rcraft (W1) | claude-opus-5-5 | 20 | 42 | 203606 | 2894531 | 65641 | 4% |
| wh:impl-dev · Lane recipes (W2) | claude-opus-5-5 | 18 | 36 | 183199 | 2208455 | 49241 | 3% |
| wh:impl-dev · Lane liquids (W2) | claude-opus-5-5 | 24 | 54 | 163842 | 2942904 | 36882 | 3% |
| wh:impl-qa · Final QA of forestry-factory | claude-opus-5-5 | 15 | 32 | 297283 | 2425864 | 18882 | 3% |
| wh:impl-dev · Lane bottler (W3) | claude-opus-5-5 | 16 | 34 | 150107 | 1764773 | 36184 | 3% |
| wh:impl-dev · Lane bchooks (W3) | claude-opus-5-5 | 15 | 32 | 166262 | 1635330 | 26614 | 2% |
| wh:impl-dev · Lane rgeom (W2) | claude-opus-5-5 | 14 | 30 | 153356 | 1406826 | 32067 | 2% |
| wh:impl-dev · Lane fuels (W3) | claude-opus-5-5 | 18 | 38 | 143176 | 1952460 | 23014 | 2% |
| wh:impl-dev · Lane screensb (W4) | claude-opus-5-5 | 15 | 32 | 156712 | 1540325 | 20425 | 2% |
| wh:impl-dev · Lane mclient (W3) | claude-opus-5-5 | 18 | 38 | 119420 | 1669750 | 22567 | 2% |
| wh:impl-dev · Lane screensa (W4) | claude-opus-5-5 | 18 | 38 | 119179 | 1659039 | 18147 | 2% |
| wh:impl-dev · Lane assets (W1) | claude-sonnet-5-5 | 20 | 40 | 59141 | 922701 | 9305 | 1% |
| wh:impl-dev · Lane shell (W1) | claude-sonnet-5-5 | 21 | 42 | 60657 | 943846 | 8114 | 1% |
| wh:impl-qa · Code QA of lane machine | claude-sonnet-5-5 | 12 | 24 | 84249 | 786976 | 9548 | 1% |
| wh:impl-qa · Code QA of lane rcraft | claude-sonnet-5-5 | 17 | 34 | 77508 | 839450 | 9632 | 1% |
| wh:impl-dev · Lane base (W1) | claude-sonnet-5-5 | 17 | 34 | 55726 | 759652 | 8047 | 1% |
| wh:impl-qa · Code QA of lane brewing | claude-sonnet-5-5 | 9 | 18 | 73551 | 382581 | 4461 | 1% |
| wh:impl-qa · Code QA of lane workshop | claude-sonnet-5-5 | 11 | 22 | 54610 | 449111 | 6147 | 1% |
| wh:impl-qa · Code QA of lane fuels | claude-sonnet-5-5 | 9 | 18 | 59642 | 338376 | 6193 | 1% |
| wh:impl-qa · Code QA of lane liquids | claude-sonnet-5-5 | 8 | 16 | 60009 | 302423 | 4630 | 1% |
| wh:impl-qa · Code QA of lane recipes | claude-sonnet-5-5 | 8 | 16 | 50033 | 337039 | 4559 | 0% |
| wh:impl-qa · Code QA of lane screensb | claude-sonnet-5-5 | 8 | 16 | 44366 | 239481 | 4622 | 0% |
| wh:impl-qa · Code QA of lane rliquid | claude-sonnet-5-5 | 6 | 12 | 46605 | 159959 | 4464 | 0% |
| wh:impl-qa · Code QA of lane rgeom | claude-sonnet-5-5 | 7 | 14 | 39628 | 234677 | 3581 | 0% |
| wh:impl-qa · Code QA of lane bchooks | claude-sonnet-5-5 | 5 | 10 | 40771 | 148641 | 3403 | 0% |
| wh:impl-qa · Code QA of lane bottler | claude-sonnet-5-5 | 5 | 10 | 33921 | 137441 | 2579 | 0% |
| wh:impl-qa · Code QA of lane mclient | claude-sonnet-5-5 | 6 | 12 | 26534 | 159786 | 2902 | 0% |
| wh:impl-qa · Code QA of lane screensa | claude-sonnet-5-5 | 5 | 10 | 28506 | 127694 | 2850 | 0% |
| wh:impl-qa · Code QA of lane rbrew | claude-sonnet-5-5 | 5 | 10 | 26694 | 114341 | 3084 | 0% |
| wh:impl-qa · Code QA of lane assets | claude-sonnet-5-5 | 4 | 8 | 34214 | 75914 | 1583 | 0% |
| wh:impl-qa · Code QA of lane shell | claude-sonnet-5-5 | 5 | 10 | 25242 | 114741 | 2350 | 0% |
| wh:impl-qa · Code QA of lane base | claude-sonnet-5-5 | 6 | 12 | 22301 | 147168 | 1812 | 0% |
| wh:impl-qa · Retest QA of lane rbrew | claude-sonnet-5-5 | 6 | 12 | 19925 | 129645 | 1861 | 0% |
| wh:impl-qa · Final QA retest of two findings | claude-opus-5-5 | 1 | 2 | 6854 | 10626 | 469 | 0% |
| Total | | 760 | 1660 | 5650033 | 100781845 | 975134 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 4 | 8 | 60197 | 157435 | 1272 | 1% |
| 2 Enrich | 6 | 16 | 42728 | 535548 | 2861 | 1% |
| 3 Execute | 103 | 272 | 194126 | 25315790 | 57412 | 13% |
| 4 Code QA | 57 | 128 | 356088 | 12261224 | 31614 | 8% |
| 5 Final QA | 2 | 4 | 5140 | 363401 | 1146 | 0% |
| 6 Close | 13 | 30 | 81080 | 2447255 | 18635 | 2% |

Heaviest agent: the orchestrator's session; heaviest phase: 3 Execute. Measured before the retest ended and before the PR.

## Consolidated retro
| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Steering doc | No single criterion for reload and for pipe filling; two high findings and rework (enricher, rcraft, rliquid, orchestrator) | Profile § Enricher reading: both criteria stated before the first wave | applied |
| 2 | high | Code standard | Product slots closed by a blanket rule; the moistener lost its water by hand (screensb, orchestrator) | Profile § Enricher reading: check the rule slot by slot | applied |
| 3 | medium | Steering doc | Tick order, last work step and durations in the plan contradicted the reference (enricher, machine, rcraft, rliquid) | Profile § Enricher reading: quote the tick chain and each branch's return | applied |
| 4 | medium | Information access | Helpers judged by name: six faces for four, finder without the box (workshop, rcraft, rbrew) | Profile § Enricher reading: open the helper and cite it | applied |
| 5 | medium | Information access | A recipe whose `result` is a string broke four IC2 data tests (brewing) | Profile § Enricher reading: list those tests under May touch | applied |
| 6 | medium | Automatic check | A reloaded MJ store loses 1 MJ on its first tick: tests green alone, red in the build (brewing) | Profile § Tests: settle the store first | applied |
| 7 | medium | Code standard | Render and gametest helpers copied between classes (mclient, workshop, brewing) | Shared helpers | P-077 |
| 8 | medium | Automatic check | `gitleaks` is absent (all QAs) | Install it | owner, outside the repo |
| 9 | medium | Tool economy | Contract lines and file sizes copied by hand into lanes at each wave (enricher) | `wave_prep.sh` does it | owner, wh plugin |
| 10 | medium | Information access | The refresh does not say what changed in the profile (enricher) | `PLANNED.md` attaches the profile diff | owner, wh plugin |
| 11 | medium | Tool economy | Acceptance logs written by hand (base) | A check refuses a log without the header of `acceptance.py` | owner, wh plugin |
| 12 | medium | Information access | How a click reaches a screen, and rain in gametests, are not in the delta docs (screensa, machine) | `docs/fabric-delta/26.4.md` | applied |
| 13 | low | Tool economy | No way to print the bytecode of one method (mclient, screensa) | `scripts/mc-api.sh code <Class> <method>` | owner |
| 14 | low | Automatic check | Test names added in a wave are in no Acceptance (enricher) | `LANES.md` §2 | owner, wh plugin |
