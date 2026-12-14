package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what {@code runDatagen} wrote for the blueprint blocks and items, and the two language
 * files, as plain JSON. No game class is loaded.
 */
class BuildCraftBlueprintsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	private static final List<String> BLOCKS = List.of("architect_table", "builder", "blueprint_library");
	private static final List<String> ITEMS = List.of("template", "blueprint");

	private static final List<String> KEYS = List.of("item.good-old-times.template", "item.good-old-times.blueprint",
			"block.good-old-times.architect_table", "block.good-old-times.builder", "block.good-old-times.blueprint_library",
			"container.good-old-times.architect_table", "container.good-old-times.builder",
			"container.good-old-times.blueprint_library", "container.good-old-times.builder.resources",
			"container.good-old-times.builder.needed", "container.good-old-times.blueprint_library.delete",
			"container.good-old-times.blueprint_library.lock", "container.good-old-times.blueprint_library.unlock");

	private static final List<String> ENGLISH = List.of("Template", "Blueprint", "Architect Table", "Builder", "Blueprint Library",
			"Architect Table", "Builder", "Blueprint Library", "Building materials", "Still needed", "Delete", "Lock", "Unlock");

	private static final List<String> PORTUGUESE = List.of("Molde", "Planta", "Mesa do Arquiteto", "Construtor",
			"Biblioteca de Plantas", "Mesa do Arquiteto", "Construtor", "Biblioteca de Plantas", "Materiais para construir",
			"Faltando", "Apagar", "Travar", "Destravar");

	private static JsonObject read(Path path) throws IOException {
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	@Test
	void everyBlockHasABlockStateAndAnItem() throws IOException {
		for (String block : BLOCKS) {
			read(ASSETS.resolve("blockstates/" + block + ".json"));
			read(ASSETS.resolve("items/" + block + ".json"));
		}
		Map<String, String> library = variants("blueprint_library");
		assertEquals(Map.of("", "good-old-times:block/blueprint_library y=0"), library);
	}

	/** The model and the y turn of each variant of a block state, by its property key. */
	private static Map<String, String> variants(String block) throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + block + ".json")).getAsJsonObject("variants");
		Map<String, String> map = new TreeMap<>();
		variants.entrySet().forEach(entry -> {
			JsonObject variant = entry.getValue().getAsJsonObject();
			map.put(entry.getKey(), variant.get("model").getAsString() + " y=" + (variant.has("y") ? variant.get("y").getAsInt() : 0));
		});
		return map;
	}

	@Test
	void orientedBlocksHaveFourFacingVariants() throws IOException {
		for (String block : List.of("architect_table", "builder")) {
			String model = "good-old-times:block/" + block;
			assertEquals(Map.of("facing=north", model + " y=0", "facing=east", model + " y=90", "facing=south", model + " y=180",
					"facing=west", model + " y=270"), variants(block), block);
		}
	}

	/** The library is a cube with a top and a side; the template and blueprint items switch on the component. */
	@Test
	void modelsUseTheTexturesOfTheBlocksAndItems() throws IOException {
		JsonObject library = read(ASSETS.resolve("models/block/blueprint_library.json")).getAsJsonObject("textures");
		assertEquals("good-old-times:block/blueprint_library_side", library.get("side").getAsString());
		assertEquals("good-old-times:block/blueprint_library_top", library.get("end").getAsString());
		for (String block : List.of("architect_table", "builder")) {
			JsonObject textures = read(ASSETS.resolve("models/block/" + block + ".json")).getAsJsonObject("textures");
			assertEquals("good-old-times:block/" + block + "_front", textures.get("north").getAsString(), block);
			assertEquals("good-old-times:block/" + block + "_top", textures.get("up").getAsString(), block);
			assertEquals("good-old-times:block/" + block + "_side", textures.get("east").getAsString(), block);
		}
		for (String item : ITEMS) {
			JsonObject model = read(ASSETS.resolve("items/" + item + ".json")).getAsJsonObject("model");
			assertEquals("minecraft:condition", model.get("type").getAsString(), item);
			assertEquals("minecraft:has_component", model.get("property").getAsString(), item);
			assertEquals("good-old-times:blueprint", model.get("component").getAsString(), item);
			assertEquals("good-old-times:item/" + item, model.getAsJsonObject("on_false").get("model").getAsString(), item);
			assertEquals("good-old-times:item/" + item + "_used", model.getAsJsonObject("on_true").get("model").getAsString(), item);
			assertEquals("good-old-times:item/" + item,
					read(ASSETS.resolve("models/item/" + item + ".json")).getAsJsonObject("textures").get("layer0").getAsString());
			assertEquals("good-old-times:item/" + item + "_used",
					read(ASSETS.resolve("models/item/" + item + "_used.json")).getAsJsonObject("textures").get("layer0").getAsString());
		}
	}

	/** A shaped recipe, read whole: its pattern rows, its key by symbol, its result and count. */
	private static void assertShaped(String id, List<String> pattern, Map<String, String> key) throws IOException {
		JsonObject json = read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString(), id);
		assertEquals(pattern, json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), id);
		Map<String, String> keys = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> keys.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(new TreeMap<>(key), keys, id);
		JsonObject result = json.getAsJsonObject("result");
		assertEquals("good-old-times:" + id, result.get("id").getAsString(), id);
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1, id + " count");
	}

	@Test
	void recipes() throws IOException {
		assertShaped("template", List.of("ppp", "pip", "ppp"), Map.of("p", "minecraft:paper", "i", "minecraft:ink_sac"));
		assertShaped("blueprint", List.of("ppp", "pip", "ppp"), Map.of("p", "minecraft:paper", "i", "minecraft:lapis_lazuli"));
		assertShaped("builder", List.of("btb", "ycy", "gCg"), Map.of("b", "minecraft:ink_sac", "t", "good-old-times:land_mark",
				"y", "minecraft:yellow_dye", "c", "minecraft:crafting_table", "g", "good-old-times:diamond_gear", "C", "minecraft:chest"));
		assertShaped("architect_table", List.of("btb", "ycy", "gCg"), Map.of("b", "minecraft:ink_sac", "t", "good-old-times:land_mark",
				"y", "minecraft:yellow_dye", "c", "minecraft:crafting_table", "g", "good-old-times:diamond_gear",
				"C", "good-old-times:template"));
		assertShaped("blueprint_library", List.of("bbb", "bBb", "bbb"),
				Map.of("b", "good-old-times:blueprint", "B", "minecraft:bookshelf"));
	}

	/** Each block drops its own id. */
	@Test
	void loot() throws IOException {
		for (String block : BLOCKS) {
			JsonObject json = read(DATA.resolve("loot_table/blocks/" + block + ".json"));
			assertEquals("minecraft:block", json.get("type").getAsString(), block);
			assertEquals(1, json.getAsJsonArray("pools").size(), block);
			JsonObject pool = json.getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals(1, pool.getAsJsonArray("entries").size(), block);
			assertEquals("good-old-times:" + block, pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString(), block);
		}
	}

	@Test
	void namesInEnglish() throws IOException {
		assertEquals(expected(ENGLISH), names("en_us.json"));
	}

	@Test
	void namesInPortuguese() throws IOException {
		assertEquals(expected(PORTUGUESE), names("pt_br.json"));
	}

	private static Map<String, String> expected(List<String> names) {
		Map<String, String> map = new LinkedHashMap<>();
		for (int i = 0; i < KEYS.size(); i++) {
			map.put(KEYS.get(i), names.get(i));
		}
		return map;
	}

	/** What the language file holds under the keys; a missing key reads null. */
	private static Map<String, String> names(String file) throws IOException {
		JsonObject json = read(LANG.resolve(file));
		Map<String, String> map = new LinkedHashMap<>();
		for (String key : KEYS) {
			map.put(key, json.has(key) ? json.get(key).getAsString() : null);
		}
		return map;
	}
}
