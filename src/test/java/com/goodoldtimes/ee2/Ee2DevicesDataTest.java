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

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Equivalent Exchange 2 devices written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class Ee2DevicesDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.body_stone", "Body Stone", "Pedra do Corpo"),
				Arguments.of("item.good-old-times.soul_stone", "Soul Stone", "Pedra da Alma"),
				Arguments.of("item.good-old-times.life_stone", "Life Stone", "Pedra da Vida"),
				Arguments.of("item.good-old-times.mind_stone", "Mind Stone", "Pedra da Mente"),
				Arguments.of("item.good-old-times.watch_of_flowing_time", "Watch of Flowing Time", "Relógio do Tempo Fluente"),
				Arguments.of("item.good-old-times.mercurial_eye", "Mercurial Eye", "Olho Mercurial"),
				Arguments.of("item.good-old-times.low_divining_rod", "Low Divining Rod", "Vara de Adivinhação Baixa"),
				Arguments.of("item.good-old-times.medium_divining_rod", "Medium Divining Rod", "Vara de Adivinhação Média"),
				Arguments.of("item.good-old-times.high_divining_rod", "High Divining Rod", "Vara de Adivinhação Alta"));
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
				Arguments.of("mercurial_eye", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("low_divining_rod", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("medium_divining_rod", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("high_divining_rod", "item", "layer0", "minecraft:item/generated"));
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
	@ValueSource(strings = {"body_stone", "soul_stone", "life_stone", "mind_stone", "watch_of_flowing_time"})
	void theSecondTextureShowsWhileTheItemIsActive(String id) throws IOException {
		JsonObject model = read(ASSETS.resolve("items/" + id + ".json")).getAsJsonObject("model");
		assertEquals("minecraft:component", model.get("property").getAsString());
		assertEquals("good-old-times:ee2_active", model.get("component").getAsString());
		JsonObject on = model.getAsJsonArray("cases").get(0).getAsJsonObject();
		assertTrue(on.get("when").getAsBoolean());
		assertFlat(id + "_active", on.getAsJsonObject("model"));
		assertFlat(id, model.getAsJsonObject("fallback"));
	}

	private static void assertFlat(String texture, JsonObject shown) throws IOException {
		assertEquals(NS + "item/" + texture, shown.get("model").getAsString());
		assertEquals(NS + "item/" + texture, read(ASSETS.resolve("models/item/" + texture + ".json"))
				.getAsJsonObject("textures").get("layer0").getAsString());
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("body_stone", "{\"result\": {\"id\": \"good-old-times:body_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"DXD\", \"LLL\"], \"key\": {\"L\": \"minecraft:sugar\", \"D\": \"good-old-times:red_matter\", \"X\": \"minecraft:lapis_lazuli\"}}"),
				Arguments.of("soul_stone", "{\"result\": {\"id\": \"good-old-times:soul_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"DXD\", \"LLL\"], \"key\": {\"L\": \"minecraft:glowstone_dust\", \"D\": \"good-old-times:red_matter\", \"X\": \"minecraft:lapis_lazuli\"}}"),
				Arguments.of("life_stone", "{\"result\": {\"id\": \"good-old-times:life_stone\"}, \"type\": \"minecraft:crafting_shapeless\", \"ingredients\": [\"good-old-times:body_stone\", \"good-old-times:soul_stone\"]}"),
				Arguments.of("mind_stone", "{\"result\": {\"id\": \"good-old-times:mind_stone\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"DXD\", \"LLL\"], \"key\": {\"L\": \"minecraft:book\", \"D\": \"good-old-times:red_matter\", \"X\": \"minecraft:lapis_lazuli\"}}"),
				Arguments.of("watch_of_flowing_time", "{\"result\": {\"id\": \"good-old-times:watch_of_flowing_time\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DOD\", \"GCG\", \"DOD\"], \"key\": {\"D\": \"good-old-times:dark_matter\", \"O\": \"minecraft:obsidian\", \"G\": \"minecraft:glowstone\", \"C\": \"minecraft:clock\"}}"),
				Arguments.of("watch_of_flowing_time_turned", "{\"result\": {\"id\": \"good-old-times:watch_of_flowing_time\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"DGD\", \"OCO\", \"DGD\"], \"key\": {\"D\": \"good-old-times:dark_matter\", \"O\": \"minecraft:obsidian\", \"G\": \"minecraft:glowstone\", \"C\": \"minecraft:clock\"}}"),
				Arguments.of("mercurial_eye", "{\"result\": {\"id\": \"good-old-times:mercurial_eye\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"OBO\", \"BRB\", \"BDB\"], \"key\": {\"O\": \"minecraft:obsidian\", \"B\": \"minecraft:bricks\", \"R\": \"good-old-times:red_matter\", \"D\": \"minecraft:diamond\"}}"),
				Arguments.of("low_divining_rod", "{\"result\": {\"id\": \"good-old-times:low_divining_rod\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"LSL\", \"LLL\"], \"key\": {\"L\": \"good-old-times:low_covalence_dust\", \"S\": \"minecraft:stick\"}}"),
				Arguments.of("medium_divining_rod", "{\"result\": {\"id\": \"good-old-times:medium_divining_rod\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"LSL\", \"LLL\"], \"key\": {\"L\": \"good-old-times:medium_covalence_dust\", \"S\": \"good-old-times:low_divining_rod\"}}"),
				Arguments.of("high_divining_rod", "{\"result\": {\"id\": \"good-old-times:high_divining_rod\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"LLL\", \"LSL\", \"LLL\"], \"key\": {\"L\": \"good-old-times:high_covalence_dust\", \"S\": \"good-old-times:medium_divining_rod\"}}"));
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
