#!/usr/bin/env python3
"""Writes PLAN.md and the lane files of portalgun-core. Rerun only before the run starts:
a scope granted later is edited in the lane file itself."""
import subprocess
from pathlib import Path

ROOT = Path("/home/walter/good-old-times")
IMPL = ROOT / ".impl/portalgun-core"
SLUG = "portalgun-core"
G = "JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew"
COMPILE = f"{G} compileJava compileClientJava -q"
DATAGEN = f'{G} runDatagen -q >/dev/null && test -z "$(git status --porcelain src/main/generated)"'
SRC = "src/main/java/com/goodoldtimes/portalgun"
RULE = SRC + "/rule"
TST = "src/test/java/com/goodoldtimes/portalgun"
CLI = "src/client/java/com/goodoldtimes/client/portalgun"
GT = "src/gametest/java/com/goodoldtimes/gametest/PortalGunGameTests.java"
DATA = "src/client/java/com/goodoldtimes/client/datagen/PortalGunData.java"
ASSETS = "src/main/resources/assets/good-old-times"
LANG = ASSETS + "/lang"
REF = "/home/walter/good-old-times/.reference/ftb-retro/decompiled-named/portalgun"
SND = "/home/walter/good-old-times/.reference/ftb-retro/original/mods/portalgun/resources/sound/portalgun"
API = "/home/walter/good-old-times/.impl/portalgun-core/api.md"
UNION = f"`{ASSETS}/lang/*.json` `src/main/resources/fabric.mod.json` `src/main/generated/**`"


def unit(test_path, cls):
    return f'test -f {test_path} && {G} compileJava compileClientJava test --tests "{cls}" -q'


def gametest(*methods):
    greps = " && ".join(f"grep -q 'void {m}(' {GT}" for m in methods)
    return f"{greps} && {G} compileJava compileClientJava runGameTest -q"


RUN = ("Run: execution 31 of `docs/PLANO-MESTRE.md`, Portal Gun 1.2.5v1 part 1 of 3: the gun, the projectile, the two linked portals, travel "
       "that keeps the movement, the portal surface as an animated plane. Mechanics 1:1 with the original; names and look are the project's own "
       "(textures drawn by code); the sounds are the original files (owner, 2026-12-13). Displayed name \"Portal Gun\" / \"Arma de Portais\". "
       "Not in this run: grab key and grabbed block, pedestal, portal spawner, boots, fizzler, moon portal (run 32); the view through the portal (run 33).")
RULES = ("Rules of the repo: behaviour is read from the reference (absolute paths below, read-only, never copied or quoted at length: describe "
         "it in your own words in the spec doc before the test); expected numbers of a ported rule are stepped in jshell "
         "(`$HOME/.jdks/jdk-25.0.5.1+2/bin/jshell -q <file.jsh>` from the scratchpad) from the reference statements, never worked out by hand; "
         "a class under `rule/` imports no Minecraft class; ids are contract and never renamed; blocks through `CoreBlocks.register`, items "
         "through `CoreItems.register`; every Minecraft or Fabric call is checked in `" + API + "` first, then "
         "`/home/walter/good-old-times/scripts/mc-api.sh show <Class> <regex>`; an API difference you find goes in `docs/fabric-delta/26.4.md` "
         "in the same commit. A comment in code never carries an item id or a section sign. A test that fails against an assumption this file "
         "marks [inferred] is a QUESTION, not a workaround.")
VOCAB = ("Vocabulary (fixed for the whole run): channel `PortalChannel` = `DEF`, `COOP_A`, `COOP_B`, `SELF` (the original's owner names `def`, "
         "`coopA`, `coopB`, `self` = gun damage 0, 1, 2, 3); colour `PortalColour` = `BLUE` (the original's 1), `ORANGE` (2); single = a gun "
         "that fires one colour only (the original's damage 4), `GunRule.Single` = `NONE`, `BLUE`, `ORANGE`; `PortalPlane(set, type, top)`: "
         "set 0 = portal on a ceiling (hit face down), 1 = on a floor (hit face up), 2 = on a wall; type 1 / 2 / 3 / 4 = wall portal facing "
         "+z / -x / -z / +x (hit side 3 / 4 / 2 / 5), and on floor and ceiling the long axis taken from the projectile's yaw; top = which of "
         "the two cells of one portal, the non-top cell owns the link. Faces are numbered as in 1.2.5 and as `Direction.get3DDataValue()` "
         "today: 0 down, 1 up, 2 north (-z), 3 south (+z), 4 west (-x), 5 east (+x). `ChannelKey(channel, player)`: `player` is the player's "
         "name for `SELF` and empty for the other three (those are one pair per dimension shared by every player).")

LANES = []


def lane(name, wave, kind, context, owns, may, union, pair, items, extra=None):
    LANES.append(dict(name=name, wave=wave, kind=kind, context=context, owns=owns, may=may, union=union, pair=pair, items=items,
                      extra=extra or []))


