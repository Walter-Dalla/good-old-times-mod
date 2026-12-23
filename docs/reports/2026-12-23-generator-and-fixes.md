# generator-and-fixes · 2026-12-23 · impl/generator-and-fixes · PR on GitHub

Request: `/wh:implementation` with the plan `generator-and-fixes` (P-058, P-081, P-082, P-088, P-091, P-092, P-093). Registrations come from tables; the owner's 22 fidelity decisions are applied; textures and screens use the original sprites.

Lanes (22, five waves):
- **W1:** gen (5 items), extract (3), harness (5), armor (5)
- **W2:** ic2fix (4), forge (4), slots (3), redpower (4), misc (3), buildcraft (5)
- **W3:** texa (4), texb (4), texbc (3), texfaces (3), gauge (3), geo (3)
- **W4:** guia (3), guib (3), texclose (2), texrest (2), texengine (2). The last two were not in the plan: they cover the faces no lane owned and the sheets that renderers read.
- **W5:** factory (1), fix lane of the final QA.

## Errors

- No test, check or lint left red. Final QA at 65085356: `./gradlew build` exit 0, 4456 JUnit tests, 1648 gametests; data generation with no drift; texture, sprite, lang, copied-text and tool checks exit 0; the three oracle cases with 0 differences.
- One merge conflict by hand: `tools/textures/buildcraft.py` (guib and texengine), both sides kept.
- `runClientGameTest` was not run, by the owner's rule of 2026-12-23: only when the portals change. No file of this diff does. One run started in lane misc and was stopped; it counts for nothing.
- Nothing was seen in the running game. Images were compared by pixels and in composed screens → P-101.
- After the final QA, lane factory (150828fa) was merged. Full build again on that tip with the last cleanup: exit 0, 4457 JUnit tests, 1651 gametests, data generation with no drift.

## Open items

