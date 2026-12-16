# Logistics Pipes 0.2.5B, whole · 2026-12-15 · impl/logistics · PR on GitHub

Recreates Logistics Pipes over its ready plan (P-006 and P-026; removed with this report): thirteen pipes, nine modules, the network monitor, the remote orderer, a gate trigger and a gate action, 38 recipes. BuildCraft's item pipes now carry an item's destination.
21 lanes, 86 items, 6 waves, all landed with their Acceptance at exit 0, and one fix lane of 7 items after the final QA. W1: base, shell, assets, bckind, bcitems, rnet, rroute, rrequest, rlogic. W2: rchassis, core, kit. W3: recipes, transport. W4: basic, request. W5: craft, supply, chassis, reqscreens. W6: modules.
Owner decisions: destination of an item in flight is saved; same item = same item and components, wear ignored; the list of ids; all work in progress is saved.

## Errors
- No test, build or check failure remains.
- The first final QA failed the branch: a busy trunk of plain pipes exploded, a supplier never asked again after its provider gave up, and a craft waited for ever after a reload. All fixed (§ QA).
- The plan said the original never joined routed items in a crowded pipe. It did: the guard exists and nothing sets it. The spec and a test repeated the error until the final QA.
- The orchestrator confirmed that a disabled pipe stops its logic (agent_chat 06); the original keeps ticking. Corrected in W5 (logistics-77).
- The QA fix of lane shell overwrote a table row of the spec; restored (b11d2ae3).
- Merge conflicts: `docs/modpack/ids.md` in most merges, the rows of both sides kept.
- Two pauses for the usage limit; lanes resumed from their checkpoints, nothing lost.

## Open items
- The owner's visual check: nobody saw the pipes, the beams or the screens drawn in the game → P-078
- Question to the owner, no answer yet: should a supplier forget, after some 5 minutes, what it asked and never came (a pipe broken or exploded with items inside, or an order given up while the supplier was not loaded)? Today it waits for ever → P-079
- Fidelity choices made without the owner: the choice in the order screen follows the item and stops at 9999; one route display per player; plain tank ignored by the liquid supplier; "Inbound" always 0 as in the original; only items of the same destination join; every item of a lost stack is asked again → P-079
- Risks: no rate limit on the order payloads, and a modified client can order beside any logistics pipe (both matter only on a server with other players); code repeated between logics, screens and gametests; a real chunk unload is not tested → P-080
- New saved formats: the ids of the Logistics Pipes section of `docs/modpack/ids.md`, the keys listed in § Dados salvos of the specs, and the optional `routing` child of an item in any item pipe. A save without it loads as before by reading; no old save was run.
- Secrets scan skipped in every QA: `gitleaks` is not installed.

## Consultations
- 01 rroute · item with no exit · waits 40 ticks, then drops · impact lane
- 02 rrequest · what a provider mode hides · by position in the inventory · impact item
- 03 rrequest · order of the sources and the loop guard · by cost; the guard fails the request · impact lane
- 04 rchassis · what a chassis may point at · any neighbour that is not a logistics pipe · impact lane
- 05 transport · face a sent stack enters by · every send names it · impact other lanes
- 06 transport · what a disabled pipe still does · corrected in W5: it ticks, each logic asks whether it is enabled · impact other lanes
- 07 transport · items in flight after a load · keep the destination for 100 ticks; plain tank ignored by the liquid supplier · impact lane
- 08 basic · reach of the route display · the whole network · impact item
- 09 request · when the history button shows · by the pipe, not the tool · impact item
- 10 craft · satellite link and number · claimed when first needed · impact lane
- 11 supply · machines that only take liquids · read from inside, as in the original · impact item
- 12 chassis · Esc from a module screen · back to the chassis · impact lane
- 13 reqscreens · choice in the list and graph step · by item; fixed step · impact item
- 14 final QA · may routed items join · yes, when they go the same way · fix lane

All answered by the enricher or the orchestrator from the reference.