# ---------------------------------------------------------------- W1 rgun
lane("rgun", 1, "structural",
     "The shared vocabulary and the pure rules of the gun, the projectile and the spark, with the first spec doc. Every later lane codes "
     "against the names fixed here.",
     [f"{RULE}/PortalChannel.java", f"{RULE}/PortalColour.java", f"{RULE}/PortalPlane.java", f"{RULE}/ColourRule.java",
      f"{TST}/rule/ColourRuleTest.java", "docs/modpack/portal-gun.md", f"{RULE}/GunRule.java", f"{TST}/rule/GunRuleTest.java",
      f"{RULE}/ProjectileRule.java", f"{TST}/rule/ProjectileRuleTest.java", f"{RULE}/SparkRule.java", f"{TST}/rule/SparkRuleTest.java"],
     "`docs/PLANO-MESTRE.md` (edit: the text of run 32 in the section of what each run covers gains the moon portal, and one new row at the "
     "end of the history table; the status columns stay as they are)",
     "—", "—",
     [
         ("Vocabulary, colours and the spec of the gun", "contract",
          [f"{RULE}/PortalChannel.java", f"{RULE}/PortalColour.java", f"{RULE}/PortalPlane.java", f"{RULE}/ColourRule.java",
           "docs/modpack/portal-gun.md"],
          f"Write `docs/modpack/portal-gun.md` (Portuguese, own words, like `docs/modpack/compact-solars.md`) with the headings "
          f"`## Arma`, `## Receitas`, `## Controles`, `## Projétil`, `## Cores`, `## Sons`, `## Zoom`, `## Mira`, `## Desvios`, `## Adiado`, "
          f"from `{REF}/mod_PortalGun.java` (registration :255-300, client loop :471-808, owner name :1436-1438, colours :1597-1658, "
          f"crosshair :1400-1434 and :2261-2315), `{REF}/Portal_ItemPortalGunBlue.java`, `{REF}/Portal_ItemPortalGunOrange.java`, "
          f"`{REF}/Portal_EntityPortalBall.java` (:53-78, :494-609) and `{REF}/Portal_EntityPortalFX.java`. `## Sons` lists the ten events "
          "and when each plays (table below). `## Desvios` records: one item id with three components instead of two ids x five damage "
          "values; fire, orange and zoom read the game's attack, use and pick-block keys, reset is an own key (default R); in multiplayer "
          "`DEF`, `COOP_A`, `COOP_B` are shared per dimension and `SELF` is per player; pack config is fixed behaviour "
          "(`canShootPortalsThroughGlass = 0`, `portalWhitelist = 0`, `autoMergeGuns = 1`, `equipPortalGunSound = 1`, `dungeonLoot = 0`, "
          "`customBaconGunColour = 0`). `## Adiado` names runs 32 (grab, pedestal, spawner, boots, fizzler, moon portal) and 33 (view). "
          "Vocabulary classes: `enum PortalChannel { DEF, COOP_A, COOP_B, SELF }` with `serialName()` (`def`, `coop_a`, `coop_b`, `self`); "
          "`enum PortalColour { BLUE, ORANGE }` with `other()`, `serialName()` (`blue`, `orange`) and `bit()` (1, 2); "
          "`record PortalPlane(int set, int type, boolean top)` with `CEILING = 0`, `FLOOR = 1`, `WALL = 2`. "
          "`ColourRule`: `static int rgb(PortalChannel, PortalColour, String playerName)` = the table DEF `0x0582FF` / `0xFFB006`, COOP_A "
          "`0x53A6D0` / `0x3E03D1`, COOP_B `0xF9D660` / `0x801614`, SELF derived from the player's name as :1617-1657 does from the session "
          "name (jshell gives the expected pair for two sample names, one whose hash in hex is shorter than six digits); "
          "`static int hudRgb(PortalChannel, GunRule.Single, boolean right, String playerName)` (:2268-2283: `0x65B7FF` left and `0xF9BB54` "
          "right for `DEF`, the right colour on both for a single orange gun, else the channel colours; take `single` as two booleans if "
          "`GunRule` is not written yet and tighten it in the next item); `static int tint(int rgb, float gain)` = each channel x 0.5 x gain, "
          "capped at 255 (the original draws with gain 1.7 for portal and spark, 1.8 for projectile and crosshair). "
          "Also edit `docs/PLANO-MESTRE.md` as the May touch line says, with the words \"portal lunar\" in both places. Sounds table for the "
          "doc: `portalgun.fire_blue` and `portalgun.fire_orange` on each shot (volume 0.3), `portalgun.open_blue` / `open_orange` when the "
          "portal opens (0.3), `portalgun.invalid_surface` when it cannot (0.4), `portalgun.close` when a portal closes (0.15), "
          "`portalgun.enter` and `portalgun.exit` on travel (0.1), `portalgun.equip` when the gun is selected (0.3), `portalgun.reset` on the "
          "reset key (0.3).",
          "test -f docs/modpack/portal-gun.md && grep -q '^## Arma' docs/modpack/portal-gun.md && grep -q '^## Sons' docs/modpack/portal-gun.md "
          "&& grep -q '^## Desvios' docs/modpack/portal-gun.md && grep -q '^## Adiado' docs/modpack/portal-gun.md "
          "&& grep -q 'portal lunar' docs/PLANO-MESTRE.md && " + unit(f"{TST}/rule/ColourRuleTest.java", "com.goodoldtimes.portalgun.rule.ColourRuleTest")),
         ("Gun rule", "internal", [f"{RULE}/GunRule.java"],
          f"`GunRule` (pure) from `{REF}/mod_PortalGun.java`: `enum Single {{ NONE, BLUE, ORANGE }}`; `canFire(Single, PortalColour)` "
          "(:695, :719: a single gun fires only its colour); `canReset(Single)` (:748: not a single gun); `smelted(PortalColour last)` = the "
          "single of the colour last fired (:285-286: the blue item smelts to the blue single, the orange item to the orange one); "
          "`merge(...)` (:509-524): given the inventory as a list of slot kinds, the first single blue and the first single orange found "
          "merge: the lower slot becomes a default gun (`DEF`, `NONE`, last `BLUE`) and the higher one is emptied; nothing happens with "
          "only one kind. Constants named after the pack options: `SHOOT_THROUGH_GLASS = false`, `AUTO_MERGE = true`, `EQUIP_SOUND = true`. "
          "Record the rule in `## Arma` of the spec doc.",
          unit(f"{TST}/rule/GunRuleTest.java", "com.goodoldtimes.portalgun.rule.GunRuleTest")),
         ("Projectile rule", "internal", [f"{RULE}/ProjectileRule.java"],
          f"`ProjectileRule` (pure) from `{REF}/Portal_EntityPortalBall.java`: `SIZE = 0.5`, `SPEED = 5.0` blocks per tick moved as "
          "`STEPS = 5` steps of one block (:77, :502-506); `start(eyeX, eyeY, eyeZ, yaw, pitch)` = the spawn point (0.11 below the eye, "
          "0.16 to the side by the yaw) and the unit direction (:61-67, the player branch only; the other branch is the portal spawner's, "
          "run 32); `yaw(vx, vz)` and `pitch(vx, vy, vz)` as :95-96; `afterPassThrough(hit point, step vector)` = the hit point plus a "
          "quarter of the step (:552), used for iron bars, which the projectile always crosses (:533); glass and panes are ordinary blocks "
          "here (`SHOOT_THROUGH_GLASS` is false). The order inside one step, for the entity of a later lane: block ray first, then the move, "
          "then water (four bubbles, a splash, the end) and lava (the end) (:518-583). Tests: start point and direction for yaw 0 / 90 and "
          "pitch 0 / -45 stepped in jshell with the float trigonometry of the original.",
          unit(f"{TST}/rule/ProjectileRuleTest.java", "com.goodoldtimes.portalgun.rule.ProjectileRuleTest")),
         ("Spark rule", "internal", [f"{RULE}/SparkRule.java"],
          f"`SparkRule` (pure) from `{REF}/Portal_EntityPortalFX.java`, the first constructor only (:12-28; the second belongs to a run 32 "
          "block): `COUNT = 35` per invalid shot; from a `java.util.function.DoubleSupplier` of uniform randoms: start speed "
          "x and z = (r - r) x 0.1, y = (r - r) x 0.75 + 0.1; sprite index = floor(r x 4) (four sprites); lifetime = (int) (12 / (r x 0.8 + "
          "0.2)) ticks; size factor 1.2; `tick` (:82-109): y speed minus gravity 0.06, move, all three speeds x 0.98, dies when the lifetime "
          "ends, on the ground dies with chance one half and x and z x 0.7, dies inside a solid or liquid block; `brightness(base, age, "
          "lifetime)` as :74-80 (the fourth power of age / lifetime blends towards 1). The state is a small mutable or record type of the "
          "rule; collisions come in as booleans (`onGround`, `insideBlock`).",
          unit(f"{TST}/rule/SparkRuleTest.java", "com.goodoldtimes.portalgun.rule.SparkRuleTest")),
     ])

# ---------------------------------------------------------------- W1 assets
SOUNDS_TABLE = ("`portalgun.fire_blue` = `wpn_portal_gun_fire_blue_01`, `_02`, `_03`; `portalgun.fire_orange` = `wpn_portal_gun_fire_red_01`, "
                "`_02`, `_03`; `portalgun.open_blue` = `portal_open_blue_01`; `portalgun.open_orange` = `portal_open_red_01`, `_02`; "
                "`portalgun.invalid_surface` = `portal_invalid_surface_01` to `_04`; `portalgun.close` = `portal_fizzle_01`, `_02`; "
                "`portalgun.enter` = `portal_enter_01` to `_03`; `portalgun.exit` = `portal_exit_01`, `_02`; `portalgun.equip` = "
                "`wpn_portalgun_activation_01`; `portalgun.reset` = `wpn_portal_fizzler_shimmy_01`")
lane("assets", 1, "mechanical",
     "The sound files and data, and every texture of the run. Sounds are the original files, copied by the owner's decision of 2026-12-13 "
     "(as IC2 does, `docs/modpack/README.md`); textures are drawn by code, none is read from the original.",
     [f"{ASSETS}/sounds/portalgun/", f"{ASSETS}/sounds.json", "src/test/java/com/goodoldtimes/ic2/Ic2SoundsDataTest.java",
      f"{TST}/PortalGunSoundsDataTest.java", "tools/textures/portalgun.py", f"{ASSETS}/textures/item/portal_gun_*.png",
      f"{ASSETS}/textures/entity/portalgun/", f"{ASSETS}/textures/particle/", f"{ASSETS}/textures/gui/portalgun/",
      f"{ASSETS}/particles/portal_spark.json"],
     "—", UNION, "—",
     [
         ("Sound files, sound data and subtitles", "contract",
          [f"{ASSETS}/sounds/portalgun/", f"{ASSETS}/sounds.json", "src/test/java/com/goodoldtimes/ic2/Ic2SoundsDataTest.java",
           f"{TST}/PortalGunSoundsDataTest.java"],
          f"Copy 22 `.ogg` files, names unchanged, from `{SND}/` to `{ASSETS}/sounds/portalgun/` (only these; the folder has other files "
          f"for run 32). Append ten events to `{ASSETS}/sounds.json` in the shape of the IC2 entries (`sounds` = "
          f"`good-old-times:portalgun/<file>`, `subtitle` = `subtitles.good-old-times.<event>`): {SOUNDS_TABLE}. Subtitles in both lang "
          "files (key `subtitles.good-old-times.portalgun.<name>`), en_us / pt_br: fire_blue and fire_orange \"Portal Gun fires\" / \"Arma "
          "de Portais dispara\"; open_blue and open_orange \"Portal opens\" / \"Portal se abre\"; invalid_surface \"Portal shot fizzles\" / "
          "\"Disparo de portal se desfaz\"; close \"Portal closes\" / \"Portal se fecha\"; enter \"Something enters a portal\" / \"Algo entra "
          "em um portal\"; exit \"Something leaves a portal\" / \"Algo sai de um portal\"; equip \"Portal Gun powers up\" / \"Arma de Portais "
          "liga\"; reset \"Portals reset\" / \"Portais são apagados\". `Ic2SoundsDataTest.named()` today fails on any entry outside "
          "`good-old-times:ic2/`: make it and the other IC2-only checks skip the events whose key does not start with `ic2.` (the subtitle "
          "check keeps covering every event). New `PortalGunSoundsDataTest` (plain files, no game class, like the IC2 one): the events "
          "starting with `portalgun.` are exactly the ten above with exactly those files; every named file exists; the folder holds "
          "exactly the named files; each subtitle text in both languages equals the text above.",
          f'test -f {TST}/PortalGunSoundsDataTest.java && {G} test --tests "com.goodoldtimes.portalgun.PortalGunSoundsDataTest" '
          f'--tests "com.goodoldtimes.ic2.Ic2SoundsDataTest" -q'),
         ("Item textures of the gun", "internal", ["tools/textures/portalgun.py", f"{ASSETS}/textures/item/portal_gun_*.png"],
          "New module `tools/textures/portalgun.py` (shape of `tools/textures/ic2_laser.py`: functions returning a `Canvas`, listed in "
          "`TEXTURES`). Eight 16 x 16 item textures `item/portal_gun_<channel>_<colour>.png`, channel in `def`, `coop_a`, `coop_b`, `self`, "
          "colour in `blue`, `orange` (the colour last fired): a hand-held emitter of our own design (do not look at the original's "
          "`items.png`, and no logo or shape of the commercial game's device), body tone per channel (def white-grey, coop_a light blue, "
          "coop_b yellow, self pink), a glowing tip in blue `0x0582FF` or orange `0xFFB006`. Run `python3 -I tools/gen-textures.py` to "
          "write them.",
          f"test -f tools/textures/portalgun.py && test -f {ASSETS}/textures/item/portal_gun_def_blue.png "
          f"&& test -f {ASSETS}/textures/item/portal_gun_self_orange.png && python3 -I tools/gen-textures.py --check"),
         ("Portal, projectile, spark and crosshair textures", "internal",
          ["tools/textures/portalgun.py", f"{ASSETS}/textures/entity/portalgun/", f"{ASSETS}/textures/particle/",
           f"{ASSETS}/textures/gui/portalgun/", f"{ASSETS}/particles/portal_spark.json"],
          "In the same module, all in white and greys with alpha (the code tints them with the channel colour): "
          "`entity/portalgun/portal_unlinked.png` 16 x 32 (a closed oval, upper half = the top cell, lower half = the other cell); "
          "`entity/portalgun/portal_linked.png` 16 x 256 = eight frames of 16 x 32 stacked top to bottom (an oval rim with a swirling inside, "
          "the frames loop); `entity/portalgun/portal_outline.png` 16 x 32 (the rim only, for the outline seen through walls); "
          "`entity/portalgun/projectile.png` 16 x 16 (a soft ball); `particle/portal_spark_0.png` to `portal_spark_3.png` 8 x 8; "
          "`gui/portalgun/indicator_left_full.png`, `indicator_left_empty.png`, `indicator_right_full.png`, `indicator_right_empty.png` "
          "32 x 32 (a bracket left or right of the crosshair, filled or only outlined). And the particle definition "
          f"`{ASSETS}/particles/portal_spark.json` = `{{\"textures\": [\"good-old-times:portal_spark_0\", \"good-old-times:portal_spark_1\", "
          "\"good-old-times:portal_spark_2\", \"good-old-times:portal_spark_3\"]}` (the first particle of the repo; the format is the "
          "game's own particle definition, [inferred] until the client lane loads it).",
          f"test -f {ASSETS}/textures/entity/portalgun/portal_linked.png && test -f {ASSETS}/textures/particle/portal_spark_3.png "
          f"&& test -f {ASSETS}/textures/gui/portalgun/indicator_right_empty.png && test -f {ASSETS}/particles/portal_spark.json "
          "&& python3 -I tools/gen-textures.py --check"),
     ])

