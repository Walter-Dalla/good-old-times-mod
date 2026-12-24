package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of RedPower saws written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerSawsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final Path DATA = Path.of("src/main/generated/data/good-old-times");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.iron_handsaw", "Iron Handsaw", "Serra de Ferro"),
				Arguments.of("item.good-old-times.ruby_handsaw", "Ruby Handsaw", "Serra de Rubi"),
				Arguments.of("item.good-old-times.emerald_handsaw", "Emerald Handsaw", "Serra de Esmeralda"),
				Arguments.of("item.good-old-times.sapphire_handsaw", "Sapphire Handsaw", "Serra de Safira"),
				Arguments.of("item.good-old-times.diamond_handsaw", "Diamond Handsaw", "Serra de Diamante"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Id, folder of its model, texture slot, parent. */
	static Stream<Arguments> models() {
		return Stream.of(
				Arguments.of("iron_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("ruby_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("emerald_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("sapphire_handsaw", "item", "layer0", "minecraft:item/handheld_rod"),
				Arguments.of("diamond_handsaw", "item", "layer0", "minecraft:item/handheld_rod"));
	}

	@ParameterizedTest
	@MethodSource("models")
	void modelShowsItsOwnTexture(String id, String folder, String slot, String parent) throws IOException {
		String path = NS + folder + "/" + id;
		JsonObject model = read(ASSETS.resolve("models/" + folder + "/" + id + ".json"));
		assertEquals(parent, model.get("parent").getAsString(), id);
		assertEquals(path, model.getAsJsonObject("textures").get(slot).getAsString(), id);
		assertEquals(path, read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model").get("model").getAsString(), id);
	}

	/** Id, last row of the pattern, sign of the edge, what the edge is made of. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("iron_handsaw", " II", "I", "minecraft:iron_ingot"),
				Arguments.of("ruby_handsaw", " GG", "G", "#c:gems/ruby"),
				Arguments.of("emerald_handsaw", " GG", "G", "#c:gems/emerald"),
				Arguments.of("sapphire_handsaw", " GG", "G", "#c:gems/sapphire"),
				Arguments.of("diamond_handsaw", " DD", "D", "minecraft:diamond"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void sticksOverIronWithTheEdgeAtTheTip(String id, String lastRow, String sign, String edge) throws IOException {
		JsonObject recipe = read(DATA.resolve("recipe/" + id + ".json"));
		assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
		List<String> pattern = new ArrayList<>();
		recipe.getAsJsonArray("pattern").forEach(row -> pattern.add(row.getAsString()));
		assertEquals(List.of("WWW", " II", lastRow), pattern);
		Map<String, String> key = Map.of("W", "minecraft:stick", "I", "minecraft:iron_ingot");
		assertEquals(sign.equals("I") ? 2 : 3, recipe.getAsJsonObject("key").size());
		for (Map.Entry<String, String> entry : key.entrySet()) {
			assertEquals(entry.getValue(), recipe.getAsJsonObject("key").get(entry.getKey()).getAsString());
		}
		assertEquals(edge, recipe.getAsJsonObject("key").get(sign).getAsString());
		assertEquals(NS + id, recipe.getAsJsonObject("result").get("id").getAsString());
	}

	@Test
	void theAdvancementHangsFromTheRootAndIsEarnedByHavingTheDiamondSaw() throws IOException {
		String saw = NS + "diamond_handsaw";
		JsonObject advancement = read(DATA.resolve("advancement/redpower/saw.json"));
		assertEquals(NS + "redpower/root", advancement.get("parent").getAsString());
		read(DATA.resolve("advancement/redpower/root.json"));
		JsonObject display = advancement.getAsJsonObject("display");
		assertEquals(saw, display.getAsJsonObject("icon").get("id").getAsString());
		assertEquals(1, advancement.getAsJsonObject("criteria").size());
		JsonObject has = advancement.getAsJsonObject("criteria").getAsJsonObject("has");
		assertEquals("minecraft:inventory_changed", has.get("trigger").getAsString());
		assertEquals(saw, has.getAsJsonObject("conditions").getAsJsonArray("items").get(0).getAsJsonObject().get("items").getAsString());
		assertText(display, "title", "A Finer Cut", "Um Corte Mais Fino");
		assertText(display, "description", "Make a diamond handsaw", "Faça uma serra de diamante");
	}

	private static void assertText(JsonObject display, String part, String english, String portuguese) throws IOException {
		String key = "advancements.good-old-times.redpower.saw." + part;
		assertEquals(key, display.getAsJsonObject(part).get("translate").getAsString());
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString());
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString());
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
