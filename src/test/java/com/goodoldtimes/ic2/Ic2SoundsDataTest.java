package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the sound data of the IndustrialCraft 2 electric items as plain files: {@code sounds.json},
 * the {@code .ogg} files under {@code sounds/ic2/}, the subtitles in both lang files and the
 * exception recorded in {@code docs/modpack/README.md}. No game class is loaded.
 */
class Ic2SoundsDataTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/good-old-times");
	private static final Path SOUNDS = ASSETS.resolve("sounds/ic2");
	private static final Path LANG = ASSETS.resolve("lang");
	private static final Path README = Path.of("docs/modpack/README.md");
	private static final String FOLDER = "src/main/resources/assets/good-old-times/sounds/ic2/";
	private static final String PREFIX = "good-old-times:ic2/";
	/** The 14 files 1.95b plays and the 11 more the owner chose to hear. */
	private static final int FILES = 25;

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	/** The file names, without extension, that {@code sounds.json} names. */
	private static Set<String> named() throws IOException {
		Set<String> names = new TreeSet<>();
		for (Map.Entry<String, JsonElement> event : read(ASSETS.resolve("sounds.json")).entrySet()) {
			for (JsonElement sound : event.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
				String name = sound.isJsonObject() ? sound.getAsJsonObject().get("name").getAsString() : sound.getAsString();
				assertTrue(name.startsWith(PREFIX), event.getKey() + " names " + name + " outside " + PREFIX);
				names.add(name.substring(PREFIX.length()));
			}
		}
		return names;
	}

	/** The {@code .ogg} files under {@code sounds/ic2/}, without extension. */
	private static Set<String> files() throws IOException {
		try (Stream<Path> list = Files.list(SOUNDS)) {
			return list.map(path -> path.getFileName().toString()).filter(name -> name.endsWith(".ogg"))
					.map(name -> name.substring(0, name.length() - ".ogg".length())).collect(Collectors.toCollection(TreeSet::new));
		}
	}

	@Test
	void everyNamedFileExists() throws IOException {
		Set<String> files = files();
		for (String name : named()) {
			assertTrue(files.contains(name), "sounds.json names " + name + ", missing under " + SOUNDS);
		}
	}

	@Test
	void everyFileIsNamed() throws IOException {
		Set<String> named = named();
		for (String file : files()) {
			assertTrue(named.contains(file), file + ".ogg is named by no event of sounds.json");
		}
	}

	@Test
	void theFolderHoldsExactlyTheChosenFiles() throws IOException {
		try (Stream<Path> list = Files.list(SOUNDS)) {
			assertEquals(FILES, list.count());
		}
		assertEquals(FILES, files().size());
	}

	@Test
	void everyEventHasItsSubtitleInBothLanguages() throws IOException {
		JsonObject english = read(LANG.resolve("en_us.json"));
		JsonObject portuguese = read(LANG.resolve("pt_br.json"));
		for (Map.Entry<String, JsonElement> event : read(ASSETS.resolve("sounds.json")).entrySet()) {
			JsonElement subtitle = event.getValue().getAsJsonObject().get("subtitle");
			assertNotNull(subtitle, event.getKey() + " has no subtitle");
			String key = subtitle.getAsString();
			assertEquals("subtitles.good-old-times." + event.getKey(), key);
			assertTrue(english.has(key), "en_us lacks " + key);
			assertTrue(portuguese.has(key), "pt_br lacks " + key);
		}
	}

	@Test
	void everyEventIsRegisteredByIc2Sounds() throws IOException {
		String source = Files.readString(Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java"));
		Set<String> registered = new TreeSet<>();
		Matcher matcher = Pattern.compile("register\\(\"([a-z0-9_]+)\"\\)").matcher(source);
		while (matcher.find()) {
			registered.add("ic2." + matcher.group(1));
		}
		assertEquals(new TreeSet<>(read(ASSETS.resolve("sounds.json")).keySet()), registered);
	}

	/** The events the client's loops play, not yet referenced by the item classes. */
	private static final Set<String> LOOPS = Set.of("CHAINSAW_IDLE", "CHAINSAW_STOP", "JETPACK_LOOP", "DRILL_USE_LOOP", "NANOSABRE_IDLE",
			"QUANTUM_HELMET_LOOP");

	@Test
	void everyEventIsPlayedSomewhere() throws IOException {
		Path own = Path.of("src/main/java/com/goodoldtimes/ic2/Ic2Sounds.java");
		Set<String> constants = new TreeSet<>();
		Matcher matcher = Pattern.compile("public static final SoundEvent ([A-Z0-9_]+) = register").matcher(Files.readString(own));
		while (matcher.find()) {
			constants.add(matcher.group(1));
		}
		StringBuilder code = new StringBuilder();
		for (Path root : new Path[] {Path.of("src/main/java"), Path.of("src/client/java")}) {
			try (Stream<Path> walk = Files.walk(root)) {
				for (Path file : walk.filter(path -> path.toString().endsWith(".java") && !path.equals(own)).toList()) {
					code.append(Files.readString(file)).append('\n');
				}
			}
		}
		for (String constant : constants) {
			if (!LOOPS.contains(constant)) {
				assertTrue(Pattern.compile("Ic2Sounds\\." + constant + "\\b").matcher(code).find(), "no class plays Ic2Sounds." + constant);
			}
		}
	}

	@Test
	void readmeRecordsTheException() throws IOException {
		assertTrue(Files.readString(README).contains(FOLDER), "README does not cite " + FOLDER);
	}
}
