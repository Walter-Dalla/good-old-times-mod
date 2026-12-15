package com.goodoldtimes.musicbox;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of the three original MusicBox songs as plain files: the {@code .ogg} files under
 * {@code sounds/musicbox/}, their events in {@code sounds.json}, the jukebox-song files, the names in
 * both lang files and the registration in {@link MusicBoxSounds}. No game class is loaded.
 */
class MusicBoxSoundsDataTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/good-old-times");
	private static final Path SOUNDS = ASSETS.resolve("sounds/musicbox");
	private static final Path LANG = ASSETS.resolve("lang");
	private static final Path SONGS = Path.of("src/main/resources/data/good-old-times/jukebox_song");
	private static final Path SOURCE = Path.of("src/main/java/com/goodoldtimes/musicbox/MusicBoxSounds.java");
	/** Song name -> length in seconds, measured from the original files. */
	private static final Map<String, Double> LENGTHS = Map.of("still_alive", 176.48, "want_you_gone", 141.51, "oot_secret", 1.39);

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void everySongFileIsOggVorbis() throws IOException {
		for (String name : LENGTHS.keySet()) {
			Path file = SOUNDS.resolve(name + ".ogg");
			assertTrue(Files.isRegularFile(file), "missing " + file);
			byte[] head = new byte[4];
			try (InputStream in = Files.newInputStream(file)) {
				assertEquals(4, in.readNBytes(head, 0, 4), file + " is too short");
			}
			assertArrayEquals("OggS".getBytes(StandardCharsets.US_ASCII), head, file + " is not an Ogg file");
		}
	}

	@Test
	void everySongEventStreamsItsFile() throws IOException {
		JsonObject sounds = read(ASSETS.resolve("sounds.json"));
		for (String name : LENGTHS.keySet()) {
			String event = "musicbox." + name;
			assertTrue(sounds.has(event), "sounds.json lacks " + event);
			JsonObject entry = sounds.getAsJsonObject(event);
			assertFalse(entry.has("subtitle"), event + " has a subtitle; the game's discs have none");
			JsonArray files = entry.getAsJsonArray("sounds");
			assertEquals(1, files.size(), event);
			JsonObject file = files.get(0).getAsJsonObject();
			assertEquals("good-old-times:musicbox/" + name, file.get("name").getAsString());
			assertTrue(file.get("stream").getAsBoolean(), event + " does not stream");
		}
	}

	@Test
	void everyJukeboxSongHasItsFourFields() throws IOException {
		for (Map.Entry<String, Double> song : LENGTHS.entrySet()) {
			String name = song.getKey();
			JsonObject data = read(SONGS.resolve(name + ".json"));
			assertEquals(4, data.size(), name + ": " + data.keySet());
			assertEquals("good-old-times:musicbox." + name, data.get("sound_event").getAsString());
			assertEquals("jukebox_song.good-old-times." + name, data.getAsJsonObject("description").get("translate").getAsString());
			assertEquals(1, data.get("comparator_output").getAsInt());
			assertEquals(song.getValue(), data.get("length_in_seconds").getAsDouble(), 0.0, name);
		}
	}

	@Test
	void everySongHasItsNameInBothLanguages() throws IOException {
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		String prefix = "jukebox_song.good-old-times.";
		assertEquals("Still Alive", english.get(prefix + "still_alive").getAsString());
		assertEquals("Still Alive", portuguese.get(prefix + "still_alive").getAsString());
		assertEquals("Want You Gone", english.get(prefix + "want_you_gone").getAsString());
		assertEquals("Want You Gone", portuguese.get(prefix + "want_you_gone").getAsString());
		assertEquals("Secret Jingle", english.get(prefix + "oot_secret").getAsString());
		assertEquals("Melodia do Segredo", portuguese.get(prefix + "oot_secret").getAsString());
	}

	@Test
	void musicBoxSoundsRegistersTheThreeEvents() throws IOException {
		String source = Files.readString(SOURCE);
		Set<String> registered = new TreeSet<>();
		Matcher matcher = Pattern.compile("register\\(\"([a-z0-9_]+)\"\\)").matcher(source);
		while (matcher.find()) {
			registered.add(matcher.group(1));
		}
		assertEquals(new TreeSet<>(LENGTHS.keySet()), registered);
		assertTrue(source.contains("GoodOldTimes.id(\"musicbox.\" + name)"), "the events are not under musicbox.");
		assertTrue(Files.readString(Path.of("src/main/java/com/goodoldtimes/musicbox/MusicBox.java")).contains("MusicBoxSounds.register();"),
				"MusicBox.register() does not load MusicBoxSounds");
	}
}
