from pl import *

AREAS = ["Grab", "Gear", "Fixtures", "Cubes", "Pellet", "Beam", "Turrets"]
SIDE_AREAS = AREAS[1:]
GAMETESTS = ["Grab", "Gear", "Fixtures", "Checkpoint", "Cubes", "Pellet", "Beam", "Turrets", "Links"]

# name, files (prefix, count or explicit list), volume constant, English, Portuguese
EFFECTS = [
    ("plate_launch", "afp_launch", "0.5", "Launch Plate launches", "Plataforma de Salto lança"),
    ("pedestal_fire", "apg_firing", "0.4", "Pedestal charges", "Pedestal carrega"),
    ("pedestal_turn", "apg_turn", "0.2", "Pedestal turns", "Pedestal gira"),
    ("vent_open", "dropper_iris_open_01, dropper_iris_open_02", "0.1", "Vent opens", "Duto se abre"),
    ("vent_close", "dropper_iris_close_01", "0.1", "Vent closes", "Duto se fecha"),
    ("pellet_bounce", "energy_bounce1, energy_bounce2", "0.4", "Energy Pellet bounces", "Esfera de Energia quica"),
    ("pellet_burst", "energy_sing_explosion1", "0.4, and 1.0 when it kills", "Energy Pellet bursts", "Esfera de Energia estoura"),
    ("pellet_launch", "energy_sing_flyby1, energy_sing_flyby2", "0.5", "Energy Pellet launches", "Esfera de Energia é lançada"),
    ("pellet_caught", "superphys_small_zap1 … superphys_small_zap4", "1.0", "Energy Pellet is caught", "Esfera de Energia é capturada"),
    ("field_start", "fizzler_start_01", "0.1", "Dissolving Field powers up", "Campo de Desintegração liga"),
    ("field_stop", "fizzler_shutdown_01", "0.3", "Dissolving Field powers down", "Campo de Desintegração desliga"),
    ("beam_start", "laser_activation_01", "0.1", "Heat Beam ignites", "Feixe Térmico acende"),
    ("beam_receiver_on", "laser_node_power_on", "0.3", "Beam Receiver powers up", "Receptor de Feixe liga"),
    ("beam_receiver_off", "laser_node_power_off", "0.3", "Beam Receiver powers down", "Receptor de Feixe desliga"),
    ("beam_burn", "pl_burnpain1 … pl_burnpain3", "0.2", "Heat Beam sears", "Feixe Térmico queima"),
    ("grab_start", "object_use_start_01", "0.3", "Portal Gun grabs", "Arma de Portais agarra"),
    ("grab_stop", "object_use_stop_01", "0.3", "Portal Gun lets go", "Arma de Portais solta"),
    ("grab_fail", "object_use_failure_01", "0.3", "Portal Gun grabs nothing", "Arma de Portais não agarra nada"),
    ("cube_bounce", "phys_bouncy_cube_lg_01 … phys_bouncy_cube_lg_04", "0.2", "Cube bounces", "Cubo quica"),
]
TURRET_SFX = [
    ("turret_deploy_move", "deploy (1 file)", "0.4", "Turret opens", "Torreta se abre"),
    ("turret_retract_move", "retract (1)", "0.4", "Turret closes", "Torreta se fecha"),
    ("turret_shoot", "shoot (3)", "0.4", "Turret fires", "Torreta atira"),
    ("turret_ricochet", "ric (5)", "0.05", "Bullet ricochets", "Bala ricocheteia"),
    ("turret_bullet_pass", "bulletltor (11)", "0.1", "Bullet whizzes", "Bala zune"),
    ("turret_bullet_hit", "flesh_impact_bullet (5)", "0.05", "Bullet hits", "Bala acerta"),
]
VOICES = [
    ("turret_voice_active", "turret_active", 7), ("turret_voice_autosearch", "turret_autosearch", 5),
    ("turret_voice_deploy", "turret_deploy", 5), ("turret_voice_disabled", "turret_disabled", 6),
    ("turret_voice_drowning", "turret_fizzler", 1), ("turret_voice_onfire", "turret_onfire", 10),
    ("turret_voice_pickup", "turret_pickup", 10), ("turret_voice_retire", "turret_retire", 6),
    ("turret_voice_search", "turret_search", 3), ("turret_voice_shotat", "turret_shotat", 3),
    ("turret_voice_launched", "turretlaunched", 11),
    ("faulty_voice_deploy", "defective_deploy", 7), ("faulty_voice_dryfire", "defective_dryfire", 9),
    ("faulty_voice_around", "defective_entityaround", 5), ("faulty_voice_intro", "defective_intro", 6),
    ("faulty_voice_lost", "defective_losttarget", 11), ("faulty_voice_pickup", "defective_pickup", 5),
    ("faulty_voice_retire", "defective_retire", 6), ("faulty_voice_found", "defective_targetfound", 10),
    ("singing_voice_death", "different_death", 1), ("singing_voice_intro", "different_intro", 1),
    ("singing_voice_chatter", "different_turret", 11),
]
SND = ROOT + "/.reference/ftb-retro/original/mods/portalgun/resources/"

