package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the two lang files as plain JSON and compares the Portal Gun device names and screen texts
 * with the chosen ones. No game class is loaded.
 */
class PortalGunNamesDataTest {
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	/** Key, English and Portuguese value. */
	private record Row(String key, String english, String portuguese) {
	}

	private static final List<Row> NAMES = List.of(
			new Row("item.good-old-times.portal_spawner", "Portal Spawner", "Criador de Portais"),
			new Row("item.good-old-times.portal_gun_pedestal", "Portal Gun Pedestal", "Pedestal da Arma de Portais"),
			new Row("item.good-old-times.fall_boot", "Fall Boot", "Bota de Queda"),
			new Row("item.good-old-times.fall_boots", "Fall Boots", "Botas de Queda"),
			new Row("block.good-old-times.dissolving_field_emitter", "Dissolving Field Emitter", "Emissor de Campo de Desintegração"),
			new Row("block.good-old-times.dissolving_field", "Dissolving Field", "Campo de Desintegração"),
			new Row("block.good-old-times.launch_plate", "Launch Plate", "Plataforma de Salto"),
			new Row("item.good-old-times.launch_plate", "Launch Plate", "Plataforma de Salto"),
			new Row("block.good-old-times.signal_indicator", "Signal Indicator", "Indicador de Sinal"),
			new Row("item.good-old-times.weight_cube", "Weight Cube", "Cubo de Peso"),
			new Row("item.good-old-times.friendly_cube", "Friendly Cube", "Cubo Amigo"),
			new Row("item.good-old-times.prism_cube", "Prism Cube", "Cubo Prisma"),
			new Row("block.good-old-times.cube_vent", "Cube Vent", "Duto de Cubos"),
			new Row("item.good-old-times.weight_cube_vent", "Weight Cube Vent", "Duto de Cubos de Peso"),
			new Row("item.good-old-times.friendly_cube_vent", "Friendly Cube Vent", "Duto de Cubos Amigos"),
			new Row("item.good-old-times.prism_cube_vent", "Prism Cube Vent", "Duto de Cubos Prisma"),
			new Row("block.good-old-times.pellet_launcher", "Pellet Launcher", "Lançador de Esferas"),
			new Row("block.good-old-times.pellet_catcher", "Pellet Catcher", "Receptor de Esferas"),
			new Row("block.good-old-times.heat_beam_emitter", "Heat Beam Emitter", "Emissor de Feixe Térmico"),
			new Row("block.good-old-times.heat_beam_receiver", "Heat Beam Receiver", "Receptor de Feixe Térmico"),
			new Row("block.good-old-times.heat_beam_sensor", "Heat Beam Sensor", "Sensor de Feixe Térmico"),
			new Row("item.good-old-times.test_radio", "Radio", "Rádio"),
			new Row("block.good-old-times.test_checkpoint", "Checkpoint", "Ponto de Controle"),
			new Row("item.good-old-times.guard_turret", "Guard Turret", "Torreta de Guarda"),
			new Row("item.good-old-times.singing_turret", "Singing Turret", "Torreta Cantora"),
			new Row("item.good-old-times.faulty_turret", "Faulty Turret", "Torreta com Defeito"),
			new Row("item.good-old-times.music_disc_closing_song", "Music Disc", "Disco de Música"),
			new Row("item.good-old-times.music_disc_radio_tune", "Music Disc", "Disco de Música"),
			new Row("item.good-old-times.music_disc_second_closing_song", "Music Disc", "Disco de Música"),
			new Row("jukebox_song.good-old-times.closing_song", "Portal Gun - Closing Song", "Portal Gun - Canção de Encerramento"),
			new Row("jukebox_song.good-old-times.radio_tune", "Portal Gun - Radio Tune", "Portal Gun - Melodia do Rádio"),
			new Row("jukebox_song.good-old-times.second_closing_song", "Portal Gun - Second Closing Song",
					"Portal Gun - Segunda Canção de Encerramento"),
			new Row("entity.good-old-times.grabbed_block", "Grabbed Block", "Bloco Agarrado"),
			new Row("entity.good-old-times.portal_gun_pedestal", "Portal Gun Pedestal", "Pedestal da Arma de Portais"),
			new Row("entity.good-old-times.test_cube", "Test Cube", "Cubo de Teste"),
			new Row("entity.good-old-times.test_radio", "Radio", "Rádio"),
			new Row("entity.good-old-times.energy_pellet", "Energy Pellet", "Esfera de Energia"),
			new Row("entity.good-old-times.test_turret", "Turret", "Torreta"),
			new Row("entity.good-old-times.turret_bullet", "Turret Bullet", "Bala de Torreta"));

