from pl import *

W2 = ("Waves W1 and W2 already merged: names, textures, sounds (`PortalGunSounds`), the pure rules in `" + R + "`, the spec docs under `docs/modpack/portal-gun*.md`, and every "
    "device's server side: `PortalGunGrab` (grabbed block, `GrabHolding`), the portal spawner in `PortalGun`, `PortalGunGear` (pedestal, boots), `PortalGunFixtures` (field, "
    "indicator, launch plate), `PortalGunCubes` (cube, vent, radio, discs), `PortalGunPellet`, `PortalGunBeam`, `PortalGunTurrets`. Read the classes an item names before "
    "changing them; the rule classes and the spec are the only source of numbers (a missing number is a QUESTION). Do not edit `PortalGun.java`, `PortalGunData.java`, "
    "`EntryPointsTest` or any `fabric.mod.json`. ")
def ctx(what):
    return "Portal Gun 1.2.5v1, part 2 of 3 (execution 32 `portalgun-devices`): " + what + " " + W2 + RULES + " " + REF

TEXDIR = A + "textures/entity/portalgun/"
PAIR_CP = ("`FixturePayloads.CheckpointOpen` and `FixturePayloads.CheckpointSet` (wave W2 declared both and registered their types: position, enabled, restore ordinal, "
    "portals, devices, message, trigger ordinal)")

moon = dict(name="moon", wave=3, kind="structural", est="~3.5 h",
    context=ctx("the moon portal (a shot aimed at the moon opens, 60 ticks later, a portal of that colour 'in space'; the pair's other portal then pulls blocks and creatures "
        "in) and the three places where part 1's shot and placement cite a device. This lane changes part 1's network, block entity, actions and shot: every existing "
        "gametest stays green."),
    owns=[(M + "PortalNetwork.java", ""), (M + "PortalBlockEntity.java", ""), (M + "PortalGunActions.java", ""), (M + "PortalProjectileEntity.java", ""), (M + "MoonPull.java", ""),
        (C + "PortalGunZoom.java", ""), (G + "PortalGunGrabGameTests.java", "")],
    may=[], union=UNION_IDS, pair="—",
    items=[
    dict(title="Moon portal in the network, opened by an aimed shot", type="contract", files="`PortalNetwork` (`moon` entry, `openMoon`, `moonLinked`), `PortalBlockEntity` (`moon_link`), `PortalGunActions.fire`, `PortalGunGrabGameTests`",
        text=("`PG/mod_PortalGun.java:560-574`, `:698-703`, `:1921-1990`, `PG/Portal_TileEntityPortal.java:577-593`; rule `MoonRule`; spec `portal-gun-portais.md` section "
        "Portal lunar. A moon portal is a portal of a pair and colour with no cells. Saved network entry (contract): one more optional field `moon` (default false), so a "
        "world saved by part 1 loads unchanged; the linked ground portal's block entity saves and syncs an optional `moon_link` (default false). `openMoon(level, key, "
        "colour)` replaces the pair's portal of that colour (closed as any portal) and links the other colour's portal to it; it closes like any portal (reset, a new "
        "shot of its colour, the dissolving field) and counts as open in `mask`; `linkOf` answers empty for a cell whose link is the moon (nothing travels to it by the "
        "normal path) and `moonLinked(cell)` answers true. In `PortalGunActions.fire`, after the normal shot is fired: in the overworld, when `MoonRule.aimed(f, yaw, "
        "pitch)` with `f = SUN_ANGLE / 360` (`level.environmentAttributes().getDimensionValue(EnvironmentAttributes.SUN_ANGLE)`, `api.md`) and a 300-block ray along the "
        "look, fluids included, hits nothing, the server opens the moon portal `MoonRule.COUNTDOWN` ticks later (pending openings by player, dropped on disconnect). "
        "First gametest of the item: set the overworld clock to midnight (`docs/fabric-delta/26.4.md:133` shows how a test sets the clock) and read `SUN_ANGLE`: if it "
        "is not 180, stop with a QUESTION (the rule's `f` would not be the original's). Gametests in `PortalGunGrabGameTests` (set `maxTicks`): "
        "`midnightSunAngleIsHalfATurn`, `shotAtTheMoonOpensAMoonPortalAfterTheCountdown`, `moonPortalLinksTheOtherColour`, `daytimeShotOpensNoMoonPortal`, "
        "`networkSavedWithoutTheMoonFieldStillDecodes`."),
        acc=game(G + "PortalGunGrabGameTests.java", "midnightSunAngleIsHalfATurn", "shotAtTheMoonOpensAMoonPortalAfterTheCountdown", "networkSavedWithoutTheMoonFieldStillDecodes")),
    dict(title="Suction of the moon-linked portal", type="internal", files="`MoonPull`, `PortalBlockEntity.serverTick`",
        text=("`PG/Portal_TileEntityPortal.java:623-781`, `:856-880`, `:395-407`. For each cell of a ground portal whose link is the moon, every tick (`MoonPull`, state "
        "kept per portal and never saved): `MoonRule.PICKS` picks with `MoonRule.pick`; a picked cell that is neither air nor bedrock is traced from the portal's "
        "centre and the first block on the way (neither air nor bedrock) is lifted with `GrabbedBlockEntity.lift`, marked `setPulled(true)` and added to the pulled "
        "list, at most one a tick; a picked air cell makes smoke 1 time in `MoonRule.SMOKE_ODDS`, drifting to the portal. One tick in `MoonRule.ENTITY_SCAN_ODDS` (a "
        "random roll): every entity within `MoonRule.RADIUS`, in front of the portal, in line of sight, not a portal shot and not pulled yet joins the list (players "
        "too: `SUCKED_TO_THE_MOON` on). Each tick every pulled thing gets `MoonRule.pull` as its speed; one that is gone or beyond the radius leaves the list. When "
        "either portal closes, the list is cleared and pulled blocks are un-marked: they fall and land as blocks. Cost: at most 30 traces a tick per moon-linked "
        "portal and one entity scan in 15 ticks; say so in a comment. Gametests (set `maxTicks`): `moonLinkedPortalLiftsABlockInFront`, "
        "`pulledCowMovesTowardThePortal`, `closingThePortalLetsPulledBlocksLand`, `blockBehindThePortalIsLeftAlone`."),
        acc=game(G + "PortalGunGrabGameTests.java", "moonLinkedPortalLiftsABlockInFront", "pulledCowMovesTowardThePortal", "closingThePortalLetsPulledBlocksLand")),
    dict(title="Arrival at the moon portal", type="contract", files="`MoonPull` (arrival), `PortalGunActions` (`portal_moon` payload), `PortalGunZoom`, `ids.md`",
        text=("`PG/Portal_TileEntityPortal.java:917-973`. A pulled thing that passes the portal's normal entry test, or comes within `MoonRule.ARRIVAL` of the cell's centre: "
        "anything but a player is removed. A player: health set to 1, then `MoonRule.PLAYER_DAMAGE` generic damage (deadly without protection), moved up "
        "`MoonRule.PLAYER_LIFT`, vertical speed `MoonRule.PLAYER_RISE`, fall distance `MoonRule.PLAYER_FALL_DISTANCE`, and the payload `good-old-times:portal_moon` "
        "(server to client, empty; registered with the others of `PortalGunActions`): the client turns the camera to the moon and runs a forced zoom in over "
        "`MoonRule.ZOOM_IN` ticks and out over `MoonRule.ZOOM_OUT` (`PortalGunZoom`, with part 1's `ZoomRule`). When the player dies of it and the world's spawn point "
        "is within 8 blocks of that ground portal, the moon portal is closed (the original's guard against a loop). `ids.md`: the payload in the sentence of "
        "`### Portal Gun: agarrar e lua`. Gametests (set `maxTicks`; a survival mock player): `cowReachingTheMoonPortalIsRemoved`, `playerReachingItIsLiftedAndHurt`."),
        acc=game(G + "PortalGunGrabGameTests.java", "cowReachingTheMoonPortalIsRemoved", "playerReachingItIsLiftedAndHurt") + " && grep -q 'portal_moon' " + C + "PortalGunZoom.java " + M + "PortalGunActions.java"),
    dict(title="Shots and floors that cite a device", type="internal", files="`PortalGunActions.fire`, `PortalNetwork.cellsOf` (`pedestalNear`), `PortalProjectileEntity.tick`",
        text=("`PG/mod_PortalGun.java:696-697`, `:720-721`; `PG/Portal_BlockPortal.java:84-95`; `PG/Portal_EntityPortalBall.java:507-515`. (a) No shot of either colour while "
        "the player looks at a gun pedestal within 4 blocks (the click then reaches the pedestal). (b) `pedestalNear` of `PortalNetwork.cellsOf`, which answered false "
        "since wave W1, asks the level for a `PortalGunGear.PEDESTAL` entity within 0.4 of the point. (c) A shot that is inside a `PortalGunFixtures.DISSOLVING_FIELD` "
        "cell at any of its steps, checked before that step's ray, ends there with 35 sparks of its colour and `INVALID_SURFACE` at its volume. Gametests: "
        "`noShotWhileLookingAtAPedestal`, `floorBesideAPedestalTakesNoPortal`, `shotDiesInADissolvingField`."),
        acc=game(G + "PortalGunGrabGameTests.java", "noShotWhileLookingAtAPedestal", "floorBesideAPedestalTakesNoPortal", "shotDiesInADissolvingField")),
    ])

