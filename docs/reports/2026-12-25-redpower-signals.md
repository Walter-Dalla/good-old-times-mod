# redpower-signals · 2026-12-25 · impl/redpower-signals · PR on GitHub
Request: P-032 (RedPower 2 wires), P-033 (the 25 logic gates) and part B of P-012 (wireless transmitter, receiver and jammer), as in the FTB Retro pack. Of P-037 only the connection class of the idle sides fits here; it stays open.

23 lanes in 4 waves, 92 items, all merged, no item skipped. Wave 1: scaffold, world-rules, wire-rules, gate-table, gate-memory, wireless-tune, wireless-jam. Wave 2: gate-screen, logic-parts, gate-plates, face-host, wire-core, gate-machine. Wave 3: wire-items, wire-draw, gate-core, wireless-parts, wire-redstone. Wave 4: gate-world, gate-draw, wireless-finish, flow, docs.

## Errors
No failing test at the tip. Whole build at d50cecb71, the last change of code: exit 0, 2836 gametests; the comparisons `redpower-wire` and `redpower-gates` run again there, 0 differences. The other checks marked final QA were green at 3a8551196 and their files did not change after it, except the wireless comparisons, run again at 1f0cad275.

- Merge conflicts: language and generated files (generated again), `no_emc.json` (union, table tool run again), the lists of `ClientTests` and `test_extract.py` (both sides kept).
- Fixed at integration: three jammer gametests whose own jammer fired before the test began (`95ce88db1`); a part at a chunk border did not read what arrives (`a95267382`); the alloy furnace tried materials that were not in it (`49dc48ecc`).
- Not fixed, older than this run: `WirelessTrackerGameTests.itLetsGoOfAPigThatIsNoLongerThere` crashed the test server once with a null at line 313, and was green in every later build → P-125
- Costs on a quiet machine, median of three runs: a 24x24 floor of red alloy toggles in about 6 ms (28 ms the first time in a fresh server); 32 lines with timers of 4 ticks take 8.6 ms per tick; nothing at rest is above 0.001 ms at the end of a tick; a chunk with 208 of our blocks that comes back takes 5 to 6 ms, and 9 to 19 ms the first time (2 to 3 ms before signals were held). The dust hook adds 3 to 5% to a floor of 841 dust that turns off. Small dusty circuits cost 0.03 to 0.08 ms per click, about 2.5 times more than before the last fixes.

## Open items
- **Fidelity decisions** for the owner, eight questions → P-123
- **Nobody has seen** the wires, gates and wireless parts in the game → P-124
- **Harness rules** from the retros, and a client test group for the three new client classes → P-125
- Known limits beside a chunk that is not loaded (`docs/modpack/redpower-2-fios.md`): a stronger loaded source hides a weaker missing one, and a counter may count its return once; a notice that waits for the chunk is lost if the world closes; a wire read from disk that was fed only through the block under it may go dark until that chunk comes.

Decided by the owner in this run: the two 3D models are reused, converted by a script; a loop of wire and dust always goes dark; a wire never loads a chunk.

Contracts: only new ids, saved data, recipe types and packets; nothing saved by an earlier version changes. The EMC value of the red alloy ingot goes from 341 to 340 (P-123).

Kept from the original on purpose: a latch that dies after modes 0, 2, 3, 0 with both inputs lit; the synchroniser's lock; a latch swap that lights only the winning side for 2 ticks; the randomizer's swapped traces; the ends of an array row on a ceiling; a wire that stays lit beside a fallen face until the next notice; a cable that loses its stronger feed and reads 0 until the next notice. Different on purpose or by need: `docs/modpack/redpower-2-fios.md`, `redpower-2-portas.md` and `wireless-redstone.md`.

