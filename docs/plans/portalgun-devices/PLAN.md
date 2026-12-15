# Portal Gun 1.2.5v1, part 2 of 3: devices and the moon portal (portalgun-devices) · 2026-12-15
Request: "Planejar (só o plano, sem código agora) a execução 32 `portalgun-devices` do docs/PLANO-MESTRE.md: Portal Gun parte 2 de 3, blocos e entidades associados e o portal lunar (o disparo na lua, cujo par suga blocos e criaturas). Pendência: pending/P-038-portal-gun-blocos-e-entidades.md." Enriched: everything of the original mod that is not the gun, the two portals or the view through them: the grab key and the grabbed block, the moon portal and its suction, the portal spawner, the gun pedestal, the fall boots, the dissolving field, the launch plate, the signal indicator, the checkpoint, the three test cubes with their vent, the radio and three music discs, the energy pellet with its launcher and catcher, the heat beam with its emitter, receiver and sensor, and the three turrets with their bullet: 7 entity types, 11 blocks, 5 block entity types, 26 items, 9 payloads, 3 screens, 90 sound events. Pure rules first (JUnit without the game), then each device's server side, then what the devices do to each other, the portal crossings and the drawing. Names and look are ours; every sound is the original file. Planned on `master` 19659eb7 with no integration branch: union files are described in words; if `master` moved, the orchestrator sends `REFRESH`. Analysis: ANALYSIS.md. API sheet: api.md (written by `proto/write_api.sh`).
Decisions:
- D1 (owner, 2026-12-14): the pack's option values are literal: `GRAB_ENTITY_MODE = 0` and the block whitelist on and empty, so in play the grab key only catches a block already flying to a moon portal; the whole grab rule is written and tested behind the two constants (JUnit with other values, and gametests through a never-saved test override).
- D2 (owner, 2026-12-14): every original sound is copied: effects, turret voice lines, the radio loop, the singing turrets' song and the three disc tracks. Explicit owner decision; it replaces the line of `pending/P-038` that the disc audio would not be reproduced. Names of devices and discs stay ours; no artist or title of the original is shown.
- D3 (owner, 2026-12-14): one execution, three waves, one PR.
- Earlier (owner): names, characters, logos and look of the third-party game are not reproduced; behaviour 1:1 with the pack's version and option values.
- Planner's, owner may review (they go to a decisions pending at close, like P-064): grab motion on the server tick with factor 0.5; `self` on a spawner = the placing player's pair; signal indicator without block entity; checkpoint snapshot in memory and made of named parts (position, inventory, health, food, experience, effects) instead of the raw player data, 'restore devices' always available; the beam receiver's timeout is saved; launch plate animation as a block state; cubes and radio drawn through their item models; turret as a `Mob` of health 1, pedestal and radio as plain entities; ids `test_radio`, `test_checkpoint`, `test_turret` (rule 2 of the id table); disc ids `music_disc_closing_song`, `music_disc_radio_tune`, `music_disc_second_closing_song` with comparator outputs 1, 2, 3; moon aim from the `SUN_ANGLE` attribute; the zoom key drops a held thing through a `portal_holding` state sent to the client; pack-unreachable branches not written (field destroying items and creatures, beam damage, key lock on the plate); `dinosaur_fizzle*` and `turret_collide*` sounds not imported; not drawn: the pellet's scorch marks, the receiver's spinning lens, the gun's half recoil in the field.
- Not in this plan: the view through portals (execution 33); EMC rows (the `ee2-transmutation` run is not merged); the closing docs of profile § Closing docs: rows 32 of `docs/PLANO-MESTRE.md` and of `docs/OBJETIVO.md`, `docs/GLOSSARIO.md` (protected: the new terms are grab, grabbed block, moon portal, spawner, pedestal, dissolving field, launch plate, checkpoint, test cube, vent, pellet, heat beam, turret), the corrections of `pending/P-038` listed in ANALYSIS section 5, a visual-conference pending like P-063 and a decisions pending like P-064. When `storage-music` runs it copies two of the same audio files for the music box; the two runs share no file.
Size: large: 22 lanes in 3 waves, 87 items (roadmap estimate: 7 lanes / 35; the analysis said about 11 / 50). The count grew for two measured reasons: the profile's ceiling of 12 files a lane splits the 25 empty area classes and their wiring into four mechanical lanes, and each of the seven areas needs a server lane (W2) and a client or cross-device lane (W3), since a device can only cite another once that one is merged. Lanes of at most 5 items and 12 source files (generated PNG files and whole folders are not counted). `docs/modpack/ids.md` is owned by lane `base` in W1 and treated as a union file in W2 and W3 (each lane appends rows and sentences inside its own `### Portal Gun: <área>` section). At most three lanes run at once; the others of the wave wait for a slot. Owner option, if the size is a concern: the PR can be cut after W2 (every device works alone) and W3 run as a second execution; the plan does not change.
Assumptions the plan verifies by test (a failure is a QUESTION, not a workaround): `SUN_ANGLE` reads 180 at the midnight marker, so the moon rule's fraction is the original's (moon); a gametest class without tests loads (names); a client receives a payload type it has no receiver for without failing, between W2 and W3 (spawner, fixtures); the fresh death drops can be told from other items (checkpoint); 20 generic damage on a player at health 1 kills through armour as the original's did (moon, pellet); the open sky above a gametest structure lets a 300-block ray pass (moon). Not measurable before the code exists, for the owner's visual check at close: the look of every device, the three screens at the smallest window, that the moon still crosses the sky where the aim rule expects it.
Regeneration: PLAN.md and the lane files are written by `proto/write_plan.py`; a scope granted later is edited in the lane file and the script is never rerun.

