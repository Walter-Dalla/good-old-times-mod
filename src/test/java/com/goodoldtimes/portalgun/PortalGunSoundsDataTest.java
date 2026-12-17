package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the Portal Gun sound data as plain files: the {@code portalgun.} events of
 * {@code sounds.json}, the {@code .ogg} files under {@code sounds/portalgun/} and the subtitles in
 * both lang files. No game class is loaded.
 */
class PortalGunSoundsDataTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/good-old-times");
	private static final Path SOUNDS = ASSETS.resolve("sounds/portalgun");
	private static final Path LANG = ASSETS.resolve("lang");
	private static final String PREFIX = "good-old-times:portalgun/";

	/** Event name, files, English and Portuguese subtitle. */
	private record Event(String name, List<String> files, String english, String portuguese) {
	}

	private static final List<Event> EVENTS = List.of(
			new Event("fire_blue", List.of("wpn_portal_gun_fire_blue_01", "wpn_portal_gun_fire_blue_02", "wpn_portal_gun_fire_blue_03"),
					"Portal Gun fires", "Arma de Portais dispara"),
			new Event("fire_orange", List.of("wpn_portal_gun_fire_red_01", "wpn_portal_gun_fire_red_02", "wpn_portal_gun_fire_red_03"),
					"Portal Gun fires", "Arma de Portais dispara"),
			new Event("open_blue", List.of("portal_open_blue_01"), "Portal opens", "Portal se abre"),
			new Event("open_orange", List.of("portal_open_red_01", "portal_open_red_02"), "Portal opens", "Portal se abre"),
			new Event("invalid_surface", List.of("portal_invalid_surface_01", "portal_invalid_surface_02", "portal_invalid_surface_03",
					"portal_invalid_surface_04"), "Portal shot fizzles", "Disparo de portal se desfaz"),
			new Event("close", List.of("portal_fizzle_01", "portal_fizzle_02"), "Portal closes", "Portal se fecha"),
			new Event("enter", List.of("portal_enter_01", "portal_enter_02", "portal_enter_03"), "Something enters a portal",
					"Algo entra em um portal"),
			new Event("exit", List.of("portal_exit_01", "portal_exit_02"), "Something leaves a portal", "Algo sai de um portal"),
			new Event("equip", List.of("wpn_portalgun_activation_01"), "Portal Gun powers up", "Arma de Portais liga"),
			new Event("reset", List.of("wpn_portal_fizzler_shimmy_01"), "Portals reset", "Portais são apagados"),
			new Event("plate_launch", List.of("afp_launch"), "Launch Plate launches", "Plataforma de Salto lança"),
			new Event("pedestal_fire", List.of("apg_firing"), "Pedestal charges", "Pedestal carrega"),
			new Event("pedestal_turn", List.of("apg_turn"), "Pedestal turns", "Pedestal gira"),
			new Event("vent_open", List.of("dropper_iris_open_01", "dropper_iris_open_02"), "Vent opens", "Duto se abre"),
			new Event("vent_close", List.of("dropper_iris_close_01"), "Vent closes", "Duto se fecha"),
			new Event("pellet_bounce", List.of("energy_bounce1", "energy_bounce2"), "Energy Pellet bounces", "Esfera de Energia quica"),
			new Event("pellet_burst", List.of("energy_sing_explosion1"), "Energy Pellet bursts", "Esfera de Energia estoura"),
			new Event("pellet_launch", List.of("energy_sing_flyby1", "energy_sing_flyby2"), "Energy Pellet launches", "Esfera de Energia é lançada"),
			new Event("pellet_caught", List.of("superphys_small_zap1", "superphys_small_zap2", "superphys_small_zap3", "superphys_small_zap4"), "Energy Pellet is caught", "Esfera de Energia é capturada"),
			new Event("field_start", List.of("fizzler_start_01"), "Dissolving Field powers up", "Campo de Desintegração liga"),
			new Event("field_stop", List.of("fizzler_shutdown_01"), "Dissolving Field powers down", "Campo de Desintegração desliga"),
			new Event("beam_start", List.of("laser_activation_01"), "Heat Beam ignites", "Feixe Térmico acende"),
			new Event("beam_receiver_on", List.of("laser_node_power_on"), "Beam Receiver powers up", "Receptor de Feixe liga"),
			new Event("beam_receiver_off", List.of("laser_node_power_off"), "Beam Receiver powers down", "Receptor de Feixe desliga"),
			new Event("beam_burn", List.of("pl_burnpain1", "pl_burnpain2", "pl_burnpain3"), "Heat Beam sears", "Feixe Térmico queima"),
			new Event("grab_start", List.of("object_use_start_01"), "Portal Gun grabs", "Arma de Portais agarra"),
			new Event("grab_stop", List.of("object_use_stop_01"), "Portal Gun lets go", "Arma de Portais solta"),
			new Event("grab_fail", List.of("object_use_failure_01"), "Portal Gun grabs nothing", "Arma de Portais não agarra nada"),
			new Event("cube_bounce", List.of("phys_bouncy_cube_lg_01", "phys_bouncy_cube_lg_02", "phys_bouncy_cube_lg_03", "phys_bouncy_cube_lg_04"), "Cube bounces", "Cubo quica"),
			new Event("pellet_hum_1", List.of("energy_sing_1_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_2", List.of("energy_sing_2_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_3", List.of("energy_sing_3_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_4", List.of("energy_sing_4_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_5", List.of("energy_sing_5_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_6", List.of("energy_sing_6_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_7", List.of("energy_sing_7_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_8", List.of("energy_sing_8_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_9", List.of("energy_sing_9_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_10", List.of("energy_sing_10_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_11", List.of("energy_sing_11_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_12", List.of("energy_sing_12_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_13", List.of("energy_sing_13_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_14", List.of("energy_sing_14_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_15", List.of("energy_sing_15_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_16", List.of("energy_sing_16_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("pellet_hum_17", List.of("energy_sing_17_loop"), "Energy Pellet hums", "Esfera de Energia zumbe"),
			new Event("turret_deploy_move", List.of("turret/deploy"), "Turret opens", "Torreta se abre"),
			new Event("turret_retract_move", List.of("turret/retract"), "Turret closes", "Torreta se fecha"),
			new Event("turret_shoot", List.of("turret/shoot1", "turret/shoot2", "turret/shoot3"), "Turret fires", "Torreta atira"),
			new Event("turret_ricochet", List.of("turret/ric1", "turret/ric2", "turret/ric3", "turret/ric4", "turret/ric5"), "Bullet ricochets", "Bala ricocheteia"),
			new Event("turret_bullet_pass", List.of("turret/bulletltor1", "turret/bulletltor2", "turret/bulletltor3", "turret/bulletltor4", "turret/bulletltor5", "turret/bulletltor6", "turret/bulletltor7", "turret/bulletltor8", "turret/bulletltor9", "turret/bulletltor10", "turret/bulletltor11"), "Bullet whizzes", "Bala zune"),
			new Event("turret_bullet_hit", List.of("turret/flesh_impact_bullet1", "turret/flesh_impact_bullet2", "turret/flesh_impact_bullet3", "turret/flesh_impact_bullet4", "turret/flesh_impact_bullet5"), "Bullet hits", "Bala acerta"),
			new Event("turret_voice_active", List.of("turret/turret_active1", "turret/turret_active2", "turret/turret_active3", "turret/turret_active4", "turret/turret_active5", "turret/turret_active6", "turret/turret_active7"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_autosearch", List.of("turret/turret_autosearch1", "turret/turret_autosearch2", "turret/turret_autosearch3", "turret/turret_autosearch4", "turret/turret_autosearch5"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_deploy", List.of("turret/turret_deploy1", "turret/turret_deploy2", "turret/turret_deploy3", "turret/turret_deploy4", "turret/turret_deploy5"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_disabled", List.of("turret/turret_disabled1", "turret/turret_disabled2", "turret/turret_disabled3", "turret/turret_disabled4", "turret/turret_disabled5", "turret/turret_disabled6"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_drowning", List.of("turret/turret_fizzler1"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_onfire", List.of("turret/turret_onfire1", "turret/turret_onfire2", "turret/turret_onfire3", "turret/turret_onfire4", "turret/turret_onfire5", "turret/turret_onfire6", "turret/turret_onfire7", "turret/turret_onfire8", "turret/turret_onfire9", "turret/turret_onfire10"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_pickup", List.of("turret/turret_pickup_1", "turret/turret_pickup_2", "turret/turret_pickup_3", "turret/turret_pickup_4", "turret/turret_pickup_5", "turret/turret_pickup_6", "turret/turret_pickup_7", "turret/turret_pickup_8", "turret/turret_pickup_9", "turret/turret_pickup_10"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_retire", List.of("turret/turret_retire1", "turret/turret_retire2", "turret/turret_retire3", "turret/turret_retire4", "turret/turret_retire5", "turret/turret_retire6"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_search", List.of("turret/turret_search1", "turret/turret_search2", "turret/turret_search3"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_shotat", List.of("turret/turret_shotat1", "turret/turret_shotat2", "turret/turret_shotat3"), "Turret speaks", "Torreta fala"),
			new Event("turret_voice_launched", List.of("turret/turretlaunched1", "turret/turretlaunched2", "turret/turretlaunched3", "turret/turretlaunched4", "turret/turretlaunched5", "turret/turretlaunched6", "turret/turretlaunched7", "turret/turretlaunched8", "turret/turretlaunched9", "turret/turretlaunched10", "turret/turretlaunched11"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_deploy", List.of("turret/defective_deploy1", "turret/defective_deploy2", "turret/defective_deploy3", "turret/defective_deploy4", "turret/defective_deploy5", "turret/defective_deploy6", "turret/defective_deploy7"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_dryfire", List.of("turret/defective_dryfire1", "turret/defective_dryfire2", "turret/defective_dryfire3", "turret/defective_dryfire4", "turret/defective_dryfire5", "turret/defective_dryfire6", "turret/defective_dryfire7", "turret/defective_dryfire8", "turret/defective_dryfire9"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_around", List.of("turret/defective_entityaround1", "turret/defective_entityaround2", "turret/defective_entityaround3", "turret/defective_entityaround4", "turret/defective_entityaround5"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_intro", List.of("turret/defective_intro1", "turret/defective_intro2", "turret/defective_intro3", "turret/defective_intro4", "turret/defective_intro5", "turret/defective_intro6"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_lost", List.of("turret/defective_losttarget1", "turret/defective_losttarget2", "turret/defective_losttarget3", "turret/defective_losttarget4", "turret/defective_losttarget5", "turret/defective_losttarget6", "turret/defective_losttarget7", "turret/defective_losttarget8", "turret/defective_losttarget9", "turret/defective_losttarget10", "turret/defective_losttarget11"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_pickup", List.of("turret/defective_pickup1", "turret/defective_pickup2", "turret/defective_pickup3", "turret/defective_pickup4", "turret/defective_pickup5"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_retire", List.of("turret/defective_retire1", "turret/defective_retire2", "turret/defective_retire3", "turret/defective_retire4", "turret/defective_retire5", "turret/defective_retire6"), "Turret speaks", "Torreta fala"),
			new Event("faulty_voice_found", List.of("turret/defective_targetfound1", "turret/defective_targetfound2", "turret/defective_targetfound3", "turret/defective_targetfound4", "turret/defective_targetfound5", "turret/defective_targetfound6", "turret/defective_targetfound7", "turret/defective_targetfound8", "turret/defective_targetfound9", "turret/defective_targetfound10"), "Turret speaks", "Torreta fala"),
			new Event("singing_voice_death", List.of("turret/different_death"), "Turret speaks", "Torreta fala"),
			new Event("singing_voice_intro", List.of("turret/different_intro"), "Turret speaks", "Torreta fala"),
			new Event("singing_voice_chatter", List.of("turret/different_turret1", "turret/different_turret2", "turret/different_turret3", "turret/different_turret4", "turret/different_turret5", "turret/different_turret6", "turret/different_turret7", "turret/different_turret8", "turret/different_turret9", "turret/different_turret10", "turret/different_turret11"), "Turret speaks", "Torreta fala"),
			new Event("radio_1", List.of("radioloop1a"), "Radio plays", "Rádio toca"),
			new Event("radio_2", List.of("radioloop2a"), "Radio plays", "Rádio toca"),
			new Event("radio_3", List.of("radioloop3a"), "Radio plays", "Rádio toca"),
			new Event("radio_4", List.of("radioloop4a"), "Radio plays", "Rádio toca"),
			new Event("radio_5", List.of("radioloop5a"), "Radio plays", "Rádio toca"),
			new Event("radio_6", List.of("radioloop6a"), "Radio plays", "Rádio toca"),
			new Event("radio_7", List.of("radioloop7a"), "Radio plays", "Rádio toca"),
			new Event("radio_8", List.of("radioloop8a"), "Radio plays", "Rádio toca"),
			new Event("radio_9", List.of("radioloop9a"), "Radio plays", "Rádio toca"),
			new Event("radio_10", List.of("radioloop10a"), "Radio plays", "Rádio toca"),
			new Event("radio_11", List.of("radioloop11a"), "Radio plays", "Rádio toca"),
			new Event("radio_12", List.of("radioloop12a"), "Radio plays", "Rádio toca"),
			new Event("radio_13", List.of("radioloop13a"), "Radio plays", "Rádio toca"),
			new Event("radio_14", List.of("radioloop14a"), "Radio plays", "Rádio toca"),
			new Event("radio_15", List.of("radioloop15a"), "Radio plays", "Rádio toca"),
			new Event("radio_16", List.of("radioloop16a"), "Radio plays", "Rádio toca"),
			new Event("radio_17", List.of("radioloop17a"), "Radio plays", "Rádio toca"),
			new Event("radio_18", List.of("radioloop18a"), "Radio plays", "Rádio toca"),
			new Event("radio_19", List.of("radioloop19a"), "Radio plays", "Rádio toca"),
			new Event("radio_20", List.of("radioloop20a"), "Radio plays", "Rádio toca"),
			new Event("radio_21", List.of("radioloop21a"), "Radio plays", "Rádio toca"),
			new Event("radio_22", List.of("radioloop22a"), "Radio plays", "Rádio toca"),
			new Event("turret_serenade", List.of("music/turret_song"), "Turrets sing", "Torretas cantam"),
			new Event("disc_radio_tune", List.of("music/radio_tune"), null, null),
			new Event("disc_closing_song", List.of("good-old-times:musicbox/still_alive"), null, null),
			new Event("disc_second_closing_song", List.of("good-old-times:musicbox/want_you_gone"), null, null));

	/** The two disc events that name the music box's files, kept whole. */
	private static final Map<String, String> DISC_EVENTS = Map.of(
			"disc_closing_song", "good-old-times:musicbox/still_alive",
			"disc_second_closing_song", "good-old-times:musicbox/want_you_gone");

	private static final String MUSIC_BOX = "good-old-times:musicbox/";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** The {@code portalgun.} events of sounds.json: name without prefix to its sound names. */
	private static Map<String, List<String>> events() throws IOException {
		Map<String, List<String>> events = new TreeMap<>();
		for (Map.Entry<String, JsonElement> event : read(ASSETS.resolve("sounds.json")).entrySet()) {
			if (!event.getKey().startsWith("portalgun.")) {
				continue;
			}
			List<String> files = new ArrayList<>();
			for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
				String name = sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString();
				if (DISC_EVENTS.containsKey(event.getKey().substring("portalgun.".length()))) {
					assertEquals(DISC_EVENTS.get(event.getKey().substring("portalgun.".length())), name);
					files.add(name);
					continue;
				}
				assertTrue(name.startsWith(PREFIX), event.getKey() + " names " + name + " outside " + PREFIX);
				files.add(name.substring(PREFIX.length()));
			}
			events.put(event.getKey().substring("portalgun.".length()), files);
		}
		return events;
	}

	@Test
	void theEventsAreExactlyTheListedOnes() throws IOException {
		Map<String, List<String>> expected = new TreeMap<>();
		for (Event event : EVENTS) {
			expected.put(event.name(), event.files());
		}
		assertEquals(EVENTS.size(), expected.size());
		assertEquals(expected, events());
	}

	/** The file a sound name points at: under sounds/portalgun/, or sounds/musicbox/ for the two discs. */
	private static Path fileOf(String name) {
		if (name.startsWith(MUSIC_BOX)) {
			return ASSETS.resolve("sounds/musicbox").resolve(name.substring(MUSIC_BOX.length()) + ".ogg");
		}
		return SOUNDS.resolve(name + ".ogg");
	}

	@Test
	void everyNamedFileExists() throws IOException {
		for (List<String> files : events().values()) {
			for (String file : files) {
				assertTrue(Files.isRegularFile(fileOf(file)), "missing " + file + ".ogg");
			}
		}
	}

	@Test
	void theFolderHoldsExactlyTheNamedFiles() throws IOException {
		Set<String> named = events().values().stream().flatMap(List::stream).filter(name -> !name.startsWith(MUSIC_BOX))
				.map(name -> name + ".ogg").collect(Collectors.toCollection(TreeSet::new));
		try (Stream<Path> walk = Files.walk(SOUNDS)) {
			Set<String> files = walk.filter(Files::isRegularFile).map(path -> SOUNDS.relativize(path).toString().replace('\\', '/'))
					.collect(Collectors.toCollection(TreeSet::new));
			assertEquals(named, files);
		}
	}

	@Test
	void turretFamiliesHaveTheirFiles() throws IOException {
		Map<String, Integer> counts = new TreeMap<>(Map.ofEntries(
				Map.entry("turret_deploy_move", 1), Map.entry("turret_retract_move", 1), Map.entry("turret_shoot", 3),
				Map.entry("turret_ricochet", 5), Map.entry("turret_bullet_pass", 11), Map.entry("turret_bullet_hit", 5),
				Map.entry("turret_voice_active", 7), Map.entry("turret_voice_autosearch", 5), Map.entry("turret_voice_deploy", 5),
				Map.entry("turret_voice_disabled", 6), Map.entry("turret_voice_drowning", 1), Map.entry("turret_voice_onfire", 10),
				Map.entry("turret_voice_pickup", 10), Map.entry("turret_voice_retire", 6), Map.entry("turret_voice_search", 3),
				Map.entry("turret_voice_shotat", 3), Map.entry("turret_voice_launched", 11), Map.entry("faulty_voice_deploy", 7),
				Map.entry("faulty_voice_dryfire", 9), Map.entry("faulty_voice_around", 5), Map.entry("faulty_voice_intro", 6),
				Map.entry("faulty_voice_lost", 11), Map.entry("faulty_voice_pickup", 5), Map.entry("faulty_voice_retire", 6),
				Map.entry("faulty_voice_found", 10), Map.entry("singing_voice_death", 1), Map.entry("singing_voice_intro", 1),
				Map.entry("singing_voice_chatter", 11)));
		Map<String, List<String>> events = events();
		int total = 0;
		for (Map.Entry<String, Integer> family : counts.entrySet()) {
			List<String> files = events.get(family.getKey());
			assertEquals(family.getValue(), files.size(), family.getKey());
			files.forEach(file -> assertTrue(file.startsWith("turret/"), file));
			total += files.size();
		}
		assertEquals(165, total);
		try (Stream<Path> list = Files.list(SOUNDS.resolve("turret"))) {
			assertEquals(165, list.count());
		}
	}

	@Test
	void discsReuseTheMusicBoxFiles() throws IOException {
		Map<String, List<String>> events = events();
		assertEquals(List.of("good-old-times:musicbox/still_alive"), events.get("disc_closing_song"));
		assertEquals(List.of("good-old-times:musicbox/want_you_gone"), events.get("disc_second_closing_song"));
		try (Stream<Path> list = Files.list(SOUNDS.resolve("music"))) {
			assertEquals(new TreeSet<>(List.of("radio_tune.ogg", "turret_song.ogg")),
					list.map(path -> path.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new)));
		}
		JsonObject sounds = read(ASSETS.resolve("sounds.json"));
		for (String disc : List.of("disc_closing_song", "disc_radio_tune", "disc_second_closing_song")) {
			for (JsonElement sound : sounds.getAsJsonObject("portalgun." + disc).getAsJsonArray("sounds")) {
				assertTrue(sound.getAsJsonObject().get("stream").getAsBoolean(), disc);
			}
		}
	}

	@Test
	void everySubtitleTextIsTheChosenOneInBothLanguages() throws IOException {
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		JsonObject sounds = read(ASSETS.resolve("sounds.json"));
		for (Event event : EVENTS) {
			String key = "subtitles.good-old-times.portalgun." + event.name();
			JsonObject sound = sounds.getAsJsonObject("portalgun." + event.name());
			if (event.english() == null) {
				assertFalse(sound.has("subtitle"), event.name() + " has a subtitle");
				assertFalse(english.has(key), "en_us " + key);
				assertFalse(portuguese.has(key), "pt_br " + key);
				continue;
			}
			assertEquals(key, sound.get("subtitle").getAsString());
			assertEquals(event.english(), english.get(key).getAsString(), "en_us " + key);
			assertEquals(event.portuguese(), portuguese.get(key).getAsString(), "pt_br " + key);
		}
	}
}
