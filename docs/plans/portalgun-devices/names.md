# names · portalgun-devices · wave W1 · port — · 3 items · 12 files (~203 existing lines)
Kind: mechanical
Context: The empty gametest classes of the device areas with their closed lists, and every name and screen text of the run in both languages. Rules of the repo: ids are contract and never renamed; names in `en_us.json` and `pt_br.json` are the ones written here (ours, never the original's: its names are a third-party game's and appear in no id, lang value, class name, comment or doc); a comment in code never carries an item id of the plan, a decision id or a section sign; lang files are union files: append the new keys after the last `portalgun`/`portal_gun` key of each file, same keys in both. This lane copies lists from the plan: where a list here and the code disagree, stop with a QUESTION instead of choosing.
Owns: `src/gametest/java/com/goodoldtimes/gametest/PortalGunGrabGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunGearGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunFixturesGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunCheckpointGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunCubesGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunPelletGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunBeamGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunTurretsGameTests.java` (new) `src/gametest/java/com/goodoldtimes/gametest/PortalGunLinksGameTests.java` (new) `src/gametest/resources/fabric.mod.json` (64) `src/test/java/com/goodoldtimes/EntryPointsTest.java` (139) `src/test/java/com/goodoldtimes/portalgun/PortalGunNamesDataTest.java` (new)
May touch the minimum of: —
Union: `src/main/resources/assets/*/lang/*.json` `src/main/resources/fabric.mod.json` `src/main/generated/**`
Pair: —

## portalgun-devices-4 · Gametest classes of the areas and their closed lists · internal
Create `PortalGunGrabGameTests`, `PortalGunGearGameTests`, `PortalGunFixturesGameTests`, `PortalGunCheckpointGameTests`, `PortalGunCubesGameTests`, `PortalGunPelletGameTests`, `PortalGunBeamGameTests`, `PortalGunTurretsGameTests`, `PortalGunLinksGameTests` in `src/gametest/java/com/goodoldtimes/gametest/`: public classes with a javadoc line and no test yet (pattern of the class header: `ForestryEnergyGameTests.java`). List them in `src/gametest/resources/fabric.mod.json` in that order right after `com.goodoldtimes.gametest.PortalGunGameTests`. In `EntryPointsTest`: a list `PORTALGUN_AREA_GAMETESTS` with the nine names in that order (javadoc like its neighbours) and, in `gametestModListsItsClassesInOrder`, `expected.addAll(expected.indexOf("PortalGunGameTests") + 1, PORTALGUN_AREA_GAMETESTS);` after the Forestry line. If the gametest run refuses a class without tests, give each class one `@GameTest` named `areaLoads` that only calls `helper.succeed()`.
Acceptance: `grep -q 'PORTALGUN_AREA_GAMETESTS' src/test/java/com/goodoldtimes/EntryPointsTest.java && test -f src/gametest/java/com/goodoldtimes/gametest/PortalGunLinksGameTests.java && JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test --tests "com.goodoldtimes.EntryPointsTest" -q && JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew runGameTest -q`.

