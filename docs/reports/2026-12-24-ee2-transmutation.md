# ee2-transmutation · 2026-12-24 · impl/ee2-transmutation · PR on GitHub

Request: `/wh:implementation` with the plan `ee2-transmutation` (P-009). Equivalent Exchange 2, part 1 of 3: the EMC of every item, matters and fuels, covalence dust, Klein stars, the Philosopher's Stone, the transmutation tablet, the alchemical chest and the 16 alchemy bags.

Lanes (14, four waves, 49 items, all done):
- **W1:** assets, scaffold, table
- **W2:** engine, power, klein, emc
- **W3:** stone, chest, tablet
- **W4:** screens, bag, essence, flow

## Errors

- No test, check or lint left red. Final QA at 5d4b5036: `./gradlew build` exit 0, 5806 JUnit tests, 1982 gametests; data generation with no drift; every texture, sprite, sound, lang, copied-text, EMC and tool check exit 0 with the reference given; eight comparisons with the original, `differences=0`, and every planted fault of the five EE2 cases caught.
- After it, only one gametest, one lang key and docs (b4ca9734). Full build there: exit 0, 5806 JUnit tests, 1983 gametests.
- `runClientGameTest` was not run: no portal file changed.
- Conflicts: lang and generated files only. One merge had two bases and was resolved by hand (both sides held the same keys).
- Two gametests this run did not touch fail now and then under load: the habitat locator (about five times) and the rubber sapling (once). Each passed alone → P-110.
- Nothing was seen in the running game → P-109.

## Open items

- **First, for the owner: EMC without end.** A worn diamond pickaxe as the tablet's target is copied for 15 EMC; mended with covalence dust (624) it burns for 24584. That is 23945 of profit per cycle. Both halves are the original's and were kept. Alternative: the tablet does not offer a worn target → P-108
- The other fidelity choices made without the owner → P-108
- What the owner checks in the game → P-109
- Two intermittent tests, one new test, harness rules → P-110
- Low findings left as they are → P-111
- **Changed in what already existed:** the alloy furnace gives 2 iron ingots per iron door, not 6 (26.4 makes three doors from six ingots, so iron was endless). The BuildCraft Auto Workbench gives back a tool that wears in a recipe (RedPower drawplate, wool card) with one more use of wear.
- **Named fixes to the original:** a bag refuses bags of its own colour; products of the chest never go to a hidden slot; the portable grid gives its items back to the inventory; a mob changed by the stone drops its saddle, armour, lead and picked-up gear; a dead player's cursor stack is not lost.
- Still possible, nothing deleted: the last bag of a colour goes into its own storage inside a shulker box, bundle or backpack, and two bags of different colours can hold each other. A new bag of that colour gives everything back.
- For `ee2-finish` (P-040, P-041): 13 EMC entries wait for their blocks (`python3 -I tools/ee2-emc-table.py` lists them), and so does the recipe of the EE2 torch (`EEMaps.java:1227`). Three Forestry bees wait for the relays; the matter blocks they stand on exist now.
- Contracts: new ids (`docs/modpack/ids.md`), seven item components `ee2_*` and `ee2_loot`, the payload `ee2_key`, saved data of the tablet and of the bags. No format that existed before changed.
- Outside this run: the plan `pending-061-103` needs a refresh before it runs.

**Decisions of the owner in this run (2026-12-24):** 2 iron ingots per iron door; tin and silver nuggets have no EMC.

<details><summary>The 44 derived EMC values (cheapest recipe)</summary>

`refined_iron_ingot` 256, `tin_block` 2304, `bronze_block` 2295, `uranium_ingot` 4096, `uranium_block` 36864, `ruby_block` 9216, `sapphire_block` 9216, `brass_ingot` 127, `red_alloy_ingot` 341, `blue_alloy_ingot` 1024, `mixed_metal_ingot` 1150, `advanced_alloy` 1150, `coal_dust` 128, `clay_dust` 32, `rubber` 8, `carbon_fibre` 512, `carbon_mesh` 1024, `carbon_plate` 1024, `hydrated_coal_dust` 128, `hydrated_coal` 128, `grin_powder` 64, `coal_ball` 1028, `compressed_coal_ball` 1028, `coal_chunk` 8288, `silicon_boule` 264, `tinplate` 192, `plantball` 8, `compressed_plants` 8, `white_lumar` 272, `orange_lumar` 232, `magenta_lumar` 232, `light_blue_lumar` 232, `yellow_lumar` 232, `lime_lumar` 232, `pink_lumar` 232, `gray_lumar` 232, `light_gray_lumar` 232, `cyan_lumar` 232, `purple_lumar` 232, `blue_lumar` 232, `brown_lumar` 352, `green_lumar` 232, `red_lumar` 232, `black_lumar` 232

