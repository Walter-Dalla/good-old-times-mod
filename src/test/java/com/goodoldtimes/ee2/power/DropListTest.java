package com.goodoldtimes.ee2.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.goodoldtimes.ee2.power.DropListRule.Pile;

/** How drops are piled up; the expected lists come from stepping the original's statements, but where it loses items. */
class DropListTest {
	private static final int STONE = 0;
	private static final int DIRT = 1;
	private static final int SAND = 2;
	private static final int SWORD = 3;

	@Test
	void equalDropsJoin() {
		assertEquals(List.of(of(STONE, 8)), collect(of(STONE, 5), of(STONE, 3)));
	}

	/** Only the first pile is looked at: the last drop stays apart until something else comes. */
	@Test
	void aDropWaitsApartUntilTheNextOne() {
		assertEquals(List.of(of(STONE, 1), of(DIRT, 1), of(DIRT, 1)), collect(of(STONE, 1), of(DIRT, 1), of(DIRT, 1)));
		assertEquals(List.of(of(STONE, 2), of(DIRT, 2)), collect(of(STONE, 1), of(DIRT, 1), of(DIRT, 1), of(STONE, 1)));
		assertEquals(List.of(of(STONE, 1), of(DIRT, 2), of(SAND, 1)), collect(of(STONE, 1), of(DIRT, 1), of(DIRT, 1), of(SAND, 1)));
	}

	@Test
	void theRestOfAFullPileGoesToTheNextPlace() {
		assertEquals(List.of(of(STONE, 64), of(DIRT, 1), of(STONE, 6)), collect(of(STONE, 60), of(DIRT, 1), of(STONE, 10)));
		assertEquals(List.of(of(STONE, 64), of(DIRT, 4), of(STONE, 6)), collect(of(STONE, 60), of(DIRT, 2), of(DIRT, 2), of(STONE, 10)));
	}

	/** The original deletes these six. */
	@Test
	void theRestIsKeptWhenThereIsNoNextPlace() {
		assertEquals(List.of(of(STONE, 64), of(STONE, 6)), collect(of(STONE, 60), of(STONE, 10)));
	}

	@Test
	void whatDoesNotStackStaysApart() {
		assertEquals(List.of(new Pile(SWORD, 1, 1), new Pile(SWORD, 1, 1)), collect(new Pile(SWORD, 1, 1), new Pile(SWORD, 1, 1)));
	}

	@Test
	void nothingIsLostAndNoPileIsOverItsMaximum() {
		Random random = new Random(26);
		int[] most = {64, 64, 16, 1};
		for (int run = 0; run < 2000; run++) {
			List<Pile> piles = List.of();
			Map<Integer, Integer> added = new HashMap<>();
			for (int drop = 0; drop < 30; drop++) {
				int kind = random.nextInt(most.length);
				int count = 1 + random.nextInt(most[kind]);
				piles = DropListRule.add(piles, new Pile(kind, count, most[kind]));
				added.merge(kind, count, Integer::sum);
			}
			Map<Integer, Integer> kept = new HashMap<>();
			for (Pile pile : piles) {
				kept.merge(pile.kind(), pile.count(), Integer::sum);
				assertTrue(pile.count() >= 1 && pile.count() <= pile.max(), pile.toString());
			}
			assertEquals(added, kept, "run " + run);
		}
	}

	private static Pile of(int kind, int count) {
		return new Pile(kind, count, 64);
	}

	private static List<Pile> collect(Pile... drops) {
		List<Pile> piles = List.of();
		for (Pile drop : drops) {
			piles = DropListRule.add(piles, drop);
		}
		return piles;
	}
}
