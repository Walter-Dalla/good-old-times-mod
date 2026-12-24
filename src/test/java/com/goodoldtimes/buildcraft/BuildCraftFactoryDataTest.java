package com.goodoldtimes.buildcraft;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads what {@code runDatagen} wrote for the factory blocks, and the two language files, as plain
 * JSON. No game class is loaded.
 */
class BuildCraftFactoryDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	/** The eight blocks. */
	private static final List<String> BLOCKS = List.of("mining_well", "buildcraft_mining_pipe", "quarry", "buildcraft_frame",
			"auto_workbench", "buildcraft_tank", "buildcraft_pump", "refinery");

	/** The blocks that drop themselves; the mining pipe and the frame drop nothing. */
	private static final List<String> DROPPING = List.of("mining_well", "quarry", "auto_workbench", "buildcraft_tank", "buildcraft_pump",
			"refinery");

	private static final List<String> KEYS = List.of("block.good-old-times.mining_well", "block.good-old-times.buildcraft_mining_pipe",
			"block.good-old-times.quarry", "block.good-old-times.buildcraft_frame", "block.good-old-times.buildcraft_tank",
			"block.good-old-times.buildcraft_pump", "block.good-old-times.refinery", "block.good-old-times.auto_workbench",
			"container.good-old-times.auto_workbench", "container.good-old-times.refinery");

	private static final List<String> ENGLISH = List.of("Mining Well", "Mining Pipe", "Quarry", "Frame", "Tank", "Pump", "Refinery",
			"Automatic Crafting Table", "Automatic Crafting Table", "Refinery Setup");

	private static final List<String> PORTUGUESE = List.of("Poço de Mineração", "Cano de Mineração", "Pedreira", "Moldura", "Tanque",
			"Bomba", "Refinaria", "Mesa de Trabalho Automática", "Mesa de Trabalho Automática", "Ajuste da Refinaria");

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
	}

	/** The refinery's block model is a hand-written file: datagen writes its block state and item only. */
	@Test
	void refineryPointsAtItsHandWrittenModel() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/refinery.json")).getAsJsonObject("variants");
		assertEquals(List.of("facing=east", "facing=north", "facing=south", "facing=west"),
				variants.keySet().stream().sorted().toList());
		for (String facing : variants.keySet()) {
			assertEquals("good-old-times:block/refinery", variants.getAsJsonObject(facing).get("model").getAsString(), facing);
		}
		assertEquals("good-old-times:block/refinery",
				read(ASSETS.resolve("items/refinery.json")).getAsJsonObject("model").get("model").getAsString());
		assertFalse(Files.exists(ASSETS.resolve("models/block/refinery.json")), "the refinery model is not generated");
	}

	/** Side and height of a refinery tank and size of its sheet, in pixels. */
	private static final int TANK_SIDE = 8;
	private static final int TANK_HEIGHT = 16;
	private static final double SHEET_WIDTH = 64;
	private static final double SHEET_HEIGHT = 32;

	/** The corners of each face of a block model's element, in the order the game gives them the UV corners. */
	private static final Map<String, int[][]> FACE_CORNERS = Map.of(
			"down", new int[][] {{0, 0, 1}, {0, 0, 0}, {1, 0, 0}, {1, 0, 1}},
			"up", new int[][] {{0, 1, 0}, {0, 1, 1}, {1, 1, 1}, {1, 1, 0}},
			"north", new int[][] {{1, 1, 0}, {1, 0, 0}, {0, 0, 0}, {0, 1, 0}},
			"south", new int[][] {{0, 1, 1}, {0, 0, 1}, {1, 0, 1}, {1, 1, 1}},
			"west", new int[][] {{0, 1, 0}, {0, 0, 0}, {0, 0, 1}, {0, 1, 1}},
			"east", new int[][] {{1, 1, 1}, {1, 0, 1}, {1, 0, 0}, {1, 1, 0}});

	/**
	 * Every pixel of every tank shows the texel the 1.2.5 model box (8 x 16 x 8 at the sheet's
	 * corner, drawn with +y up and the front on +x) shows there; the block model has its front on
	 * north, a quarter turn away.
	 */
	@Test
	void refineryTanksUseTheOriginalSheet() throws IOException {
		JsonObject model = read(Path.of("src/main/resources/assets/good-old-times/models/block/refinery.json"));
		JsonArray tanks = model.getAsJsonArray("elements");
		assertEquals(3, tanks.size());
		for (JsonElement tank : tanks) {
			double[] from = numbers(tank.getAsJsonObject().getAsJsonArray("from"));
			double[] to = numbers(tank.getAsJsonObject().getAsJsonArray("to"));
			assertArrayEquals(new double[] {TANK_SIDE, TANK_HEIGHT, TANK_SIDE}, new double[] {to[0] - from[0], to[1] - from[1], to[2] - from[2]});
			JsonObject faces = tank.getAsJsonObject().getAsJsonObject("faces");
			assertEquals(FACE_CORNERS.keySet(), faces.keySet());
			for (String face : faces.keySet()) {
				assertFaceShowsTheSheet(face, faces.getAsJsonObject(face));
			}
		}
	}

	/** The 1.2.5 refinery named no tile of its own, so its particles took the first of the game's: the top of the grass. */
	@Test
	void refineryParticlesAreTheOriginals() throws IOException {
		JsonObject textures = read(Path.of("src/main/resources/assets/good-old-times/models/block/refinery.json")).getAsJsonObject("textures");
		assertEquals("minecraft:block/grass_block_top", textures.get("particle").getAsString());
		assertEquals("good-old-times:block/refinery", textures.get("tank").getAsString());
	}

	private static void assertFaceShowsTheSheet(String face, JsonObject json) {
		int[][] corners = FACE_CORNERS.get(face);
		double[] uv = numbers(json.getAsJsonArray("uv"));
		double[][] rectangle = {{uv[0], uv[1]}, {uv[0], uv[3]}, {uv[2], uv[3]}, {uv[2], uv[1]}};
		int turn = json.has("rotation") ? json.get("rotation").getAsInt() / 90 : 0;
		int down = face.equals("up") || face.equals("down") ? TANK_SIDE : TANK_HEIGHT;
		for (int i = 0; i < TANK_SIDE; i++) {
			for (int j = 0; j < down; j++) {
				double across = (i + 0.5) / TANK_SIDE;
				double along = (j + 0.5) / down;
				double[] at = new double[3];
				for (int axis = 0; axis < 3; axis++) {
					at[axis] = corners[0][axis] + across * (corners[3][axis] - corners[0][axis]) + along * (corners[1][axis] - corners[0][axis]);
				}
				double[] shown = new double[2];
				for (int axis = 0; axis < 2; axis++) {
					double start = rectangle[turn % 4][axis];
					shown[axis] = start + across * (rectangle[(3 + turn) % 4][axis] - start) + along * (rectangle[(1 + turn) % 4][axis] - start);
				}
				// Model UVs are sixteenths of the sheet.
				double[] texel = {shown[0] * SHEET_WIDTH / 16, shown[1] * SHEET_HEIGHT / 16};
				double x = (1 - at[2]) * TANK_SIDE;
				double y = at[1] * TANK_HEIGHT;
				double z = at[0] * TANK_SIDE;
				assertArrayEquals(boxTexel(face, x, y, z), texel, 1e-9, face + " pixel " + i + ", " + j);
			}
		}
	}

	/** The sheet's texel at a point of the 1.2.5 box, by the model face that shows it: a row of four sides under the bottom and the top. */
	private static double[] boxTexel(String face, double x, double y, double z) {
		int side = TANK_SIDE;
		return switch (face) {
			case "south" -> new double[] {side - z, side + y};
			case "west" -> new double[] {side + x, side + y};
			case "north" -> new double[] {2 * side + z, side + y};
			case "east" -> new double[] {4 * side - x, side + y};
			case "down" -> new double[] {side + x, side - z};
			case "up" -> new double[] {2 * side + x, side - z};
			default -> throw new IllegalArgumentException(face);
		};
	}

	private static double[] numbers(JsonArray array) {
		return array.asList().stream().mapToDouble(JsonElement::getAsDouble).toArray();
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
		for (String block : List.of("mining_well", "quarry", "refinery")) {
			String model = "good-old-times:block/" + block;
			assertEquals(Map.of("facing=north", model + " y=0", "facing=east", model + " y=90", "facing=south", model + " y=180",
					"facing=west", model + " y=270"), variants(block), block);
		}
	}

	@Test
	void tankHasTwoVariantsOfStacked() throws IOException {
		assertEquals(Map.of("stacked=false", "good-old-times:block/buildcraft_tank y=0",
				"stacked=true", "good-old-times:block/buildcraft_tank_stacked y=0"), variants("buildcraft_tank"));
	}

	/** The frame: the core always, then one arm part per face, turned to it and shown when that face is connected. */
	@Test
	void frameHasTheCoreAndSixArms() throws IOException {
		JsonArray parts = read(ASSETS.resolve("blockstates/buildcraft_frame.json")).getAsJsonArray("multipart");
		assertEquals(7, parts.size());
		JsonObject core = parts.get(0).getAsJsonObject();
		assertFalse(core.has("when"));
		assertEquals("good-old-times:block/buildcraft_frame_core", core.getAsJsonObject("apply").get("model").getAsString());
		Map<String, String> arms = new TreeMap<>();
		for (int i = 1; i < parts.size(); i++) {
			JsonObject part = parts.get(i).getAsJsonObject();
			JsonObject apply = part.getAsJsonObject("apply");
			assertEquals("good-old-times:block/buildcraft_frame_arm", apply.get("model").getAsString());
			JsonObject when = part.getAsJsonObject("when");
			assertEquals(1, when.size());
			String face = when.keySet().iterator().next();
			assertEquals("true", when.get(face).getAsString(), face);
			arms.put(face, "x=" + (apply.has("x") ? apply.get("x").getAsInt() : 0) + " y=" + (apply.has("y") ? apply.get("y").getAsInt() : 0));
		}
		assertEquals(Map.of("north", "x=0 y=0", "east", "x=0 y=90", "south", "x=0 y=180", "west", "x=0 y=270", "up", "x=270 y=0",
				"down", "x=90 y=0"), arms);
	}

	/** A shaped recipe, read whole: its pattern rows, its key (item or tag by symbol), its result and count. */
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
	void machineRecipes() throws IOException {
		assertShaped("mining_well", List.of("iri", "igi", "ipi"), Map.of("i", "minecraft:iron_ingot", "r", "minecraft:redstone",
				"g", "good-old-times:iron_gear", "p", "minecraft:iron_pickaxe"));
		assertShaped("quarry", List.of("iri", "gig", "dpd"), Map.of("i", "good-old-times:iron_gear", "r", "minecraft:redstone",
				"g", "good-old-times:gold_gear", "d", "good-old-times:diamond_gear", "p", "minecraft:diamond_pickaxe"));
		assertShaped("auto_workbench", List.of(" g ", "gwg", " g "),
				Map.of("g", "good-old-times:wooden_gear", "w", "minecraft:crafting_table"));
		assertShaped("buildcraft_pump", List.of("T", "W"),
				Map.of("T", "good-old-times:buildcraft_tank", "W", "good-old-times:mining_well"));
		assertShaped("buildcraft_tank", List.of("ggg", "g g", "ggg"), Map.of("g", "minecraft:glass"));
		assertShaped("refinery", List.of("RTR", "TGT"), Map.of("R", "minecraft:redstone_torch", "T", "good-old-times:buildcraft_tank",
				"G", "good-old-times:diamond_gear"));
	}

	/** The mining pipe and the frame drop nothing; the other six drop their own id. */
	@Test
	void loot() throws IOException {
		for (String block : List.of("buildcraft_mining_pipe", "buildcraft_frame")) {
			JsonObject json = read(DATA.resolve("loot_table/blocks/" + block + ".json"));
			assertEquals("minecraft:block", json.get("type").getAsString(), block);
			assertFalse(json.has("pools"), block + " has a pool");
		}
		for (String block : DROPPING) {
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

	/** What the language file holds under the ten keys; a missing key reads null. */
	private static Map<String, String> names(String file) throws IOException {
		JsonObject json = read(LANG.resolve(file));
		Map<String, String> map = new LinkedHashMap<>();
		for (String key : KEYS) {
			map.put(key, json.has(key) ? json.get(key).getAsString() : null);
		}
		return map;
	}
}