- Nine fidelity choices for the owner (tool uses, flax in the End, armour by right-click, generator fuel slot, netherite and mob armour with IC2 pieces, battery icons, IC2 sounds, long pt_br labels, quarry robot's beam) → P-100
- Builder and filler are slower than the original: their 10-tick latency is 0 in the pack (`PneumaticPowerProvider`) → P-099
- What the owner checks in the game → P-101
- Ten textures with an original are still drawn (nano saber on, mining laser, rubber leaves, oil and fuel, refinery body and magnet, builder robot) → P-103
- Harness rules proposed by the retros → P-102
- **Decision taken without the owner:** D5 ("any IC2 piece worn") covers the bronze and composite armour too, as the approved words and the original say; the plan had narrowed it to some pieces (consultation 02).
- **For `forestry-finish`:** an IC2 cell emptied in a Forestry machine gives the empty cell back until `LiquidContainers` has its rows (the original uses it up). The counts pinned in `test_propose_sprites.py` (`RIGHT`) and `test_extract.py` (353/7) move when it adds rows.
- **For `ee2-transmutation`:** its lanes ask for `####` id sections and `gen-simple.py` takes only `###`; block family lists are typed by the row's class. EE2 has 15 sound files.

## Consultations

- harness-5 · which runs does `redpower-microblocks` wait for? · those of its pending file · orchestrator
- armor-4 · does common armour join the step with any IC2 piece? · yes, as approved · orchestrator
- slots-1 · storage for the IC2 cells, milk, what is left behind? · yes for two cells, milk is a fuel, cans stay lost · orchestrator
- forge-4 · refill after feeding a mob? · as the original: no · orchestrator
- misc-1 · do the 5 minutes count unloaded time? · no, only ticks the pipe ran · orchestrator
- redpower-2 · does bone meal on flax count the night? · yes · orchestrator
- texb-1, texfaces-1 · who cuts the electric faces, which tests may change? · texb; the face methods of four files · orchestrator
- gauge-2, gauge-3 · remove the old gauge arithmetic and its doc line? · yes · orchestrator
- geo-2 · does the last can come back? · no, it is used up · orchestrator
- guib-3 · the automatic table's panel is the game's own image · use the game's · orchestrator
- guia-1 · how does one screen class pick the machine's image? · the machine kind is one more synced number · orchestrator
- texengine · Forestry engines turned wrong too? · same fix, shared `UprightTurn` · orchestrator

## QA

- Code QA found no critical or high problem. Every bug, false sentence and missing test it listed was fixed in a `QA-<lane>-NN` commit, except those below. Retests of armor, extract and texengine: closed.
- **QA-final-01** (medium): five Forestry machines still took only the containers of their own table. The plan had listed the engines alone. Fixed by lane factory; its code QA closed it by reading, with one low finding, fixed. The still is tested with a container made for the test: no real item outside the table holds biomass.
- **Withdrawn:** QA-texengine-03 and 04 asked for a slower quarry; the pack's power framework sets that latency to 0, so the quarry was right.
- **Found by the lanes, older than this run, fixed:** Forestry engines and boilers showed their sheets turned; the BuildCraft laser block had north and south swapped.
- **Recorded, no code:**
  - QA-gen-01: no committed table uses `machine_recipes` yet, so that path was proven by hand only.
  - QA-buildcraft-01: no test proves that the client no longer pours at the refinery, nor that the player hears the sound; it is in the owner's check (P-101).
  - QA-geo-02: no test for a container that leaves a form still holding something.
  - A hopper could pile up stackable containers that hold more than one bucket, and that pile would never pour. No item of this mod does it.
  - QA-slots-04: a stackable container of another mod that keeps liquid after one bucket stays in the slot; no item of this mod does it.
  - QA-misc-02 and 03: a source slower than one item in 5 minutes is asked again and leaves extra stock, as approved in D22.
  - QA-texa-03: no check proves that a cut tile is the right one; it was done by reading.
  - QA-harness-02: the `isLoaded(` guard of `commit-item.sh` has no test.
  - QA-guib-04 and 05: refinery and diamond pipe lose the 1-pixel right outline, and a small lock mark crosses a label of the trade-o-mat, both as in the original.
- Deeper review, only if the owner wants it: `/code-review ultra <PR number>`.

## Problems found

- A stranger who uses the wrench on a safe reads the "owned by" message twice (`WrenchItem`).
- The builder's robot moves faster with more power in the original (`docs/modpack/buildcraft-plantas.md`).
- The last use of a paint can or brush shows 1 of 13 bar pixels.
- The nano saber is animated in the original.
- Bottom faces come out mirrored against 1.2.5, as in the game's own blocks today.
- Safe and trade-o-mat no longer show their front when held in the hand.
- `propose.py` suggests wrong tiles for the diamond pipe arms, closed arms and `pipe_power` → P-102.
- Slots of `EngineMenu`, `EuStorageMenu` and `TradeOMatMenu` are not covered by the sheet tests; `ic2-sounds.py` has no case in `test_extract.py`; 17 texture modules hold an empty `TEXTURES`.
- The plans `forestry-finish` and `ee2-transmutation` are older than this code and need a refresh before they run.

## Cost

| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-6 | 276 | 648 | 1261093 | 60567082 | 240363 | 19% |
| wh:impl-dev · Lane texb (W3 IC2 block textures) | claude-sonnet-5-6 | 77 | 156 | 274873 | 12830634 | 66110 | 4% |
| wh:impl-dev · Lane texengine (W4 engines and beams) | claude-opus-5-6 | 46 | 100 | 342274 | 10787387 | 76861 | 4% |
| wh:impl-dev · Lane guia (W4 IC2 machine screens) | claude-opus-5-6 | 37 | 80 | 297876 | 7445662 | 67596 | 3% |
| wh:impl-dev · Lane armor (W1 armour step) | claude-opus-5-6 | 43 | 90 | 234488 | 7173698 | 83350 | 3% |
| wh:impl-dev · Lane texbc (W3 BuildCraft textures) | claude-sonnet-5-6 | 44 | 88 | 262661 | 7481627 | 45238 | 3% |
| wh:impl-dev · Lane guib (W4 IC2 and BuildCraft screens) | claude-opus-5-6 | 35 | 76 | 266292 | 6279935 | 56308 | 3% |
| wh:impl-dev · Lane texfaces (W3 machine face textures) | claude-opus-5-6 | 33 | 74 | 269116 | 6005407 | 60026 | 3% |
| wh:impl-dev · Lane buildcraft (W2 BuildCraft fixes) | claude-opus-5-6 | 29 | 62 | 288005 | 5459148 | 60945 | 3% |
| wh:impl-dev · Lane texa (W3 IC2 item textures) | claude-sonnet-5-6 | 54 | 110 | 200053 | 7131346 | 38240 | 3% |
| wh:impl-dev · Lane gen (W1 table generator) | claude-opus-5-6 | 30 | 64 | 212929 | 5215789 | 64210 | 2% |
| wh:impl-dev · Lane slots (W2 fluid slots) | claude-opus-5-6 | 24 | 48 | 268593 | 4453830 | 52868 | 2% |
| wh:impl-enrich · Refresh stale generator-and-fixes plan | claude-fable-5-2 | 32 | 68 | 309857 | 3809695 | 40958 | 2% |
| wh:impl-dev · Lane geo (W3 geothermal and IC2 sounds) | claude-opus-5-6 | 28 | 60 | 241744 | 4727595 | 45155 | 2% |
| wh:impl-qa · Final QA of generator-and-fixes | claude-opus-5-6 | 27 | 56 | 433121 | 4354586 | 37634 | 2% |
| wh:impl-dev · Lane ic2fix (W2 IC2 fixes) | claude-opus-5-6 | 24 | 52 | 229821 | 4040066 | 44213 | 2% |
| wh:impl-dev · Lane misc (W2 supplier, laser, music) | claude-opus-5-6 | 30 | 68 | 201157 | 4582419 | 42084 | 2% |
| wh:impl-dev · Lane forge (W2 Forge behaviours) | claude-opus-5-6 | 28 | 62 | 196027 | 3992006 | 51276 | 2% |
| wh:impl-qa · Code QA of lane texengine | claude-sonnet-5-6 | 36 | 72 | 227727 | 5340303 | 40556 | 2% |
| wh:impl-dev · Lane extract (W1 extractors) | claude-opus-5-6 | 30 | 66 | 183438 | 3902099 | 49658 | 2% |
| wh:impl-dev · Lane gauge (W3 liquid gauges) | claude-opus-5-6 | 25 | 54 | 210177 | 3724210 | 37258 | 2% |
| wh:impl-dev · Lane redpower (W2 RedPower fixes) | claude-opus-5-6 | 26 | 56 | 194270 | 3615635 | 34726 | 2% |
| wh:impl-dev · Fix lane factory | claude-opus-5-6 | 18 | 38 | 198399 | 2685625 | 38873 | 2% |
| wh:impl-qa · Code QA of lane texb | claude-sonnet-5-6 | 27 | 54 | 204110 | 3756914 | 36108 | 2% |
| wh:impl-qa · Code QA of lane armor | claude-sonnet-5-6 | 21 | 46 | 187351 | 2893029 | 33794 | 1% |
| wh:impl-qa · Code QA of lane guib | claude-sonnet-5-6 | 20 | 40 | 202143 | 2880087 | 29908 | 1% |
| wh:impl-qa · Code QA of lane texa | claude-sonnet-5-6 | 26 | 52 | 163041 | 2934977 | 24254 | 1% |
| wh:impl-dev · Lane texclose (W4 texture index and docs) | claude-sonnet-5-6 | 27 | 56 | 124942 | 2552766 | 22640 | 1% |
| wh:impl-dev · Lane harness (W1 rules and docs) | claude-sonnet-5-6 | 26 | 54 | 127027 | 2321475 | 24819 | 1% |
| wh:impl-qa · Code QA of lane slots | claude-sonnet-5-6 | 20 | 40 | 172026 | 2558598 | 27424 | 1% |
| wh:impl-qa · Code QA of lane guia | claude-sonnet-5-6 | 19 | 38 | 184211 | 2339590 | 27453 | 1% |
| wh:impl-qa · Code QA of lane texbc | claude-sonnet-5-6 | 25 | 50 | 154163 | 2465859 | 30159 | 1% |
| wh:impl-dev · Lane texrest (W4 seven IC2 blocks) | claude-opus-5-6 | 16 | 32 | 146091 | 1583264 | 23710 | 1% |
| wh:impl-qa · Code QA of lane texfaces | claude-sonnet-5-6 | 24 | 48 | 125087 | 2178615 | 29696 | 1% |
| wh:impl-qa · Code QA of lane forge | claude-sonnet-5-6 | 20 | 40 | 135378 | 1905868 | 31802 | 1% |
| wh:impl-qa · Code QA of lane texclose | claude-sonnet-5-6 | 21 | 44 | 137378 | 2181163 | 24399 | 1% |
| wh:impl-qa · Retest of texengine fixes | claude-sonnet-5-6 | 21 | 42 | 150507 | 2236177 | 19927 | 1% |
| wh:impl-qa · Code QA of lane extract | claude-sonnet-5-6 | 21 | 42 | 143472 | 2305642 | 15853 | 1% |
| wh:impl-qa · Code QA of lane buildcraft | claude-sonnet-5-6 | 13 | 26 | 174351 | 1388222 | 24466 | 1% |
| wh:impl-qa · Code QA of lane geo | claude-sonnet-5-6 | 16 | 32 | 144039 | 1691510 | 21154 | 1% |
| wh:impl-qa · Code QA of lane redpower | claude-sonnet-5-6 | 20 | 40 | 121156 | 1839499 | 18659 | 1% |
| wh:impl-qa · Code QA of lane gauge | claude-sonnet-5-6 | 14 | 28 | 130735 | 1341016 | 16935 | 1% |
| wh:impl-qa · Code QA of lane harness | claude-sonnet-5-6 | 16 | 36 | 115384 | 1414341 | 13486 | 1% |
| wh:impl-qa · Code QA of lane misc | claude-sonnet-5-6 | 11 | 22 | 130077 | 1100722 | 13960 | 1% |
| wh:impl-qa · Retest of armor QA findings | claude-sonnet-5-6 | 14 | 28 | 92895 | 979523 | 23583 | 1% |
| wh:impl-qa · Code QA of lane ic2fix | claude-sonnet-5-6 | 12 | 24 | 129041 | 966071 | 14258 | 1% |
| wh:impl-qa · Code QA of lane texrest | claude-sonnet-5-6 | 16 | 32 | 88391 | 1110652 | 18989 | 1% |
| wh:impl-qa · Code QA of lane factory | claude-sonnet-5-6 | 10 | 20 | 120267 | 776226 | 12298 | 1% |
| wh:impl-qa · Code QA of lane gen | claude-sonnet-5-6 | 8 | 16 | 124868 | 633234 | 13170 | 1% |
| wh:impl-qa · Retest of extract QA findings | claude-sonnet-5-6 | 8 | 16 | 39432 | 259662 | 4882 | 0% |
| Total | | 1524 | 3246 | 10571554 | 236200486 | 1972292 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 2 | 4 | 47310 | 42325 | 755 | 0% |
| 2 Enrich | 9 | 18 | 100364 | 961417 | 7490 | 1% |
| 3 Execute | 153 | 366 | 624047 | 34126081 | 126368 | 10% |
| 4 Code QA | 76 | 182 | 209025 | 17105569 | 65407 | 5% |
| 5 Final QA | 10 | 20 | 53559 | 3109853 | 14810 | 1% |
| 6 Close | 26 | 58 | 226788 | 5221837 | 25533 | 2% |

Heaviest agent: the orchestrator; heaviest phase: 3 Execute.

## Consolidated retro

| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Plan coverage | The plan split textures by drawing module; two lanes were born in W4 (enricher, texb, texfaces, qa-texbc) | `planning.md`: a texture lane is cut by who shows the image and owns the renderers; undetermined counts are measured first → P-102 | repo |
| 2 | high | Plan coverage | D4 said "every machine"; the plan listed three, and only the final QA saw it (slots, qa-final). D5 was narrowed the same way (qa-armor) | `planning.md`: a line that turns an approved decision into code lists every block or item it covers → P-102 | repo |
| 3 | high | Wrong instruction | A lane text said what a used can becomes without the original's line (enricher, geo, slots) | `planning.md`: cite the original's line and the sibling machine → P-102 | repo |
| 4 | high | Navigation | Callers of a game method write the slot again after it (forge) | `planning.md`: state what the callers write → P-102 | repo |
| 5 | high | Code standard | A QA finding about the quarry reached the owner before it was checked (orchestrator, qa-texengine) | SKILL § 4: findings on older behaviour are checked at the source first | owner, outside the repo |
| 6 | high | Shared scratchpad | Helper files with common names collided between lanes (texb) | impl-dev: scripts in `<scratchpad>/<lane>/` | owner, outside the repo |
| 7 | medium | Tooling | Three agents wrote their own screen composer (guia, qa-guia, qa-guib) | `tools/`: one screen preview script → P-102 | repo |
| 8 | medium | Tests | A model compared as text hid sheets turned since they were cut (texengine, qa-texengine) | `testing.md`: compare pixels with the `ModelPart` box → P-102 | repo |
| 9 | medium | Information access | Class names dictated by a lane did not exist in 26.4 (enricher, redpower) | `planning.md`: every class name passes `mc-api.sh show` → P-102 | repo |
| 10 | medium | Hooks | The RTK rewrite made auto mode refuse calls (qa-texfaces, qa-texengine) | rewrite before the review, or skip in auto mode | owner, outside the repo |
