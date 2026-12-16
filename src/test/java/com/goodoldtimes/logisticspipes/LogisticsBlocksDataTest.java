package com.goodoldtimes.logisticspipes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Reads what {@code runDatagen} wrote for the logistics pipes as plain JSON. No game class is loaded. */
class LogisticsBlocksDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final String NAMESPACE = "good-old-times:";

	private static final List<String> PIPES = List.of(
			"basic_logistics_pipe", "request_logistics_pipe", "provider_logistics_pipe", "crafting_logistics_pipe",
			"satellite_logistics_pipe", "supplier_logistics_pipe", "builder_supplier_logistics_pipe", "liquid_supplier_logistics_pipe");
	private static final List<String> CHASSIS = List.of(
			"logistics_chassis_mk1", "logistics_chassis_mk2", "logistics_chassis_mk3", "logistics_chassis_mk4", "logistics_chassis_mk5");

	/** The turn of the north arm that points it to each face, as {@code x/y}. */
	private static final Map<String, String> TURNS = Map.of(
			"down", "90/0", "up", "270/0", "north", "0/0", "south", "0/180", "west", "0/270", "east", "0/90");

	private static JsonObject read(Path path) throws IOException {
		assertTrue(Files.isRegularFile(path), "missing " + path);
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static List<JsonElement> parts(String pipe) throws IOException {
		return read(ASSETS.resolve("blockstates/" + pipe + ".json")).getAsJsonArray("multipart").asList();
	}

	/** The texture {@code block/<name>} of a generated model given by its full id, whose parent is checked. */
	private static String texture(String model, String parent) throws IOException {
		JsonObject json = read(ASSETS.resolve("models/" + model.substring(NAMESPACE.length()) + ".json"));
		assertEquals(NAMESPACE + "block/" + parent, json.get("parent").getAsString(), model);
		return json.getAsJsonObject("textures").get("pipe").getAsString();
	}

	/** Every arm of a pipe: the condition, as {@code face} or {@code face target}, to the texture; its turn is checked. */
	private static Map<String, String> arms(String pipe) throws IOException {
		Map<String, String> arms = new TreeMap<>();
		for (JsonElement part : parts(pipe)) {
			JsonObject when = part.getAsJsonObject().getAsJsonObject("when");
			if (when == null) {
				continue;
			}
			JsonObject apply = part.getAsJsonObject().getAsJsonObject("apply");
			String face = TURNS.keySet().stream().filter(when::has).findFirst().orElseThrow();
			assertEquals("true", when.get(face).getAsString(), pipe);
			String turn = (apply.has("x") ? apply.get("x").getAsInt() : 0) + "/" + (apply.has("y") ? apply.get("y").getAsInt() : 0);
			assertEquals(TURNS.get(face), turn, pipe + " " + face);
			String condition = when.has("target") ? face + " " + when.get("target").getAsString() : face;
			arms.put(condition, texture(apply.get("model").getAsString(), "pipe_arm"));
		}
		return arms;
	}

	@Test
	void everyPipeHasABlockstateWithSevenParts() throws IOException {
		for (String pipe : PIPES) {
			assertEquals(7, parts(pipe).size(), pipe);
		}
		for (String chassis : CHASSIS) {
			assertEquals(13, parts(chassis).size(), chassis);
		}
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			JsonObject centre = parts(kind.id()).getFirst().getAsJsonObject();
			assertFalse(centre.has("when"), kind.id());
			assertEquals(NAMESPACE + "block/" + kind.id(),
					texture(centre.getAsJsonObject("apply").get("model").getAsString(), "pipe_centre"), kind.id());
		}
	}

	@Test
	void armsUseTheNotRoutedTexture() throws IOException {
		Map<String, String> expected = new TreeMap<>();
		TURNS.keySet().forEach(face -> expected.put(face, NAMESPACE + "block/logistics_pipe_not_routed"));
		for (String pipe : PIPES) {
			assertEquals(expected, arms(pipe), pipe);
		}
	}

	@Test
	void chassisTargetArmUsesTheDirectionTexture() throws IOException {
		Map<String, String> expected = new TreeMap<>();
		for (String face : TURNS.keySet()) {
			expected.put(face + " " + face, NAMESPACE + "block/logistics_chassis_direction");
			expected.put(face + " !" + face, NAMESPACE + "block/logistics_chassis_not_routed");
		}
		for (String chassis : CHASSIS) {
			assertEquals(expected, arms(chassis), chassis);
		}
	}

	@Test
	void everyPipeDropsItself() throws IOException {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			JsonObject json = read(DATA.resolve("loot_table/blocks/" + kind.id() + ".json"));
			assertEquals(1, json.getAsJsonArray("pools").size(), kind.id());
			JsonObject pool = json.getAsJsonArray("pools").get(0).getAsJsonObject();
			assertEquals(1, pool.getAsJsonArray("entries").size(), kind.id());
			assertEquals(NAMESPACE + kind.id(), pool.getAsJsonArray("entries").get(0).getAsJsonObject().get("name").getAsString());
			assertEquals("minecraft:survives_explosion", pool.getAsJsonObject("condition").get("type").getAsString(), kind.id());
		}
	}

	@Test
	void everyPipeHasAnItemModel() throws IOException {
		for (LogisticsPipeKind kind : LogisticsPipeKind.values()) {
			JsonObject item = read(ASSETS.resolve("items/" + kind.id() + ".json"));
			assertEquals(NAMESPACE + "item/" + kind.id(), item.getAsJsonObject("model").get("model").getAsString());
			JsonObject model = read(ASSETS.resolve("models/item/" + kind.id() + ".json"));
			assertEquals(NAMESPACE + "block/" + kind.id(), model.getAsJsonObject("textures").get("layer0").getAsString());
		}
	}

	/** The ids are contract: the kinds carry them in the tab's order, with the slots of each chassis. */
	@Test
	void kindsKeepTheirIdsAndSlots() {
		List<LogisticsPipeKind> kinds = List.of(LogisticsPipeKind.values());
		assertEquals(PIPES, kinds.subList(0, 8).stream().map(LogisticsPipeKind::id).toList());
		assertEquals(CHASSIS, kinds.subList(8, 13).stream().map(LogisticsPipeKind::id).toList());
		assertEquals(List.of(0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 8), kinds.stream().map(LogisticsPipeKind::moduleSlots).toList());
	}
}