## portalgun-devices-5 · Names of items, blocks, entities and songs · internal
Append to both lang files (key = English / Portuguese):
  - `item.good-old-times.portal_spawner` = `Portal Spawner` / `Criador de Portais`
  - `item.good-old-times.portal_gun_pedestal` = `Portal Gun Pedestal` / `Pedestal da Arma de Portais`
  - `item.good-old-times.fall_boot` = `Fall Boot` / `Bota de Queda`
  - `item.good-old-times.fall_boots` = `Fall Boots` / `Botas de Queda`
  - `block.good-old-times.dissolving_field_emitter` = `Dissolving Field Emitter` / `Emissor de Campo de Desintegração`
  - `block.good-old-times.dissolving_field` = `Dissolving Field` / `Campo de Desintegração`
  - `block.good-old-times.launch_plate` = `Launch Plate` / `Plataforma de Salto`
  - `item.good-old-times.launch_plate` = `Launch Plate` / `Plataforma de Salto`
  - `block.good-old-times.signal_indicator` = `Signal Indicator` / `Indicador de Sinal`
  - `item.good-old-times.weight_cube` = `Weight Cube` / `Cubo de Peso`
  - `item.good-old-times.friendly_cube` = `Friendly Cube` / `Cubo Amigo`
  - `item.good-old-times.prism_cube` = `Prism Cube` / `Cubo Prisma`
  - `block.good-old-times.cube_vent` = `Cube Vent` / `Duto de Cubos`
  - `item.good-old-times.weight_cube_vent` = `Weight Cube Vent` / `Duto de Cubos de Peso`
  - `item.good-old-times.friendly_cube_vent` = `Friendly Cube Vent` / `Duto de Cubos Amigos`
  - `item.good-old-times.prism_cube_vent` = `Prism Cube Vent` / `Duto de Cubos Prisma`
  - `block.good-old-times.pellet_launcher` = `Pellet Launcher` / `Lançador de Esferas`
  - `block.good-old-times.pellet_catcher` = `Pellet Catcher` / `Receptor de Esferas`
  - `block.good-old-times.heat_beam_emitter` = `Heat Beam Emitter` / `Emissor de Feixe Térmico`
  - `block.good-old-times.heat_beam_receiver` = `Heat Beam Receiver` / `Receptor de Feixe Térmico`
  - `block.good-old-times.heat_beam_sensor` = `Heat Beam Sensor` / `Sensor de Feixe Térmico`
  - `item.good-old-times.test_radio` = `Radio` / `Rádio`
  - `block.good-old-times.test_checkpoint` = `Checkpoint` / `Ponto de Controle`
  - `item.good-old-times.guard_turret` = `Guard Turret` / `Torreta de Guarda`
  - `item.good-old-times.singing_turret` = `Singing Turret` / `Torreta Cantora`
  - `item.good-old-times.faulty_turret` = `Faulty Turret` / `Torreta com Defeito`
  - `item.good-old-times.music_disc_closing_song` = `Music Disc` / `Disco de Música`
  - `item.good-old-times.music_disc_radio_tune` = `Music Disc` / `Disco de Música`
  - `item.good-old-times.music_disc_second_closing_song` = `Music Disc` / `Disco de Música`
  - `jukebox_song.good-old-times.closing_song` = `Portal Gun - Closing Song` / `Portal Gun - Canção de Encerramento`
  - `jukebox_song.good-old-times.radio_tune` = `Portal Gun - Radio Tune` / `Portal Gun - Melodia do Rádio`
  - `jukebox_song.good-old-times.second_closing_song` = `Portal Gun - Second Closing Song` / `Portal Gun - Segunda Canção de Encerramento`
  - `entity.good-old-times.grabbed_block` = `Grabbed Block` / `Bloco Agarrado`
  - `entity.good-old-times.portal_gun_pedestal` = `Portal Gun Pedestal` / `Pedestal da Arma de Portais`
  - `entity.good-old-times.test_cube` = `Test Cube` / `Cubo de Teste`
  - `entity.good-old-times.test_radio` = `Radio` / `Rádio`
  - `entity.good-old-times.energy_pellet` = `Energy Pellet` / `Esfera de Energia`
  - `entity.good-old-times.test_turret` = `Turret` / `Torreta`
  - `entity.good-old-times.turret_bullet` = `Turret Bullet` / `Bala de Torreta`
New `src/test/java/com/goodoldtimes/portalgun/PortalGunNamesDataTest.java` (plain JSON, no game class; pattern `PortalGunSoundsDataTest.everySubtitleTextIsTheChosenOneInBothLanguages`): a list of (key, English, Portuguese) with exactly these rows and the test `namesAreTheChosenOnes` comparing each value by equality in both files.
Acceptance: `test -f src/test/java/com/goodoldtimes/portalgun/PortalGunNamesDataTest.java && grep -q 'namesAreTheChosenOnes' src/test/java/com/goodoldtimes/portalgun/PortalGunNamesDataTest.java && JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test --tests "com.goodoldtimes.portalgun.PortalGunNamesDataTest" -q`.

