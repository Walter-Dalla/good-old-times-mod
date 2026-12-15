# portalgun-view: the view through the portal (Portal Gun 3/3) · 2026-12-15
Request: "Planejar a execução 33 `portalgun-view` do docs/PLANO-MESTRE.md: Portal Gun parte 3 de 3, ver o outro lado através do portal. Começa por protótipo; se não for viável, volta ao dono com as medições e fica o plano animado da execução 31. Pendência: pending/P-039-portal-gun-visao-atraves-do-portal.md." Enriched: the pack has the view on (`seeThroughPortals = 1`, 25 ms). A linked portal within 65 blocks shows, behind its rim, an image of the world rendered from a camera at the linked portal (clamped angles, one portal redrawn per 25 ms in turn), as the original; every other case keeps today's animated plane. Client only: no server, save-format, id or packet change. The 26.4 GPU layer is new to the repo and the capture has never been run, so wave 0 is a prototype measured by a client gametest (a harness also new to the repo, proven in a tree copy), and the owner decides at a gate before any production lane. Analysis: ANALYSIS.md. API sheet: api.md.
Decisions:
- Q1 (owner, 2026-12-15): a linked portal the client has not loaded shows the animated plane, as today.
- Q2 (owner, 2026-12-15): no frame-time threshold; the owner runs the prototype on his Windows profile and decides by eye (G6). G1–G4 automated, G5 informative.
- D1 (enricher, rules 1 and 2): the look is the original's (one image per portal, camera at the exit, clamps, 25 ms round-robin), not a perspective-correct window.
- D2 (enricher): the client finds the linked portal in its own index of loaded portal cells; no main-side file changes.
- D3 (enricher): client gametests are enabled for good (`runClientGameTest`); `build` does not run them (measured), so CI and the final QA `build` are unchanged; the final QA runs `runClientGameTest` once besides.
- D4 (enricher): the rim over the image is the existing `portal_outline.png`; the original's stencil ellipse becomes an ellipse fan. No new texture, lang key, id or sound.
- Not in this plan: the rows of `docs/OBJETIVO.md` and `docs/PLANO-MESTRE.md` and moving P-039 (close step); anything of execution 32 (the moon portal has no cells, so it never gets an image).

## GATE between wave W0 and wave W1 (the orchestrator stops here)
After the lane `proto` is merged into `impl/portalgun-view` and its code QA is done, **do not dispatch W1**. Steps:
1. Read `docs/design/portal-gun-visao.md` at the integration tip: the `VIEW-PROTO` values of G1–G5 and which capture (A or B) they are from.
2. G1–G4 not all `pass` → no-go without asking; go to step 5.
3. Build the jar at the integration tip and put it in the owner's Windows profile (`/wh:start-app`). Ask the owner for G6 with these instructions: open two linked portals of one gun, one facing something recognisable; look into the other from 3–5 blocks: the image must show what is in front of the first, the rest of the screen must look normal (hand, HUD, no missing chunks, no flicker), also after walking through and in third person (F5); read the frame rate on F3 looking at the portal, press the reset key (R) and read it again. Report to him G5 and the graphics backend line of his `latest.log` (`Using graphics backend`): WSL only ran OpenGL on llvmpipe.
4. Go → dispatch W1 then W2 as planned (a `REFRESH` to the enricher first if the prototype changed the capture design: `docs/design/portal-gun-visao.md` § Para a produção).
5. No-go → no W1/W2. Inline, in the integration worktree: `git rm` `PortalView.java`, `PortalViewFrameMixin.java`, `PortalViewTargetMixin.java` (if it exists), restore `PortalRenderer.java`, `PortalGunClient.java` and `good-old-times.client.mixins.json` from `master`, reduce `PortalViewClientTest` to the scene and one screenshot (harness kept), add the owner's verdict to `docs/design/portal-gun-visao.md` and change `docs/modpack/portal-gun.md:135` to say the view was measured and not adopted, pointing to the design doc. Check: `! git grep -n 'PortalView\b' -- src/client && JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew build -q`. The PR then carries the harness, the docs and the fabric-delta notes; P-039 goes back to the owner with the measurements.

| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |
|---|---|---|---|---|
| portalgun-view-1 | Client gametest harness and the fixed scene (ANALYSIS §4 D3, D4.1) | `build.gradle`, `src/gametest/resources/fabric.mod.json`, `PortalViewClientTest` | internal | in `proto.md` |
| portalgun-view-2 | Capture A drawn on the portal; G1, G2 (§4 D4.2) | `PortalView`, `PortalViewFrameMixin`, `good-old-times.client.mixins.json`, `PortalRenderer`, `PortalGunClient`, `PortalViewClientTest` | internal | in `proto.md` |
| portalgun-view-3 | G3, G4, G5 and capture B (§4 D4.2, go/no-go) | `PortalView`, `PortalViewTargetMixin`, `PortalViewClientTest` | internal | in `proto.md` |
| portalgun-view-4 | Measurements and findings written down (§4 D4.3) | `docs/design/portal-gun-visao.md`, `docs/fabric-delta/26.4.md` | internal | in `proto.md` |
| — | **GATE: owner's go/no-go (above)** | — | — | — |
| portalgun-view-5 | Behaviour spec of the view (§1) | `docs/modpack/portal-gun-visao.md`, `docs/modpack/portal-gun.md` | internal | in `rules.md` |
| portalgun-view-6 | Camera of the capture (§1, §4 D5) | `PortalViewGeometry`, `PortalViewGeometryTest` | internal | in `rules.md` |
| portalgun-view-7 | Who is redrawn, image size, ellipse and cell UV (§1, D4) | `PortalViewGeometry`, `PortalViewGeometryTest` | internal | in `rules.md` |
| portalgun-view-8 | Redraw schedule and view state (§1, §4 vocabulary) | `PortalViewSchedule`, `PortalViewScheduleTest` | internal | in `rules.md` |
| portalgun-view-9 | Index, per-portal images and their lifecycle (§4 D2, risks) | `PortalView` | internal | in `view.md` |
| portalgun-view-10 | Capture by the rules: camera, field of view, schedule (§4 D5) | `PortalView`, `PortalViewFrameMixin`, `PortalGunZoom` | internal | in `view.md` |
| portalgun-view-11 | Portal drawn in its three states (§4 D5, D4) | `PortalRenderer` | internal | in `view.md` |
| portalgun-view-12 | Client test of the cases (§4 D5, Q1) | `PortalViewClientTest` | internal | in `view.md` |
| portalgun-view-13 | Docs of the delivered view | `docs/modpack/portal-gun-visao.md`, `docs/design/portal-gun-visao.md`, `docs/fabric-delta/26.4.md` | internal | in `view.md` |

The Acceptance commands are in the lane files (one per item, under its heading); `acceptance.py <lane>.md <worktree>` runs them. Run at 19659eb7 on 2026-12-15: see § Acceptance at the tip.

| Wave | Lane | Items | Port | Files (lines) |
|---|---|---|---|---|
| W0 | proto (structural) | 1–4 | — | 11: `build.gradle` (110), gametest `fabric.mod.json` (64), `PortalRenderer.java` (220), `PortalGunClient.java` (33), client mixins json (11), 4 new sources, 2 docs. Estimate ~4 items × 2,4 min + first client runs (~1 min each) |
| — | GATE | — | — | owner |
| W1 | rules (structural) | 5–8 | — | 6: `portal-gun.md` (135), 5 new (1 doc, 2 pure classes, 2 tests) |
| W2 | view (structural) | 9–13 | — | 10: `PortalView.java`, `PortalViewFrameMixin.java`, `PortalRenderer.java` (220+), `PortalGunZoom.java` (89), `PortalViewClientTest.java`, `PortalViewTargetMixin.java`, client mixins json, 3 docs |

One lane per wave: the three are in series (prototype → rules → the code that uses both), so no two lanes share a wave.

## Shared with portalgun-devices (execution 32, planned in parallel; whichever integrates second merges `master` first)
- `src/client/java/com/goodoldtimes/client/portalgun/PortalGunClient.java`: ten of its lanes append registration lines; here one line (`PortalView.register()`), appended after the existing ones.
- `src/gametest/resources/fabric.mod.json`: its lane `names` appends classes to the `fabric-gametest` list; here a new key `fabric-client-gametest`. `src/test/java/com/goodoldtimes/EntryPointsTest.java` (its lanes edit it) reads only the `fabric-gametest` list: not touched here, stays green (measured).
- `docs/modpack/portal-gun.md`: its lanes `base` and `rules-portal` edit it; here only line 135 (§ Adiado, the execution 33 bullet).
- `docs/fabric-delta/26.4.md`: four of its lanes append sections; here new sections appended at the end.
- `src/test/java/com/goodoldtimes/client/portalgun/` (new folder in both): different files (`BeamGeometryTest`, `DeviceScreenGeometryTest`, `PedestalGeometryTest`, `TurretGeometryTest` there; `PortalViewGeometryTest`, `PortalViewScheduleTest` here).
- Not shared: `PortalRenderer.java` (execution 32 only cites it as a neighbour to read), `build.gradle`, the client mixin config, every `src/main` file.
- If execution 32 lands first, the moon-linked cell needs nothing here: it has no linked entry in the index, so its state is `none`.

## Final QA, besides profile § Checks
`JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 DISPLAY=:0 ./gradlew runClientGameTest -q` once at the integration tip (exit 0), and the owner's `runClient`/Windows look at the delivered view.

## Kept from the prototype folder
`proto/keep/` (380 KB): `ViewSmokeClientTest.java`, `PortalViewProbe.java`, `build.gradle.diff`, `gametest-fabric.mod.json.diff`, the trimmed `harness-*.log`, `view-smoke.png`. For the committed copy of the plan only the two `.java` files and the two `.diff` files are worth keeping (5 KB); the logs and the PNG are evidence already summarised in ANALYSIS §4 D3. The 146 MB tree copy was deleted.

## Acceptance at the tip
`acceptance.py` on `proto.md`, `rules.md` and `view.md` at 19659eb7 (the clone), 2026-12-15: 13 red, 0 green, none a refactor. `plan_lint.sh`: `PLAN LINT OK: 3 lane(s) in 3 wave(s)`. Items 1–3 and 9–12 run the client (`DISPLAY=:0`, about a minute each): if the lane's worktree guard refuses the `DISPLAY=:0`/`JAVA_HOME=…` prefix, the developer says so on the board and the orchestrator runs the command (Acceptance clone only).
