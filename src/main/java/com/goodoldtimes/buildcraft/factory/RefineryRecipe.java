package com.goodoldtimes.buildcraft.factory;

import java.util.List;
import java.util.Objects;

/**
 * One refinery recipe: up to two input fluids, the MJ one batch costs, the result and the ticks
 * between two batches. Amounts are units, a thousandth of a bucket.
 *
 * @param <F>     the caller's fluid; only compared with {@link Object#equals}
 * @param input1  the first input; not {@code null}
 * @param amount1 units of the first input per batch
 * @param input2  the second input, or {@code null} for a one-input recipe
 * @param amount2 units of the second input per batch; 0 for a one-input recipe
 * @param energy  MJ per batch
 * @param result  the fluid made
 * @param resultAmount units made per batch
 * @param delay   world ticks between two batches
 */
public record RefineryRecipe<F>(F input1, int amount1, F input2, int amount2, int energy, F result, int resultAmount,
		int delay) {
	public RefineryRecipe {
		Objects.requireNonNull(input1, "input1");
		Objects.requireNonNull(result, "result");
		if (input2 == null) {
			amount2 = 0;
		}
	}

	/**
	 * The first recipe of {@code recipes} the two input slots match. A slot with amount 0 counts
	 * as empty. Either slot may hold the first input; a two-input recipe needs its second input in
	 * the other slot, and a one-input recipe needs the other slot empty or holding the same fluid.
	 *
	 * @return the recipe, or {@code null} when none matches
	 */
	public static <F> RefineryRecipe<F> find(List<RefineryRecipe<F>> recipes, F fluid1, int amount1, F fluid2,
			int amount2) {
		F slot1 = amount1 > 0 ? fluid1 : null;
		F slot2 = amount2 > 0 ? fluid2 : null;
		for (RefineryRecipe<F> recipe : recipes) {
			F main;
			F other;
			if (recipe.input1.equals(slot1)) {
				main = slot1;
				other = slot2;
			} else if (recipe.input1.equals(slot2)) {
				main = slot2;
				other = slot1;
			} else {
				continue;
			}
			boolean oneInputFits = recipe.amount2 == 0 && (other == null || other.equals(main));
			if (oneInputFits || Objects.equals(recipe.input2, other)) {
				return recipe;
			}
		}
		return null;
	}
}