# ---------------------------------------------------------------- W2 rplace
lane("rplace", 2, "structural",
     "The pure rules of where a portal opens, whether its cells are valid, when it stays, and which portals a new one closes and links to. "
     "In the run: the vocabulary classes of `rule/` (lane rgun).",
     ["docs/modpack/portal-gun-portais.md", f"{RULE}/PlacementRule.java", f"{TST}/rule/PlacementRuleTest.java", f"{RULE}/ChannelKey.java",
      f"{RULE}/LinkRule.java", f"{TST}/rule/LinkRuleTest.java"],
     "—", "—", "—",
     [
         ("Cells of a portal and their spec", "internal", ["docs/modpack/portal-gun-portais.md", f"{RULE}/PlacementRule.java"],
          f"Write `docs/modpack/portal-gun-portais.md` (Portuguese, own words; headings `## Onde abre`, `## Superfície válida`, `## Ligação`, "
          f"`## Quando fecha`, `## Bloco do portal`) from `{REF}/Portal_EntityPortalBall.java:113-492`, `{REF}/Portal_BlockPortal.java`, "
          f"`{REF}/Portal_TileEntityPortal.java:104-149, :179-300, :350-408` (skip everything about the gel mod, the spawner, `inSpace` and "
          "the pedestal). `PlacementRule` (pure): `yawDir(float projectileYaw)` = floor((yaw + 180) x 4 / 360 - 0.5) and 3 (:140), which "
          "gives 1 for a flight toward +z, 2 toward +x, 3 toward -z, 0 toward -x (measured); `attempts(x, y, z, face, yawDir)` = no attempt "
          "when y < 0 or (y = 0 and face down) (:114), else two attempts in order, each a pair of cells with their `PortalPlane`: the first "
          "cell is always the one in front of the hit face. Wall (faces 2 to 5): attempt A = first cell as top + the cell below as non-top; "
          "attempt B = first cell as non-top + the cell above as top (:316-470). Floor or ceiling: the second cell is one step ahead in the "
          "flight direction (yawDir 0: x - 1, 1: z + 1, 2: x + 1, 3: z - 1), attempt A = first cell non-top + second top; attempt B = the "
          "cell one step behind as non-top + first cell top (:139-314). Set and type per cell as `setupType` does (:118-136; the type of a "
          "floor or ceiling portal is 4, 3, 2, 1 for yawDir 0, 1, 2, 3). Example for the test and the doc: a flight toward +z onto the top "
          "of block (10, 64, 10) gives cells (10, 65, 10) and (10, 65, 11), then (10, 65, 10) and (10, 65, 9); the north face (2) of the "
          "same block gives (10, 64, 9) top with (10, 63, 9), then (10, 64, 9) with (10, 65, 9) top.",
          "test -f docs/modpack/portal-gun-portais.md && grep -q '^## Quando fecha' docs/modpack/portal-gun-portais.md && "
          + unit(f"{TST}/rule/PlacementRuleTest.java", "com.goodoldtimes.portalgun.rule.PlacementRuleTest")),
         ("Valid cells, support and placing", "internal", [f"{RULE}/PlacementRule.java"],
          "In `PlacementRule`: `interface Cells { boolean free(x, y, z); boolean liquid(x, y, z); boolean solidOnSide(x, y, z, face); "
          "boolean glowstone(x, y, z); boolean leaves(x, y, z); boolean solidCube(x, y, z); boolean opaqueCube(x, y, z); Occupant "
          "portalAt(x, y, z); }` with `record Occupant(ChannelKey key, PortalColour colour)` (null = no portal there); the game adapter is a "
          "later lane's. `valid(cells, cell, face)` (`Portal_BlockPortal.java:79-156` with the 1.2.5 `canPlace`): the cell is free (air, "
          "fire or a replaceable block), holds no water or lava, and the block behind it (the cell minus the face's normal) is solid on "
          "that face or is glowstone, and is never leaves. `place(cells, key, colour, x, y, z, face, yawDir)` -> `Placed(list of portals to "
          "close first, the two cells with planes or none)`, in the original's order (:151-217): on the first cell, a portal of the same "
          "colour or of another channel key is marked to close and then counts as free (:482-492; a portal of the same key and the other "
          "colour stays and makes the cell invalid); if the first cell is invalid nothing else is tried; then the same for the second cell "
          "of attempt A, then of attempt B. A portal marked to close stays closed even when the placing fails. "
          "`stays(cells, plane, cell)` (`Portal_BlockPortal.java:236-246`): ceiling = the block above is a solid cube; floor = the block "
          "below is an opaque cube; wall = `valid` for its face, without the free-cell part. Record in `## Superfície válida` what \"solid "
          "on a side\" meant in 1.2.5 (`/home/walter/good-old-times/.reference/ftb-retro/decompiled/minecraft-1.2.5-vanilla/pb.java:671-687`: "
          "an opaque full cube; the top face of an upper slab and any face of a double slab; the four sides of farmland; the back of "
          "stairs and the top of upside-down stairs).",
          unit(f"{TST}/rule/PlacementRuleTest.java", "com.goodoldtimes.portalgun.rule.PlacementRuleTest")
          + f" && grep -q 'stays' {RULE}/PlacementRule.java && grep -q 'Occupant' {RULE}/PlacementRule.java"),
         ("Link rule", "internal", [f"{RULE}/ChannelKey.java", f"{RULE}/LinkRule.java"],
          f"`record ChannelKey(PortalChannel channel, String player)` with `of(channel, playerName)` (the name only for `SELF`, empty "
          f"otherwise). `LinkRule<P>` (pure, `P` = whatever identifies an open portal): holds at most one portal per (key, colour); "
          f"`open(key, colour, portal)` returns the portal it replaces (the previous one of the same key and colour, to be closed) and the "
          f"portal of the other colour it is now linked to, if any (`{REF}/Portal_TileEntityPortal.java:179-243`); `close(key, colour)`; "
          "`closeKey(key)` returns every portal of the key (the reset key); `linked(key, colour)` = the other colour's portal or none; "
          "`mask(key)` = bit 1 for an open blue, bit 2 for an open orange; `entries()` for saving. Record it in `## Ligação`.",
          unit(f"{TST}/rule/LinkRuleTest.java", "com.goodoldtimes.portalgun.rule.LinkRuleTest")),
     ])

# ---------------------------------------------------------------- W2 rtravel
YNOTE = ("Coordinates: 1.2.5 keeps the local player's `y` at the eyes and its `eyeHeight` field (the old yOffset) is 1.62 for the player and "
         "0 for every other entity; `setPosition(entity, x, y, z)` (:78-85) then places the feet at y - that offset. `TravelRule` works in "
         "feet coordinates and takes that offset as the parameter `legacyOffset` (1.62 for players, 0 otherwise): port each formula by "
         "stepping the original statements in jshell with both offsets, never by algebra in your head. `MobEntity` in the reference is any "
         "living entity; its `jump()` is reported as a flag of the result. Skip every branch about `Portal_EntityHEP`, `Portal_EntityTurret`, "
         "`linkInSpace`, `inSpace`, `suckedEntities` and `mod_PortalGun.grabbed` (run 32).")
