# Technical fixes: eight pending items (P-071, P-059, P-055, P-062, P-065, P-066, P-075, P-080) · 2026-12-16 · impl/technical-fixes · PR on GitHub
Request: fix the unstable reactor test first; one creative tab per mod; construction foam that conducts redstone; automatic checks, repeated code, documentation and risks, among them the Logistics Pipes orders with no rate limit. P-058 (original sprites) was in the request and the owner took it out: it gets its own plan and run right after this one.
70 items in 21 lanes and 7 waves, all merged: apidocs 9-11, tabs 6-8, ic2fix 1-5, tabic2a 12-14, tabic2b 15-17, tabbc 18-20, tabfor 21-23, tabrp 24-26, clienta 27-29, clientb 33-35, tabsend 30-32, orders 36-39, gensimple 40-43, clientc 44-46, logsafe 47-50, checks 51-53, dedupe 54-56, logtests 57-60 and 70, langtools 61-63, boxmodels 64-66, redpower 67-69. The id of each item is in the subject of its commit.

## What changed for the player
- 18 creative tabs, one per mod or module; the single tab is gone. A shared material is in the tab of every mod that registered it.
- Construction foam, soft and hard, and foamed cables count as a normal cube: they conduct redstone and hold torches and levers.
- The chainsaw and the nano saber keep their own damage with Strength.
- Logistics Pipes: the server serves a list, an order or the history only at the pipe whose screen it opened for that player, up to 10 at once and then one each 4 ticks; away from a request pipe the remote orderer must be in a hand. A satellite keeps its number when the world is loaded again.
- 11 messages that were copies of the original texts are rewritten, in both languages.

## Errors
- No test, check or lint is red at the tip. `tools/check-lang.py master` reports one lost key, the title of the old tab, removed on purpose.
- Acceptance of items 35 and 45: red as written, because their grep also matches legitimate names; the substance was checked by hand (compile, datagen without changes, the casts gone).
- Two unstable gametests, both defects of the test and not of the mod:
  - Reactor (P-071): a hot reactor left by `reactorSavesHeatAndOutput` blew up later and pushed the mob of a neighbouring test out of reach. 1 red in 20 runs before, 0 in 20 after; in a sweep, 40 of 81 copies red before, 0 of 81 after. That the push came from that blast is inferred from its power in the log. The message of commit 1e4f66a7 names the wrong test; ddd9d8b6 corrects it.
  - `supplierAsksAgainForWhatFell`, found during the run: after a line is mended the pipes find it up to 20 ticks apart, and the test demanded an exact count. In a sweep, 9 of 311 copies red before, 0 after.
