# forestry-finish · 2026-12-23 · impl/forestry-finish · PR on GitHub

Request: `/wh:implementation` with the plan `forestry-finish` (P-029, P-030). Bees with their genetics and machines, backpacks, crates, gear, and the links with BuildCraft and IndustrialCraft 2. This closes Forestry.

Lanes (19, seven waves, 67 items; item 67, the EMC values, had nothing to do because Equivalent Exchange is not in the mod yet):
- **W0:** wire-main, wire-client, wire-tests
- **W1:** tables, sprites, products
- **W2:** breeding, backpack-rules, beeitems
- **W3:** hives, effects, apiary
- **W4:** crates, backpacks, flow
- **W5:** analyzer, gear, apiarist
- **W6:** links

## Errors

- No test, check or lint left red. Final QA at 07e1a069: `./gradlew build` exit 0, 5218 JUnit tests, 1817 gametests; data generation with no drift; texture, sprite, lang, copied-text and tool checks exit 0; bee rules (300000 cases) and backpack rules (410000) with 0 differences from the original, planted faults caught.
- After it, only the test of QA-final-01 and docs. Full build on 9bdc52d0: exit 0, 5218 JUnit tests, 1818 gametests.
- `runClientGameTest` was not run: no portal file changed.
- Conflicts: lang and generated files, recipe counts pinned in tests (sum of both sides), and `ForestryBeeFlowGameTests` (both sides kept).
- One integration build was red (glacial bee test): the test world is a desert, hot once the climate tags existed. The test now sets its biome.
- Two PortalGun gametests failed by chance, about 0.2 % per run (random pull against 200 ticks). Limit raised to 1500; not caused by this run.
- `test_propose_sprites.py` was red from the lane that added `tools/textures/forestry.py` until the last wave, unnoticed because no build runs it. Fixed.
- Nothing was seen in the running game → P-105.

## Open items

- Fifteen fidelity choices made without the owner, each in the spec → P-104
- What the owner checks in the game → P-105
- Harness rules proposed by the retros → P-106
- **Visible change to what already existed:** an IC2 cell emptied in the bottler, fermenter, carpenter, moistener, biogas engine, combustion engine or the Logistics Pipes liquid supplier is used up, as in 1.2.5. A click on a BuildCraft tank or refinery still returns it → P-104
- Kept as the original, though they look like defects: weaving a backpack in the carpenter destroys what the old one held; the adventurer's backpack stores nothing; Forestry's bronze tools cannot be enchanted; young bees carried by a hopper stall the centrifuge (use a filter).
- Still missing from Forestry: the forester's second recipe (industrial diamond), known before this run; the EMC values, with `ee2-transmutation`.
- Contracts: new ids (`docs/modpack/ids.md`), the bee component, saved data of the apiary, backpacks and bee record, 11 gate triggers. No format that existed before changed.
- Outside this run: the plan `ee2-transmutation` needs a refresh; P-089, P-090 and P-097 wait for the owner.

**Decisions of the owner in this run:** bronze tools last 200 uses and the scoop 10; hives generate in the End, 2 tries per chunk (the original has them, but never generates them).

## Consultations

- wire-tests 7 · centrifuge recipe with no product allowed? · yes · orchestrator
- sprites 15, 16, 17 · bee layers, folder of machine sheets, crate picture · two passes; `textures/block/`; one painted sprite · enricher
- products 14 · waterproof from beeswax in no lane · added to links · orchestrator
- backpack-rules 29 · where the resupply wait lives · in each backpack · enricher
- beeitems 25 · creative list and what a broken hive drops · as the original · orchestrator
- breeding 18 · shape of the mutation conditions · no temperature field, biomes by tag · enricher
- hives 35, 36 · mangrove climate; End hive never generated · by the game's values; **owner:** generate · orchestrator, owner
- effects 39 · regeneration level, what glacial freezes · same healing and blocks as 1.2.5 · orchestrator
- apiary 32 · slots, error text, poison, young bees · as the original · orchestrator
- crates 49 · nikolite crate dead in the pack · works here · orchestrator
- analyzer 53, 54 · page II, scientific name, locator's reach and target · as the original, except the name line and the target per item · orchestrator
- backpacks 44, 45 · tag helper; another player's safe · yes; respects the owner · orchestrator
- gear 59 · level and drops of the bronze pickaxe · diamond; drops as any pickaxe · orchestrator
- apiarist 58 · what grants the achievements · picking the bee up, crafting the scoop · orchestrator
- links 64 (two, plus two by message) · fuel can, used-up cells, pinned counts · as the original · orchestrator