lane("rtravel", 2, "structural",
     "The pure rule of travel: which entity passes a portal cell this tick, and where, how fast and facing where it leaves the linked "
     "portal. In the run: the vocabulary classes of `rule/` (lane rgun). " + YNOTE,
     ["docs/modpack/portal-gun-travessia.md", f"{RULE}/TravelRule.java", f"{TST}/rule/TravelRuleTest.java",
      f"{TST}/rule/TravelExitTest.java"],
     "—", "—", "—",
     [
         ("Travel column, passing test and their spec", "internal", ["docs/modpack/portal-gun-travessia.md", f"{RULE}/TravelRule.java"],
          f"Write `docs/modpack/portal-gun-travessia.md` (Portuguese, own words; headings `## Quem atravessa`, `## Quando passa`, `## Saída`, "
          f"`## Queda`, `## Sons`) from `{REF}/Portal_TileEntityPortal.java:410-540, :611-621, :848-854, :905-1317`. `TravelRule` (pure): "
          "`column(plane, x, y, z)` = the box of `getBB` (:410-540): the cell plus four more blocks in front of the portal (ceiling: y - 4 "
          "to y + 1; floor: y to y + 5; wall type 1: z to z + 5, type 2: x - 4 to x + 1, type 3: z - 4 to z + 1, type 4: x to x + 5); "
          "`record Body(minX, minY, minZ, maxX, maxY, maxZ, vx, vy, vz)`; `passes(plane, x, y, z, body)` = `isSuitable` (:1270-1317): "
          "centred within 0.45 (floor and ceiling: the mean of the x and z distances; walls: the distance along the wall), and touching the "
          "plane exactly or reaching it within the tick (floor and ceiling by the vertical speed, walls by twice the horizontal speed), and "
          "for walls the head within 0.15 of the top cell's upper edge or the feet within 0.15 of the lower cell's floor. Tests: one "
          "passing and one failing body per plane kind, numbers from jshell.",
          "test -f docs/modpack/portal-gun-travessia.md && grep -q '^## Quando passa' docs/modpack/portal-gun-travessia.md && "
          + unit(f"{TST}/rule/TravelRuleTest.java", "com.goodoldtimes.portalgun.rule.TravelRuleTest")),
         ("Exit when entering through a floor or a ceiling", "internal", [f"{RULE}/TravelRule.java"],
          "`TravelRule.exit(Entry entry)` -> `Exit(x, feetY, z, vx, vy, vz, yaw, jump, clearFall, rising)`, with `Entry` = the entry plane "
          "and cell, the exit portal (plane and position of its non-top cell and of its top cell), the body, the entity's feet y, yaw, "
          "`legacyOffset`, `living`, `onGround`. This item: entry set 0 or 1 (:1009-1174), six cases: ceiling to ceiling, ceiling to floor, "
          "ceiling to wall, floor to ceiling, floor to floor, floor to wall. Which exit cell is the target: the non-top cell enters toward "
          "the link's non-top cell, the top cell toward the link's top cell, except toward a wall, where both use the link's non-top cell "
          "(:975-988, :1051-1057, :1135-1141). Between floor and ceiling the yaw turns by 90 degrees x (exit type - entry type) and the "
          "horizontal speed rotates with it (:1011-1041). Floor to floor reverses the vertical speed and scales it (living: minus one "
          "twentieth below 0.7, plus one twelfth from 0.7; others plus one third), then a living entity jumps, or the others gain 0.2, when "
          "the result is at most 0.1 or the entity is on the ground (:1114-1133). Toward a wall the vertical speed becomes the horizontal "
          "speed out of the wall, at least 0.17 in size, x 1.2 when coming from a floor, the yaw faces out of the wall and the fall is "
          "cleared (:1059-1085, :1143-1173). `rising` = the exit vertical speed is at least 0 (:1253-1254). One test per case with jshell "
          "numbers, for a player (offset 1.62) and for an item (offset 0).",
          unit(f"{TST}/rule/TravelExitTest.java", "com.goodoldtimes.portalgun.rule.TravelExitTest")),
         ("Exit when entering through a wall", "internal", [f"{RULE}/TravelRule.java"],
          "Entry set 2 (:1175-1248), three cases. Wall to ceiling or floor: a living entity's horizontal speed is first x 4, and x 0.587167162 "
          "more when it is not on the ground (:1176-1184); the speed into the wall becomes the vertical speed (sign by the entry type, "
          ":1198-1206 and :1212-1220), the horizontal speed becomes 0, the yaw turns by 90 degrees x the type difference; toward a floor, a "
          "result of at most 0.2 makes a living entity jump and gives the others 0.1 more (:1222-1228); the exit height differs for the "
          "top and the non-top entry cell (:1190-1196). Wall to wall: the yaw turns by -180 + 90 x the type difference, the height inside "
          "the cell is kept plus 0.01, and the horizontal speed is rotated by the type difference (:1233-1248; a difference of two cells, "
          "plus or minus 2, leaves the speed as it is: the portals face each other). The test class of the previous item gains one test "
          "per case, named `wallToCeiling`, `wallToFloor`, `wallToWall`, for both offsets. Fill `## Saída` of the spec doc with the nine "
          "cases.",
          f"grep -q 'void wallToWall' {TST}/rule/TravelExitTest.java && grep -q 'void wallToCeiling' {TST}/rule/TravelExitTest.java && "
          + unit(f"{TST}/rule/TravelExitTest.java", "com.goodoldtimes.portalgun.rule.TravelExitTest")),
     ])

# ---------------------------------------------------------------- W2 base
lane("base", 2, "structural",
     "The item and everything registered with it: components, sound events, names, item model, recipes, the merge of two single guns. "
     "In the run: `rule/GunRule`, `rule/ColourRule` and the vocabulary (lane rgun); the textures `item/portal_gun_<channel>_<colour>.png` "
     "and the ten sound events in `sounds.json` (lane assets).",
     [f"{SRC}/PortalGun.java", f"{SRC}/PortalGunItem.java", f"{SRC}/PortalGunSounds.java", DATA, f"{TST}/PortalGunRecipeDataTest.java", GT,
      "docs/modpack/ids.md"],
     "`docs/modpack/portal-gun.md`", UNION, "—",
     [
         ("The gun item, its components, sounds and names", "contract",
          [f"{SRC}/PortalGun.java", f"{SRC}/PortalGunItem.java", f"{SRC}/PortalGunSounds.java", DATA, "docs/modpack/ids.md"],
          "In `PortalGun` (registration in static fields, as `src/main/java/com/goodoldtimes/ic2/Ic2Laser.java` does): three data "
          "components, saved and synced like `Ic2Laser.LASER_MODE`: `good-old-times:portal_gun_channel` (`PortalChannel`, by "
          "`serialName`), `good-old-times:portal_gun_single` (`GunRule.Single`, lower-case name), `good-old-times:portal_gun_last` "
          "(`PortalColour`); the item `good-old-times:portal_gun` = `PortalGunItem` through `CoreItems.register`, stack of 1, with the three "
          "components as defaults on the item (`DEF`, `NONE`, `BLUE`), added to the creative tab with `CoreCreativeTab.add`. "
          "`PortalGunItem`: static readers `channel(stack)`, `single(stack)`, `last(stack)` (the reader of the stack's `ChannelKey` is "
          "added by a later lane: that record is born in this same wave, in lane rplace) and `allowComponentsUpdateAnimation` returning false (the original forces "
          "the held item never to replay its equip animation). `PortalGunSounds`: the ten events `portalgun.<name>` of `sounds.json` "
          "registered as `src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java` registers its own, with the volume of each as a constant "
          "(0.3 fire, open, equip, reset; 0.4 invalid_surface; 0.15 close; 0.1 enter, exit). Names in both lang files: "
          "`item.good-old-times.portal_gun` = \"Portal Gun\" (en_us) and \"Arma de Portais\" (pt_br). Item model in `PortalGunData` (provider "
          "name \"Portal Gun models\"): a select on the channel component and inside it on the last-colour component, each case a flat "
          "model of `item/portal_gun_<channel>_<colour>` (use of `ItemModelUtils.select`: "
          "`src/client/java/com/goodoldtimes/client/datagen/Ic2BrewingData.java`). `docs/modpack/ids.md`: a new section `### Portal Gun` "
          "at the end of the table with the item row (package `portalgun`, run `portalgun-core`) and a sentence for the three components "
          "and the ten sound events, in the wording the IC2 laser section uses for its component and sounds.",
          f"grep -q '\"item.good-old-times.portal_gun\": \"Arma de Portais\"' {LANG}/pt_br.json "
          f"&& grep -q '\"item.good-old-times.portal_gun\": \"Portal Gun\"' {LANG}/en_us.json "
          f"&& test -f src/main/generated/assets/good-old-times/items/portal_gun.json && test -f {SRC}/PortalGunSounds.java "
          f'&& {G} compileJava compileClientJava test --tests "com.goodoldtimes.core.IdsDocTest" -q && {DATAGEN}'),
         ("Recipes of the gun", "contract", [DATA, f"{TST}/PortalGunRecipeDataTest.java"],
          f"Ten recipes from `{REF}/mod_PortalGun.java:267-286`, written by a provider named \"Portal Gun recipes\" in `PortalGunData`: "
          "`portal_gun` shaped, rows `X##`, `DC#`, `#X#` with # iron ingot, X obsidian, D diamond, C ender pearl -> a default gun; six "
          "shapeless variants `portal_gun_<channel>_<last>` for channel `coop_a` (light blue dye), `coop_b` (yellow dye), `self` (raw "
          "porkchop) and last `blue`, `orange`: one default gun (`DEF`, `NONE`) whose last colour is that one + the ingredient -> the gun "
          "of that channel keeping the last colour; `portal_gun_merged` shapeless: a single blue + a single orange -> a default gun (last "
          "blue); two smeltings `portal_gun_single_blue` and `portal_gun_single_orange`: a default gun (`DEF`, `NONE`) whose last colour is "
          "blue / orange -> the single gun of that colour (200 ticks, no experience: the original registers none). The gun inputs match "
          "their components with `DefaultCustomIngredients.components` (use: "
          "`src/client/java/com/goodoldtimes/client/datagen/Ic2FoamData.java`); the results carry their components. "
          "`PortalGunRecipeDataTest` (plain JSON of `src/main/generated/data/good-old-times/recipe/`, no game class, like "
          "`src/test/java/com/goodoldtimes/ic2/Ic2MachineRecipeDataTest.java`): the ten files exist with those names; the shaped pattern "
          "and key equal the text above; each variant, the merge and each smelting has the input components and the result components "
          "above. Fill `## Receitas` of `docs/modpack/portal-gun.md` if lane rgun left a gap.",
          unit(f"{TST}/PortalGunRecipeDataTest.java", "com.goodoldtimes.portalgun.PortalGunRecipeDataTest") + f" && {DATAGEN}"),
         ("Two single guns merge in the inventory", "internal", [f"{SRC}/PortalGunItem.java", GT],
          f"`PortalGunItem.inventoryTick` on the server, for a player: `GunRule.merge` over the main inventory (`{REF}/mod_PortalGun.java:"
          "502-524`): the first single blue and the first single orange become one default gun in the lower of the two slots, the other "
          "slot is emptied; it runs whichever item is held. Gametests in `PortalGunGameTests` (mock player; an item ticks by "
          "`player.getInventory().tick()` or the stack's `inventoryTick`, see `Ic2ArmorGameTests`): `singleGunsMergeInTheInventory` (blue "
          "in slot 5, orange in slot 2 -> slot 2 holds a default gun, slot 5 is empty) and `oneSingleGunStaysAsItIs`.",
          gametest("singleGunsMergeInTheInventory", "oneSingleGunStaysAsItIs")),
     ])