## QA
Code QA: one per lane, 21. No critical or high finding.
- Fixed: QA-base-01, QA-shell-01 to 05, QA-bckind-01 and 03, QA-rchassis-01 and 02, QA-kit-01, QA-core-01 and 02, QA-transport-01, 02, 03, 05, 06 and 07, QA-basic-01 to 05 and 08, QA-request-03, QA-craft-01 and 06, QA-chassis-01 to 03, QA-reqscreens-01, 02 and 04, QA-supply-03, 04 and 06, QA-modules-01 to 03. One commit each, the id in its subject.
- Closed by a later lane: QA-rlogic-01, QA-craft-07, QA-chassis-04.
- Closed by the fix lane: the given-up half of QA-supply-01 and 05.
- Recorded in P-079 or P-080: QA-request-01, 02 and 04, QA-craft-02, 03 and 05, QA-kit-02, QA-basic-07, QA-supply-02 and 05.
- Accepted: QA-bcitems-01 and 02, QA-rnet-01 and 02, QA-rrequest-01 and 02, QA-bckind-02, QA-kit-03, QA-core-03 and 04, QA-transport-04, QA-basic-06, QA-craft-04, QA-reqscreens-03, QA-supply-07.

Final QA at 225fafba: `build` exit 0, 3764 unit tests, datagen, textures and sprites clean; FAILED on reproduced bugs:
- QA-final-01 and 02, high: equal items with the same way now join in a crowded pipe (ee4a4d2c).
- QA-final-03, medium: who gives an order up tells the supplier (a4b162bc).
- QA-final-04, medium: the list of lost inputs is saved (a6a3ae70).
- QA-final-08, medium: every item of a lost stack is asked again (eaf9abc7).
- QA-final-05, 06, low: specs (5520f94a, 03486324). QA-final-07, low: flow gametests with a reload in the middle (49c8b27c).

Retest at f254f66e: the seven findings fixed, nothing back; `build` exit 0 with 3768 unit tests and 1146 game tests, datagen, textures and sprites clean. 2000 of 2000 iron arrive over 30 and 40 pipes, at most 32 stacks in a pipe; two destinations on one crowded trunk each get their own items; loads at different ticks double nothing. The commits after it touch only documents and the profile.
- QA-final-09, medium, product judgment: a supplier that is not loaded when its provider gives up keeps waiting (reproduced by removing the block entity, not by a real chunk unload) → P-079, the same question; the case is now in the spec.
Cost of the network: 300 logistics pipes take 0.07 to 0.21 ms per tick, all together.
Not covered: how anything looks, the remote orderer inside a game, an old save.

Deeper review, only if the owner wants it: `/code-review ultra <PR number>` (multi-agent in the cloud, billed).

## Problems found
- `Level.isLoaded` is false above and below the world, so a pipe at the height limit never worked; `hasChunkAt` is right. Written in `docs/fabric-delta/26.4.md`; a build check is in P-080.
- The original has behaviours that look like bugs and were kept: "Inbound" is never fed; only the first provider module of a chassis provides; a chassis with an extractor and a sink of the same item passes it in a circle.