## QA

- Code QA of every lane. Each bug, standard, name or missing test was fixed in a `QA-<lane>-NN` commit or in the closing docs; the glossary findings became one block of rows.
- **QA-effects-01** (critical): the apiary kept 2 numbers of effect state and the effects read 8; three effects would have crashed the server. Fixed on both sides, tested, retested.
- **QA-backpacks-01** (medium): a backpack could empty another player's IC2 safe. Fixed, retested.
- **QA-beeitems-01** (medium): wear of the scoop. Fixed, retested.
- **Recorded for the owner, no code** (P-104): QA-hives-01 (ordinary taigas), QA-effects-03 (explosion drops), QA-products-04 (creative tab), QA-gear-06 (drops of the bronze pickaxe), QA-apiarist-01 (trims and repair), QA-links-04 (cell on a tank).
- **Recorded:** QA-products-05: tints and the centrifuge table were typed by hand and compared one by one with the original. QA-beeitems-07: the 3 bee items and 6 hives are registered by hand, not by a table; each has its own class or state.
- **Final QA:** no critical, high or medium finding. **QA-final-01** (missing test): hives in generated terrain. Fixed: `theGeneratedEndHasHives`, on a real End added to the test server.
- **Hives in a really generated world** (temporary run, no EULA, one seed): all six kinds appear. Overworld 22 against 29 expected by the rule, within chance; 11 in 394 chunks of the End. That is about one hive in 240 chunks around their biomes.
- **Seams between lanes** (temporary run, 12 cases, green): save and network of every new item with data, chest to apiary by pipe, crate into backpack, the missing-queen gate across a reload, mead from the bottler to the drinking.
- Deeper review, only if the owner wants it: `/code-review ultra <PR number>` (cloud, billed).

## Problems found

- The IC2 bronze suit and composite vest have an enchantment value but are in no armour tag, so the table refuses them → P-107

## Cost

| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-6 | 298 | 746 | 927958 | 66005393 | 199988 | 17% |
| wh:impl-dev · Lane links (W6) | claude-opus-5-6 | 74 | 156 | 685611 | 16037414 | 121722 | 6% |
| wh:impl-enrich · Refresh forestry-finish plan | claude-fable-5-2 | 70 | 154 | 459972 | 15913494 | 106729 | 5% |
| wh:impl-dev · Lane analyzer (W5) | claude-opus-5-6 | 48 | 102 | 556787 | 9425094 | 142517 | 5% |
| wh:impl-dev · Lane apiary (W3) | claude-opus-5-6 | 52 | 112 | 469140 | 10695246 | 113957 | 5% |
| wh:impl-dev · Lane backpacks (W4) | claude-opus-5-6 | 44 | 92 | 528155 | 7904121 | 120738 | 4% |
| wh:impl-dev · Lane apiarist (W5) | claude-opus-5-6 | 44 | 92 | 554806 | 7524293 | 106340 | 4% |
| wh:impl-dev · Lane beeitems (W2) | claude-opus-5-6 | 47 | 100 | 465807 | 9349340 | 96535 | 4% |
| wh:impl-dev · Lane gear (W5) | claude-opus-5-6 | 37 | 80 | 341650 | 9448842 | 82524 | 4% |
| wh:impl-dev · Lane flow (W4) | claude-opus-5-6 | 43 | 90 | 260088 | 8445569 | 70847 | 3% |
| wh:impl-dev · Lane products (W1) | claude-sonnet-5-6 | 57 | 118 | 225046 | 9923100 | 54380 | 3% |
| wh:impl-dev · Lane hives (W3) | claude-opus-5-6 | 36 | 80 | 293344 | 7537075 | 74002 | 3% |
| wh:impl-dev · Lane breeding (W2) | claude-opus-5-6 | 31 | 68 | 280807 | 5946324 | 86429 | 3% |
| wh:impl-dev · Lane crates (W4) | claude-opus-5-6 | 33 | 70 | 271282 | 6561519 | 57638 | 3% |
| wh:impl-dev · Lane sprites (W1) | claude-sonnet-5-6 | 50 | 104 | 212363 | 7765930 | 35577 | 2% |
| wh:impl-dev · Lane effects (W3) | claude-opus-5-6 | 30 | 64 | 214009 | 4666383 | 69156 | 2% |
| wh:impl-qa · Final QA of forestry-finish | claude-opus-5-6 | 28 | 58 | 316765 | 6038776 | 42117 | 2% |
| wh:impl-dev · Lane backpack-rules (W2) | claude-opus-5-6 | 32 | 70 | 201980 | 4600415 | 62693 | 2% |
| wh:impl-dev · Lane tables (W1) | claude-opus-5-6 | 22 | 48 | 204631 | 3128799 | 58457 | 2% |
| wh:impl-qa · Code QA of links | claude-sonnet-5-6 | 28 | 56 | 265076 | 4845624 | 29198 | 2% |
| wh:impl-qa · Code QA of apiarist | claude-sonnet-5-6 | 19 | 38 | 252439 | 3523723 | 28853 | 1% |
| wh:impl-qa · Code QA of gear | claude-sonnet-5-6 | 22 | 44 | 237184 | 3406862 | 32316 | 1% |
| wh:impl-qa · Code QA of backpacks | claude-sonnet-5-6 | 23 | 48 | 194151 | 3159146 | 31106 | 1% |
| wh:impl-qa · Code QA of beeitems | claude-sonnet-5-6 | 16 | 32 | 204596 | 2289747 | 22718 | 1% |
| wh:impl-qa · Code QA of apiary | claude-sonnet-5-6 | 15 | 30 | 199664 | 2061800 | 21340 | 1% |
| wh:impl-qa · Code QA of tables | claude-sonnet-5-6 | 17 | 34 | 198533 | 2193793 | 14568 | 1% |
| wh:impl-qa · Code QA of crates | claude-sonnet-5-6 | 14 | 28 | 204752 | 1990034 | 16179 | 1% |
| wh:impl-qa · Code QA of products | claude-sonnet-5-6 | 18 | 40 | 159392 | 2269680 | 19444 | 1% |
| wh:impl-dev · Lane wire-tests (W0) | claude-opus-5-6 | 17 | 36 | 129664 | 1627090 | 15958 | 1% |
| wh:impl-qa · Code QA of analyzer | claude-sonnet-5-6 | 10 | 20 | 186414 | 1274449 | 21065 | 1% |
| wh:impl-qa · Code QA of effects | claude-sonnet-5-6 | 13 | 26 | 152116 | 1283964 | 17386 | 1% |
| wh:impl-qa · Code QA of breeding | claude-sonnet-5-6 | 11 | 22 | 159324 | 1209676 | 15383 | 1% |
| wh:impl-qa · Code QA of hives | claude-sonnet-5-6 | 13 | 26 | 144076 | 1384586 | 15379 | 1% |
| wh:impl-dev · Lane wire-main (W0) | claude-sonnet-5-6 | 24 | 48 | 88557 | 1491935 | 13646 | 1% |
| wh:impl-qa · Code QA of backpack-rules | claude-sonnet-5-6 | 10 | 20 | 141133 | 826708 | 19182 | 1% |
| wh:impl-qa · Code QA of wire-main | claude-sonnet-5-6 | 14 | 28 | 117827 | 1262576 | 9306 | 1% |
| wh:impl-qa · Code QA of flow | claude-sonnet-5-6 | 8 | 16 | 130571 | 600895 | 17905 | 1% |
| wh:impl-qa · Code QA of sprites | claude-sonnet-5-6 | 13 | 26 | 108526 | 990138 | 15551 | 1% |
| wh:impl-dev · Lane wire-client (W0) | claude-sonnet-5-6 | 18 | 38 | 79395 | 1060587 | 8496 | 1% |
| wh:impl-qa · Retest QA of backpacks | claude-sonnet-5-6 | 9 | 18 | 77068 | 556037 | 7567 | 0% |
| wh:impl-qa · Code QA of wire-tests | claude-sonnet-5-6 | 8 | 16 | 89964 | 466915 | 5591 | 0% |
| wh:impl-qa · Code QA of wire-client | claude-sonnet-5-6 | 10 | 20 | 75886 | 569289 | 6260 | 0% |
| wh:impl-qa · Retest QA of beeitems | claude-sonnet-5-6 | 7 | 14 | 74709 | 336297 | 8394 | 0% |
| wh:impl-qa · Retest QA of effects | claude-sonnet-5-6 | 6 | 12 | 60720 | 242706 | 6328 | 0% |
| Total | | 1439 | 3140 | 11201938 | 257841384 | 2121465 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 2 | 4 | 46720 | 43498 | 921 | 0% |
| 2 Enrich | 8 | 22 | 50412 | 640417 | 4921 | 0% |
| 3 Execute | 182 | 454 | 463098 | 43105335 | 117128 | 10% |
| 4 Code QA | 82 | 210 | 245089 | 17943916 | 52018 | 5% |
| 6 Close | 24 | 56 | 122639 | 4272227 | 25000 | 1% |

