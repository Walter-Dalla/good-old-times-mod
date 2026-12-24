package com.goodoldtimes.redpower.micro;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * How the project table of RedPower 2 refills its 9 grid slots from its 18 stock slots after a craft,
 * and when a shift-craft stops. No Minecraft class. An empty slot is null.
 * Spec: {@code docs/modpack/redpower-2-microblocos.md}; {@code tools/oracle/run.sh redpower-bench} runs
 * it beside the original.
 */
public final class BenchRefillRule {
	public static final int GRID = 9;
	public static final int STOCK = 18;

	/**
	 * What a slot holds.
	 *
	 * @param key two stacks are the same thing when their keys are equal; wear is not part of it
	 * @param stackable whether more of it fits in this slot: false for a worn tool too
	 * @param container the key of what crafting leaves of it (a bucket); null when nothing is left
	 */
	public record Stack(Object key, int count, boolean stackable, @Nullable Object container) {
		private boolean same(Stack other) {
			return key.equals(other.key);
		}
	}

	/**
	 * One change after a craft: one item of the stock slot goes to the empty grid slot or, with
	 * {@code swap}, the two slots change their whole stacks.
	 */
	public record Move(int grid, int stock, boolean swap) {
	}

	private BenchRefillRule() {
	}

	/**
	 * Whether grid and stock together are not enough for another craft after this one. Only stackable
	 * ingredients count: one that does not stack never makes it the last use.
	 */
	public static boolean lastUse(@Nullable Stack[] grid, @Nullable Stack[] stock) {
		boolean[] covered = new boolean[GRID];
		for (int slot = 0; slot < GRID; slot++) {
			Stack held = grid[slot];
			covered[slot] = held == null || !held.stackable() || held.count() > 1;
		}
		for (Stack spare : stock) {
			int left = spare == null ? 0 : spare.count();
			for (int slot = 0; slot < GRID && left > 0; slot++) {
				if (!covered[slot] && grid[slot].same(spare)) {
					covered[slot] = true;
					left--;
				}
			}
		}
		for (boolean slot : covered) {
			if (!slot) {
				return true;
			}
		}
		return false;
	}

	/**
	 * The moves to make, in order, once the craft took its ingredients and left its containers.
	 * Nothing on the last use: the grid empties.
	 *
	 * @param gridBefore the grid before the craft
	 * @param gridAfter the grid after it
	 * @param stock the stock, which the craft does not touch
	 */
	public static List<Move> afterTake(@Nullable Stack[] gridBefore, @Nullable Stack[] gridAfter, @Nullable Stack[] stock) {
		if (lastUse(gridBefore, stock)) {
			return List.of();
		}
		List<Move> moves = new ArrayList<>();
		@Nullable Stack[] spares = stock.clone();
		for (int slot = 0; slot < GRID; slot++) {
			Stack wanted = gridBefore[slot];
			Stack left = gridAfter[slot];
			if (wanted == null || left != null && (left.same(wanted) || !left.key().equals(wanted.container()))) {
				continue;
			}
			int from = firstMatch(spares, wanted);
			if (from < 0) {
				continue;
			}
			moves.add(new Move(slot, from, left != null));
			Stack spare = spares[from];
			// The container that takes the place of a full one may itself refill a later slot.
			spares[from] = left != null ? left
					: spare.count() == 1 ? null : new Stack(spare.key(), spare.count() - 1, spare.stackable(), spare.container());
		}
		return List.copyOf(moves);
	}

	private static int firstMatch(@Nullable Stack[] spares, Stack wanted) {
		for (int slot = 0; slot < STOCK; slot++) {
			Stack spare = spares[slot];
			if (spare != null && spare.same(wanted)) {
				return slot;
			}
		}
		return -1;
	}

	/** How many items a shift-craft makes at most: a stack of the result, or 16 when it does not stack. */
	public static int shiftCraftLimit(int maxStackSize) {
		return maxStackSize == 1 ? 16 : maxStackSize;
	}

	/**
	 * Whether a shift-craft goes on after a craft; the first one always happens. Whether the next result
	 * fits where it goes is asked by the menu, before each craft.
	 *
	 * @param crafted the items made so far
	 * @param limit {@link #shiftCraftLimit}
	 * @param lastUseNow {@link #lastUse} of the grid as it is now, already refilled
	 * @param resultNow what the grid makes now
	 * @param firstResult what the first craft made
	 */
	public static boolean shiftCraftGoesOn(int crafted, int limit, boolean lastUseNow, @Nullable Stack resultNow, Stack firstResult) {
		return crafted < limit && !lastUseNow && resultNow != null && resultNow.same(firstResult);
	}
}