links = dict(name="links", wave=3, kind="structural", est="~3.5 h",
    context=ctx("what the devices do to each other and how they cross portals: pellet, turret, cube, launch plate, grabbed block and the things a player can hold."),
    owns=[(R + "TravelRule.java", ""), (TR + "TravelExitTest.java", ""), (M + "PortalTravel.java", ""), (G + "PortalGunGameTests.java", ""), (M + "PelletEntity.java", ""),
        (M + "TurretEntity.java", ""), (M + "CubeEntity.java", ""), (M + "LaunchPlateBlockEntity.java", ""), (M + "LaunchPlateBlock.java", ""), (M + "GrabbedBlockEntity.java", ""),
        (M + "GrabHolding.java", ""), (G + "PortalGunLinksGameTests.java", "")],
    may=[], union=UNION_IDS, pair="—",
    items=[
    dict(title="Through a portal: pellet, bullet, turret, and what never travels", type="contract", files="`TravelRule.Entry`, `TravelRule.exit`, `TravelExitTest`, `PortalTravel`, `PortalGunGameTests` (one call site)",
        text=("`PG/Portal_TileEntityPortal.java:87-95`, `:906-909`, `:1004-1262`. `TravelRule.Entry` (`" + R + "TravelRule.java:55`) gains a `boolean pellet`; its three "
        "builders change with it: `" + M + "PortalTravel.java:75`, `" + TR + "TravelExitTest.java:36` and `:213`, `" + G + "PortalGunGameTests.java:919`. For a pellet the "
        "exit is at the fixed height the original gives it (0.5 into the exit cell, per plane as `:1004-1262`) and its fall state is not reset. `PortalTravel.travels` "
        "also refuses a gun pedestal and an entity someone holds (`GrabHolding.isHeld`). A pellet and a turret bullet make neither the enter nor the exit sound. A "
        "turret keeps the angle between its body and its head: the body yaw turns by the same turn the portal pair gives the entity. `TravelExitTest`: "
        "`pelletLeavesAtTheFixedHeight` (stepped in jshell), and the existing cases green with `pellet = false`. Gametests in `PortalGunLinksGameTests` (set "
        "`maxTicks`): `pedestalAndHeldBlockNeverTravel`, `pelletCrossesAPortalPair`, `turretKeepsItsBodyAngleThroughAPortal`."),
        acc=unit(TR + "TravelExitTest.java", "pelletLeavesAtTheFixedHeight", cls("portalgun.rule", "TravelExitTest"), cls("portalgun.rule", "TravelRuleTest")) + " && " + game(G + "PortalGunLinksGameTests.java", "pedestalAndHeldBlockNeverTravel", "pelletCrossesAPortalPair")),
    dict(title="Pellet against turret, cube, grabbed block and pedestal", type="internal", files="`PelletEntity` (entity hits)",
        text=("`PG/Portal_EntityHEP.java:126-211`, `:403-521`. In the pellet's entity pass: a turret is knocked over (`TurretEntity.knockOver()`) and the pellet goes on, "
        "unless that turret is held: then the pellet turns back and counts a bounce; a cube turns the pellet with `PelletRule.bounceOffCube`, counts a bounce and plays "
        "`PELLET_BOUNCE`; a grabbed block turns it back and counts a bounce; a gun pedestal is ignored like an item. (Until this wave a turret died as any living "
        "thing: its test changes with it.) Gametests in `PortalGunLinksGameTests` (set `maxTicks`): `pelletKnocksATurretOverAndFliesOn`, `pelletBouncesOffACube`, "
        "`pelletIgnoresAPedestal`."),
        acc=game(G + "PortalGunLinksGameTests.java", "pelletKnocksATurretOverAndFliesOn", "pelletBouncesOffACube", "pelletIgnoresAPedestal")),
    dict(title="Turret sight through a pair of wall portals", type="internal", files="`TurretEntity` (target search)",
        text=("`PG/Portal_EntityTurret.java:684-855` (`TurretRule.SEES_THROUGH_PORTALS` on). Besides the direct search, a guard or faulty turret looks through each linked "
        "wall portal within its range and cone: candidates on the other side, within the range counted through the portal and in line of sight from the exit portal, "
        "are targets; the turret then aims at the portal point the original aims at. Floor and ceiling portals are not looked through, as in the original. Gametests "
        "(set `maxTicks`): `guardSeesACowThroughAPairOfWallPortals` (the cow is behind a wall, reachable only through the pair: the turret opens), "
        "`guardDoesNotSeeThroughAnUnlinkedPortal`."),
        acc=game(G + "PortalGunLinksGameTests.java", "guardSeesACowThroughAPairOfWallPortals", "guardDoesNotSeeThroughAnUnlinkedPortal")),
    dict(title="Cube and launch plate against the other devices", type="internal", files="`CubeEntity` (push), `LaunchPlateBlockEntity`/`LaunchPlateBlock` (who is launched), `GrabbedBlockEntity` (landing)",
        text=("`PG/Portal_EntityCube.java:116-284` (the turret part), `PG/Portal_TileEntityAFP.java:283-356`, `PG/Portal_EntityBlock.java:89-191` (the plate part). A cube "
        "that comes down on a turret (the contact the original tests: the cube's box against the turret's top) knocks it over. The launch plate never launches a gun "
        "pedestal nor an entity someone holds; a turret launched by a floor or wall plate says its launched voice (`setLaunched()`); `PlateRule.canStay`'s 'pedestal "
        "near' is now asked of the level (a floor plate beside a pedestal cannot be placed and leaves). A flying grabbed block that reaches a plate cell which would "
        "launch it is not turned back into a block there: it is launched. Gametests (set `maxTicks`): `cubeDroppedOnATurretKnocksItOver`, "
        "`plateLaunchesATurretAndItSpeaks`, `plateIgnoresAPedestal`, `flyingBlockIsLaunchedByAPlateInsteadOfLanding`."),
        acc=game(G + "PortalGunLinksGameTests.java", "cubeDroppedOnATurretKnocksItOver", "plateIgnoresAPedestal", "flyingBlockIsLaunchedByAPlateInsteadOfLanding")),
    dict(title="Holding the other devices, behind the pack constants", type="internal", files="`GrabHolding` (kinds, orientation)",
        text=("`PG/mod_PortalGun.java:860-975`. `GrabHolding` maps every entity to its `GrabRule.Kind` (cube, radio, turret, bouncy turret, pedestal, pellet, painting, "
        "grabbed block, other living, other), so the full rule runs; with the pack constants the answers do not change (only a grabbed block is held). With the "
        "gametest override set to another entity mode: a cube and the radio are grabbed and stay held without the gun in hand; a held cube takes the player's yaw; a "
        "held radio faces the player (yaw - 180); a held turret opens, says its pickup voice (`pickedUp()`) and is not knocked over by being moved; a bouncy turret, "
        "a pedestal and a pellet are never grabbed. Gametests: `packOptionsRefuseACube`, `withAnotherEntityModeACubeIsHeldWithoutTheGun`, `heldTurretOpensAndSpeaks`, "
        "`pedestalAndPelletAreNeverGrabbed`."),
        acc=game(G + "PortalGunLinksGameTests.java", "packOptionsRefuseACube", "withAnotherEntityModeACubeIsHeldWithoutTheGun", "pedestalAndPelletAreNeverGrabbed")),
    ])