Heaviest agent: the orchestrator, then lane links; heaviest phase of the orchestrator: 3, execution.

### Planning session

Session 48083c23-57d4-48cf-9c7e-e74458142ad2
(one session planned three slugs and ran the portalgun-view prototype: the enricher lines name each one)
| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| wh:impl-dev · Lane proto (W0 prototype) | claude-opus-5-5 | 128 | 260 | 567855 | 24262749 | 109100 | 19% |
| wh:impl-enrich · Analyze ee2-transmutation | claude-fable-5-2 | 84 | 172 | 560435 | 15664715 | 203560 | 17% |
| wh:impl-enrich · Analyze generator-and-fixes | claude-fable-5-2 | 98 | 198 | 496163 | 18238901 | 176306 | 17% |
| wh:impl-enrich · Analyze forestry-finish | claude-fable-5-2 | 68 | 142 | 474920 | 11876722 | 169381 | 14% |
| orchestrator (main session) | claude-opus-5-6 | 95 | 208 | 515722 | 14520841 | 65462 | 13% |
| wh:impl-enrich · Replan the portal view strategy | claude-fable-5-2 | 51 | 104 | 298697 | 9415363 | 128610 | 10% |
| wh:impl-dev · Lane look (W1 early jar) | claude-opus-5-6 | 19 | 38 | 220262 | 2779684 | 43279 | 4% |
| wh:impl-dev · Lane rules (W1 spec and pure classes) | claude-opus-5-6 | 14 | 28 | 160023 | 1377127 | 43458 | 3% |
| wh:impl-enrich · Refresh stale portalgun-view plan | claude-fable-5-2 | 21 | 42 | 134949 | 1742384 | 30246 | 3% |
| wh:impl-qa · Code QA of lane proto | claude-sonnet-5-5 | 5 | 10 | 61686 | 149613 | 4596 | 1% |
| Total | | 583 | 1202 | 3490712 | 100028099 | 973998 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 10 | 20 | 138989 | 1161124 | 4976 | 2% |
| 2 Enrich | 21 | 44 | 89562 | 2244326 | 14896 | 2% |
| 3 Execute | 60 | 136 | 262593 | 10526760 | 42781 | 8% |
| 4 Code QA | 3 | 6 | 6326 | 295114 | 1238 | 0% |
| 6 Close | 1 | 2 | 18252 | 293517 | 1571 | 0% |

