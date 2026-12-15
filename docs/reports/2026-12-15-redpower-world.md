# RedPower 2, part 1 of 7 (World, Lighting, alloy furnace) · 2026-12-15 · impl/redpower-world · PR on GitHub

Recreates the World and Lighting modules of RedPower 2 pr5b2, the base materials and the alloy furnace, over the plan `docs/plans/redpower-world/` (P-008). The plan already held the owner's decisions; no question was asked again.
16 lanes, 56 items, 3 waves. W1: base, shell, assets, ralloy, rworld, rmisc. W2: materials, ores, stone, plants, alloy, tweaks. W3: tools, paint, lighting, alloydata. All items landed, each with its Acceptance at exit 0.

## Errors
- No test failure remains.
- `Ic2ReactorGameTests.hotReactorHurtsTheMobBesideIt` failed once at the end of wave 2 (known flake P-071, unchanged area); the rerun passed 723 of 723 game tests. The repository has no CI workflow: every check of this run was local.
- Merge conflicts: only the end of `en_us.json` and `pt_br.json`; both sides kept, key parity and duplicates checked by script, generated data written again after each merge.
- The plan was stale against PR #25 (fast-loop); its commands were rewritten with the procedure of P-072, with no new enrichment.

## Open items
- The owner's visual check: nobody looked at the game, and the frequency of marble and volcanoes cannot be tested → P-073
- Fidelity decisions: ender dragon bonus, flax at night, bone meal and the indigo flower, ore seed, uses of cans, card and drawplate, modern plants cut by the sickle, furnace fuel container → P-074
- Low risks, missing tests and tool improvements → P-075
- New saved formats: ids of section "RedPower 2" of `docs/modpack/ids.md`; the alloy furnace block entity; wear of paint tools in `minecraft:damage` with no `max_damage`; recipe type of alloy smelting. Nothing existing changed.
- The feature map (`docs/features/`) exists only as uncommitted work in the owner's clone, so RedPower was not added to it.
- Secrets scan skipped: `gitleaks` is not installed.

## Consultations
- ralloy redpower-world-11 · which faces take fuel and give output · fuel = `facing.getClockWise()`, output = `getCounterClockWise()`, the others nothing · impact other lanes · orchestrator
- rworld redpower-world-15 · limits of the marble vein · first stone up to Y 97, spreading has no cap, renewed reach 6 · impact item · orchestrator
- paint redpower-world-47 · how a worn tool avoids being repaired and copied · only `minecraft:damage`, own wear bar · impact contract · orchestrator
- tools redpower-world-45 · dragon bonus that never worked in 1.2.5 play · kept as the plan says · impact item · orchestrator; owner's decision open → P-074
- alloydata redpower-world-55 · brick or block of bricks in the first advancement · `minecraft:bricks` · impact item · orchestrator

## QA
Code QA: one per lane, 16, with no critical, high or medium finding.
- Fixed: QA-ralloy-01 (0914af1a), QA-alloy-01 (a6be2408), QA-stone-03 (a6f3de6b), QA-rmisc-01 and 02 (dffbd91e), QA-alloydata-01 (98d32814), QA-tools-01 (fdc6f479), QA-tools-03 (ee6f92bb).
- Covered by lane alloy: QA-ralloy-02 (`damagedToolDoesNotMelt`).
- Closed by a rerun: QA-assets-01 (Acceptance of item 56 run by the orchestrator, exit 0).
- Refuted in the game's bytecode: QA-stone-01, QA-plants-01, QA-plants-02.
- Recorded: QA-stone-02, QA-plants-03, QA-alloy-02, QA-alloy-03, QA-tweaks-01, QA-alloydata-02, QA-tools-02 (P-075); QA-lighting-01 (P-073); QA-tweaks-02 (plain stone bricks now take random ticks, which cracking needs; nothing to do).

Final QA at ee6f92bb: `build` exit 0 with 3239 unit tests and 759 game tests, datagen clean, 794 textures and 383 sprites checked, 794 lang keys in both languages with no loss. Two low findings, both fixed: QA-final-01 (0536bc01, the gauge division was written twice) and QA-final-02 (`docs/modpack/iron-chests.md`, the silver ore now exists; closing docs commit). The build after the fixes: exit 0, 3238 unit tests (one duplicated test removed), 759 game tests.
Not covered: how anything looks, and how much marble, volcano and flower a real world gets (P-073).

Deeper review, only if the owner wants it: `/code-review ultra <PR number>` (multi-agent in the cloud, billed).

## Problems found
- `ChainsawItem.getAttackDamageBonus` seems to multiply Strength by 10; read in the code, not tested → P-075
- The game test server stalls for about 2 s at some point of the suite; it also happens without the volcano test.

