package com.goodoldtimes.forestry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.client.forestry.PlanterGeometry;
import com.goodoldtimes.forestry.cultivation.PlanterKind;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Reads the data of Forestry's seven planters written by {@code runDatagen} and the lang files as plain
 * JSON. No game class is loaded.
 */
class ForestryPlantersDataTest {
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	private static final List<String> IDS = List.of("arboretum", "forestry_farm", "pumpkin_farm", "peat_bog", "mushroom_farm",
			"netherwart_farm", "rubber_plantation");

	/** One shaped recipe as written: pattern rows, key symbol to ingredient, result and count. */
	private record Shaped(List<String> pattern, Map<String, String> key, String result, int count) {
	}

	private static Shaped shaped(String id) throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", json.get("type").getAsString());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(pair -> key.put(pair.getKey(), pair.getValue().getAsString()));
		JsonObject result = json.getAsJsonObject("result");
		return new Shaped(json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), key,
				result.get("id").getAsString(), result.has("count") ? result.get("count").getAsInt() : 1);
	}

	private static float[] numbers(JsonArray array) {
		float[] numbers = new float[array.size()];
		for (int i = 0; i < numbers.length; i++) {
			numbers[i] = array.get(i).getAsFloat();
		}
		return numbers;
	}

	/** The block has no elements and the base skin's particle; the item, four boxes with the planter's skins; it drops itself to a pickaxe. */
	@Test
	void sevenPlantersWithModelsAndLoot() throws IOException {
		assertEquals(IDS, Stream.of(PlanterKind.values()).map(PlanterKind::id).toList());
		List<String> mineable = ForestryDataTest.tagValues(Path.of("src/main/generated/data/minecraft/tags/block/mineable/pickaxe.json"));
		for (String id : IDS) {
			String sheet = NS + "block/" + id;
			JsonObject variants = ForestryDataTest.read(ASSETS.resolve("blockstates/" + id + ".json")).getAsJsonObject("variants");
			assertEquals(1, variants.size(), id);
			assertEquals(sheet + "_particle", variants.getAsJsonObject("").get("model").getAsString());
			JsonObject particle = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + "_particle.json"));
			assertEquals(sheet + "_base", particle.getAsJsonObject("textures").get("particle").getAsString());
			assertFalse(particle.has("elements"));

			assertEquals(sheet, ForestryDataTest.read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString());
			JsonObject item = ForestryDataTest.read(ASSETS.resolve("models/block/" + id + ".json"));
			assertEquals(NS + "block/forestry_planter", item.get("parent").getAsString());
			Map<String, String> textures = new TreeMap<>();
			item.getAsJsonObject("textures").entrySet().forEach(pair -> textures.put(pair.getKey(), pair.getValue().getAsString()));
			assertEquals(Map.of("particle", sheet + "_base", "base", sheet + "_base", "ceiling", sheet + "_ceiling",
					"terrarium", sheet + "_terrarium", "showcase", sheet + "_showcase"), textures);
			for (String texture : textures.values()) {
				Path file = TEXTURES.resolve(texture.substring(NS.length()) + ".png");
				assertTrue(Files.isRegularFile(file), file.toString());
			}

			JsonArray pools = ForestryDataTest.read(DATA.resolve("loot_table/blocks/" + id + ".json")).getAsJsonArray("pools");
			assertEquals(1, pools.size(), id);
			JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
			assertEquals(1, entries.size(), id);
			assertEquals(NS + id, entries.get(0).getAsJsonObject().get("name").getAsString());
			assertTrue(mineable.contains(NS + id), id);
		}
	}

	/** The planter on its side: the base to the east, the ceiling to the west, and each skin as the geometry unwraps it. */
	@Test
	void itemBoxesLieOnTheirSide() throws IOException {
		JsonObject model = ForestryDataTest.read(ASSETS.resolve("models/block/forestry_planter.json"));
		assertEquals("minecraft:block/block", model.get("parent").getAsString());
		JsonArray elements = model.getAsJsonArray("elements");
		List<PlanterGeometry.Box> boxes = PlanterGeometry.itemBoxes();
		assertEquals(boxes.size(), elements.size());
		List<String> corners = new ArrayList<>();
		for (int i = 0; i < boxes.size(); i++) {
			JsonObject element = elements.get(i).getAsJsonObject();
			corners.add(Arrays.toString(numbers(element.getAsJsonArray("from"))) + Arrays.toString(numbers(element.getAsJsonArray("to"))));
			JsonObject faces = element.getAsJsonObject("faces");
			assertEquals(6, faces.size());
			for (PlanterGeometry.Face face : PlanterGeometry.Face.values()) {
				JsonObject written = faces.getAsJsonObject(face.name().toLowerCase(java.util.Locale.ROOT));
				PlanterGeometry.FaceUv uv = PlanterGeometry.faceUv(boxes.get(i), face);
				assertEquals("#" + boxes.get(i).part(), written.get("texture").getAsString());
				assertEquals(uv.rotation(), written.has("rotation") ? written.get("rotation").getAsInt() : 0);
				assertEquals(Arrays.toString(new float[] {uv.u0() / 4F, uv.v0() / 2F, uv.u1() / 4F, uv.v1() / 2F}),
						Arrays.toString(numbers(written.getAsJsonArray("uv"))), boxes.get(i).part() + " " + face);
			}
		}
		assertEquals(List.of("[12.0, 0.0, 0.0][16.0, 16.0, 16.0]", "[0.0, 0.0, 0.0][4.0, 16.0, 16.0]",
				"[1.0, 2.0, 2.0][13.0, 14.0, 14.0]", "[4.0, 4.0, 4.0][12.0, 12.0, 12.0]"), corners);
	}

	@Test
	void plantersTagAndHolyTag() throws IOException {
		List<String> seven = IDS.stream().map(id -> NS + id).sorted().toList();
		assertEquals(seven, ForestryDataTest.tagValues(DATA.resolve("tags/item/planters.json")).stream().sorted().toList());
		assertTrue(ForestryDataTest.tagValues(DATA.resolve("tags/block/planter_holy.json")).containsAll(seven));
	}

	@Test
	void planterNames() throws IOException {
		names("en_us", "Planters", "Arboretum", "Farm", "Pumpkin Farm", "Peat Bog", "Mushroom Farm", "Nether Wart Farm", "Rubber Plantation");
		names("pt_br", "Plantadores", "Arboreto", "Fazenda", "Fazenda de Abóboras", "Fazenda de Turfa", "Fazenda de Cogumelos",
				"Fazenda de Fungo do Nether", "Plantação de Seringueiras");
	}

	private static void names(String language, String tag, String... blocks) throws IOException {
		JsonObject json = ForestryDataTest.read(LANG.resolve(language + ".json"));
		assertEquals(tag, json.get("tag.item.good-old-times.planters").getAsString(), language);
		assertEquals(List.of(blocks), IDS.stream().map(id -> json.get("block.good-old-times." + id).getAsString()).toList(), language);
	}

	@Test
	void planterRecipes() throws IOException {
		String sturdy = NS + "sturdy_machine";
		String arboretum = NS + "arboretum";
		List<String> even = List.of("X#X", "#Y#", "X#X");
		List<String> crossed = List.of("X#Z", "#Y#", "Z#X");
		String glass = "minecraft:glass";
		assertEquals(new Shaped(even, Map.of("#", glass, "X", "#c:ingots/gold", "Y", sturdy), arboretum, 1), shaped("arboretum"));
		assertEquals(new Shaped(even, Map.of("#", glass, "X", "#c:ingots/bronze", "Y", sturdy), NS + "forestry_farm", 1),
				shaped("forestry_farm"));
		assertEquals(new Shaped(even, Map.of("#", glass, "X", "#c:ingots/copper", "Y", sturdy), NS + "peat_bog", 1), shaped("peat_bog"));
		assertEquals(new Shaped(crossed, Map.of("#", glass, "X", "minecraft:melon", "Z", "minecraft:pumpkin", "Y", arboretum),
				NS + "pumpkin_farm", 1), shaped("pumpkin_farm"));
		assertEquals(new Shaped(crossed, Map.of("#", glass, "X", "minecraft:brown_mushroom", "Z", "minecraft:red_mushroom", "Y", arboretum),
				NS + "mushroom_farm", 1), shaped("mushroom_farm"));
		assertEquals(new Shaped(even, Map.of("#", glass, "X", "minecraft:nether_wart", "Y", arboretum), NS + "netherwart_farm", 1),
				shaped("netherwart_farm"));
	}

	/** One plantation makes one arboretum, and no recipe of the mod makes a plantation. */
	@Test
	void rubberPlantationOnlyConvertsToAnArboretum() throws IOException {
		JsonObject json = ForestryDataTest.read(DATA.resolve("recipe/arboretum_from_rubber_plantation.json"));
		assertEquals("minecraft:crafting_shapeless", json.get("type").getAsString());
		assertEquals(List.of(NS + "rubber_plantation"), json.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsString).toList());
		JsonObject result = json.getAsJsonObject("result");
		assertEquals(NS + "arboretum", result.get("id").getAsString());
		assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
		List<Path> mentions;
		try (Stream<Path> files = Files.walk(DATA.resolve("recipe"))) {
			mentions = files.filter(Files::isRegularFile).filter(ForestryPlantersDataTest::namesThePlantation).toList();
		}
		assertEquals(List.of(DATA.resolve("recipe/arboretum_from_rubber_plantation.json")), mentions);
	}

	private static boolean namesThePlantation(Path file) {
		try {
			return Files.readString(file).contains("\"" + NS + "rubber_plantation\"");
		} catch (IOException exception) {
			throw new java.io.UncheckedIOException(exception);
		}
	}
}
