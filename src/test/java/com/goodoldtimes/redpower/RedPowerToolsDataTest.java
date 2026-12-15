package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower's tools written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerToolsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Gem id, English name, Portuguese name. */
	private static final List<List<String>> GEMS = List.of(
			List.of("ruby", "Ruby", "Rubi"), List.of("emerald", "Emerald", "Esmeralda"), List.of("sapphire", "Sapphire", "Safira"));

	/** Sickle id, its material, English name, Portuguese name. */
	private static final List<List<String>> SICKLES = List.of(
			List.of("wooden_sickle", "#minecraft:planks", "Wooden Sickle", "Foice de Madeira"),
			List.of("stone_sickle", "#minecraft:stone_tool_materials", "Stone Sickle", "Foice de Pedra"),
			List.of("iron_sickle", "#c:ingots/iron", "Iron Sickle", "Foice de Ferro"),
			List.of("golden_sickle", "#c:ingots/gold", "Golden Sickle", "Foice de Ouro"),
			List.of("diamond_sickle", "#c:gems/diamond", "Diamond Sickle", "Foice de Diamante"),
			List.of("ruby_sickle", "#c:gems/ruby", "Ruby Sickle", "Foice de Rubi"),
			List.of("emerald_sickle", "#c:gems/emerald", "Emerald Sickle", "Foice de Esmeralda"),
			List.of("sapphire_sickle", "#c:gems/sapphire", "Sapphire Sickle", "Foice de Safira"));

	/** Tool id, what it is made of, its pattern ({@code M} the material, {@code S} a stick). */
	static Stream<Arguments> recipes() {
		List<Arguments> recipes = new ArrayList<>();
		for (List<String> gem : GEMS) {
			String id = gem.get(0);
			String tag = "#c:gems/" + id;
			recipes.add(Arguments.of(id + "_pickaxe", tag, List.of("MMM", " S ", " S ")));
			recipes.add(Arguments.of(id + "_axe", tag, List.of("MM", "MS", " S")));
			recipes.add(Arguments.of(id + "_shovel", tag, List.of("M", "S", "S")));
			recipes.add(Arguments.of(id + "_sword", tag, List.of("M", "M", "S")));
			recipes.add(Arguments.of(id + "_hoe", tag, List.of("MM", " S", " S")));
		}
		SICKLES.forEach(sickle -> recipes.add(Arguments.of(sickle.get(0), sickle.get(1), List.of(" M ", "  M", "SM "))));
		recipes.add(Arguments.of("athame", "#c:ingots/silver", List.of("M", "S")));
		return recipes.stream();
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeHasItsPatternAndMakesOne(String id, String material, List<String> pattern) throws IOException {
		JsonObject recipe = read(DATA.resolve("good-old-times/recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), id);
		assertEquals(pattern, strings(recipe.getAsJsonArray("pattern")), id);
		JsonObject key = recipe.getAsJsonObject("key");
		assertEquals(2, key.size(), id);
		assertEquals(material, key.get("M").getAsString(), id);
		assertEquals("minecraft:stick", key.get("S").getAsString(), id);
		JsonObject made = recipe.getAsJsonObject("result");
		assertEquals(NS + id, made.get("id").getAsString(), id);
		assertEquals(1, made.has("count") ? made.get("count").getAsInt() : 1, id);
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void toolIsHeldLikeTheGamesWithItsTexture(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("models/item/" + id + ".json"));
		assertEquals("minecraft:item/handheld", model.get("parent").getAsString(), id);
		assertEquals(NS + "item/" + id, model.getAsJsonObject("textures").get("layer0").getAsString(), id);
	}

	/** Item tag of the game, the id it must list. */
	static Stream<Arguments> tags() {
		return Stream.concat(Stream.of(Arguments.of("swords", "athame")),
				GEMS.stream().map(gem -> gem.get(0)).flatMap(gem -> Stream.of("pickaxe", "axe", "shovel", "sword", "hoe")
						.map(tool -> Arguments.of(tool + "s", gem + "_" + tool))));
	}

	@ParameterizedTest
	@MethodSource("tags")
	void tagListsTheTool(String tag, String id) throws IOException {
		List<String> values = strings(read(DATA.resolve("minecraft/tags/item/" + tag + ".json")).getAsJsonArray("values"));
		assertTrue(values.contains(NS + id), tag + " " + values);
	}

	@Test
	void disjunctionHasItsCostsAndHurtsOnlyTheCreaturesOfTheEnd() throws IOException {
		JsonObject disjunction = read(DATA.resolve("good-old-times/enchantment/disjunction.json"));
		assertEquals("enchantment.good-old-times.disjunction", disjunction.getAsJsonObject("description").get("translate").getAsString());
		assertEquals("#minecraft:swords", disjunction.get("supported_items").getAsString());
		assertEquals("#minecraft:exclusive_set/damage", disjunction.get("exclusive_set").getAsString());
		assertEquals(List.of("mainhand"), strings(disjunction.getAsJsonArray("slots")));
		assertEquals(10, disjunction.get("weight").getAsInt());
		assertEquals(5, disjunction.get("max_level").getAsInt());
		assertEquals(2, disjunction.get("anvil_cost").getAsInt());
		assertPerLevel(13, 8, disjunction.getAsJsonObject("min_cost"));
		assertPerLevel(33, 8, disjunction.getAsJsonObject("max_cost"));

		JsonObject effects = disjunction.getAsJsonObject("effects");
		assertEquals(Set.of("minecraft:damage"), effects.keySet());
		JsonArray damage = effects.getAsJsonArray("minecraft:damage");
		assertEquals(1, damage.size());
		JsonObject effect = damage.get(0).getAsJsonObject().getAsJsonObject("effect");
		assertEquals("minecraft:add", effect.get("type").getAsString());
		assertPerLevel(6, 6, effect.getAsJsonObject("value"));
		JsonObject requirements = damage.get(0).getAsJsonObject().getAsJsonObject("requirements");
		assertEquals("this", requirements.get("entity").getAsString());
		assertEquals(List.of("minecraft:enderman", "minecraft:ender_dragon"),
				strings(requirements.getAsJsonObject("predicate").getAsJsonArray("minecraft:entity_type")));
	}

	private static void assertPerLevel(int first, int more, JsonObject value) {
		assertEquals(first, value.get("base").getAsInt());
		assertEquals(more, value.get("per_level_above_first").getAsInt());
	}

	@ParameterizedTest
	@ValueSource(strings = {"exclusive_set/damage", "non_treasure", "in_enchanting_table"})
	void enchantmentTagAddsDisjunctionToTheGames(String tag) throws IOException {
		JsonObject file = read(DATA.resolve("minecraft/tags/enchantment/" + tag + ".json"));
		assertEquals(List.of(NS + "disjunction"), strings(file.getAsJsonArray("values")), tag);
		assertFalse(file.has("replace") && file.get("replace").getAsBoolean(), tag);
	}

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		List<Arguments> names = new ArrayList<>();
		for (List<String> gem : GEMS) {
			for (List<String> tool : List.of(List.of("pickaxe", "Pickaxe", "Picareta"), List.of("axe", "Axe", "Machado"),
					List.of("shovel", "Shovel", "Pá"), List.of("sword", "Sword", "Espada"), List.of("hoe", "Hoe", "Enxada"))) {
				names.add(Arguments.of("item.good-old-times." + gem.get(0) + "_" + tool.get(0), gem.get(1) + " " + tool.get(1),
						tool.get(2) + " de " + gem.get(2)));
			}
		}
		SICKLES.forEach(sickle -> names.add(Arguments.of("item.good-old-times." + sickle.get(0), sickle.get(2), sickle.get(3))));
		names.add(Arguments.of("item.good-old-times.athame", "Athame", "Athame"));
		names.add(Arguments.of("enchantment.good-old-times.disjunction", "Disjunction", "Disjunção"));
		return names.stream();
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	private static List<String> strings(JsonArray values) {
		return values.asList().stream().map(JsonElement::getAsString).toList();
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