- Merges: no conflict in the 21 lanes nor with `master` (PR #31, merged into the branch).
- Fixed at the integration: ruby and sapphire were in the wrong RedPower tab (e7d2696c); a spec still named the old tab (99613ee7); a comment of the server stop gametest (c0fea743).

## Open items
- P-058, original sprites: next run, by the owner's decision. Its two questions stay open in the file → P-058
- Technical leftovers: 31 `isLoaded` uses outside Logistics (frozen by `LoadedCheckTest`), side conversions by ordinal in files no lane owned, a reflection in `Ic2ToolGameTests`, five test-only methods in Logistics, tool self-tests that `build` does not run, cases without a test (a chunk away for long, `/reload` with the alloy furnace at work) → P-083
- Decisions of the owner: seven short sentences still equal to the originals, the Fortune bonus of the generator, the order limit, soft foam as firm ground, the saber with Weakness → P-084
- Nobody opened the game: tabs, foam, screens, titles, the Controls screen and a world saved before the mod → P-085
- Protected files changed, as the owner allowed, to be reviewed in the PR: `docs/fabric-delta/` (26.4.md and one line of its README), `scripts/mc-api.sh`, `.claude/profile/implementation.md`.
- Saved data: the satellite pipe gains the optional `heldSince`. A save without it loads as before; no old save was run.
- `docs/plans/portalgun-devices/` was written against the old creative tab call: it goes through its REFRESH before it runs.
- The datagen check of earlier runs could pass on a generated file edited by hand, because datagen trusts its committed cache. The profile line now deletes the cache first; a full regeneration without it changed nothing in this branch.
- Secrets scan skipped in every QA and before the PR: `gitleaks` is not installed.
- Decisions taken without the owner: none of product; the technical ones are in the items above.

## Consultations
- tabs 7 · does the tin ore go to the Forestry tab · yes, the original lists it with no condition · impact item · orchestrator
- tabs 6 · one row in a closed test table outside the lane · yes · impact item · orchestrator
- redpower 69 · the reflected field is the attack cooldown, not the damage · raise the attack speed of the test player · impact item · orchestrator
- final QA 39 · inputs go to the wrong machine for a second after a satellite loads · not accepted, fixed (QA-final-01) · orchestrator

## QA
Code QA: one per lane, 21, static; retests of orders, gensimple and langtools. No critical or high finding.
- Fixed, one commit each with the id in its subject: QA-tabrp-01, QA-orders-01, QA-gensimple-01 and 03, QA-logsafe-01 and 02, QA-checks-01 and 02, QA-dedupe-01 and 02, QA-logtests-01 and 02, QA-redpower-01, QA-boxmodels-01, QA-langtools-01 to 04 and 06 to 10. QA-tabsend-01 was closed by lane gensimple.
- Recorded for the owner: QA-gensimple-02, QA-orders-02, QA-ic2fix-02 and 03 (P-083, P-084).
- Refuted by a run: the first half of QA-ic2fix-04 (a mistyped class is a red, not a green).
- Accepted: QA-apidocs-01 and 02, QA-tabs-01 and 02, QA-ic2fix-01, QA-checks-03, QA-logtests-03, QA-redpower-02 and 03, QA-boxmodels-02, QA-langtools-05.

Every Acceptance was run again at 35361ccf: 68 green, 35 and 45 as above.

Final QA at 35361ccf: `build` exit 0, 3815 unit tests and 1176 gametests, data regenerated without the cache and unchanged, textures, sprites, copied texts and tool tests green. FAILED on one reproduced bug:
- QA-final-01, high: the limit of one search per second, made by this run, sent all the inputs of a craft to the crafting pipe's machine when its satellite had just come back. The satellite now has its number from the moment it joins the network (1ba6734a; regression test red before, green after).
- QA-final-02, low: a spec described a single tab (9f15cfa4).

Retest at 9f15cfa4: both fixed, nothing new. The `build` at that tip is green with 1177 gametests. 35 temporary gametests tried the new moment of the claim (two satellites with one number in either order, a copied block, a pipe that leaves and joins again) and passed; the join through a neighbour's search was checked by reading only. The commits after it touch only documents and the profile.
Not covered: how anything looks, a real client against the order limit, an old save.

## Problems found
- The Controls screen may show the title "Good Old Times" more than once: the game compares key categories by reference. Not seen in a client → P-085
- `scripts/mc-api.sh code` does not select constructors, and `show` does not find a nested class written with a dot → P-083
- The profile still cites `build.yml` as the source of some lines; that workflow was removed from the repository (7b754606).

## Cost
| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-5 | 210 | 502 | 1057044 | 43408931 | 125673 | 27% |
| wh:impl-enrich · Analyze the nine technical fixes | claude-fable-5-2 | 106 | 218 | 912499 | 18817134 | 151198 | 17% |
| wh:impl-dev · Lane logtests: flaky test and Logistics tests | claude-opus-5-5 | 32 | 66 | 287183 | 5709491 | 47264 | 5% |
| wh:impl-dev · Lane ic2fix: reactor, foam, chainsaw | claude-opus-5-5 | 37 | 76 | 197105 | 4956265 | 49438 | 4% |
| wh:impl-dev · Lane orders: Logistics order limits | claude-opus-5-5 | 23 | 52 | 304337 | 2549638 | 34545 | 4% |
| wh:impl-qa · Final QA of technical-fixes | claude-opus-5-5 | 23 | 50 | 248289 | 3813292 | 32290 | 3% |
| wh:impl-dev · Lane gensimple: generator options and self-test | claude-opus-5-5 | 25 | 54 | 163911 | 3012697 | 43677 | 3% |
| wh:impl-dev · Lane logsafe: Logistics edge cases | claude-opus-5-5 | 25 | 54 | 170233 | 3055699 | 33571 | 3% |
| wh:impl-dev · Lane langtools: lang checks and merges | claude-opus-5-5 | 30 | 66 | 127045 | 2700281 | 54717 | 3% |
| wh:impl-dev · Lane dedupe: repeated world and side code | claude-opus-5-5 | 24 | 52 | 141115 | 2436747 | 26914 | 3% |
| wh:impl-dev · Lane redpower: alloy furnace and tests | claude-opus-5-5 | 22 | 50 | 132238 | 2397582 | 20148 | 2% |
| wh:impl-dev · Lane boxmodels: one box model helper | claude-opus-5-5 | 19 | 42 | 127671 | 1927520 | 23232 | 2% |
| wh:impl-dev · Lane tabs: eighteen creative tabs | claude-opus-5-5 | 22 | 50 | 120572 | 1913611 | 24788 | 2% |
| wh:impl-dev · Lane checks: automatic checks, own texts | claude-opus-5-5 | 21 | 46 | 100043 | 1619955 | 25401 | 2% |
| wh:impl-dev · Lane clientc: last client duplicates | claude-sonnet-5-5 | 32 | 66 | 86553 | 1962731 | 18260 | 2% |
| wh:impl-dev · Lane apidocs: mc-api commands, keys doc | claude-opus-5-5 | 15 | 32 | 112189 | 1159922 | 18141 | 2% |
| wh:impl-qa · Code QA of lane logtests | claude-sonnet-5-5 | 32 | 66 | 87260 | 1802255 | 18188 | 1% |
| wh:impl-dev · Lane tabsend: remove the old tab | claude-opus-5-5 | 14 | 30 | 89406 | 1011432 | 13016 | 1% |
| wh:impl-dev · Lane clientb: client registries, second part | claude-sonnet-5-5 | 20 | 40 | 52860 | 982462 | 7859 | 1% |
| wh:impl-dev · Lane tabbc: BuildCraft items to tabs | claude-sonnet-5-5 | 16 | 32 | 59315 | 730889 | 6519 | 1% |
| wh:impl-qa · Code QA of lane ic2fix | claude-sonnet-5-5 | 14 | 28 | 70489 | 610914 | 14534 | 1% |
| wh:impl-dev · Lane clienta: shared client registries helper | claude-sonnet-5-5 | 18 | 36 | 47137 | 814556 | 8169 | 1% |
| wh:impl-dev · Lane tabrp: RedPower and others to tabs | claude-sonnet-5-5 | 16 | 32 | 51079 | 753567 | 7109 | 1% |
| wh:impl-dev · Lane tabic2a: IC2 items to tabs | claude-sonnet-5-5 | 15 | 30 | 54822 | 661763 | 5239 | 1% |
| wh:impl-qa · Code QA of lane gensimple | claude-sonnet-5-5 | 14 | 28 | 51176 | 546521 | 9434 | 1% |
| wh:impl-dev · Lane tabic2b: IC2 blocks to tabs | claude-sonnet-5-5 | 12 | 24 | 48884 | 471122 | 3906 | 1% |
| wh:impl-qa · Code QA of lane logsafe | claude-sonnet-5-5 | 11 | 22 | 47717 | 467409 | 9787 | 1% |
| wh:impl-dev · Lane tabfor: Forestry items to tab | claude-sonnet-5-5 | 11 | 22 | 40441 | 453027 | 3597 | 1% |
| wh:impl-qa · Code QA of lane redpower | claude-sonnet-5-5 | 7 | 14 | 32303 | 203315 | 6837 | 0% |
| wh:impl-qa · Code QA of lane orders | claude-sonnet-5-5 | 9 | 18 | 30125 | 256811 | 5868 | 0% |
| wh:impl-qa · Code QA of lane tabrp | claude-sonnet-5-5 | 10 | 20 | 31555 | 321133 | 4144 | 0% |
| wh:impl-qa · Code QA of lane langtools | claude-sonnet-5-5 | 5 | 10 | 26704 | 113431 | 8767 | 0% |
| wh:impl-qa · Retest of lane langtools | claude-sonnet-5-5 | 5 | 10 | 35847 | 100210 | 5817 | 0% |
| wh:impl-qa · Code QA of lane clientc | claude-sonnet-5-5 | 6 | 12 | 43234 | 141453 | 2680 | 0% |
| wh:impl-qa · Code QA of lane checks | claude-sonnet-5-5 | 6 | 12 | 34085 | 172128 | 3661 | 0% |
| wh:impl-qa · Code QA of lane dedupe | claude-sonnet-5-5 | 5 | 10 | 32449 | 134734 | 2695 | 0% |
| wh:impl-qa · Code QA of lane tabs | claude-sonnet-5-5 | 6 | 12 | 29442 | 168341 | 2699 | 0% |
| wh:impl-qa · Code QA of lane tabsend | claude-sonnet-5-5 | 5 | 10 | 28415 | 135609 | 3227 | 0% |
| wh:impl-qa · Code QA of lane boxmodels | claude-sonnet-5-5 | 5 | 10 | 25008 | 115560 | 3042 | 0% |
| wh:impl-qa · Code QA of lane apidocs | claude-sonnet-5-5 | 4 | 8 | 29631 | 68871 | 2595 | 0% |
| wh:impl-qa · Code QA of lane clientb | claude-sonnet-5-5 | 4 | 8 | 30341 | 69176 | 1865 | 0% |
| wh:impl-qa · Code QA of lane tabbc | claude-sonnet-5-5 | 5 | 10 | 23982 | 117879 | 2253 | 0% |
| wh:impl-qa · Retest QA-orders-01 | claude-sonnet-5-5 | 5 | 10 | 27557 | 90906 | 1715 | 0% |
| wh:impl-qa · Code QA of lane tabic2b | claude-sonnet-5-5 | 5 | 10 | 20487 | 113606 | 2147 | 0% |
| wh:impl-qa · Code QA of lane clienta | claude-sonnet-5-5 | 4 | 8 | 22883 | 84455 | 1477 | 0% |
| wh:impl-qa · Code QA of lane tabic2a | claude-sonnet-5-5 | 4 | 8 | 20665 | 83681 | 1397 | 0% |
| wh:impl-qa · Code QA of lane tabfor | claude-sonnet-5-5 | 4 | 8 | 18892 | 80927 | 1102 | 0% |
| wh:impl-qa · Retest QA-gensimple-01 and 03 | claude-sonnet-5-5 | 3 | 6 | 13267 | 51782 | 1096 | 0% |
| Total | | 966 | 2080 | 5545485 | 113371421 | 901698 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 5 | 12 | 50716 | 255741 | 1883 | 1% |
| 2 Enrich | 13 | 30 | 127493 | 1062509 | 6362 | 2% |
| 3 Execute | 47 | 116 | 104134 | 9536069 | 28320 | 5% |
| 4 Code QA | 127 | 304 | 692062 | 26900830 | 67972 | 17% |
| 5 Final QA | 16 | 34 | 74289 | 4957732 | 15645 | 3% |
| 6 Close | 2 | 6 | 8350 | 696050 | 5491 | 0% |

## Consolidated retro
| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | high | Automatic check | Datagen skips a generated file whose hash in the committed cache is unchanged; only the first real merge showed it (langtools) | Delete `src/main/generated/.cache` before the datagen check | applied (profile) |
| 2 | high | Planning | A limited lookup decided on a stale answer, and the lane wrote the loss into the spec as accepted (orders, final QA, orchestrator) | Plan says what is decided in the window and tests inside it; a spec line that weakens a behaviour cites its decision | applied (profile); the code QA rule: owner (plugin) |
| 3 | high | Planning | Acceptances that could never pass, or were green before the work (clientb, clientc, logtests, enricher) | Run a removal grep against the names the item creates; a new check is shown red once | applied (profile); a warning in the plan lint: owner (plugin) |
| 4 | high | Code standard | Unstable tests from what another test leaves behind, and from an exact count over a varying phase (ic2fix, logtests) | Rules for gametests; chase a rare red with generated copies that sweep the phase | applied (profile) |
| 5 | medium | Planning | Facts with no opened source: the tab of two gems, a reflected field, when two key categories are equal (tabs, redpower, apidocs) | Such a fact cites the opened line | applied (profile) |
| 6 | medium | Planning | Tests and docs that quote a changed text or a removed id were not listed (checks, tabsend, final QA) | Grep the old value or id over `src/` and all of `docs/` | applied (profile) |
| 7 | medium | Automatic check | New tools with no place in the instructions, and self-tests nothing runs (gensimple, langtools, checks) | Lines in the profile; a Gradle task for the self-tests | applied (profile); the task → P-083 |
| 8 | medium | Automatic check | `gitleaks` absent (all QAs) | Install it on this machine | owner, outside the repo |
| 9 | medium | Information access | Two acceptance logs written by hand, one QA that wrote no file (tabfor, clientc, boxmodels) | The acceptance script writes the log; the QA checks its own files | owner (plugin) |
| 10 | low | Information access | A full-strength hit with no reflection, tests of another dimension in their own batch, how to test a scattered feature (redpower, logtests, dedupe) | Lines in `docs/fabric-delta/26.4.md` | applied |
| 11 | low | Tool economy | A lane with only scripts ran the whole `build` (langtools) | Skip `build` when nothing under `src/` or Gradle changed | owner |
