from pl import *

def rule_lane(name, what):
    return ("Pure rules of Portal Gun's devices (execution 32 `portalgun-devices`, Portal Gun 1.2.5v1 part 2 of 3): " + what + " Wave W2 builds the entities and blocks on "
        "these classes, so each rule's public functions and constants are the only source of the numbers: name them plainly and give each a javadoc line. Every item writes "
        "its part of the spec doc first (Portuguese, own words, section named in the item), then the rule, then the JUnit test with numbers stepped in jshell. " + RULES + " " + REF)

portal = dict(name="rules-portal", wave=1, kind="structural", est="~3 h",
    context=rule_lane("rules-portal", "grab, moon aim and pull, the portal spawner's cells, and two additions to part 1's placement and shot."),
    owns=[(R + "GrabRule.java", ""), (TR + "GrabRuleTest.java", ""), (R + "MoonRule.java", ""), (TR + "MoonRuleTest.java", ""), (R + "SpawnerRule.java", ""),
        (TR + "SpawnerRuleTest.java", ""), (R + "PlacementRule.java", ""), (TR + "PlacementRuleTest.java", ""), (M + "PortalNetwork.java", ""),
        (M + "PortalProjectileEntity.java", ""), (G + "PortalGunGameTests.java", ""), ("docs/modpack/portal-gun-portais.md", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Grab rule behind the two pack constants", type="internal", files="`GrabRule`, `GrabRuleTest`, `portal-gun-portais.md` § Agarrar",
        text=("`PG/mod_PortalGun.java:811-975` and `:1036-1087`. Spec section `## Agarrar`. `GrabRule` holds the constants `GRAB_ENTITY_MODE = 0`, `GRAB_BLOCK_WHITELIST = true`, "
        "`GRAB_BLOCK_LIST` (an empty set of block ids), `GRAB_BLOCK_MODE = 1`, `REACH = 4.0`, `HOLD_DISTANCE = 3.0`, `FACTOR = 0.5`, and these functions, each taking the "
        "option as a parameter so the test can pass other values (owner decision: the pack values are literal and the whole rule is written and tested behind them):\n"
        "- `canGrabEntity(int mode, Kind kind, boolean isVehicle, boolean gunInHand)` with `enum Kind` naming what the original tells apart (grabbed block, cube, radio, "
        "turret, bouncy turret, pedestal, pellet, painting, other living, other): a vehicle never; pedestal, pellet and painting never; a grabbed block always; the three "
        "modes as `:892-913` reads them; a bouncy turret never; the gun is needed except for a cube or the radio. With mode 0 only a grabbed block is grabbable.\n"
        "- `canGrabBlock(boolean whitelist, Set<String> list, String blockId, boolean bedrock, boolean ownBlock, boolean hasBlockEntity, boolean fullCube, boolean special)` "
        "(`:824-857`; `special` = glass, glowstone, cake or TNT, which the original accepts besides full cubes; `ownBlock` = a block of this mod, never): with the whitelist "
        "on, only a listed id; a block with a block entity only when listed.\n"
        "- `holdPoint(px, py, pz, lookX, lookY, lookZ)` (3 blocks along the look from the player's position), `mustSnap(distance)` (farther than 3 from the point: the "
        "held thing jumps to the player), `speed(target, centre)` = (target - centre) x `FACTOR` per axis (the original multiplied by the frame's partial tick on every "
        "frame; ours runs on the server tick with its mean, recorded as a deviation), `throwPush(dx, dz)` (0.2 away from the player horizontally and 0.2 up; never for a "
        "living thing).\n"
        "Tests: `packValuesGrabOnlyAGrabbedBlock` (every `Kind` with mode 0; every block case with the whitelist on and empty), one test per mode 1, 2, 3 from the "
        "reference, whitelist off accepts a full cube and refuses bedrock, a listed block with a block entity is accepted, the hold point and speed for one stepped example."),
        acc=unit(TR + "GrabRuleTest.java", "packValuesGrabOnlyAGrabbedBlock", cls("portalgun.rule", "GrabRuleTest")) + " && grep -q '^## Agarrar' docs/modpack/portal-gun-portais.md"),
    dict(title="Moon rule: aim, countdown, pull, arrival", type="internal", files="`MoonRule`, `MoonRuleTest`, `portal-gun-portais.md` § Portal lunar",
        text=("`PG/mod_PortalGun.java:560-574`, `:1921-1990`; `PG/Portal_TileEntityPortal.java:623-781`, `:856-880`, `:917-973`. Spec section `## Portal lunar` (whole "
        "behaviour, including what wave W3 builds: opening 60 ticks after the shot, linking to the other colour of the pair, the suction, the arrival).\n"
        "- `aimed(double f, float yaw, float pitch)`: `f` is the celestial fraction, 0 at noon and 0.5 at midnight; in 26.4 the caller passes "
        "`EnvironmentAttributes.SUN_ANGLE / 360` (`api.md`), the overworld test and the 300-block free ray stay with the caller. True when `f` is within 0.26 … 0.74, the "
        "yaw is inside the window around the moon's side (the window's half-width grows with `f` as `:1930-1950` steps it; before midnight the moon is on one side, after "
        "on the other) and the pitch is within 2.5 of `(min(f, 1 - f) - 0.26) / 0.26 x -94 - 4`.\n"
        "- constants `COUNTDOWN = 60`, `PICKS = 15`, `RADIUS = 7.5`, `ENTITY_SCAN_ODDS = 15`, `SMOKE_ODDS = 30`, `ARRIVAL = 1.0`, `PLAYER_LIFT = 400`, `PLAYER_RISE = 1.0`, "
        "`PLAYER_FALL_DISTANCE = -250`, `PLAYER_DAMAGE = 20`, `ZOOM_IN = 9`, `ZOOM_OUT = 21`.\n"
        "- `pick(set, type, rx, ry, rz)`: the offset of one suction pick from three random integers 0 … 8, signed so that it lies in the half-space in front of the "
        "portal (ceiling: below; floor: above; wall: the side it faces), or none when it is farther than 7.5 from the cell centre.\n"
        "- `pull(dx, dy, dz, vx, vy, vz)`: the pulled thing's new speed: first (d - v) / 10 per axis, then that vector times 7.5 / distance (distance 0 counts as 0.01 of "
        "the radius); the original sets the speed, it does not add.\n"
        "Tests: `midnightAimIsStraightUp` (f = 0.5: pitch target -90.77 from the formula, accepted at -90 and refused at -85), the window edges at f = 0.26 and 0.74, "
        "daytime refused, three picks (inside, outside the radius, wrong side), two `pull` steps stepped in jshell."),
        acc=unit(TR + "MoonRuleTest.java", "midnightAimIsStraightUp", cls("portalgun.rule", "MoonRuleTest")) + " && grep -q '^## Portal lunar' docs/modpack/portal-gun-portais.md"),
    dict(title="Spawner rule: cells, type, redstone edges, screen grid", type="internal", files="`SpawnerRule`, `SpawnerRuleTest`, `portal-gun-portais.md` § Criador de portais",
        text=("`PG/Portal_ItemPortalSpawner.java:22-235`, `PG/Portal_TileEntityPortal.java:151-177`, `:786-846`, `:302-348`, `PG/Portal_GuiPortalSpawner.java:13-90`. Spec "
        "section `## Criador de portais`. Reuse part 1's types (`PortalPlane`, `PlacementRule.Pos`, `PortalColour`, `PortalChannel`).\n"
        "- `cells(face, clicked, playerYaw, free)`: the two cells a spawner takes and which is the top one. Floor and ceiling: the first cell is the one against the "
        "clicked face; the second lies in the quarter-turn direction of the player's yaw (`floor((yaw + 180) x 4 / 360 - 0.5) & 3`: 0 -> x+1, 1 -> z+1, 2 -> x-1, 3 -> "
        "z-1) and, when that is not free, on the opposite side, the first cell then being the top. Wall: the clicked cell is the top and the second is below; when "
        "that is not free, above. A cell that already is a spawner is not free.\n"
        "- `plane(face, yawDirection)`: set and type of the portal it will open: floor and ceiling by yaw direction 0 -> 2, 1 -> 3, 2 -> 4, 3 -> 1 (not the shot's "
        "mapping: the item puts the second cell on the opposite x side); walls by side like the shot.\n"
        "- `Edge onSignal(boolean wasPowered, boolean powered, boolean closeWhenCut)`: rising edge -> OPEN (the caller replaces a different portal standing in the two "
        "cells), falling edge -> CLOSE only when the option is on, else NONE. Defaults: `closeWhenCut = true`, colour blue, channel `def`.\n"
        "- `choice(int button)`: the eight screen buttons, 0 … 7 left to right, top row first: top row blue, bottom row orange; columns `def`, `coop_a`, `coop_b`, `self`.\n"
        "Tests: `floorSpawnerPicksTheCellByYaw` (four yaws), the fallback side, wall below then above, the two type tables row by row, the three edges, the eight choices."),
        acc=unit(TR + "SpawnerRuleTest.java", "floorSpawnerPicksTheCellByYaw", cls("portalgun.rule", "SpawnerRuleTest")) + " && grep -q '^## Criador de portais' docs/modpack/portal-gun-portais.md"),
    dict(title="Placement: a floor near a pedestal, a support read one block lower", type="contract", files="`PlacementRule.Cells`, `PlacementRuleTest.Grid`, `PortalNetwork.cellsOf`, `PortalNetwork.SUPPORT_BELOW`, `PortalNetwork.closeColour`",
        text=("`PG/Portal_BlockPortal.java:79-115`. `PlacementRule.Cells` (`" + R + "PlacementRule.java:83`) gains two questions: `boolean pedestalNear(int x, int y, int z)` "
        "(a standing gun pedestal within 0.4 of the point x + 0.5, y, z + 0.5) and `boolean readsSupportBelow(int x, int y, int z)` (the block there hands the support "
        "question to the block under it; in the original that block is the checkpoint, not the launch plate as the pending file said). The rule: a floor cell with a "
        "pedestal near refuses the portal; where the support test reads a cell that answers `readsSupportBelow`, it reads the cell one lower instead. Both implementers "
        "change: the test's `Grid` (`" + TR + "PlacementRuleTest.java:123`, new setters) and the anonymous class of `PortalNetwork.cellsOf` (`" + M + "PortalNetwork.java:268`): "
        "`readsSupportBelow` = the state is in the block tag `good-old-times:portal_support_below`, declared here as `public static final TagKey<Block> SUPPORT_BELOW` "
        "(no tag file yet: an absent tag is empty; wave W3 adds the checkpoint through `CoreData.blockTag`); `pedestalNear` returns false until wave W3 (lane `moon`) "
        "asks the world, since the pedestal is born in W2. Section `## Superfície válida` of the spec gains both rules. Tests in `PlacementRuleTest`: "
        "`floorNearAPedestalRefusesAPortal`, `supportIsReadBelowAMarkedBlock`, and the existing ones green unchanged. Also in `PortalNetwork`: `public void closeColour(ServerLevel "
        "level, ChannelKey key, PortalColour colour)`, closing only that colour's portal of the pair exactly as `closeKey` closes each (consumer: the dissolving field of "
        "wave W2, for a single-colour gun), with the gametest `closeColourLeavesTheOtherPortalOpen` appended to `PortalGunGameTests`."),
        acc=unit(TR + "PlacementRuleTest.java", "floorNearAPedestalRefusesAPortal", cls("portalgun.rule", "PlacementRuleTest")) + " && grep -q 'SUPPORT_BELOW' " + M + "PortalNetwork.java && grep -q 'closeColourLeavesTheOtherPortalOpen' " + G + "PortalGunGameTests.java && " + TYPECHECK + " && " + GAMETEST),
    dict(title="A shot at vine or short grass opens nothing", type="internal", files="`PortalProjectileEntity.tick`, `PortalGunGameTests`",
        text=("`PG/Portal_EntityPortalBall.java:113-117`: when the block the shot hits is a vine or the 1.2.5 tall-grass block (today `SHORT_GRASS`, `FERN` and "
        "`DEAD_BUSH`), the original opens no portal and plays nothing. Read first what `" + M + "PortalProjectileEntity.java` does today with a block without collision "
        "(its ray's `ClipContext`) and what `docs/modpack/portal-gun.md` section `## Projétil` says: the original's ray stopped at these plants. Make the shot end at "
        "such a block with no portal, no sparks and no sound, and add the sentence to that spec section's neighbour in `portal-gun-portais.md` (`## Onde abre`; "
        "`portal-gun.md` belongs to lane `base` in this wave). If the spec of part 1 already states a different, decided behaviour for plants, stop with a QUESTION. "
        "Gametests in `PortalGunGameTests` (append at the end, reuse its helpers): `shotAtShortGrassOpensNothing` (grass on a stone floor, shot straight down: no portal "
        "block in the cell, the grass still there), `shotAtVineOpensNothing`."),
        acc=game(G + "PortalGunGameTests.java", "shotAtShortGrassOpensNothing", "shotAtVineOpensNothing")),
    ])