checkpoint = dict(name="checkpoint", wave=3, kind="structural", est="~4 h",
    context=ctx("the checkpoint: a floor block that remembers the player who steps over it and, after death, brings the player back there, restoring what its options say; "
        "it can also give a redstone pulse when something stands on it. It belongs to the Fixtures area, whose files this lane owns in this wave."),
    owns=[(M + "PortalGunFixtures.java", ""), (M + "CheckpointBlock.java", ""), (M + "CheckpointBlockEntity.java", ""), (M + "Checkpoints.java", ""),
        (D + "PortalGunFixturesData.java", ""), (T + "PortalGunFixturesDataTest.java", ""), (G + "PortalGunCheckpointGameTests.java", "")],
    may=[], union=UNION_IDS, pair="—",
    items=[
    dict(title="Checkpoint block and its options", type="contract", files="`PortalGunFixtures.TEST_CHECKPOINT`, `CheckpointBlock`, `CheckpointBlockEntity`, data, `ids.md`",
        text=("`PG/Portal_ItemWeightedCube.java` (the checkpoint case), `PG/Portal_TileEntityCheckpoint.java:11-23`, `:77-135`, `PG/Portal_BlockAFP.java:234-240`, `:340-432`, "
        "`:458-556`; rule `CheckpointRule`; spec `portal-gun-dispositivos.md` section Ponto de controle. Block `test_checkpoint` with its block item, block entity type "
        "`test_checkpoint`: a full cube, hardness 0.7, drops itself. Placed on any face but a bottom one, only with a full opaque block under it that is not itself a "
        "checkpoint; removed when that stops being true (the block under gets a neighbour update). Options at construction = `CheckpointRule`'s defaults; a new "
        "checkpoint copies the options of the first checkpoint found at x + 1, x - 1, z + 1, z - 1. Saved keys (contract): `enabled`, `restore`, `portals`, `devices`, "
        "`message`, `trigger`, `powering`, `power_timeout`. The block joins the tag `PortalNetwork.SUPPORT_BELOW` through `CoreData.blockTag` (a portal whose support "
        "would be a checkpoint reads the block under it). Recipe: shapeless glass, raw porkchop, dandelion, redstone. Model from `block/test_checkpoint_top`, `_side`, "
        "`_bottom`. Rows in `### Portal Gun: instalações` and one sentence for the tag. `PortalGunFixturesDataTest`: `checkpointRecipe`, `checkpointIsInTheSupportTag`. "
        "Gametests in `PortalGunCheckpointGameTests`: `checkpointNeedsASolidBlockBelow`, `newCheckpointCopiesItsNeighboursOptions`, `checkpointDataSurvivesSaving`, "
        "`portalOverACheckpointReadsTheBlockBelow`."),
        acc=game(G + "PortalGunCheckpointGameTests.java", "checkpointNeedsASolidBlockBelow", "newCheckpointCopiesItsNeighboursOptions", "portalOverACheckpointReadsTheBlockBelow") + " && grep -q 'checkpointIsInTheSupportTag' " + T + "PortalGunFixturesDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunFixturesDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    dict(title="Redstone trigger", type="internal", files="`CheckpointBlockEntity` (tick), `CheckpointBlock` (signal)",
        text=("`PG/Portal_TileEntityCheckpoint.java:24-75`, `PG/Portal_BlockAFP.java:559-594`. Each tick, when the cell above has no collision: the entities in the column "
        "above the block (as tall as the original's box) are mapped to `CheckpointRule`'s kinds (player, other living, pedestal, radio, portal shot, other) in the "
        "level's order and `CheckpointRule.powers` decides; a yes starts `CheckpointRule.POWER_TICKS` of powering: the block gives strong power downward, into the block "
        "under it, with neighbour updates at both ends of the pulse. Gametests (set `maxTicks`): `playerTriggerPowersALampUnderTheBlockForTenTicks`, "
        "`livingTriggerIgnoresAPedestalAndARadio`, `triggerOffNeverPowers`."),
        acc=game(G + "PortalGunCheckpointGameTests.java", "playerTriggerPowersALampUnderTheBlockForTenTicks", "livingTriggerIgnoresAPedestalAndARadio")),
    dict(title="Setting the checkpoint and its snapshot", type="internal", files="`Checkpoints` (`set`, snapshot), `CheckpointBlockEntity` (tick)",
        text=("`PG/mod_PortalGun.java:1089-1250`. An enabled checkpoint with a player in its column calls `Checkpoints.set(player, pos)`, which does nothing when "
        "`CheckpointRule.sameCheckpoint` says the player's current one is this block or joined to it. Otherwise it stores, per player and in memory only (lost on "
        "disconnect and on restart, as the original's was; cleared when that checkpoint block is removed): the block's position and options, the return point (the "
        "block's centre, 1.01 above it) and the player's rotation, a copy of the inventory, and for `Restore.ALL` also health, food, experience and effects; with the "
        "portals option, `PortalNetwork.snapshot()` of the level; with the devices option, the saved data and position of every loaded test cube, turret, radio, gun "
        "pedestal and energy pellet of the level. With the message option the player is told `message.good-old-times.test_checkpoint.reached`. The original stored the "
        "player's raw save data; ours stores the named parts (26.4 restores a player from parts, not from a tag): say so in the spec's section. Gametests: "
        "`steppingOnACheckpointSetsItOnce` (a second tick on it stores nothing new), `aConnectedRowCountsAsTheSameCheckpoint`, `breakingTheCheckpointForgetsIt`, "
        "`disabledCheckpointSetsNothing`."),
        acc=game(G + "PortalGunCheckpointGameTests.java", "steppingOnACheckpointSetsItOnce", "aConnectedRowCountsAsTheSameCheckpoint", "breakingTheCheckpointForgetsIt")),
    dict(title="Death and return", type="internal", files="`Checkpoints` (`onDeath`, `restore`), `PortalGunFixtures.register` (events)",
        text=("`PG/mod_PortalGun.java:977-1002`, `:1251-1395`. Events registered from `PortalGunFixtures.register()` (`api.md`: `ServerLivingEntityEvents`, "
        "`ServerPlayerEvents`, `ServerPlayConnectionEvents`). On a player's death with a checkpoint whose restore mode is not `NONE` and whose block still stands: the "
        "item entities the death just dropped near the body are removed, by the original's test (just born, still with the pickup delay of a death drop). After the "
        "respawn, `Checkpoints.restore(player)` when the block still stands: the player goes to the return point in that dimension with the stored rotation; "
        "`CheckpointRule.restores` says what else comes back (inventory; for `ALL` health, food, experience, effects); with the portals option "
        "`PortalNetwork.restore`; with the devices option every loaded test cube, turret, radio, pedestal and pellet of the level is removed and the stored ones are "
        "created again from their data. A checkpoint with mode `NONE` still returns the player (position and rotation) and leaves the drops. Gametests (set "
        "`maxTicks`; they call `Checkpoints.onDeath` and `restore` with a survival mock player, since a gametest cannot run a real respawn): "
        "`restoreBringsBackPositionAndInventory`, `restoreAllBringsBackHealthToo`, `restorePutsPortalsAndDevicesBack`, `deathDropsAreRemovedOnlyWhenTheInventoryComesBack`. "
        "If the fresh-drop test cannot tell death drops from other items in 26.4, stop with a QUESTION."),
        acc=game(G + "PortalGunCheckpointGameTests.java", "restoreBringsBackPositionAndInventory", "restorePutsPortalsAndDevicesBack", "deathDropsAreRemovedOnlyWhenTheInventoryComesBack")),
    dict(title="Checkpoint edit messages, validated on the server", type="contract", files="`PortalGunFixtures.register` (receiver of `CheckpointSet`), `CheckpointBlock` (placement), `ids.md`",
        text=("`PG/Portal_GuiCheckpoint.java:12-104`. " + PAIR_CP + ". `CheckpointOpen` is sent to the player who places a checkpoint, with the options it ended up with (the "
        "original opens its screen only then). The receiver of `CheckpointSet`, registered from `PortalGunFixtures.register()`, checks: a checkpoint block entity "
        "there, the player alive, in that level and within 8 blocks, both ordinals in range; then writes the options. Do not edit `FixturePayloads.java` (if a field is "
        "missing there, stop with a QUESTION: lane `screens` reads the same records). Gametests: `checkpointAnswerWritesTheOptions`, "
        "`checkpointAnswerFromFarAwayIsIgnored`, `checkpointAnswerWithABadOrdinalIsIgnored`."),
        acc=game(G + "PortalGunCheckpointGameTests.java", "checkpointAnswerWritesTheOptions", "checkpointAnswerFromFarAwayIsIgnored", "checkpointAnswerWithABadOrdinalIsIgnored")),
    ])