## Names
Every name is in lane `names` (items portalgun-devices-5 and portalgun-devices-6: 39 names and 21 screen, chat and key texts, both languages) and every subtitle in the table below; no `c:` tag is created (the one new tag, `good-old-times:portal_support_below`, is not shown to the player).

## Sounds
Imported by lane `sounds` from `.reference/ftb-retro/original/mods/portalgun/resources/` (D2). Constants in `PortalGunSounds` are the upper-case event names.
| Event (`portalgun.` +) | Files | Volume | Subtitle (en / pt) |
|---|---|---|---|
| `plate_launch` | afp_launch | 0.5 | Launch Plate launches / Plataforma de Salto lança |
| `pedestal_fire` | apg_firing | 0.4 | Pedestal charges / Pedestal carrega |
| `pedestal_turn` | apg_turn | 0.2 | Pedestal turns / Pedestal gira |
| `vent_open` | dropper_iris_open_01, dropper_iris_open_02 | 0.1 | Vent opens / Duto se abre |
| `vent_close` | dropper_iris_close_01 | 0.1 | Vent closes / Duto se fecha |
| `pellet_bounce` | energy_bounce1, energy_bounce2 | 0.4 | Energy Pellet bounces / Esfera de Energia quica |
| `pellet_burst` | energy_sing_explosion1 | 0.4, and 1.0 when it kills | Energy Pellet bursts / Esfera de Energia estoura |
| `pellet_launch` | energy_sing_flyby1, energy_sing_flyby2 | 0.5 | Energy Pellet launches / Esfera de Energia é lançada |
| `pellet_caught` | superphys_small_zap1 … superphys_small_zap4 | 1.0 | Energy Pellet is caught / Esfera de Energia é capturada |
| `field_start` | fizzler_start_01 | 0.1 | Dissolving Field powers up / Campo de Desintegração liga |
| `field_stop` | fizzler_shutdown_01 | 0.3 | Dissolving Field powers down / Campo de Desintegração desliga |
| `beam_start` | laser_activation_01 | 0.1 | Heat Beam ignites / Feixe Térmico acende |
| `beam_receiver_on` | laser_node_power_on | 0.3 | Beam Receiver powers up / Receptor de Feixe liga |
| `beam_receiver_off` | laser_node_power_off | 0.3 | Beam Receiver powers down / Receptor de Feixe desliga |
| `beam_burn` | pl_burnpain1 … pl_burnpain3 | 0.2 | Heat Beam sears / Feixe Térmico queima |
| `grab_start` | object_use_start_01 | 0.3 | Portal Gun grabs / Arma de Portais agarra |
| `grab_stop` | object_use_stop_01 | 0.3 | Portal Gun lets go / Arma de Portais solta |
| `grab_fail` | object_use_failure_01 | 0.3 | Portal Gun grabs nothing / Arma de Portais não agarra nada |
| `cube_bounce` | phys_bouncy_cube_lg_01 … phys_bouncy_cube_lg_04 | 0.2 | Cube bounces / Cubo quica |
| `turret_deploy_move` | deploy (1 file) | 0.4 | Turret opens / Torreta se abre |
| `turret_retract_move` | retract (1) | 0.4 | Turret closes / Torreta se fecha |
| `turret_shoot` | shoot (3) | 0.4 | Turret fires / Torreta atira |
| `turret_ricochet` | ric (5) | 0.05 | Bullet ricochets / Bala ricocheteia |
| `turret_bullet_pass` | bulletltor (11) | 0.1 | Bullet whizzes / Bala zune |
| `turret_bullet_hit` | flesh_impact_bullet (5) | 0.05 | Bullet hits / Bala acerta |
| `pellet_hum_1` … `pellet_hum_17` | `heploop/energy_sing_<n>_loop` | 0.3 | Energy Pellet hums / Esfera de Energia zumbe |
| `radio_1` … `radio_22` | `radioloop/radioloop<n>a.wav`, converted to Ogg | 0.4 | Radio plays / Rádio toca |
| `turret_voice_active` | `turret/turret_active*` (7) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_autosearch` | `turret/turret_autosearch*` (5) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_deploy` | `turret/turret_deploy*` (5) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_disabled` | `turret/turret_disabled*` (6) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_drowning` | `turret/turret_fizzler*` (1) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_onfire` | `turret/turret_onfire*` (10) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_pickup` | `turret/turret_pickup*` (10) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_retire` | `turret/turret_retire*` (6) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_search` | `turret/turret_search*` (3) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_shotat` | `turret/turret_shotat*` (3) | 0.4 | Turret speaks / Torreta fala |
| `turret_voice_launched` | `turret/turretlaunched*` (11) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_deploy` | `turret/defective_deploy*` (7) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_dryfire` | `turret/defective_dryfire*` (9) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_around` | `turret/defective_entityaround*` (5) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_intro` | `turret/defective_intro*` (6) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_lost` | `turret/defective_losttarget*` (11) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_pickup` | `turret/defective_pickup*` (5) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_retire` | `turret/defective_retire*` (6) | 0.4 | Turret speaks / Torreta fala |
| `faulty_voice_found` | `turret/defective_targetfound*` (10) | 0.4 | Turret speaks / Torreta fala |
| `singing_voice_death` | `turret/different_death*` (1) | 0.4 | Turret speaks / Torreta fala |
| `singing_voice_intro` | `turret/different_intro*` (1) | 0.4 | Turret speaks / Torreta fala |
| `singing_voice_chatter` | `turret/different_turret*` (11) | 0.4 | Turret speaks / Torreta fala |
| `turret_serenade` | streaming `turret_wife_serenade.ogg`, saved as `music/turret_song.ogg` (98.77 s) | as a record | Turrets sing / Torretas cantam |
| `disc_closing_song`, `disc_radio_tune`, `disc_second_closing_song` | streaming `stillalive.ogg`, `radioloop.ogg`, `wantyougone.ogg`, saved as `music/closing_song.ogg`, `radio_tune.ogg`, `second_closing_song.ogg` (176.48 s, 22.0 s, 141.51 s) | jukebox | none, like the game's discs |

