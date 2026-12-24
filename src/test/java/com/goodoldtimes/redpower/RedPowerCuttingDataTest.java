package com.goodoldtimes.redpower;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.goodoldtimes.redpower.micro.Micro;

/**
 * Reads the recipes of the microblocks written by {@code runDatagen} as plain files, and checks that the
 * rule of the crafting grid gives nothing for free. No game class is loaded.
 */
class RedPowerCuttingDataTest {
	private static final Path RECIPES = Path.of("src/main/generated/data/good-old-times/recipe");
	private static final String NS = "good-old-times:";
	/** Cells of the largest crafting grid. */
	private static final int CELLS = 9;
	/** The worth of a whole block, see {@link #worth}. */
	private static final int BLOCK = 32;

	@Test
	void theRecipeOfTheGridHasOnlyItsType() throws IOException {
		assertEquals(JsonParser.parseString("{\"type\": \"" + NS + "microblock_crafting\"}"), read("microblock_crafting"));
	}

	/** Neither a cut, nor a turn, nor a join of any number of pieces gives more of the block than it took. */
	@Test
	void nothingComesOutBiggerThanItWentIn() {
		assertNoGain(BLOCK, Micro.cut(null, false), "a block cut");
		assertNoGain(BLOCK, Micro.cut(null, true), "a block cut across");
		for (Micro.Shape shape : Micro.SHAPES) {
			assertNoGain(worth(shape), Micro.cut(shape, false), shape.name() + " cut");
			assertNoGain(worth(shape), Micro.cut(shape, true), shape.name() + " cut across");
			assertNoGain(worth(shape), Micro.turn(shape), shape.name() + " turned");
			for (int count = 2; count <= CELLS; count++) {
				// The pieces with this one: any thicknesses, so any sum from one eighth each to seven each.
				for (int sum = shape.eighths() + count - 1; sum <= shape.eighths() + 7 * (count - 1); sum++) {
					int taken = worth(new Micro.Shape(shape.family(), 1)) * sum;
					String pieces = count + " pieces of " + sum + " eighths with " + shape.name();
					assertNoGain(taken, Micro.join(shape.family(), count, sum, shape.eighths(), false), pieces);
					if (count == 8 && sum == count * shape.eighths()) {
						assertNoGain(taken, Micro.join(shape.family(), count, sum, shape.eighths(), true), pieces + " in a ring");
					}
				}
			}
		}
	}

	private static void assertNoGain(int taken, Micro.@Nullable Result result, String what) {
		if (result != null) {
			int given = result.count() * worth(result.shape());
			assertTrue(given <= taken, what + " takes " + taken + "/32 of a block and gives " + given + "/32");
		}
	}

	/** How much of a block it takes to cut a piece, in 1/32: half of a cover for a strip, half of that for a corner. */
	private static int worth(Micro.@Nullable Shape shape) {
		if (shape == null) {
			return BLOCK;
		}
		return shape.eighths() * switch (shape.family()) {
			case COVER, HOLLOW, COLUMN -> 4; // a column is the strip of twice its number
			case STRIP -> 2;
			case CORNER -> 1;
		};
	}

	private static JsonObject read(String recipe) throws IOException {
		Path file = RECIPES.resolve(recipe + ".json");
		assertTrue(Files.isRegularFile(file), "missing " + file);
		return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
	}
}
