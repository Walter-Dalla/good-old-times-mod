package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Checks the generator textures as plain files (ic2-machines-27): the faces, cut from the original
 * sheet, and the screens, drawn by {@code tools/textures/ic2_generators.py}. Each exists with the
 * size its model or screen expects, read from the PNG header, and the lit look differs from the idle
 * one on the faces where the original's does. No game class is loaded.
 */
class Ic2GeneratorScreenTexturesTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final Path MODELS = Path.of("src/main/generated/assets/good-old-times/models/block");
	private static final List<String> FACES = List.of("down", "up", "north", "south", "west", "east");

	/** Width and height from the IHDR chunk, which every PNG starts with (bytes 16 to 23). */
	private static int[] size(Path file) throws IOException {
		assertTrue(Files.isRegularFile(file), "missing " + file);
		byte[] bytes = Files.readAllBytes(file);
		assertTrue(bytes.length >= 24, "too short for a PNG: " + file);
		assertEquals("IHDR", new String(bytes, 12, 4, StandardCharsets.US_ASCII), "not a PNG: " + file);
		ByteBuffer header = ByteBuffer.wrap(bytes, 16, 8);
		return new int[] {header.getInt(), header.getInt()};
	}

	private static void assertSize(String relative, int width, int height) throws IOException {
		int[] actual = size(TEXTURES.resolve(relative));
		assertEquals(width, actual[0], "width of " + relative);
		assertEquals(height, actual[1], "height of " + relative);
	}

	@ParameterizedTest
	@ValueSource(strings = {"ic2_generator", "geothermal_generator", "water_mill", "ic2_solar_panel", "wind_mill"})
	void screenIsA256Sheet(String id) throws IOException {
		assertSize("gui/container/" + id + ".png", 256, 256);
	}

	/** The texture a model puts on a face, checked to be a 16 x 16 PNG. */
	private static byte[] face(String model, String face) throws IOException {
		JsonObject textures = JsonParser.parseString(Files.readString(MODELS.resolve(model + ".json"))).getAsJsonObject().getAsJsonObject("textures");
		String texture = textures.get(face).getAsString().replace("good-old-times:", "") + ".png";
		assertSize(texture, 16, 16);
		return Files.readAllBytes(TEXTURES.resolve(texture));
	}

	/** The faces whose picture changes from one model to the other, in the order of {@link #FACES}. */
	private static String changedFaces(String model, String other) throws IOException {
		List<String> changed = new ArrayList<>();
		for (String face : FACES) {
			if (!Arrays.equals(face(model, face), face(other, face))) {
				changed.add(face);
			}
		}
		return String.join(" ", changed);
	}

	/**
	 * The faces that change while the generator is lit are those whose tiles differ in the original
	 * sheet: none on the water mill, the solar panel and the wind mill.
	 */
	@ParameterizedTest
	@CsvSource({"ic2_generator, north", "geothermal_generator, north", "water_mill, ''", "ic2_solar_panel, ''", "wind_mill, ''"})
	void facesExistAndLightUpAsInTheOriginal(String id, String lit) throws IOException {
		assertEquals(lit, changedFaces(id, id + "_active"));
	}

	@ParameterizedTest
	@ValueSource(strings = {"ic2_solar_panel"})
	void solarPanelHasItsTop(String id) throws IOException {
		assertSize("block/" + id + "_top.png", 16, 16);
	}
}
