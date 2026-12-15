from pl import *

W1 = ("Wave W1 already merged: the empty area classes (registration, client, datagen, gametest: already called and listed, so do not edit `PortalGun.java`, "
    "`PortalGunClient.java`, `PortalGunData.java`, `EntryPointsTest` or any `fabric.mod.json` unless this lane owns them), every name in both lang files, the block and "
    "item textures (`tools/textures/portalgun_devices.py`: `block/<name>.png`, `item/<name>.png`), every sound (`PortalGunSounds` constants and `VOLUME_…`), the pure "
    "rules in `" + R + "` and the spec docs under `docs/modpack/portal-gun*.md`. Read the rule class and the spec section an item names: they are the only source "
    "of the numbers; a number missing there is a QUESTION, not a guess. ")
NOOP = ("Until wave W3 draws it, register the game's `NoopRenderer` for the entity type in this area's client class (pattern of the call: `PortalGunClient.register`, "
    "`EntityRenderers.register`; `api.md` section NoopRenderer), so that a client never meets a type without a renderer. ")
def ctx(what):
    return "Portal Gun 1.2.5v1, part 2 of 3 (execution 32 `portalgun-devices`): " + what + " " + W1 + RULES + " " + REF

grab = dict(name="grab", wave=2, kind="structural", est="~3 h",
    context=ctx("the grab key, the holding state and the grabbed block. Owner decision: the pack values are literal (`GrabRule.GRAB_ENTITY_MODE = 0`, whitelist on and empty), "
        "so in play the key only catches a block already flying (wave W3 makes moon portals pull blocks); the whole rule still runs behind the two constants."),
    owns=[(M + "PortalGunGrab.java", ""), (M + "GrabbedBlockEntity.java", ""), (M + "GrabHolding.java", ""), (M + "PortalGunActions.java", ""),
        (C + "PortalGunInput.java", ""), (C + "PortalGunZoom.java", ""), (C + "PortalGunClient.java", ""), (C + "GrabbedBlockRenderer.java", ""), (G + "PortalGunGrabGameTests.java", "")],
    may=[], union=UNION_IDS, pair="Later lanes (W3) call `PortalGunGrab.GRABBED_BLOCK`, `GrabbedBlockEntity.lift(ServerLevel, BlockPos)`, `setPulled(boolean)`, `isPulled()`, `GrabHolding.isHeld(Entity)`, `GrabHolding.holderOf(Entity)`.",
    items=[
    dict(title="Grabbed block entity", type="contract", files="`PortalGunGrab.GRABBED_BLOCK`, `GrabbedBlockEntity`, `PortalGunClient`, `GrabbedBlockRenderer`, `PortalGunGrabGameTests`, `ids.md`",
        text=("`PG/Portal_EntityBlock.java:32-213`. Entity type `good-old-times:grabbed_block` in `PortalGunGrab` (pattern `PortalGun.PORTAL_PROJECTILE`): 0.925 x 0.925, immune "
        "to fire, saved with the world. A plain `Entity` that carries a block state and, when the block had one, its block entity data. Saved keys (contract, ours: the "
        "original wrote a byte block id): `state`, `block_entity` (absent when none); the state is also synced for the renderer. `static GrabbedBlockEntity lift(ServerLevel, "
        "BlockPos)` takes the block out of the world without drops (its block entity data saved first, a container not spilled) and spawns the entity at the cell's centre. "
        "Others collide with it as with a solid box; it is pushable. Each tick when not held and not pulled (`setPulled`, not saved): gravity 0.04 then drag 0.98 (the "
        "original's order), move; on a collision the horizontal speed is damped by 0.7 and it becomes a block again in the cell it is in, dropping whatever block was "
        "there as that block's drops, restoring the block entity data; a moving-piston cell does not stop it; when not colliding, a ray along its speed that hits a block "
        "places it in the cell against the face hit; a placement the world refuses drops the block's item instead. `GrabbedBlockRenderer` (client) draws the state as "
        "the game draws a falling block (`api.md` sections FallingBlockRenderer, FallingBlockRenderState), registered in `PortalGunClient.register`. One sentence for the "
        "entity type under the table of `### Portal Gun: agarrar e lua` in `ids.md`. Gametests: `grabbedBlockFallsAndBecomesABlockAgain`, "
        "`grabbedChestKeepsItsContents` (lift a chest holding a stack; after it lands the chest holds the stack and no item entity appeared), "
        "`grabbedBlockThatCannotBePlacedDropsItsItem`, `grabbedBlockDataSurvivesSaving` (through the entity's own save and load)."),
        acc=game(G + "PortalGunGrabGameTests.java", "grabbedBlockFallsAndBecomesABlockAgain", "grabbedChestKeepsItsContents") + " && test -f " + C + "GrabbedBlockRenderer.java"),
    dict(title="Holding: the grab message and the held thing's motion", type="contract", files="`GrabHolding`, `PortalGunGrab.register`, `PortalGunGrabGameTests`, `ids.md`",
        text=("`PG/mod_PortalGun.java:811-975`, `:1036-1087`; rule `GrabRule`. Payload `good-old-times:portal_grab` (client to server, one byte: 0 toggle, 1 drop only) and "
        "`good-old-times:portal_holding` (server to client, one boolean, sent when it changes), registered from `PortalGunGrab.register()` (pattern: the three payloads "
        "of `PortalGunActions`). `GrabHolding` keeps, on the server, who holds which entity. Toggle with nothing held: the target is what the player looks at within "
        "`GrabRule.REACH`: the entity nearest along the look, no farther than the first block; else that block. `GrabRule.canGrabEntity` / `canGrabBlock` decide with the "
        "constants (a grabbable block is lifted with `GrabbedBlockEntity.lift` and held); a refusal plays `GRAB_FAIL`, a catch `GRAB_START`, both at `VOLUME_GRAB_…`. "
        "A player riding something grabs the vehicle's passenger rule as the original (`:860-870`). Toggle while holding, or the drop byte: release with `GRAB_STOP`. End "
        "of every server tick, per holder: `GrabRule.holdPoint`, `mustSnap` (jump to the player), `speed` set on the entity, fall distance cleared. Released without sound "
        "when the entity is gone, the player left, died or changed dimension, or the gun left the main hand. The options are read through one package-private, "
        "never-saved override that only gametests set and clear (the constants stay the pack's). `ids.md`: one sentence with the two payloads. Gametests: "
        "`grabKeyCatchesAFlyingBlockAndHoldsItInFront` (a `GrabbedBlockEntity` in front of a mock player with a gun: after the toggle and 10 ticks it sits within 0.5 of "
        "the hold point), `packOptionsRefuseAStoneBlock` (the stone stays, nothing is held), `withTheWhitelistOffAStoneBlockIsLifted` (override), `losingTheGunReleases`."),
        acc=game(G + "PortalGunGrabGameTests.java", "grabKeyCatchesAFlyingBlockAndHoldsItInFront", "packOptionsRefuseAStoneBlock", "withTheWhitelistOffAStoneBlockIsLifted")),
    dict(title="Fire while holding: throw or drop, never a shot", type="internal", files="`PortalGunActions.fire`, `PortalGunGrabGameTests`",
        text=("`PG/mod_PortalGun.java:673-746`. In `PortalGunActions.fire` (`" + M + "PortalGunActions.java:108`), before the shot: a player who holds something fires no portal; "
        "blue releases it and, when it is not a living thing, pushes it with `GrabRule.throwPush` away from the player; orange only releases; both play `GRAB_STOP`. The "
        "last-shot bookkeeping and the gun's last colour stay untouched in that case. Gametests: `blueFireThrowsTheHeldBlock` (it gains horizontal speed away from the "
        "player and 0.2 upward; no projectile entity exists), `orangeFireOnlyDropsIt`."),
        acc=game(G + "PortalGunGrabGameTests.java", "blueFireThrowsTheHeldBlock", "orangeFireOnlyDropsIt")),
    dict(title="Grab key on the client", type="internal", files="`PortalGunInput`, `PortalGunZoom`",
        text=("Key `key.good-old-times.portal_grab`, default G, category and registration like `RESET_KEY` (`" + C + "PortalGunInput.java:32-50`). Pressed with a gun in the "
        "main hand and no zoom: sends the toggle byte (the server decides everything else; with an empty hand it is sent too, since the full rule lets a cube or the "
        "radio be grabbed without the gun). The client remembers the last `portal_holding` value: while it is true, the zoom key sends the drop byte and does not zoom "
        "(`PortalGunZoom`), and the two fire buttons keep sending their payloads (the server turns them into throw and drop). Cleared on disconnect."),
        acc="grep -q 'portal_grab' " + C + "PortalGunInput.java && grep -qi 'holding' " + C + "PortalGunZoom.java && " + TYPECHECK + " && " + DATAGEN),
    ])