# ---------------------------------------------------------------- W3 world
NET_API = ("`PortalNetwork` API (fixed; later lanes code against it): `static PortalNetwork of(ServerLevel)`; `Optional<Opened> open(ServerLevel, "
           "ChannelKey, PortalColour, BlockPos hitBlock, Direction face, float projectileYaw)` (`Opened` = the two cell positions and their "
           "planes); `void close(ServerLevel, BlockPos cell)`; `void closeKey(ServerLevel, ChannelKey)`; `Optional<Target> linkOf(BlockPos "
           "cell)` (`Target` = the linked portal's non-top cell, its top cell and its plane's set and type; empty when unlinked); `int "
           "mask(ChannelKey)` (bit 1 blue, bit 2 orange).")
lane("world", 3, "structural",
     "The portal in the world: block, block entity, the saved network that is the only writer of open portals and links, the projectile, "
     "and the two payloads that fire and reset. In the run: every class of `rule/` except `ZoomRule` (lanes rgun, rplace, rtravel), "
     "`PortalGun` with the item, components and `PortalGunSounds` (lane base). Decided on the server (the original ran in the client tick).",
     [f"{SRC}/PortalBlock.java", f"{SRC}/PortalBlockEntity.java", f"{SRC}/PortalNetwork.java", f"{SRC}/PortalProjectileEntity.java",
      f"{SRC}/PortalGunActions.java", f"{SRC}/PortalGun.java", DATA, GT, "docs/modpack/ids.md"],
     f"`{SRC}/PortalGunItem.java` `docs/modpack/portal-gun-portais.md` `docs/modpack/portal-gun.md` `docs/fabric-delta/26.4.md` (append: what this lane learned "
     "about saved data, particles or payloads)", UNION, "—",
     [
         ("Portal block and block entity", "contract", [f"{SRC}/PortalBlock.java", f"{SRC}/PortalBlockEntity.java", f"{SRC}/PortalGun.java", DATA,
                                                     "docs/modpack/ids.md"],
          f"Block `good-old-times:portal` (`PortalBlock`, `CoreBlocks.register` with `Tool.NONE`, `Tier.ANY`; no item): no collision, an empty "
          "outline shape (it cannot be aimed at), invisible render shape (the renderer of a later lane draws it), light 11 (the original's "
          "0.75 of 15), hardness 0.5, no loot table, push reaction `DESTROY`, not replaceable "
          f"(`{REF}/mod_PortalGun.java:256`, `{REF}/Portal_BlockPortal.java:23-70`). Block entity type `good-old-times:portal` "
          "(`PortalBlockEntity`), saved and sent to the client (`getUpdateTag` / update packet, as `GenericPipeBlockEntity` does): `channel` "
          "(`serialName`), `player` (string, empty unless `SELF`), `colour`, `set`, `type`, `top`, `pair` (position of the other cell), "
          "`linked` (boolean, kept true while its portal has a link). A portal block whose entity has no data (placed by a command) removes "
          f"itself on its first server tick (`{REF}/Portal_TileEntityPortal.java:543-545`). Datagen: a blockstate with a model that has only "
          "a particle texture (the IC2 cable or the pipes show the form). `docs/modpack/ids.md`, section `### Portal Gun`: rows `bloco` and "
          "`entidade de bloco`. Gametest `portalBlockKeepsItsData`: set the block, write the fields, read them back from the update tag.",
          f"test -f src/main/generated/assets/good-old-times/blockstates/portal.json && "
          + gametest("portalBlockKeepsItsData") + f' && {G} test --tests "com.goodoldtimes.core.IdsDocTest" -q && {DATAGEN}'),
         ("The saved portal network", "contract", [f"{SRC}/PortalNetwork.java", GT],
          NET_API + " It extends `SavedData`, one per `ServerLevel` (portals link only inside a dimension, as the original's file per "
          "dimension folder), type id `good-old-times:portals`, a codec over the `LinkRule` entries (key, colour, both cells, set, type); "
          "`SavedDataType` with a null `DataFixTypes` is [inferred]: `networkSurvivesItsCodec` proves the type and the codec. `open` builds "
          "the `PlacementRule.Cells` view of the level: free = `state.canBeReplaced()`; liquid = a non-empty fluid state; solid on a side = "
          "`state.isSolidRender()`, or a slab or stairs with `isFaceSturdy` on that face, or farmland on a horizontal face; glowstone = "
          "`Blocks.GLOWSTONE`; leaves = `BlockTags.LEAVES`; solid cube = `isCollisionShapeFullBlock` and blocks motion; opaque cube = "
          "`isSolidRender()`; `portalAt` from the block entity. Then: close what the rule marks, set the two portal blocks with their "
          "entity data, run `LinkRule.open`, close the replaced portal, set `linked` on the cells of both portals and send the block "
          "update. `close` removes both cells (set to air), unlinks, plays `portalgun.close` once at the cell centre (volume 0.15) and "
          "marks dirty. Every read validates that the block at the stored position is still a portal of that key and colour and drops the "
          "entry if not (the block may have been removed behind the network's back). A cell in an unloaded chunk is loaded by the "
          "`setBlock`, as the original does. Gametests: `twoColoursLink`, `sameColourMovesThePortal`, `otherChannelShotClosesThePortal`, "
          "`portalNeedsASolidSupport` (stone yes; glass no; leaves no; glowstone yes; a cell with water no; top of an upper slab yes), "
          "`networkSurvivesItsCodec`.",
          gametest("twoColoursLink", "sameColourMovesThePortal", "otherChannelShotClosesThePortal", "portalNeedsASolidSupport",
                   "networkSurvivesItsCodec")),
         ("When a portal closes", "internal", [f"{SRC}/PortalBlock.java", GT],
          f"`PortalBlock` hooks (signatures in `{API}` § BlockBehaviour), from `{REF}/Portal_BlockPortal.java:182-285`: `neighborChanged` "
          "closes the portal through `PortalNetwork.close` when the other cell of the pair is no longer its portal block or when "
          "`PlacementRule.stays` fails; a block removed by anything else (explosion, water flowing in, piston, a command) closes the "
          "portal from `affectNeighborsAfterRemoval` (guard the re-entry: `close` itself sets both cells to air); in `onPlace` and "
          "`neighborChanged`, sand, red sand or gravel right above a portal cell falls (`FallingBlockEntity.fall`; the original lists "
          "sand and gravel, red sand is today's sand). Add to `## Quando fecha` of `docs/modpack/portal-gun-portais.md` what differs from "
          "the original, if anything. Gametests: `breakingTheSupportClosesBothCells`, `removingOneCellClosesTheOther`, "
          "`sandAboveAPortalFalls`.",
          gametest("breakingTheSupportClosesBothCells", "removingOneCellClosesTheOther", "sandAboveAPortalFalls")),
         ("The projectile and the spark particle type", "contract", [f"{SRC}/PortalProjectileEntity.java", f"{SRC}/PortalGun.java", GT],
          "Entity type `good-old-times:portal_projectile` (`PortalProjectileEntity`, built as `Ic2Laser.BEAM`: `MobCategory.MISC`, sized "
          "0.5 x 0.5, eye height 0, `noSave()`, `noLootTable()`, tracking range 10 chunks, update every tick) and particle type "
          "`good-old-times:portal_spark` = `FabricParticleTypes.complex(ColorParticleOption::codec, ColorParticleOption::streamCodec)` "
          f"(signatures in `{API}` § Particles), both registered in `PortalGun`. `static fire(level, shooter, ChannelKey, PortalColour)` "
          "places it by `ProjectileRule.start`. `tick` on the server, five steps of one block (`ProjectileRule`), each: a block ray over "
          "the step (`ClipContext` with collider shapes and no fluids: a block without a collision shape is not hit); a hit on "
          "`Blocks.IRON_BARS` moves the projectile to `ProjectileRule.afterPassThrough` and ends the tick; any other hit calls "
          "`PortalNetwork.open(level, key, colour, hitPos, face, projectile yaw)`: opened -> `portalgun.open_blue` / `open_orange` (0.3); "
          "not opened -> `ProjectileRule`'s 35 sparks at the hit point (`sendParticles` of `portal_spark` with `ColourRule.rgb`, count 35, "
          "no spread) and `portalgun.invalid_surface` (0.4); the projectile ends either way. No hit: move one block, then in water four "
          "bubbles, the game's splash sound and the end, in lava the end. It also ends outside the build height or entering an unloaded "
          "chunk (the original had no limit; a projectile there simply stopped ticking). It hurts nothing and nothing hurts it. The "
          "colour (rgb) is synced for the renderer of a later lane. `docs/modpack/ids.md` section `### Portal Gun`: the entity and the "
          "particle in the sentence, as the IC2 laser section words its entity. Gametests: `projectileOpensTwoCells`, "
          "`ironBarsLetTheProjectilePass`, `glassGetsNoPortal`.",
          gametest("projectileOpensTwoCells", "ironBarsLetTheProjectilePass", "glassGetsNoPortal")),
         ("Fire, reset and the open-portals message", "contract", [f"{SRC}/PortalGunActions.java", f"{SRC}/PortalGun.java", GT],
          "`PortalGunActions` (the form of `src/main/java/com/goodoldtimes/ic2/Ic2Keys.java`): client to server "
          "`FirePayload(PortalColour colour)` id `good-old-times:portal_fire` and `ResetPayload()` id `good-old-times:portal_reset`; "
          "server to client `OpenPortalsPayload(byte mask)` id `good-old-times:portal_open` (registered with "
          "`PayloadTypeRegistry.clientboundPlay()`; bit 1 = the blue portal of the channel key of the gun in the main hand is open, bit 2 "
          f"= the orange one). Add `PortalGunItem.key(stack, player)` -> `ChannelKey.of(channel, player name)`. Fire receiver (`{REF}/mod_PortalGun.java:673-736`): the main-hand stack is a gun and `GunRule.canFire`; "
          "then `PortalProjectileEntity.fire`, the stack's last-colour component becomes that colour, `portalgun.fire_blue` / "
          "`fire_orange` at the player (0.3). Reset receiver (:748-761): `GunRule.canReset`, then `PortalNetwork.closeKey` and "
          "`portalgun.reset` (0.3). The mask: at the end of each server tick, for each player holding a gun in the main hand, "
          "`PortalNetwork.mask(key)` is sent when it differs from the last value sent to that player for that level and key (forgotten on "
          "disconnect); a player who joins or changes dimension therefore gets it on the first tick with a gun in hand. "
          "`docs/modpack/ids.md`: the three payloads in the sentence of the section. Gametests call the receivers with an anonymous "
          "`ServerPlayNetworking.Context` (see `Ic2LaserGameTests`): `firePayloadShootsTheColour` (a projectile of that colour exists and "
          "the stack remembers it), `singleGunRefusesTheOtherColour`, `resetPayloadClosesTheChannel`.",
          gametest("firePayloadShootsTheColour", "singleGunRefusesTheOtherColour", "resetPayloadClosesTheChannel")),
     ],
     extra=[VOCAB])