## Consolidated retro

| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Steering doc | apiary, qa-effects, orchestrator: an array shared by two lanes had 2 places on one side and 8 on the other; both lanes green | What crosses lanes is declared once (length, owner, first value), and one test uses both real sides | repo → P-106; owner (wh plugin) |
| 2 | high | Steering doc | enricher, analyzer, apiary, apiarist, backpack-rules, beeitems, effects, gear, breeding: about 15 of 21 consultations were plan text the original contradicts | Each rule cites the file and line that decides it, where the state lives and who calls it | repo → P-106; owner (wh plugin) |
| 3 | high | Information access | enricher, hives, crates: End hive, swarm and nikolite crate never run in the pack | Show the caller and the switch before planning a feature | repo → P-106 |
| 4 | high | Code standard | sprites: bee layers, crate icon and sheet folders planned without the draw calls | The plan cites the original draw call and our renderer per image | repo → P-106 |
| 5 | high | Automatic check | orchestrator, links: `tools/tests/` runs in no build and one test stayed red for waves | Run them at the end of each wave, in parallel | repo → P-106 |
| 6 | high | Steering doc | flow, qa-flow: clock, rain, biome and saved counters leak between gametests | Rules in `docs/harness/testing.md`; a shared kit for clock and weather | rules applied; kit: repo |
| 7 | medium | Information access | qa-final, hives: plan and lane said real terrain could not be tested; the test server takes its dimensions from a file we can override | Rule and example in `docs/harness/testing.md` | applied |
| 8 | medium | Code standard | links, products, crates: tests pin mod-wide recipe totals, so every lane edits them | Assert the ids a class owns, not totals | repo |
| 9 | medium | Navigation | links, products, wire-tests, beeitems: tests that pin the changed behaviour were missing from the lane's list | Enricher greps the tests of each symbol the item changes | owner (wh plugin) |
| 10 | medium | Automatic check | enricher: `acceptance.py` does not unescape a pipe in a table cell; `tools/oracle/run.sh` exits 0 without the reference | Fix the script; add `--require` to the oracle | owner (wh plugin); repo |
| 11 | medium | Automatic check | orchestrator: `gw` ignores `--fresh` after the task name | Refuse it anywhere but first | repo |
| 12 | medium | Tool economy | flow: `tools/repeat-gametest.py` cannot show faults caused by other tests | Option that runs the class at night and in rain | repo |
| 13 | medium | Navigation | orchestrator: `lane_prompt.sh` and `wave_prep.sh` refuse to run from the integration worktree | Accept `--root` | owner (wh plugin) |
| 14 | low | Tool economy | nine QA retros: `new_names.py` lists test methods and locals, and gives no error for a glossary path that does not exist | Skip tests and locals; fail on a wrong path | owner (wh plugin) |
| 15 | low | Tool economy | qa-crates, qa-analyzer, qa-products: QA diffs are mostly generated files | Leave `src/main/generated/` out, list it with `--stat` | owner (wh plugin) |
| 16 | low | Tool economy | gear, sprites, qa-sprites: contact sheets of sprites written by hand three times | `contact.py` accepts a sprite table | repo |
| 17 | low | Test | backpacks, crates: `InteractionResult.SUCCESS` compared by equality | Check `consumesAction()`; one line in `testing.md` | repo |
| 18 | low | Tool economy | qa-final: about 16 checks of the final QA were put in a script by hand | `scripts/final-checks.sh`, all in parallel, one line each; `check-lang.py --range` | repo |
| 19 | low | Tool economy | orchestrator: board times are UTC and decision dates came out a day ahead | Print the local date | owner (wh plugin) |