def table(rows):
    return "\n".join("  - `portalgun.%s` <- %s; volume %s; subtitle \"%s\" / \"%s\"" % r for r in rows)

NAMES = [
    ("item.good-old-times.portal_spawner", "Portal Spawner", "Criador de Portais"),
    ("item.good-old-times.portal_gun_pedestal", "Portal Gun Pedestal", "Pedestal da Arma de Portais"),
    ("item.good-old-times.fall_boot", "Fall Boot", "Bota de Queda"),
    ("item.good-old-times.fall_boots", "Fall Boots", "Botas de Queda"),
    ("block.good-old-times.dissolving_field_emitter", "Dissolving Field Emitter", "Emissor de Campo de Desintegração"),
    ("block.good-old-times.dissolving_field", "Dissolving Field", "Campo de Desintegração"),
    ("block.good-old-times.launch_plate", "Launch Plate", "Plataforma de Salto"),
    ("item.good-old-times.launch_plate", "Launch Plate", "Plataforma de Salto"),
    ("block.good-old-times.signal_indicator", "Signal Indicator", "Indicador de Sinal"),
    ("item.good-old-times.weight_cube", "Weight Cube", "Cubo de Peso"),
    ("item.good-old-times.friendly_cube", "Friendly Cube", "Cubo Amigo"),
    ("item.good-old-times.prism_cube", "Prism Cube", "Cubo Prisma"),
    ("block.good-old-times.cube_vent", "Cube Vent", "Duto de Cubos"),
    ("item.good-old-times.weight_cube_vent", "Weight Cube Vent", "Duto de Cubos de Peso"),
    ("item.good-old-times.friendly_cube_vent", "Friendly Cube Vent", "Duto de Cubos Amigos"),
    ("item.good-old-times.prism_cube_vent", "Prism Cube Vent", "Duto de Cubos Prisma"),
    ("block.good-old-times.pellet_launcher", "Pellet Launcher", "Lançador de Esferas"),
    ("block.good-old-times.pellet_catcher", "Pellet Catcher", "Receptor de Esferas"),
    ("block.good-old-times.heat_beam_emitter", "Heat Beam Emitter", "Emissor de Feixe Térmico"),
    ("block.good-old-times.heat_beam_receiver", "Heat Beam Receiver", "Receptor de Feixe Térmico"),
    ("block.good-old-times.heat_beam_sensor", "Heat Beam Sensor", "Sensor de Feixe Térmico"),
    ("item.good-old-times.test_radio", "Radio", "Rádio"),
    ("block.good-old-times.test_checkpoint", "Checkpoint", "Ponto de Controle"),
    ("item.good-old-times.guard_turret", "Guard Turret", "Torreta de Guarda"),
    ("item.good-old-times.singing_turret", "Singing Turret", "Torreta Cantora"),
    ("item.good-old-times.faulty_turret", "Faulty Turret", "Torreta com Defeito"),
    ("item.good-old-times.music_disc_closing_song", "Music Disc", "Disco de Música"),
    ("item.good-old-times.music_disc_radio_tune", "Music Disc", "Disco de Música"),
    ("item.good-old-times.music_disc_second_closing_song", "Music Disc", "Disco de Música"),
    ("jukebox_song.good-old-times.closing_song", "Portal Gun - Closing Song", "Portal Gun - Canção de Encerramento"),
    ("jukebox_song.good-old-times.radio_tune", "Portal Gun - Radio Tune", "Portal Gun - Melodia do Rádio"),
    ("jukebox_song.good-old-times.second_closing_song", "Portal Gun - Second Closing Song", "Portal Gun - Segunda Canção de Encerramento"),
    ("entity.good-old-times.grabbed_block", "Grabbed Block", "Bloco Agarrado"),
    ("entity.good-old-times.portal_gun_pedestal", "Portal Gun Pedestal", "Pedestal da Arma de Portais"),
    ("entity.good-old-times.test_cube", "Test Cube", "Cubo de Teste"),
    ("entity.good-old-times.test_radio", "Radio", "Rádio"),
    ("entity.good-old-times.energy_pellet", "Energy Pellet", "Esfera de Energia"),
    ("entity.good-old-times.test_turret", "Turret", "Torreta"),
    ("entity.good-old-times.turret_bullet", "Turret Bullet", "Bala de Torreta"),
]
TEXTS = [
    ("key.good-old-times.portal_grab", "Grab with Portal Gun", "Agarrar com a Arma de Portais"),
    ("gui.good-old-times.portal_spawner.close_question", "Close the portal when the redstone signal ends?", "Fechar o portal quando o sinal de redstone acabar?"),
    ("gui.good-old-times.portal_spawner.pick", "Choose the portal this spawner opens.", "Escolha o portal que este criador abre."),
    ("gui.good-old-times.launch_plate.title", "Launch Plate Settings", "Ajustes da Plataforma de Salto"),
    ("gui.good-old-times.launch_plate.horizontal", "Horizontal Strength", "Força Horizontal"),
    ("gui.good-old-times.launch_plate.vertical", "Vertical Strength", "Força Vertical"),
    ("gui.good-old-times.launch_plate.needs_redstone", "Needs redstone: %s", "Precisa de redstone: %s"),
    ("gui.good-old-times.test_checkpoint.title", "Checkpoint Settings", "Ajustes do Ponto de Controle"),
    ("gui.good-old-times.test_checkpoint.enabled", "Checkpoint active: %s", "Ponto de controle ativo: %s"),
    ("gui.good-old-times.test_checkpoint.reset_player", "Restore player: %s", "Restaurar jogador: %s"),
    ("gui.good-old-times.test_checkpoint.reset_player.inventory", "Inventory only", "Só o inventário"),
    ("gui.good-old-times.test_checkpoint.reset_portals", "Restore portals: %s", "Restaurar portais: %s"),
    ("gui.good-old-times.test_checkpoint.reset_entities", "Restore devices: %s", "Restaurar dispositivos: %s"),
    ("gui.good-old-times.test_checkpoint.message", "Show message: %s", "Mostrar mensagem: %s"),
    ("gui.good-old-times.test_checkpoint.trigger", "Redstone trigger: %s", "Gatilho de redstone: %s"),
    ("gui.good-old-times.test_checkpoint.trigger.off", "Off", "Desligado"),
    ("gui.good-old-times.test_checkpoint.trigger.players", "Players only", "Só jogadores"),
    ("gui.good-old-times.test_checkpoint.trigger.living", "Creatures only", "Só criaturas"),
    ("gui.good-old-times.test_checkpoint.trigger.any", "Any entity", "Qualquer entidade"),
    ("message.good-old-times.test_checkpoint.reached", "Checkpoint reached", "Ponto de controle alcançado"),
    ("message.good-old-times.turret_serenade", "Portal Gun - Turret Song", "Portal Gun - Canção das Torretas"),
]
def pairs(rows):
    return "\n".join("  - `%s` = `%s` / `%s`" % r for r in rows)

