package com.goodoldtimes.musicbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the music box data written by {@code runDatagen} and the lang files as plain files
 * (storage-music-7): model, loot, no recipe, names. No game class is loaded.
 */
class MusicBoxDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String MUSIC_BOX = "good-old-times:music_box";
	private static final String NAME_KEY = "block.good-old-times.music_box";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void blockModelIsTheNoteBlockOnEveryFace() throws IOException {
		JsonObject model = read(ASSETS.resolve("models/block/music_box.json"));
		assertEquals("minecraft:block/cube_all", model.get("parent").getAsString());
		assertEquals("minecraft:block/note_block", model.getAsJsonObject("textures").get("all").getAsString());
	}

	@Test
	void lootTableDropsTheBox() throws IOException {
		JsonObject loot = read(DATA.resolve("loot_table/blocks/music_box.json"));
		List<String> names = new ArrayList<>();
		for (JsonElement pool : loot.getAsJsonArray("pools")) {
			for (JsonElement entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
				names.add(entry.getAsJsonObject().get("name").getAsString());
			}
		}
		assertEquals(List.of(MUSIC_BOX), names);
	}

	@Test
	void noRecipeMakesTheBox() throws IOException {
		Path recipes = DATA.resolve("recipe");
		List<Path> making = new ArrayList<>();
		if (Files.isDirectory(recipes)) {
			try (Stream<Path> files = Files.walk(recipes)) {
				for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
					JsonObject recipe = read(file);
					JsonObject result = recipe.has("result") && recipe.get("result").isJsonObject() ? recipe.getAsJsonObject("result") : null;
					if (result != null && result.has("id") && MUSIC_BOX.equals(result.get("id").getAsString())) {
						making.add(file);
					}
				}
			}
		}
		assertEquals(List.of(), making);
	}

	@Test
	void namesInBothLanguages() throws IOException {
		assertEquals("Music Box", read(LANG.resolve("en_us.json")).get(NAME_KEY).getAsString());
		assertEquals("Caixa de Música", read(LANG.resolve("pt_br.json")).get(NAME_KEY).getAsString());
	}
}