DOC = "docs/modpack/portal-gun-dispositivos.md"
devices = dict(name="rules-devices", wave=1, kind="structural", est="~3 h",
    context=rule_lane("rules-devices", "the gun pedestal, the dissolving field, the launch plate, the checkpoint, and the cubes with their vent.") +
        " The spec doc `" + DOC + "` is new: start it with the source line (Portal Gun 1.2.5v1 of the pack, read as spec; names and look ours; sounds the original files) "
        "and one `##` section per device, in Portuguese; the boots, the indicator, the radio and the discs get their sections too (short, from `proto/notes.md`), since "
        "no rule class of this lane covers them: fall boots = diamond-tier boots that never wear (armour 3) and clear the fall distance every tick, crafted from two single "
        "boots; indicator = a thin wall plate lit while the block behind it is powered; radio = a small box that plays 22 one-second pieces in a loop while on; discs = "
        "three jukebox discs.",
    owns=[(R + n + ".java", "") for n in ["PedestalRule", "FieldRule", "PlateRule", "CheckpointRule", "CubeRule"]] +
        [(TR + n + "Test.java", "") for n in ["PedestalRule", "FieldRule", "PlateRule", "CheckpointRule", "CubeRule"]] + [(DOC, "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Pedestal rule", type="internal", files="`PedestalRule`, `PedestalRuleTest`, spec § Pedestal",
        text=("`PG/Portal_ItemAPG.java:22-56`, `PG/Portal_EntityAPG.java:24-327`. Constants: size 0.4 x 1.4, `TURN = 1.5` degrees a tick, `FIRE_AT = 20`, `CYCLE = 80`, "
        "`HITS = 5`, `HIT_WINDOW = 20`, `GIVE_DISTANCE = 1.75`, `FIRE_VOLUME`/`TURN_VOLUME` are in `PortalGunSounds`. Functions: `canPlace(topFace, supportSolidOrGlowstone, "
        "otherPedestalWithin02, cellAboveOpaque, secondCellAboveOpaque)`; `yawAtPlacement(playerYaw)` (quarter turns: `floor(yaw x 4 / 360 + 0.5) & 3`, then x 90 - 90); "
        "`Step step(State)` over `record State(float yaw, boolean hasGun, boolean powered, boolean firing, int firingTimer)`: unpowered and not firing, it turns 1.5 a tick "
        "until the yaw is a multiple of 90 and rests; powered with a gun it turns and, each time the yaw reaches a multiple of 90, starts a firing cycle: firing sound at "
        "tick 0, a shot of the stored gun at tick 20, turn sound at tick 80, then it turns on; powered without a gun it only aligns. `Step` says the new state and which "
        "of the three events happens this tick. `hit(timesHit, sinceLastHit)` -> drops at the fifth hit inside the 20-tick window, the counter clearing when the window "
        "ends; `gives(hasGun, distance)`. Tests: `firingCycleFiresAtTwentyAndTurnsAtEighty` (step 200 ticks from yaw 0, powered, with a gun: events at the stepped ticks), "
        "rest at a quarter turn when unpowered, the four placement yaws, five hits in and out of the window."),
        acc=unit(TR + "PedestalRuleTest.java", "firingCycleFiresAtTwentyAndTurnsAtEighty", cls("portalgun.rule", "PedestalRuleTest")) + " && grep -q '^## Pedestal' " + DOC),
    dict(title="Dissolving field rule", type="internal", files="`FieldRule`, `FieldRuleTest`, spec § Campo de desintegração",
        text=("`PG/Portal_BlockFizzler.java:65-210`, `:212-359`, `:361-517`. Constants `REACH = 13`, `FIELD_MODE = 1` (portals only), `CUBE_MODE = 0`, `POWERED = false`. "
        "Functions over a small `interface Row { Cell at(int steps); }` with `enum Cell { EMPTY (air, fire, snow layer), EMITTER_SAME_AXIS, OTHER }`: `span(Row)` = the "
        "number of cells to fill between an emitter and a facing emitter of the same axis found within 13 steps through empty cells, or none (anything else on the way, or "
        "nothing within 13); `emitterStays(solidOnEitherSideAlongAxis)`; `fieldStays(fieldOrEmitterOnBothSides)` (breaking one collapses the row cell by cell); "
        "`closes(Single gunSingle, PortalColour colour)` = which portals of a carried gun's pair a crossing closes: both, or only its colour for a single-colour gun "
        "(`GunRule.Single` of part 1). The spec lists what the pack values switch off (items, creatures, cubes and the radio are untouched) as 'desligado no pacote'. "
        "Tests: `fieldFillsTheGapBetweenTwoFacingEmitters` (gap 0, 1, 12, 13 found; 14 not; blocked by a stone), emitter and field survival, `closes` for the three "
        "single values."),
        acc=unit(TR + "FieldRuleTest.java", "fieldFillsTheGapBetweenTwoFacingEmitters", cls("portalgun.rule", "FieldRuleTest")) + " && grep -q '^## Campo de desintegração' " + DOC),
    dict(title="Launch plate rule", type="internal", files="`PlateRule`, `PlateRuleTest`, spec § Plataforma de salto",
        text=("`PG/Portal_ItemAFP.java:24-164`, `PG/Portal_TileEntityAFP.java:17-528`, `PG/Portal_GuiAFP.java:14-113`. Two cells like a portal; reuse `PortalPlane` (set 0 "
        "ceiling, 1 floor, 2 wall; type 1 … 4). Constants: `DEFAULT_HORIZONTAL = 3`, `DEFAULT_VERTICAL = 3`, `MAX = 5`, `LIFT_FLOOR = 0.12`, `LIFT_WALL = 0.3501`, "
        "`ANIMATION = 40`. Functions: `secondCell(face, clicked, playerYaw, playerPitch)` (floor and ceiling: by the yaw direction as the spawner, no fallback; wall: above "
        "when the player looks up, pitch < 0, else below); `plane(face, yawDirection)` (the shot's mapping: 0 -> 4, 1 -> 3, 2 -> 2, 3 -> 1; walls 2 -> 3, 3 -> 1, 4 -> 2, "
        "5 -> 4); `canStay(supportOpaqueOnItsSide, inLiquid, floor, pedestalNear)`; `suitable(...)` = the entry test of `:364-422` (floor: within 0.45 of the centre and "
        "feet at most 0.15 above the cell, or falling into it); `Launch launch(set, type, horizontal, vertical, living)`: horizontal speed `(living ? 1.0 : 0.33) x "
        "horizontal x 0.98` along the plate's type (type 1 -z, 2 -x, 3 +z, 4 +x; a wall plate of type 1 or 3 pushes the other way), vertical `(living ? 0.5 : 0.36) x "
        "vertical`, downward for a ceiling plate; an entity standing on a floor or wall plate is first lifted and launched on the next contact; `needsPowerMet(needsPower, "
        "powered)`; `axisUnused(set, horizontalAxis)` (a wall plate has no horizontal strength and a floor or ceiling plate no vertical 0: the screen shows a disabled "
        "\"-\" there). Tests: `livingThingLaunchSpeeds` (3, 3 on a floor plate of each type: stepped), an item's speeds, ceiling sign, wall direction, second cell by yaw "
        "and pitch, the two unused-axis cases."),
        acc=unit(TR + "PlateRuleTest.java", "livingThingLaunchSpeeds", cls("portalgun.rule", "PlateRuleTest")) + " && grep -q '^## Plataforma de salto' " + DOC),
    dict(title="Checkpoint rule", type="internal", files="`CheckpointRule`, `CheckpointRuleTest`, spec § Ponto de controle",
        text=("`PG/Portal_TileEntityCheckpoint.java:11-135`, `PG/Portal_GuiCheckpoint.java:12-104`, `PG/mod_PortalGun.java:977-1002`, `:1089-1395`. `enum Trigger { OFF, "
        "PLAYERS, LIVING, ANY }` (default OFF), `enum Restore { NONE, INVENTORY, ALL }` (default NONE), options record with defaults `enabled = true`, `restore = NONE`, "
        "`portals = false`, `devices = false`, `message = true`, `trigger = OFF`; `POWER_TICKS = 10`. Functions: `powers(Trigger, List<Kind> column)` over the kinds of "
        "the entities in the column above (player, other living, pedestal, radio, shot, other), faithful to the original including that the last entity of the list "
        "decides; `sameCheckpoint(current, candidate, isCheckpointAt)` = the candidate is the current block or joined to it by an unbroken row of checkpoints at the same "
        "height along x or z (then stepping on it sets nothing); `next(option)` for each screen button's cycle; `restores(Restore)` -> position and rotation always, "
        "inventory for INVENTORY, everything for ALL. Spec: the whole behaviour, including the copy of a neighbour's options at placement, the strong signal into the "
        "block below while powering, the removal of the fresh death drops and the chat line. Tests: `lastEntityOfTheColumnDecides`, each trigger kind, the connected "
        "row (same row, a gap, another height), the three restore modes."),
        acc=unit(TR + "CheckpointRuleTest.java", "lastEntityOfTheColumnDecides", cls("portalgun.rule", "CheckpointRuleTest")) + " && grep -q '^## Ponto de controle' " + DOC),
    dict(title="Cube and vent rule", type="internal", files="`CubeRule` (nested `Vent`), `CubeRuleTest`, spec § Cubos, § Dutos",
        text=("`PG/Portal_ItemWeightedCube.java:90-296`, `PG/Portal_EntityCube.java:30-395`, `PG/Portal_TileEntityCubeDeployer.java:16-104`, `PG/mod_PortalGun.java:505`, "
        "`:551-557`. `enum Kind { WEIGHT, FRIENDLY, PRISM }` with its serial name (`weight`, `friendly`, `prism`); constants `SIZE = 0.925`, `GRAVITY = 0.04`, `DRAG = "
        "0.98`, `HITS = 5`, `HIT_WINDOW = 20`, `HIT_HOP = 0.1`, `LIT_TICKS = 3` (a prism cube stays lit 3 ticks after the last beam), `HEAL_PERIOD = 100`, `HEAL = 1`, "
        "`HEARTS = 11`. Functions: `fall(vy)` (gravity then drag, as the original orders them), `landed(vx, vz, random)` (the damping on the ground when not bouncy), "
        "`bounce(random…)` (a bouncy cube's random speed on contact, as `:116-284`), `hit(timesHit, sinceLastHit)`, `placementYaw(playerYaw)` (nearest quarter turn, "
        "plus 0.1), `becomesFriendly(kind, holdsPoppy)`. Nested `Vent`: `OPEN_AT = 0`, `RELEASE_AT = 10`, `CLOSE_AT = 25`, `REFILL_AT = 50`; `Step step(timer, powered, "
        "wasPowered, releasedAlive)`: a rising edge while idle destroys the cube released before and starts the cycle (open sound at 0, the stored cube falls at 10, close "
        "sound at 25, a new stored cube at 50, idle again); while powered and idle, a destroyed released cube starts a new cycle; the timer is not saved (a reload "
        "restarts idle). Tests: `ventCycleOpensReleasesClosesRefills`, twenty ticks of free fall stepped in jshell, five hits, the poppy, the yaw snap."),
        acc=unit(TR + "CubeRuleTest.java", "ventCycleOpensReleasesClosesRefills", cls("portalgun.rule", "CubeRuleTest")) + " && grep -q '^## Cubos' " + DOC),
    ])

