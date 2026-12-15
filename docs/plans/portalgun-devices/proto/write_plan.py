#!/usr/bin/env python3
"""Writes PLAN.md and the lane files of portalgun-devices from w1.py, w1r.py, w2.py, w2b.py, w3.py.
Run: python3 -I .impl/portalgun-devices/proto/write_plan.py (from anywhere). A scope granted later is edited in the
lane file; this script is then not rerun."""
import os, subprocess, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pl import *
import w1, w1r, w2, w2b, w3

SLUG = "portalgun-devices"
LANES = w1.LANES + w1r.LANES + w2.LANES + w2b.LANES + w3.LANES
tracked = set(subprocess.run(["git", "-C", ROOT, "ls-files"], capture_output=True, text=True, check=True).stdout.split("\n"))

def size(path):
    if path.endswith("/") or "*" in path:
        return None
    if path in tracked:
        with open(os.path.join(ROOT, path), "rb") as f:
            return sum(1 for _ in f)
    return -1

errors = []
n = 0
for lane in LANES:
    for item in lane["items"]:
        n += 1
        item["id"] = "%s-%d" % (SLUG, n)
    if not 3 <= len(lane["items"]) <= 5:
        errors.append("%s: %d items" % (lane["name"], len(lane["items"])))
    source = [p for p, _ in lane["owns"] if not p.endswith("/") and not p.endswith(".png") and "*" not in p]
    if len(source) > 12:
        errors.append("%s: %d source files" % (lane["name"], len(source)))
    for p, _ in lane["owns"] + lane["may"]:
        if "*" in p:
            folder = p.rsplit("/", 1)[0].replace("/turret", "").replace("/music", "") + "/"
            if not any(t.startswith(folder) for t in tracked):
                errors.append("%s: glob %s under no tracked folder" % (lane["name"], p))
        elif p.endswith("/"):
            if not any(t.startswith(p) for t in tracked) and "jukebox_song" not in p:
                errors.append("%s: folder %s has no tracked file" % (lane["name"], p))
        elif size(p) == -1:
            folder = p.rsplit("/", 1)[0] + "/"
            parent = folder.rstrip("/").rsplit("/", 1)[0] + "/"
            if not any(t.startswith(folder) for t in tracked) and not (folder.endswith("client/portalgun/") and any(t.startswith(parent) for t in tracked)):
                errors.append("%s: new file %s in a folder with no tracked neighbour" % (lane["name"], p))
for wave in (1, 2, 3):
    seen = {}
    for lane in [l for l in LANES if l["wave"] == wave]:
        for p, _ in lane["owns"] + lane["may"]:
            for q, other in seen.items():
                if other != lane["name"] and (p == q or (q.endswith("/") and p.startswith(q)) or (p.endswith("/") and q.startswith(p))):
                    errors.append("W%d overlap: %s (%s) and %s (%s)" % (wave, p, lane["name"], q, other))
            seen.setdefault(p, lane["name"])
if errors:
    print("\n".join(errors)); sys.exit(1)

first = {}
for lane in LANES:
    for p, _ in lane["owns"]:
        first.setdefault(p, lane["wave"])

def owned(lane):
    parts, lines, count = [], 0, 0
    for p, note in lane["owns"]:
        s = size(p)
        if s is None:
            tag = note or ("new files" if "*" in p else "folder")
        elif s == -1:
            tag = ("new" if first[p] == lane["wave"] else "created in W%d" % first[p]) + (", " + note if note else "")
            count += 1
        else:
            tag = str(s) + (", " + note if note else "")
            lines += s; count += 1
        parts.append("`%s` (%s)" % (p, tag))
    return " ".join(parts), lines, count