GEO = C + "DeviceScreenGeometry.java"
GEOT = TC + "DeviceScreenGeometryTest.java"
screens = dict(name="screens", wave=3, kind="structural", est="~2.5 h",
    context=ctx("the three screens of the devices: spawner, launch plate, checkpoint. None has a menu or slots: each is opened by a message from the server that carries "
        "every value it shows, and each click sends the new values back; the server validates (lanes `spawner`, `fixtures`, `checkpoint`). The first plain `Screen` of "
        "this repository (`api.md` sections Screen, Button, Button$Builder, AbstractWidget). Texts: the lang keys `gui.good-old-times.portal_spawner.*`, "
        "`.launch_plate.*`, `.test_checkpoint.*` (already in both lang files) and the game's Yes, No and Done (`CommonComponents`). Every position below is relative to "
        "the scaled screen's width `w` and height `h`; all three fit the smallest scaled screen of 320 x 240 (widest row 200, lowest edge h/4 + 150)."),
    owns=[(C + "PortalGunClient.java", ""), (C + "PortalGunFixturesClient.java", ""), (C + "SpawnerScreen.java", ""), (C + "PlateScreen.java", ""), (C + "CheckpointScreen.java", ""),
        (GEO, ""), (GEOT, "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Spawner screen", type="internal", files="`SpawnerScreen`, `DeviceScreenGeometry.spawnerButton`, `PortalGunClient.register`",
        text=("`PG/Portal_GuiPortalSpawner.java:13-90`. `PortalGunClient.register` registers the receiver of `PortalSpawnerPayloads.Open`, which opens `SpawnerScreen` "
        "(it does not pause the game). Layout: the text `…portal_spawner.close_question` centred at y = h/4; under it one button 50 x 20 at (w/2 - 25, h/4 + 15) showing "
        "Yes or No, which flips the option and sends `PortalSpawnerPayloads.Set` with button -1; the text `…portal_spawner.pick` centred at y = h/4 + 60; eight buttons "
        "20 x 20 in four columns at x = w/2 - 45, w/2 - 21, w/2 + 3, w/2 + 27 and two rows at y = h/4 + 76 (blue) and h/4 + 100 (orange), columns `def`, `coop_a`, "
        "`coop_b`, `self`, each drawing the portal gun item of that channel as its face (the item with its `PortalGun.CHANNEL` and `LAST` components set); a click "
        "sends `Set` with the button's number as `SpawnerRule.choice` counts them and closes the screen. Escape closes and sends nothing. The positions come from "
        "`DeviceScreenGeometry.spawnerButton(index, w, h)` and its neighbours (pure, no game class). Test `spawnerButtonsSitInFourColumnsAndTwoRows` (w 320 and 427, "
        "h 240: every rectangle inside the screen, none overlapping)."),
        acc=unit(GEOT, "spawnerButtonsSitInFourColumnsAndTwoRows", cls("client.portalgun", "DeviceScreenGeometryTest")) + " && test -f " + C + "SpawnerScreen.java && " + TYPECHECK + " && " + DATAGEN),
    dict(title="Launch plate screen", type="internal", files="`PlateScreen`, `DeviceScreenGeometry.plateButton`, `PortalGunFixturesClient.register`",
        text=("`PG/Portal_GuiAFP.java:14-113`. `PortalGunFixturesClient.register` registers the receiver of `FixturePayloads.PlateOpen`, which opens `PlateScreen`. Layout: title "
        "`…launch_plate.title` centred at y = h/4 - 35 in colour 0xE0E0E0; `…launch_plate.horizontal` centred at h/4 - 5 over a row of six buttons 20 x 20 labelled 0 … 5 "
        "at x = w/2 - 69, - 45, - 21, + 3, + 27, + 51 and y = h/4 + 5; `…launch_plate.vertical` at h/4 + 35 over the same row at y = h/4 + 45; the button of the "
        "current value is disabled; on the axis `PlateRule.axisUnused` names, the 0 button shows \"-\" and is disabled; one button 150 x 20 at (w/2 - 75, h/4 + 85) "
        "with `…launch_plate.needs_redstone` and Yes or No; Done, 200 x 20, at (w/2 - 100, h/4 + 130). Every click sends `FixturePayloads.PlateSet` with the three values at "
        "once and updates the screen. Test `plateButtonsSitInTwoRowsOfSix` (same sizes; inside, no overlap, the unused-axis case)."),
        acc=unit(GEOT, "plateButtonsSitInTwoRowsOfSix", cls("client.portalgun", "DeviceScreenGeometryTest")) + " && test -f " + C + "PlateScreen.java && " + TYPECHECK + " && " + DATAGEN),
    dict(title="Checkpoint screen", type="internal", files="`CheckpointScreen`, `DeviceScreenGeometry.checkpointButton`, `PortalGunFixturesClient.register`",
        text=("`PG/Portal_GuiCheckpoint.java:12-104`. The receiver of `FixturePayloads.CheckpointOpen` (registered in `PortalGunFixturesClient.register`) opens `CheckpointScreen`; lane "
        "`checkpoint` of this wave sends it and receives `CheckpointSet`: do not edit `FixturePayloads.java`. Layout: title `…test_checkpoint.title` centred at y = h/4 - 45 in 0xE0E0E0; "
        "buttons, each showing its text with the current value: `…enabled` 160 x 20 at (w/2 - 80, h/4 - 32); `…reset_player` (values: the game's No, "
        "`…reset_player.inventory`, the game's Yes) 130 x 20 at (w/2 - 65, h/4 - 8); `…reset_portals` at h/4 + 16; `…reset_entities` at h/4 + 40; `…message` at "
        "h/4 + 64 (the last three 130 x 20 at the same x); `…trigger` (values `…trigger.off`, `.players`, `.living`, `.any`) 160 x 20 at (w/2 - 80, h/4 + 97); Done 200 x 20 "
        "at (w/2 - 100, h/4 + 130). While the checkpoint is not enabled, the four buttons between the first and the trigger are disabled. A click steps the value with "
        "`CheckpointRule.next` and sends `FixturePayloads.CheckpointSet` with all six. Test `checkpointButtonsDoNotOverlap`."),
        acc=unit(GEOT, "checkpointButtonsDoNotOverlap", cls("client.portalgun", "DeviceScreenGeometryTest")) + " && test -f " + C + "CheckpointScreen.java && " + TYPECHECK + " && " + DATAGEN),
    ])

