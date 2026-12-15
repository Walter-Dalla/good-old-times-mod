package com.goodoldtimes.redpower;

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
 * Reads the data of RedPower materials written by {@code runDatagen} and the lang files as plain
 * files. No game class is loaded.
 */
class RedPowerMaterialsDataTest {
	private static final Path ASSETS = Path.of("src/main/generated/assets/good-old-times");
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");
	private static final String NS = "good-old-times:";

	/** Lang key, English name, Portuguese name. */
	static Stream<Arguments> names() {
		return Stream.of(
				Arguments.of("item.good-old-times.red_alloy_ingot", "Red Alloy Ingot", "Lingote de Liga Vermelha"),
				Arguments.of("item.good-old-times.blue_alloy_ingot", "Blue Alloy Ingot", "Lingote de Liga Azul"),
				Arguments.of("item.good-old-times.brass_ingot", "Brass Ingot", "Lingote de Latão"),
				Arguments.of("item.good-old-times.silicon_boule", "Silicon Boule", "Tarugo de Silício"),
				Arguments.of("item.good-old-times.silicon_wafer", "Silicon Wafer", "Pastilha de Silício"),
				Arguments.of("item.good-old-times.blue_doped_wafer", "Blue-Doped Wafer", "Pastilha Dopada Azul"),
				Arguments.of("item.good-old-times.red_doped_wafer", "Red-Doped Wafer", "Pastilha Dopada Vermelha"),
				Arguments.of("item.good-old-times.tinplate", "Tinplate", "Folha de Flandres"),
				Arguments.of("item.good-old-times.fine_copper_wire", "Fine Copper Wire", "Fio Fino de Cobre"),
				Arguments.of("item.good-old-times.fine_iron_wire", "Fine Iron Wire", "Fio Fino de Ferro"),
				Arguments.of("item.good-old-times.silver_nugget", "Silver Nugget", "Pepita de Prata"),
				Arguments.of("item.good-old-times.tin_nugget", "Tin Nugget", "Pepita de Estanho"));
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
				Arguments.of("red_alloy_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blue_alloy_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("brass_ingot", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silicon_boule", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silicon_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("blue_doped_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("red_doped_wafer", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("tinplate", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("fine_copper_wire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("fine_iron_wire", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("silver_nugget", "item", "layer0", "minecraft:item/generated"),
				Arguments.of("tin_nugget", "item", "layer0", "minecraft:item/generated"));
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

	private static JsonObject read(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