spawner = dict(name="spawner", wave=2, kind="structural", est="~3.5 h",
    context=ctx("the portal spawner, an item that reserves two cells where redstone opens and closes a chosen portal, and a snapshot of the portal network for the checkpoint "
        "of wave W3. This lane changes part 1's portal block, its block entity and the network: every existing gametest of `PortalGunGameTests` stays green."),
    owns=[(M + "PortalGun.java", ""), (M + "PortalSpawnerItem.java", ""), (M + "PortalSpawnerPayloads.java", ""), (M + "PortalBlock.java", ""), (M + "PortalBlockEntity.java", ""),
        (M + "PortalNetwork.java", ""), (D + "PortalGunData.java", ""), (T + "PortalGunRecipeDataTest.java", ""), (G + "PortalGunGameTests.java", "")],
    may=[(C + "PortalRenderer.java", "edit: draw nothing for a spawner cell with no open portal")], union=UNION_IDS,
    pair="Later lanes (W3): `screens` receives `PortalSpawnerPayloads.Open` and sends `PortalSpawnerPayloads.Set`; `checkpoint` calls `PortalNetwork.snapshot()` and `restore(ServerLevel, Snapshot)`; `moon` extends `PortalNetwork` and `PortalBlockEntity`.",
    items=[
    dict(title="Spawner item, its two cells and their saved data", type="contract", files="`PortalGun.PORTAL_SPAWNER`, `PortalSpawnerItem`, `PortalBlock`, `PortalBlockEntity`, `PortalGunData`, `PortalGunRecipeDataTest`, `PortalGunGameTests`, `ids.md`",
        text=("`PG/Portal_ItemPortalSpawner.java:22-235`, `PG/Portal_TileEntityPortal.java:51-72`, `:151-177`, `:302-348`; rule `SpawnerRule`; spec `portal-gun-portais.md` "
        "section Criador de portais. Item `good-old-times:portal_spawner` (stack 64, creative tab), registered in `PortalGun`. Used on a face: `SpawnerRule.cells` with "
        "'free' = the cell is replaceable or already a portal cell, and not a spawner; both cells become `PortalGun.PORTAL` blocks whose block entities are marked as a "
        "spawner; one item is consumed. Fields the original sets at construction and ours keeps: close-when-cut true, powered false, colour blue, channel `def`. Saved "
        "keys added to `PortalBlockEntity` (contract; all optional, an entity without `spawner` reads exactly as before, so part-1 worlds load unchanged): `spawner` "
        "(boolean), `spawner_colour`, `spawner_channel`, `spawner_player` (the placing player's name, used when the channel is `self`: the original wrote the literal "
        "owner `self`; ours is that player's pair), `spawner_set`, `spawner_type`, `spawner_top`, `spawner_close`, `powered`; the pair cell reuses `pair`. They travel in the "
        "update tag. A spawner cell with no open portal has no shape, no light and nothing drawn (`PortalBlock`, and `PortalRenderer` on the client), and the tick that "
        "clears an orphan portal cell leaves it alone. Breaking a spawner cell: with a portal open there only the spawner mark goes (both cells); otherwise both cells go; "
        "what it drops is what `:302-348` drops. Recipe: iron ingots in the four corners, diamonds left and right of an ender pearl in the middle row (`PG/mod_PortalGun.java:"
        "271-273`). Flat item model on `item/portal_spawner`; row in the existing `### Portal Gun` table of `ids.md`. `PortalGunRecipeDataTest` gains `spawnerRecipe` "
        "(and its class javadoc's count). Gametests appended to `PortalGunGameTests`: `spawnerTakesTwoCellsAndStaysInvisible`, `spawnerUsesTheOtherSideWhenTheFirstIsTaken`, "
        "`spawnerDataSurvivesSaving`."),
        acc=game(G + "PortalGunGameTests.java", "spawnerTakesTwoCellsAndStaysInvisible", "spawnerDataSurvivesSaving") + " && grep -q 'spawnerRecipe' " + T + "PortalGunRecipeDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunRecipeDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    dict(title="Redstone opens and closes the spawner's portal", type="internal", files="`PortalBlockEntity.serverTick`, `PortalNetwork` (open at fixed cells), `PortalGunGameTests`",
        text=("`PG/Portal_TileEntityPortal.java:786-846`. In the portal block entity's server tick, for a spawner cell: powered = a neighbour signal at this cell or its pair; "
        "`SpawnerRule.onSignal` decides. OPEN: `PortalNetwork` gains the way to open a portal of a key and colour at two given cells and plane (the shot's `open` starts "
        "from a hit block; this one is used only here), replacing whatever other portal stands in those cells, linking like any portal, with the open sound of the "
        "colour. CLOSE (only with close-when-cut): the network closes that portal and the two cells stay as empty spawner cells instead of becoming air. A portal a "
        "player shoots into a spawner's cells while it is unpowered is a normal portal; the next rising edge replaces it. Gametests (set `maxTicks`): "
        "`redstoneOpensTheSpawnersPortal`, `cuttingPowerClosesItWhenTheOptionIsOn`, `cuttingPowerKeepsItWhenTheOptionIsOff`, `spawnerPortalLinksWithAShotPortal` "
        "(a shot of the other colour of the same pair: `linkOf` answers)."),
        acc=game(G + "PortalGunGameTests.java", "redstoneOpensTheSpawnersPortal", "cuttingPowerClosesItWhenTheOptionIsOn", "spawnerPortalLinksWithAShotPortal")),
    dict(title="Spawner screen messages, validated on the server", type="contract", files="`PortalSpawnerPayloads`, `PortalGun.register`, `PortalSpawnerItem`, `PortalGunGameTests`, `ids.md`",
        text=("New `PortalSpawnerPayloads`: `Open` (`good-old-times:portal_spawner_open`, server to client: position, close-when-cut, colour, channel), sent to the player "
        "right after a spawner is placed; `Set` (`good-old-times:portal_spawner_set`, client to server: position, close-when-cut, button 0 … 7 or -1 for 'only the "
        "option'). The receiver of `Set` checks: the block entity at the position is a spawner, the player is alive, in that level and within 8 blocks; then writes the "
        "option and `SpawnerRule.choice(button)` to both cells (channel `self` stores that player's name). Anything else is ignored. Registered from `PortalGun.register()`. "
        "Closing the screen without choosing sends nothing: the defaults stand, as in the original. `ids.md`: both payloads in the Payloads sentence of `### Portal Gun`. "
        "Gametests calling the receiver's logic directly with a mock player: `spawnerAnswerSetsBothCells`, `spawnerAnswerFromFarAwayIsIgnored`."),
        acc=game(G + "PortalGunGameTests.java", "spawnerAnswerSetsBothCells", "spawnerAnswerFromFarAwayIsIgnored") + " && test -f " + M + "PortalSpawnerPayloads.java"),
    dict(title="Network snapshot for the checkpoint", type="contract", files="`PortalNetwork.snapshot`, `PortalNetwork.restore`, `PortalGunGameTests`",
        text=("`PG/mod_PortalGun.java:1089-1395` saves every open portal with a checkpoint and puts them back on respawn. `PortalNetwork` gains `Snapshot snapshot()` (an "
        "immutable copy of every open portal of this level's network: key, colour, cells, plane; spawner marks are block data and are not part of it) and `void "
        "restore(ServerLevel level, Snapshot snapshot)`: every portal open now is closed without sound (spawner cells stay spawner cells), then the saved ones are "
        "opened at their cells where the surface still takes them, and linked. Consumer: lane `checkpoint` of wave W3. Gametest: `networkSnapshotRestoresClosedPortals` "
        "(open two linked portals, snapshot, reset the pair, open another, restore: exactly the two saved ones are open and linked)."),
        acc=game(G + "PortalGunGameTests.java", "networkSnapshotRestoresClosedPortals")),
    ])