## Cost
| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-5 | 293 | 768 | 890546 | 64776917 | 195685 | 21% |
| wh:impl-enrich · Refresh the logistics plan | claude-fable-5-2 | 144 | 314 | 615782 | 27530348 | 184696 | 11% |
| wh:impl-dev · Lane basic (W4) | claude-opus-5-5 | 36 | 78 | 336975 | 8676817 | 87155 | 5% |
| wh:impl-dev · Lane supply (W5) | claude-opus-5-5 | 38 | 82 | 326654 | 8984104 | 80142 | 4% |
| wh:impl-dev · Lane core (W2) | claude-opus-5-5 | 45 | 108 | 293283 | 9819357 | 71015 | 4% |
| wh:impl-dev · Lane transport (W3) | claude-opus-5-5 | 36 | 80 | 308456 | 7980890 | 93878 | 4% |
| wh:impl-dev · Lane chassis (W5) | claude-opus-5-5 | 31 | 70 | 291303 | 6747106 | 79984 | 4% |
| wh:impl-qa · Final QA of logistics | claude-opus-5-5 | 38 | 78 | 477913 | 6783043 | 66891 | 4% |
| wh:impl-dev · Lane craft (W5) | claude-opus-5-5 | 28 | 62 | 283331 | 6030739 | 82297 | 4% |
| wh:impl-dev · Lane request (W4) | claude-opus-5-5 | 23 | 50 | 294684 | 4676411 | 69461 | 3% |
| wh:impl-dev · Lane fixfinal (final QA fixes) | claude-opus-5-5 | 26 | 54 | 282466 | 5497478 | 49870 | 3% |
| wh:impl-dev · Lane kit (W2) | claude-opus-5-5 | 28 | 68 | 198024 | 3998334 | 57660 | 2% |
| wh:impl-dev · Lane modules (W6) | claude-opus-5-5 | 22 | 48 | 200494 | 3423345 | 44749 | 2% |
| wh:impl-dev · Lane bcitems (W1) | claude-opus-5-5 | 23 | 48 | 201997 | 3055038 | 46352 | 2% |
| wh:impl-dev · Lane reqscreens (W5) | claude-opus-5-5 | 22 | 50 | 164110 | 2799457 | 44591 | 2% |
| wh:impl-dev · Lane rrequest (W1) | claude-opus-5-5 | 17 | 36 | 165886 | 1973908 | 48623 | 2% |
| wh:impl-qa · Retest of the final QA fixes | claude-opus-5-5 | 18 | 36 | 194840 | 2214409 | 36044 | 1% |
| wh:impl-dev · Lane bckind (W1) | claude-opus-5-5 | 19 | 42 | 150774 | 2022540 | 22937 | 1% |
| wh:impl-dev · Lane rchassis (W2) | claude-opus-5-5 | 15 | 32 | 152619 | 1619589 | 30024 | 1% |
| wh:impl-dev · Lane rroute (W1) | claude-opus-5-5 | 17 | 38 | 130262 | 1639949 | 30559 | 1% |
| wh:impl-dev · Lane rlogic (W1) | claude-opus-5-5 | 13 | 28 | 145727 | 1347385 | 28334 | 1% |
| wh:impl-qa · Code QA of lane craft | claude-sonnet-5-5 | 22 | 44 | 127855 | 1691595 | 28055 | 1% |
| wh:impl-dev · Lane rnet (W1) | claude-opus-5-5 | 12 | 24 | 102471 | 917164 | 30948 | 1% |
| wh:impl-qa · Code QA of lane supply | claude-sonnet-5-5 | 31 | 62 | 93978 | 1840879 | 25285 | 1% |
| wh:impl-qa · Code QA of lane basic | claude-sonnet-5-5 | 21 | 42 | 110953 | 1755702 | 21625 | 1% |
| wh:impl-dev · Lane recipes (W3) | claude-sonnet-5-5 | 22 | 44 | 85514 | 1371617 | 19133 | 1% |
| wh:impl-qa · Code QA of lane chassis | claude-sonnet-5-5 | 19 | 38 | 99338 | 1212742 | 27794 | 1% |
| wh:impl-dev · Lane base (W1) | claude-sonnet-5-5 | 27 | 56 | 70482 | 1483554 | 16274 | 1% |
| wh:impl-dev · Lane shell (W1) | claude-sonnet-5-5 | 28 | 58 | 67516 | 1399094 | 13147 | 1% |
| wh:impl-qa · Code QA of lane modules | claude-sonnet-5-5 | 20 | 40 | 94671 | 1231767 | 16850 | 1% |
| wh:impl-qa · Code QA of lane transport | claude-sonnet-5-5 | 18 | 36 | 87202 | 941830 | 20534 | 1% |
| wh:impl-qa · Code QA of lane core | claude-sonnet-5-5 | 17 | 34 | 78273 | 895447 | 21124 | 1% |
| wh:impl-dev · Lane assets (W1) | claude-sonnet-5-5 | 21 | 42 | 63675 | 1072755 | 9470 | 1% |
| wh:impl-qa · Code QA of lane reqscreens | claude-sonnet-5-5 | 13 | 26 | 73058 | 722976 | 19154 | 1% |
| wh:impl-qa · Code QA of lane kit | claude-sonnet-5-5 | 8 | 16 | 74577 | 394807 | 22134 | 1% |
| wh:impl-qa · Retest of the transport fixes | claude-sonnet-5-5 | 15 | 30 | 54688 | 575761 | 9489 | 0% |
| wh:impl-qa · Code QA of lane request | claude-sonnet-5-5 | 10 | 20 | 69462 | 429477 | 8667 | 0% |
| wh:impl-qa · Code QA of lane bcitems | claude-sonnet-5-5 | 10 | 20 | 70914 | 499092 | 6317 | 0% |
| wh:impl-qa · Code QA of lane rrequest | claude-sonnet-5-5 | 9 | 18 | 53468 | 367250 | 7405 | 0% |
| wh:impl-qa · Code QA of lane rroute | claude-sonnet-5-5 | 8 | 16 | 58604 | 321192 | 4387 | 0% |
| wh:impl-qa · Code QA of lane recipes | claude-sonnet-5-5 | 9 | 18 | 55475 | 309433 | 4495 | 0% |
| wh:impl-qa · Code QA of lane shell | claude-sonnet-5-5 | 9 | 18 | 43756 | 316213 | 5711 | 0% |
| wh:impl-qa · Code QA of lane rchassis | claude-sonnet-5-5 | 7 | 14 | 54617 | 243734 | 4073 | 0% |
| wh:impl-qa · Code QA of lane bckind | claude-sonnet-5-5 | 6 | 12 | 47356 | 173882 | 5849 | 0% |
| wh:impl-qa · Code QA of lane rlogic | claude-sonnet-5-5 | 7 | 14 | 42148 | 243954 | 4773 | 0% |
| wh:impl-qa · Code QA of lane assets | claude-sonnet-5-5 | 7 | 14 | 39605 | 195087 | 2778 | 0% |
| wh:impl-qa · Code QA of lane rnet | claude-sonnet-5-5 | 4 | 8 | 41591 | 101651 | 3570 | 0% |
| wh:impl-qa · Code QA of lane base | claude-sonnet-5-5 | 4 | 8 | 30603 | 96887 | 2046 | 0% |
| Total | | 1316 | 2942 | 7997976 | 202402706 | 1812034 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| before the run | 2 | 4 | 12845 | 54498 | 188 | 0% |
| 1 Environment | 1 | 4 | 17732 | 33778 | 289 | 0% |
| 2 Enrich | 12 | 32 | 72088 | 1208379 | 5356 | 1% |
| 3 Execute | 148 | 400 | 290262 | 34096721 | 91060 | 10% |
| 4 Code QA | 82 | 208 | 236701 | 18814397 | 54700 | 6% |
| 5 Final QA | 10 | 20 | 138568 | 2414655 | 12733 | 1% |
| 6 Close | 38 | 100 | 122350 | 8154489 | 31359 | 3% |