## portalgun-devices-6 · Screen, chat and key texts · internal
Append to both lang files:
  - `key.good-old-times.portal_grab` = `Grab with Portal Gun` / `Agarrar com a Arma de Portais`
  - `gui.good-old-times.portal_spawner.close_question` = `Close the portal when the redstone signal ends?` / `Fechar o portal quando o sinal de redstone acabar?`
  - `gui.good-old-times.portal_spawner.pick` = `Choose the portal this spawner opens.` / `Escolha o portal que este criador abre.`
  - `gui.good-old-times.launch_plate.title` = `Launch Plate Settings` / `Ajustes da Plataforma de Salto`
  - `gui.good-old-times.launch_plate.horizontal` = `Horizontal Strength` / `Força Horizontal`
  - `gui.good-old-times.launch_plate.vertical` = `Vertical Strength` / `Força Vertical`
  - `gui.good-old-times.launch_plate.needs_redstone` = `Needs redstone: %s` / `Precisa de redstone: %s`
  - `gui.good-old-times.test_checkpoint.title` = `Checkpoint Settings` / `Ajustes do Ponto de Controle`
  - `gui.good-old-times.test_checkpoint.enabled` = `Checkpoint active: %s` / `Ponto de controle ativo: %s`
  - `gui.good-old-times.test_checkpoint.reset_player` = `Restore player: %s` / `Restaurar jogador: %s`
  - `gui.good-old-times.test_checkpoint.reset_player.inventory` = `Inventory only` / `Só o inventário`
  - `gui.good-old-times.test_checkpoint.reset_portals` = `Restore portals: %s` / `Restaurar portais: %s`
  - `gui.good-old-times.test_checkpoint.reset_entities` = `Restore devices: %s` / `Restaurar dispositivos: %s`
  - `gui.good-old-times.test_checkpoint.message` = `Show message: %s` / `Mostrar mensagem: %s`
  - `gui.good-old-times.test_checkpoint.trigger` = `Redstone trigger: %s` / `Gatilho de redstone: %s`
  - `gui.good-old-times.test_checkpoint.trigger.off` = `Off` / `Desligado`
  - `gui.good-old-times.test_checkpoint.trigger.players` = `Players only` / `Só jogadores`
  - `gui.good-old-times.test_checkpoint.trigger.living` = `Creatures only` / `Só criaturas`
  - `gui.good-old-times.test_checkpoint.trigger.any` = `Any entity` / `Qualquer entidade`
  - `message.good-old-times.test_checkpoint.reached` = `Checkpoint reached` / `Ponto de controle alcançado`
  - `message.good-old-times.turret_serenade` = `Portal Gun - Turret Song` / `Portal Gun - Canção das Torretas`
Yes, No and Done on the screens are the game's own texts (`CommonComponents.GUI_YES`, `GUI_NO`, `GUI_DONE`): no key of ours. `%s` stays literal in the value. Second test `screenTextsAreTheChosenOnes` in `PortalGunNamesDataTest`, same comparison, plus: both lang files parse, hold the same key set and no key twice (read the raw text for the duplicate check).
Acceptance: `test -f src/test/java/com/goodoldtimes/portalgun/PortalGunNamesDataTest.java && grep -q 'screenTextsAreTheChosenOnes' src/test/java/com/goodoldtimes/portalgun/PortalGunNamesDataTest.java && JAVA_HOME=$HOME/.jdks/jdk-25.0.5.1+2 ./gradlew test --tests "com.goodoldtimes.portalgun.PortalGunNamesDataTest" -q`.
