package com.goodoldtimes.ic2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Checks the IC2 cable, electric block and storage screen textures as plain files: each exists and
 * has the size its model or screen expects, read from the PNG header. No game class is loaded.
 */
class Ic2TexturesTest {
	private static final Path TEXTURES = Path.of("src/main/resources/assets/good-old-times/textures");

	private static final List<String> CABLES = List.of(
			"copper_cable",
			"uninsulated_copper_cable",
			"gold_cable",
			"insulated_gold_cable",
			"double_insulated_gold_cable",
			"hv_cable",
			"insulated_hv_cable",
			"double_insulated_hv_cable",
			"quad_insulated_hv_cable",
			"glass_fibre_cable",
			"ultra_low_current_cable",
			"eu_detector_cable",
			"eu_splitter_cable");

	private static final List<String> MACHINES = List.of(
			"batbox", "mfe", "mfsu", "lv_transformer", "mv_transformer", "hv_transformer");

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
	void cableTexturesExist() throws IOException {
		List<String> paths = new ArrayList<>();
		for (String cable : CABLES) {
			paths.add("block/" + cable + ".png");
			paths.add("item/" + cable + ".png");
		}
		paths.add("block/eu_detector_cable_active.png");
		paths.add("block/eu_splitter_cable_active.png");
		assertEquals(28, paths.size());
		for (String path : paths) {
			assertSize(path, 16, 16);
		}

		List<byte[]> surfaces = new ArrayList<>();
		for (String cable : CABLES) {
			surfaces.add(Files.readAllBytes(TEXTURES.resolve("block/" + cable + ".png")));
		}
		for (int i = 0; i < surfaces.size(); i++) {
			for (int j = i + 1; j < surfaces.size(); j++) {
				assertFalse(Arrays.equals(surfaces.get(i), surfaces.get(j)),
						"block/" + CABLES.get(i) + ".png and block/" + CABLES.get(j) + ".png are identical");
			}
		}
	}

	@Test
	void machineTexturesExist() throws IOException {
		int count = 0;
		for (String machine : MACHINES) {
			for (String face : List.of("front", "side")) {
				String idle = "block/" + machine + "_" + face + ".png";
				String active = "block/" + machine + "_" + face + "_active.png";
				assertSize(idle, 16, 16);
				assertSize(active, 16, 16);
				count += 2;
				// The original sheet draws the working face as the idle one (S3).
				assertArrayEquals(Files.readAllBytes(TEXTURES.resolve(idle)), Files.readAllBytes(TEXTURES.resolve(active)),
						active + " differs from " + idle);
			}
		}
		assertEquals(24, count);
	}

	@Test
	void storageScreenTextureExists() throws IOException {
		assertSize("gui/container/eu_storage.png", 256, 256);
	}
}