## Consolidated retro
| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Information access | Three bugs between lanes, seen by none of 21 code QAs (orchestrator, qa-final) | Profile § Enricher reading: a flow gametest lane with a crowd and a reload case | applied |
| 2 | high | Information access | "The original never does X" accepted from a guard nothing sets (qa-final, orchestrator) | Profile § Enricher reading: cite who sets the guard | applied |
| 3 | high | Steering doc | Rules narrower in the plan than in the original: reach, widgets, callers (enricher, basic, chassis, rlogic, rrequest) | Profile § Enricher reading: every caller cited, every widget listed | applied |
| 4 | high | Information access | Contracts between waves left ownership and hook order open (enricher, transport, craft) | Profile § Enricher reading: an interface sketch in the lane that makes it | applied |
| 5 | medium | Code standard | Saved work whose dependencies were still forgotten on reload (fixfinal) | Profile § Enricher reading | applied |
| 6 | medium | Code standard | Sentinels, predicates and faces passed on without their meaning (rchassis, rroute, transport) | Profile § Enricher reading | applied |
| 7 | medium | Information access | Gametest traps: null in `succeedWhen`, shared forced chunks, process-wide registrations (core, qa-final, bcitems) | Profile § Tests | applied |
| 8 | medium | Automatic check | `isLoaded` used twice to ask about a neighbour (enricher, craft, chassis) | A build check that refuses it | P-080 |
| 9 | medium | Code standard | Gametest helpers copied in eight classes (modules, fixfinal) | One `LogisticsTestKit` | P-080 |
| 10 | medium | Information access | Click of a sneaking player, world drawing, label order (transport, basic, kit, reqscreens) | `docs/fabric-delta/26.4.md` | applied |
| 11 | medium | Tool economy | `lane_prompt.sh` and `wave_prep.sh` only run from the clone root; prompts written by hand (orchestrator) | `--root` option | owner, wh plugin |
| 12 | medium | Tool economy | `wave_prep.sh` repeats moved files; Acceptance kept in two places (enricher) | Print once; `plan_lint.sh` compares them | owner, wh plugin |
| 13 | medium | Tool economy | A lane stopped by the limit wrote `END` and came back (kit) | `ENVIRONMENT.md` § Interrupted run | owner, wh plugin |
| 14 | medium | Automatic check | `ids.md` conflicts in most merges (orchestrator) | `merge=union` for it in `.gitattributes` | repo, owner to accept |
| 15 | medium | Tool economy | No way to print the bytecode of one method (kit; also forestry-factory) | `scripts/mc-api.sh code <Class> <method>` | owner |
| 16 | low | Tool economy | The gametest total is not in the quiet log (qa-final) | The build command prints it | owner |