| Id | Item | Files (symbol) | Type (internal/contract) | Acceptance (command) |
|---|---|---|---|---|
| portalgun-devices-1 | Registration classes of the seven areas | `PortalGun.register`, `PortalGun{Grab,Gear,Fixtures,Cubes,Pellet,Beam,Turrets}` | internal | in `base.md` |
| portalgun-devices-2 | Id table: the Portal Gun paragraph and seven sections | `docs/modpack/ids.md` | internal | in `base.md` |
| portalgun-devices-3 | Spec index: devices, pack options, decisions | `docs/modpack/portal-gun.md` | internal | in `base.md` |
| portalgun-devices-4 | Gametest classes of the areas and their closed lists | `PortalGun{…}GameTests` ×9, gametest `fabric.mod.json`, `EntryPointsTest.PORTALGUN_AREA_GAMETESTS` | internal | in `names.md` |
| portalgun-devices-5 | Names of items, blocks, entities and songs | lang ×2, `PortalGunNamesDataTest.namesAreTheChosenOnes` | internal | in `names.md` |
| portalgun-devices-6 | Screen, chat and key texts | lang ×2, `PortalGunNamesDataTest.screenTextsAreTheChosenOnes` | internal | in `names.md` |
| portalgun-devices-7 | Datagen classes of the six areas | `PortalGunData.addProviders`, `PortalGun{Gear,Fixtures,Cubes,Pellet,Beam,Turrets}Data` | internal | in `art.md` |
| portalgun-devices-8 | Block textures | `tools/textures/portalgun_devices.py`, `textures/block/` (33 files) | internal | in `art.md` |
| portalgun-devices-9 | Item textures and the boots layer | `tools/textures/portalgun_devices.py`, `textures/item/` (19 files), `fall_boots.png` | internal | in `art.md` |
| portalgun-devices-10 | Client classes of the six areas | `PortalGunClient.register`, `PortalGun{Gear,Fixtures,Cubes,Pellet,Beam,Turrets}Client` | internal | in `sounds.md` |
| portalgun-devices-11 | Device effect sounds | `sounds/portalgun/`, `sounds.json`, `PortalGunSounds`, `PortalGunSoundsDataTest`, lang ×2 | contract | in `sounds.md` |
| portalgun-devices-12 | Turret sounds and voices | `sounds/portalgun/turret/`, `sounds.json`, `PortalGunSounds`, `PortalGunSoundsDataTest`, lang ×2 | contract | in `sounds.md` |
| portalgun-devices-13 | Radio pieces and the four music tracks | `sounds/portalgun/`, `sounds/portalgun/music/`, `sounds.json`, `PortalGunSounds`, `PortalGunSoundsDataTest`, lang ×2 | contract | in `sounds.md` |
| portalgun-devices-14 | Grab rule behind the two pack constants | `GrabRule`, `GrabRuleTest`, `portal-gun-portais.md` § Agarrar | internal | in `rules-portal.md` |
| portalgun-devices-15 | Moon rule: aim, countdown, pull, arrival | `MoonRule`, `MoonRuleTest`, `portal-gun-portais.md` § Portal lunar | internal | in `rules-portal.md` |
| portalgun-devices-16 | Spawner rule: cells, type, redstone edges, screen grid | `SpawnerRule`, `SpawnerRuleTest`, `portal-gun-portais.md` § Criador de portais | internal | in `rules-portal.md` |
| portalgun-devices-17 | Placement: a floor near a pedestal, a support read one block lower | `PlacementRule.Cells`, `PlacementRuleTest.Grid`, `PortalNetwork.cellsOf`, `PortalNetwork.SUPPORT_BELOW`, `PortalNetwork.closeColour` | contract | in `rules-portal.md` |
| portalgun-devices-18 | A shot at vine or short grass opens nothing | `PortalProjectileEntity.tick`, `PortalGunGameTests` | internal | in `rules-portal.md` |
| portalgun-devices-19 | Pedestal rule | `PedestalRule`, `PedestalRuleTest`, spec § Pedestal | internal | in `rules-devices.md` |
| portalgun-devices-20 | Dissolving field rule | `FieldRule`, `FieldRuleTest`, spec § Campo de desintegração | internal | in `rules-devices.md` |
| portalgun-devices-21 | Launch plate rule | `PlateRule`, `PlateRuleTest`, spec § Plataforma de salto | internal | in `rules-devices.md` |
| portalgun-devices-22 | Checkpoint rule | `CheckpointRule`, `CheckpointRuleTest`, spec § Ponto de controle | internal | in `rules-devices.md` |
| portalgun-devices-23 | Cube and vent rule | `CubeRule` (nested `Vent`), `CubeRuleTest`, spec § Cubos, § Dutos | internal | in `rules-devices.md` |
| portalgun-devices-24 | Pellet rule | `PelletRule`, `PelletRuleTest`, `portal-gun-energia.md` § Esfera de energia | internal | in `rules-energy.md` |
| portalgun-devices-25 | Beam rule: the segment walk | `BeamRule`, `BeamRuleTest`, `portal-gun-energia.md` § Feixe térmico | internal | in `rules-energy.md` |
| portalgun-devices-26 | Turret rule: who is a target, sight, turning | `TurretRule`, `TurretRuleTest`, `portal-gun-torretas.md` § Alvo | internal | in `rules-energy.md` |
| portalgun-devices-27 | Turret cycle: states, timers, voices, song | `TurretCycle`, `TurretCycleTest`, `portal-gun-torretas.md` § Estados, § Vozes, § Canção | internal | in `rules-energy.md` |
| portalgun-devices-28 | Bullet rule | `BulletRule`, `BulletRuleTest`, `portal-gun-torretas.md` § Bala | internal | in `rules-energy.md` |
| portalgun-devices-29 | Grabbed block entity | `PortalGunGrab.GRABBED_BLOCK`, `GrabbedBlockEntity`, `PortalGunClient`, `GrabbedBlockRenderer`, `PortalGunGrabGameTests`, `ids.md` | contract | in `grab.md` |
| portalgun-devices-30 | Holding: the grab message and the held thing's motion | `GrabHolding`, `PortalGunGrab.register`, `PortalGunGrabGameTests`, `ids.md` | contract | in `grab.md` |
| portalgun-devices-31 | Fire while holding: throw or drop, never a shot | `PortalGunActions.fire`, `PortalGunGrabGameTests` | internal | in `grab.md` |
| portalgun-devices-32 | Grab key on the client | `PortalGunInput`, `PortalGunZoom` | internal | in `grab.md` |
| portalgun-devices-33 | Spawner item, its two cells and their saved data | `PortalGun.PORTAL_SPAWNER`, `PortalSpawnerItem`, `PortalBlock`, `PortalBlockEntity`, `PortalGunData`, `PortalGunRecipeDataTest`, `PortalGunGameTests`, `ids.md` | contract | in `spawner.md` |
| portalgun-devices-34 | Redstone opens and closes the spawner's portal | `PortalBlockEntity.serverTick`, `PortalNetwork` (open at fixed cells), `PortalGunGameTests` | internal | in `spawner.md` |
| portalgun-devices-35 | Spawner screen messages, validated on the server | `PortalSpawnerPayloads`, `PortalGun.register`, `PortalSpawnerItem`, `PortalGunGameTests`, `ids.md` | contract | in `spawner.md` |
| portalgun-devices-36 | Network snapshot for the checkpoint | `PortalNetwork.snapshot`, `PortalNetwork.restore`, `PortalGunGameTests` | contract | in `spawner.md` |
| portalgun-devices-37 | Pedestal entity and item | `PortalGunGear.PEDESTAL`, `GunPedestalEntity`, `GunPedestalItem`, `PortalGunGearClient`, `PortalGunGearData`, `PortalGunGearDataTest`, `ids.md` | contract | in `gear.md` |
| portalgun-devices-38 | Storing the gun, giving it back, hits and drops | `GunPedestalEntity.interact`, `hurtServer`, `playerTouch` | internal | in `gear.md` |
| portalgun-devices-39 | Redstone: turning and firing the stored gun | `GunPedestalEntity.tick` | internal | in `gear.md` |
| portalgun-devices-40 | Fall boots | `PortalGunGear.FALL_BOOT`, `FALL_BOOTS`, `PortalGunGearData`, `PortalGunGearDataTest`, `ids.md` | contract | in `gear.md` |
| portalgun-devices-41 | Dissolving field: emitters, veil, collapse, effect on guns | `PortalGunFixtures.DISSOLVING_FIELD_EMITTER`, `DISSOLVING_FIELD`, `DissolvingFieldEmitterBlock`, `DissolvingFieldBlock`, data, `ids.md` | contract | in `fixtures.md` |
| portalgun-devices-42 | Signal indicator | `PortalGunFixtures.SIGNAL_INDICATOR`, `SignalIndicatorBlock`, data, `ids.md` | contract | in `fixtures.md` |
| portalgun-devices-43 | Launch plate: block, block entity, item, two cells | `PortalGunFixtures.LAUNCH_PLATE`, `LaunchPlateBlock`, `LaunchPlateBlockEntity`, `LaunchPlateItem`, data, `ids.md` | contract | in `fixtures.md` |
| portalgun-devices-44 | Launch plate: the launch | `LaunchPlateBlock.entityInside`, `LaunchPlateBlockEntity` | internal | in `fixtures.md` |
| portalgun-devices-45 | Fixture messages: the plate's edit, validated, and the checkpoint's two types | `FixturePayloads`, `PortalGunFixtures.register`, `LaunchPlateBlock.useWithoutItem`, `ids.md` | contract | in `fixtures.md` |
| portalgun-devices-46 | Cube entity and its three items | `PortalGunCubes.TEST_CUBE`, `WEIGHT_CUBE`, `FRIENDLY_CUBE`, `PRISM_CUBE`, `CubeEntity`, `CubeItem`, data, `ids.md` | contract | in `cubes.md` |
| portalgun-devices-47 | Cube interactions: poppy, hearts, cyan dye, healing | `CubeEntity.interact`, `PortalGunCubes` (player tick) | internal | in `cubes.md` |
| portalgun-devices-48 | Cube vent | `PortalGunCubes.CUBE_VENT`, three vent items, `CubeVentBlock`, `CubeVentBlockEntity`, data, `ids.md` | contract | in `cubes.md` |
| portalgun-devices-49 | Radio | `PortalGunCubes.TEST_RADIO`, `RADIO_ITEM`, `RadioEntity`, data, `ids.md` | contract | in `cubes.md` |
| portalgun-devices-50 | Music discs, their songs and the radio recipe | three disc items, `jukebox_song/*.json`, `PortalGunCubesData`, `PortalGunCubesDataTest`, `ids.md` | contract | in `cubes.md` |
| portalgun-devices-51 | Launcher and catcher blocks | `PortalGunPellet.PELLET_LAUNCHER`, `PELLET_CATCHER`, `PELLET_DEVICE`, two blocks, `PelletDeviceBlockEntity`, data, `ids.md` | contract | in `pellet.md` |
| portalgun-devices-52 | Launcher cycle and the pellet's flight | `PortalGunPellet.ENERGY_PELLET`, `PelletEntity`, `PelletDeviceBlockEntity` (launcher tick), `ids.md` | contract | in `pellet.md` |
| portalgun-devices-53 | What the pellet hits: living things and the catcher | `PelletEntity` (entity and catcher hits), `PelletCatcherBlock` (redstone, release) | internal | in `pellet.md` |
| portalgun-devices-54 | Emitter, receiver and sensor blocks | `PortalGunBeam.HEAT_BEAM_EMITTER`, `HEAT_BEAM_RECEIVER`, `HEAT_BEAM_SENSOR`, `HEAT_BEAM_DEVICE`, blocks, `HeatBeamBlockEntity`, data, `ids.md` | contract | in `beam.md` |
| portalgun-devices-55 | The emitter's beam in the world | `HeatBeamBlockEntity` (emitter tick, `segments()`, sync) | contract | in `beam.md` |
| portalgun-devices-56 | Creatures in the beam; receiver and sensor | `HeatBeamBlockEntity` (effects, receiver tick), `HeatBeamReceiverBlock` (redstone) | internal | in `beam.md` |
| portalgun-devices-57 | Turret entity and its three items | `PortalGunTurrets.TEST_TURRET`, three items, `TurretEntity`, `TurretItem`, data, `ids.md` | contract | in `turrets.md` |
| portalgun-devices-58 | Guard turret: finding a target, opening, searching, closing | `TurretEntity` (server AI step) | internal | in `turrets.md` |
| portalgun-devices-59 | Firing and the bullet | `PortalGunTurrets.TURRET_BULLET`, `TurretBulletEntity`, `TurretEntity` (fire event), `ids.md` | contract | in `turrets.md` |
| portalgun-devices-60 | Knocked over, hurt, burning, drowning, bouncing | `TurretEntity` (`hurtServer`, tick, `knockOver`, `interact`) | internal | in `turrets.md` |
| portalgun-devices-61 | Singing and faulty turrets | `TurretEntity` (singing step) | internal | in `turrets.md` |
| portalgun-devices-62 | Moon portal in the network, opened by an aimed shot | `PortalNetwork` (`moon` entry, `openMoon`, `moonLinked`), `PortalBlockEntity` (`moon_link`), `PortalGunActions.fire`, `PortalGunGrabGameTests` | contract | in `moon.md` |
| portalgun-devices-63 | Suction of the moon-linked portal | `MoonPull`, `PortalBlockEntity.serverTick` | internal | in `moon.md` |
| portalgun-devices-64 | Arrival at the moon portal | `MoonPull` (arrival), `PortalGunActions` (`portal_moon` payload), `PortalGunZoom`, `ids.md` | contract | in `moon.md` |
| portalgun-devices-65 | Shots and floors that cite a device | `PortalGunActions.fire`, `PortalNetwork.cellsOf` (`pedestalNear`), `PortalProjectileEntity.tick` | internal | in `moon.md` |
| portalgun-devices-66 | Through a portal: pellet, bullet, turret, and what never travels | `TravelRule.Entry`, `TravelRule.exit`, `TravelExitTest`, `PortalTravel`, `PortalGunGameTests` (one call site) | contract | in `links.md` |
| portalgun-devices-67 | Pellet against turret, cube, grabbed block and pedestal | `PelletEntity` (entity hits) | internal | in `links.md` |
| portalgun-devices-68 | Turret sight through a pair of wall portals | `TurretEntity` (target search) | internal | in `links.md` |
| portalgun-devices-69 | Cube and launch plate against the other devices | `CubeEntity` (push), `LaunchPlateBlockEntity`/`LaunchPlateBlock` (who is launched), `GrabbedBlockEntity` (landing) | internal | in `links.md` |
| portalgun-devices-70 | Holding the other devices, behind the pack constants | `GrabHolding` (kinds, orientation) | internal | in `links.md` |
| portalgun-devices-71 | Checkpoint block and its options | `PortalGunFixtures.TEST_CHECKPOINT`, `CheckpointBlock`, `CheckpointBlockEntity`, data, `ids.md` | contract | in `checkpoint.md` |
| portalgun-devices-72 | Redstone trigger | `CheckpointBlockEntity` (tick), `CheckpointBlock` (signal) | internal | in `checkpoint.md` |
| portalgun-devices-73 | Setting the checkpoint and its snapshot | `Checkpoints` (`set`, snapshot), `CheckpointBlockEntity` (tick) | internal | in `checkpoint.md` |
| portalgun-devices-74 | Death and return | `Checkpoints` (`onDeath`, `restore`), `PortalGunFixtures.register` (events) | internal | in `checkpoint.md` |
| portalgun-devices-75 | Checkpoint edit messages, validated on the server | `PortalGunFixtures.register` (receiver of `CheckpointSet`), `CheckpointBlock` (placement), `ids.md` | contract | in `checkpoint.md` |
| portalgun-devices-76 | Spawner screen | `SpawnerScreen`, `DeviceScreenGeometry.spawnerButton`, `PortalGunClient.register` | internal | in `screens.md` |
| portalgun-devices-77 | Launch plate screen | `PlateScreen`, `DeviceScreenGeometry.plateButton`, `PortalGunFixturesClient.register` | internal | in `screens.md` |
| portalgun-devices-78 | Checkpoint screen | `CheckpointScreen`, `DeviceScreenGeometry.checkpointButton`, `PortalGunFixturesClient.register` | internal | in `screens.md` |
| portalgun-devices-79 | Pedestal model, renderer and skin | `GunPedestalModel`, `GunPedestalRenderer`, `PedestalGeometry`, `PortalGunGearClient`, `pedestal.png` | internal | in `models.md` |
| portalgun-devices-80 | Cube and radio renderers | `CubeRenderer`, `RadioRenderer`, `PortalGunCubesClient` | internal | in `models.md` |
| portalgun-devices-81 | Pellet renderer | `PelletRenderer`, `PortalGunPelletClient`, `pellet.png` | internal | in `models.md` |
| portalgun-devices-82 | Beam through linked portals | `HeatBeamBlockEntity` (`World.portal`) | internal | in `beam2.md` |
| portalgun-devices-83 | Prism cubes, turrets, pellets and what stops the beam | `HeatBeamBlockEntity` (`World.prism`, entity kinds) | internal | in `beam2.md` |
| portalgun-devices-84 | Beam renderer | `HeatBeamRenderer`, `BeamGeometry`, `PortalGunBeamClient` | internal | in `beam2.md` |
| portalgun-devices-85 | Turret model and its geometry | `TurretModel`, `TurretGeometry`, `TurretGeometryTest` | internal | in `turret-client.md` |
| portalgun-devices-86 | Turret renderer and the three skins | `TurretRenderer`, `PortalGunTurretsClient`, `portalgun_turrets.py`, three skins | internal | in `turret-client.md` |
| portalgun-devices-87 | Bullet renderer | `TurretBulletRenderer`, `PortalGunTurretsClient`, `turret_bullet.png` | internal | in `turret-client.md` |