DE = "docs/modpack/portal-gun-energia.md"
DT = "docs/modpack/portal-gun-torretas.md"
energy = dict(name="rules-energy", wave=1, kind="structural", est="~3.5 h",
    context=rule_lane("rules-energy", "the energy pellet, the heat beam, the turrets and their bullet.") + " Two new spec docs, Portuguese, each starting with the "
        "source line (Portal Gun 1.2.5v1 of the pack, read as spec; names and look ours; sounds the original files): `" + DE + "` (pellet, beam) and `" + DT + "`.",
    owns=[(R + n + ".java", "") for n in ["PelletRule", "BeamRule", "TurretRule", "TurretCycle", "BulletRule"]] +
        [(TR + n + "Test.java", "") for n in ["PelletRule", "BeamRule", "TurretRule", "TurretCycle", "BulletRule"]] + [(DE, ""), (DT, "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Pellet rule", type="internal", files="`PelletRule`, `PelletRuleTest`, `portal-gun-energia.md` § Esfera de energia",
        text=("`PG/Portal_TileEntityHEP.java:5-131`, `PG/Portal_EntityHEP.java:29-536`. Constants: `SPEED = 0.2751`, `SIZE = 0.4`, `START_GAP = 0.001`, `MAX_BOUNCES = 10`, "
        "`MAX_DISTANCE = 300`, `MAX_TICKS = 1200`, `FADE = 15`, `CHARGE = 10`, `LAUNCH_ENDS = 20`, `REFIRE = 20`, `HUM_PERIOD = 2`, `HUM_PIECES = 17`, `CATCH_SPEED = 0.1`, "
        "`KILL_MODE = 1` (health to 1, then 20 damage), `CAN_BE_RELEASED = true`. Functions: `bounce(vx, vy, vz, faceAxis)` (the axis of the face hit flips); `dies(bounces, "
        "distanceFromLauncher, ticks, inWater, inLava)`; `caught(speedIntoFace, catcherActive)` (a catcher takes a pellet moving into its face faster than 0.1 when it holds "
        "none); `launcher(timer, powered, wasPowered, pelletAlive, refire)`: the launcher's step: a rising edge charges (launch sound at 0), the pellet leaves at 10, "
        "the launch ends at 20; 20 ticks after its pellet ends it fires again while still powered; `nextHum(piece)` (1 … 17, wrapping; one piece every second tick); "
        "`bounceOffCube(...)` as `:403-521`. Spec: everything, with the fixed exit heights through a portal and the list of what a pellet ignores (items, arrows, the "
        "pedestal). Tests: `pelletDiesAfterTenBouncesOrThreeHundredBlocks`, the launcher timeline tick by tick, the three face flips, the catch threshold, the hum wrap."),
        acc=unit(TR + "PelletRuleTest.java", "pelletDiesAfterTenBouncesOrThreeHundredBlocks", cls("portalgun.rule", "PelletRuleTest")) + " && grep -q '^## Esfera de energia' " + DE),
    dict(title="Beam rule: the segment walk", type="internal", files="`BeamRule`, `BeamRuleTest`, `portal-gun-energia.md` § Feixe térmico",
        text=("`PG/Portal_TileEntityTDB.java:22-468`. Constants: `SEGMENTS = 21`, `LENGTH = 39.99`, `TIMEOUT = 5`, `PUSH = 0.25`, `FLASH = 10`, `DOES_DAMAGE = 0`, `MARGIN = "
        "0.3` (how much an entity's box grows for the beam). `BeamRule.walk(Start, World)` returns the list of segments (`record Segment(from, to)`) and the list of "
        "effects, asking a small `interface World` for what only the game knows: `Hit trace(from, direction, length)` (the first block on the way and its face), "
        "`List<Touched> entities(from, to)` (each with distance, kind and whether it stops the beam), `Optional<Exit> portal(hit)` (the linked, non-moon portal whose "
        "cell the hit face borders: where and in which direction the beam goes on, mapped as `:227-298`), `Optional<Exit> prism(entity)` (a prism cube not used yet in "
        "this walk: the beam goes on from its centre along its own yaw and pitch), `Target target(hit)` (receiver, sensor or neither). Per segment, as the original "
        "orders it: the nearest stopping entity cuts the segment (non-living solid entities, turrets and the radio stop it; items, arrows and pellets do not); every "
        "entity crossed before that point gets its effect (turret: set on fire 8 s; other living thing on the ground, not the radio: burn sound, pushed sideways 0.25 x "
        "(position - hit point), hurt flash, no damage; pellet: ended); then the end decides: prism -> next segment; portal -> next segment; receiver or sensor -> "
        "activated for 5 ticks and the walk ends (a receiver ends it without the end spark); anything else -> end spark. `direction(facing)` for the six emitter "
        "facings; `Receiver.step(active, timeout)` (counts down, switches off at 0; ours saves the timeout: the original did not, and a receiver saved active never "
        "switched off). Tests with a scripted `World`: `beamStopsAtTheFirstBlock`, `beamNeverWalksMoreThanTwentyOneSegments` (two facing portals), a prism turn, a "
        "receiver, a turret before a wall, a pellet crossed, the receiver timeout."),
        acc=unit(TR + "BeamRuleTest.java", "beamNeverWalksMoreThanTwentyOneSegments", cls("portalgun.rule", "BeamRuleTest")) + " && grep -q '^## Feixe térmico' " + DE),
    dict(title="Turret rule: who is a target, sight, turning", type="internal", files="`TurretRule`, `TurretRuleTest`, `portal-gun-torretas.md` § Alvo",
        text=("`PG/Portal_EntityTurret.java:54-105`, `:567-592`, `:684-855`. `enum Kind { GUARD, SINGING, FAULTY }` (serial `guard`, `singing`, `faulty`); constants `MODE = "
        "2`, `RANGE = 20`, `NEAR = 5`, `CONE = 0.3 x pi` radians either side of the body's facing (54 degrees), `HEAD_LIMIT = 40` degrees from the body, `TURN = 10` degrees "
        "a tick, `SCAN_PERIOD = 10`, `DIFFERENT_CHANCE = 10` (a guard turret item places a singing one 1 time in 11), `SEES_THROUGH_PORTALS = true`, `SEES_THROUGH_GLASS = "
        "0`, `DROPS = true`, `EXPLOSION = 15` (power = 15 / 10 in integers = 1), `SIZE` 0.5 x 1.4, eye 0.98. Functions: `attacks(int mode, Target)` over `enum Target { "
        "PLAYER, TAMED_PET, OTHER_LIVING, NOT_LIVING }`: with mode 2 never a player nor a tamed pet, every other living thing; the other modes as `:567-592`; "
        "`inCone(bodyYaw, dx, dz)`; `nearest(List<Candidate>)`; `aim(yaw, pitch, targetYaw, targetPitch, bodyYaw)` = one tick of turning, clamped to the body +- 40; "
        "`placesSinging(kindOfItem, roll)`; `placementYaw(playerYaw)` (nearest 45 degrees; a singing one placed from a guard item faces the other way). The sight through "
        "a pair of wall portals (`:684-855`) is described in the spec and built in wave W3. Tests: `packModeNeverTargetsPlayersOrPets`, the cone edges at 53 and 55 "
        "degrees, the head clamp, the 1-in-11 roll, the nearest of three."),
        acc=unit(TR + "TurretRuleTest.java", "packModeNeverTargetsPlayersOrPets", cls("portalgun.rule", "TurretRuleTest")) + " && grep -q '^## Alvo' " + DT),
    dict(title="Turret cycle: states, timers, voices, song", type="internal", files="`TurretCycle`, `TurretCycleTest`, `portal-gun-torretas.md` § Estados, § Vozes, § Canção",
        text=("`PG/Portal_EntityTurret.java:163-499`, `:998-1039`, `:1091`. `TurretCycle.step(State, Inputs)` returns the new state and the events of the tick (`enum Event`: "
        "open sound, close sound, fire a pair of bullets, and one per voice family), with `State` = retraction 0 … 10 (closed … open), mode (idle, has target, searching), "
        "timers; `Inputs` = kind, target visible, someone within 5, grabbed, launched, shot at by a turret, burning, under water, random rolls passed in. Guard: a target "
        "opens it (open sound and the deploy voice); at retraction 10 it aims and fires a pair of bullets every 2 ticks, alternating the upper and lower barrels; target "
        "lost: 120 ticks of search in five 20-tick looks (yaw offsets -15, +20, +15, -20, 0 and pitch -10, 15, -10, 20, 0 from the body), then it closes (close sound and "
        "the retire voice). Faulty: the same motions with its own voices, never a bullet (a dry-fire voice 1 time in 61 while it would fire). Singing: never opens to "
        "fire; `sings(neighboursSeenWithin5, playerWithin75)` is true with exactly three other live singing turrets in sight within 5 blocks and a player within 75; "
        "after 40 ticks of that the song starts and is started again every 2400 ticks; otherwise a chatter voice 1 time in 600 while something is around. Timers: "
        "`BURN_FUSE = 30` (on fire: the on-fire voice at tick 5, explosion after tick 29), `DROWN = 40` (under water, air below 40: the drowning voice at once, dead "
        "without drop after 40 ticks), `KNOCK_SPEED = 0.15` (moved faster than that on the ground: knocked over), `bounces(roll)` 4 … 9 for a turret given cyan dye. "
        "`voice(Kind, Moment)` maps each moment (found, lost, retire, deploy, pickup, around, shot at, launched, on fire, drowning, disabled, intro, death, chatter, dry "
        "fire) to the event name of `PortalGunSounds` (names in `" + IMPL + "/PLAN.md` section Sounds: `turret_voice_…`, `faulty_voice_…`, `singing_voice_…`), or none where "
        "the original says nothing. Tests: `guardOpensFiresSearchesAndCloses` (a scripted run: target for 30 ticks, then none for 140: the events at the stepped ticks), "
        "the faulty turret never fires, the song condition (2, 3 and 4 neighbours; player at 74 and 76), the fuse, the voice table row by row."),
        acc=unit(TR + "TurretCycleTest.java", "guardOpensFiresSearchesAndCloses", cls("portalgun.rule", "TurretCycleTest")) + " && grep -q '^## Vozes' " + DT),
    dict(title="Bullet rule", type="internal", files="`BulletRule`, `BulletRuleTest`, `portal-gun-torretas.md` § Bala",
        text=("`PG/Portal_EntityBullet.java:26-268`. Constants: size 1/16 x 1/32, `DAMAGE = 2`, `LIFE = 7` ticks (`ceil((RANGE + 5) / 4)` with the range 20), `SPREAD = "
        "0.0075`, `SIDE = 0.23`, `FRIENDLY_FIRE_TICKS = 60`. Functions: `barrel(bodyYaw, index)` for the four barrels (left and right of the body's facing, two heights, "
        "as `:40-55`); `direction(yaw, pitch, gaussX, gaussY, gaussZ)` and its speed; `pair(shotNumber)` = which two barrels fire (1 and 3, then 2 and 4). Tests: "
        "`fourBarrelsSitBesideTheBody` (body yaw 0 and 90, stepped), life 7, the alternation, a direction with zero spread."),
        acc=unit(TR + "BulletRuleTest.java", "fourBarrelsSitBesideTheBody", cls("portalgun.rule", "BulletRuleTest")) + " && grep -q '^## Bala' " + DT),
    ])
LANES = [portal, devices, energy]