for lane in LANES:
    owns, lines, count = owned(lane)
    lane["lines"], lane["count"] = lines, count
    may = " ".join("`%s` (%s)" % (p, w) for p, w in lane["may"]) or "—"
    out = ["# %s · %s · wave W%d · port — · %d items · %d files (~%d existing lines)" % (lane["name"], SLUG, lane["wave"], len(lane["items"]), count, lines),
        "Kind: " + lane["kind"], "Context: " + lane["context"], "Owns: " + owns, "May touch the minimum of: " + may,
        "Union: " + " ".join("`%s`" % u for u in lane["union"]) + (" (the id table: append only, rows and sentences inside this lane's own section)" if IDS in lane["union"] else ""),
        "Pair: " + lane["pair"], ""]
    for item in lane["items"]:
        out += ["## %s · %s · %s" % (item["id"], item["title"], item["type"]), item["text"], "Acceptance: `%s`." % item["acc"], ""]
    with open(os.path.join(IMPL, lane["name"] + ".md"), "w", encoding="utf-8") as f:
        f.write("\n".join(out))

total = sum(len(l["items"]) for l in LANES)
def sound_rows():
    rows = ["| Event (`portalgun.` +) | Files | Volume | Subtitle (en / pt) |", "|---|---|---|---|"]
    for name, files, vol, en, pt in w1.EFFECTS + w1.TURRET_SFX:
        rows.append("| `%s` | %s | %s | %s / %s |" % (name, files, vol, en, pt))
    rows.append("| `pellet_hum_1` … `pellet_hum_17` | `heploop/energy_sing_<n>_loop` | 0.3 | Energy Pellet hums / Esfera de Energia zumbe |")
    rows.append("| `radio_1` … `radio_22` | `radioloop/radioloop<n>a.wav`, converted to Ogg | 0.4 | Radio plays / Rádio toca |")
    for name, prefix, count in w1.VOICES:
        rows.append("| `%s` | `turret/%s*` (%d) | 0.4 | Turret speaks / Torreta fala |" % (name, prefix, count))
    rows.append("| `turret_serenade` | streaming `turret_wife_serenade.ogg`, saved as `music/turret_song.ogg` (98.77 s) | as a record | Turrets sing / Torretas cantam |")
    rows.append("| `disc_closing_song`, `disc_radio_tune`, `disc_second_closing_song` | streaming `stillalive.ogg`, `radioloop.ogg`, `wantyougone.ogg`, saved as `music/closing_song.ogg`, `radio_tune.ogg`, `second_closing_song.ogg` (176.48 s, 22.0 s, 141.51 s) | jukebox | none, like the game's discs |")
    return "\n".join(rows)

plan = []
plan.append("# Portal Gun 1.2.5v1, part 2 of 3: devices and the moon portal (%s) · 2026-12-15" % SLUG)
plan.append("Request: \"Planejar (só o plano, sem código agora) a execução 32 `portalgun-devices` do docs/PLANO-MESTRE.md: Portal Gun parte 2 de 3, blocos e entidades associados e o portal lunar (o disparo na lua, cujo par suga blocos e criaturas). Pendência: pending/P-038-portal-gun-blocos-e-entidades.md.\" "
    "Enriched: everything of the original mod that is not the gun, the two portals or the view through them: the grab key and the grabbed block, the moon portal and its suction, the portal spawner, the gun pedestal, the fall boots, the dissolving field, the launch plate, the signal indicator, the checkpoint, the three test cubes with their vent, the radio and three music discs, the energy pellet with its launcher and catcher, the heat beam with its emitter, receiver and sensor, and the three turrets with their bullet: 7 entity types, 11 blocks, 5 block entity types, 26 items, 9 payloads, 3 screens, 90 sound events. Pure rules first (JUnit without the game), then each device's server side, then what the devices do to each other, the portal crossings and the drawing. Names and look are ours; every sound is the original file. Planned on `master` 19659eb7 with no integration branch: union files are described in words; if `master` moved, the orchestrator sends `REFRESH`. Analysis: ANALYSIS.md. API sheet: api.md (written by `proto/write_api.sh`).")
