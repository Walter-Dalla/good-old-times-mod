package com.goodoldtimes.redpower.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Comparing stacks and reading a pattern. The bands are the ones {@code Compare --bands} of the oracle case
 * {@code redpower-machine} prints, running the original.
 */
class ItemMatchTest {
	private static final Stack NOTHING = new Stack("air", "", 0, 0, 0);

	private record Stack(String item, String distinction, int wear, int largestWear, int count) {
	}

	private static final class View implements ItemMatch.View<Stack> {
		@Override
		public Object item(Stack stack) {
			return stack.item;
		}

		@Override
		public Object distinction(Stack stack) {
			return stack.distinction;
		}

		@Override
		public int wear(Stack stack) {
			return stack.wear;
		}

		@Override
		public int largestWear(Stack stack) {
			return stack.largestWear;
		}

		@Override
		public int count(Stack stack) {
			return stack.count;
		}
	}

	private final ItemMatch<Stack> match = new ItemMatch<>(new View());

	private static Stack worn(int wear, int largest) {
		return new Stack("tool", "", wear, largest, 1);
	}

	private static Stack of(String item, int count) {
		return new Stack(item, "", 0, 0, count);
	}

	private ItemMatch<Stack>.Pattern pattern(Stack... slots) {
		return match.pattern(Arrays.asList(slots));
	}

	/** Every wear from 0 to one past the largest against a representative of each band. */
	private void assertBand(int largest, int representative, int... band) {
		List<Integer> expected = Arrays.stream(band).boxed().toList();
		for (int wear = 0; wear <= largest + 1; wear++) {
			boolean same = expected.contains(wear);
			assertEquals(same, match.matches(worn(representative, largest), worn(wear, largest)), representative + " and " + wear + " of " + largest);
			assertEquals(same, match.matches(worn(wear, largest), worn(representative, largest)), wear + " and " + representative + " of " + largest);
		}
	}

	@Test
	void wearIsComparedInThreeBands() {
		assertBand(1, 0, 0, 1);
		assertBand(1, 2, 2);
		assertBand(2, 0, 0, 1);
		assertBand(2, 2, 2, 3);
		assertBand(3, 0, 0, 1);
		assertBand(3, 2, 2);
		assertBand(3, 3, 3, 4);
		assertBand(4, 0, 0, 1);
		assertBand(4, 2, 2, 4, 5);
		assertBand(4, 3, 3);
	}

	@Test
	void theBandsOfAnIronPickaxe() {
		assertTrue(match.matches(worn(0, 250), worn(1, 250)));
		assertFalse(match.matches(worn(1, 250), worn(2, 250)));
		assertTrue(match.matches(worn(2, 250), worn(248, 250)));
		assertFalse(match.matches(worn(248, 250), worn(249, 250)));
		assertFalse(match.matches(worn(249, 250), worn(250, 250)));
		assertTrue(match.matches(worn(2, 250), worn(250, 250)));
	}

	@Test
	void theItemAndWhatDistinguishesItMustBeEqual() {
		Stack healing = new Stack("potion", "healing", 0, 0, 1);
		assertTrue(match.matches(healing, new Stack("potion", "healing", 0, 0, 5)));
		assertFalse(match.matches(healing, new Stack("potion", "poison", 0, 0, 1)));
		assertFalse(match.matches(of("dirt", 1), of("sand", 1)));
	}

	@Test
	void sameKindDoesNotLookAtTheWear() {
		assertTrue(match.sameKind(worn(0, 250), worn(249, 250)));
		assertFalse(match.sameKind(worn(0, 250), of("dirt", 1)));
		assertFalse(match.sameKind(new Stack("potion", "healing", 0, 0, 1), new Stack("potion", "poison", 0, 0, 1)));
	}

	@Test
	void anEmptyPatternAcceptsEverything() {
		assertTrue(pattern(NOTHING, NOTHING).isEmpty());
		assertTrue(pattern(NOTHING, NOTHING).accepts(of("dirt", 1)));
		assertEquals(-1, pattern(NOTHING, NOTHING).firstMatch(of("dirt", 1)));
	}

	@Test
	void aPatternAcceptsWhatOneOfItsSlotsAsksInAnyNumber() {
		ItemMatch<Stack>.Pattern pattern = pattern(NOTHING, of("dirt", 8), of("sand", 1), of("dirt", 2));
		assertFalse(pattern.isEmpty());
		assertTrue(pattern.accepts(of("dirt", 1)));
		assertEquals(1, pattern.firstMatch(of("dirt", 1)));
		assertFalse(pattern.accepts(of("stone", 1)));
	}

	@Test
	void missingIsWhatIsAskedLessWhatIsInStock() {
		ItemMatch<Stack>.Pattern pattern = pattern(of("dirt", 8), NOTHING, of("sand", 3));
		assertArrayEquals(new int[] {8, 0, 3}, pattern.missing(List.of()));
		List<Stack> stock = List.of(of("dirt", 5), NOTHING, of("sand", 9), of("stone", 1));
		assertArrayEquals(new int[] {3, 0, 0}, pattern.missing(stock));
		assertFalse(ItemMatch.isComplete(pattern.missing(stock)));
		assertTrue(ItemMatch.isComplete(pattern.missing(List.of(of("dirt", 8), of("sand", 3)))));
		assertEquals(3, pattern.wanted(of("dirt", 64), stock));
		assertEquals(2, pattern.wanted(of("dirt", 2), stock));
		assertEquals(0, pattern.wanted(of("sand", 1), stock));
		assertEquals(0, pattern.wanted(of("stone", 1), stock));
	}

	@Test
	void anItemTwiceInAPatternIsNeverComplete() {
		ItemMatch<Stack>.Pattern pattern = pattern(of("dirt", 8), of("dirt", 2));
		assertArrayEquals(new int[] {8, 8}, pattern.missing(List.of()));
		assertArrayEquals(new int[] {0, 8}, pattern.missing(List.of(of("dirt", 64), of("dirt", 64))));
	}

	@Test
	void theOrderOfTheStockDecidesWhichSlotIsCompleteFirst() {
		ItemMatch<Stack>.Pattern pattern = pattern(of("dirt", 8), of("sand", 3));
		assertEquals(1, pattern.firstComplete(List.of(of("dirt", 7), of("sand", 3), of("dirt", 1))));
		assertEquals(0, pattern.firstComplete(List.of(of("dirt", 7), of("dirt", 1), of("sand", 3))));
		assertEquals(-1, pattern.firstComplete(List.of(of("dirt", 7), NOTHING, of("sand", 2))));
	}

	@Test
	void gatheringTakesFromTheFirstSlotsUntilTheNumberIsMet() {
		List<Stack> stock = List.of(of("dirt", 3), of("sand", 9), NOTHING, of("dirt", 4), of("dirt", 5));
		assertArrayEquals(new int[] {3, 0, 0, 2, 0}, match.gather(of("dirt", 1), 5, stock));
		assertArrayEquals(new int[] {3, 0, 0, 4, 5}, match.gather(of("dirt", 1), 64, stock));
	}
}
