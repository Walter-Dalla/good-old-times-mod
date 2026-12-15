package com.goodoldtimes.enderstorage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Checks the EnderStorage sprites copied from the original archive by {@code tools/cut-sprites.py}
 * as plain files: the chest skin, the button colours and the pearl's map have the sizes the
 * renderer expects, and the ender pouch folder holds exactly the closed and open bags plus one
 * 16 x 16 tile per button and colour, named from {@link EnderFrequency#colourName(int)}. Sizes
 * come from the PNG header; no game class is loaded.
 */
class EnderStorageTexturesTest {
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

	@Test
	void chestTexturesHaveTheOriginalSizes() throws IOException {
		assertSize("entity/ender_chest/chest.png", 64, 64);
		assertSize("entity/ender_chest/buttons.png", 32, 32);
		assertSize("entity/ender_chest/pearl.png", 16, 32);
	}

	@Test
	void pouchFolderHoldsExactlyTheBagsAndEveryButtonColour() throws IOException {
		Set<String> expected = new TreeSet<>(Set.of("closed.png", "open.png"));
		for (int button = 1; button <= EnderFrequency.BUTTONS; button++) {
			for (int colour = 0; colour < EnderFrequency.COLOURS; colour++) {
				expected.add("button_" + button + "_" + EnderFrequency.colourName(colour) + ".png");
			}
		}
		assertEquals(50, expected.size());

		Path folder = TEXTURES.resolve("item/ender_pouch");
		Set<String> actual;
		try (Stream<Path> files = Files.list(folder)) {
			actual = files.map(file -> file.getFileName().toString()).collect(Collectors.toCollection(TreeSet::new));
		}
		assertEquals(expected, actual);
		for (String name : expected) {
			assertSize("item/ender_pouch/" + name, 16, 16);
		}
	}
}