OPTIONS = ("`GRAB_ENTITY_MODE = 0` (code default 1), `GRAB_BLOCK_WHITELIST = on` with an empty list (default off), `GRAB_BLOCK_MODE = 1`, "
    "`TURRET_MODE = 2` (default 1), `TURRET_RANGE = 20`, `TURRET_EXPLOSION = 15`, `DIFFERENT_CHANCE = 10`, `SERENADE_RANGE = 75`, "
    "`TURRET_SEES_THROUGH_PORTALS = on`, `TURRET_SEES_THROUGH_GLASS = 0`, `TURRET_DROPS = on`, `FIZZLER_MODE = 1`, `FIZZLER_CUBE_MODE = 0`, "
    "`FIZZLER_POWERED = off`, `HEP_MODE = 1`, `HEP_CAN_BE_RELEASED = on`, `TDB_DOES_DAMAGE = 0`, `APG_GIVE_MODE = 1`, `AUTO_KILL_APG = 0`, "
    "`AFP_CAN_BE_EDITED = on`, `AFP_LOCKS_KEYS = off`, `SUCKED_TO_THE_MOON = on`, `PORTALS_USE_GRAB_LIST = off`, and the invincibility of "
    "cube, turret, radio, pedestal and field all off")

MECH = ("Rules of the repo: ids are contract and never renamed; names in `en_us.json` and `pt_br.json` are the ones written here (ours, "
    "never the original's: its names are a third-party game's and appear in no id, lang value, class name, comment or doc); a comment in "
    "code never carries an item id of the plan, a decision id or a section sign; lang files are union files: append the new keys after the "
    "last `portalgun`/`portal_gun` key of each file, same keys in both. This lane copies lists from the plan: where a list here and the "
    "code disagree, stop with a QUESTION instead of choosing.")

