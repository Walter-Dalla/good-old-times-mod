package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the IndustrialCraft 2 armour written by {@code runDatagen}, the lang files and the docs
 * as plain files: each item has its model, texture, names, id row and recipe; each worn piece
 * has its equipment asset and the layer textures it names; every recipe of the § Receitas table
 * of {@code industrialcraft-2-armaduras.md} is written as the table says. No game class is loaded.
 */
class Ic2ArmorDataTest {
	private static final Path DOC = Path.of("docs/modpack/industrialcraft-2-armaduras.md");
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	/** Results whose recipes carry the ingredients' charge. */
	private static final Set<String> ELECTRIC = Set.of("nano_helmet", "nano_chestplate", "nano_leggings", "nano_boots", "batpack", "lappack",
			"electric_jetpack", "quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots");

	/** Id, English name, Portuguese name, equipment asset (null for an item not worn), whether the look has leggings. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("iridium_plate", "Iridium Plate", "Placa de Irídio", null, false),
				Arguments.of("bronze_helmet", "Bronze Helmet", "Capacete de Bronze", "bronze", true),
				Arguments.of("bronze_chestplate", "Bronze Chestplate", "Peitoral de Bronze", "bronze", true),
				Arguments.of("bronze_leggings", "Bronze Leggings", "Calças de Bronze", "bronze", true),
				Arguments.of("bronze_boots", "Bronze Boots", "Botas de Bronze", "bronze", true),
				Arguments.of("composite_vest", "Composite Vest", "Colete Composto", "composite", false),
				Arguments.of("rubber_boots", "Rubber Boots", "Botas de Borracha", "rubber", false),
				Arguments.of("nano_helmet", "NanoSuit Helmet", "Capacete Nano", "nano", true),
				Arguments.of("nano_chestplate", "NanoSuit Bodyarmor", "Peitoral Nano", "nano", true),
				Arguments.of("nano_leggings", "NanoSuit Leggings", "Calças Nano", "nano", true),
				Arguments.of("nano_boots", "NanoSuit Boots", "Botas Nano", "nano", true),
				Arguments.of("batpack", "BatPack", "BatPack", "batpack", false),
				Arguments.of("lappack", "LapPack", "LapPack", "lappack", false),
				Arguments.of("solar_helmet", "Solar Helmet", "Capacete Solar", "solar", false),
				Arguments.of("static_boots", "Static Boots", "Botas Estáticas", "static", false),
				Arguments.of("fuel_can", "(Empty) Fuel Can", "Lata de Combustível (Vazia)", null, false),
				Arguments.of("jetpack", "Jetpack", "Jetpack", "jetpack", false),
				Arguments.of("electric_jetpack", "Electric Jetpack", "Jetpack Elétrico", "electric_jetpack", false),
				Arguments.of("quantum_chestplate", "QuantumSuit Bodyarmor", "Peitoral Quântico", "quantum", true),
				Arguments.of("quantum_leggings", "QuantumSuit Leggings", "Calças Quânticas", "quantum", true),
				Arguments.of("quantum_boots", "QuantumSuit Boots", "Botas Quânticas", "quantum", true));
	}

	/** One row of the doc's recipe table: file, grid rows, key (symbol, ingredient), result id and count. */
	record Row(String file, List<String> pattern, Map<String, String> key, String result, int count) {
		@Override
		public String toString() {
			return file;
		}
	}

	private static final Pattern CODE = Pattern.compile("`([^`]*)`");
	private static final Pattern LEGEND = Pattern.compile("(\\S) `([^`]+)`");

	/** The rows of § Receitas; a legend "idem" repeats the row above. */
	static List<Row> table() throws IOException {
		List<Row> rows = new ArrayList<>();
		boolean inside = false;
		Map<String, String> previous = Map.of();
		for (String line : Files.readAllLines(DOC)) {
			if (line.startsWith("## ")) {
				inside = line.equals("## Receitas");
				continue;
			}
			if (!inside || !line.startsWith("| `")) {
				continue;
			}
			String[] cells = line.split("\\|");
			String file = code(cells[1]);
			List<String> pattern = List.of(code(cells[2]).split("/"));
			Map<String, String> key = new TreeMap<>();
			if (cells[3].trim().equals("idem")) {
				key.putAll(previous);
			} else {
				Matcher legend = LEGEND.matcher(cells[3]);
				while (legend.find()) {
					key.put(legend.group(1), id(legend.group(2)));
				}
			}
			previous = key;
			String[] result = cells[4].trim().split(" ", 2);
			rows.add(new Row(file, pattern, key, code(result[1]), Integer.parseInt(result[0])));
		}
		return rows;
	}