models = dict(name="models", wave=3, kind="structural", est="~3 h",
    context=ctx("how the pedestal, the cubes, the radio and the pellet are drawn (each had the game's no-op renderer since wave W2). The look is ours: nothing is read from "
        "the original's images and no logo, character or mark of the third-party game is drawn. Rendering in 26.4: read `" + ROOT + "/.reference/primers/26.4.md` and "
        "`docs/fabric-delta/26.4.md` first; neighbours: `" + C + "PortalProjectileRenderer.java`, `" + C + "PortalRenderer.java`, and for an entity model with a layer the "
        "block-entity models of `src/client/java/com/goodoldtimes/client/` that use `LayerDefinition`."),
    owns=[(C + "PortalGunGearClient.java", ""), (C + "GunPedestalModel.java", ""), (C + "GunPedestalRenderer.java", ""), (C + "PedestalGeometry.java", ""), (TC + "PedestalGeometryTest.java", ""),
        (C + "PortalGunCubesClient.java", ""), (C + "CubeRenderer.java", ""), (C + "RadioRenderer.java", ""), (C + "PortalGunPelletClient.java", ""), (C + "PelletRenderer.java", ""),
        ("tools/textures/portalgun_entities.py", ""), (TEXDIR + "pedestal.png", ""), (TEXDIR + "pellet.png", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Pedestal model, renderer and skin", type="internal", files="`GunPedestalModel`, `GunPedestalRenderer`, `PedestalGeometry`, `PortalGunGearClient`, `pedestal.png`",
        text=("A model layer registered through `ModelLayerRegistry` (`api.md`): a short column on a wider foot with a two-pronged clamp on top, turned by the entity's "
        "yaw. When the synced gun stack is not empty the renderer draws that stack's item model resting in the clamp (pattern of drawing an item from a renderer: the "
        "two classes of `src/client` that use `ItemModelResolver`), so the gun shows its channel colours. `PedestalGeometry` (pure) holds the box sizes, the texture "
        "offsets and the gun's resting height and scale; `PedestalGeometryTest.partsStayInsideTheEntityBox` (0.4 x 1.4) and that no two texture rectangles overlap on "
        "the 64 x 32 sheet. Skin `entity/portalgun/pedestal.png` drawn in the new module `tools/textures/portalgun_entities.py` (white column, dark clamp). Replace the "
        "no-op renderer in `PortalGunGearClient`."),
        acc=unit(TC + "PedestalGeometryTest.java", "partsStayInsideTheEntityBox", cls("client.portalgun", "PedestalGeometryTest")) + " && test -f " + C + "GunPedestalRenderer.java && test -f " + TEXDIR + "pedestal.png && " + TYPECHECK + " && " + DATAGEN + " && " + TEXTURES),
    dict(title="Cube and radio renderers", type="internal", files="`CubeRenderer`, `RadioRenderer`, `PortalGunCubesClient`",
        text=("Both draw the item model of the entity's own item (the 3D models wave W2 generated), scaled to the entity's box and turned by its yaw: the cube by its "
        "synced kind (0.925; a cube stored in a vent at its stored size; a lit prism cube at full brightness), the radio at 0.4. No model class and no skin of their "
        "own. Replace the two no-op renderers in `PortalGunCubesClient`. The render state carries only what the renderer reads (kind, lit, stored, yaw)."),
        acc="test -f " + C + "CubeRenderer.java && test -f " + C + "RadioRenderer.java && ! grep -q 'NoopRenderer' " + C + "PortalGunCubesClient.java && " + TYPECHECK + " && " + DATAGEN),
    dict(title="Pellet renderer", type="internal", files="`PelletRenderer`, `PortalGunPelletClient`, `pellet.png`",
        text=("A quad that always faces the camera (pattern `PortalProjectileRenderer`), 0.4 wide, full brightness, from `entity/portalgun/pellet.png` (a soft orange-white "
        "ball, drawn in `tools/textures/portalgun_entities.py`), shrinking to nothing over `PelletRule.FADE` ticks once the pellet is dying (the fade tick is synced by "
        "wave W2's entity; if it is not, add it to the lane's report rather than editing `PelletEntity`, which lane `links` owns). The scorch marks the original left "
        "on the faces a pellet hit are not drawn (recorded for the owner). Replace the no-op renderer in `PortalGunPelletClient`."),
        acc="test -f " + C + "PelletRenderer.java && test -f " + TEXDIR + "pellet.png && ! grep -q 'NoopRenderer' " + C + "PortalGunPelletClient.java && " + TYPECHECK + " && " + DATAGEN + " && " + TEXTURES),
    ])

