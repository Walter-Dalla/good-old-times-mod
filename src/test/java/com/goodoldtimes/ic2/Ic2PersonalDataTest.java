package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the personal area data written by {@code runDatagen} and the lang files as plain JSON:
 * the safe's recipe, drop, block state and model, the two coin recipes, and the names and the
 * safe's two messages in both languages ({@code docs/modpack/industrialcraft-2-pessoais.md}). No
 * game class is loaded.
 */
class Ic2PersonalDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";
	private static final String SAFE = "personal_safe";
	private static final String MESSAGE = "message.good-old-times.personal_safe_";

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static String text(String key, String lang) throws IOException {
		JsonElement value = read(LANG.resolve(lang + ".json")).get(key);
		return value == null ? null : value.getAsString();
	}

	private static Map<String, String> keys(JsonObject recipe) {
		JsonObject key = recipe.getAsJsonObject("key");
		return key.keySet().stream().collect(Collectors.toMap(k -> k, k -> key.get(k).getAsString()));
	}

	private static List<String> pattern(JsonObject recipe) {
		return recipe.getAsJsonArray("pattern").asList().stream().map(JsonElement::getAsString).toList();
	}

	private static int count(JsonObject recipe) {
		JsonObject result = recipe.getAsJsonObject("result");
		return result.has("count") ? result.get("count").getAsInt() : 1;
	}

	@Test
	void safeRecipeIsACircuitOverACasingOverAChest() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + SAFE + ".json"));
		assertEquals(List.of("c", "M", "C"), pattern(recipe));
		assertEquals(Map.of(
				"c", NS + "electronic_circuit",
				"M", NS + "machine_block",
				"C", "minecraft:chest"), keys(recipe));
		assertEquals(NS + SAFE, recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(recipe));
	}

	@Test
	void fourRefinedIronIngotsMakeSixteenCoins() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/coin.json"));
		assertEquals(List.of("II", "II"), pattern(recipe));
		assertEquals(Map.of("I", "#c:ingots/refined_iron"), keys(recipe));
		assertEquals(NS + "coin", recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals(16, count(recipe));
	}

	@Test
	void nineCoinsMakeOneRefinedIronIngot() throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/refined_iron_ingot_from_coin.json"));
		assertEquals(List.of("III", "III", "III"), pattern(recipe));
		assertEquals(Map.of("I", NS + "coin"), keys(recipe));
		assertEquals(NS + "refined_iron_ingot", recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(recipe));
	}

	@Test
	void safeDropsItself() throws IOException {
		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + SAFE + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + SAFE, entries.get(0).getAsJsonObject().get("name").getAsString());
	}

	@Test
	void safeTurnsItsFrontToTheFourFacings() throws IOException {
		JsonObject variants = read(ASSETS.resolve("blockstates/" + SAFE + ".json")).getAsJsonObject("variants");
		assertEquals(4, variants.size(), "variants " + variants.keySet());
		for (String facing : List.of("north", "east", "south", "west")) {
			JsonObject variant = variants.getAsJsonObject("facing=" + facing);
			assertEquals(NS + "block/" + SAFE, variant.get("model").getAsString(), facing);
		}
		JsonObject model = read(ASSETS.resolve("models/block/" + SAFE + ".json"));
		assertEquals("minecraft:block/orientable", model.get("parent").getAsString());
		JsonObject textures = model.getAsJsonObject("textures");
		for (String face : List.of("front", "side", "top")) {
			assertEquals(NS + "block/" + SAFE + "_" + face, textures.get(face).getAsString(), face);
		}
		assertEquals(NS + "block/" + SAFE,
				read(ASSETS.resolve("items/" + SAFE + ".json")).getAsJsonObject("model").get("model").getAsString());
		assertEquals(NS + "item/coin",
				read(ASSETS.resolve("items/coin.json")).getAsJsonObject("model").get("model").getAsString());
	}

	@Test
	void namesInBothLanguages() throws IOException {
		assertEquals("Personal Safe", text("block.good-old-times." + SAFE, "en_us"));
		assertEquals("Cofre pessoal", text("block.good-old-times." + SAFE, "pt_br"));
		assertEquals("Industrial Credit", text("item.good-old-times.coin", "en_us"));
		assertEquals("Crédito industrial", text("item.good-old-times.coin", "pt_br"));
	}

	@Test
	void safeMessagesInEnglishAreTheLinesOf195b() throws IOException {
		assertEquals("This safe is owned by %s", text(MESSAGE + "owned", "en_us"));
		assertEquals("Can't wrench non-empty safe", text(MESSAGE + "not_empty", "en_us"));
		assertEquals("Este cofre pertence a %s", text(MESSAGE + "owned", "pt_br"));
		assertEquals("Não dá para retirar com a chave um cofre que não está vazio", text(MESSAGE + "not_empty", "pt_br"));
	}

	/**
	 * The trade-o-mat: three redstone over chest, casing and chest; it drops itself; an orientable
	 * cube turned to the four facings, its item the block model; its name and the texts of its two
	 * screens in both languages.
	 */
	@Test
	void tradeOMatRecipeLootAndModelsAreWritten() throws IOException {
		String machine = "trade_o_mat";
		JsonObject recipe = read(DATA.resolve("recipe/" + machine + ".json"));
		assertEquals(List.of("RRR", "CMC"), pattern(recipe));
		assertEquals(Map.of(
				"R", "minecraft:redstone",
				"C", "minecraft:chest",
				"M", NS + "machine_block"), keys(recipe));
		assertEquals(NS + machine, recipe.getAsJsonObject("result").get("id").getAsString());
		assertEquals(1, count(recipe));

		JsonArray pools = read(DATA.resolve("loot_table/blocks/" + machine + ".json")).getAsJsonArray("pools");
		assertEquals(1, pools.size());
		JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
		assertEquals(1, entries.size());
		assertEquals(NS + machine, entries.get(0).getAsJsonObject().get("name").getAsString());

		JsonObject variants = read(ASSETS.resolve("blockstates/" + machine + ".json")).getAsJsonObject("variants");
		assertEquals(4, variants.size(), "variants " + variants.keySet());
		for (String facing : List.of("north", "east", "south", "west")) {
			assertEquals(NS + "block/" + machine, variants.getAsJsonObject("facing=" + facing).get("model").getAsString(), facing);
		}
		JsonObject model = read(ASSETS.resolve("models/block/" + machine + ".json"));
		assertEquals("minecraft:block/orientable", model.get("parent").getAsString());
		JsonObject textures = model.getAsJsonObject("textures");
		for (String face : List.of("front", "side", "top")) {
			assertEquals(NS + "block/" + machine + "_" + face, textures.get(face).getAsString(), face);
		}
		assertEquals(NS + "block/" + machine,
				read(ASSETS.resolve("items/" + machine + ".json")).getAsJsonObject("model").get("model").getAsString());

		assertEquals("Trade-O-Mat", text("block.good-old-times." + machine, "en_us"));
		assertEquals("Máquina de troca", text("block.good-old-times." + machine, "pt_br"));
		String screen = "container.good-old-times." + machine + ".";
		assertEquals(List.of("Performed", "Trades:", "Want:", "Offer:", "Stock:"),
				List.of(text(screen + "performed", "en_us"), text(screen + "trades", "en_us"), text(screen + "want", "en_us"),
						text(screen + "offer", "en_us"), text(screen + "stock", "en_us")));
		assertEquals(List.of("Trocas", "feitas:", "Quero:", "Dou:", "Estoque:"),
				List.of(text(screen + "performed", "pt_br"), text(screen + "trades", "pt_br"), text(screen + "want", "pt_br"),
						text(screen + "offer", "pt_br"), text(screen + "stock", "pt_br")));
	}
}