## Cost
Measured by `agent_cost.py` when the report was written, so the close itself is only partly counted. The heaviest agent is the orchestrator; the heaviest phases are 3 (execute) and 4 (code QA).

| Agent | Model | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|---|
| orchestrator (main session) | claude-opus-5-5 | 154 | 370 | 838830 | 33896555 | 106327 | 31% |
| wh:impl-dev · Lane plants of redpower-world | claude-opus-5-5 | 26 | 54 | 268274 | 4784017 | 55716 | 7% |
| wh:impl-dev · Lane tools of redpower-world | claude-opus-5-5 | 27 | 58 | 238682 | 4797452 | 55896 | 7% |
| wh:impl-dev · Lane ores of redpower-world | claude-opus-5-5 | 22 | 46 | 191207 | 3101217 | 36842 | 5% |
| wh:impl-dev · Lane stone of redpower-world | claude-opus-5-5 | 25 | 54 | 159657 | 3068438 | 42500 | 5% |
| wh:impl-dev · Lane alloy of redpower-world | claude-opus-5-5 | 19 | 40 | 174798 | 2249109 | 48559 | 4% |
| wh:impl-dev · Lane paint of redpower-world | claude-opus-5-5 | 21 | 42 | 171470 | 2631230 | 39911 | 4% |
| wh:impl-dev · Lane alloydata of redpower-world | claude-opus-5-5 | 17 | 38 | 144586 | 1748741 | 33223 | 3% |
| wh:impl-dev · Lane materials of redpower-world | claude-sonnet-5-5 | 44 | 88 | 91024 | 2982010 | 25332 | 3% |
| wh:impl-dev · Lane lighting of redpower-world | claude-opus-5-5 | 17 | 36 | 134476 | 1641195 | 26359 | 3% |
| wh:impl-dev · Lane rworld of redpower-world | claude-opus-5-5 | 13 | 28 | 117019 | 1025575 | 37578 | 3% |
| wh:impl-dev · Lane rmisc of redpower-world | claude-opus-5-5 | 13 | 28 | 129622 | 1153957 | 27078 | 3% |
| wh:impl-dev · Lane ralloy of redpower-world | claude-opus-5-5 | 13 | 30 | 130937 | 1165399 | 25330 | 3% |
| wh:impl-qa · Final QA of redpower-world | claude-opus-5-5 | 13 | 26 | 200991 | 1585772 | 15865 | 3% |
| wh:impl-dev · Lane tweaks of redpower-world | claude-opus-5-5 | 18 | 38 | 102906 | 1433367 | 20751 | 2% |
| wh:impl-dev · Lane assets of redpower-world | claude-sonnet-5-5 | 30 | 60 | 80842 | 1880400 | 16186 | 2% |
| wh:impl-dev · Lane shell of redpower-world | claude-opus-5-5 | 15 | 32 | 79167 | 842036 | 11836 | 2% |
| wh:impl-dev · Lane base of redpower-world | claude-sonnet-5-5 | 17 | 34 | 54859 | 736631 | 7544 | 1% |
| wh:impl-qa · Code QA of lane plants | claude-sonnet-5-5 | 8 | 16 | 69818 | 339353 | 6550 | 1% |
| wh:impl-qa · Code QA of lane alloy | claude-sonnet-5-5 | 8 | 16 | 61134 | 344730 | 5446 | 1% |
| wh:impl-qa · Code QA of lane rworld | claude-sonnet-5-5 | 10 | 20 | 51209 | 403522 | 5235 | 1% |
| wh:impl-qa · Code QA of lane ores | claude-sonnet-5-5 | 9 | 18 | 58355 | 366791 | 3845 | 1% |
| wh:impl-qa · Code QA of lane tools | claude-sonnet-5-5 | 4 | 8 | 65479 | 132633 | 6648 | 1% |
| wh:impl-qa · Code QA of lane paint | claude-sonnet-5-5 | 8 | 16 | 54144 | 333459 | 4366 | 1% |
| wh:impl-qa · Code QA of lane alloydata | claude-sonnet-5-5 | 10 | 20 | 48277 | 406050 | 4358 | 1% |
| wh:impl-qa · Code QA of lane materials | claude-sonnet-5-5 | 9 | 18 | 54341 | 308091 | 4625 | 1% |
| wh:impl-qa · Code QA of lane stone | claude-sonnet-5-5 | 7 | 14 | 44348 | 231194 | 4458 | 1% |
| wh:impl-qa · Code QA of lane rmisc | claude-sonnet-5-5 | 8 | 16 | 42511 | 279743 | 3900 | 1% |
| wh:impl-qa · Code QA of lane lighting | claude-sonnet-5-5 | 7 | 14 | 44137 | 209479 | 3975 | 1% |
| wh:impl-qa · Code QA of lane ralloy | claude-sonnet-5-5 | 6 | 12 | 34265 | 173745 | 3779 | 0% |
| wh:impl-qa · Code QA of lane assets | claude-sonnet-5-5 | 6 | 12 | 26915 | 163817 | 3108 | 0% |
| wh:impl-qa · Code QA of lane tweaks | claude-sonnet-5-5 | 5 | 10 | 29851 | 128550 | 2771 | 0% |
| wh:impl-qa · Code QA of lane base | claude-sonnet-5-5 | 4 | 8 | 33065 | 73273 | 1651 | 0% |
| wh:impl-qa · Code QA of lane shell | claude-sonnet-5-5 | 4 | 8 | 18947 | 80355 | 1522 | 0% |
| Total | | 617 | 1328 | 4046143 | 74697886 | 699070 | 100% |

