package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's mills, the catalyst and the rain charges written by {@code runDatagen}
 * and the lang files as plain JSON. No game class is loaded.
 */
class ForestryMillsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	private static final List<String> MILLS = List.of("forester", "rainmaker", "forestry_treetap");
	private static final List<String> ITEMS = List.of("catalyst", "iodine_charge", "dissipation_charge");
	private static final List<String> PARTS = List.of("pedestal", "column_0", "extension", "blade1", "blade2");

	private static Map<String, String> strings(JsonObject json) {
		Map<String, String> strings = new TreeMap<>();
		json.entrySet().forEach(pair -> strings.put(pair.getKey(), pair.getValue().getAsString()));
		return strings;
	}

	private static JsonObject model(String path) throws IOException {
		return ForestryDataTest.read(ASSETS.resolve("models/" + path + ".json"));
	}

	private static double[] numbers(JsonElement array) {
		return array.getAsJsonArray().asList().stream().mapToDouble(JsonElement::getAsDouble).toArray();
	}

	private static void assertTexture(String texture) {
		Path file = TEXTURES.resolve(texture.substring(NS.length()) + ".png");
		assertTrue(Files.isRegularFile(file), file.toString());
	}

	@Test
	void threeMillsAndThreeItemsWithModelsAndLoot() throws IOException {
		for (String id : MILLS) {
			JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
			assertEquals(Set.of(""), variants.keySet(), id);
			assertEquals(NS + "block/" + id + "_particle", variants.getAsJsonObject("").get("model").getAsString());
			JsonObject particle = model("block/" + id + "_particle");
			assertFalse(particle.has("elements"), id);
			assertEquals(Map.of("particle", NS + "block/" + id + "_pedestal"), strings(particle.getAsJsonObject("textures")));

			assertEquals(NS + "block/" + id,
					ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
			JsonObject whole = model("block/" + id);
			assertEquals(NS + "block/forestry_mill", whole.get("parent").getAsString());
			Map<String, String> skins = new TreeMap<>(Map.of("particle", NS + "block/" + id + "_pedestal"));
			PARTS.forEach(part -> skins.put(part, NS + "block/" + id + "_" + part));
			assertEquals(skins, strings(whole.getAsJsonObject("textures")));
			skins.values().forEach(ForestryMillsDataTest::assertTexture);

			JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
			assertEquals(1, pools.size(), id);
			JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
			assertEquals(1, entries.size(), id);
			assertEquals(NS + id, entries.get(0).getAsJsonObject().get("name").getAsString());
			assertTrue(ForestryDataTest.tagValues(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json")).contains(NS + id),
					id + " has no tool");
		}
		for (String id : ITEMS) {
			assertEquals(NS + "item/" + id,
					ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
			assertEquals(Map.of("layer0", NS + "item/" + id), strings(model("item/" + id).getAsJsonObject("textures")));
			assertTexture(NS + "item/" + id);
		}
	}

	/** Five boxes in the order they are drawn, every face over the skin of its part, inside the sheet. */
	@Test
	void millShapeHasFiveBoxesOverTheirSkins() throws IOException {
		JsonArray boxes = model("block/forestry_mill").getAsJsonArray("elements");
		List<String> parts = new ArrayList<>();
		for (JsonElement box : boxes) {
			JsonObject faces = box.getAsJsonObject().getAsJsonObject("faces");
			assertEquals(Set.of("down", "up", "north", "south", "west", "east"), faces.keySet());
			Set<String> textures = Set.copyOf(faces.entrySet().stream().map(face -> face.getValue().getAsJsonObject().get("texture").getAsString())
					.toList());
			assertEquals(1, textures.size());
			parts.add(textures.iterator().next().substring(1));
			for (Map.Entry<String, JsonElement> face : faces.entrySet()) {
				for (double unit : numbers(face.getValue().getAsJsonObject().get("uv"))) {
					assertTrue(unit >= 0 && unit <= 16, face.getKey() + " reaches " + unit);
				}
			}
		}
		assertEquals(PARTS, parts);
		// the pedestal, 16 x 1 x 16 with a quarter turn: its top is turned on the skin, its north side is not
		JsonObject pedestal = boxes.get(0).getAsJsonObject();
		assertArrayEquals(new double[] {0, 0, 0}, numbers(pedestal.get("from")));
		assertArrayEquals(new double[] {16, 1, 16}, numbers(pedestal.get("to")));
		assertEquals(90, pedestal.getAsJsonObject("faces").getAsJsonObject("up").get("rotation").getAsInt());
		assertFalse(pedestal.getAsJsonObject("faces").getAsJsonObject("north").has("rotation"));
	}

	@Test
	void millsAreHoly() throws IOException {
		List<String> holy = ForestryDataTest.tagValues(DATA.resolve("tags/block/planter_holy.json"));
		for (String id : MILLS) {
			assertEquals(1, holy.stream().filter((NS + id)::equals).count(), id);
		}
	}

	@Test
	void millNames() throws IOException {
		names("en_us", "Forester", "Rainmaker", "Treetap Mill", "Catalyst", "Iodine Charge", "Dissipation Charge");
		names("pt_br", "Silvicultor", "Fazedor de Chuva", "Moinho de Seiva", "Catalisador", "Carga de Iodo", "Carga de Dissipação");
	}

	/** The names of the mills and then of the items, in the order of {@link #MILLS} and {@link #ITEMS}. */
	private static void names(String language, String... names) throws IOException {
		JsonObject json = ForestryDataTest.read(LANG.resolve(language + ".json"));
		for (int i = 0; i < names.length; i++) {
			String key = i < MILLS.size() ? "block.good-old-times." + MILLS.get(i) : "item.good-old-times." + ITEMS.get(i - MILLS.size());
			assertEquals(names[i], json.get(key).getAsString(), language + " " + key);
		}
	}

	/** IC2's treetaps in the corners, glass at the centre of each side, a sturdy machine in the middle. */
	@Test
	void treetapMillRecipe() throws IOException {
		JsonObject recipe = ForestryDataTest.read(DATA.resolve("recipe/forestry_treetap.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("X#X", "#Y#", "X#X"), recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		assertEquals(Map.of("#", "minecraft:glass", "X", NS + "treetap", "Y", NS + "sturdy_machine"), strings(recipe.getAsJsonObject("key")));
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + "forestry_treetap", result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
	}

	/** Diamonds in the corners, glass at the centre of each side, any of the seven planters in the middle. */
	@Test
	void foresterRecipeTakesAnyPlanter() throws IOException {
		JsonObject recipe = ForestryDataTest.read(DATA.resolve("recipe/forester.json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		assertEquals(List.of("X#X", "#Y#", "X#X"), recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList());
		assertEquals(Map.of("#", "minecraft:glass", "X", "minecraft:diamond", "Y", "#" + NS + "planters"), strings(recipe.getAsJsonObject("key")));
		JsonObject result = recipe.getAsJsonObject("result");
		assertEquals(NS + "forester", result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
		List<String> planters = ForestryDataTest.tagValues(DATA.resolve("tags/item/planters.json"));
		assertEquals(7, planters.size(), planters.toString());
		assertEquals(Set.of(NS + "arboretum", NS + "forestry_farm", NS + "pumpkin_farm", NS + "peat_bog", NS + "mushroom_farm",
				NS + "netherwart_farm", NS + "rubber_plantation"), Set.copyOf(planters));
	}

	/** Some recipe makes the rainmaker, the catalyst and each of the two charges. */
	@Test
	void recipesMakeTheRainmakerItsChargesAndTheCatalyst() throws IOException {
		Set<String> missing = new HashSet<>(Set.of(NS + "rainmaker", NS + "catalyst", NS + "iodine_charge", NS + "dissipation_charge"));
		List<Path> recipes;
		try (Stream<Path> files = Files.walk(DATA.resolve("recipe"))) {
			recipes = files.filter(file -> file.toString().endsWith(".json")).toList();
		}
		assertFalse(recipes.isEmpty());
		for (Path file : recipes) {
			JsonElement result = ForestryDataTest.read(file).get("result");
			if (result == null) {
				continue;
			}
			String made = result.isJsonObject() ? strings(onlyId(result.getAsJsonObject())).get("id") : result.getAsString();
			missing.remove(made);
		}
		assertEquals(Set.of(), missing);
	}

	private static JsonObject onlyId(JsonObject result) {
		JsonObject id = new JsonObject();
		if (result.has("id")) {
			id.add("id", result.get("id"));
		}
		return id;
	}
}