The Acceptance commands are in the lane files (one per item, under its heading); `acceptance.py <lane>.md <worktree>` runs them. All 87 were run at `master` 19659eb7 on 2026-12-15: every one exits non-zero (red), none is a refactor; `plan_lint.sh` answers `PLAN LINT OK: 22 lane(s) in 3 wave(s)`. Items that change part-1 behaviour (portalgun-devices-17, -18, -31, -33, -34, -62, -65, -66) keep every existing test of `PortalGunGameTests` and of the rule tests green: their Acceptance runs the whole gametest suite.

| Wave | Lane | Items | Port | Files (lines) | Kind | Estimate |
|---|---|---|---|---|---|---|
| W1 | base | portalgun-devices-1…3 | — | 10 (1040) | mechanical | ~1 h |
| W1 | names | portalgun-devices-4…6 | — | 12 (203) | mechanical | ~1 h |
| W1 | art | portalgun-devices-7…9 | — | 15 (242) | mechanical | ~1.5 h |
| W1 | sounds | portalgun-devices-10…13 | — | 10 (446) | mechanical | ~1.5 h |
| W1 | rules-portal | portalgun-devices-14…18 | — | 12 (2243) | structural | ~3 h |
| W1 | rules-devices | portalgun-devices-19…23 | — | 11 (0) | structural | ~3 h |
| W1 | rules-energy | portalgun-devices-24…28 | — | 12 (0) | structural | ~3.5 h |
| W2 | grab | portalgun-devices-29…32 | — | 9 (422) | structural | ~3 h |
| W2 | spawner | portalgun-devices-33…36 | — | 9 (2166) | structural | ~3.5 h |
| W2 | gear | portalgun-devices-37…40 | — | 7 (0) | structural | ~3.5 h |
| W2 | fixtures | portalgun-devices-41…45 | — | 12 (0) | structural | ~4 h |
| W2 | cubes | portalgun-devices-46…50 | — | 10 (0) | structural | ~4 h |
| W2 | pellet | portalgun-devices-51…53 | — | 9 (0) | structural | ~3 h |
| W2 | beam | portalgun-devices-54…56 | — | 7 (0) | structural | ~3 h |
| W2 | turrets | portalgun-devices-57…61 | — | 8 (0) | structural | ~4 h |
| W3 | moon | portalgun-devices-62…65 | — | 7 (1029) | structural | ~3.5 h |
| W3 | links | portalgun-devices-66…70 | — | 12 (1709) | structural | ~3.5 h |
| W3 | checkpoint | portalgun-devices-71…75 | — | 7 (0) | structural | ~4 h |
| W3 | screens | portalgun-devices-76…78 | — | 7 (33) | structural | ~2.5 h |
| W3 | models | portalgun-devices-79…81 | — | 13 (0) | structural | ~3 h |
| W3 | beam2 | portalgun-devices-82…84 | — | 6 (0) | structural | ~3 h |
| W3 | turret-client | portalgun-devices-85…87 | — | 11 (0) | structural | ~3 h |

