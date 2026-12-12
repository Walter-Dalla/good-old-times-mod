package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the IndustrialCraft 2 tools written by {@code runDatagen}, the lang files and the docs as
 * plain files: each tool has its held model, texture, names, id row and recipe, every recipe of
 * the § Receitas grid table of {@code industrialcraft-2-ferramentas.md} is written as the table
 * says, and each bronze tool is in the game's tag of its type. No game class is loaded.
 */
class Ic2ToolsDataTest {
	private static final Path DOC = Path.of("docs/modpack/industrialcraft-2-ferramentas.md");
	private static final Path IDS = Path.of("docs/modpack/ids.md");
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final Path ITEM_TAGS = Path.of("src/main/generated/data/minecraft/tags/item");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final String NS = "good-old-times:";
	/** Results whose recipes carry the ingredients' charge. */
	private static final Set<String> ELECTRIC = Set.of("mining_drill", "diamond_drill", "chainsaw", "electric_hoe", "electric_treetap",
			"nano_saber", "od_scanner", "ov_scanner", "electric_wrench");

	/** Id, English name, Portuguese name. */
	static Stream<Arguments> items() {
		return Stream.of(
				Arguments.of("mining_drill", "Mining Drill", "Furadeira"),
				Arguments.of("diamond_drill", "Diamond Drill", "Furadeira de Diamante"),
				Arguments.of("chainsaw", "Chainsaw", "Motosserra"),
				Arguments.of("electric_hoe", "Electric Hoe", "Enxada Elétrica"),
				Arguments.of("electric_treetap", "Electric Treetap", "Torneira de Seiva Elétrica"),
				Arguments.of("bronze_pickaxe", "Bronze Pickaxe", "Picareta de Bronze"),
				Arguments.of("bronze_axe", "Bronze Axe", "Machado de Bronze"),
				Arguments.of("bronze_shovel", "Bronze Shovel", "Pá de Bronze"),
				Arguments.of("bronze_sword", "Bronze Sword", "Espada de Bronze"),
				Arguments.of("bronze_hoe", "Bronze Hoe", "Enxada de Bronze"));
	}

	/** Bronze tool and the game's item tag of its type. */
	static Stream<Arguments> bronzeTags() {
		return Stream.of(
				Arguments.of("bronze_pickaxe", "pickaxes"),
				Arguments.of("bronze_axe", "axes"),
				Arguments.of("bronze_shovel", "shovels"),
				Arguments.of("bronze_sword", "swords"),
				Arguments.of("bronze_hoe", "hoes"));
	}

	/** One row of the doc's grid table: file, grid rows, key (symbol, ingredient), result id and count. */
	record Row(String file, List<String> pattern, Map<String, String> key, String result, int count) {
		@Override
		public String toString() {
			return file;
		}
	}

	private static final Pattern CODE = Pattern.compile("`([^`]*)`");
	private static final Pattern LEGEND = Pattern.compile("(\\S) `([^`]+)`");

	/** The rows of the four-column table of § Receitas; a legend "idem" repeats the row above. */
	static List<Row> table() throws IOException {
		List<Row> rows = new ArrayList<>();
		boolean inside = false;
		Map<String, String> previous = Map.of();
		for (String line : Files.readAllLines(DOC)) {
			if (line.startsWith("## ")) {
				inside = line.equals("## Receitas");
				continue;
			}
			String[] cells = line.split("\\|");
			if (!inside || !line.startsWith("| `") || cells.length < 5) {
				continue;
			}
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
	void toolHasHeldModelTextureNamesRowAndRecipe(String id, String english, String portuguese) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals(NS + "item/" + id, model.get("model").getAsString(), id);
		JsonObject held = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/handheld", held.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, held.getAsJsonObject("textures").get("layer0").getAsString(), id);
		Ic2DustsDataTest.assertSixteenSquare(TEXTURES.resolve("item/" + id + ".png"));
		assertEquals(english, name("item.good-old-times." + id, "en_us"), "en_us " + id);
		assertEquals(portuguese, name("item.good-old-times." + id, "pt_br"), "pt_br " + id);
		assertTrue(rowsUnder("### IC2: ferramentas").contains("| `" + NS + id + "` | item | `ic2` | ic2-electric-items |"), "ids.md row of " + id);
		assertTrue(table().stream().anyMatch(row -> row.result().equals(id)), "no recipe row for " + id);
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

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheDocSays(Row row) throws IOException {
		JsonObject json = read(RECIPES.resolve(row.file() + ".json"));
		String type = ELECTRIC.contains(row.result()) ? NS + "electric_shaped" : "minecraft:crafting_shaped";
		assertEquals(type, json.get("type").getAsString(), row.file());
		assertEquals(row.pattern(), json.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList(), row.file());
		Map<String, String> key = new TreeMap<>();
		json.getAsJsonObject("key").entrySet().forEach(entry -> key.put(entry.getKey(), entry.getValue().getAsString()));
		assertEquals(row.key(), key, row.file());
		JsonObject output = json.getAsJsonObject("result");
		assertEquals(NS + row.result(), output.get("id").getAsString(), row.file());
		JsonElement count = output.get("count");
		assertEquals(row.count(), count == null ? 1 : count.getAsInt(), row.file());
	}

	@ParameterizedTest
	@MethodSource("bronzeTags")
	void bronzeToolIsInTheTagOfItsType(String id, String tag) throws IOException {
		List<String> values = read(ITEM_TAGS.resolve(tag + ".json")).getAsJsonArray("values").asList().stream()
				.map(JsonElement::getAsString).toList();
		assertTrue(values.contains(NS + id), "minecraft:" + tag + " lacks " + id + ": " + values);
	}
}