plan.append("Decisions:\n"
    "- D1 (owner, 2026-12-14): the pack's option values are literal: `GRAB_ENTITY_MODE = 0` and the block whitelist on and empty, so in play the grab key only catches a block already flying to a moon portal; the whole grab rule is written and tested behind the two constants (JUnit with other values, and gametests through a never-saved test override).\n"
    "- D2 (owner, 2026-12-14): every original sound is copied: effects, turret voice lines, the radio loop, the singing turrets' song and the three disc tracks. Explicit owner decision; it replaces the line of `pending/P-038` that the disc audio would not be reproduced. Names of devices and discs stay ours; no artist or title of the original is shown.\n"
    "- D3 (owner, 2026-12-14): one execution, three waves, one PR.\n"
    "- Earlier (owner): names, characters, logos and look of the third-party game are not reproduced; behaviour 1:1 with the pack's version and option values.\n"
    "- Planner's, owner may review (they go to a decisions pending at close, like P-064): grab motion on the server tick with factor 0.5; `self` on a spawner = the placing player's pair; signal indicator without block entity; checkpoint snapshot in memory and made of named parts (position, inventory, health, food, experience, effects) instead of the raw player data, 'restore devices' always available; the beam receiver's timeout is saved; launch plate animation as a block state; cubes and radio drawn through their item models; turret as a `Mob` of health 1, pedestal and radio as plain entities; ids `test_radio`, `test_checkpoint`, `test_turret` (rule 2 of the id table); disc ids `music_disc_closing_song`, `music_disc_radio_tune`, `music_disc_second_closing_song` with comparator outputs 1, 2, 3; moon aim from the `SUN_ANGLE` attribute; the zoom key drops a held thing through a `portal_holding` state sent to the client; pack-unreachable branches not written (field destroying items and creatures, beam damage, key lock on the plate); `dinosaur_fizzle*` and `turret_collide*` sounds not imported; not drawn: the pellet's scorch marks, the receiver's spinning lens, the gun's half recoil in the field.\n"
    "- Not in this plan: the view through portals (execution 33); EMC rows (the `ee2-transmutation` run is not merged); the closing docs of profile § Closing docs: rows 32 of `docs/PLANO-MESTRE.md` and of `docs/OBJETIVO.md`, `docs/GLOSSARIO.md` (protected: the new terms are grab, grabbed block, moon portal, spawner, pedestal, dissolving field, launch plate, checkpoint, test cube, vent, pellet, heat beam, turret), the corrections of `pending/P-038` listed in ANALYSIS section 5, a visual-conference pending like P-063 and a decisions pending like P-064. When `storage-music` runs it copies two of the same audio files for the music box; the two runs share no file.")
plan.append("Size: large: %d lanes in 3 waves, %d items (roadmap estimate: 7 lanes / 35; the analysis said about 11 / 50). The count grew for two measured reasons: the profile's ceiling of 12 files a lane splits the 25 empty area classes and their wiring into four mechanical lanes, and each of the seven areas needs a server lane (W2) and a client or cross-device lane (W3), since a device can only cite another once that one is merged. Lanes of at most 5 items and 12 source files (generated PNG files and whole folders are not counted). `docs/modpack/ids.md` is owned by lane `base` in W1 and treated as a union file in W2 and W3 (each lane appends rows and sentences inside its own `### Portal Gun: <área>` section). At most three lanes run at once; the others of the wave wait for a slot. Owner option, if the size is a concern: the PR can be cut after W2 (every device works alone) and W3 run as a second execution; the plan does not change." % (len(LANES), total))
plan.append("Assumptions the plan verifies by test (a failure is a QUESTION, not a workaround): `SUN_ANGLE` reads 180 at the midnight marker, so the moon rule's fraction is the original's (moon); a gametest class without tests loads (names); a client receives a payload type it has no receiver for without failing, between W2 and W3 (spawner, fixtures); the fresh death drops can be told from other items (checkpoint); 20 generic damage on a player at health 1 kills through armour as the original's did (moon, pellet); the open sky above a gametest structure lets a 300-block ray pass (moon). Not measurable before the code exists, for the owner's visual check at close: the look of every device, the three screens at the smallest window, that the moon still crosses the sky where the aim rule expects it.")
plan.append("Regeneration: PLAN.md and the lane files are written by `proto/write_plan.py`; a scope granted later is edited in the lane file and the script is never rerun.")
plan.append("")
plan.append("## Names\nEvery name is in lane `names` (items %s-5 and %s-6: %d names and %d screen, chat and key texts, both languages) and every subtitle in the table below; no `c:` tag is created (the one new tag, `good-old-times:portal_support_below`, is not shown to the player)." % (SLUG, SLUG, len(w1.NAMES), len(w1.TEXTS)))
plan.append("")
plan.append("## Sounds\nImported by lane `sounds` from `.reference/ftb-retro/original/mods/portalgun/resources/` (D2). Constants in `PortalGunSounds` are the upper-case event names.\n" + sound_rows())
plan.append("")
plan.append("| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |\n|---|---|---|---|---|")
for lane in LANES:
    for item in lane["items"]:
        plan.append("| %s | %s | %s | %s | in `%s.md` |" % (item["id"], item["title"], item["files"], item["type"], lane["name"]))