base = dict(name="base", wave=1, kind="mechanical", est="~1 h",
    context=("The empty registration classes of the seven device areas of Portal Gun, the sections of the id table and the index of the spec. "
        "Run: Portal Gun 1.2.5v1, part 2 of 3 (execution 32 `portalgun-devices`): every device of the original besides the gun and the portals, "
        "and the moon portal. Owner decisions (2026-12-14): the pack's option values are literal (the grab key only catches a block flying to a "
        "moon portal); every original sound is copied, names stay ours; one execution in three waves. " + MECH),
    owns=[(M + n, "") for n in ["PortalGun.java"] + ["PortalGun%s.java" % a for a in AREAS]] + [(IDS, ""), ("docs/modpack/portal-gun.md", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Registration classes of the seven areas", type="internal", files="`PortalGun.register`, `PortalGun{Grab,Gear,Fixtures,Cubes,Pellet,Beam,Turrets}`",
        text=("Create " + ", ".join("`PortalGun%s`" % a for a in AREAS) + " in `" + M + "`, each a public final class with a private constructor, a javadoc "
        "line saying what the area will register (Grab: the grabbed block and the holding state; Gear: the gun pedestal and the fall boots; Fixtures: "
        "the dissolving field, the launch plate, the signal indicator and the checkpoint; Cubes: the test cubes, their vents, the radio and the music "
        "discs; Pellet: the pellet launcher, catcher and pellet; Beam: the heat beam emitter, receiver and sensor; Turrets: the turrets and their bullet) "
        "and an empty `public static void register()`. `PortalGun.register()` calls them in that order after `PortalGunActions.register()`. Pattern: "
        "`src/main/java/com/goodoldtimes/forestry/Forestry.java` and `ForestryEnergy.java`."),
        acc=greps(M + "PortalGun.java", "PortalGunGrab.register()", "PortalGunTurrets.register()") + " && test -f " + M + "PortalGunPellet.java && test -f " + M + "PortalGunFixtures.java && " + TYPECHECK),
    dict(title="Id table: the Portal Gun paragraph and seven sections", type="internal", files="`docs/modpack/ids.md`",
        text=("In `docs/modpack/ids.md`: (a) Parte 1 rule 8 gets one more paragraph after the Forestry one, in Portuguese like its neighbours: o Portal Gun "
        "também é dividido por área: registration `PortalGunGrab`, `PortalGunGear`, `PortalGunFixtures`, `PortalGunCubes`, `PortalGunPellet`, `PortalGunBeam`, "
        "`PortalGunTurrets` (called from `PortalGun.register()`), client `PortalGun{Gear,Fixtures,Cubes,Pellet,Beam,Turrets}Client` (from `PortalGunClient.register()`), "
        "datagen `PortalGun{Gear,Fixtures,Cubes,Pellet,Beam,Turrets}Data` (from `PortalGunData.addProviders`), gametests `PortalGun{Grab,Gear,Fixtures,Checkpoint,Cubes,"
        "Pellet,Beam,Turrets,Links}GameTests` listed right after `PortalGunGameTests`, specs `portal-gun.md`, `portal-gun-portais.md`, `portal-gun-dispositivos.md`, "
        "`portal-gun-energia.md`, `portal-gun-torretas.md`, textures `tools/textures/portalgun.py`, `portalgun_devices.py`, `portalgun_entities.py`, `portalgun_turrets.py`; "
        "(b) after the last paragraph of the existing `### Portal Gun` section, seven sections in this order, each with only the table header (`| Id | Tipo | Pacote | "
        "Execução |` and its separator): `### Portal Gun: agarrar e lua`, `### Portal Gun: equipamento`, `### Portal Gun: instalações`, `### Portal Gun: cubos`, "
        "`### Portal Gun: esferas`, `### Portal Gun: feixe`, `### Portal Gun: torretas`. The portal spawner's rows will go in the existing `### Portal Gun` table. "
        "No row is added by this item (a row without its generated file turns `IdsDocTest` red)."),
        acc="test \"$(grep -c '^### Portal Gun: ' docs/modpack/ids.md)\" = 7 && grep -q 'PortalGunTurretsData' docs/modpack/ids.md && " + J + ' test --tests "com.goodoldtimes.core.IdsDocTest" -q'),
    dict(title="Spec index: devices, pack options, decisions", type="internal", files="`docs/modpack/portal-gun.md`",
        text=("In `docs/modpack/portal-gun.md` (Portuguese, like the rest of the file): (a) replace the `Execução 32` bullet of `## Adiado` (keep the `Execução 33` one) "
        "and add before `## Adiado` a section `## Dispositivos (execução portalgun-devices)` listing where each part is specified: `portal-gun-portais.md` (agarrar, bloco "
        "agarrado, portal lunar, criador de portais), `portal-gun-dispositivos.md` (pedestal, botas de queda, campo de desintegração, plataforma de salto, indicador de sinal, "
        "ponto de controle, cubos, dutos, rádio, discos), `portal-gun-energia.md` (esfera de energia e feixe térmico), `portal-gun-torretas.md`; with the vocabulary table of "
        "`" + IMPL + "/ANALYSIS.md` section 4.1 copied as a two-column table 'Nosso nome | Id(s)' (never the original's names: say 'o dispositivo de classe `Portal_…`' only "
        "by class name where a pointer is needed); (b) a section `## Opções do pacote (dispositivos)`: one line per option with our constant name, the pack value and what it "
        "means in play: " + OPTIONS + "; and the sentence that branches the pack values switch off (field destroying items or creatures, beam damage, key lock on the plate) "
        "are not implemented; (c) under `## Desvios`, these bullets: o movimento do objeto agarrado roda no tique do servidor com fator 0,5 (o original usava a fração do "
        "quadro); `self` num criador de portais é o par do jogador que o colocou; o indicador de sinal não tem entidade de bloco; o ponto de controle guarda o retrato em "
        "memória (perde-se ao sair) e 'restaurar dispositivos' fica sempre disponível; o tempo do receptor de feixe é salvo (o original não salvava e um receptor salvo ativo "
        "nunca desligava); cubos e rádio são desenhados pelos modelos dos seus itens e a animação da plataforma é um estado do bloco; os sons são os arquivos originais "
        "(decisão do dono, 2026-12-14), os nomes e o visual são nossos; ids `test_radio`, `test_checkpoint`, `test_turret`; as marcas de queimado da esfera de energia não "
        "são desenhadas."),
        acc="grep -q '^## Dispositivos' docs/modpack/portal-gun.md && grep -q '^## Opções do pacote' docs/modpack/portal-gun.md && grep -q 'GRAB_ENTITY_MODE' docs/modpack/portal-gun.md && grep -q 'portal-gun-torretas.md' docs/modpack/portal-gun.md && ! grep -q 'Execução 32' docs/modpack/portal-gun.md"),
    ])