# ---------------------------------------------------------------- W3 czoom
lane("czoom", 3, "structural",
     "The client side that needs nothing from the world lane: the zoom (pure curve, the repo's first client mixin, the toggle) and how a "
     "held gun behaves (no mining, no swing, the equip sound). In the run: `PortalGun.PORTAL_GUN`, `PortalGunItem`, `PortalGunSounds`, "
     "`GunRule` (lanes base, rgun). Nothing here can be tested in the world: say in your END line what the owner must look at.",
     [f"{RULE}/ZoomRule.java", f"{TST}/rule/ZoomRuleTest.java", "src/client/java/com/goodoldtimes/client/mixin/CameraZoomMixin.java",
      "src/client/resources/good-old-times.client.mixins.json", f"{CLI}/PortalGunZoom.java", f"{CLI}/PortalGunHeld.java",
      f"{CLI}/PortalGunClient.java"],
     "`src/main/resources/fabric.mod.json` (edit: the mixins list gains one entry, the client config with environment client) "
     "`docs/modpack/portal-gun.md` `docs/fabric-delta/26.4.md` (append: the client mixin setup)", UNION, "—",
     [
         ("Zoom rule", "internal", [f"{RULE}/ZoomRule.java"],
          f"`ZoomRule` (pure) from `{REF}/mod_PortalGun.java`: a state with `value` (1.0 to 5.0), `zoom`, `unzoom`, `clock`; `toggle()` "
          "(:738-746: flips `zoom`, clock = 11); `leftHand(hadGun)` (:627-643 and :771-789: when the selected item stops being a gun while "
          "zoomed, `unzoom` and clock = 11; `zoom` off; `unzoom` cleared when the clock is 0); `tick()` (:526-540: + 0.4 per tick up to "
          "5.0 while zooming, - 0.4 down to 1.0 otherwise, the clock counts down); `value(partialTick)` (:584-610: while the clock runs or "
          "zooming, the value is snapped to its last whole step and moved by 0.4 x the partial tick, and below 1.4 on the way out it is "
          "1.0 and `unzoom` ends); `reset()` (a new world, :473-481); `static float fov(float degrees, double zoom)` = 2 atan(tan(degrees "
          "/ 2) / zoom) in degrees: 1.2.5 scaled the projection by the zoom value, which is that field of view. Tests: ten ticks from 1.0 "
          "reach 5.0; the way back; `fov(70, 1) = 70` and `fov(70, 5)` from jshell. Fill `## Zoom` of the spec doc.",
          unit(f"{TST}/rule/ZoomRuleTest.java", "com.goodoldtimes.portalgun.rule.ZoomRuleTest")),
         ("Client mixin of the field of view and the zoom toggle", "internal",
          ["src/client/java/com/goodoldtimes/client/mixin/CameraZoomMixin.java", "src/client/resources/good-old-times.client.mixins.json",
           f"{CLI}/PortalGunZoom.java", f"{CLI}/PortalGunClient.java"],
          "The first client mixin of the repo ([inferred] setup, proven by the datagen run, which boots the client entry point): "
          "`src/client/resources/good-old-times.client.mixins.json` (`required` true, `package` `com.goodoldtimes.client.mixin`, "
          "`compatibilityLevel` `JAVA_25`, `client` = [`CameraZoomMixin`], `injectors.defaultRequire` 1, as "
          "`src/main/resources/good-old-times.mixins.json`), and in `src/main/resources/fabric.mod.json` the `mixins` list gains "
          "`{\"config\": \"good-old-times.client.mixins.json\", \"environment\": \"client\"}`. `CameraZoomMixin` on "
          "`net.minecraft.client.Camera`: `@ModifyReturnValue` (MixinExtras) at the returns of the private `calculateFov(float)` "
          f"(bytecode in `{API}` § Camera) -> `PortalGunZoom.fov(value, partialTick)`, which returns the value untouched while the zoom is "
          "1.0. `PortalGunZoom` holds one `ZoomRule` state: registered from `PortalGunClient.register()` on `END_CLIENT_TICK`: with no "
          "screen open and a gun in the main hand, a new press of the game's pick-block key (`minecraft.options.keyPickItem`, edge, not "
          "held) toggles; `leftHand` when the selected stack is no gun; `tick()` once per tick while the game is not paused; `reset()` "
          "when the level changes. Record the setup in `docs/fabric-delta/26.4.md` § Mixin.",
          "test -f src/client/resources/good-old-times.client.mixins.json && test -f src/client/java/com/goodoldtimes/client/mixin/CameraZoomMixin.java "
          "&& grep -q 'good-old-times.client.mixins.json' src/main/resources/fabric.mod.json "
          f"&& grep -q 'PortalGunZoom' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
         ("A held gun: no mining, no swing, the equip sound", "internal", [f"{CLI}/PortalGunHeld.java", f"{CLI}/PortalGunClient.java"],
          f"`PortalGunHeld`, registered from `PortalGunClient.register()`, from `{REF}/mod_PortalGun.java:645-671, :767-769` and "
          f"`{REF}/Portal_ItemPortalGunBlue.java` (`onBlockStartBreak` true): `ClientPreAttackCallback` returns true (the attack, the "
          "block breaking and the swing are cancelled) when the main hand holds a gun and the crosshair is not on an entity (the original "
          "still let the click hit an entity); on `END_CLIENT_TICK`, when the selected stack is a gun and the one of the tick before was "
          "not, `portalgun.equip` plays for the local player at volume 0.3 (`GunRule.EQUIP_SOUND`). A static `holdsGun(Minecraft)` for the "
          "other client classes of the package.",
          f"test -f {CLI}/PortalGunHeld.java && grep -q 'ClientPreAttackCallback' {CLI}/PortalGunHeld.java "
          f"&& grep -q 'PortalGunHeld' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
     ])

# ---------------------------------------------------------------- W4 travel
lane("travel", 4, "structural",
     "Entities cross linked portals, on the server, keeping their movement. In the run: `TravelRule` (column, passes, exit), "
     "`PortalNetwork`, `PortalBlock`, `PortalBlockEntity`, `PortalGunSounds`, `PortalProjectileEntity`. " + NET_API + " " + YNOTE,
     [f"{SRC}/PortalTravel.java", f"{SRC}/PortalBlock.java", f"{SRC}/PortalBlockEntity.java", GT],
     f"`{SRC}/PortalNetwork.java` `docs/modpack/portal-gun-travessia.md` `docs/fabric-delta/26.4.md` (append: what the teleport of a "
     "player with a speed showed)", "—", "—",
     [
         ("Travel of entities that are not players", "internal", [f"{SRC}/PortalTravel.java", f"{SRC}/PortalBlock.java", f"{SRC}/PortalBlockEntity.java", GT],
          f"`PortalBlock.getTicker` gives the block entity a server ticker that calls `PortalTravel.tick(level, pos, entity)` "
          f"(`{REF}/Portal_TileEntityPortal.java:611-621`): when `PortalNetwork.linkOf(pos)` has a target, every entity whose box "
          "intersects `TravelRule.column` is tested with `TravelRule.passes` (body from its bounding box and movement) and, when it "
          "passes, moved by `TravelRule.exit` with `entity.teleport(new TeleportTransition(level, position, speed, yaw, pitch, "
          f"TeleportTransition.DO_NOTHING))` (`{API}` § TeleportTransition; absolute values, the pitch unchanged); `jump` -> "
          "`LivingEntity.jumpFromGround()` after the move; `legacyOffset` 0, `living` = `LivingEntity`. Both cells of a portal tick: an "
          "entity moved by one is tested by the other at its new place, which the rule rejects. The target's chunk needs no loading "
          "beforehand: the network holds its position and plane. Gametests (two floor portals opened through `PortalNetwork.open` on a "
          "stone floor): `itemFallsThroughFloorPortals` (an item entity dropped onto the blue portal appears at the orange one moving up, "
          "its vertical speed = the rule's exit for the speed it had), `mobCrossesWallPortals` (a mob pushed into a wall portal stands in "
          "front of the other wall portal).",
          f"test -f {SRC}/PortalTravel.java && " + gametest("itemFallsThroughFloorPortals", "mobCrossesWallPortals")),
         ("Travel of players", "internal", [f"{SRC}/PortalTravel.java", GT],
          "A `ServerPlayer` is tested with `getKnownMovement()` as its speed (the server does not simulate a player's movement; use in "
          "`src/main/java/com/goodoldtimes/ic2/JetpackItem.java`), `legacyOffset` 1.62 and `living` true, and moved with the same "
          "`teleport`, whose speed argument is what the client must continue with ([inferred]: a same-level teleport of a player carries "
          "the speed to its client). Gametest `mockPlayerKeepsItsSpeed` with `helper.makeMockServerPlayerInLevel()` (the only test player "
          "with a connection; remove it from the player list at the end): known movement set to a fall of 0.5 per tick above a floor "
          "portal -> after the tick the player stands at the linked floor portal and its movement equals the rule's exit. What no "
          "gametest sees (the local client really continuing with that speed) goes in `## Quem atravessa` of "
          "`docs/modpack/portal-gun-travessia.md` under \"A conferir pelo dono\"; if your test shows the speed is dropped on the server "
          "side already, that is a QUESTION (the analysis names a fallback: a server-to-client payload that sets the local speed).",
          gametest("mockPlayerKeepsItsSpeed")),
         ("Who does not travel, the fall and the two sounds", "internal", [f"{SRC}/PortalTravel.java", f"{SRC}/PortalBlockEntity.java", GT],
          f"From `{REF}/Portal_TileEntityPortal.java:848-854, :905-909, :1004-1006, :1253-1264`: `PortalProjectileEntity` and every "
          "`HangingEntity` (paintings; item frames are today's kin of the painting) never travel, nor a passenger (its vehicle carries "
          "it); `portalgun.enter` plays at the entity before the move and `portalgun.exit` after it (volume 0.1); an entity whose exit "
          "is `rising` is remembered by the exit cell's block entity (not saved) and its fall distance is cleared on the tick its "
          "vertical speed is no longer above 0, or when the exit says `clearFall`. Gametests: `paintingAndProjectileStay`, "
          "`fallDistanceIsClearedAfterRising`.",
          gametest("paintingAndProjectileStay", "fallDistanceIsClearedAfterRising")),
     ],
     extra=[VOCAB])

# ---------------------------------------------------------------- W4 client
lane("client", 4, "structural",
     "What the player sees and presses: fire and reset, the crosshair indicators, the portal surface, the projectile and the sparks. "
     "In the run: `PortalGunActions` (`FirePayload(PortalColour)`, `ResetPayload()`, `OpenPortalsPayload(byte mask)`: bit 1 blue, bit 2 "
     "orange, for the channel key of the gun in the main hand), `PortalBlockEntity` (synced `channel`, `player`, `colour`, `set`, `type`, "
     "`top`, `pair`, `linked`), `PortalProjectileEntity` (synced rgb), particle type `PortalGun`'s `portal_spark` (`ColorParticleOption`), "
     "`ColourRule`, `SparkRule`, `GunRule`, `PortalGunHeld.holdsGun`, `PortalGunZoom`; textures of lane assets: "
     "`textures/entity/portalgun/portal_unlinked.png` (16 x 32, upper half = top cell), `portal_linked.png` (16 x 256, eight frames of "
     "16 x 32), `portal_outline.png` (16 x 32), `projectile.png`, `textures/gui/portalgun/indicator_<left|right>_<full|empty>.png` "
     "(32 x 32), particle sprites `portal_spark_0..3`. Nothing here can be tested in the world: each item compiles, registers and boots "
     "in the datagen run; say in your END line what the owner must look at. Read `/home/walter/good-old-times/.reference/primers/26.4.md` "
     "before the renderers (profile § Enricher reading) and the renderers already in "
     "`src/client/java/com/goodoldtimes/client/ic2/MiningLaserRenderer.java` and `src/client/java/com/goodoldtimes/client/buildcraft/`.",
     [f"{CLI}/PortalGunInput.java", f"{CLI}/PortalGunHud.java", f"{CLI}/PortalRenderer.java", f"{CLI}/PortalProjectileRenderer.java",
      f"{CLI}/PortalSparkParticle.java", f"{CLI}/PortalGunClient.java"],
     f"`{CLI}/PortalGunHeld.java` `docs/modpack/portal-gun.md` `docs/fabric-delta/26.4.md` (append: particle provider, HUD element, "
     "see-through render type)", UNION, "—",
     [
         ("Fire and reset from the client", "internal", [f"{CLI}/PortalGunInput.java", f"{CLI}/PortalGunClient.java"],
          f"`PortalGunInput`, on `END_CLIENT_TICK`, with no screen open and a gun in the main hand (`{REF}/mod_PortalGun.java:673-761`): a "
          "new press (edge, not held) of the game's attack key sends `FirePayload(BLUE)`, of the use key `FirePayload(ORANGE)`, when "
          "`GunRule.canFire` allows (the server checks again); each shot kicks the held item as the original's +100 on the arm pitch "
          "(`LocalPlayer.xBob`, [inferred]: if it does not move the item, leave it out and say so). An own key `key.good-old-times."
          "portal_reset`, default R, in the category of `Ic2ItemsClient` (`key.category.good-old-times.main`; build the `KeyMapping` as "
          "that class does, but do not register the category twice: reuse it or look it up), sends `ResetPayload` on a new press when "
          "`GunRule.canReset`, with a kick of +50. Lang: `key.good-old-times.portal_reset` = \"Reset Portals\" (en_us) / \"Apagar Portais\" "
          "(pt_br). The use key keeps its normal effect on blocks (the original did not block it).",
          f"test -f {CLI}/PortalGunInput.java && grep -q '\"key.good-old-times.portal_reset\": \"Apagar Portais\"' {LANG}/pt_br.json "
          f"&& grep -q '\"key.good-old-times.portal_reset\": \"Reset Portals\"' {LANG}/en_us.json "
          f"&& grep -q 'PortalGunInput' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
         ("Crosshair indicators", "internal", [f"{CLI}/PortalGunHud.java", f"{CLI}/PortalGunClient.java"],
          f"`PortalGunHud`: a client receiver of `OpenPortalsPayload` keeps the mask (0 when the level changes); a `HudElement` attached "
          f"after `VanillaHudElements.CROSSHAIR` (`{API}` § HudElementRegistry) draws, while a gun is in the main hand and no screen "
          f"hides the HUD (`{REF}/mod_PortalGun.java:1400-1434, :2261-2315`): two 102 x 102 quads centred on the screen, the left "
          "indicator (blue) and the right one (orange), `full` when that portal is open and `empty` otherwise; a single gun shows both "
          "as its own colour's state; colour = `ColourRule.tint(ColourRule.hudRgb(...), 1.8)` with alpha 0.8.",
          f"test -f {CLI}/PortalGunHud.java && grep -q 'OpenPortalsPayload' {CLI}/PortalGunHud.java "
          f"&& grep -q 'PortalGunHud' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
         ("The portal surface", "internal", [f"{CLI}/PortalRenderer.java", f"{CLI}/PortalGunClient.java"],
          f"`PortalRenderer`, block entity renderer of `PortalGun`'s portal type (registration as `IronChestsClient`), from "
          f"`{REF}/Portal_TileEntityPortalRenderer.java:20-191` without the view of the other side (:49-83, run 33): per cell one quad "
          "0.005 in front of the support (the original draws at 0.495 from the cell centre), turned by set and type (:33-48, :98-105), "
          "tinted `ColourRule.tint(rgb, 1.7)` with alpha 0.98, translucent and unlit (`RenderTypes.entityTranslucentEmissive`): "
          "`portal_unlinked.png` while `linked` is false, else the frame of `portal_linked.png` chosen by the game time (one frame every "
          "2 ticks; this is the run's animated plane); the cell's half of the texture by `top` (on a ceiling the halves swap, :30-31). "
          "When the local player holds a gun of the portal's channel key and the portal is hidden behind blocks (a block ray from the "
          "eyes to the portal centre hits something that is not next to the portal, :1404-1423), `portal_outline.png` is drawn over "
          "everything with alpha 0.75 (`RenderTypes.textSeeThrough` is [inferred] to fit; else an own `RenderType.create`). Drawn up to "
          "65 blocks (:1386).",
          f"test -f {CLI}/PortalRenderer.java && grep -q 'PortalRenderer' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
         ("The projectile", "internal", [f"{CLI}/PortalProjectileRenderer.java", f"{CLI}/PortalGunClient.java"],
          f"`PortalProjectileRenderer` (registration as `Ic2ItemsClient` does for the laser beam), from "
          f"`{REF}/Portal_RenderPortalBall.java`: one quad of half a block facing the camera, `textures/entity/portalgun/projectile.png`, "
          "tinted `ColourRule.tint(rgb, 1.8)`, unlit.",
          f"test -f {CLI}/PortalProjectileRenderer.java && grep -q 'PortalProjectileRenderer' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
         ("The spark particle", "internal", [f"{CLI}/PortalSparkParticle.java", f"{CLI}/PortalGunClient.java"],
          f"`PortalSparkParticle extends SingleQuadParticle` with a provider registered through `ParticleProviderRegistry` (`{API}` § "
          "Particles; the first particle of the repo) for `portal_spark`: start speed, sprite, lifetime, size and each tick from "
          "`SparkRule` with the particle's random; colour = `ColourRule.tint` of the option's rgb with gain 1.7; brightness by "
          "`SparkRule.brightness`.",
          f"test -f {CLI}/PortalSparkParticle.java && grep -q 'PortalSparkParticle' {CLI}/PortalGunClient.java && {COMPILE} && {DATAGEN}"),
     ])


# ---------------------------------------------------------------- writing
def lines_of(path):
    p = ROOT / path
    if p.is_file():
        return sum(1 for _ in p.open(errors="replace"))
    return None


def tracked(path):
    return subprocess.run(["git", "-C", str(ROOT), "ls-files", "--error-unmatch", path], capture_output=True).returncode == 0


def owns_text(paths):
    out, total = [], 0
    for p in paths:
        n = lines_of(p) if tracked(p) else None
        if n is None:
            out.append(f"`{p}` (new)")
        else:
            out.append(f"`{p}` ({n})")
            total += n
    return " ".join(out), total


def main():
    n = 0
    rows, waves = [], []
    for ln in LANES:
        owns, total = owns_text(ln["owns"])
        first = n + 1
        body = []
        for title, typ, files, text, acc in ln["items"]:
            n += 1
            iid = f"{SLUG}-{n}"
            assert "`" not in acc, iid
            body.append(f"## {iid} · {title} · {typ}\n{text} Acceptance: `{acc}`.\n")
            names = ", ".join(Path(f.rstrip("/")).name for f in files[:4]) + ("…" if len(files) > 4 else "")
            rows.append(f"| {iid} | {title} ({ln['name']}) | {names} | {typ} | `{acc}` |")
        head = [f"# {ln['name']} · {SLUG} · wave W{ln['wave']} · port — · {len(ln['items'])} items · {len(ln['owns'])} files (~{total} existing lines)",
                f"Kind: {ln['kind']}", f"Context: {ln['context']}", RUN, RULES]
        head += ln["extra"] if ln["extra"] else ([VOCAB] if ln["name"] not in ("assets",) else [])
        head += [f"Owns: {owns}", f"May touch the minimum of: {ln['may']}", f"Union: {ln['union']}", f"Pair: {ln['pair']}", ""]
        (IMPL / f"{ln['name']}.md").write_text("\n".join(head) + "\n" + "\n".join(body))
        waves.append(f"| W{ln['wave']} | {ln['name']} ({ln['kind']}) | {first}–{n} ({len(ln['items'])}) | — | {len(ln['owns'])} ({total}) |")

    plan = f"""# Portal Gun 1.2.5v1, part 1 of 3: gun, linked portals and travel (portalgun-core) · 2026-12-13
Request: execution 31 of `docs/PLANO-MESTRE.md` (`pending/P-013-portal-gun.md`): the gun, the projectile, the two linked portals (where they open, when they close), travel with continuity of movement, the portal surface as an animated plane; mechanics 1:1, own names and look. Enriched: one item `portal_gun` with three components (channel, single colour, last colour); a server-side projectile that opens a two-cell portal block in front of the hit face by the original's placement rule; a saved network per dimension that is the only writer of open portals and links; a block entity ticker that moves entities to the linked portal with the original's position, yaw and speed formulas; on the client the fire and reset input, a zoom through the repo's first client mixin, crosshair indicators, the tinted animated surface, the projectile and the sparks. Analysis: ANALYSIS.md. API sheet: api.md.
Decisions: owner, 2026-12-13: (1) sounds = the 22 original `.ogg` files are copied, as IC2 does (ten events, `sounds.json`, subtitles in both languages, `Ic2SoundsDataTest` adjusted); the owner accepts the third-party audio in the repo. (2) Displayed name "Portal Gun" / "Arma de Portais", id `good-old-times:portal_gun`. (3) Portal colours = the original's values. (4) The moon portal moves to run 32 (`pending/P-038` got the line; item 1 edits the run 32 text of `docs/PLANO-MESTRE.md`). Enricher (the owner can review): one item id with components instead of two ids x five damage values; portal = block + block entity; links only through the saved `PortalNetwork`; travel decided on the server, players included; fire, orange and zoom read the game's attack, use and pick-block keys, reset is an own key (R); in multiplayer the default and the two dyed channels are one pair per dimension for everybody and the porkchop channel is one pair per player; pack config values are fixed behaviour; textures drawn by code; sand, red sand and gravel fall above a portal; only `minecraft:iron_bars` lets the projectile through.
Size: large. 32 items, 9 lanes, 4 waves; lanes of at most 5 items and 12 files (profile). Lane `assets` owns the sound and texture folders by path (22 copied sounds, about 19 generated images): the file limit is read on its source files.
Assumptions the plan verifies by test or boot (a failure is a QUESTION, not a workaround): `SavedDataType` with a null `DataFixTypes` (item of lane world, `networkSurvivesItsCodec`); a client mixin config under `src/client/resources/` (lane czoom, the datagen boot); a same-level player teleport that carries the speed (lane travel, `mockPlayerKeepsItsSpeed`; the client half only in the owner's visual check); `RenderTypes.textSeeThrough` for the outline through walls, `LocalPlayer.xBob` as the arm kick and the particle definition file (lane client, visual check).
Closing (orchestrator, not a lane): `docs/PLANO-MESTRE.md` row 31 as done with the PR number and a history row, the "Situação" of Portal Gun in `docs/OBJETIVO.md` ("parte 1 de 3 feita"), the owner's visual check as a pending file (zoom, kick, indicators, surface and outline, sparks, a player's speed through portals, the ten sounds), `pending/P-013` to `done/`. Pre-planned on `master` f6c9341: if other runs merged since, run the Acceptances at the tip again (`REFRESH`) before dispatching; the union files are cited without line numbers on purpose.
Regeneration: PLAN.md and the lane files are written by `proto/write_plan.py`; after the run starts, edit the lane file and never rerun the script.

| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |
|---|---|---|---|---|
""" + "\n".join(rows) + """

| Wave | Lane | Items | Port | Files (lines) |
|---|---|---|---|---|
""" + "\n".join(waves) + """

Wave order: W1 gives the vocabulary, the rules of the gun and the assets; W2 the placement, link and travel rules and the item; W3 the portal in the world and the client pieces that need no world; W4 travel and the rest of the client. Composition roots, one owner per wave: `PortalGun.java` (base in W2, world in W3), `PortalGunClient.java` (czoom in W3, client in W4), `PortalGunGameTests.java` (base W2, world W3, travel W4), `PortalGunData.java` (base W2, world W3), `docs/modpack/ids.md` (base W2, world W3).
"""
    (IMPL / "PLAN.md").write_text(plan)
    print(n, "items,", len(LANES), "lanes")


main()
