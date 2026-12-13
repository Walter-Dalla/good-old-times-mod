package com.goodoldtimes.advancedmachines;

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

import org.junit.jupiter.api.Test;

/**
 * Checks the Advanced Machines textures drawn by {@code tools/textures/advancedmachines.py} as plain
 * files: the three screens and the twelve machine faces exist with the size their screen or model
 * expects, read from the PNG header, and each working face differs from its idle one. No game class
 * is loaded.
 */
class AdvancedMachinesScreenTexturesTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final List<String> MACHINES = List.of("rotary_macerator", "singularity_compressor", "centrifuge_extractor");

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

	@Test
	void machineFacesExistAndLightUp() throws IOException {
		int count = 0;
		for (String machine : MACHINES) {
			for (String face : List.of("front", "side")) {
				String idle = "block/" + machine + "_" + face + ".png";
				String active = "block/" + machine + "_" + face + "_active.png";
				assertSize(idle, 16, 16);
				assertSize(active, 16, 16);
				count += 2;
				assertFalse(Arrays.equals(Files.readAllBytes(TEXTURES.resolve(idle)), Files.readAllBytes(TEXTURES.resolve(active))),
						active + " is identical to " + idle);
			}
		}
		assertEquals(12, count);
	}

	@Test
	void screenTexturesExist() throws IOException {
		for (String machine : MACHINES) {
			assertSize("gui/container/" + machine + ".png", 256, 256);
		}
	}
}