## Consultations
- scaffold redpower-signals-1 · CoreGameTests.noTabIsEmptyAndTheOldOneIsGone goes red with the two new empty tabs. Proposal: skip exactly REDPOWER_WIRIN… · Proposal accepted: a known red would hide a real failure of the build key. A small set of the two tabs, asserted empty, … · impact other lanes: logic-parts, wire-items · orchestrator
- wireless-jam redpower-signals-25 · What does a working jammer do to a transmitter or receiver whose chunk is not loaded, when its clock asks for a bolt? Th… · Accepted. A jammed far part must not come back on at each term, and nothing loads a chunk for a jam. The javadoc states … · impact item · orchestrator
- gate-plates redpower-signals-49 · Copy or mend two slips of the original plate drawing? (1) the randomizer plate swaps the LEFT and FRONT traces against t… · Copy both. The owner rule is: as close as possible, quirks included; only defects that delete items or crash are fixed. … · impact other lanes: every lane file carries the too wide sentence · orchestrator
- face-host redpower-signals-40 · Does input(int locals, int channel) return a mask of the powered local sides or a strength 0-255? Proposal: a mask, subs… · Accepted: a mask. FacePartCore.input and GatePort.input have the same meaning. · impact contract: gate-machine, gate-core, wireless-parts · orchestrator
- wire-core redpower-signals-32 · (1) may I add a public static flood counter to SignalEngine? (2) aimBoxes: whole face with the height of the wire, as Ti… · All three accepted as proposed. · impact contract: gate-core; other lanes: wire-redstone · orchestrator
- face-host redpower-signals-40 · Must a plain part (not an array cell nor the transceiver) answer 0 to the game while SignalEngine.searching()? Then gate… · Accepted; the item text was wrong. As in the original (TileLogic.java:205-211), a plain part always answers its real out… · impact contract: gate-core, wireless-parts · orchestrator
- wire-items redpower-signals-55 · May MicroCraftingRecipe.java and MicroHighlight.java read the microblock component only when the stack is RedPowerMicro.… · Yes: one condition in each, with the gametest. Other readers of the component are to be checked too. · impact internal · orchestrator
- wire-draw redpower-signals-61 · (a) item 61: the item drawn as the original, a floor wire joined on four edges and a jacketed one with six stubs? (b) it… · Yes to the three. (a) the lane text was wrong, the original wins. · impact internal; (c) checks.md in the report · orchestrator
- wireless-parts redpower-signals-68 · (1) a jammed lit receiver retuned to an active frequency stays lit in 1.2.5, dark in ours; (2) the jammer re-reads its i… · Follow the original in both: the owner rule keeps the quirks. · impact internal · orchestrator
- wire-redstone redpower-signals-58 · A dust loop through two wire networks stays lit; extend the always-dark rule with SignalWorld.besideFallenDust() (defaul… · Yes: the owner said always dark, whatever the number of networks. Own commit, bounded, tested with two and three network… · impact contract: SignalWorld gains a default method · orchestrator
- gate-draw redpower-signals-76 · (a) a default CoreGenerator.emit with level and pos, for the ends of the array row? (b) new GateGeometry, GatePointer, G… · Yes to the three; (c) the item text was wrong, the original wins. · impact internal · orchestrator
- wire-redstone QA-wire-redstone-01 · A loop lit by a source under 15 (a comparator) feeds its lead back above the source: when the source goes, no dust falls… · Yes: always dark. Only near nodes of ours, bounded, reads only; if it costs more than about 10% on a far dust floor, kee… · impact internal · orchestrator
- flow redpower-signals-86 · The item wants every lamp to blink with a timer of 4 ticks; the game lamp waits 4 ticks to go dark and stays lit. Count … · Yes: rises on the last wire, equal for the 32 lines and to the computed number; the lamp, once lit, stays lit. · impact internal · orchestrator

## QA
Every lane had a static review except flow (tests only, read in the final QA). High and medium findings:

| Id | What | Outcome |
|---|---|---|
| QA-final-01 | latches swapped and counters counted when the player left and came back, if a lit line crossed a chunk border | fixed b2bdf496a, retested |
| QA-final-02 | the time bound of the 32-line crowd could turn the build red under load | fixed 27ae58a56 (counts networks), retested |
| QA-final-06 | critical: the fix of QA-final-01 crashed the game when the player walked away from a gate or transmitter that reads lit dust at a chunk border | fixed cf9e31b49, retested (over 9,000 chunk departures) |
| QA-final-07 | a line beside a missing chunk stayed lit with no source | fixed 9220da84b, retested |
| QA-final-08 | a lamp or piston that we tell, beside dust at the edge, loaded the chunk beyond | fixed by the orchestrator after the last retest, with a test that was red first; checked by the whole build, not by another QA |
| QA-wire-redstone-01 | a dust loop fed through 4 or more dust stayed lit for ever | fixed 6d16b06e7, retested; a weak source in 0349b48b2 |
| QA-gate-machine-01, 02, 03 | the comparison with the original hid the worlds it set apart | rule made strict, counts pinned, retested |
| QA-gate-core-01 | the timer's pointer was wrong after a night slept | fixed 600d6b8bd, retested |
| QA-gate-draw-01 | gate items turned right only in the inventory | fixed d9db74b1e, retested |
| QA-gate-draw-04 | pointers darker on walls and ceilings | not a bug: the quoted line is not in the code; measured equal on six faces, check added |
| QA-gate-screen-01 | the timer, sequencer and state cell screens darkened the world; in the original only the counter's does | fixed, verified in the final QA |
| QA-gate-plates-01, 02 | the ends of an array row trade sides on a ceiling, as in the original; the lit torches had no logged comparison | fixed, compared |
| QA-face-host-01 | dust beside a turned part kept pointing at its closed side | fixed, retested |
| QA-wire-core-01 | one notice round per wire that changed (24x24 floor: 74 to 85 ms, then 9 to 23 ms) | fixed, retested |
| QA-wire-rules-01, 02 | dust beside a lit wire could stay dark after the other end lost its feed; a gate was not told when a cover cut its wire | fixed, retested |
| QA-wire-quirks-01 | a cover put in the corner cell of a cable with a weaker feed left it dark | fixed, verified in the final QA |
| QA-wire-draw-01 | no test saw a wire item drawn | test added, verified in the final QA |
| QA-wireless-parts-01 | a jammed receiver retuned to an active frequency stayed dark; in the original it lights | fixed, retested |
| QA-wireless-tune-01 | no test opened the frequency screen | test added |
| QA-world-rules-01 | a wire did not hold on an IndustrialCraft 2 cable covered with foam | fixed, retested |

Low findings were fixed too, except the break dust (P-123). The findings are in the commit messages, one commit per id.

Deeper review, only if the owner wants it: `/code-review ultra <PR number>`.

## Problems found
- Block entities of the other mods that use the game's `setChanged` beside a solid block may load the chunk behind it. Not touched.
- `tools/oracle/run.sh`: a planted fault that never ends hangs the run; its usage header lacks the new cases with `--faults`.
- `scripts/mc-api.sh` answers `ABSENT` for nested classes that exist.
- The case `redpower-logic` of the comparisons compiles none of our rules; ours are proved by `redpower-wire`, `redpower-gate-table` and `redpower-gates`.

## Cost
| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-6 | 376 | 918 | 1198154 | 86876748 | 238501 | 13% |
| wh:impl-dev · Lane wire-redstone | claude-opus-5-6 | 177 | 370 | 1170707 | 39677319 | 417360 | 9% |
| wh:impl-enrich · Analyze redpower-signals | claude-fable-5-2 | 167 | 352 | 1307441 | 31545513 | 383609 | 8% |
| wh:impl-dev · Lane wire-rules | claude-opus-5-6 | 112 | 234 | 649113 | 23271694 | 256087 | 5% |
| wh:impl-dev · Lane gate-draw | claude-opus-5-6 | 83 | 170 | 688373 | 19331582 | 193276 | 4% |
| wh:impl-dev · Lane wireless-finish | claude-opus-5-6 | 75 | 154 | 696683 | 16856709 | 151224 | 4% |
| wh:impl-dev · Lane gate-machine | claude-opus-5-6 | 70 | 148 | 626653 | 14958745 | 175883 | 4% |
| wh:impl-dev · Lane wireless-parts | claude-opus-5-6 | 52 | 108 | 557336 | 9373179 | 123254 | 3% |
| wh:impl-dev · Lane wire-core | claude-opus-5-6 | 50 | 104 | 480999 | 10389053 | 131606 | 3% |
| wh:impl-dev · Lane wireless-jam | claude-opus-5-6 | 45 | 98 | 594507 | 9634803 | 97029 | 3% |
| wh:impl-dev · Lane wire-draw | claude-opus-5-6 | 50 | 108 | 338883 | 11924580 | 103643 | 3% |
| wh:impl-dev · Lane wire-items | claude-opus-5-6 | 53 | 116 | 322162 | 13162205 | 73647 | 2% |
| wh:impl-dev · Lane docs | claude-opus-5-6 | 36 | 74 | 667550 | 7327059 | 50013 | 2% |
| wh:impl-dev · Lane gate-core | claude-opus-5-6 | 40 | 82 | 353710 | 10639860 | 84238 | 2% |
| wh:impl-dev · Lane gate-world | claude-opus-5-6 | 42 | 88 | 317719 | 9721084 | 74404 | 2% |
| wh:impl-qa · Final QA second retest | claude-opus-5-6 | 45 | 90 | 334295 | 10254109 | 72978 | 2% |
| wh:impl-dev · Lane face-host | claude-opus-5-6 | 34 | 76 | 305961 | 7581740 | 73053 | 2% |
| wh:impl-dev · Lane flow | claude-opus-5-6 | 29 | 62 | 325669 | 7249468 | 56384 | 2% |
| wh:impl-dev · Lane gate-plates | claude-opus-5-6 | 32 | 68 | 283753 | 6460318 | 85980 | 2% |
| wh:impl-qa · Final QA redpower-signals | claude-opus-5-6 | 46 | 92 | 303019 | 9912123 | 44196 | 2% |
| wh:impl-qa · Code QA wireless-parts | claude-sonnet-5-6 | 29 | 62 | 322306 | 6764290 | 35003 | 1% |
| wh:impl-dev · Lane world-rules | claude-opus-5-6 | 32 | 68 | 202426 | 4431130 | 51163 | 1% |
| wh:impl-dev · Lane gate-memory | claude-opus-5-6 | 19 | 40 | 220176 | 2690601 | 63199 | 1% |
| wh:impl-qa · Final QA retest | claude-opus-5-6 | 26 | 52 | 232684 | 4202461 | 48655 | 1% |
| wh:impl-qa · Code QA docs | claude-sonnet-5-6 | 24 | 48 | 267450 | 4353990 | 31865 | 1% |
| wh:impl-qa · Code QA gate-draw | claude-sonnet-5-6 | 21 | 42 | 404698 | 2797448 | 24243 | 1% |
| wh:impl-dev · Lane logic-parts | claude-sonnet-5-6 | 36 | 74 | 146936 | 3953475 | 26320 | 1% |
| wh:impl-dev · Lane gate-screen | claude-opus-5-6 | 21 | 44 | 154901 | 2272737 | 32391 | 1% |
| wh:impl-qa · Code QA gate-core | claude-sonnet-5-6 | 17 | 34 | 229154 | 2459592 | 28725 | 1% |
| general-purpose · Attack signal engine and latch plan | claude-opus-5-6 | 10 | 20 | 254038 | 1314648 | 43051 | 1% |
| general-purpose · Attack wireless, screens, drawing plan | claude-opus-5-6 | 11 | 22 | 288296 | 1619306 | 27333 | 1% |
| wh:impl-qa · Code QA engine quirks | claude-sonnet-5-6 | 15 | 30 | 195679 | 1911464 | 38595 | 1% |
| wh:impl-dev · Lane gate-table | claude-opus-5-6 | 12 | 24 | 158112 | 1181043 | 33819 | 1% |
| wh:impl-qa · Code QA gate-machine | claude-sonnet-5-6 | 15 | 30 | 193223 | 1784877 | 27517 | 1% |
| wh:impl-qa · Code QA wire-items | claude-sonnet-5-6 | 17 | 34 | 192596 | 2067737 | 21827 | 1% |
| wh:impl-dev · Lane wireless-tune | claude-opus-5-6 | 16 | 34 | 143237 | 1577046 | 20725 | 1% |
| wh:impl-qa · Code QA wire-core | claude-sonnet-5-6 | 11 | 22 | 196352 | 1225968 | 29109 | 1% |
| general-purpose · Attack wires and game redstone plan | claude-opus-5-6 | 10 | 20 | 200603 | 980831 | 32240 | 1% |
| wh:impl-qa · Code QA gate-world | claude-sonnet-5-6 | 20 | 40 | 153402 | 2012484 | 21877 | 1% |
| wh:impl-qa · Code QA world-rules | claude-sonnet-5-6 | 19 | 38 | 144421 | 2061436 | 21964 | 1% |
| wh:impl-qa · Code QA face-host | claude-sonnet-5-6 | 14 | 28 | 164534 | 1368309 | 28008 | 1% |
| wh:impl-qa · Code QA gate-memory | claude-sonnet-5-6 | 14 | 28 | 162178 | 1600108 | 22533 | 0% |
| wh:impl-qa · Code QA wire-rules | claude-sonnet-5-6 | 12 | 24 | 157986 | 1215821 | 29982 | 0% |
| wh:impl-qa · Code QA wire-draw | claude-sonnet-5-6 | 14 | 28 | 158803 | 1477438 | 23583 | 0% |
| wh:impl-qa · Retest wire-redstone findings | claude-sonnet-5-6 | 10 | 20 | 158436 | 1060131 | 28850 | 0% |
| wh:impl-qa · Code QA wire-redstone | claude-sonnet-5-6 | 12 | 24 | 154544 | 1135559 | 28142 | 0% |
| wh:impl-qa · Code QA wireless-finish | claude-sonnet-5-6 | 11 | 22 | 184152 | 1234834 | 18637 | 0% |
| wh:impl-dev · Lane scaffold | claude-sonnet-5-6 | 24 | 52 | 98247 | 1723741 | 12858 | 0% |
| wh:impl-qa · Code QA gate-plates | claude-sonnet-5-6 | 14 | 28 | 146928 | 1351056 | 18076 | 0% |
| wh:impl-qa · Code QA wireless-jam | claude-sonnet-5-6 | 12 | 24 | 149645 | 1195917 | 18223 | 0% |
| wh:impl-qa · Retest gate-draw findings | claude-sonnet-5-6 | 11 | 22 | 144603 | 960239 | 18389 | 0% |
| wh:impl-qa · Code QA logic-parts | claude-sonnet-5-6 | 16 | 32 | 121723 | 1421836 | 11215 | 0% |
| wh:impl-qa · Retest gate-machine findings | claude-sonnet-5-6 | 11 | 22 | 130284 | 874547 | 15104 | 0% |
| wh:impl-qa · Code QA gate-table | claude-sonnet-5-6 | 12 | 24 | 129484 | 984889 | 12844 | 0% |
| wh:impl-qa · Code QA gate-screen | claude-sonnet-5-6 | 13 | 26 | 113637 | 1013065 | 14011 | 0% |
| wh:impl-qa · Retest gate-core findings | claude-sonnet-5-6 | 11 | 22 | 112957 | 699333 | 16164 | 0% |
| wh:impl-qa · Retest wire-core findings | claude-sonnet-5-6 | 10 | 20 | 97104 | 646579 | 20872 | 0% |
| wh:impl-qa · Code QA wireless-tune | claude-sonnet-5-6 | 13 | 26 | 108651 | 952012 | 10792 | 0% |
| wh:impl-qa · Retest wireless-parts findings | claude-sonnet-5-6 | 7 | 14 | 87834 | 375775 | 10733 | 0% |
| wh:impl-qa · Code QA scaffold | claude-sonnet-5-6 | 11 | 22 | 74530 | 557447 | 7817 | 0% |
| wh:impl-qa · Retest face-host findings | claude-sonnet-5-6 | 7 | 14 | 83716 | 382750 | 8614 | 0% |
| wh:impl-qa · Retest wire-rules findings | claude-sonnet-5-6 | 7 | 14 | 68868 | 293645 | 10357 | 0% |
| wh:impl-qa · Retest world-rules findings | claude-sonnet-5-6 | 9 | 18 | 60667 | 328969 | 9491 | 0% |
| wh:impl-qa · Code QA wire-redstone | claude-opus-5-6 | 1 | 2 | 18534 | 0 | 602 | 0% |
| Total | | 2271 | 4846 | 18711422 | 430664455 | 3941883 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 4 | 8 | 49571 | 164138 | 1785 | 0% |
| 2 Enrich | 28 | 62 | 308871 | 3296000 | 18167 | 1% |
| 3 Execute | 186 | 464 | 380400 | 45493321 | 98453 | 6% |
| 4 Code QA | 93 | 228 | 281888 | 22329674 | 67249 | 3% |
| 5 Final QA | 19 | 40 | 57980 | 5547412 | 20480 | 1% |
| 6 Close | 46 | 116 | 119444 | 10046203 | 32367 | 1% |

Heaviest agent: the orchestrator (13%), then lane wire-redstone (9%), which also carried the fixes of the final QA. Heaviest phase of the orchestrator: execution (6%).

## Consolidated retro
The candidates of the retros, merged; the full files are in the clone's `retro/` folder (`redpower-signals-*`). Only row 15 is applied.

| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Plan rule | Sentences about the original that nobody had read, some of them denials; the owner's fidelity rule reworded too wide (enricher, gate-draw, gate-plates, face-host, wireless-parts, wireless-tune) | A sentence about the original cites file and line, or says "read X and follow it"; an owner's rule is copied word for word (P-125) | repo, `docs/harness/planning.md` |
| 2 | high | Plan rule | Dust loops: four rounds; chunk border: found only in the final QA (enricher, wire-redstone, qa-wire-redstone, qa-final, orchestrator) | For each rule fed from outside, list where the feed may be: touching, far, weak, through other networks, beyond a missing chunk; one test each, which also looks at what an edge gate saw in between (P-125) | repo and owner (wh plugin) |
| 3 | high | Automatic check | Comparisons reached 0 by dropping a field, and "known" counts had no bound (gate-machine, qa-gate-machine) | A fix removes no compared field; set-apart counts are pinned in the case (P-125) | repo, `docs/harness/checks.md` |
| 4 | high | Information access | An original that depends on order or position differs from itself when turned (gate-machine) | Compare also with the same build turned and moved; place blocks one by one (P-125) | repo, `tools/oracle/` |
| 5 | high | Tests | The client's cost case is invalid on a loaded machine (wire-items, wire-draw, gate-draw, qa-final, orchestrator) | Time only in the final QA, alone; a property leaves the cost case out in a lane; bounds count work, not time (P-125) | repo |
| 6 | high | Automatic check | A test of an older run crashes on a null and hides the first failure (gate-core) | Check `other[0]` first (P-125) | repo |
| 7 | medium | Plan rule | A signature with no unit; a class of another lane with no agreed accessor (enricher, face-host, wire-draw, gate-core) | Each value of a shared contract says what it is, its range and who gives it | owner, wh plugin |
| 8 | medium | Closed lists | New ids met lists the plan did not name: empty tabs, EMC, loot tables, duplication, alloys, entry points (scaffold, logic-parts, wire-core, wire-items, wire-redstone) | Name them in `docs/harness/testing.md` § Closed lists | repo |
| 9 | medium | Tests | Values of game blocks from memory: the lamp waits 4 ticks (enricher, flow) | Check them in the game, like an API call (P-125) | repo |
| 10 | medium | Tests | Gametest traps: barrier roof at y = 8, young world, frequencies shared by two classes, a failed step that does not stop the sequence, tests green without the line they test (flow, gate-world, wireless-parts, wireless-jam) | Add to `docs/harness/testing.md` | repo |
| 11 | medium | Drawing | Item angle differs between 1.2.5 and today; what the original's renderer reads of its neighbours was not listed (wireless-finish, gate-draw, wire-draw) | `docs/harness/planning.md`: cite the item renderer too, and the neighbours it reads | repo |
| 12 | medium | Docs | The docs lane read about 20 files to learn what differs; one wrong member name (docs) | Each lane leaves a "for the docs" list; a check that names cited in docs exist | repo |
| 13 | medium | Coordination | A warning left only on the board was not read; low findings went back too often; a finding quoted a line that does not exist (qa-gate-draw, orchestrator) | Send warnings by message; low findings to the report; quote with `git show` | owner, wh plugin |
| 14 | medium | Tool economy | A planted fault that never ends hung a comparison for 8 minutes (wire-rules) | A time limit per fault in `tools/oracle/run.sh` | repo |
| 15 | high | API | Reading blocks inside a chunk event can load a chunk and crash the server (qa-final-retest) | Applied: `docs/fabric-delta/26.4.md` § redpower-signals | repo |
| 16 | medium | Tests | A trace of the old and the new code over the same random circuits, and floors that lose and regain chunks beside a twin that stays, found or ruled out what single scenes could not (qa-final-retest, qa-final-retest-2) | Name both methods in `docs/harness/testing.md`, with the command for a real stop and start of the server | repo |