plan.append("")
plan.append("The Acceptance commands are in the lane files (one per item, under its heading); `acceptance.py <lane>.md <worktree>` runs them. All %d were run at `master` 19659eb7 on 2026-12-15: every one exits non-zero (red), none is a refactor; `plan_lint.sh` answers `PLAN LINT OK: 22 lane(s) in 3 wave(s)`. Items that change part-1 behaviour (%s-17, -18, -31, -33, -34, -62, -65, -66) keep every existing test of `PortalGunGameTests` and of the rule tests green: their Acceptance runs the whole gametest suite." % (total, SLUG))
plan.append("")
plan.append("| Wave | Lane | Items | Port | Files (lines) | Kind | Estimate |\n|---|---|---|---|---|---|---|")
for lane in LANES:
    ids = [i["id"].rsplit("-", 1)[1] for i in lane["items"]]
    plan.append("| W%d | %s | %s-%s…%s | — | %d (%d) | %s | %s |" % (lane["wave"], lane["name"], SLUG, ids[0], ids[-1], lane["count"], lane["lines"], lane["kind"], lane["est"]))
plan.append("")
plan.append("Dependencies: W1 has no inner dependency (four mechanical lanes on sonnet, three rule lanes). W2: every lane needs `base`, `names`, `art`, `sounds` and its rule lane (`grab`, `spawner` <- `rules-portal`; `gear`, `fixtures`, `cubes` <- `rules-devices`; `pellet`, `beam`, `turrets` <- `rules-energy`); `fixtures` calls `PortalNetwork.closeColour` of `rules-portal`. W3: `moon` <- `grab`, `spawner`, `gear`, `fixtures`; `links` <- `grab`, `gear`, `fixtures`, `cubes`, `pellet`, `turrets`; `checkpoint` <- `spawner` (network snapshot), `fixtures` (the area's files, `FixturePayloads`), and the five device entity types; `screens` <- `spawner`, `fixtures`; `models` <- `gear`, `cubes`, `pellet`; `beam2` <- `beam`, `cubes`, `pellet`, `turrets`; `turret-client` <- `turrets`. Part-1 files change in every wave, one owner per wave: `PortalNetwork.java` (rules-portal, spawner, moon), `PortalBlockEntity.java` (spawner, moon), `PortalGunActions.java` (grab, moon), `PortalProjectileEntity.java` (rules-portal, moon), `PortalGunGameTests.java` (rules-portal, spawner, links), `PortalGunClient.java` (sounds, grab, screens), `PortalGunZoom.java` (grab, moon).")
with open(os.path.join(IMPL, "PLAN.md"), "w", encoding="utf-8") as f:
    f.write("\n".join(plan) + "\n")
print("lanes", len(LANES), "items", total)
for lane in LANES:
    print("W%d %-14s %d items %2d files %5d lines %s" % (lane["wave"], lane["name"], len(lane["items"]), lane["count"], lane["lines"], lane["est"]))