| Orchestrator phase | Requests | Input | Cache write | Cache read | Output | Share |
|---|---|---|---|---|---|---|
| 1 Environment | 8 | 16 | 46477 | 416225 | 3880 | 1% |
| 2 Enrich | 6 | 12 | 66715 | 669650 | 4318 | 1% |
| 3 Execute | 59 | 150 | 103580 | 13292679 | 37798 | 9% |
| 4 Code QA | 55 | 132 | 99186 | 13885424 | 32405 | 10% |
| 5 Final QA | 1 | 2 | 2527 | 101990 | 947 | 0% |
| 6 Close | 25 | 58 | 520345 | 5530587 | 26979 | 9% |

## Consolidated retro
"applied" = line added to `.claude/profile/implementation.md` or `docs/fabric-delta/26.4.md` in this branch.

| # | Severity | Category | Evidence (lanes) | Proposal | Who applies |
|---|---|---|---|---|---|
| 1 | medium | Information access | Plan sentences that did not match the reference (ralloy, rworld, tools, plants, stone) | Each number, face or target cites its reference statement, followed to its caller | applied |
| 2 | medium | Information access | A worn tool with a crafting remainder could be copied; original durability is one use longer (paint, rmisc) | Planning rule for worn items | applied |
| 3 | medium | Information access | Items and tags named by a noun, `api.md` sections with "class not found" (alloydata, alloy, tools) | Full ids; resolve the class before the lanes start | applied |
| 4 | medium | Information access | Dye tags, model light fields, enchantment damage of mock players, `Mth.clamp` (plants, lighting, tools, paint) | Notes in the 26.4 delta | applied |
| 5 | medium | Information access | A hopper only pulls from above (alloy) | Test extraction through `ItemStorage.SIDED` | applied |
| 6 | medium | Tool economy | `mc-api.sh` shows signatures only; bytecode and jar data were read by hand (plants, tweaks, alloy) | `code` and `data` commands, short class names | repo (P-075) |
| 7 | medium | Tool economy | `gen-simple.py` output partly rewritten by hand (ores, stone, tools) | Options listed in P-075 | repo (P-075) |
| 8 | medium | Tool economy | Lang conflicts in nearly every merge (orchestrator) | Union and merge-and-verify script in the repo | repo (P-075) |
| 9 | medium | Tool economy | Orchestrator scripts refuse a dirty clone and only run at its root | Accept the integration worktree | owner, plugin `wh` |
| 10 | medium | Automatic check | Empty datagen queue accepted without proof; absence tested by folder (shell) | Second half applied; a temporary entry as proof is left to the planner | applied in part |
| 11 | medium | Automatic check | Flake of the reactor game test (orchestrator) | Fix P-071 | repo |
| 12 | low | Code standard | Step reach and model JSON written more than once (stone, lighting) | Shared helpers | repo (P-075) |
| 13 | low | Tool economy | `ENVIRONMENT.md` and whole files read at lane start (alloydata, shell, ores, plants) | Name the sections a developer needs | owner, plugin `wh` |
| 14 | low | Plan | A coloured brush was needed one item before its registration (paint) | Register an id in the first item that uses it | repo, planner |
| 15 | medium | Tool economy | The final lang check has no command in the profile (qa-final) | `tools/check-seams.py <base>`: parse, duplicates, key sets, lost keys | repo |
| 16 | low | Plan | A doc line made false by the run was not in PLAN Close; a gauge planned in two places (qa-final) | Planning rule | applied |
| 17 | low | Automatic check | Secrets scan skipped (all QAs) | Install `gitleaks` | owner |