beam2 = dict(name="beam2", wave=3, kind="structural", est="~3 h",
    context=ctx("the heat beam's second half: through portals, turned by prism cubes, what it does to turrets and pellets, and how it is drawn. Wave W2's emitter walks "
        "`BeamRule.walk` with a `BeamRule.World` whose `portal` and `prism` answer 'none': this lane answers them."),
    owns=[(M + "HeatBeamBlockEntity.java", ""), (G + "PortalGunBeamGameTests.java", ""), (C + "PortalGunBeamClient.java", ""), (C + "HeatBeamRenderer.java", ""), (C + "BeamGeometry.java", ""),
        (TC + "BeamGeometryTest.java", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Beam through linked portals", type="internal", files="`HeatBeamBlockEntity` (`World.portal`)",
        text=("`PG/Portal_TileEntityTDB.java:227-298`. `World.portal(hit)`: when the face the segment ends on borders a cell of a portal that `PortalNetwork.linkOf` links "
        "(never the moon), the beam goes on from the linked portal's matching cell, its direction turned as the original maps it for each pair of planes (the rule "
        "already owns the mapping; this is the level side). The 21-segment cap of `BeamRule` ends a beam caught between two facing portals. Gametests (set "
        "`maxTicks`): `beamGoesInOnePortalAndOutTheOther` (a receiver that only the exit portal faces turns active), `beamStopsAtAnUnlinkedPortal`, "
        "`beamBetweenFacingPortalsStopsAtTheCap` (`segments().size()` equals `BeamRule.SEGMENTS`)."),
        acc=game(G + "PortalGunBeamGameTests.java", "beamGoesInOnePortalAndOutTheOther", "beamBetweenFacingPortalsStopsAtTheCap")),
    dict(title="Prism cubes, turrets, pellets and what stops the beam", type="internal", files="`HeatBeamBlockEntity` (`World.prism`, entity kinds)",
        text=("`PG/Portal_TileEntityTDB.java:111-226`. `World.prism(entity)`: a prism cube (`CubeEntity.kind()`), not used yet in this walk, sends the beam on from its "
        "centre along its own facing and is lit (`lightUp()`); the entity kinds of the walk are now complete: a turret stops the beam and is set on fire for 8 "
        "seconds (its own fuse does the rest); a pellet crossed is ended (`PelletEntity.expire()`) and does not stop it; the radio, a cube that is not a prism and a "
        "grabbed block stop it; a gun pedestal is ignored as the original ignores it (read `:111-140` for its list). Gametests (set `maxTicks`): "
        "`prismCubeTurnsTheBeamAndLights`, `beamSetsATurretOnFire`, `beamEndsAPellet`, `weightCubeStopsTheBeam`."),
        acc=game(G + "PortalGunBeamGameTests.java", "prismCubeTurnsTheBeamAndLights", "beamSetsATurretOnFire", "beamEndsAPellet")),
    dict(title="Beam renderer", type="internal", files="`HeatBeamRenderer`, `BeamGeometry`, `PortalGunBeamClient`",
        text=("A block entity renderer for `PortalGunBeam.HEAT_BEAM_DEVICE` (pattern `PortalRenderer` and its registration in `PortalGunClient`), registered in "
        "`PortalGunBeamClient`: for an emitter, each synced segment of `segments()` is drawn as two crossed thin quads along it, red, full brightness, no texture file "
        "(a colour-only render type of `RenderTypes`; if 26.4 offers none that takes plain coloured quads, use the game's white texture). The renderer must not be "
        "culled with the emitter's block: it answers the game's 'render off screen' and view-distance questions for a beam up to 21 x 40 blocks long. `BeamGeometry` "
        "(pure): the eight corners of the two quads for a segment and a width, relative to the emitter; `BeamGeometryTest.quadsRunTheWholeSegment` (axis-aligned and "
        "diagonal segments; the quads' ends are the segment's ends; width 0.1). The spinning lens the original drew on an active receiver is shown by the `active` "
        "block state instead (recorded for the owner)."),
        acc=unit(TC + "BeamGeometryTest.java", "quadsRunTheWholeSegment", cls("client.portalgun", "BeamGeometryTest")) + " && test -f " + C + "HeatBeamRenderer.java && " + TYPECHECK + " && " + DATAGEN),
    ])