Doubtful, because of what they are and not of the number: `rubber_sheet`, `reactor_plating`, `impregnated_stick`, `construction_foam`, `machine_block`, `reinforced_stone`, `humus` → P-108
</details>

## Consultations

All but one answered by the orchestrator from the reference. None ended in a replan.

- table 1 · which `addMeta` calls count for the tablet's sweep · also the three outside `InitMetaData`
- table 5 · endless iron by the alloy furnace; nuggets · **owner:** 2 ingots per door, nuggets without value
- power 20 · 10 or 11 ticks per charge level · 11, as the original
- engine 22 · repair tick, what the gem spares, order of the slots · the reference wins in all three
- stone 30 · equality of blocks, liquids, crafting remainder · old id groups; only sources stop the ray; a new stone comes back
- qa-stone 30 · leaves that lose the player's mark · the mark is kept only when the leaf had it and stands far from a log
- chest 34 · what condensing spares · by the 1.2.5 list, sign eaten, note block and matter blocks spared
- screens 46 · look of the chest item · plain cube, as the original
- essence 40 · cube size, cats, liquids, thin walls · as the original
- bag 37 · two bags of one colour; mark of a loot ball · the chain runs once per bag; the mark ends when a storage cannot empty the ball
- essence 43 · tool destroyed by the Auto Workbench · given back, worn

## QA

- Code QA of every lane. Bugs, standards, names and missing tests were fixed in `QA-<lane>-NN` commits; low ones are in P-111.
- **QA-power-01** (high): the new recipe type turned `EmcDuplicationTest` red once the lanes met. Fixed, retested.
- **QA-tablet-01** (high): with the portable tablet open and a stack on the cursor, a death lost that stack. Fixed, retested.
- **QA-tablet-02** (medium): the EMC without end above. Not changed: owner's choice → P-108
- **QA-bag-01** (medium): the only bag of a colour could be locked inside itself. Fixed, retested.
- **QA-essence-01, 02** (medium): a villager kept its bed after it was changed; gear and leads vanished. Fixed, retested.
- Compared with the original by running both, no difference, and every planted fault caught: charge (100000 cases), chest effects (500000), tablet (500000), stone (89514), mobs (652800).
- Final QA: no critical, high or medium finding. Its four low ones (a missing test, glossary terms, the name of a tag, two doc lines) were fixed in b4ca9734; the new test was shown red without its fix, and so was the test of each bag fix.

## Problems found

- `BackpackItem` of Forestry: the hand bobs once when a component appears or goes, older than this run → P-111
- `tools/gen-simple.py` writes two item fields that 26.4 does not have; `scripts/commit-item.sh` commits the whole index; three checks exit 0 without their reference → P-110
- `PLAN.md` named a class `AlchemicalTomeRecipe` that was never needed, and about thirty stone recipes; the pack has 12, because nothing calls the helper that would make the others.

## Cost

| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-6 | 261 | 638 | 920932 | 58182058 | 190040 | 20% |
| wh:impl-enrich · Refresh the EE2 plan | claude-fable-5-2 | 61 | 124 | 692688 | 12758214 | 87924 | 7% |
| wh:impl-dev · Lane essence (W4) | claude-opus-5-6 | 59 | 130 | 426488 | 12324544 | 106310 | 6% |
| wh:impl-dev · Lane bag (W4) | claude-opus-5-6 | 48 | 104 | 331638 | 11674674 | 99511 | 5% |
| wh:impl-dev · Lane table (W1) | claude-opus-5-6 | 45 | 96 | 335399 | 10870063 | 85068 | 5% |
| wh:impl-dev · Lane tablet (W3) | claude-opus-5-6 | 39 | 80 | 344118 | 10207372 | 93041 | 5% |
| wh:impl-dev · Lane emc (W2) | claude-opus-5-6 | 35 | 74 | 278730 | 6733251 | 95453 | 4% |
| wh:impl-dev · Lane chest (W3) | claude-opus-5-6 | 30 | 64 | 299292 | 6676001 | 82158 | 4% |
| wh:impl-dev · Lane engine (W2) | claude-opus-5-6 | 34 | 74 | 247575 | 5517790 | 81354 | 3% |
| wh:impl-dev · Lane flow (W4) | claude-opus-5-6 | 30 | 64 | 274790 | 5748573 | 58706 | 3% |
| wh:impl-dev · Lane power (W2) | claude-opus-5-6 | 28 | 62 | 239164 | 4684600 | 64035 | 3% |
| wh:impl-dev · Lane stone (W3) | claude-opus-5-6 | 26 | 56 | 219922 | 4294380 | 77494 | 3% |
| wh:impl-qa · Final QA of ee2-transmutation | claude-opus-5-6 | 26 | 54 | 352590 | 5702971 | 41847 | 3% |
| wh:impl-dev · Lane scaffold (W1) | claude-sonnet-5-6 | 41 | 86 | 185969 | 5357222 | 41486 | 3% |
| wh:impl-dev · Lane klein (W2) | claude-opus-5-6 | 22 | 48 | 203223 | 3177752 | 43719 | 2% |
| wh:impl-dev · Lane screens (W4) | claude-opus-5-6 | 27 | 60 | 187853 | 3755798 | 33150 | 2% |
| wh:impl-qa · Code QA of tablet | claude-sonnet-5-6 | 17 | 34 | 233575 | 2480336 | 46105 | 2% |
| wh:impl-qa · Code QA of stone | claude-sonnet-5-6 | 17 | 36 | 346076 | 2062928 | 24605 | 2% |
| general-purpose · Attack the tablet and EMC plan | claude-opus-5-6 | 13 | 28 | 264641 | 1883830 | 41523 | 2% |
| wh:impl-dev · Lane assets (W1) | claude-sonnet-5-6 | 33 | 68 | 130570 | 3207437 | 20599 | 2% |
| wh:impl-qa · Code QA of power | claude-sonnet-5-6 | 21 | 42 | 165463 | 2688289 | 23066 | 1% |
| wh:impl-qa · Code QA of essence | claude-sonnet-5-6 | 17 | 34 | 184544 | 2225550 | 24697 | 1% |
| wh:impl-qa · Code QA of emc | claude-sonnet-5-6 | 16 | 32 | 174536 | 2132967 | 28493 | 1% |
| wh:impl-qa · Code QA of chest | claude-sonnet-5-6 | 17 | 34 | 171774 | 1718804 | 36402 | 1% |
| wh:impl-qa · Code QA of table | claude-sonnet-5-6 | 18 | 36 | 173773 | 2055687 | 25334 | 1% |
| wh:impl-qa · Code QA of screens | claude-sonnet-5-6 | 21 | 42 | 151670 | 2191909 | 19665 | 1% |
| wh:impl-qa · Code QA of bag | claude-sonnet-5-6 | 12 | 24 | 181238 | 1217493 | 26396 | 1% |
| wh:impl-qa · Code QA of engine | claude-sonnet-5-6 | 14 | 28 | 151762 | 1500685 | 21276 | 1% |
| wh:impl-qa · Code QA of flow | claude-sonnet-5-6 | 15 | 30 | 130874 | 1437609 | 20725 | 1% |
| wh:impl-qa · Code QA of scaffold | claude-sonnet-5-6 | 16 | 32 | 142032 | 1501882 | 13323 | 1% |
| wh:impl-qa · Retest of essence fixes | claude-sonnet-5-6 | 17 | 34 | 86773 | 989769 | 18815 | 1% |
| wh:impl-qa · Code QA of assets | claude-sonnet-5-6 | 14 | 28 | 100080 | 1119506 | 11034 | 1% |
| wh:impl-qa · Code QA of klein | claude-sonnet-5-6 | 9 | 18 | 112366 | 750721 | 12193 | 1% |
| wh:impl-qa · Retest of tablet fixes | claude-sonnet-5-6 | 12 | 24 | 91045 | 769846 | 13076 | 1% |
| wh:impl-qa · Retest of bag fixes | claude-sonnet-5-6 | 9 | 18 | 84024 | 522159 | 13461 | 1% |
| wh:impl-qa · Retest of engine fixes | claude-sonnet-5-6 | 8 | 16 | 81512 | 386866 | 8467 | 0% |
| wh:impl-qa · Retest of scaffold fix | claude-sonnet-5-6 | 13 | 26 | 61244 | 568404 | 6838 | 0% |
| wh:impl-qa · Retest of stone fixes | claude-sonnet-5-6 | 8 | 16 | 66864 | 411916 | 7214 | 0% |
| wh:impl-qa · Retest of power fixes | claude-sonnet-5-6 | 8 | 16 | 50146 | 316122 | 5496 | 0% |
| Total | | 1157 | 2510 | 8876953 | 201805978 | 1750099 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 5 | 12 | 63233 | 249846 | 3061 | 0% |
| 2 Enrich | 11 | 24 | 82218 | 1228723 | 9096 | 1% |
| 3 Execute | 158 | 396 | 529873 | 34719473 | 105624 | 11% |
| 4 Code QA | 76 | 180 | 195837 | 19691765 | 58956 | 6% |
| 6 Close | 11 | 26 | 49771 | 2292251 | 13303 | 1% |

