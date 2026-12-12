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

import org.junit.jupiter.api.Test;

/**
 * Checks the machine textures drawn by {@code tools/textures/ic2_machines.py} as plain files
 * (ic2-machines-22): each exists with the size its model or screen expects, read from the PNG
 * header, and the working look differs from the idle one. No game class is loaded.
 */
class Ic2MachineScreenTexturesTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");
	private static final List<String> MACHINES = List.of(
			"macerator", "extractor", "compressor", "electric_furnace", "recycler", "iron_furnace",
			"induction_furnace", "canning_machine", "electrolyzer", "mass_fabricator");
	/** The machines outside the common cycle, each with its own screen named after its id. */
	private static final List<String> SPECIAL_MACHINES = List.of("induction_furnace", "canning_machine", "electrolyzer", "mass_fabricator");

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
		assertEquals(MACHINES.size() * 4, count);
	}

	/** The mass fabricator's third look, running with amplifier, differs from plain running. */
	@Test
	void massFabricatorHasAScrapLook() throws IOException {
		for (String face : List.of("front", "side")) {
			String active = "block/mass_fabricator_" + face + "_active.png";
			String scrap = "block/mass_fabricator_" + face + "_scrap.png";
			assertSize(scrap, 16, 16);
			assertFalse(Arrays.equals(Files.readAllBytes(TEXTURES.resolve(active)), Files.readAllBytes(TEXTURES.resolve(scrap))),
					scrap + " is identical to " + active);
		}
	}

	@Test
	void screenTexturesExist() throws IOException {
		assertSize("gui/container/electric_machine.png", 256, 256);
		assertSize("gui/container/iron_furnace.png", 256, 256);
		for (String machine : SPECIAL_MACHINES) {
			assertSize("gui/container/" + machine + ".png", 256, 256);
		}
	}
}