gear = dict(name="gear", wave=2, kind="structural", est="~3.5 h",
    context=ctx("the gun pedestal (an entity that holds a gun and, on redstone, turns and fires it) and the fall boots."),
    owns=[(M + "PortalGunGear.java", ""), (M + "GunPedestalEntity.java", ""), (M + "GunPedestalItem.java", ""), (C + "PortalGunGearClient.java", ""),
        (D + "PortalGunGearData.java", ""), (G + "PortalGunGearGameTests.java", ""), (T + "PortalGunGearDataTest.java", "")],
    may=[], union=UNION_IDS, pair="Later lanes (W3) read `PortalGunGear.PEDESTAL`, `GunPedestalEntity.gun()`, `yaw`; lane `models` replaces the no-op renderer.",
    items=[
    dict(title="Pedestal entity and item", type="contract", files="`PortalGunGear.PEDESTAL`, `GunPedestalEntity`, `GunPedestalItem`, `PortalGunGearClient`, `PortalGunGearData`, `PortalGunGearDataTest`, `ids.md`",
        text=("`PG/Portal_ItemAPG.java:22-56`, `PG/Portal_EntityAPG.java:24-83`, `:130-215`, `:297-327`; rule `PedestalRule`; spec `portal-gun-dispositivos.md` section "
        "Pedestal. Superclass chain of the original: living mob -> entity, overriding damage, interaction, tick, player contact, drops and save, with no AI, no knock-back, "
        "no sounds and no despawn; ours is a plain `Entity` (a living one would add health, a death animation and mob targeting the original switches off one by one). "
        "Type `good-old-times:portal_gun_pedestal`, 0.4 x 1.4, eye height 1.3, immune to fire, never pushed, pickable. Item `portal_gun_pedestal` (stack 1): "
        "`PedestalRule.canPlace` (top face only; on a snow layer the block under it counts), entity at x + 0.5, y + 1, z + 0.5 with `PedestalRule.yawAtPlacement`, one "
        "item consumed. Fields at construction: no gun, not firing, timers 0. Synced: the stored gun stack (empty = none; the renderer reads its colours). Saved keys "
        "(contract): `gun` (the whole stack with its components; the original kept only colour and damage), `owner` (name of the player who stored it, for a `self` gun), "
        "`firing`, `firing_timer`, `kill`, `kill_timer`; the position is the entity's own (the original's duplicate spawn coordinates are not written). Tick: it never "
        "moves; a full block in its cell or the one above marks it for removal after 80 ticks; without a full block under it it drops (next item). " + NOOP +
        "Recipe (`PG/mod_PortalGun.java:256-299`): obsidian top middle, iron ingot centre, iron ingot - redstone - iron ingot in the bottom row. Flat item model on "
        "`item/portal_gun_pedestal`; row in `### Portal Gun: equipamento` and one sentence for the entity type. New `PortalGunGearDataTest` (plain JSON): `pedestalRecipe`. "
        "Gametests: `pedestalStandsOnlyOnASolidTop`, `pedestalFacesTheQuarterTurnOfThePlayer`, `pedestalDataSurvivesSaving`."),
        acc=game(G + "PortalGunGearGameTests.java", "pedestalStandsOnlyOnASolidTop", "pedestalDataSurvivesSaving") + " && " + unit(T + "PortalGunGearDataTest.java", "pedestalRecipe", cls("portalgun", "PortalGunGearDataTest"), cls("core", "IdsDocTest")) + " && " + DATAGEN),
    dict(title="Storing the gun, giving it back, hits and drops", type="internal", files="`GunPedestalEntity.interact`, `hurtServer`, `playerTouch`",
        text=("`PG/Portal_EntityAPG.java:84-128`, `:241-276`. Right-click with a portal gun on an empty pedestal stores the stack and empties the hand. With a gun stored "
        "(`APG_GIVE_MODE = 1`): a right-click with anything else, a hit by a player's hand (not a projectile), or a player coming within `PedestalRule.GIVE_DISTANCE` "
        "gives the gun to that player's inventory and stops any firing cycle. Other damage: `PedestalRule.hit`: large smoke, and at the fifth hit inside the window the "
        "pedestal drops as its item plus the stored gun, both with pickup delay 10; the same drop when its support goes. It takes no knock-back and never dies otherwise "
        "(pedestal invincibility is off in the pack: hits do count). Gametests: `pedestalStoresAndGivesBackTheGunWithItsComponents` (a `coop_a` single-orange gun comes "
        "back equal), `walkingUpToAPedestalTakesTheGun`, `fiveQuickHitsDropPedestalAndGun`, `pedestalDropsWhenItsSupportGoes`."),
        acc=game(G + "PortalGunGearGameTests.java", "pedestalStoresAndGivesBackTheGunWithItsComponents", "fiveQuickHitsDropPedestalAndGun", "pedestalDropsWhenItsSupportGoes")),
    dict(title="Redstone: turning and firing the stored gun", type="internal", files="`GunPedestalEntity.tick`",
        text=("`PG/Portal_EntityAPG.java:130-215`. Powered = the block under the pedestal has a neighbour signal. Each tick `PedestalRule.step`; its events: `PEDESTAL_FIRE` "
        "at `VOLUME_PEDESTAL_FIRE`, `PEDESTAL_TURN` at `VOLUME_PEDESTAL_TURN`, and the shot: `PortalProjectileEntity.launch` (`" + M + "PortalProjectileEntity.java:67`) "
        "from the height the gun sits at, along the pedestal's facing, with the gun's pair (`PortalGunItem.key` needs a player: build the `ChannelKey` from the stack's "
        "channel and the saved owner name) and the colour the stored gun fired last. The yaw is synced. Gametests (set `maxTicks`): "
        "`poweredPedestalOpensAPortalOnTheWallItFaces` (a wall three blocks ahead: a portal cell of the gun's pair appears), `unpoweredPedestalRestsAtAQuarterTurn`, "
        "`poweredPedestalWithoutAGunOnlyAligns`."),
        acc=game(G + "PortalGunGearGameTests.java", "poweredPedestalOpensAPortalOnTheWallItFaces", "unpoweredPedestalRestsAtAQuarterTurn")),
    dict(title="Fall boots", type="contract", files="`PortalGunGear.FALL_BOOT`, `FALL_BOOTS`, `PortalGunGearData`, `PortalGunGearDataTest`, `ids.md`",
        text=("`PG/Portal_ItemArmor.java`, `PG/mod_PortalGun.java:260-277`, `:542-549`. `fall_boot` (stack 2, no use) and `fall_boots`: boots of the diamond tier that never "
        "wear (armour 3; toughness 0, 1.2.5 had none), pattern `src/main/java/com/goodoldtimes/ic2/Ic2Armor.java:31` and `docs/fabric-delta/26.4.md:273-275` (`Equippable` "
        "without damage on hurt), equipment layer texture `entity/equipment/humanoid/fall_boots.png` (already drawn). While worn, the wearer's fall distance is cleared "
        "every tick on the server. Recipes: one boot from iron ingots at top left and top right and in the left and right of the two lower rows, with obsidian in the "
        "middle of the two lower rows; the pair from two boots (shapeless); two boots from the pair (shapeless). Flat item models; rows in `### Portal Gun: equipamento`. "
        "`PortalGunGearDataTest`: `bootRecipes`. Gametests: `fallBootsClearTheFallDistance` (a mock player wearing them with a fall distance set: 0 after a tick; "
        "without them it stays), `fallBootsNeverWear` (damage through the armour path leaves the stack undamaged)."),
        acc=game(G + "PortalGunGearGameTests.java", "fallBootsClearTheFallDistance", "fallBootsNeverWear") + " && grep -q 'bootRecipes' " + T + "PortalGunGearDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunGearDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    ])

fixtures = dict(name="fixtures", wave=2, kind="structural", est="~4 h",
    context=ctx("three fixtures: the dissolving field (two facing emitters and the veil between them, which closes the portals of a gun carried through), the signal "
        "indicator and the launch plate (two cells that throw what touches them). The checkpoint of this area comes in wave W3."),
    owns=[(M + "PortalGunFixtures.java", ""), (M + "DissolvingFieldEmitterBlock.java", ""), (M + "DissolvingFieldBlock.java", ""), (M + "SignalIndicatorBlock.java", ""),
        (M + "LaunchPlateBlock.java", ""), (M + "LaunchPlateBlockEntity.java", ""), (M + "LaunchPlateItem.java", ""), (M + "FixturePayloads.java", ""),
        (C + "PortalGunFixturesClient.java", ""), (D + "PortalGunFixturesData.java", ""), (G + "PortalGunFixturesGameTests.java", ""), (T + "PortalGunFixturesDataTest.java", "")],
    may=[], union=UNION_IDS, pair="Later lanes (W3) read `PortalGunFixtures.DISSOLVING_FIELD`, `LAUNCH_PLATE`, `LaunchPlateBlockEntity`; `screens` receives `FixturePayloads.PlateOpen` and `CheckpointOpen` and sends `PlateSet` and `CheckpointSet`; `checkpoint` registers the receiver of `CheckpointSet` and owns this area's files then.",
    items=[
    dict(title="Dissolving field: emitters, veil, collapse, effect on guns", type="contract", files="`PortalGunFixtures.DISSOLVING_FIELD_EMITTER`, `DISSOLVING_FIELD`, `DissolvingFieldEmitterBlock`, `DissolvingFieldBlock`, data, `ids.md`",
        text=("`PG/Portal_BlockFizzler.java:24-530`; rule `FieldRule`; spec section Campo de desintegração. Blocks `dissolving_field_emitter` (with its block item, horizontal "
        "`facing` = away from its wall, hardness 0.5, drops itself, no tool) and `dissolving_field` (no item, property `axis` x or z, unbreakable, no loot); both without "
        "collision, light 10, the veil drawn translucent (its render layer set where this repo sets one for a translucent block; this area's client class is yours). "
        "Emitter placement: only on a side face of a solid block (not leaves, not a liquid). When placed: `FieldRule.span` over the cells in front; a found pair fills "
        "the gap with veil cells and plays `FIELD_START` at both ends. Survival on a neighbour change: `FieldRule.emitterStays` (else it drops), `FieldRule.fieldStays` "
        "(else the cell vanishes, which collapses the row), `FIELD_STOP` once per collapse. Effect (pack option: portals only) on an entity inside a veil cell: a player: "
        "for each portal gun in the inventory, `FieldRule.closes` -> `PortalNetwork.closeKey` or `closeColour`; when anything closed, `PortalGunSounds.RESET` at the "
        "player. A dropped item that is a gun: the same for its pair (a `self` gun without a player closes nothing). Nothing else is touched. Recipe: shapeless iron "
        "ingot + ender pearl + glass -> 2 emitters. Models: emitter from `block/dissolving_field_emitter` turned by `facing`, veil a thin plane on its axis from "
        "`block/dissolving_field`; flat item model `item/dissolving_field_emitter`. Rows in `### Portal Gun: instalações`. New `PortalGunFixturesDataTest`: `fieldRecipe`. "
        "Gametests: `fieldFillsBetweenTwoEmitters`, `emitterAloneMakesNoField`, `breakingAnEmitterCollapsesTheField`, `carryingAGunThroughTheFieldClosesItsPortals`, "
        "`singleColourGunClosesOnlyItsColour`, `droppedGunInTheFieldClosesItsPortals`."),
        acc=game(G + "PortalGunFixturesGameTests.java", "fieldFillsBetweenTwoEmitters", "breakingAnEmitterCollapsesTheField", "singleColourGunClosesOnlyItsColour") + " && " + unit(T + "PortalGunFixturesDataTest.java", "fieldRecipe", cls("portalgun", "PortalGunFixturesDataTest"), cls("core", "IdsDocTest")) + " && " + DATAGEN),
    dict(title="Signal indicator", type="contract", files="`PortalGunFixtures.SIGNAL_INDICATOR`, `SignalIndicatorBlock`, data, `ids.md`",
        text=("`PG/Portal_TileEntityEEI.java:13-39`, `PG/Portal_BlockAFP.java:45-62`, `:313-330`, `:458-483`. Block `signal_indicator` with its block item: a thin plate "
        "(1/16 deep, inset 3/16 on each side) on a wall; placed only on a side face of a full opaque block; properties horizontal `facing` and `lit`; hardness 0.3; drops "
        "itself; it pops off when its wall goes. `lit` follows, on neighbour changes, what the original's ticking block entity computed for the block behind it (read "
        "`:13-39` for the exact two conditions: a signal at that block, and the glowstone case); no block entity (the result seen is the same; recorded as a deviation). "
        "Recipe: one row of iron ingot, redstone, glass. Models off and on (`block/signal_indicator_off`, `_on`), flat item `item/signal_indicator`; rows in "
        "`### Portal Gun: instalações`; `PortalGunFixturesDataTest.indicatorRecipe`. Gametests: `indicatorLightsWhenTheBlockBehindIsPowered`, `indicatorPopsOffWithoutItsWall`."),
        acc=game(G + "PortalGunFixturesGameTests.java", "indicatorLightsWhenTheBlockBehindIsPowered", "indicatorPopsOffWithoutItsWall") + " && grep -q 'indicatorRecipe' " + T + "PortalGunFixturesDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunFixturesDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    dict(title="Launch plate: block, block entity, item, two cells", type="contract", files="`PortalGunFixtures.LAUNCH_PLATE`, `LaunchPlateBlock`, `LaunchPlateBlockEntity`, `LaunchPlateItem`, data, `ids.md`",
        text=("`PG/Portal_ItemAFP.java:24-164`, `PG/Portal_TileEntityAFP.java:17-98`, `:245-281`, `:464-528`, `PG/Portal_BlockAFP.java:45-119`, `:340-432`, `:458-556`; rule "
        "`PlateRule`; spec section Plataforma de salto. Block `launch_plate` (no block item; item `launch_plate` is `LaunchPlateItem`), block entity type `launch_plate`. "
        "No collision; outline a 0.1 slab on its support's side; hardness 0.5; properties `face` (the six sides: where its support is) and `launching`. Fields at "
        "construction, kept: horizontal 3, vertical 3, needs-power false, not launching. Saved keys (contract): `set`, `type`, `top`, `pair`, `horizontal`, `vertical`, "
        "`needs_power`; sent in the update tag. Item use: `PlateRule.secondCell`; both cells must be empty or replaceable (water, lava, fire, a snow layer and vine count "
        "as empty) and pass `PlateRule.canStay` ('pedestal near' answers false in this wave); the first cell is not the top, the second is. On a neighbour change a cell "
        "that cannot stay, or whose pair is gone, is removed with its pair. Breaking either cell removes both and drops one plate item (none in creative). Recipe "
        "(`PG/mod_PortalGun.java:370-383`): obsidian, glass, obsidian on top; empty, redstone, iron ingot; empty, iron ingot, iron ingot. Models: the pad on each of the "
        "six faces from `block/launch_plate`, and `block/launch_plate_raised` while `launching`; flat item `item/launch_plate`; rows in `### Portal Gun: instalações`; "
        "`PortalGunFixturesDataTest.plateRecipe`. Gametests: `plateTakesTwoCellsByThePlayersYaw`, `wallPlateGoesUpWhenThePlayerLooksUp`, `plateLeavesWhenItsSupportGoes`, "
        "`breakingEitherCellDropsOnePlate`, `plateDataSurvivesSaving`."),
        acc=game(G + "PortalGunFixturesGameTests.java", "plateTakesTwoCellsByThePlayersYaw", "breakingEitherCellDropsOnePlate", "plateDataSurvivesSaving") + " && grep -q 'plateRecipe' " + T + "PortalGunFixturesDataTest.java && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunFixturesDataTest" --tests "com.goodoldtimes.core.IdsDocTest" -q && ' + DATAGEN),
    dict(title="Launch plate: the launch", type="internal", files="`LaunchPlateBlock.entityInside`, `LaunchPlateBlockEntity`",
        text=("`PG/Portal_TileEntityAFP.java:283-422`, `PG/Portal_BlockAFP.java:293-303`. An entity inside a plate cell (`api.md`: `BlockBehaviour.entityInside`): never a "
        "portal shot; `PlateRule.needsPowerMet` (this cell or its pair has a neighbour signal); `PlateRule.suitable`; an entity standing on a floor or wall plate is "
        "lifted by the rule's lift and launched on the next contact; the launch sets its speed to `PlateRule.launch` (a player's speed is sent to its client), plays "
        "`PLATE_LAUNCH` at `VOLUME_PLATE_LAUNCH` and shows `launching` on both cells for `PlateRule.ANIMATION` ticks. A launched entity's fall distance is cleared once, "
        "when its vertical speed stops rising, then it is forgotten. Gametests (set `maxTicks`): `floorPlateThrowsAnItemWithTheRuleSpeeds` (compare with "
        "`PlateRule.launch`, not with numbers written in), `plateThatNeedsRedstoneWaitsForPower`, `launchedCowLandsUnhurt`, `ceilingPlatePushesDown`."),
        acc=game(G + "PortalGunFixturesGameTests.java", "floorPlateThrowsAnItemWithTheRuleSpeeds", "plateThatNeedsRedstoneWaitsForPower", "launchedCowLandsUnhurt")),
    dict(title="Fixture messages: the plate's edit, validated, and the checkpoint's two types", type="contract", files="`FixturePayloads`, `PortalGunFixtures.register`, `LaunchPlateBlock.useWithoutItem`, `ids.md`",
        text=("`PG/Portal_BlockAFP.java:262-287`, `PG/Portal_GuiAFP.java:14-113`. New `FixturePayloads` with four records, each with a public `TYPE` and `CODEC` like the "
        "payloads of `PortalGunActions`: `PlateOpen` (`good-old-times:launch_plate_open`, server to client: position, set, horizontal, vertical, needs-power), sent to a "
        "player who right-clicks a plate without sneaking (`AFP_CAN_BE_EDITED` on); `PlateSet` (`good-old-times:launch_plate_set`, client to server: position, "
        "horizontal, vertical, needs-power); and, for wave W3's checkpoint and its screen, only declared and their types registered here: `CheckpointOpen(BlockPos pos, "
        "boolean enabled, int restore, boolean portals, boolean devices, boolean message, int trigger)` (`good-old-times:test_checkpoint_open`, server to client) and "
        "`CheckpointSet` with the same fields (`good-old-times:test_checkpoint_set`, client to server); `restore` and `trigger` are the ordinals of "
        "`CheckpointRule.Restore` and `CheckpointRule.Trigger`. The receiver of `PlateSet` checks: a plate block entity there, the player alive, in that level and "
        "within 8 blocks, both strengths 0 … `PlateRule.MAX`; then writes both cells (a strength for the axis `PlateRule.axisUnused` names is ignored). All registered "
        "from `PortalGunFixtures.register()`; `CheckpointSet` gets its receiver in wave W3. `ids.md`: one sentence with the four payloads. Gametests: "
        "`plateAnswerWritesBothCells`, `plateAnswerOutOfRangeIsIgnored`."),
        acc=game(G + "PortalGunFixturesGameTests.java", "plateAnswerWritesBothCells", "plateAnswerOutOfRangeIsIgnored") + " && grep -q 'CheckpointSet' " + M + "FixturePayloads.java"),
    ])
LANES = [grab, spawner, gear, fixtures]
