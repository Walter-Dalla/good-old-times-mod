package com.goodoldtimes.ic2;

import static com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.shaped;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.goodoldtimes.ic2.Ic2MaterialCraftingDataTest.Crafting;
import com.google.gson.JsonElement;

/**
 * Reads the UU-matter recipes written by {@code runDatagen} as plain JSON (ic2-machines-39): the
 * folder {@code recipe/uu_matter/} holds exactly the table that {@code industrialcraft-2-materiais.md}
 * mirrors, no two shapes match the same grid once cut to their occupied rectangle (mirror
 * included, as the game matches them), and neither the oak log nor the chiseled stone bricks is
 * made. No game class is loaded.
 */
class Ic2UuMatterDataTest {
	private static final Path FOLDER = Ic2MaterialCraftingDataTest.RECIPES.resolve("uu_matter");

	private static Crafting uu(String result, int count, String rows) {
		String path = result.substring(result.indexOf(':') + 1);
		return shaped("uu_matter/" + path, result, count, rows, "M", "uu_matter");
	}

	static Stream<Crafting> table() {
		return Stream.of(
				uu("minecraft:stone", 16, "M"),
				uu("minecraft:glass", 32, " M /M M/ M "),
				uu("minecraft:grass_block", 16, "M/M"),
				uu("minecraft:mossy_cobblestone", 16, " M /M M"),
				uu("minecraft:sandstone", 16, " M/M "),
				uu("minecraft:snow_block", 4, "M M"),
				uu("minecraft:iron_ore", 2, "M M/ M /M M"),
				uu("minecraft:gold_ore", 2, " M /MMM/ M "),
				uu("minecraft:obsidian", 12, "M M/M M"),
				uu("minecraft:netherrack", 16, "  M/ M /M  "),
				uu("minecraft:glowstone", 8, " M /M M/MMM"),
				uu("minecraft:cactus", 48, " M /MMM/M M"),
				uu("minecraft:vine", 24, "M/M/M"),
				uu("minecraft:white_wool", 12, "M M/   / M "),
				uu("minecraft:coal", 20, "  M/M  /  M"),
				uu("minecraft:diamond", 1, "MMM/MMM/MMM"),
				uu("minecraft:redstone", 24, " M /MMM"),
				uu("minecraft:lapis_lazuli", 9, "M /M /MM"),
				uu("minecraft:feather", 32, " M / M /M M"),
				uu("minecraft:snowball", 16, "MMM"),
				uu("minecraft:gunpowder", 15, "MMM/M  /MMM"),
				uu("minecraft:clay_ball", 48, "MM/M /MM"),
				uu("minecraft:cocoa_beans", 32, "MM /  M/MM "),
				uu("minecraft:ink_sac", 48, "MM/MM/M "),
				uu("minecraft:sugar_cane", 48, "M M/M M/M M"),
				uu("minecraft:flint", 32, " M/MM/MM"),
				uu("minecraft:bone", 32, "M /MM/M "),
				uu("good-old-times:sticky_resin", 21, "M M/   /M M"),
				uu("good-old-times:iridium_ore", 1, "MMM/ M /MMM"),
				uu("minecraft:mycelium", 24, "M M/MMM"),
				uu("minecraft:copper_ore", 5, "  M/M M"),
				uu("good-old-times:tin_ore", 5, "M M/  M"));
	}

	@ParameterizedTest
	@MethodSource("table")
	void recipeIsWrittenAsTheTableSays(Crafting expected) throws IOException {
		Ic2MaterialCraftingDataTest.assertWritten(expected);
	}

	@Test
	void theFolderHoldsOnlyTheTable() throws IOException {
		Set<String> written = new TreeSet<>();
		try (Stream<Path> files = Files.list(FOLDER)) {
			files.forEach(file -> written.add("uu_matter/" + file.getFileName().toString().replace(".json", "")));
		}
		Set<String> expected = new TreeSet<>();
		table().forEach(row -> expected.add(row.file()));
		assertEquals(expected, written);
	}

	/** Two written patterns equal after cutting, or one equal to the other's mirror, would make one grid ambiguous. */
	@Test
	void noTwoPatternsMatchTheSameGrid() throws IOException {
		Map<List<String>, String> seen = new HashMap<>();
		List<String> clashes = new ArrayList<>();
		try (Stream<Path> files = Files.list(FOLDER)) {
			for (Path file : files.sorted().toList()) {
				List<String> rows = Ic2MaterialCraftingDataTest.read(file).getAsJsonArray("pattern").asList().stream()
						.map(JsonElement::getAsString).toList();
				List<String> cut = cut(rows);
				for (List<String> form : List.of(cut, mirror(cut))) {
					String other = seen.get(form);
					if (other != null && !other.equals(file.getFileName().toString())) {
						clashes.add(file.getFileName() + " and " + other);
					}
				}
				seen.put(cut, file.getFileName().toString());
				seen.putIfAbsent(mirror(cut), file.getFileName().toString());
			}
		}
		assertEquals(List.of(), clashes);
	}

	@Test
	void neitherTheLogNorTheChiseledStoneBricksIsMade() throws IOException {
		try (Stream<Path> files = Files.list(FOLDER)) {
			for (Path file : files.toList()) {
				String result = Ic2MaterialCraftingDataTest.read(file).getAsJsonObject("result").get("id").getAsString();
				assertFalse(Set.of("minecraft:oak_log", "minecraft:chiseled_stone_bricks").contains(result), file + " makes " + result);
			}
		}
	}

	/** The occupied rectangle: rows and columns holding only spaces removed from every side. */
	static List<String> cut(List<String> rows) {
		int width = rows.stream().mapToInt(String::length).max().orElse(0);
		List<String> padded = rows.stream().map(row -> row + " ".repeat(width - row.length())).toList();
		int top = 0;
		int bottom = padded.size() - 1;
		while (top <= bottom && padded.get(top).isBlank()) {
			top++;
		}
		while (bottom >= top && padded.get(bottom).isBlank()) {
			bottom--;
		}
		int left = width;
		int right = -1;
		for (int row = top; row <= bottom; row++) {
			for (int column = 0; column < width; column++) {
				if (padded.get(row).charAt(column) != ' ') {
					left = Math.min(left, column);
					right = Math.max(right, column);
				}
			}
		}
		List<String> cut = new ArrayList<>();
		for (int row = top; row <= bottom; row++) {
			cut.add(padded.get(row).substring(left, right + 1));
		}
		return cut;
	}

	static List<String> mirror(List<String> rows) {
		return rows.stream().map(row -> new StringBuilder(row).reverse().toString()).toList();
	}

	/** The cutting itself: a centre item and a top-middle item are the same one-cell shape. */
	@Test
	void cuttingDropsTheEmptyBorder() {
		assertEquals(List.of("M"), cut(List.of("   ", " M ", "   ")));
		assertEquals(List.of("M"), cut(List.of(" M ", "   ", "   ")));
		assertEquals(List.of("MM", "MM", "M "), cut(List.of(" MM", " MM", " M ")));
		assertEquals(List.of("MM", "MM", " M"), mirror(cut(List.of("MM ", "MM ", "M  "))));
	}
}