names = dict(name="names", wave=1, kind="mechanical", est="~1 h",
    context=("The empty gametest classes of the device areas with their closed lists, and every name and screen text of the run in both languages. " + MECH),
    owns=[(G + "PortalGun%sGameTests.java" % a, "") for a in GAMETESTS] + [("src/gametest/resources/fabric.mod.json", ""), ("src/test/java/com/goodoldtimes/EntryPointsTest.java", ""), (T + "PortalGunNamesDataTest.java", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Gametest classes of the areas and their closed lists", type="internal", files="`PortalGun{…}GameTests` ×9, gametest `fabric.mod.json`, `EntryPointsTest.PORTALGUN_AREA_GAMETESTS`",
        text=("Create " + ", ".join("`PortalGun%sGameTests`" % a for a in GAMETESTS) + " in `" + G + "`: public classes with a javadoc line and no test yet (pattern of the "
        "class header: `ForestryEnergyGameTests.java`). List them in `src/gametest/resources/fabric.mod.json` in that order right after "
        "`com.goodoldtimes.gametest.PortalGunGameTests`. In `EntryPointsTest`: a list `PORTALGUN_AREA_GAMETESTS` with the nine names in that order (javadoc like its "
        "neighbours) and, in `gametestModListsItsClassesInOrder`, `expected.addAll(expected.indexOf(\"PortalGunGameTests\") + 1, PORTALGUN_AREA_GAMETESTS);` after the "
        "Forestry line. If the gametest run refuses a class without tests, give each class one `@GameTest` named `areaLoads` that only calls `helper.succeed()`."),
        acc="grep -q 'PORTALGUN_AREA_GAMETESTS' src/test/java/com/goodoldtimes/EntryPointsTest.java && test -f " + G + "PortalGunLinksGameTests.java && " + J + ' test --tests "com.goodoldtimes.EntryPointsTest" -q && ' + GAMETEST),
    dict(title="Names of items, blocks, entities and songs", type="internal", files="lang ×2, `PortalGunNamesDataTest.namesAreTheChosenOnes`",
        text=("Append to both lang files (key = English / Portuguese):\n" + pairs(NAMES) + "\nNew `" + T + "PortalGunNamesDataTest.java` (plain JSON, no game class; pattern "
        "`PortalGunSoundsDataTest.everySubtitleTextIsTheChosenOneInBothLanguages`): a list of (key, English, Portuguese) with exactly these rows and the test "
        "`namesAreTheChosenOnes` comparing each value by equality in both files."),
        acc=unit(T + "PortalGunNamesDataTest.java", "namesAreTheChosenOnes", cls("portalgun", "PortalGunNamesDataTest"))),
    dict(title="Screen, chat and key texts", type="internal", files="lang ×2, `PortalGunNamesDataTest.screenTextsAreTheChosenOnes`",
        text=("Append to both lang files:\n" + pairs(TEXTS) + "\nYes, No and Done on the screens are the game's own texts (`CommonComponents.GUI_YES`, `GUI_NO`, `GUI_DONE`): "
        "no key of ours. `%s` stays literal in the value. Second test `screenTextsAreTheChosenOnes` in `PortalGunNamesDataTest`, same comparison, plus: both lang files "
        "parse, hold the same key set and no key twice (read the raw text for the duplicate check)."),
        acc=unit(T + "PortalGunNamesDataTest.java", "screenTextsAreTheChosenOnes", cls("portalgun", "PortalGunNamesDataTest"))),
    ])

