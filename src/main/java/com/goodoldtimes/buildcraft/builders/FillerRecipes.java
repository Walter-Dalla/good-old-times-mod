package com.goodoldtimes.buildcraft.builders;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The pattern grid of the BuildCraft 3.1.5 filler, free of any game class: the nine top slots
 * of the filler, read as brick blocks, glass and empty cells, select one of the six patterns.
 * The grid must match a recipe cell for cell (all six fill the whole 3 x 3, so nothing shifts);
 * a recipe also matches mirrored left to right. Recipes are tried in the original's order and
 * the first that matches wins.
 */
public final class FillerRecipes {
	/** What a grid slot holds, as the recipes see it. */
	public enum Ingredient {
		EMPTY, BRICKS, GLASS, OTHER
	}

	/** One recipe: the rows top to bottom, {@code b} brick block, {@code g} glass, space empty. */
	private record Recipe(FillerPattern pattern, String rows) {
	}

	private static final List<Recipe> RECIPES = List.of(
			new Recipe(FillerPattern.FILL, "bbbbbbbbb"),
			new Recipe(FillerPattern.FLATTEN, "   gggbbb"),
			new Recipe(FillerPattern.REMOVE, "ggggggggg"),
			new Recipe(FillerPattern.WALLS, "bbbb bbbb"),
			new Recipe(FillerPattern.PYRAMID, "    b bbb"),
			new Recipe(FillerPattern.STAIRS, "  b bbbbb"));

	private FillerRecipes() {
	}

	/**
	 * The pattern the grid selects.
	 *
	 * @param grid the nine slots, row by row from the top, left to right in each row
	 */
	public static Optional<FillerPattern> match(List<Ingredient> grid) {
		if (grid.size() != 9) {
			throw new IllegalArgumentException("the pattern grid has 9 slots, got " + grid.size());
		}
		for (Recipe recipe : RECIPES) {
			if (matches(recipe.rows(), grid, false) || matches(recipe.rows(), grid, true)) {
				return Optional.of(recipe.pattern());
			}
		}
		return Optional.empty();
	}

	/**
	 * The pattern nine grid slots select, each slot read through the three tests in this order:
	 * empty, brick block, glass, else anything else. The filler and its screen both read their
	 * grid through this, so the two never disagree.
	 *
	 * @param slots  the nine slots, row by row from the top, left to right in each row
	 * @param empty  whether a slot holds nothing
	 * @param bricks whether a slot holds brick blocks
	 * @param glass  whether a slot holds glass
	 */
	public static <T> Optional<FillerPattern> select(List<T> slots, Predicate<? super T> empty, Predicate<? super T> bricks,
			Predicate<? super T> glass) {
		List<Ingredient> grid = new ArrayList<>(slots.size());
		for (T slot : slots) {
			grid.add(empty.test(slot) ? Ingredient.EMPTY : bricks.test(slot) ? Ingredient.BRICKS
					: glass.test(slot) ? Ingredient.GLASS : Ingredient.OTHER);
		}
		return match(grid);
	}

	private static boolean matches(String rows, List<Ingredient> grid, boolean mirrored) {
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 3; column++) {
				char wanted = rows.charAt(row * 3 + (mirrored ? 2 - column : column));
				if (grid.get(row * 3 + column) != ingredient(wanted)) {
					return false;
				}
			}
		}
		return true;
	}

	private static Ingredient ingredient(char symbol) {
		return switch (symbol) {
			case 'b' -> Ingredient.BRICKS;
			case 'g' -> Ingredient.GLASS;
			default -> Ingredient.EMPTY;
		};
	}
}