tclient = dict(name="turret-client", wave=3, kind="structural", est="~3 h",
    context=ctx("how the turrets and their bullet are drawn (both had the game's no-op renderer since wave W2). The look is ours: a white egg-shaped body on three thin legs "
        "with one round eye and two side panels that slide out; nothing is read from the original's images and no logo, character or mark of the third-party game is "
        "drawn. Rendering in 26.4: read `" + ROOT + "/.reference/primers/26.4.md` and `docs/fabric-delta/26.4.md` first; `api.md` sections MobRenderer, "
        "LivingEntityRenderer, LivingEntityRenderState, EntityModel, ModelLayerRegistry, LayerDefinition, PartDefinition, CubeListBuilder, PartPose."),
    owns=[(C + "PortalGunTurretsClient.java", ""), (C + "TurretModel.java", ""), (C + "TurretRenderer.java", ""), (C + "TurretGeometry.java", ""), (TC + "TurretGeometryTest.java", ""),
        (C + "TurretBulletRenderer.java", ""), ("tools/textures/portalgun_turrets.py", ""), (TEXDIR + "turret_guard.png", ""), (TEXDIR + "turret_singing.png", ""),
        (TEXDIR + "turret_faulty.png", ""), (TEXDIR + "turret_bullet.png", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Turret model and its geometry", type="internal", files="`TurretModel`, `TurretGeometry`, `TurretGeometryTest`",
        text=("`TurretModel` (an entity model with a layer registered through `ModelLayerRegistry`): legs (three), body, eye, and a left and a right panel each carrying two "
        "short barrels. `TurretGeometry` (pure) owns every number: box sizes and texture offsets on a 64 x 64 sheet; `panelOffset(retraction, previousRetraction, "
        "partialTick)` = how far each panel has slid out, 0 at retraction 0 and the full travel at 10, interpolated between ticks; `headYaw(bodyYaw, headYaw)` "
        "clamped to `TurretRule.HEAD_LIMIT`; `barrel(index)` = the model-space point of each of the four barrels, which must agree with `BulletRule.barrel` (same "
        "sideways distance and the two heights). `TurretGeometryTest`: `panelsSlideFromClosedToOpen`, `barrelsMatchTheBulletRule`, parts inside the 0.5 x 1.4 box when "
        "closed, no two texture rectangles overlapping."),
        acc=unit(TC + "TurretGeometryTest.java", "barrelsMatchTheBulletRule", cls("client.portalgun", "TurretGeometryTest")) + " && test -f " + C + "TurretModel.java && " + TYPECHECK),
    dict(title="Turret renderer and the three skins", type="internal", files="`TurretRenderer`, `PortalGunTurretsClient`, `portalgun_turrets.py`, three skins",
        text=("A mob renderer whose render state carries kind, body yaw, head yaw and pitch, retraction (now and before) and bouncy; the model is posed from "
        "`TurretGeometry`; the skin is picked by kind: `entity/portalgun/turret_guard.png` (white body, red eye), `turret_singing.png` (white body, pale blue eye), "
        "`turret_faulty.png` (a bare dark frame, yellow eye), drawn in the new module `tools/textures/portalgun_turrets.py` on the model's 64 x 64 layout. A dying "
        "turret tips over like any mob (the game's death turn); a bouncy one spins with its synced angles; no name tag, small shadow. Replace the turret's no-op "
        "renderer in `PortalGunTurretsClient`."),
        acc="test -f " + C + "TurretRenderer.java && test -f " + TEXDIR + "turret_faulty.png && grep -q 'TurretRenderer' " + C + "PortalGunTurretsClient.java && " + TYPECHECK + " && " + DATAGEN + " && " + TEXTURES),
    dict(title="Bullet renderer", type="internal", files="`TurretBulletRenderer`, `PortalGunTurretsClient`, `turret_bullet.png`",
        text=("A short bright streak: one quad along the bullet's motion, facing the camera around that axis (pattern `PortalProjectileRenderer`), full brightness, from "
        "`entity/portalgun/turret_bullet.png` (a pale yellow dash, drawn in `tools/textures/portalgun_turrets.py`). Replace the bullet's no-op renderer in "
        "`PortalGunTurretsClient`."),
        acc="test -f " + C + "TurretBulletRenderer.java && test -f " + TEXDIR + "turret_bullet.png && ! grep -q 'NoopRenderer' " + C + "PortalGunTurretsClient.java && " + TYPECHECK + " && " + DATAGEN + " && " + TEXTURES),
    ])
LANES = [moon, links, checkpoint, screens, models, beam2, tclient]