BLOCK_TEX = ["dissolving_field_emitter", "dissolving_field", "launch_plate", "launch_plate_raised", "signal_indicator_off", "signal_indicator_on",
    "cube_vent_side", "cube_vent_top", "cube_vent_bottom", "pellet_launcher_side", "pellet_launcher_front", "pellet_launcher_back",
    "pellet_catcher_side", "pellet_catcher_front", "pellet_catcher_front_on", "heat_beam_emitter_side", "heat_beam_emitter_front",
    "heat_beam_receiver_side", "heat_beam_receiver_front", "heat_beam_receiver_front_on", "heat_beam_sensor_side", "heat_beam_sensor_front",
    "heat_beam_sensor_front_on", "test_checkpoint_top", "test_checkpoint_side", "test_checkpoint_bottom", "weight_cube", "friendly_cube",
    "prism_cube", "prism_cube_lens", "test_radio_side", "test_radio_front", "test_radio_top"]
ITEM_TEX = ["portal_spawner", "portal_gun_pedestal", "fall_boot", "fall_boots", "launch_plate", "dissolving_field_emitter", "signal_indicator",
    "weight_cube_vent", "friendly_cube_vent", "prism_cube_vent", "heat_beam_emitter", "heat_beam_receiver", "heat_beam_sensor",
    "guard_turret", "singing_turret", "faulty_turret", "music_disc_closing_song", "music_disc_radio_tune", "music_disc_second_closing_song"]

art = dict(name="art", wave=1, kind="mechanical", est="~1.5 h",
    context=("The empty datagen classes of the device areas and the block and item textures of the run, drawn by code. The look is ours: nothing is read from the "
        "original's images, and no logo, character or mark of the third-party game is drawn (plain industrial test-lab look: light grey panels, dark frames, blue and "
        "orange accents taken from the palette of `tools/textures/portalgun.py`). " + MECH),
    owns=[(D + "PortalGunData.java", "")] + [(D + "PortalGun%sData.java" % a, "") for a in SIDE_AREAS] + [("tools/textures/portalgun_devices.py", "")] + [(A + "textures/block/" + g, "") for g in ['dissolving_field*.png', 'launch_plate*.png', 'signal_indicator*.png', 'cube_vent*.png', 'pellet_*.png', 'heat_beam_*.png', 'test_*.png', '*_cube.png', 'prism_cube_lens.png']] + [(A + "textures/item/" + g, "") for g in ['fall_boot*.png', '*_cube_vent.png', 'heat_beam_*.png', '*_turret.png', 'music_disc_*.png', 'portal_spawner.png', 'portal_gun_pedestal.png', 'launch_plate.png', 'dissolving_field_emitter.png', 'signal_indicator.png']] + [(A + "textures/entity/equipment/humanoid/fall_boots.png", "")],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Datagen classes of the six areas", type="internal", files="`PortalGunData.addProviders`, `PortalGun{Gear,Fixtures,Cubes,Pellet,Beam,Turrets}Data`",
        text=("Create " + ", ".join("`PortalGun%sData`" % a for a in SIDE_AREAS) + " in `" + D + "`: package-private final classes with a private constructor, a javadoc line and "
        "an empty `static void addProviders(FabricDataGenerator.Pack pack)`; `PortalGunData.addProviders` calls them in that order after its own providers. Pattern: "
        "`ForestryData.addProviders` and `ForestryEnergyData`."),
        acc=greps(D + "PortalGunData.java", "PortalGunGearData.addProviders(pack)", "PortalGunTurretsData.addProviders(pack)") + " && test -f " + D + "PortalGunBeamData.java && " + TYPECHECK),
    dict(title="Block textures", type="internal", files="`tools/textures/portalgun_devices.py`, `textures/block/` (33 files)",
        text=("New module `tools/textures/portalgun_devices.py` (pattern `tools/textures/portalgun.py`: functions returning a `Canvas`, listed in `TEXTURES` by path relative to "
        "the textures folder; reuse its palette by import). 16 x 16 each, under `block/`: " + ", ".join("`%s.png`" % n for n in BLOCK_TEX) + ". What each shows: the field "
        "emitter is a dark post with a pale blue slit; `dissolving_field` is a mostly transparent pale blue veil with a few brighter flecks (alpha about 25%); the launch plate "
        "is a dark round pad in a light frame seen from above, `_raised` the same with the pad brighter; the indicator is a small square lamp, off (dark blue) and on (orange); "
        "the vent is a tube with a ring (`_side`), a closed iris (`_bottom`) and a plain cap (`_top`); pellet launcher and catcher are panels with a round nozzle (`_front`), "
        "plain `_side` and `_back`, the catcher's `_front_on` with the nozzle lit orange; the beam emitter has a red lens in `_front`; receiver and sensor have a lens that is "
        "dark and, in `_front_on`, lit; the checkpoint is a floor tile with a green tick-less ring on `_top` (no symbol of the original), plain `_side` and `_bottom`; "
        "`weight_cube` is a grey cube face with a framed circle, `friendly_cube` the same with the circle pink, `prism_cube` with a glass centre and `prism_cube_lens` the "
        "face with a round lens; the radio faces are a small grey box with a dial (`_front`), plain `_side` and `_top`."),
        acc="test -f tools/textures/portalgun_devices.py && test -f " + A + "textures/block/heat_beam_sensor_front_on.png && test -f " + A + "textures/block/prism_cube_lens.png && " + TEXTURES),
    dict(title="Item textures and the boots layer", type="internal", files="`tools/textures/portalgun_devices.py`, `textures/item/` (19 files), `fall_boots.png`",
        text=("Same module. 16 x 16 each, under `item/`: " + ", ".join("`%s.png`" % n for n in ITEM_TEX) + ". The spawner is a small frame with a blue and an orange corner; the "
        "pedestal a short white column with a dark clamp; `fall_boot` one white boot with a dark spring heel and `fall_boots` the pair; the launch plate, field emitter and "
        "indicator are flat icons of their blocks; the three vent items are the vent tube with a small square in the colour of their cube (grey, pink, glass blue); the three "
        "beam items are flat icons of their fronts; the three turrets are a white egg-shaped body on three legs with one red eye (guard), the same with a pale blue eye "
        "(singing) and a bare dark frame with a yellow eye (faulty); the three discs are the game's disc shape with a centre of blue, grey and orange. Plus "
        "`entity/equipment/humanoid/fall_boots.png`: the boots layer in the layout of the neighbouring files of that folder (only the feet and lower-leg regions drawn, "
        "white with the dark heel)."),
        acc="test -f " + A + "textures/item/music_disc_second_closing_song.png && test -f " + A + "textures/item/faulty_turret.png && test -f " + A + "textures/entity/equipment/humanoid/fall_boots.png && " + TEXTURES),
    ])

