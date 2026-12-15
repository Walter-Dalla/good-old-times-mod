from pl import *
from w2 import ctx, NOOP

JS = "src/main/resources/data/good-old-times/jukebox_song/"
cubes = dict(name="cubes", wave=2, kind="structural", est="~4 h",
    context=ctx("the three test cubes (an entity with its three items), the vent that drops them, the radio and the three music discs. The placing items of the vent and "
        "of the radio are nested classes of their block or entity file, to keep the lane's file count."),
    owns=[(M + "PortalGunCubes.java", ""), (M + "CubeEntity.java", ""), (M + "CubeItem.java", ""), (M + "CubeVentBlock.java", ""), (M + "CubeVentBlockEntity.java", ""),
        (M + "RadioEntity.java", ""), (C + "PortalGunCubesClient.java", ""), (D + "PortalGunCubesData.java", ""), (G + "PortalGunCubesGameTests.java", ""),
        (T + "PortalGunCubesDataTest.java", ""), (JS, "three new JSON files")],
    may=[], union=UNION_IDS, pair="Later lanes (W3) call `PortalGunCubes.TEST_CUBE`, `TEST_RADIO`, `CubeEntity.kind()`, `lightUp()`, `isLit()`, `fromVent()`; lane `models` replaces the two no-op renderers.",
    items=[
    dict(title="Cube entity and its three items", type="contract", files="`PortalGunCubes.TEST_CUBE`, `WEIGHT_CUBE`, `FRIENDLY_CUBE`, `PRISM_CUBE`, `CubeEntity`, `CubeItem`, data, `ids.md`",
        text=("`PG/Portal_ItemWeightedCube.java:90-296` (the cube cases), `PG/Portal_EntityCube.java:30-284`, `:337-395`; rule `CubeRule`; spec `portal-gun-dispositivos.md` "
        "section Cubos. Entity type `good-old-times:test_cube` (a plain `Entity`, as the original: 0.925 x 0.925, immune to fire), items `weight_cube`, `friendly_cube`, "
        "`prism_cube` (stack 1, one `CubeItem` class with its `CubeRule.Kind`). Item use on a face: a cube at the centre of the adjacent cell (on a top face that is a "
        "snow layer or short grass, in that cell itself), yaw `CubeRule.placementYaw`; consumed. Entity: synced `kind`, `bouncy`, `lit`; others collide with it as "
        "with a solid box, it is pushable and pushes the pushable entities overlapping it; each tick `CubeRule.fall`, move, on a collision a small random spin and "
        "`CubeRule.landed`; lava and the dissolving field do nothing to it (pack options off). Damage never hurts it: `CubeRule.hit` (a hop upward each hit; at the fifth "
        "hit inside the window three puffs and its item drops). `lightUp()` lights a prism cube for `CubeRule.LIT_TICKS` (wave W3's beam calls it). Saved keys (contract): "
        "`kind`, `bouncy`, `from_vent`, `vent` (position, when from a vent). " + NOOP + "Recipes (`PG/mod_PortalGun.java:302-343`, `:419-451`): weight cube = iron ingots "
        "in the four corners and stone on the four sides, empty centre; prism cube = iron ingots in the corners, glass top, left and bottom, diamond on the right, empty "
        "centre; the friendly cube has no crafting recipe. Item models: a 3D cube from `block/weight_cube`, `block/friendly_cube`, `block/prism_cube` (with "
        "`block/prism_cube_lens` on its front). Rows in `### Portal Gun: cubos` and one sentence for the entity type. New `PortalGunCubesDataTest`: `cubeRecipes`. "
        "Gametests: `cubeItemPlacesACubeAtAQuarterTurn`, `cubeFallsAndRests`, `fiveQuickHitsDropTheCubesItem`, `cubeDataSurvivesSaving`."),
        acc=game(G + "PortalGunCubesGameTests.java", "cubeItemPlacesACubeAtAQuarterTurn", "fiveQuickHitsDropTheCubesItem", "cubeDataSurvivesSaving") + " && " + unit(T + "PortalGunCubesDataTest.java", "cubeRecipes", cls("portalgun", "PortalGunCubesDataTest"), cls("core", "IdsDocTest")) + " && " + DATAGEN),
    dict(title="Cube interactions: poppy, hearts, cyan dye, healing", type="internal", files="`CubeEntity.interact`, `PortalGunCubes` (player tick)",
        text=("`PG/Portal_EntityCube.java:286-332`, `:116-284` (bouncy part), `PG/mod_PortalGun.java:505`, `:551-557`. Right-click on a cube not stored in a vent: a weight "
        "cube with a poppy becomes a friendly cube (one poppy used, none in creative); a friendly cube shows `CubeRule.HEARTS` heart particles and the hand swings; any "
        "cube with cyan dye becomes bouncy (dye used): on each contact it takes `CubeRule.bounce`, and `CUBE_BOUNCE` plays at `VOLUME_CUBE_BOUNCE` when it leaves the "
        "contact; water ends it. A player with a friendly cube item anywhere in the inventory heals `CubeRule.HEAL` every `CubeRule.HEAL_PERIOD` ticks (server tick). "
        "Gametests: `poppyMakesAWeightCubeFriendly`, `cyanDyeMakesACubeBounceUntilWater`, `friendlyCubeInTheInventoryHeals` (`maxTicks` above 100; a hurt mock player)."),
        acc=game(G + "PortalGunCubesGameTests.java", "poppyMakesAWeightCubeFriendly", "cyanDyeMakesACubeBounceUntilWater", "friendlyCubeInTheInventoryHeals")),
    dict(title="Cube vent", type="contract", files="`PortalGunCubes.CUBE_VENT`, three vent items, `CubeVentBlock`, `CubeVentBlockEntity`, data, `ids.md`",
        text=("`PG/Portal_ItemWeightedCube.java` (the vent cases), `PG/Portal_TileEntityCubeDeployer.java:16-104`, `PG/Portal_BlockAFP.java:340-432`, `:458-556`; rule "
        "`CubeRule.Vent`; spec section Dutos. Block `cube_vent` (no block item), block entity type `cube_vent`, items `weight_cube_vent`, `friendly_cube_vent`, "
        "`prism_cube_vent` (stack 1; one nested item class with its kind). Full cube, hardness 0.7, property `open`. Item use: never on a top face; the cell above the "
        "target must be a full opaque block (the vent hangs under it); the block entity takes the kind. Fields at construction: kind weight, not powered, idle. Saved "
        "keys (contract): `kind`, `powered` (the cycle timer is not saved, as in the original: a reload restarts idle). It holds one stored cube: a `CubeEntity` marked "
        "`from_vent`, pinned just under the vent and shrunk to 0.05 while stored, created when missing. Tick: `CubeRule.Vent.step` with powered = a neighbour signal: "
        "`VENT_OPEN` and `open` at the start, the stored cube released (full size, falling) at the release tick, `VENT_CLOSE`, a new stored cube at the refill tick; a "
        "rising edge first destroys the cube released before with five puffs. Removed when the block above goes; breaking it drops the vent item of its kind and removes "
        "both cubes. Recipes (three): iron ingot, redstone, iron ingot; glass pane, the cube of the kind, glass pane; three iron ingots. Models: `block/cube_vent_side`, "
        "`_top`, `_bottom`; the three items flat on `item/<kind>_cube_vent`. Rows in `### Portal Gun: cubos`; `PortalGunCubesDataTest.ventRecipes`. Gametests (set "
        "`maxTicks`): `ventHangsOnlyUnderASolidBlock`, `risingEdgeReleasesACubeAndRefills`, `secondEdgeDestroysTheFirstReleasedCube`, `breakingTheVentRemovesItsCubes`."),
        acc=game(G + "PortalGunCubesGameTests.java", "ventHangsOnlyUnderASolidBlock", "risingEdgeReleasesACubeAndRefills", "breakingTheVentRemovesItsCubes") + " && grep -q 'ventRecipes' " + T + "PortalGunCubesDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunCubesDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    dict(title="Radio", type="contract", files="`PortalGunCubes.TEST_RADIO`, `RADIO_ITEM`, `RadioEntity`, data, `ids.md`",
        text=("`PG/Portal_EntityRadio.java:13-202`, `PG/Portal_ItemWeightedCube.java` (the radio case). The original is a mob with everything switched off; ours a plain "
        "`Entity`: type `good-old-times:test_radio`, 0.4 x 0.4, it falls, is not pushed. Item `test_radio` (nested item class, stack 1): the entity at x + 0.5, y, z + 0.5 "
        "of the adjacent cell, yaw the player's snapped to the nearest 45 degrees. Synced and saved (contract keys `piece`, `on`): on (true at construction) and the "
        "piece 1 … 22. While on, every 20 ticks it plays `PortalGunSounds.RADIO` piece at `VOLUME_RADIO` and steps to the next, wrapping. A right-click toggles it (off "
        "puts the piece back to 1) and the hand swings; any damage removes it and drops its item. " + NOOP + "Item model: a small 3D box from `block/test_radio_front`, "
        "`_side`, `_top`. Row in `### Portal Gun: cubos` and one sentence for the entity type (its recipe comes with the discs, next item). Gametests (set `maxTicks`): "
        "`radioStepsThroughItsPiecesAndWraps` (start it at piece 21: 22, then 1), `clickTurnsTheRadioOffAndBackToPieceOne`, `hittingTheRadioDropsItsItem`, "
        "`radioDataSurvivesSaving`."),
        acc=game(G + "PortalGunCubesGameTests.java", "radioStepsThroughItsPiecesAndWraps", "clickTurnsTheRadioOffAndBackToPieceOne", "hittingTheRadioDropsItsItem") + " && " + J + ' test --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    dict(title="Music discs, their songs and the radio recipe", type="contract", files="three disc items, `jukebox_song/*.json`, `PortalGunCubesData`, `PortalGunCubesDataTest`, `ids.md`",
        text=("`PG/Portal_ItemRecord.java:8-49`, `PG/mod_PortalGun.java:302-343`. Items `music_disc_closing_song`, `music_disc_radio_tune`, `music_disc_second_closing_song` "
        "(stack 1, `Item.Properties.jukeboxPlayable`, `api.md`). Three hand-written files in `" + JS + "` (`closing_song.json`, `radio_tune.json`, "
        "`second_closing_song.json`), shaped like the game's own (read one from the game jar, e.g. `data/minecraft/jukebox_song/cat.json`): `sound_event` "
        "`good-old-times:portalgun.disc_closing_song` / `disc_radio_tune` / `disc_second_closing_song`, `description` the translation key "
        "`jukebox_song.good-old-times.<id>` (already in lang), `length_in_seconds` 176.48 / 22.0 / 141.51 (measured with `soxi -D` on the files), `comparator_output` "
        "1 / 2 / 3. No artist or title of the original appears anywhere. Recipes: smelting a friendly cube gives the closing-song disc; smelting that disc gives the "
        "radio-tune disc; two closing-song discs (shapeless) give the second-closing-song disc; the radio = three iron ingots over iron ingot, radio-tune disc, iron "
        "ingot. Experience and time of the two smeltings as the reference registers them. The three discs join the game's music-disc item tag through "
        "`CoreData.itemTag` if this repo's other discs do (none today: then join `ConventionalItemTags.MUSIC_DISCS`, `mc-api.sh show ConventionalItemTags DISC`). Flat "
        "item models on `item/music_disc_…`; rows in `### Portal Gun: cubos`. `PortalGunCubesDataTest`: `discRecipes`, `radioRecipe`, `songsHaveTheirLengthAndEvent` "
        "(the three JSON files field by field). Gametest: `discPlaysInAJukebox` (put the disc in through the game's use path; the jukebox holds that song)."),
        acc=game(G + "PortalGunCubesGameTests.java", "discPlaysInAJukebox") + " && test -f " + JS + "second_closing_song.json && grep -q 'songsHaveTheirLengthAndEvent' " + T + "PortalGunCubesDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunCubesDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    ])

pellet = dict(name="pellet", wave=2, kind="structural", est="~3 h",
    context=ctx("the energy pellet: a launcher that fires a bouncing ball of energy on redstone, the ball itself (it kills what it touches) and a catcher that turns it into "
        "a redstone signal."),
    owns=[(M + "PortalGunPellet.java", ""), (M + "PelletLauncherBlock.java", ""), (M + "PelletCatcherBlock.java", ""), (M + "PelletDeviceBlockEntity.java", ""),
        (M + "PelletEntity.java", ""), (C + "PortalGunPelletClient.java", ""), (D + "PortalGunPelletData.java", ""), (G + "PortalGunPelletGameTests.java", ""),
        (T + "PortalGunPelletDataTest.java", "")],
    may=[], union=UNION_IDS, pair="Later lanes (W3) call `PortalGunPellet.ENERGY_PELLET`, `PelletEntity.expire()`, `turnBack()`; lane `models` replaces the no-op renderer.",
    items=[
    dict(title="Launcher and catcher blocks", type="contract", files="`PortalGunPellet.PELLET_LAUNCHER`, `PELLET_CATCHER`, `PELLET_DEVICE`, two blocks, `PelletDeviceBlockEntity`, data, `ids.md`",
        text=("`PG/Portal_ItemWeightedCube.java` (the two pellet cases), `PG/Portal_TileEntityHEP.java:5-39`, `:100-131`, `PG/Portal_BlockAFP.java:45-119`, `:340-432`, "
        "`:458-556`; rule `PelletRule`; spec `portal-gun-energia.md` section Esfera de energia. Blocks `pellet_launcher` (full cube) and `pellet_catcher` (a 0.25 slab on "
        "its support's face), each with its block item; property `facing` (six ways, away from the support); the catcher also `active`; hardness 0.5; each drops itself; "
        "placed only against a face of a full opaque block and removed when that block goes (the support gets a neighbour update). One block entity type "
        "`pellet_device` for both. Fields at construction: inactive, unpowered, timers 0, no origin. Saved keys (contract): `active`, `active_time`, `release_timer`, "
        "`powered`, `origin` (the launcher's position, on a catcher holding a pellet). Recipes (`PG/mod_PortalGun.java:396-406`): launcher = iron ingots left and right of "
        "the two upper rows, bottom row gold ingot, redstone, gold ingot; catcher = the same with obsidian in place of the top row's iron. Models from "
        "`block/pellet_launcher_front`, `_side`, `_back` and `block/pellet_catcher_front`, `_front_on`, `_side`, turned by `facing`. Rows in `### Portal Gun: esferas`. "
        "New `PortalGunPelletDataTest`: `pelletDeviceRecipes`. Gametests: `launcherAndCatcherNeedASolidFace`, `devicesGoWhenTheSupportGoes`, `pelletDeviceDataSurvivesSaving`."),
        acc=game(G + "PortalGunPelletGameTests.java", "launcherAndCatcherNeedASolidFace", "devicesGoWhenTheSupportGoes", "pelletDeviceDataSurvivesSaving") + " && " + unit(T + "PortalGunPelletDataTest.java", "pelletDeviceRecipes", cls("portalgun", "PortalGunPelletDataTest"), cls("core", "IdsDocTest")) + " && " + DATAGEN),
    dict(title="Launcher cycle and the pellet's flight", type="contract", files="`PortalGunPellet.ENERGY_PELLET`, `PelletEntity`, `PelletDeviceBlockEntity` (launcher tick), `ids.md`",
        text=("`PG/Portal_TileEntityHEP.java:40-70`, `PG/Portal_EntityHEP.java:29-125`, `:245-401`, `:523-536`. Entity type `good-old-times:energy_pellet` (plain `Entity`, "
        "0.4 wide, no gravity). Launcher tick: `PelletRule.launcher` with powered = a neighbour signal: `PELLET_LAUNCH` at the start of the charge, the pellet born "
        "`PelletRule.START_GAP` outside the launcher's face moving at `PelletRule.SPEED` along its facing, a new one `PelletRule.REFIRE` ticks after its pellet ended "
        "while still powered. Pellet tick: a ray along its speed against blocks (the dissolving field and portal cells do not stop it): a hit face flips that axis "
        "(`PelletRule.bounce`), counts a bounce and plays `PELLET_BOUNCE`; `PelletRule.dies` (bounces, distance from its launcher, age, water, lava) starts the fade: "
        "`PelletRule.FADE` ticks of puffs, `PELLET_BURST`, removed, and its launcher told to fire again. Every `HUM_PERIOD` ticks the next `PortalGunSounds.PELLET_HUM` "
        "piece at `VOLUME_PELLET_HUM`. The fade tick is synced (wave W3's renderer shrinks the pellet by it). `expire()` starts the fade from outside; `turnBack()` reverses the speed and counts a bounce (both for wave W3). Saved keys "
        "(contract): `launcher` (position), `bounces`, `hum`; the age is not saved, as in the original. " + NOOP + "One sentence for the entity type in `ids.md`. "
        "Gametests (set `maxTicks`): `poweredLauncherFiresAPelletAfterTheCharge`, `pelletBouncesBetweenTwoWallsAndDiesAfterTenBounces` (walls three blocks apart), "
        "`launcherFiresAgainAfterItsPelletEnds`, `pelletDiesInWater`."),
        acc=game(G + "PortalGunPelletGameTests.java", "poweredLauncherFiresAPelletAfterTheCharge", "pelletBouncesBetweenTwoWallsAndDiesAfterTenBounces", "launcherFiresAgainAfterItsPelletEnds")),
    dict(title="What the pellet hits: living things and the catcher", type="internal", files="`PelletEntity` (entity and catcher hits), `PelletCatcherBlock` (redstone, release)",
        text=("`PG/Portal_EntityHEP.java:126-243`, `PG/Portal_TileEntityHEP.java:71-99`, `PG/Portal_BlockAFP.java:262-287`, `:559-594`. Entities within the pellet's box "
        "grown by 0.3, nearest first; items and arrows are ignored. A living thing (`PelletRule.KILL_MODE` 1): its health is set to 1 and it takes 20 damage from the "
        "pellet; a player is also knocked along the pellet's speed as `:140-160` does; `PELLET_BURST` at the louder volume; the pellet is removed and its launcher fires "
        "again after the refire delay. A catcher block whose face the pellet enters (`PelletRule.caught`): the catcher becomes `active`, remembers the launcher, plays "
        "`PELLET_CAUGHT`, the pellet is removed; an active catcher gives weak redstone power on all sides and strong power into its support, with neighbour updates on "
        "each change. A sneaking right-click on an active catcher (`CAN_BE_RELEASED`) puts the pellet back out along its facing and switches it off. Gametests (set "
        "`maxTicks`): `pelletKillsACowItTouches`, `catcherTakesThePelletAndPowersALamp`, `sneakClickReleasesThePellet`, `pelletPassesAnItemOnTheFloor`."),
        acc=game(G + "PortalGunPelletGameTests.java", "pelletKillsACowItTouches", "catcherTakesThePelletAndPowersALamp", "sneakClickReleasesThePellet")),
    ])

beam = dict(name="beam", wave=2, kind="structural", est="~3 h",
    context=ctx("the heat beam: an emitter that, while powered, draws a beam up to 21 segments long, and a receiver and a sensor that give redstone while it hits them. "
        "Portals and prism cubes on the beam's way, and its effect on turrets and pellets, come in wave W3 (lane `beam2`): here those questions of `BeamRule.World` answer 'none'."),
    owns=[(M + "PortalGunBeam.java", ""), (M + "HeatBeamEmitterBlock.java", ""), (M + "HeatBeamReceiverBlock.java", ""), (M + "HeatBeamBlockEntity.java", ""),
        (D + "PortalGunBeamData.java", ""), (G + "PortalGunBeamGameTests.java", ""), (T + "PortalGunBeamDataTest.java", "")],
    may=[], union=UNION_IDS, pair="Lane `beam2` (W3) extends `HeatBeamBlockEntity` and draws `HeatBeamBlockEntity.segments()`.",
    items=[
    dict(title="Emitter, receiver and sensor blocks", type="contract", files="`PortalGunBeam.HEAT_BEAM_EMITTER`, `HEAT_BEAM_RECEIVER`, `HEAT_BEAM_SENSOR`, `HEAT_BEAM_DEVICE`, blocks, `HeatBeamBlockEntity`, data, `ids.md`",
        text=("`PG/Portal_ItemWeightedCube.java` (the three beam cases), `PG/Portal_TileEntityTDB.java:22-38`, `:380-468`, `PG/Portal_BlockAFP.java:45-119`, `:340-432`, "
        "`:458-556`; rule `BeamRule`; spec `portal-gun-energia.md` section Feixe térmico. Blocks `heat_beam_emitter`, `heat_beam_receiver`, `heat_beam_sensor` "
        "(`HeatBeamReceiverBlock` serves the last two), each with its block item; property `facing` (six ways, away from the support); emitter `powered`, the other two "
        "`active`; emitter and receiver have no collision, the sensor a box 0.4 wide and 0.65 deep from its support; hardness 0.5; each drops itself; placed only "
        "against a face of a full opaque block, removed when it goes. One block entity type `heat_beam_device`. Fields at construction: inactive, unpowered, timeout 0. "
        "Saved keys (contract): `active`, `powered`, `timeout` (the original did not save the timeout; a receiver saved active then never switched off: ours saves it). "
        "Recipes (`PG/mod_PortalGun.java:419-451`): emitter = obsidian, obsidian, glass pane; obsidian, redstone torch, diamond; obsidian, obsidian, glass pane. Receiver = "
        "glass pane, iron ingot, glass pane; iron ingot, obsidian, iron ingot; glass pane, iron ingot, glass pane. Sensor = iron ingot top middle, glass centre, "
        "obsidian - redstone - obsidian below. Models from `block/heat_beam_<kind>_front`, `_front_on`, `_side`, turned by `facing`; flat item models on "
        "`item/heat_beam_<kind>`. Rows in `### Portal Gun: feixe`. New `PortalGunBeamDataTest`: `beamDeviceRecipes`. Gametests: `beamDevicesNeedASolidFace`, "
        "`beamDevicesGoWhenTheSupportGoes`, `beamDeviceDataSurvivesSaving`."),
        acc=game(G + "PortalGunBeamGameTests.java", "beamDevicesNeedASolidFace", "beamDeviceDataSurvivesSaving") + " && " + unit(T + "PortalGunBeamDataTest.java", "beamDeviceRecipes", cls("portalgun", "PortalGunBeamDataTest"), cls("core", "IdsDocTest")) + " && " + DATAGEN),
    dict(title="The emitter's beam in the world", type="contract", files="`HeatBeamBlockEntity` (emitter tick, `segments()`, sync)",
        text=("`PG/Portal_TileEntityTDB.java:39-110`, `:299-345`, `:410-468`. While the emitter has a neighbour signal (`BEAM_START` on the rising edge, the `powered` state "
        "following), each server tick runs `BeamRule.walk` from the emitter's face along `BeamRule.direction(facing)`, with a `BeamRule.World` over the level: the block "
        "trace as the original's own trace decides which blocks stop a beam (read `:471` onward), the entity list from the level, `portal` and `prism` answering 'none' "
        "in this wave. The resulting segments are kept in the block entity (`List<BeamRule.Segment> segments()`, empty when unpowered), sent to clients in the update "
        "tag only when they change, and never saved. The end of a beam that hits no receiver shows a spark particle. Gametests: `poweredEmitterBeamEndsAtTheFirstBlock` "
        "(one segment from the emitter's face to the face of a wall five blocks ahead), `unpoweredEmitterHasNoBeam`, `beamReachesThirtyNineBlocksInOpenAir` (the end is "
        "`BeamRule.LENGTH` from the start)."),
        acc=game(G + "PortalGunBeamGameTests.java", "poweredEmitterBeamEndsAtTheFirstBlock", "unpoweredEmitterHasNoBeam")),
    dict(title="Creatures in the beam; receiver and sensor", type="internal", files="`HeatBeamBlockEntity` (effects, receiver tick), `HeatBeamReceiverBlock` (redstone)",
        text=("`PG/Portal_TileEntityTDB.java:111-226`, `:347-378`, `PG/Portal_BlockAFP.java:559-594`. Effects of the walk: a living thing standing on the ground in the beam "
        "hears `BEAM_BURN`, is pushed sideways by `BeamRule.PUSH` times its offset from the hit point and flashes as if hurt, with no damage (`BeamRule.DOES_DAMAGE` 0); a "
        "non-living solid entity stops the beam. A receiver or sensor the beam ends on: `BeamRule.Receiver` sets it active for `BeamRule.TIMEOUT` ticks, renewed while "
        "lit; a receiver plays `BEAM_RECEIVER_ON` when it turns on and `BEAM_RECEIVER_OFF` when the timeout ends; while active both give weak redstone power on all "
        "sides and strong power into their support, with neighbour updates on each change. Gametests (set `maxTicks`): `beamPushesACowAsideWithoutHurtingIt`, "
        "`receiverPowersALampWhileLitAndStopsFiveTicksAfter`, `sensorAlsoEndsTheBeamAndGivesPower`, `savedActiveReceiverStillTimesOut` (save and load an active "
        "receiver with no beam: inactive within `BeamRule.TIMEOUT` ticks)."),
        acc=game(G + "PortalGunBeamGameTests.java", "beamPushesACowAsideWithoutHurtingIt", "receiverPowersALampWhileLitAndStopsFiveTicksAfter", "savedActiveReceiverStillTimesOut")),
    ])

turrets = dict(name="turrets", wave=2, kind="structural", est="~4 h",
    context=ctx("the three turrets (guard, singing, faulty: one entity with a kind) and the guard's bullet. The first living entity of this repository: `api.md` sections "
        "Mob, LivingEntity, AttributeSupplier$Builder, FabricDefaultAttributeRegistry. Superclass chain of the original: path-finding mob -> mob -> living -> entity; it "
        "overrides the AI tick, the mob tick, fire and fall damage, look-at, damage, knock-back (none), interaction, despawn (never), drops (none) and the three "
        "sounds (none)."),
    owns=[(M + "PortalGunTurrets.java", ""), (M + "TurretEntity.java", ""), (M + "TurretItem.java", ""), (M + "TurretBulletEntity.java", ""), (C + "PortalGunTurretsClient.java", ""),
        (D + "PortalGunTurretsData.java", ""), (G + "PortalGunTurretsGameTests.java", ""), (T + "PortalGunTurretsDataTest.java", "")],
    may=[], union=UNION_IDS, pair="Later lanes (W3) call `PortalGunTurrets.TEST_TURRET`, `TurretEntity.kind()`, `retraction()`, `bodyYaw()`, `knockOver()`, `setLaunched()`, `pickedUp()`; lane `turret-client` replaces the two no-op renderers.",
    items=[
    dict(title="Turret entity and its three items", type="contract", files="`PortalGunTurrets.TEST_TURRET`, three items, `TurretEntity`, `TurretItem`, data, `ids.md`",
        text=("`PG/Portal_EntityTurret.java:54-162`, `:1230-1271`, `PG/Portal_ItemTurret.java:38-88`; rules `TurretRule`, `TurretCycle`; spec `portal-gun-torretas.md`. Entity "
        "type `good-old-times:test_turret`: a `Mob` with no goals, `TurretRule.SIZE`, attributes max health 1, knock-back resistance 1, movement speed 0 "
        "(`FabricDefaultAttributeRegistry.register`), persistent (never despawns), no ambient, hurt or death sound, no loot table, no experience. Synced: `kind`, body "
        "yaw, retraction, bouncy. Saved keys (contract, besides the mob's own): `kind`, `body_yaw`, `bouncy`. Items `guard_turret`, `singing_turret`, `faulty_turret` "
        "(one `TurretItem` with its kind): used on a face, the turret stands at x + 0.5, y, z + 0.5 of the adjacent cell (on a top face that is a snow layer or short "
        "grass, in that cell), `TurretRule.placementYaw`, and a guard item places a singing turret when `TurretRule.placesSinging` says so (the roll is a parameter of "
        "the placing function, so a test can pass it); a singing or faulty turret says its intro voice when placed. " + NOOP + "Recipes (`PG/mod_PortalGun.java:358-367`): "
        "guard = three iron ingots; iron ingot, redstone, iron ingot; obsidian, empty, obsidian. Smelting a guard or a singing turret gives a faulty one. Flat item models "
        "on `item/<kind>_turret`; rows in `### Portal Gun: torretas` and one sentence for the two entity types. New `PortalGunTurretsDataTest`: `turretRecipes`. "
        "Gametests: `turretItemPlacesATurretOfItsKind`, `guardItemPlacesASingingTurretOnTheChosenRoll`, `turretNeverDespawns`, `turretDataSurvivesSaving`."),
        acc=game(G + "PortalGunTurretsGameTests.java", "turretItemPlacesATurretOfItsKind", "guardItemPlacesASingingTurretOnTheChosenRoll", "turretDataSurvivesSaving") + " && " + unit(T + "PortalGunTurretsDataTest.java", "turretRecipes", cls("portalgun", "PortalGunTurretsDataTest"), cls("core", "IdsDocTest")) + " && " + DATAGEN),
    dict(title="Guard turret: finding a target, opening, searching, closing", type="internal", files="`TurretEntity` (server AI step)",
        text=("`PG/Portal_EntityTurret.java:205-499`, `:567-683`. Every `TurretRule.SCAN_PERIOD` ticks: the candidates are the living entities within `TurretRule.RANGE` that "
        "`TurretRule.attacks` accepts (a tamed pet is a `TamableAnimal` that is tame), inside `TurretRule.inCone` of the body and in line of sight; `TurretRule.nearest` "
        "picks. Each tick `TurretCycle.step` with those inputs; its events play `TURRET_DEPLOY_MOVE`, `TURRET_RETRACT_MOVE` and the voice `TurretCycle.voice` names, all "
        "at their `VOLUME_…`; the head turns with `TurretRule.aim`; retraction and head angles are synced. The fire event does nothing yet (next item). Sight through "
        "portals comes in wave W3. Gametests (set `maxTicks`): `guardOpensOnACowInFrontAndNotBehind`, `guardIgnoresPlayersAndTamedWolves`, `guardDoesNotSeeThroughAWall`, "
        "`guardSearchesThenClosesWhenTheTargetIsGone`."),
        acc=game(G + "PortalGunTurretsGameTests.java", "guardOpensOnACowInFrontAndNotBehind", "guardIgnoresPlayersAndTamedWolves", "guardSearchesThenClosesWhenTheTargetIsGone")),
    dict(title="Firing and the bullet", type="contract", files="`PortalGunTurrets.TURRET_BULLET`, `TurretBulletEntity`, `TurretEntity` (fire event), `ids.md`",
        text=("`PG/Portal_EntityBullet.java:26-268`; rule `BulletRule`. Entity type `good-old-times:turret_bullet` (tiny, never saved, like the portal shot). On the cycle's "
        "fire event a guard turret spawns the two bullets of `BulletRule.pair` at `BulletRule.barrel`, along its head's direction with the rule's spread, and plays "
        "`TURRET_SHOOT`. A bullet lives `BulletRule.LIFE` ticks; it hits the first block or entity on its step: a living thing takes `BulletRule.DAMAGE` with the turret "
        "as the attacker and `TURRET_BULLET_HIT` plays; another turret hit says its shot-at voice and counts friendly fire for `BulletRule.FRIENDLY_FIRE_TICKS`; a block "
        "plays `TURRET_RICOCHET` with a few particles; the passing sound `TURRET_BULLET_PASS` as `:150-170` plays it. A faulty turret never fires: on the fire event it "
        "says its dry-fire voice when the cycle asks. " + NOOP + "Gametests (set `maxTicks`): `guardKillsAZombieInFront`, `bulletIsGoneAfterItsLife`, `faultyTurretNeverFires` "
        "(no bullet entity while it faces a cow for 60 ticks)."),
        acc=game(G + "PortalGunTurretsGameTests.java", "guardKillsAZombieInFront", "bulletIsGoneAfterItsLife", "faultyTurretNeverFires")),
    dict(title="Knocked over, hurt, burning, drowning, bouncing", type="internal", files="`TurretEntity` (`hurtServer`, tick, `knockOver`, `interact`)",
        text=("`PG/Portal_EntityTurret.java:163-183`, `:205-260`, `:998-1090`. `knockOver()` kills the turret as a hit does. It is knocked over when it moves faster than "
        "`TurretCycle.KNOCK_SPEED` horizontally on the ground (not while held, not while bouncy) and when another turret touches it (the touched one falls). Damage: the "
        "first damage says the disabled voice (a singing turret its death voice) and drops the turret's item of its kind (`TurretRule.DROPS`), then the damage applies "
        "and, with health 1, it dies; a fall of more than 1.05 blocks counts; knock-back never moves it. Fire: a fire source sets it burning for 8 seconds; while "
        "burning it takes no damage; the on-fire voice at tick 5; after `TurretCycle.BURN_FUSE` ticks it explodes with power 1 at its position, as a mob's explosion, "
        "and is removed without a drop. Under water with air below 40: the drowning voice at once and, `TurretCycle.DROWN` ticks later, dead without a drop. Cyan dye "
        "on a right-click (dye used) makes it bouncy: it hops and spins at random with `CUBE_BOUNCE`, `TurretCycle.bounces` times, then dies; water ends the bouncing. "
        "`setLaunched()` and `pickedUp()` say the launched and pickup voices (wave W3 calls them). Gametests (set `maxTicks`): `pushedTurretFallsOverAndDropsItsItem`, "
        "`burningTurretExplodesAfterItsFuseAndDropsNothing`, `drownedTurretLeavesNoItem`, `cyanDyeMakesATurretBounceThenDie`, `turretTouchedByATurretFallsOver`."),
        acc=game(G + "PortalGunTurretsGameTests.java", "pushedTurretFallsOverAndDropsItsItem", "burningTurretExplodesAfterItsFuseAndDropsNothing", "drownedTurretLeavesNoItem")),
    dict(title="Singing and faulty turrets", type="internal", files="`TurretEntity` (singing step)",
        text=("`PG/Portal_EntityTurret.java:261-330`. A singing turret never opens to fire. Every `TurretRule.SCAN_PERIOD` ticks it counts the other live singing turrets "
        "within `TurretRule.NEAR` that it can see and looks for a player within `TurretRule.SERENADE_RANGE`; `TurretCycle.sings`; when the whole group is ready for 40 "
        "ticks, one of them (the one with the lowest entity id, so the song starts once) plays `PortalGunSounds.TURRET_SERENADE` at the group and shows each player "
        "within the range the game's now-playing line with `message.good-old-times.turret_serenade`; it starts again every 2400 ticks while the condition holds; while "
        "singing, the group's arms move at random (retraction synced). Otherwise the chatter voice at the cycle's odds while something is around. The faulty turret "
        "follows the guard's motions with its own voices. Gametests (set `maxTicks`): `fourSingingTurretsStartTheSong` (four within 5 blocks of each other and a mock "
        "player near: after 60 ticks exactly one reports having started the song), `threeSingingTurretsStaySilent`, `singingTurretsFarFromAnyPlayerStaySilent`."),
        acc=game(G + "PortalGunTurretsGameTests.java", "fourSingingTurretsStartTheSong", "threeSingingTurretsStaySilent")),
    ])
LANES = [cubes, pellet, beam, turrets]
