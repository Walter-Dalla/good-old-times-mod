"""Writes PLAN.md, the lane files and BOARD.md of the logistics plan. Run: python3 -I write_plan.py (from this folder).
A scope granted later is edited in the lane file; this script is then never rerun."""
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from plan_common import *  # noqa: E402
import plan_w1  # noqa: E402
import plan_w2  # noqa: E402

LANES = plan_w1.LANES + plan_w2.LANES
OUT = Path(IMPL)
REPO = Path(ROOT)
tracked = set(subprocess.run(["git", "-C", ROOT, "ls-files"], capture_output=True, text=True, check=True).stdout.split("\n"))


def lines(path):
    return len((REPO / path).read_text(errors="replace").split("\n")) - 1


problems = []
created = {}
n = 0
rows = []
waves = []
for lane in LANES:
    first = n + 1
    existing = 0
    owns = []
    for path, new in lane["owns"]:
        if new and path in tracked:
            problems.append("%s: %s marked new but tracked" % (lane["name"], path))
        born = created.get(path)
        if not new and path not in tracked and (born is None or born >= lane["wave"]):
            problems.append("%s: %s not tracked and not created by an earlier wave" % (lane["name"], path))
        if new:
            created[path] = lane["wave"]
            owns.append("`%s` (new)" % path)
        elif path not in tracked:
            owns.append("`%s` (created in W%d)" % (path, born or 0))
        else:
            size = lines(path)
            existing += size
            owns.append("`%s` (%d)" % (path, size))
    for glob in lane.get("globs", []):
        owns.append("`%s`" % glob)
    head = ["# %s · logistics · wave W%d · port — · %d items · %d files (~%d lines today)" % (
        lane["name"], lane["wave"], len(lane["items"]), len(lane["owns"]), existing),
        "Kind: " + lane["kind"],
        "Context: " + lane["context"],
        RUN, RULES,
        "Reference (read-only spec, absolute): " + ", ".join(["`%s%s`" % (REF, r) for r in lane["refs"]] + ["`%s`" % r.split(" (")[0] + (" (" + r.split(" (", 1)[1] if " (" in r else "") for r in lane.get("extra_refs", [])]) + ".",
        POINTERS,
        "Owns: " + " ".join(owns),
        "May touch the minimum of: " + lane["may"],
        "Union: " + " ".join("`%s`" % u for u in UNION),
        "Pair: " + lane["pair"], ""]
    body = []
    for item in lane["items"]:
        n += 1
        ident = "logistics-%d" % n
        if "`" in item["acc"] or "|" in item["acc"]:
            problems.append("%s: backtick or pipe in acceptance" % ident)
        if "|" in item["files"] or "|" in item["title"]:
            problems.append("%s: pipe in title or files" % ident)
        body.append("## %s · %s · %s" % (ident, item["title"], item["type"]))
        body.append("%s Acceptance: `%s`." % (item["text"], item["acc"]))
        body.append("")
        rows.append("| %s | %s (%s) | %s | %s | `%s` |" % (ident, item["title"], lane["name"], item["files"], item["type"], item["acc"]))
    (OUT / (lane["name"] + ".md")).write_text("\n".join(head + body))
    waves.append("| W%d | %s (%s) | %d–%d (%d) | — | %d (%d) |" % (
        lane["wave"], lane["name"], lane["kind"], first, n, len(lane["items"]), len(lane["owns"]), existing))
    if not 3 <= len(lane["items"]) <= 5 or len(lane["owns"]) > 12:
        problems.append("%s: %d items, %d files" % (lane["name"], len(lane["items"]), len(lane["owns"])))

