package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads the sounds of Equivalent Exchange 2 as plain files: events, {@code .ogg} files and subtitles. No game class is loaded. */
class Ee2SoundsDataTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/good-old-times");
	private static final String FILE_PREFIX = "good-old-times:ee2/";
	private static final Set<String> EVENTS = Set.of("ee2.transmute", "ee2.charge_tick", "ee2.flash", "ee2.break", "ee2.heal",
			"ee2.destruct", "ee2.gust", "ee2.kinesis", "ee2.launch", "ee2.nova",
			"ee2.philball", "ee2.tock", "ee2.wall", "ee2.waterball", "ee2.wind");

	@Test
	void theFifteenEventsAreThere() throws IOException {
		Set<String> found = read("sounds.json").keySet().stream().filter(name -> name.startsWith("ee2.")).collect(Collectors.toSet());
		assertEquals(new TreeSet<>(EVENTS), new TreeSet<>(found));
	}

	@Test
	void everyEventNamesFilesThatExist() throws IOException {
		JsonObject sounds = read("sounds.json");
		for (String event : EVENTS) {
			List<JsonElement> files = sounds.getAsJsonObject(event).getAsJsonArray("sounds").asList();
			assertFalse(files.isEmpty(), event);
			for (JsonElement file : files) {
				String name = file.isJsonObject() ? file.getAsJsonObject().get("name").getAsString() : file.getAsString();
				assertTrue(name.startsWith(FILE_PREFIX), event + " plays " + name);
				Path ogg = ASSETS.resolve("sounds/ee2/" + name.substring(FILE_PREFIX.length()) + ".ogg");
				assertTrue(Files.isRegularFile(ogg), event + " has no " + ogg);
			}
		}
	}

	@Test
	void everySubtitleIsInBothLanguages() throws IOException {
		JsonObject sounds = read("sounds.json");
		for (String language : List.of("en_us", "pt_br")) {
			JsonObject texts = read("lang/" + language + ".json");
			for (String event : EVENTS) {
				JsonElement subtitle = sounds.getAsJsonObject(event).get("subtitle");
				assertTrue(subtitle != null, event + " has no subtitle");
				assertTrue(texts.has(subtitle.getAsString()), language + " lacks " + subtitle);
				assertFalse(texts.get(subtitle.getAsString()).getAsString().isBlank(), language + " has an empty " + subtitle);
			}
		}
	}

	private static JsonObject read(String file) throws IOException {
		return JsonParser.parseString(Files.readString(ASSETS.resolve(file))).getAsJsonObject();
	}
}
