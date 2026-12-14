package com.goodoldtimes.portalgun;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
			new Event("reset", List.of("wpn_portal_fizzler_shimmy_01"), "Portals reset", "Portais são apagados"));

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
				assertTrue(name.startsWith(PREFIX), event.getKey() + " names " + name + " outside " + PREFIX);
				files.add(name.substring(PREFIX.length()));
			}
			events.put(event.getKey().substring("portalgun.".length()), files);
		}
		return events;
	}

	@Test
	void theEventsAreExactlyTheTenWithTheirFiles() throws IOException {
		Map<String, List<String>> expected = new TreeMap<>();
		for (Event event : EVENTS) {
			expected.put(event.name(), event.files());
		}
		assertEquals(10, expected.size());
		assertEquals(expected, events());
	}

	@Test
	void everyNamedFileExists() throws IOException {
		for (List<String> files : events().values()) {
			for (String file : files) {
				assertTrue(Files.isRegularFile(SOUNDS.resolve(file + ".ogg")), "missing " + file + ".ogg");
			}
		}
	}

	@Test
	void theFolderHoldsExactlyTheNamedFiles() throws IOException {
		Set<String> named = events().values().stream().flatMap(List::stream).map(name -> name + ".ogg")
				.collect(Collectors.toCollection(TreeSet::new));
		try (Stream<Path> list = Files.list(SOUNDS)) {
			Set<String> files = list.map(path -> path.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new));
			assertEquals(named, files);
		}
		assertEquals(22, named.size());
	}

	@Test
	void everySubtitleTextIsTheChosenOneInBothLanguages() throws IOException {
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		JsonObject sounds = read(ASSETS.resolve("sounds.json"));
		for (Event event : EVENTS) {
			String key = "subtitles.good-old-times.portalgun." + event.name();
			assertEquals(key, sounds.getAsJsonObject("portalgun." + event.name()).get("subtitle").getAsString());
			assertEquals(event.english(), english.get(key).getAsString(), "en_us " + key);
			assertEquals(event.portuguese(), portuguese.get(key).getAsString(), "pt_br " + key);
		}
	}
}