Heaviest agent: the orchestrator (about a fifth of the tokens). Heaviest phase of its requests: 3 Execute.

**Planning session** (three plans and a prototype together)

Session: 48083c23-57d4-48cf-9c7e-e74458142ad2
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

The same problem in several lanes is one line.

| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | plan / reading | Six of the eleven consultations are on pure rules whose expected numbers were typed in the plan and contradict the cited lines (power, engine, stone, chest, bag, essence, emc) | `docs/harness/planning.md`: a ported pure rule leaves the plan with its `tools/oracle/` case → P-110 | repo |
| 2 | high | plan / reading | Class and id tests of 1.2.5 turned into today's classes without listing who was in and who is (chest, stone, table, essence) | `docs/harness/planning.md`: members then / members today, for every such test → P-110 | repo |
| 3 | high | missing check | A menu held open by an item loses the cursor stack at death; plan, lane and test all missed it (qa-tablet) | `docs/harness/testing.md` and `planning.md` → P-110 | repo |
| 4 | high | automatic check | Endless iron was on `master` and was found only by accident, through the EMC prices (table) | a test that melts each craftable item back → P-110 | repo |
| 5 | high | scratchpad | The orchestrator deleted a shared folder that held the emc lane's comparison (emc, orchestrator) | plugin `ENVIRONMENT.md`: one folder per agent, remove only what you created | owner, outside the repo |
| 6 | high | wave order | power started without the table lane in its base, so its green build never ran the test it breaks (qa-power, klein) | plugin `LANES.md`: such a lane merges the integration tip before it ends | owner, outside the repo |
| 7 | medium | plan / reading | Behaviour in a class that the cited method calls, or in a second writer of the same table (table, stone, screens, essence) | `docs/harness/planning.md`: open every call out of the range; search every writer → P-110 | repo |
| 8 | medium | flaky tests | habitat locator, rubber sapling (assets, engine, tablet, orchestrator) | → P-110 | repo |
| 9 | medium | tools | `commit-item.sh` commits the whole index; `finish-merge.sh` stops at two bases; `--check` passes without its reference; `gen-simple.py` and the coloured items (scaffold, bag, orchestrator) | → P-110 | repo |
| 10 | medium | machine load | three builds at once: load 48 on 16 cores and more flaky reds (orchestrator) | plugin `ENVIRONMENT.md`: at most two full builds at a time | owner, outside the repo |
| 11 | medium | board | a `CONTRACT` line that asked another lane for an edit was not followed up (qa-power) | plugin `LANES.md`: check each one at the end of the wave | owner, outside the repo |
| 12 | low | guardrail | no CI and no pre-commit hook (orchestrator) | a GitHub Actions job with the `build` key on each PR | owner |
| 13 | medium | code standard | Six bag fixes and one stone fix were merged without a test shown red; the final QA proved six and found the seventh untested (qa-final) | `docs/harness/testing.md`: a QA fix lands with its red proof; a small tool for it → P-110 | repo |
| 14 | low | automatic check | a tag without a name passes every check; the final checks are run by hand (qa-final) | `tools/check-lang.py`, `scripts/final-checks.sh` → P-110 | repo |