Dependencies: W1 has no inner dependency (four mechanical lanes on sonnet, three rule lanes). W2: every lane needs `base`, `names`, `art`, `sounds` and its rule lane (`grab`, `spawner` <- `rules-portal`; `gear`, `fixtures`, `cubes` <- `rules-devices`; `pellet`, `beam`, `turrets` <- `rules-energy`); `fixtures` calls `PortalNetwork.closeColour` of `rules-portal`. W3: `moon` <- `grab`, `spawner`, `gear`, `fixtures`; `links` <- `grab`, `gear`, `fixtures`, `cubes`, `pellet`, `turrets`; `checkpoint` <- `spawner` (network snapshot), `fixtures` (the area's files, `FixturePayloads`), and the five device entity types; `screens` <- `spawner`, `fixtures`; `models` <- `gear`, `cubes`, `pellet`; `beam2` <- `beam`, `cubes`, `pellet`, `turrets`; `turret-client` <- `turrets`. Part-1 files change in every wave, one owner per wave: `PortalNetwork.java` (rules-portal, spawner, moon), `PortalBlockEntity.java` (spawner, moon), `PortalGunActions.java` (grab, moon), `PortalProjectileEntity.java` (rules-portal, moon), `PortalGunGameTests.java` (rules-portal, spawner, links), `PortalGunClient.java` (sounds, grab, screens), `PortalGunZoom.java` (grab, moon).