	private static String code(String cell) {
		Matcher matcher = CODE.matcher(cell);
		assertTrue(matcher.find(), "no code in " + cell);
		return matcher.group(1);
	}

	private static String id(String name) {
		boolean tag = name.startsWith("#");
		String bare = tag ? name.substring(1) : name;
		return (tag ? "#" : "") + (bare.contains(":") ? bare : NS + bare);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String name(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	@ParameterizedTest
	@MethodSource("items")
	void itemHasFlatModelTextureNamesRowAndRecipe(String id, String english, String portuguese, String asset, boolean leggings) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
		JsonObject flat = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, flat.getAsJsonObject("textures").get("layer0").getAsString(), id);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
		assertTrue(rowsUnder("### IC2: armaduras").contains("| `" + NS + id + "` | item | `ic2` | ic2-electric-items |"), "ids.md row of " + id);
		assertTrue(table().stream().anyMatch(row -> row.result().equals(id)), "no recipe row makes " + id);
	}

	/** The look names a body layer, and a leggings layer only when it has leggings; each layer's texture exists. */
	@ParameterizedTest
	@MethodSource("items")
	void wornPieceHasItsLook(String id, String english, String portuguese, String asset, boolean leggings) throws IOException {
		if (asset == null) {
			return;
		}
		JsonObject layers = read(ASSETS.resolve("equipment/" + asset + ".json")).getAsJsonObject("layers");
		assertEquals(leggings ? Set.of("humanoid", "humanoid_leggings") : Set.of("humanoid"), layers.keySet(), asset);
		for (String type : layers.keySet()) {
			JsonArray list = layers.getAsJsonArray(type);
			assertEquals(1, list.size(), asset + " " + type);
			assertEquals(NS + asset, list.get(0).getAsJsonObject().get("texture").getAsString(), asset + " " + type);
			assertTrue(Files.isRegularFile(TEXTURES.resolve("entity/equipment/" + type + "/" + asset + ".png")), asset + " " + type + " texture");
		}
	}

	private static List<String> rowsUnder(String heading) throws IOException {
		List<String> rows = new ArrayList<>();
		boolean inside = false;
		for (String line : Files.readAllLines(IDS)) {
			if (line.startsWith("#")) {
				inside = line.equals(heading);
			} else if (inside && line.startsWith("| `")) {
				rows.add(line);
			}
		}
		return rows;
	}

	@Test
	void theTableListsTheRecipes() throws IOException {
		assertEquals(25, table().size(), "rows of § Receitas");
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheDocSays(Row row) throws IOException {
		JsonObject json = read(RECIPES.resolve(row.file() + ".json"));
		String result = row.result();
		String type = ELECTRIC.contains(result) ? NS + "electric_shaped" : "minecraft:crafting_shaped";
		assertEquals(type, json.get("type").getAsString(), row.file());
		assertEquals(row.pattern(), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), row.file());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(row.key(), key, row.file());
		JsonObject output = json.getAsJsonObject("result");
		assertEquals(NS + result, output.get("id").getAsString(), row.file());
		JsonElement count = output.get("count");
		assertEquals(row.count(), count == null ? 1 : count.getAsInt(), row.file());
	}

	/** The quantum helmet of 1.95b, from the nano helmet and reinforced glass, carrying the charge. */
	@Test
	void quantumHelmetRecipeIsWritten() throws IOException {
		assertEquals("{\"type\":\"good-old-times:electric_shaped\",\"key\":{\"C\":\"good-old-times:advanced_circuit\","
				+ "\"G\":\"good-old-times:reinforced_glass\",\"I\":\"good-old-times:iridium_plate\",\"L\":\"good-old-times:lapotron_crystal\","
				+ "\"n\":\"good-old-times:nano_helmet\"},\"pattern\":[\" n \",\"ILI\",\"CGC\"],\"result\":{\"id\":\"good-old-times:quantum_helmet\"}}",
				read(RECIPES.resolve("quantum_helmet.json")).toString());
	}

	/** The iridium plate's shape with the industrial diamond is not written: one recipe only. */
	@Test
	void noIndustrialDiamondShape() {
		assertFalse(Files.exists(RECIPES.resolve("iridium_plate_alt.json")));
	}
}
