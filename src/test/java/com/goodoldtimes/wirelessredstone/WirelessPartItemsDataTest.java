package com.goodoldtimes.wirelessredstone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Reads the data of Wireless Redstone parts written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class WirelessPartItemsDataTest {
	private static final Path DATA = Path.of("src/main/generated/data");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.wireless_transmitter", "Wireless Transmitter", "Transmissor Sem Fio"),
				Arguments.of("item.good-old-times.wireless_receiver", "Wireless Receiver", "Receptor Sem Fio"),
				Arguments.of("item.good-old-times.wireless_jammer", "Wireless Jammer", "Bloqueador Sem Fio"));
	}

	@ParameterizedTest
	@MethodSource("names")
	void bothLanguagesHaveTheName(String key, String english, String portuguese) throws IOException {
		assertEquals(english, read(LANG.resolve("en_us.json")).get(key).getAsString(), key);
		assertEquals(portuguese, read(LANG.resolve("pt_br.json")).get(key).getAsString(), key);
	}

	/** Recipe id, the whole file. */
	static Stream<Arguments> recipes() {
		return Stream.of(
				Arguments.of("wireless_transmitter", "{\"result\": {\"id\": \"good-old-times:wireless_transmitter\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"t  \", \"s  \", \"fww\"], \"key\": {\"t\": \"good-old-times:wireless_transceiver\", \"s\": \"#c:rods/obsidian\", \"f\": \"good-old-times:stone_wafer\", \"w\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("wireless_receiver", "{\"result\": {\"id\": \"good-old-times:wireless_receiver\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"t  \", \"s  \", \"fww\"], \"key\": {\"t\": \"good-old-times:receiver_dish\", \"s\": \"#c:rods/obsidian\", \"f\": \"good-old-times:stone_wafer\", \"w\": \"good-old-times:stone_wire\"}}"),
				Arguments.of("wireless_jammer", "{\"result\": {\"id\": \"good-old-times:wireless_jammer\"}, \"type\": \"minecraft:crafting_shaped\", \"pattern\": [\"t  \", \"s  \", \"fww\"], \"key\": {\"t\": \"good-old-times:blaze_transceiver\", \"s\": \"minecraft:blaze_rod\", \"f\": \"good-old-times:stone_wafer\", \"w\": \"good-old-times:stone_wire\"}}"));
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