HUM = ", ".join("`portalgun.pellet_hum_%d`" % i for i in (1, 2)) + " … `portalgun.pellet_hum_17`"
sounds = dict(name="sounds", wave=1, kind="mechanical", est="~1.5 h",
    context=("The empty client classes of the device areas and every sound of the run: the original files, copied (owner decision 2026-12-14: effects, turret voice lines, "
        "radio loop, the singing turrets' song and the three disc tracks; this replaces the earlier line that disc audio would not be reproduced). Event names, class "
        "constants and subtitles are ours. Source folders, read-only: `" + SND + "sound/portalgun/` (effects; `heploop/`, `radioloop/`, `turret/`) and `" + SND +
        "streaming/portalgun/`. " + MECH),
    owns=[(C + "PortalGunClient.java", "")] + [(C + "PortalGun%sClient.java" % a, "") for a in SIDE_AREAS] + [(M + "PortalGunSounds.java", ""),
        (T + "PortalGunSoundsDataTest.java", ""), (A + "sounds.json", "")] + [(A + "sounds/portalgun/" + g, "") for g in ['turret/*.ogg', 'music/*.ogg', 'energy_*.ogg', 'radioloop*.ogg', 'afp_*.ogg', 'apg_*.ogg', 'dropper_*.ogg', 'superphys_*.ogg', 'fizzler_*.ogg', 'laser_*.ogg', 'pl_burnpain*.ogg', 'object_use_*.ogg', 'phys_bouncy_*.ogg']],
    may=[], union=UNION, pair="—",
    items=[
    dict(title="Client classes of the six areas", type="internal", files="`PortalGunClient.register`, `PortalGun{Gear,Fixtures,Cubes,Pellet,Beam,Turrets}Client`",
        text=("Create " + ", ".join("`PortalGun%sClient`" % a for a in SIDE_AREAS) + " in `" + C + "`: public final classes with a private constructor, a javadoc line and an empty "
        "`public static void register()`; `PortalGunClient.register()` calls them in that order at its end."),
        acc=greps(C + "PortalGunClient.java", "PortalGunGearClient.register()", "PortalGunTurretsClient.register()") + " && test -f " + C + "PortalGunPelletClient.java && " + TYPECHECK),
    dict(title="Device effect sounds", type="contract", files="`sounds/portalgun/`, `sounds.json`, `PortalGunSounds`, `PortalGunSoundsDataTest`, lang ×2",
        text=("Copy the files from the effects folder into `" + A + "sounds/portalgun/` under their own names and add, for each row, the event to `sounds.json` (after the last "
        "`portalgun.` event, same shape, subtitle key `subtitles.good-old-times.portalgun.<name>`), a `SoundEvent` constant and a `VOLUME_…` float constant to "
        "`PortalGunSounds` (upper-case of the name, javadoc saying when it plays), the subtitle to both lang files and the row to `PortalGunSoundsDataTest.EVENTS`:\n" +
        table(EFFECTS) + "\n  - " + HUM + " <- `heploop/energy_sing_<n>_loop` (17 events of one file each, copied flat as `energy_sing_<n>_loop.ogg`; the pellet plays them in "
        "order); volume 0.3 (`VOLUME_PELLET_HUM`); subtitle \"Energy Pellet hums\" / \"Esfera de Energia zumbe\"; in `PortalGunSounds` a `List<SoundEvent> PELLET_HUM` in order.\n"
        "Not copied (no reachable use with the pack options): `dinosaur_fizzle*`. In the test: rename `theEventsAreExactlyTheTenWithTheirFiles` to `theEventsAreExactlyTheListedOnes` "
        "and drop the two pinned counts (10 events, 22 files): the list is the truth; `theFolderHoldsExactlyTheNamedFiles` walks the folder recursively and compares paths "
        "relative to it."),
        acc=greps(T + "PortalGunSoundsDataTest.java", "pellet_hum_17", "theEventsAreExactlyTheListedOnes") + " && test -f " + A + "sounds/portalgun/energy_sing_17_loop.ogg && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunSoundsDataTest" -q'),
    dict(title="Turret sounds and voices", type="contract", files="`sounds/portalgun/turret/`, `sounds.json`, `PortalGunSounds`, `PortalGunSoundsDataTest`, lang ×2",
        text=("Copy from the `turret/` folder into `" + A + "sounds/portalgun/turret/` (sound names `good-old-times:portalgun/turret/<file>`), by file-name family (the family's "
        "files are the ones whose name is the prefix followed by an optional `_` and a number; list the folder and check the count):\n" + table(TURRET_SFX) + "\n"
        "  - voice families, all volume 0.4 (`VOLUME_TURRET_VOICE`), all with the subtitle \"Turret speaks\" / \"Torreta fala\": " +
        "; ".join("`portalgun.%s` <- `%s` (%d)" % v for v in VOICES) + ".\n"
        "Not copied: `turret_collide*` (the original never plays it). Same additions as the previous item (event, constant, subtitle, test row). 165 files in all: the "
        "test's list is written from the folder listing, and the family counts above are asserted by a second test `turretFamiliesHaveTheirFiles`."),
        acc=greps(T + "PortalGunSoundsDataTest.java", "turretFamiliesHaveTheirFiles", "faulty_voice_found") + " && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunSoundsDataTest" -q'),
    dict(title="Radio pieces and the four music tracks", type="contract", files="`sounds/portalgun/`, `sounds/portalgun/music/`, `sounds.json`, `PortalGunSounds`, `PortalGunSoundsDataTest`, lang ×2",
        text=("(a) The 22 radio pieces are WAV (`radioloop/radioloop<n>a.wav`, one second each, mono): convert each with `sox <in>.wav -C 5 <out>.ogg` into "
        "`sounds/portalgun/radioloop<n>a.ogg`; events `portalgun.radio_1` … `portalgun.radio_22`, one file each, volume 0.4 (`VOLUME_RADIO`), subtitle \"Radio plays\" / "
        "\"Rádio toca\", `List<SoundEvent> RADIO` in order. (b) Copy the four files of the streaming folder into `sounds/portalgun/music/` under our names and declare each "
        "event with one sound object `{\"name\": \"good-old-times:portalgun/music/<file>\", \"stream\": true}`: `portalgun.turret_serenade` <- `turret_wife_serenade.ogg` "
        "saved as `turret_song.ogg`, subtitle \"Turrets sing\" / \"Torretas cantam\"; `portalgun.disc_closing_song` <- `stillalive.ogg` saved as `closing_song.ogg`; "
        "`portalgun.disc_radio_tune` <- `radioloop.ogg` saved as `radio_tune.ogg`; `portalgun.disc_second_closing_song` <- `wantyougone.ogg` saved as "
        "`second_closing_song.ogg`. The three disc events have no subtitle, like the game's discs (the test row carries none and asserts the absence). No file name, id or "
        "text carries the original titles."),
        acc=greps(T + "PortalGunSoundsDataTest.java", "radio_22", "disc_second_closing_song") + " && test -f " + A + "sounds/portalgun/music/turret_song.ogg && test -f " + A + "sounds/portalgun/radioloop22a.ogg && " + J + ' test --tests "com.goodoldtimes.portalgun.PortalGunSoundsDataTest" -q'),
    ])
LANES = [base, names, art, sounds]
