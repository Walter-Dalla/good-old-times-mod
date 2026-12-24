package com.goodoldtimes.redpower.micro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.goodoldtimes.redpower.micro.BenchRefillRule.Move;
import com.goodoldtimes.redpower.micro.BenchRefillRule.Stack;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The notable cases of the project table, by name. Spec: {@code docs/modpack/redpower-2-microblocos.md}.
 * The whole rule is compared with the original by {@code tools/oracle/run.sh redpower-bench}.
 */
class BenchRefillRuleTest {
	private static final Stack WATER_BUCKET = new Stack("water_bucket", 1, false, "bucket");
	private static final Stack BUCKET = new Stack("bucket", 1, false, null);

	private static Stack some(String key, int count) {
		return new Stack(key, count, true, null);
	}

	private static Stack[] grid(Stack... first) {
		return slots(BenchRefillRule.GRID, first);
	}

	private static Stack[] stock(Stack... first) {
		return slots(BenchRefillRule.STOCK, first);
	}

	private static Stack[] slots(int size, Stack... first) {
		Stack[] slots = new Stack[size];
		System.arraycopy(first, 0, slots, 0, first.length);
		return slots;
	}

	/** Crafts, each taking one of every ingredient, until the shift-craft stops; an empty grid makes nothing. Returns how many. */
	private static int shiftCraft(Stack[] grid, Stack[] stock, Stack result, int maxStackSize) {
		int limit = BenchRefillRule.shiftCraftLimit(maxStackSize);
		int crafts = 0;
		do {
			Stack[] before = grid.clone();
			for (int slot = 0; slot < grid.length; slot++) {
				grid[slot] = less(grid[slot]);
			}
			for (Move move : BenchRefillRule.afterTake(before, grid, stock)) {
				Stack spare = stock[move.stock()];
				grid[move.grid()] = new Stack(spare.key(), 1, spare.stackable(), spare.container());
				stock[move.stock()] = less(spare);
			}
			crafts++;
		} while (BenchRefillRule.shiftCraftGoesOn(crafts * result.count(), limit, BenchRefillRule.lastUse(grid, stock),
				Stream.of(grid).allMatch(Objects::isNull) ? null : result, result));
		return crafts;
	}

	private static Stack less(Stack held) {
		return held == null || held.count() == 1 ? null : new Stack(held.key(), held.count() - 1, held.stackable(), held.container());
	}

	@Test
	void theStockMustCoverEverySlotThatWouldEmpty() {
		Stack[] grid = grid(some("stone", 1), some("stone", 1), some("stick", 2));
		assertTrue(BenchRefillRule.lastUse(grid, stock()));
		assertTrue(BenchRefillRule.lastUse(grid, stock(some("stone", 1))));
		assertFalse(BenchRefillRule.lastUse(grid, stock(some("stone", 2))));
		assertFalse(BenchRefillRule.lastUse(grid, stock(some("stone", 1), some("dirt", 5), some("stone", 1))));
		assertFalse(BenchRefillRule.lastUse(grid(), stock()), "an empty grid");
	}

	@Test
	void whatDoesNotStackIsNeverTheLastUse() {
		assertFalse(BenchRefillRule.lastUse(grid(WATER_BUCKET), stock()));
		assertTrue(BenchRefillRule.lastUse(grid(WATER_BUCKET, some("stone", 1)), stock()));
	}

	@Test
	void theLastUseRefillsNothing() {
		// The stock covers one of the two: it stays where it is.
		assertEquals(List.of(), BenchRefillRule.afterTake(grid(some("stone", 1), some("stone", 1)), grid(), stock(some("stone", 1))));
	}

	@Test
	void anEmptiedSlotTakesOneFromTheFirstSlotOfTheStockThatHasIt() {
		Stack[] before = grid(some("stone", 1), some("stone", 1), some("stick", 3));
		Stack[] after = grid(null, null, some("stick", 2));
		assertEquals(List.of(new Move(0, 1, false), new Move(1, 4, false)),
				BenchRefillRule.afterTake(before, after, stock(some("dirt", 9), some("stone", 1), null, null, some("stone", 9))));
	}

	@Test
	void aContainerLeftInTheGridChangesPlacesWithAFullOne() {
		assertEquals(List.of(new Move(0, 2, true)),
				BenchRefillRule.afterTake(grid(WATER_BUCKET), grid(BUCKET), stock(null, BUCKET, WATER_BUCKET)));
		assertEquals(List.of(), BenchRefillRule.afterTake(grid(WATER_BUCKET), grid(BUCKET), stock(BUCKET)), "none full in the stock");
		assertEquals(List.of(), BenchRefillRule.afterTake(grid(WATER_BUCKET), grid(some("stone", 1)), stock(WATER_BUCKET)), "not its container");
	}

	@Test
	void aToolThatStaysIsLeftAlone() {
		Stack worn = new Stack("saw", 1, false, "saw");
		assertEquals(List.of(), BenchRefillRule.afterTake(grid(worn), grid(worn), stock(worn)));
	}

	@Test
	void shiftCraftStopsBeforeTheLastUse() {
		Stack[] grid = grid(some("stone", 3), some("stick", 3));
		assertEquals(2, shiftCraft(grid, stock(), some("lever", 1), 64));
		assertEquals(some("stone", 1), grid[0], "the pattern stays");
		assertEquals(some("stick", 1), grid[1]);
	}

	@Test
	void theFirstCraftHappensOnTheLastUseToo() {
		Stack[] grid = grid(some("stone", 1));
		assertTrue(BenchRefillRule.lastUse(grid, stock()));
		int limit = BenchRefillRule.shiftCraftLimit(64);
		// One craft, whatever the last use says; then the grid is empty and makes nothing.
		assertFalse(BenchRefillRule.shiftCraftGoesOn(1, limit, BenchRefillRule.lastUse(grid(), stock()), null, some("button", 1)));
		assertEquals(List.of(), BenchRefillRule.afterTake(grid, grid(), stock()));
		assertEquals(1, shiftCraft(grid, stock(), some("button", 1), 64), "one craft happens");
	}

	@Test
	void shiftCraftStopsAtOneStack() {
		assertEquals(16, shiftCraft(grid(some("log", 64)), stock(), some("planks", 4), 64));
		assertEquals(22, shiftCraft(grid(some("wheat", 64)), stock(), some("bread", 3), 64), "the last craft may pass it");
	}

	@Test
	void shiftCraftStopsAtSixteenForAnUnstackableResult() {
		assertEquals(16, BenchRefillRule.shiftCraftLimit(1));
		assertEquals(64, BenchRefillRule.shiftCraftLimit(64));
		assertEquals(16, BenchRefillRule.shiftCraftLimit(16));
		assertEquals(16, shiftCraft(grid(some("iron", 64)), stock(), new Stack("shears", 1, false, null), 1));
	}

	@Test
	void shiftCraftStopsWhenTheResultChanges() {
		Stack first = some("bread", 1);
		assertTrue(BenchRefillRule.shiftCraftGoesOn(1, 64, false, some("bread", 2), first));
		assertFalse(BenchRefillRule.shiftCraftGoesOn(1, 64, false, some("cake", 1), first));
		assertFalse(BenchRefillRule.shiftCraftGoesOn(1, 64, false, null, first));
	}
}
