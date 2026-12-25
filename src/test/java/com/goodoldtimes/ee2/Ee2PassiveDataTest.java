package com.goodoldtimes.ee2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Equivalent Exchange 2 passive items written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2PassiveDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.talisman_of_repair", "Talisman of Repair", "Talismã de Reparo"),
				Arguments.of("item.good-old-times.gem_of_eternal_density", "Gem of Eternal Density", "Gema da Densidade Eterna"),
				Arguments.of("item.good-old-times.black_hole_band", "Black Hole Band", "Anel do Buraco Negro"),
				Arguments.of("item.good-old-times.void_ring", "Void Ring", "Anel do Vácuo"));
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
				Arguments.of("talisman_of_repair", "item", "layer0", "minecraft:item/generated"));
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

	@ParameterizedTest
	@ValueSource(strings = {"gem_of_eternal_density", "black_hole_band", "void_ring"})
	void theSecondTextureShowsWhileTheItemIsActive(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals("minecraft:select", model.get("type").getAsString());
		assertEquals("minecraft:component", model.get("property").getAsString());
		assertEquals("good-old-times:ee2_active", model.get("component").getAsString());
		JsonArray cases = model.getAsJsonArray("cases");
		assertEquals(1, cases.size());
		JsonObject on = cases.get(0).getAsJsonObject();
		assertTrue(on.get("when").getAsBoolean());
		assertFlat(id + "_active", on.getAsJsonObject("model"));
		assertFlat(id, model.getAsJsonObject("fallback"));
	}

	private static void assertFlat(String texture, JsonObject shown) throws IOException {
		assertEquals(NS + "item/" + texture, shown.get("model").getAsString());
		assertEquals(NS + "item/" + texture, read(ASSETS.resolve("models/item/" + texture + ".json"))
				.getAsJsonObject("textures").get("layer0").getAsString());
		assertTrue(Files.isRegularFile(Path.of("src/main/resources/assets/good-old-times/textures/item/" + texture + ".png")), texture);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("talisman_of_repair", "{\"result\": {\"id\": \"good-old-times:talisman_of_repair\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LMH\", \"SPS\", \"HML\"], \"key\": {\"L\": \"good-old-times:low_covalence_dust\", \"M\": \"good-old-times:medium_covalence_dust\", \"H\": \"good-old-times:high_covalence_dust\", \"S\": \"minecraft:string\", \"P\": \"minecraft:paper\"}}"),
				Arguments.of("talisman_of_repair_mirrored", "{\"result\": {\"id\": \"good-old-times:talisman_of_repair\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"HML\", \"SPS\", \"LMH\"], \"key\": {\"L\": \"good-old-times:low_covalence_dust\", \"M\": \"good-old-times:medium_covalence_dust\", \"H\": \"good-old-times:high_covalence_dust\", \"S\": \"minecraft:string\", \"P\": \"minecraft:paper\"}}"),
				Arguments.of("gem_of_eternal_density", "{\"result\": {\"id\": \"good-old-times:gem_of_eternal_density\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DOD\", \"MDM\", \"DOD\"], \"key\": {\"D\": \"minecraft:diamond\", \"O\": \"minecraft:obsidian\", \"M\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("gem_of_eternal_density_turned", "{\"result\": {\"id\": \"good-old-times:gem_of_eternal_density\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DMD\", \"ODO\", \"DMD\"], \"key\": {\"D\": \"minecraft:diamond\", \"O\": \"minecraft:obsidian\", \"M\": \"good-old-times:dark_matter\"}}"),
				Arguments.of("black_hole_band", "{\"result\": {\"id\": \"good-old-times:black_hole_band\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"SSS\", \"MBM\", \"SSS\"], \"key\": {\"S\": \"minecraft:string\", \"M\": \"good-old-times:dark_matter\", \"B\": \"good-old-times:iron_band\"}}"),
				Arguments.of("void_ring", "{\"result\": {\"id\": \"good-old-times:void_ring\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [{\"fabric:type\": \"fabric:difference\", \"base\": \"good-old-times:black_hole_band\", \"subtracted\": {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:black_hole_band\", \"components\": {\"good-old-times:ee2_active\": true}}}, {\"fabric:type\": \"fabric:difference\", \"base\": \"good-old-times:gem_of_eternal_density\", \"subtracted\": {\"fabric:type\": \"fabric:components\", \"base\": \"good-old-times:gem_of_eternal_density\", \"components\": {\"good-old-times:ee2_active\": true}}}, \"good-old-times:red_matter\", \"good-old-times:red_matter\"]}"));
	}

	@ParameterizedTest
	@MethodSource("recipes")
	void recipeIsTheOneOfTheTable(String id, String json) throws IOException {
		assertEquals(JsonParser.parseString(json), read(DATA.resolve("good-old-times/recipe/" + id + ".json")), id);
	}

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