HEAD = [
    "# Logistics Pipes 0.2.5B, whole (logistics, execution 14+15) · 2026-12-14",
    "Request: plan (no code now) execution 14+15 `logistics` of `docs/PLANO-MESTRE.md`: Logistics Pipes 0.2.5B whole (`pending/P-006-logistics-pipes.md`, `pending/P-026-logistics-pipes-chassis-e-modulos.md`), to be executed later by `/wh:implementation`. Enriched: 13 item pipes on top of BuildCraft's (basic, request, provider, crafting, satellite, supplier, builder supplier, liquid supplier, chassis Mk1 to Mk5), 2 tools, 9 module items, 1 gate trigger and 1 gate action, 38 recipes, 10 menus and 3 screens without a menu. BuildCraft's item-pipe core is opened first (an 18th pipe kind outside its own lists, a routing hook, private data on a travelling item saved with it, an arrival hook, gate statements of the gate's own pipe) without changing what the 17 pipes do. Rules in pure Java first (network search, route table, sink choice, requests and crafting, ghost slots, supplier, chassis and modules), then the game side wave by wave; original sprites cut by the sprite tool; every text has its lang key from wave 1. Analysis: ANALYSIS.md. The plan was written on `master` 19659eb7 as pre-planning: a later `/wh:implementation` checks it with `plan_state.sh check` and sends a REFRESH for what moved.",
    "Decisions: owner, 2026-12-14: (Q1) the destination of an item in flight is saved, as an optional sub-tag of the saved pipe item, plain BuildCraft pipes included; (Q2) same item = same item and same components, ignoring only wear; (Q3) the ids of the list at the end of ANALYSIS.md. Enricher (owner may review): one execution in six waves; network state per dimension, server side; ties between equal-cost routers by join order; inventories and tanks through Fabric's transfer lookups, slot order = storage order; a stripes pipe turns into a logistics pipe as in the original; routed arms and route display drawn by the block-entity renderer, not by block-state properties (six more booleans would give 4096 states per block); chassis orientation is the existing `TARGET` property; one block-entity class with a logic per kind; the order screen closes on Esc and the inventory key only (the original closed on any key); order counts clamped to 1 .. 9999; the order list sorted by registry id; one item per module kind instead of one item with sub-types; not recreated: the liquid-supplier module (no item in the original), the debug recipes, three dead classes, teleport pipes, the remote orderer's hidden tooltip.",
    "Size: large: %d lanes in 6 waves, %d items (roadmap estimate: about 12 lanes / 60). Lanes of at most 5 items and 12 source files (profile). Lane `assets` owns texture folders by glob (41 images): its limit is read on its 10 source files. `src/gametest/resources/fabric.mod.json` and `docs/modpack/ids.md` are treated as union files in this plan (each lane only appends: rows inside `### Logistics Pipes`, created empty by lane `base`), as the redpower-world plan did; they are on the `Union:` line of every lane. A wave has more lanes than the three parallel slots: the orchestrator runs them as slots free up." % (len(LANES), n),
    "Assumptions the plan verifies by test (a failure is a QUESTION, not a workaround): `tools/cut-sprites.py` copies a 255 x 255 image whole (assets); a block entity renderer can keep drawing while its block is off screen (basic); a ghost count above a stack's maximum can be synced beside the display stack (kit); `ItemStorage.SIDED` of the game's chests and furnaces answers slots in slot order (kit); BuildCraft keeps no closed list of statement ids that the two new ones break (supply).",
    "Not measurable before the code exists: the cost of 13 searches every 20 ticks in a large base, the look of the routed arms and of the route display, the pt_br label widths on the menu screens: at close, a pending for the owner's visual check with `runClient`.",
    "Close (orchestrator, with the PR): row 14+15 of `docs/PLANO-MESTRE.md` to `feita` with a History line, the Logistics Pipes row of `docs/OBJETIVO.md`, `pending/P-006` and `pending/P-026` closed, `docs/plans/logistics/` deleted if it was committed.",
    "Regeneration: PLAN.md and the lane files are written by `proto/write_plan.py` (with `plan_common.py`, `plan_w1.py`, `plan_w2.py`); `api.md` by `proto/write_api.sh`. A scope granted later is edited in the lane file and the scripts are never rerun.",
    "",
    "| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |",
    "|---|---|---|---|---|"]
TAIL = ["", "| Wave | Lane | Items | Port | Files (lines) |", "|---|---|---|---|---|"]
(OUT / "PLAN.md").write_text("\n".join(HEAD + rows + TAIL + waves) + "\n")
board = OUT / "BOARD.md"
if not board.exists():
    board.write_text("")
print("lanes", len(LANES), "items", n)
for problem in problems:
    print("PROBLEM", problem)
