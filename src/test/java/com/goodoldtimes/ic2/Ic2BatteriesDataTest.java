package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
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
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the IndustrialCraft 2 batteries written by {@code runDatagen}, the lang files and the
 * docs as plain files: each battery has its model, texture, names and id row, and every recipe of
 * the § Receitas table of {@code industrialcraft-2-itens.md} is written as the table says. No game
 * class is loaded.
 */
class Ic2BatteriesDataTest {
	private static final Path DOC = Path.of("docs/modpack/industrialcraft-2-itens.md");
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	/** Results whose recipes carry the ingredients' charge. */
	private static final Set<String> ELECTRIC = Set.of("re_battery", "energy_crystal", "lapotron_crystal");

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("re_battery", "RE-Battery", "Bateria RE"),
				Arguments.of("energy_crystal", "Energy Crystal", "Cristal de Energia"),
				Arguments.of("lapotron_crystal", "Lapotron Crystal", "Cristal Lapotron"),
				Arguments.of("single_use_battery", "Single-Use Battery", "Bateria de Uso Único"));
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
	void batteryHasFlatModelTextureNamesAndRow(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		// A rechargeable battery picks its model by charge; the one of its id is the empty one.
		JsonObject plain = ELECTRIC.contains(id) ? model.getAsJsonObject("fallback") : model;
		assertEquals(NS + "item/" + id, plain.get("model").getAsString(), id);
		assertFlatModelAndTexture(id);
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
		assertTrue(rowsUnder("### IC2: itens elétricos").contains("| `" + NS + id + "` | item | `ic2` | ic2-electric-items |"), "ids.md row of " + id);
	}

	private static void assertFlatModelAndTexture(String name) throws IOException {
		JsonObject flat = read(ASSETS.resolve("models/item/" + name + ".json"));
		assertEquals("minecraft:item/generated", flat.get("parent").getAsString(), name);
		assertEquals(NS + "item/" + name, flat.getAsJsonObject("textures").get("layer0").getAsString(), name);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + name + ".png"));
	}

	/** Each rechargeable battery picks one of five models by its charge level, each with its own texture. */
	@ParameterizedTest
	@ValueSource(strings = {"re_battery", "energy_crystal", "lapotron_crystal"})
	void storesShowFiveChargeLevels(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals("minecraft:range_dispatch", model.get("type").getAsString(), id);
		assertEquals(NS + "battery_charge", model.get("property").getAsString(), id);
		assertFalse(model.has("scale"), "the thresholds of " + id + " are the levels themselves");
		Map<Float, String> models = new TreeMap<>();
		models.put(0.0F, model.getAsJsonObject("fallback").get("model").getAsString());
		for (JsonElement entry : model.getAsJsonArray("entries")) {
			JsonObject level = entry.getAsJsonObject();
			models.put(level.get("threshold").getAsFloat(), level.getAsJsonObject("model").get("model").getAsString());
		}
		String item = NS + "item/" + id;
		assertEquals(Map.of(0.0F, item, 1.0F, item + "_1", 2.0F, item + "_2", 3.0F, item + "_3", 4.0F, item + "_4"), models, id);
		Set<String> pictures = new HashSet<>();
		for (String name : models.values()) {
			String path = name.substring((NS + "item/").length());
			assertFlatModelAndTexture(path);
			pictures.add(Arrays.toString(Files.readAllBytes(TEXTURES.resolve("item/" + path + ".png"))));
		}
		assertEquals(5, pictures.size(), "different pictures of " + id);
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
	void theTableListsTheSevenRecipes() throws IOException {
		assertEquals(7, table().size(), "rows of § Receitas");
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

	/** The energy crystal's shape with the industrial diamond is not written: one recipe only. */
	@Test
	void noIndustrialDiamondShape() {
		assertFalse(Files.exists(RECIPES.resolve("energy_crystal_alt.json")));
	}
}
