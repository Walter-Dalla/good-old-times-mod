package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks the generator textures drawn by {@code tools/textures/ic2_generators.py} as plain files
 * (ic2-machines-27): each exists with the size its model or screen expects, read from the PNG
 * header, and every lit face differs from its idle one. No game class is loaded.
 */
class Ic2GeneratorScreenTexturesTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");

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

	@ParameterizedTest
	@ValueSource(strings = {"ic2_generator", "geothermal_generator", "water_mill", "ic2_solar_panel", "wind_mill"})
	void facesExistAndTheLitLookDiffers(String id) throws IOException {
		for (String face : List.of("front", "side")) {
			String idle = "block/" + id + "_" + face + ".png";
			String active = "block/" + id + "_" + face + "_active.png";
			assertSize(idle, 16, 16);
			assertSize(active, 16, 16);
			assertFalse(Arrays.equals(Files.readAllBytes(TEXTURES.resolve(idle)), Files.readAllBytes(TEXTURES.resolve(active))),
					active + " is identical to " + idle);
		}
	}

	@ParameterizedTest
	@ValueSource(strings = {"ic2_solar_panel"})
	void solarPanelHasItsTop(String id) throws IOException {
		assertSize("block/" + id + "_top.png", 16, 16);
	}
}