	private static final List<Row> SCREENS = List.of(
			new Row("key.good-old-times.portal_grab", "Grab with Portal Gun", "Agarrar com a Arma de Portais"),
			new Row("gui.good-old-times.portal_spawner.close_question", "Close the portal when the redstone signal ends?",
					"Fechar o portal quando o sinal de redstone acabar?"),
			new Row("gui.good-old-times.portal_spawner.pick", "Choose the portal this spawner opens.",
					"Escolha o portal que este criador abre."),
			new Row("gui.good-old-times.launch_plate.title", "Launch Plate Settings", "Ajustes da Plataforma de Salto"),
			new Row("gui.good-old-times.launch_plate.horizontal", "Horizontal Strength", "Força Horizontal"),
			new Row("gui.good-old-times.launch_plate.vertical", "Vertical Strength", "Força Vertical"),
			new Row("gui.good-old-times.launch_plate.needs_redstone", "Needs redstone: %s", "Precisa de redstone: %s"),
			new Row("gui.good-old-times.test_checkpoint.title", "Checkpoint Settings", "Ajustes do Ponto de Controle"),
			new Row("gui.good-old-times.test_checkpoint.enabled", "Checkpoint active: %s", "Ponto de controle ativo: %s"),
			new Row("gui.good-old-times.test_checkpoint.reset_player", "Restore player: %s", "Restaurar jogador: %s"),
			new Row("gui.good-old-times.test_checkpoint.reset_player.inventory", "Inventory only", "Só o inventário"),
			new Row("gui.good-old-times.test_checkpoint.reset_portals", "Restore portals: %s", "Restaurar portais: %s"),
			new Row("gui.good-old-times.test_checkpoint.reset_entities", "Restore devices: %s", "Restaurar dispositivos: %s"),
			new Row("gui.good-old-times.test_checkpoint.message", "Show message: %s", "Mostrar mensagem: %s"),
			new Row("gui.good-old-times.test_checkpoint.trigger", "Redstone trigger: %s", "Gatilho de redstone: %s"),
			new Row("gui.good-old-times.test_checkpoint.trigger.off", "Off", "Desligado"),
			new Row("gui.good-old-times.test_checkpoint.trigger.players", "Players only", "Só jogadores"),
			new Row("gui.good-old-times.test_checkpoint.trigger.living", "Creatures only", "Só criaturas"),
			new Row("gui.good-old-times.test_checkpoint.trigger.any", "Any entity", "Qualquer entidade"),
			new Row("message.good-old-times.test_checkpoint.reached", "Checkpoint reached", "Ponto de controle alcançado"),
			new Row("message.good-old-times.turret_serenade", "Portal Gun - Turret Song", "Portal Gun - Canção das Torretas"));

	private static JsonObject read(String file) throws IOException {
		try (Reader reader = Files.newBufferedReader(LANG.resolve(file))) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static void compare(List<Row> rows) throws IOException {
		JsonObject english = read("en_us.json");
		JsonObject portuguese = read("pt_br.json");
		for (Row row : rows) {
			assertTrue(english.has(row.key()), "en_us lacks " + row.key());
			assertTrue(portuguese.has(row.key()), "pt_br lacks " + row.key());
			assertEquals(row.english(), english.get(row.key()).getAsString(), "en_us " + row.key());
			assertEquals(row.portuguese(), portuguese.get(row.key()).getAsString(), "pt_br " + row.key());
		}
	}

	@Test
	void namesAreTheChosenOnes() throws IOException {
		compare(NAMES);
	}

	@Test
	void screenTextsAreTheChosenOnes() throws IOException {
		compare(SCREENS);
		Pattern key = Pattern.compile("^\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:", Pattern.MULTILINE);
		Set<String> englishKeys = null;
		for (String file : List.of("en_us.json", "pt_br.json")) {
			Set<String> seen = new HashSet<>();
			Matcher matcher = key.matcher(Files.readString(LANG.resolve(file)));
			while (matcher.find()) {
				assertTrue(seen.add(matcher.group(1)), file + " repeats " + matcher.group(1));
			}
			if (englishKeys == null) {
				englishKeys = seen;
			} else {
				assertEquals(englishKeys, seen, "en_us and pt_br hold different keys");
			}
		}
		assertEquals(read("en_us.json").size(), englishKeys.size());
	}
}
